package com.ldy.match.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ldy.common.entity.Match;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MatchMapper extends BaseMapper<Match> {
}
