package com.ldy.match.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.common.entity.*;
import com.ldy.match.common.LiveEvent;
import com.ldy.match.config.RabbitMqConfig;
import com.ldy.match.predict.EloPredictor;
import com.ldy.match.predict.HeadToHead;
import com.ldy.match.predict.PredictionResult;
import com.ldy.match.predict.TeamProfile;
import com.ldy.match.repository.*;
import com.ldy.match.vo.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorldCupService {

    @Resource
    private WcTeamMapper teamMapper;
    @Resource
    private WcTeamFeatureMapper featureMapper;
    @Resource
    private WcGroupMapper groupMapper;
    @Resource
    private WcFixtureMapper fixtureMapper;
    @Resource
    private WcGroupStandingMapper standingMapper;
    @Resource
    private WcHeadToHeadMapper headToHeadMapper;

    @Resource
    private RabbitTemplate rabbitTemplate;

    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("teams", teamMapper.selectCount(null));
        data.put("groups", groupMapper.selectCount(null));
        data.put("fixtures", fixtureMapper.selectCount(null));
        data.put("standings", standingMapper.selectCount(null));
        data.put("source", "martj42/international_results + 2026 group fixture seed");
        data.put("license", "CC0-1.0 historical data, MIT reference implementation");
        return data;
    }

    public List<WorldCupGroupView> groups() {
        Map<String, WcTeam> teams = teamsById();
        Map<String, WcTeamFeature> features = featuresByTeamId();
        Map<String, List<WcFixture>> fixturesByGroup = fixtureMapper.selectList(
                        new LambdaQueryWrapper<WcFixture>().orderByAsc(WcFixture::getMatchDate))
                .stream().collect(Collectors.groupingBy(WcFixture::getGroupCode, LinkedHashMap::new, Collectors.toList()));
        Map<String, List<WcGroupStanding>> standingsByGroup = standingMapper.selectList(
                        new LambdaQueryWrapper<WcGroupStanding>()
                                .orderByAsc(WcGroupStanding::getGroupCode)
                                .orderByDesc(WcGroupStanding::getPoints))
                .stream().collect(Collectors.groupingBy(WcGroupStanding::getGroupCode, LinkedHashMap::new, Collectors.toList()));

        return groupMapper.selectList(new LambdaQueryWrapper<WcGroup>().orderByAsc(WcGroup::getGroupCode))
                .stream()
                .map(group -> {
                    WorldCupGroupView view = new WorldCupGroupView();
                    view.setGroupCode(group.getGroupCode());
                    view.setStrength(group.getStrength());
                    view.setCloseness(group.getCloseness());
                    view.setSummary(group.getSummary());
                    view.setFavorite(toTeamView(teams.get(group.getFavoriteTeamId()), features.get(group.getFavoriteTeamId())));
                    view.setDarkHorse(toTeamView(teams.get(group.getDarkHorseTeamId()), features.get(group.getDarkHorseTeamId())));
                    view.setTeams(teams.values().stream()
                            .filter(team -> group.getGroupCode().equals(team.getGroupCode()))
                            .sorted(Comparator.comparing(WcTeam::getSeedElo, Comparator.nullsLast(Comparator.reverseOrder())))
                            .map(team -> toTeamView(team, features.get(team.getTeamId())))
                            .collect(Collectors.toList()));
                    view.setStandings(standingsByGroup.getOrDefault(group.getGroupCode(), Collections.emptyList())
                            .stream().map(standing -> toStandingView(standing, teams, features)).collect(Collectors.toList()));
                    view.setFixtures(fixturesByGroup.getOrDefault(group.getGroupCode(), Collections.emptyList())
                            .stream().map(fixture -> toFixtureView(fixture, teams, features)).collect(Collectors.toList()));
                    return view;
                })
                .collect(Collectors.toList());
    }

    public List<WorldCupFixtureView> fixtures(String group, String date) {
        LambdaQueryWrapper<WcFixture> query = new LambdaQueryWrapper<WcFixture>()
                .orderByAsc(WcFixture::getMatchDate)
                .orderByAsc(WcFixture::getFixtureId);
        if (group != null && !group.trim().isEmpty()) {
            query.eq(WcFixture::getGroupCode, group.trim().toUpperCase(Locale.ROOT));
        }
        if (date != null && !date.trim().isEmpty()) {
            query.eq(WcFixture::getMatchDate, LocalDate.parse(date.trim()));
        }
        Map<String, WcTeam> teams = teamsById();
        Map<String, WcTeamFeature> features = featuresByTeamId();
        return fixtureMapper.selectList(query).stream()
                .map(fixture -> toFixtureView(fixture, teams, features))
                .collect(Collectors.toList());
    }

    public List<WorldCupTeamView> teams(String group) {
        LambdaQueryWrapper<WcTeam> query = new LambdaQueryWrapper<WcTeam>()
                .orderByAsc(WcTeam::getGroupCode)
                .orderByDesc(WcTeam::getSeedElo);
        if (group != null && !group.trim().isEmpty()) {
            query.eq(WcTeam::getGroupCode, group.trim().toUpperCase(Locale.ROOT));
        }
        Map<String, WcTeamFeature> features = featuresByTeamId();
        return teamMapper.selectList(query).stream()
                .map(team -> toTeamView(team, features.get(team.getTeamId())))
                .collect(Collectors.toList());
    }

    public WorldCupTeamDetail teamDetail(String teamId) {
        WcTeam team = requireTeam(teamId);
        Map<String, WcTeam> teams = teamsById();
        Map<String, WcTeamFeature> features = featuresByTeamId();
        WorldCupTeamDetail detail = new WorldCupTeamDetail();
        detail.setTeam(toTeamView(team, features.get(team.getTeamId())));
        detail.setFeature(features.get(team.getTeamId()));
        detail.setStanding(standingMapper.selectList(new LambdaQueryWrapper<WcGroupStanding>()
                        .eq(WcGroupStanding::getTeamId, team.getTeamId()))
                .stream().findFirst().map(standing -> toStandingView(standing, teams, features)).orElse(null));
        detail.setFixtures(fixtureMapper.selectList(new LambdaQueryWrapper<WcFixture>()
                        .eq(WcFixture::getHomeTeamId, team.getTeamId())
                        .or()
                        .eq(WcFixture::getAwayTeamId, team.getTeamId())
                        .orderByAsc(WcFixture::getMatchDate))
                .stream().map(fixture -> toFixtureView(fixture, teams, features)).collect(Collectors.toList()));
        detail.setHeadToHead(headToHeadMapper.selectList(new LambdaQueryWrapper<WcHeadToHead>()
                .eq(WcHeadToHead::getTeamAId, team.getTeamId())
                .or()
                .eq(WcHeadToHead::getTeamBId, team.getTeamId())
                .orderByDesc(WcHeadToHead::getEffectiveSample)));
        return detail;
    }

    public PredictionResult predict(Map<String, String> body) {
        String homeTeamId = body.get("homeTeamId");
        String awayTeamId = body.get("awayTeamId");
        String fixtureId = body.get("fixtureId");
        if (fixtureId != null && !fixtureId.trim().isEmpty()) {
            WcFixture fixture = fixtureMapper.selectById(fixtureId.trim());
            if (fixture == null) {
                throw new IllegalArgumentException("fixtureId 不存在: " + fixtureId);
            }
            homeTeamId = fixture.getHomeTeamId();
            awayTeamId = fixture.getAwayTeamId();
        }
        if (homeTeamId == null || awayTeamId == null) {
            throw new IllegalArgumentException("需要 homeTeamId/awayTeamId 或 fixtureId");
        }
        WcTeam home = requireTeam(homeTeamId);
        WcTeam away = requireTeam(awayTeamId);
        PredictionResult result = EloPredictor.predict(toProfile(home), toProfile(away), headToHead(home, away));
        result.setTeamAName(home.getNameZh());
        result.setTeamBName(away.getNameZh());
        return result;
    }

    // ========== 比分更新 + 积分榜自动重算 ==========

    public Map<String, Object> updateFixtureScore(String fixtureId, int homeScore, int awayScore) {
        WcFixture fixture = fixtureMapper.selectById(fixtureId);
        if (fixture == null) throw new IllegalArgumentException("赛程不存在: " + fixtureId);

        fixture.setHomeScore(homeScore);
        fixture.setAwayScore(awayScore);
        fixture.setStatus(1);
        fixtureMapper.updateById(fixture);

        // 重算该小组积分榜
        recalcStandings(fixture.getGroupCode());

        // 更新 ELO
        WcTeam home = teamMapper.selectById(fixture.getHomeTeamId());
        WcTeam away = teamMapper.selectById(fixture.getAwayTeamId());
        if (home != null && away != null) {
            int winner = homeScore > awayScore ? 1 : (awayScore > homeScore ? 2 : 0);
            updateEloRatings(home, away, winner);
        }

        // SSE 推送
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fixtureId", fixtureId);
        payload.put("homeScore", homeScore);
        payload.put("awayScore", awayScore);
        payload.put("groupCode", fixture.getGroupCode());
        LiveEvent live = new LiveEvent("MATCH_UPDATED", payload);
        rabbitTemplate.convertAndSend(RabbitMqConfig.FANOUT_EXCHANGE, "", live);

        return payload;
    }

    private void recalcStandings(String groupCode) {
        // 删除旧积分榜
        standingMapper.delete(new LambdaQueryWrapper<WcGroupStanding>()
                .eq(WcGroupStanding::getGroupCode, groupCode));

        // 取该组全部已完成比赛 (status=1)
        List<WcFixture> finished = fixtureMapper.selectList(new LambdaQueryWrapper<WcFixture>()
                .eq(WcFixture::getGroupCode, groupCode)
                .eq(WcFixture::getStatus, 1));

        // teamId → standing
        Map<String, WcGroupStanding> map = new LinkedHashMap<>();
        for (WcFixture f : finished) {
            map.computeIfAbsent(f.getHomeTeamId(), tid -> newStanding(groupCode, tid));
            map.computeIfAbsent(f.getAwayTeamId(), tid -> newStanding(groupCode, tid));
            WcGroupStanding hs = map.get(f.getHomeTeamId());
            WcGroupStanding as = map.get(f.getAwayTeamId());
            int hg = f.getHomeScore() != null ? f.getHomeScore() : 0;
            int ag = f.getAwayScore() != null ? f.getAwayScore() : 0;
            hs.setPlayed(hs.getPlayed() + 1);
            as.setPlayed(as.getPlayed() + 1);
            hs.setGoalsFor(hs.getGoalsFor() + hg);
            hs.setGoalsAgainst(hs.getGoalsAgainst() + ag);
            as.setGoalsFor(as.getGoalsFor() + ag);
            as.setGoalsAgainst(as.getGoalsAgainst() + hg);
            if (hg > ag) {
                hs.setWins(hs.getWins() + 1);
                as.setLosses(as.getLosses() + 1);
                hs.setPoints(hs.getPoints() + 3);
            } else if (ag > hg) {
                as.setWins(as.getWins() + 1);
                hs.setLosses(hs.getLosses() + 1);
                as.setPoints(as.getPoints() + 3);
            } else {
                hs.setDraws(hs.getDraws() + 1);
                as.setDraws(as.getDraws() + 1);
                hs.setPoints(hs.getPoints() + 1);
                as.setPoints(as.getPoints() + 1);
            }
        }

        // 确保所有4队都有记录（未比赛的也插入0数据）
        List<WcTeam> groupTeams = teamMapper.selectList(new LambdaQueryWrapper<WcTeam>()
                .eq(WcTeam::getGroupCode, groupCode));
        for (WcTeam t : groupTeams) {
            map.computeIfAbsent(t.getTeamId(), tid -> newStanding(groupCode, tid));
        }

        for (WcGroupStanding s : map.values()) {
            standingMapper.insert(s);
        }
    }

    private WcGroupStanding newStanding(String groupCode, String teamId) {
        WcGroupStanding s = new WcGroupStanding();
        s.setGroupCode(groupCode);
        s.setTeamId(teamId);
        s.setPlayed(0);
        s.setWins(0);
        s.setDraws(0);
        s.setLosses(0);
        s.setGoalsFor(0);
        s.setGoalsAgainst(0);
        s.setPoints(0);
        return s;
    }

    public Map<String, Object> bracket() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "seeded");
        data.put("note", "淘汰赛正式对阵将在小组赛结果产生后生成，当前提供 32 强席位骨架。");
        List<Map<String, Object>> slots = new ArrayList<>();
        for (char group = 'A'; group <= 'L'; group++) {
            slots.add(slot("Group " + group + " #1", "待定"));
            slots.add(slot("Group " + group + " #2", "待定"));
        }
        slots.add(slot("Best third-place 1", "待定"));
        slots.add(slot("Best third-place 2", "待定"));
        slots.add(slot("Best third-place 3", "待定"));
        slots.add(slot("Best third-place 4", "待定"));
        slots.add(slot("Best third-place 5", "待定"));
        slots.add(slot("Best third-place 6", "待定"));
        slots.add(slot("Best third-place 7", "待定"));
        slots.add(slot("Best third-place 8", "待定"));
        data.put("roundOf32", slots);
        return data;
    }

    private Map<String, Object> slot(String seed, String team) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("seed", seed);
        item.put("team", team);
        return item;
    }

    private Map<String, WcTeam> teamsById() {
        return teamMapper.selectList(new LambdaQueryWrapper<WcTeam>().orderByAsc(WcTeam::getGroupCode))
                .stream().collect(Collectors.toMap(WcTeam::getTeamId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private Map<String, WcTeamFeature> featuresByTeamId() {
        return featureMapper.selectList(null).stream()
                .collect(Collectors.toMap(WcTeamFeature::getTeamId, Function.identity(), (a, b) -> a));
    }

    private void updateEloRatings(WcTeam home, WcTeam away, int winner) {
        WcTeamFeature homeFeature = requireFeature(home);
        WcTeamFeature awayFeature = requireFeature(away);

        int homeElo = homeFeature.getEloRating();
        int awayElo = awayFeature.getEloRating();
        double expectedHome = 1.0 / (1.0 + Math.pow(10.0, -(homeElo - awayElo) / 400.0));
        double actualHome = winner == 1 ? 1.0 : (winner == 0 ? 0.5 : 0.0);
        int delta = (int) Math.round(22.0 * (actualHome - expectedHome));

        homeFeature.setEloRating(homeElo + delta);
        awayFeature.setEloRating(awayElo - delta);
        featureMapper.updateById(homeFeature);
        featureMapper.updateById(awayFeature);
    }

    private WcTeamFeature requireFeature(WcTeam team) {
        WcTeamFeature feature = featureMapper.selectById(team.getTeamId());
        if (feature != null) {
            return feature;
        }

        WcTeamFeature fallback = new WcTeamFeature();
        fallback.setTeamId(team.getTeamId());
        fallback.setMatchesAvailable(0);
        fallback.setRecentMatchesUsed(0);
        fallback.setEloRating(team.getSeedElo() != null ? team.getSeedElo() : 1700);
        fallback.setFormScore(55);
        fallback.setAdjustedFormScore(55);
        fallback.setAttackScore(75);
        fallback.setDefenseScore(75);
        fallback.setRecentWins(0);
        fallback.setRecentDraws(0);
        fallback.setRecentLosses(0);
        featureMapper.insert(fallback);
        return fallback;
    }

    private WcTeam requireTeam(String teamId) {
        WcTeam team = teamMapper.selectById(teamId.trim().toLowerCase(Locale.ROOT));
        if (team == null) {
            throw new IllegalArgumentException("teamId 不存在: " + teamId);
        }
        return team;
    }

    private WorldCupTeamView toTeamView(WcTeam team, WcTeamFeature feature) {
        if (team == null) return null;
        WorldCupTeamView view = new WorldCupTeamView();
        view.setTeamId(team.getTeamId());
        view.setSourceName(team.getSourceName());
        view.setNameZh(team.getNameZh());
        view.setFlagEmoji(team.getFlagEmoji());
        view.setGroupCode(team.getGroupCode());
        view.setFifaRank(team.getFifaRank());
        view.setEloRating(feature != null ? feature.getEloRating() : team.getSeedElo());
        view.setFormScore(feature != null ? feature.getFormScore() : 70);
        view.setAdjustedFormScore(feature != null ? feature.getAdjustedFormScore() : view.getFormScore());
        view.setAttackScore(feature != null ? feature.getAttackScore() : 70);
        view.setDefenseScore(feature != null ? feature.getDefenseScore() : 70);
        view.setRecentMatchesUsed(feature != null ? feature.getRecentMatchesUsed() : 0);
        return view;
    }

    private WorldCupStandingView toStandingView(WcGroupStanding standing,
                                                Map<String, WcTeam> teams,
                                                Map<String, WcTeamFeature> features) {
        WorldCupStandingView view = new WorldCupStandingView();
        view.setGroupCode(standing.getGroupCode());
        view.setTeam(toTeamView(teams.get(standing.getTeamId()), features.get(standing.getTeamId())));
        view.setPlayed(standing.getPlayed());
        view.setWins(standing.getWins());
        view.setDraws(standing.getDraws());
        view.setLosses(standing.getLosses());
        view.setGoalsFor(standing.getGoalsFor());
        view.setGoalsAgainst(standing.getGoalsAgainst());
        view.setGoalDifference(standing.getGoalsFor() - standing.getGoalsAgainst());
        view.setPoints(standing.getPoints());
        return view;
    }

    private WorldCupFixtureView toFixtureView(WcFixture fixture,
                                              Map<String, WcTeam> teams,
                                              Map<String, WcTeamFeature> features) {
        WorldCupFixtureView view = new WorldCupFixtureView();
        view.setFixtureId(fixture.getFixtureId());
        view.setGroupCode(fixture.getGroupCode());
        view.setMatchDate(fixture.getMatchDate());
        view.setKickoffStatus(fixture.getKickoffStatus());
        view.setCity(fixture.getCity());
        view.setCountry(fixture.getCountry());
        view.setNeutralVenue(fixture.getNeutralVenue());
        view.setStage(fixture.getStage());
        view.setStatus(fixture.getStatus());
        view.setHomeScore(fixture.getHomeScore());
        view.setAwayScore(fixture.getAwayScore());
        view.setHomeTeam(toTeamView(teams.get(fixture.getHomeTeamId()), features.get(fixture.getHomeTeamId())));
        view.setAwayTeam(toTeamView(teams.get(fixture.getAwayTeamId()), features.get(fixture.getAwayTeamId())));
        if (view.getHomeTeam() != null && view.getAwayTeam() != null) {
            PredictionResult prediction = predict(new HashMap<String, String>() {{
                put("homeTeamId", fixture.getHomeTeamId());
                put("awayTeamId", fixture.getAwayTeamId());
            }});
            view.setConfidence(prediction.getConfidence());
            view.setUpsetRisk(prediction.getUpsetRisk());
        }
        return view;
    }

    private TeamProfile toProfile(WcTeam team) {
        WcTeamFeature feature = featureMapper.selectById(team.getTeamId());
        int elo = feature != null && feature.getEloRating() != null ? feature.getEloRating()
                : (team.getSeedElo() != null ? team.getSeedElo() : 1700);
        int form = feature != null && feature.getAdjustedFormScore() != null ? feature.getAdjustedFormScore()
                : (feature != null && feature.getFormScore() != null ? feature.getFormScore() : 55);
        int attack = feature != null && feature.getAttackScore() != null ? feature.getAttackScore() : 75;
        int defense = feature != null && feature.getDefenseScore() != null ? feature.getDefenseScore() : 75;
        return new TeamProfile(
                team.getNameZh(),
                elo,
                clamp(form / 100.0, 0.05, 0.95),
                clamp((attack - 60.0) / 40.0, 0.0, 1.0),
                clamp((defense - 45.0) / 50.0, 0.0, 1.0),
                team.getGroupCode()
        );
    }

    private HeadToHead headToHead(WcTeam home, WcTeam away) {
        WcHeadToHead record = headToHeadMapper.selectOne(new LambdaQueryWrapper<WcHeadToHead>()
                .eq(WcHeadToHead::getTeamAId, home.getTeamId())
                .eq(WcHeadToHead::getTeamBId, away.getTeamId()));
        boolean reversed = false;
        if (record == null) {
            record = headToHeadMapper.selectOne(new LambdaQueryWrapper<WcHeadToHead>()
                    .eq(WcHeadToHead::getTeamAId, away.getTeamId())
                    .eq(WcHeadToHead::getTeamBId, home.getTeamId()));
            reversed = record != null;
        }
        if (record == null) return null;
        double weighted = reversed ? 1.0 - record.getWeightedTeamAScore() : record.getWeightedTeamAScore();
        int homeWins = reversed ? record.getTeamBWins() : record.getTeamAWins();
        int awayWins = reversed ? record.getTeamAWins() : record.getTeamBWins();
        String description = home.getNameZh() + " vs " + away.getNameZh() + "：历史交锋 "
                + record.getMeetings() + " 次，" + home.getNameZh() + " "
                + homeWins + " 胜 " + record.getDraws() + " 平 " + awayWins + " 负";
        return new HeadToHead(weighted, record.getEffectiveSample(), homeWins,
                record.getDraws(), awayWins, record.getMeetings(), description);
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
