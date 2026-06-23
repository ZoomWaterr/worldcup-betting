-- ============================================================
-- 2026 世界杯真实比赛数据更新脚本
-- 数据来源：2026 FIFA World Cup 官方赛果 (截至 2026-06-22)
-- 执行此脚本前请先运行 init.sql 初始化数据库
-- ============================================================

-- ========== 更新比赛比分 (wc26-1 至 wc26-44，前两轮已完赛) ==========

UPDATE wc_fixture SET home_score = 2, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-1';  -- 墨西哥 2-0 南非
UPDATE wc_fixture SET home_score = 2, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-2';  -- 韩国 2-1 捷克
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-3';  -- 加拿大 1-1 波黑
UPDATE wc_fixture SET home_score = 4, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-4';  -- 美国 4-1 巴拉圭
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-5';  -- 卡塔尔 1-1 瑞士
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-6';  -- 巴西 1-1 摩洛哥
UPDATE wc_fixture SET home_score = 0, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-7';  -- 海地 0-1 苏格兰
UPDATE wc_fixture SET home_score = 2, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-8';  -- 澳大利亚 2-0 土耳其
UPDATE wc_fixture SET home_score = 7, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-9';  -- 德国 7-1 库拉索
UPDATE wc_fixture SET home_score = 1, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-10'; -- 科特迪瓦 1-0 厄瓜多尔
UPDATE wc_fixture SET home_score = 2, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-11'; -- 荷兰 2-2 日本
UPDATE wc_fixture SET home_score = 5, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-12'; -- 瑞典 5-1 突尼斯
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-13'; -- 比利时 1-1 埃及
UPDATE wc_fixture SET home_score = 2, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-14'; -- 伊朗 2-2 新西兰
UPDATE wc_fixture SET home_score = 0, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-15'; -- 西班牙 0-0 佛得角
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-16'; -- 沙特 1-1 乌拉圭
UPDATE wc_fixture SET home_score = 3, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-17'; -- 法国 3-1 塞内加尔
UPDATE wc_fixture SET home_score = 1, away_score = 4, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-18'; -- 伊拉克 1-4 挪威
UPDATE wc_fixture SET home_score = 3, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-19'; -- 阿根廷 3-0 阿尔及利亚
UPDATE wc_fixture SET home_score = 3, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-20'; -- 奥地利 3-1 约旦
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-21'; -- 葡萄牙 1-1 刚果(金)
UPDATE wc_fixture SET home_score = 1, away_score = 3, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-22'; -- 乌兹别克 1-3 哥伦比亚
UPDATE wc_fixture SET home_score = 4, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-23'; -- 英格兰 4-2 克罗地亚
UPDATE wc_fixture SET home_score = 1, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-24'; -- 加纳 1-0 巴拿马
UPDATE wc_fixture SET home_score = 1, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-25'; -- 捷克 1-1 南非
UPDATE wc_fixture SET home_score = 1, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-26'; -- 墨西哥 1-0 韩国
UPDATE wc_fixture SET home_score = 4, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-27'; -- 瑞士 4-1 波黑
UPDATE wc_fixture SET home_score = 6, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-28'; -- 加拿大 6-0 卡塔尔
UPDATE wc_fixture SET home_score = 0, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-29'; -- 苏格兰 0-1 摩洛哥
UPDATE wc_fixture SET home_score = 3, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-30'; -- 巴西 3-0 海地
UPDATE wc_fixture SET home_score = 2, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-31'; -- 美国 2-0 澳大利亚
UPDATE wc_fixture SET home_score = 0, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-32'; -- 土耳其 0-1 巴拉圭
UPDATE wc_fixture SET home_score = 2, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-33'; -- 德国 2-1 科特迪瓦
UPDATE wc_fixture SET home_score = 0, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-34'; -- 厄瓜多尔 0-0 库拉索
UPDATE wc_fixture SET home_score = 5, away_score = 1, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-35'; -- 荷兰 5-1 瑞典
UPDATE wc_fixture SET home_score = 0, away_score = 4, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-36'; -- 突尼斯 0-4 日本
UPDATE wc_fixture SET home_score = 0, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-37'; -- 比利时 0-0 伊朗
UPDATE wc_fixture SET home_score = 1, away_score = 3, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-38'; -- 新西兰 1-3 埃及
UPDATE wc_fixture SET home_score = 4, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-39'; -- 西班牙 4-0 沙特
UPDATE wc_fixture SET home_score = 2, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-40'; -- 乌拉圭 2-2 佛得角
UPDATE wc_fixture SET home_score = 3, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-41'; -- 法国 3-0 伊拉克
UPDATE wc_fixture SET home_score = 3, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-42'; -- 挪威 3-2 塞内加尔
UPDATE wc_fixture SET home_score = 2, away_score = 0, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-43'; -- 阿根廷 2-0 奥地利
UPDATE wc_fixture SET home_score = 1, away_score = 2, kickoff_status = 'FT', status = 1 WHERE fixture_id = 'wc26-44'; -- 约旦 1-2 阿尔及利亚

