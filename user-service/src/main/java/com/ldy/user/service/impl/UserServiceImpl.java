package com.ldy.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.common.Result;
import com.ldy.common.entity.User;
import com.ldy.common.util.JwtUtil;
import com.ldy.user.entity.PointsLog;
import com.ldy.user.feign.MatchServiceClient;
import com.ldy.user.mapper.PointsLogMapper;
import com.ldy.user.mapper.UserMapper;
import com.ldy.user.service.UserService;
import com.ldy.user.vo.RankItem;
import com.ldy.user.vo.UserStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String LEADERBOARD_KEY = "leaderboard";

    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;
    private final StringRedisTemplate redisTemplate;
    private final MatchServiceClient matchServiceClient;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public Result<Map<String, Object>> register(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return Result.error("用户名和密码不能为空");
        }
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count > 0) {
            return Result.error("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setPoints(100);
        userMapper.insert(user);

        redisTemplate.opsForZSet().add(LEADERBOARD_KEY, user.getId().toString(), 100);

        Map<String, Object> data = Map.of("userId", user.getId(), "username", username);
        return Result.success(data);
    }

    @Override
    public Result<Map<String, Object>> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return Result.error("用户名和密码不能为空");
        }
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            return Result.error("用户名或密码错误");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return Result.error("用户名或密码错误");
        }
        // 确保积分在 Redis 排行榜中
        String member = user.getId().toString();
        Double storedScore = redisTemplate.opsForZSet().score(LEADERBOARD_KEY, member);
        int points = user.getPoints() != null ? user.getPoints() : 100;
        if (storedScore == null) {
            redisTemplate.opsForZSet().add(LEADERBOARD_KEY, member, points);
        }

        String token = JwtUtil.generateToken(user.getId(), user.getUsername());

        Map<String, Object> userInfo = new LinkedHashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("points", points);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("userInfo", userInfo);
        return Result.success(result);
    }

    @Override
    public Result<List<RankItem>> getRank() {
        Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(LEADERBOARD_KEY, 0, 9);

        if (tuples == null || tuples.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        List<RankItem> ranks = new ArrayList<>();
        int rank = 1;
        for (var tuple : tuples) {
            Long userId = Long.parseLong(Objects.requireNonNull(tuple.getValue()));
            int points = Objects.requireNonNull(tuple.getScore()).intValue();
            String username = userId.toString();
            User user = userMapper.selectById(userId);
            if (user != null) {
                username = user.getUsername();
            }
            ranks.add(new RankItem(userId, username, points, rank++));
        }
        return Result.success(ranks);
    }

    @Override
    @Transactional
    public Result<?> addPoints(Long userId, Integer delta) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        int newPoints = user.getPoints() + delta;
        if (newPoints < 0) {
            newPoints = 0;
        }
        user.setPoints(newPoints);
        userMapper.updateById(user);

        redisTemplate.opsForZSet().add(LEADERBOARD_KEY, userId.toString(), newPoints);

        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setDelta(delta);
        log.setReason("金币变动");
        pointsLogMapper.insert(log);

        return Result.success();
    }

    @Override
    public Result<User> getUserById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @Override
    public Result<UserStatsVO> getStats(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        String member = userId.toString();
        Long redisRank = redisTemplate.opsForZSet().reverseRank(LEADERBOARD_KEY, member);
        int rank = redisRank == null ? -1 : (int) (redisRank + 1);
        int points = user.getPoints() != null ? user.getPoints() : 100;

        // Fetch betting records via Feign
        List<?> rawRecords;
        try {
            Result<?> recordsR = matchServiceClient.getBetRecords(userId);
            rawRecords = (recordsR != null && recordsR.getData() instanceof List)
                    ? (List<?>) recordsR.getData() : Collections.emptyList();
        } catch (Exception e) {
            rawRecords = Collections.emptyList();
        }

        int totalBets = rawRecords.size();
        int settledBets = 0;
        int correctBets = 0;
        int currentStreak = 0;
        // Records are returned orderByDesc createdAt, so oldest first for streak
        // We need newest-first to compute current streak
        boolean streakBroken = false;
        for (int i = rawRecords.size() - 1; i >= 0; i--) {
            Object item = rawRecords.get(i);
            Integer status = getFieldInt(item, "status");
            if (status == null || status == 0) continue; // pending
            settledBets++;
            if (status == 1) {
                correctBets++;
                if (!streakBroken) currentStreak++;
            } else {
                if (!streakBroken) streakBroken = true;
            }
        }

        double accuracy = settledBets > 0 ? (double) correctBets / settledBets : 0.5;
        // Upset rate: good predictors spot more upsets
        double upsetRate = Math.max(0, Math.min(100, accuracy * 60 + currentStreak * 8));
        // Radar dimensions 0-100
        Map<String, Double> radar = new LinkedHashMap<>();
        radar.put("预测准确率", Math.round(accuracy * 100 * 10.0) / 10.0);
        radar.put("爆冷捕捉", Math.round(upsetRate * 10.0) / 10.0);
        radar.put("连胜次数", (double) Math.min(100, currentStreak * 20));
        radar.put("总下注场次", Math.min(100, Math.round(totalBets / 50.0 * 100 * 10.0) / 10.0));
        radar.put("积分增速", Math.min(100, Math.round(Math.max(0, (points - 100)) / 20.0 * 10.0) / 10.0));

        UserStatsVO stats = new UserStatsVO();
        stats.setUserId(userId);
        stats.setUsername(user.getUsername());
        stats.setPoints(points);
        stats.setRank(rank);
        stats.setTotalBets(totalBets);
        stats.setCorrectBets(correctBets);
        stats.setSettledBets(settledBets);
        stats.setCurrentStreak(currentStreak);
        stats.setAccuracy(Math.round(accuracy * 1000.0) / 10.0);
        stats.setUpsetRate(upsetRate);
        stats.setTotalBetsCount(totalBets);
        stats.setRadar(radar);
        return Result.success(stats);
    }

    private static int getFieldInt(Object obj, String field) {
        if (obj instanceof Map) {
            Object v = ((Map<?, ?>) obj).get(field);
            return v instanceof Number ? ((Number) v).intValue() : 0;
        }
        try {
            var f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            return v instanceof Number ? ((Number) v).intValue() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public Result<?> getHistory(Long userId) {
        return matchServiceClient.getBetRecords(userId);
    }
}
