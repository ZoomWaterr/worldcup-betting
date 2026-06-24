// ISO 3166-1 alpha-2 → emoji 国旗 codepoint 文件名
function isoFlagCode(code: string): string {
  const OFFSET = 0x1F1E6 - 'A'.codePointAt(0)!;
  return code.toUpperCase().split('').map(c =>
    (c.codePointAt(0)! + OFFSET).toString(16)
  ).join('-');
}

// 每支球队 → twemoji SVG 文件名（不含扩展名）
const TEAM_FLAG_CODE: Record<string, string> = {
  // ===== 中文名 =====
  '墨西哥': isoFlagCode('MX'), '南非': isoFlagCode('ZA'), '巴西': isoFlagCode('BR'),
  '阿根廷': isoFlagCode('AR'), '法国': isoFlagCode('FR'), '德国': isoFlagCode('DE'),
  '西班牙': isoFlagCode('ES'), '葡萄牙': isoFlagCode('PT'), '荷兰': isoFlagCode('NL'),
  '比利时': isoFlagCode('BE'), '克罗地亚': isoFlagCode('HR'), '摩洛哥': isoFlagCode('MA'),
  '日本': isoFlagCode('JP'), '韩国': isoFlagCode('KR'), '澳大利亚': isoFlagCode('AU'),
  '美国': isoFlagCode('US'), '加拿大': isoFlagCode('CA'), '沙特阿拉伯': isoFlagCode('SA'),
  '伊朗': isoFlagCode('IR'), '塞内加尔': isoFlagCode('SN'), '喀麦隆': isoFlagCode('CM'),
  '厄瓜多尔': isoFlagCode('EC'), '乌拉圭': isoFlagCode('UY'), '波兰': isoFlagCode('PL'),
  '瑞士': isoFlagCode('CH'), '丹麦': isoFlagCode('DK'), '突尼斯': isoFlagCode('TN'),
  '哥斯达黎加': isoFlagCode('CR'), '加纳': isoFlagCode('GH'), '卡塔尔': isoFlagCode('QA'),
  '塞尔维亚': isoFlagCode('RS'), '捷克': isoFlagCode('CZ'), '挪威': isoFlagCode('NO'),
  '伊拉克': isoFlagCode('IQ'), '哥伦比亚': isoFlagCode('CO'), '乌兹别克斯坦': isoFlagCode('UZ'),
  '刚果民主共和国': isoFlagCode('CD'), '刚果': isoFlagCode('CD'),
  // 新增
  '苏格兰': '1f3f4-e0067-e0062-e0073-e0063-e0074-e007f',
  '英格兰': '1f3f4-e0067-e0062-e0065-e006e-e0067-e007f',
  '海地': isoFlagCode('HT'), '波黑': isoFlagCode('BA'), '巴拉圭': isoFlagCode('PY'),
  '土耳其': isoFlagCode('TR'), '库拉索': isoFlagCode('CW'), '科特迪瓦': isoFlagCode('CI'),
  '瑞典': isoFlagCode('SE'), '埃及': isoFlagCode('EG'), '新西兰': isoFlagCode('NZ'),
  '佛得角': isoFlagCode('CV'), '阿尔及利亚': isoFlagCode('DZ'), '奥地利': isoFlagCode('AT'),
  '约旦': isoFlagCode('JO'), '巴拿马': isoFlagCode('PA'),

  // ===== 英文名 =====
  'Mexico': isoFlagCode('MX'), 'South Africa': isoFlagCode('ZA'), 'Brazil': isoFlagCode('BR'),
  'Argentina': isoFlagCode('AR'), 'France': isoFlagCode('FR'), 'Germany': isoFlagCode('DE'),
  'Spain': isoFlagCode('ES'), 'Portugal': isoFlagCode('PT'), 'Netherlands': isoFlagCode('NL'),
  'Belgium': isoFlagCode('BE'), 'Croatia': isoFlagCode('HR'), 'Morocco': isoFlagCode('MA'),
  'Japan': isoFlagCode('JP'), 'South Korea': isoFlagCode('KR'), 'Australia': isoFlagCode('AU'),
  'USA': isoFlagCode('US'), 'United States': isoFlagCode('US'), 'Canada': isoFlagCode('CA'),
  'Saudi Arabia': isoFlagCode('SA'), 'Iran': isoFlagCode('IR'), 'Senegal': isoFlagCode('SN'),
  'Cameroon': isoFlagCode('CM'), 'Ecuador': isoFlagCode('EC'), 'Uruguay': isoFlagCode('UY'),
  'Poland': isoFlagCode('PL'), 'Switzerland': isoFlagCode('CH'), 'Denmark': isoFlagCode('DK'),
  'Tunisia': isoFlagCode('TN'), 'Costa Rica': isoFlagCode('CR'), 'Ghana': isoFlagCode('GH'),
  'Qatar': isoFlagCode('QA'), 'Serbia': isoFlagCode('RS'), 'Czech Republic': isoFlagCode('CZ'),
  'Norway': isoFlagCode('NO'), 'Iraq': isoFlagCode('IQ'), 'Colombia': isoFlagCode('CO'),
  'Uzbekistan': isoFlagCode('UZ'), 'DR Congo': isoFlagCode('CD'),
  // 新增
  'Scotland': '1f3f4-e0067-e0062-e0073-e0063-e0074-e007f',
  'England': '1f3f4-e0067-e0062-e0065-e006e-e0067-e007f',
  'Haiti': isoFlagCode('HT'), 'Bosnia': isoFlagCode('BA'), 'Paraguay': isoFlagCode('PY'),
  'Turkey': isoFlagCode('TR'), 'Curacao': isoFlagCode('CW'), 'Ivory Coast': isoFlagCode('CI'),
  'Sweden': isoFlagCode('SE'), 'Egypt': isoFlagCode('EG'), 'New Zealand': isoFlagCode('NZ'),
  'Cape Verde': isoFlagCode('CV'), 'Algeria': isoFlagCode('DZ'), 'Austria': isoFlagCode('AT'),
  'Jordan': isoFlagCode('JO'), 'Panama': isoFlagCode('PA'),
};