-- ========== 更新小组积分榜 ==========

-- A组: 墨西哥 6, 韩国 3, 捷克 1, 南非 1
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=3, goals_against=0, points=6  WHERE group_code='A' AND team_id='mex';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=2, goals_against=2, points=3  WHERE group_code='A' AND team_id='kor';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=2, goals_against=3, points=1  WHERE group_code='A' AND team_id='cze';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=1, goals_against=3, points=1  WHERE group_code='A' AND team_id='rsa';

-- B组: 加拿大 4, 瑞士 4, 波黑 1, 卡塔尔 1
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=7, goals_against=1, points=4  WHERE group_code='B' AND team_id='can';
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=5, goals_against=2, points=4  WHERE group_code='B' AND team_id='sui';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=2, goals_against=5, points=1  WHERE group_code='B' AND team_id='bih';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=1, goals_against=7, points=1  WHERE group_code='B' AND team_id='qat';

-- C组: 巴西 4, 摩洛哥 4, 苏格兰 3, 海地 0
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=4, goals_against=1, points=4  WHERE group_code='C' AND team_id='bra';
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=2, goals_against=1, points=4  WHERE group_code='C' AND team_id='mar';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=1, goals_against=1, points=3  WHERE group_code='C' AND team_id='sco';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=0, goals_against=4, points=0  WHERE group_code='C' AND team_id='hai';

-- D组: 美国 6, 澳大利亚 3, 巴拉圭 3, 土耳其 0
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=6, goals_against=1, points=6  WHERE group_code='D' AND team_id='usa';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=2, goals_against=2, points=3  WHERE group_code='D' AND team_id='aus';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=2, goals_against=4, points=3  WHERE group_code='D' AND team_id='par';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=0, goals_against=3, points=0  WHERE group_code='D' AND team_id='tur';

-- E组: 德国 6, 科特迪瓦 3, 厄瓜多尔 1, 库拉索 1
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=9, goals_against=2, points=6  WHERE group_code='E' AND team_id='ger';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=2, goals_against=2, points=3  WHERE group_code='E' AND team_id='civ';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=0, goals_against=1, points=1  WHERE group_code='E' AND team_id='ecu';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=1, goals_against=7, points=1  WHERE group_code='E' AND team_id='cuw';

-- F组: 荷兰 4, 日本 4, 瑞典 3, 突尼斯 0
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=7, goals_against=3, points=4  WHERE group_code='F' AND team_id='ned';
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=6, goals_against=2, points=4  WHERE group_code='F' AND team_id='jpn';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=6, goals_against=6, points=3  WHERE group_code='F' AND team_id='swe';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=1, goals_against=9, points=0  WHERE group_code='F' AND team_id='tun';

