-- ============================================
-- World Cup Betting - 完整数据库初始化脚本
-- 生成时间: 2026-06-22
-- ============================================

-- ---------- 创建数据库 ----------
CREATE DATABASE IF NOT EXISTS user_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS match_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- ============================================
-- 用户数据库
-- ============================================
USE user_db;

DROP TABLE IF EXISTS t_points_log;
DROP TABLE IF EXISTS t_user;

CREATE TABLE t_user (
    id          BIGINT          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50)     NOT NULL COMMENT '用户名',
    password    VARCHAR(200)    NOT NULL COMMENT '密码(BCrypt加密)',
    points      INT             DEFAULT 100 COMMENT '积分',
    created_at  DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE t_points_log (
    id          BIGINT          NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    user_id     BIGINT          NOT NULL COMMENT '用户ID',
    delta       INT             NOT NULL COMMENT '积分变动量(正=增加,负=扣减)',
    reason      VARCHAR(100)    DEFAULT '' COMMENT '变动原因',
    created_at  DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分变动日志表';

-- 测试用户 (密码明文均为 "123456")
INSERT INTO t_user (username, password, points) VALUES
('user_france',  '$2b$10$L0JahMPV.5/g0TnFd2TZnuWhlpROLbZc4bO4WMWxDmgCtAYDj1RKy', 100),
('user_brazil',  '$2b$10$IxvcGZIFRc.d5Kx95fKIieA9Akzj6EqXP4S1Hh8hn3OEta.Euhbby', 100),
('user_germany', '$2b$10$nEnBOY12oEmfweoWjlb0IuWqhILbSXgAXRQ/SuSBIuhlwAN..fLOK', 100),
('user_england', '$2b$10$atFneO/NHnix3pkNnEMNoesF9yXYa4fL3E.eTUATwiRv2HHQ1YxY.', 100),
('user_agentina','$2b$10$Gv0ZkNbZCb4H9jCSqRziHeWpyJYeREqyqXSBlSUKfOcfGM04asWnC', 100);

-- ============================================
-- 赛事数据库
-- ============================================
USE match_db;

DROP TABLE IF EXISTS t_bet_record;
DROP TABLE IF EXISTS t_match;

CREATE TABLE t_match (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(200)    NOT NULL COMMENT '赛事标题',
    team_a      VARCHAR(100)    NOT NULL COMMENT '队伍A',
    team_b      VARCHAR(100)    NOT NULL COMMENT '队伍B',
    ai_predict_a DECIMAL(5,2)   DEFAULT 0 COMMENT 'AI预测A队胜率',
    ai_predict_b DECIMAL(5,2)   DEFAULT 0 COMMENT 'AI预测B队胜率',
    confidence  INT             DEFAULT 0 COMMENT '置信度 52-88',
    upset_risk  VARCHAR(10)     DEFAULT 'low' COMMENT '爆冷风险 high/medium/low',
    status      TINYINT         DEFAULT 0 COMMENT '0进行中 1已开奖',
    winner      TINYINT         DEFAULT NULL COMMENT '1=A赢 2=B赢',
    start_time  DATETIME        NOT NULL COMMENT '比赛开始时间',
    created_at  DATETIME        DEFAULT NOW() COMMENT '创建时间',
    INDEX idx_status (status),
    INDEX idx_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='赛事表';

CREATE TABLE t_bet_record (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT          NOT NULL COMMENT '用户ID',
    match_id    BIGINT          NOT NULL COMMENT '赛事ID',
    bet_on      TINYINT         NOT NULL COMMENT '下注目标 1=A 2=B',
    amount      INT             NOT NULL COMMENT '下注金额',
    status      TINYINT         DEFAULT 0 COMMENT '0待开奖 1赢 2输',
    reward      INT             DEFAULT 0 COMMENT '奖励金额',
    created_at  DATETIME        DEFAULT NOW() COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_match_id (match_id),
    INDEX idx_match_bet (match_id, bet_on, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='下注记录表';

-- 测试赛事数据 (含AI预测字段)
-- 法国(Elo~1970) vs 巴西(Elo~1980): 实力接近,法国略低,有一定爆冷风险
INSERT INTO t_match (title, team_a, team_b, ai_predict_a, ai_predict_b, confidence, upset_risk, status, winner, start_time) VALUES
('法国 vs 巴西 - 1/4决赛', '法国', '巴西', 44.30, 38.50, 76, 'low',     0, NULL, '2026-07-10 20:00:00'),
('德国 vs 英格兰 - 小组赛', '德国', '英格兰', 51.20, 33.10, 82, 'medium', 0, NULL, '2026-06-28 18:00:00'),
('阿根廷 vs 日本 - 小组赛', '阿根廷', '日本', 62.80, 24.50, 88, 'low',   0, NULL, '2026-06-25 16:00:00');
