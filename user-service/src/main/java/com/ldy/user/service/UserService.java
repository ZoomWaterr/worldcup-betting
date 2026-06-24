package com.ldy.user.service;

import com.ldy.common.Result;
import com.ldy.common.entity.User;
import com.ldy.user.vo.RankItem;
import com.ldy.user.vo.UserStatsVO;

import java.util.List;
import java.util.Map;

public interface UserService {

    Result<Map<String, Object>> register(String username, String password);

    Result<Map<String, Object>> login(String username, String password);

    Result<List<RankItem>> getRank();

    Result<UserStatsVO> getStats(Long userId);

    Result<?> addPoints(Long userId, Integer delta);

    Result<User> getUserById(Long userId);

    Result<?> getHistory(Long userId);
}