-- G组: 埃及 4, 比利时 2, 伊朗 2, 新西兰 1
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=4, goals_against=2, points=4  WHERE group_code='G' AND team_id='egy';
UPDATE wc_group_standing SET played=2, wins=0, draws=2, losses=0, goals_for=1, goals_against=1, points=2  WHERE group_code='G' AND team_id='bel';
UPDATE wc_group_standing SET played=2, wins=0, draws=2, losses=0, goals_for=2, goals_against=2, points=2  WHERE group_code='G' AND team_id='irn';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=3, goals_against=5, points=1  WHERE group_code='G' AND team_id='nzl';

-- H组: 西班牙 4, 乌拉圭 2, 佛得角 2, 沙特 1
UPDATE wc_group_standing SET played=2, wins=1, draws=1, losses=0, goals_for=4, goals_against=0, points=4  WHERE group_code='H' AND team_id='esp';
UPDATE wc_group_standing SET played=2, wins=0, draws=2, losses=0, goals_for=3, goals_against=3, points=2  WHERE group_code='H' AND team_id='uru';
UPDATE wc_group_standing SET played=2, wins=0, draws=2, losses=0, goals_for=2, goals_against=2, points=2  WHERE group_code='H' AND team_id='cpv';
UPDATE wc_group_standing SET played=2, wins=0, draws=1, losses=1, goals_for=1, goals_against=5, points=1  WHERE group_code='H' AND team_id='ksa';

-- I组: 法国 6, 挪威 6, 塞内加尔 0, 伊拉克 0
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=6, goals_against=1, points=6  WHERE group_code='I' AND team_id='fra';
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=7, goals_against=3, points=6  WHERE group_code='I' AND team_id='nor';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=3, goals_against=6, points=0  WHERE group_code='I' AND team_id='sen';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=1, goals_against=7, points=0  WHERE group_code='I' AND team_id='irq';

-- J组: 阿根廷 6, 奥地利 3, 阿尔及利亚 3, 约旦 0
UPDATE wc_group_standing SET played=2, wins=2, draws=0, losses=0, goals_for=5, goals_against=0, points=6  WHERE group_code='J' AND team_id='arg';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=3, goals_against=3, points=3  WHERE group_code='J' AND team_id='aut';
UPDATE wc_group_standing SET played=2, wins=1, draws=0, losses=1, goals_for=2, goals_against=4, points=3  WHERE group_code='J' AND team_id='alg';
UPDATE wc_group_standing SET played=2, wins=0, draws=0, losses=2, goals_for=2, goals_against=5, points=0  WHERE group_code='J' AND team_id='jor';

-- K组: 哥伦比亚 3, 葡萄牙 1, 刚果(金) 1, 乌兹别克 0 (仅赛1场)
UPDATE wc_group_standing SET played=1, wins=1, draws=0, losses=0, goals_for=3, goals_against=1, points=3  WHERE group_code='K' AND team_id='col';
UPDATE wc_group_standing SET played=1, wins=0, draws=1, losses=0, goals_for=1, goals_against=1, points=1  WHERE group_code='K' AND team_id='por';
UPDATE wc_group_standing SET played=1, wins=0, draws=1, losses=0, goals_for=1, goals_against=1, points=1  WHERE group_code='K' AND team_id='cod';
UPDATE wc_group_standing SET played=1, wins=0, draws=0, losses=1, goals_for=1, goals_against=3, points=0  WHERE group_code='K' AND team_id='uzb';

-- L组: 英格兰 3, 加纳 3, 巴拿马 0, 克罗地亚 0 (仅赛1场)
UPDATE wc_group_standing SET played=1, wins=1, draws=0, losses=0, goals_for=4, goals_against=2, points=3  WHERE group_code='L' AND team_id='eng';
UPDATE wc_group_standing SET played=1, wins=1, draws=0, losses=0, goals_for=1, goals_against=0, points=3  WHERE group_code='L' AND team_id='gha';
UPDATE wc_group_standing SET played=1, wins=0, draws=0, losses=1, goals_for=0, goals_against=1, points=0  WHERE group_code='L' AND team_id='pan';
UPDATE wc_group_standing SET played=1, wins=0, draws=0, losses=1, goals_for=2, goals_against=4, points=0  WHERE group_code='L' AND team_id='cro';