// 本地国旗 SVG 路径（/assets/flags/twemoji/ 目录，零网络依赖）
export function getFlagUrl(teamName: string): string {
  const code = TEAM_FLAG_CODE[teamName];
  return code ? `/assets/flags/twemoji/${code}.svg` : '';
}

// 英文名 → 中文名映射
const NAME_ZH_MAP: Record<string, string> = {
  'Mexico': '墨西哥', 'South Africa': '南非', 'Brazil': '巴西', 'Argentina': '阿根廷',
  'France': '法国', 'Germany': '德国', 'England': '英格兰', 'Spain': '西班牙',
  'Portugal': '葡萄牙', 'Netherlands': '荷兰', 'Belgium': '比利时', 'Croatia': '克罗地亚',
  'Morocco': '摩洛哥', 'Japan': '日本', 'South Korea': '韩国', 'Australia': '澳大利亚',
  'USA': '美国', 'United States': '美国', 'Canada': '加拿大', 'Saudi Arabia': '沙特阿拉伯',
  'Iran': '伊朗', 'Senegal': '塞内加尔', 'Cameroon': '喀麦隆', 'Ecuador': '厄瓜多尔',
  'Uruguay': '乌拉圭', 'Poland': '波兰', 'Switzerland': '瑞士', 'Denmark': '丹麦',
  'Tunisia': '突尼斯', 'Costa Rica': '哥斯达黎加', 'Ghana': '加纳', 'Qatar': '卡塔尔',
  'Serbia': '塞尔维亚', 'Czech Republic': '捷克', 'Norway': '挪威', 'Iraq': '伊拉克',
  'Colombia': '哥伦比亚', 'Uzbekistan': '乌兹别克斯坦', 'DR Congo': '刚果民主共和国',
  'Scotland': '苏格兰', 'Haiti': '海地', 'Bosnia': '波黑', 'Paraguay': '巴拉圭',
  'Turkey': '土耳其', 'Curacao': '库拉索', 'Ivory Coast': '科特迪瓦', 'Sweden': '瑞典',
  'Egypt': '埃及', 'New Zealand': '新西兰', 'Cape Verde': '佛得角', 'Algeria': '阿尔及利亚',
  'Austria': '奥地利', 'Jordan': '约旦', 'Panama': '巴拿马',
};

export function getChineseName(name: string): string {
  return NAME_ZH_MAP[name] || name;
}

// 导出供其他模块使用
export { TEAM_FLAG_CODE, NAME_ZH_MAP };
