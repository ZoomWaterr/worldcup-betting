// ===== 2026 世界杯 48 队 emoji 国旗映射 =====
const FLAGS = {
  // A 组
  "Mexico": "🇲🇽", "South Africa": "🇿🇦",
  "South Korea": "🇰🇷", "Czech Republic": "🇨🇿",
  // B 组
  "Canada": "🇨🇦", "Switzerland": "🇨🇭",
  "Qatar": "🇶🇦", "Bosnia": "🇧🇦",
  // C 组
  "Brazil": "🇧🇷", "Morocco": "🇲🇦",
  "Scotland": "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "Haiti": "🇭🇹",
  // D 组
  "USA": "🇺🇸", "Paraguay": "🇵🇾",
  "Australia": "🇦🇺", "Turkey": "🇹🇷",
  // E 组
  "Germany": "🇩🇪", "Curacao": "🇨🇼",
  "Ivory Coast": "🇨🇮", "Ecuador": "🇪🇨",
  // F 组
  "Netherlands": "🇳🇱", "Japan": "🇯🇵",
  "Tunisia": "🇹🇳", "Sweden": "🇸🇪",
  // G 组
  "Belgium": "🇧🇪", "Egypt": "🇪🇬",
  "Iran": "🇮🇷", "New Zealand": "🇳🇿",
  // H 组
  "Spain": "🇪🇸", "Cape Verde": "🇨🇻",
  "Saudi Arabia": "🇸🇦", "Uruguay": "🇺🇾",
  // I 组（死亡之组）
  "France": "🇫🇷", "Senegal": "🇸🇳",
  "Norway": "🇳🇴", "Iraq": "🇮🇶",
  // J 组
  "Argentina": "🇦🇷", "Algeria": "🇩🇿",
  "Austria": "🇦🇹", "Jordan": "🇯🇴",
  // K 组
  "Portugal": "🇵🇹", "Colombia": "🇨🇴",
  "Uzbekistan": "🇺🇿", "DR Congo": "🇨🇩",
  // L 组
  "England": "🏴󠁧󠁢󠁥󠁮󠁧󠁿", "Croatia": "🇭🇷",
  "Ghana": "🇬🇭", "Panama": "🇵🇦"
};

// ===== 中文队名映射 =====
const TEAM_CN = {
  "Mexico":"墨西哥", "South Africa":"南非", "South Korea":"韩国", "Czech Republic":"捷克",
  "Canada":"加拿大", "Switzerland":"瑞士", "Qatar":"卡塔尔", "Bosnia":"波黑",
  "Brazil":"巴西", "Morocco":"摩洛哥", "Scotland":"苏格兰", "Haiti":"海地",
  "USA":"美国", "Paraguay":"巴拉圭", "Australia":"澳大利亚", "Turkey":"土耳其",
  "Germany":"德国", "Curacao":"库拉索", "Ivory Coast":"科特迪瓦", "Ecuador":"厄瓜多尔",
  "Netherlands":"荷兰", "Japan":"日本", "Tunisia":"突尼斯", "Sweden":"瑞典",
  "Belgium":"比利时", "Egypt":"埃及", "Iran":"伊朗", "New Zealand":"新西兰",
  "Spain":"西班牙", "Cape Verde":"佛得角", "Saudi Arabia":"沙特阿拉伯", "Uruguay":"乌拉圭",
  "France":"法国", "Senegal":"塞内加尔", "Norway":"挪威", "Iraq":"伊拉克",
  "Argentina":"阿根廷", "Algeria":"阿尔及利亚", "Austria":"奥地利", "Jordan":"约旦",
  "Portugal":"葡萄牙", "Colombia":"哥伦比亚", "Uzbekistan":"乌兹别克斯坦", "DR Congo":"刚果",
  "England":"英格兰", "Croatia":"克罗地亚", "Ghana":"加纳", "Panama":"巴拿马"
};

// ===== TEAMS 聚合对象 =====
const TEAMS = Object.fromEntries(
  Object.keys(FLAGS).map((name) => [
    name,
    { name, cn: TEAM_CN[name] || name, flag: FLAGS[name] }
  ])
);

// ===== 国旗图片资源路径 (SVG fallback) =====
const FLAG_ASSET_BASE = './assets/flags/twemoji';
const FLAG_ASSET_CODES = {
  England: '1f3f4-e0067-e0062-e0065-e006e-e0067-e007f',
  Scotland: '1f3f4-e0067-e0062-e0073-e0063-e0074-e007f'
};

function emojiAssetCode(name) {
  if (FLAG_ASSET_CODES[name]) return FLAG_ASSET_CODES[name];
  return Array.from(FLAGS[name] || '🏳')
    .map((char) => char.codePointAt(0).toString(16))
    .join('-');
}

function flagImageUrl(name) {
  return `${FLAG_ASSET_BASE}/${emojiAssetCode(name)}.svg`;
}

// ===== 渲染辅助函数（Twemoji SVG 图片版，Windows 兼容）=====
function teamDisplay(name, size = 'normal') {
  const flag = FLAGS[name] || '🏳';
  const cn = TEAM_CN[name] || name;
  const dimension = size === 'large' ? '1.55em' : '1.28em';
  return `<span class="team-display"><img class="team-display-flag" src="${flagImageUrl(name)}" alt="${flag}" style="width:${dimension};height:${dimension}" loading="lazy" decoding="async" onerror="this.replaceWith(document.createTextNode(this.alt))"> <span>${cn}</span></span>`;
}

// ===== 爆冷风险计算 =====
function calcUpsetRisk(win_a, win_b) {
  const underdog = Math.min(win_a, win_b);
  if (underdog > 0.35) return { level: 'high', text: `🔥 爆冷 ${Math.round(underdog*100)}%` };
  if (underdog > 0.20) return { level: 'mid',  text: `⚡ 爆冷 ${Math.round(underdog*100)}%` };
  return { level: 'low', text: `稳定` };
}

// ===== 胜率条动画入场 =====
function animateOddsBars() {
  document.querySelectorAll('.odds-segment').forEach(seg => {
    const target = seg.dataset.target;
    if (target) {
      setTimeout(() => { seg.style.width = target; }, 100);
    }
  });
}

// 挂载到全局
Object.assign(window, {
  FLAGS, TEAM_CN, TEAMS,
  FLAG_ASSET_BASE, FLAG_ASSET_CODES,
  flagImageUrl, teamDisplay,
  calcUpsetRisk, animateOddsBars
});
