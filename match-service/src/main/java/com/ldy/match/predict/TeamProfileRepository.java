// Elo 数据及归一化范围
// attackScore 范围: 64~100 → attackIndex = (score-60)/40, clamp 0~1
// defenseScore 范围: 49~92  → defenseIndex = (score-45)/50, clamp 0~1
// recentForm = wins/20 (近20场胜率), 范围 0.2~0.8

package com.ldy.match.predict;

import java.util.HashMap;
import java.util.Map;

public class TeamProfileRepository {

    private static final Map<String, TeamProfile> store = new HashMap<>();

    static {
        // ===================== A组 =====================
        put("Mexico",        "墨西哥",    "A", 1832, 0.55, 78, 85);
        put("South Africa",  "南非",      "A", 1610, 0.50, 81, 79);
        put("South Korea",   "韩国",      "A", 1793, 0.60, 85, 76);
        put("Czech Republic","捷克",      "A", 1699, 0.55, 90, 68);

        // ===================== B组 =====================
        put("Canada",        "加拿大",    "B", 1762, 0.50, 80, 84);
        put("Bosnia and Herzegovina", "波黑", "B", 1594, 0.30, 78, 62);
        put("Qatar",         "卡塔尔",    "B", 1582, 0.20, 70, 49);
        put("Switzerland",   "瑞士",      "B", 1797, 0.40, 89, 68);

        // ===================== C组 =====================
        put("Brazil",        "巴西",      "C", 1911, 0.50, 83, 74);
        put("Morocco",       "摩洛哥",    "C", 1847, 0.80, 88, 92);
        put("Haiti",         "海地",      "C", 1627, 0.50, 92, 68);
        put("Scotland",      "苏格兰",    "C", 1706, 0.45, 79, 66);

        // ===================== D组 =====================
        put("United States", "美国",      "D", 1746, 0.50, 84, 60);
        put("Paraguay",      "巴拉圭",    "D", 1764, 0.45, 72, 77);
        put("Australia",     "澳大利亚",  "D", 1788, 0.55, 84, 80);
        put("Turkey",        "土耳其",    "D", 1792, 0.65, 92, 68);

        // ===================== E组 =====================
        put("Germany",       "德国",      "E", 1864, 0.65, 100, 73);
        put("Curaçao",       "库拉索",    "E", 1529, 0.45, 90, 72);
        put("Ivory Coast",   "科特迪瓦",  "E", 1726, 0.65, 86, 87);
        put("Ecuador",       "厄瓜多尔",  "E", 1846, 0.35, 64, 91);

        // ===================== F组 =====================
        put("Netherlands",   "荷兰",      "F", 1862, 0.45, 100, 73);
        put("Japan",         "日本",      "F", 1855, 0.70, 100, 88);
        put("Sweden",        "瑞典",      "F", 1690, 0.50, 89, 59);
        put("Tunisia",       "突尼斯",    "F", 1689, 0.50, 87, 79);

        // ===================== G组 =====================
        put("Belgium",       "比利时",    "G", 1832, 0.45, 100, 70);
        put("Egypt",         "埃及",      "G", 1729, 0.50, 71, 82);
        put("Iran",          "伊朗",      "G", 1809, 0.60, 85, 80);
        put("New Zealand",   "新西兰",    "G", 1648, 0.45, 100, 69);

        // ===================== H组 =====================
        put("Spain",         "西班牙",    "H", 1988, 0.65, 100, 74);
        put("Cape Verde",    "佛得角",    "H", 1618, 0.40, 76, 74);
        put("Saudi Arabia",  "沙特",      "H", 1642, 0.40, 70, 67);
        put("Uruguay",       "乌拉圭",    "H", 1834, 0.25, 64, 79);

        // ===================== I组 =====================
        put("France",        "法国",      "I", 1945, 0.65, 94, 70);
        put("Senegal",       "塞内加尔",  "I", 1802, 0.70, 96, 81);
        put("Iraq",          "伊拉克",    "I", 1698, 0.50, 69, 74);
        put("Norway",        "挪威",      "I", 1763, 0.70, 100, 76);

        // ===================== J组 =====================
        put("Argentina",     "阿根廷",    "J", 1990, 0.70, 91, 86);
        put("Algeria",       "阿尔及利亚","J", 1777, 0.70, 90, 85);
        put("Austria",       "奥地利",    "J", 1748, 0.60, 96, 81);
        put("Jordan",        "约旦",      "J", 1678, 0.40, 83, 64);

        // ===================== K组 =====================
        put("Portugal",      "葡萄牙",    "K", 1893, 0.55, 97, 74);
        put("DR Congo",      "刚果(金)",  "K", 1664, 0.65, 76, 85);
        put("Uzbekistan",    "乌兹别克斯坦","K",1734, 0.45, 72, 82);
        put("Colombia",      "哥伦比亚",  "K", 1877, 0.40, 86, 68);

        // ===================== L组 =====================
        put("England",       "英格兰",    "L", 1890, 0.75, 98, 88);
        put("Croatia",       "克罗地亚",  "L", 1840, 0.55, 92, 74);
        put("Ghana",         "加纳",      "L", 1592, 0.30, 78, 72);
        put("Panama",        "巴拿马",    "L", 1736, 0.55, 86, 73);
    }

    private static void put(String en, String zh, String g, double elo, double form, int attackScore, int defenseScore) {
        double attIdx = clamp((attackScore - 60.0) / 40.0, 0.0, 1.0);
        double defIdx = clamp((defenseScore - 45.0) / 50.0, 0.0, 1.0);
        TeamProfile p = new TeamProfile(en, elo, form, attIdx, defIdx, g);
        store.put(en.toLowerCase(), p);
        store.put(zh, p);
    }

    public static TeamProfile get(String name) {
        TeamProfile p = store.get(name.toLowerCase());
        if (p != null) return p;
        p = store.get(name);
        return p;
    }

    public static TeamProfile getOrDefault(String name) {
        TeamProfile p = get(name);
        return p != null ? p : new TeamProfile(name, 1700, 0.55, 0.65, 0.65);
    }

    public static java.util.Collection<TeamProfile> getAll() {
        return store.values();
    }

    // ---- head-to-head (key rivalries) ----
    // effectiveSample uses 2.5-year half-life decay on meeting dates.
    // weightedHomeScore is the time-decayed win rate from teamA's perspective.

    private static final java.util.Map<String, HeadToHead> h2hStore = new java.util.HashMap<>();
    static {
        h2h("Brazil",     "Argentina",    0.52, 3.8, 3, 2, 2, 7);
        h2h("France",     "Brazil",       0.55, 2.1, 2, 1, 1, 4);
        h2h("Germany",    "Argentina",    0.48, 4.0, 2, 2, 3, 7);
        h2h("Germany",    "Brazil",       0.38, 1.5, 1, 1, 2, 4);
        h2h("Netherlands","Argentina",    0.42, 2.5, 1, 1, 2, 4);
        h2h("Spain",      "Germany",      0.55, 2.8, 2, 1, 1, 4);
        h2h("England",    "Argentina",    0.45, 3.2, 2, 2, 2, 6);
        h2h("France",     "Germany",      0.52, 3.0, 2, 1, 2, 5);
        h2h("England",    "Germany",      0.42, 3.5, 2, 1, 3, 6);
        h2h("Portugal",   "Spain",        0.38, 4.2, 2, 3, 4, 9);
        h2h("France",     "Spain",        0.48, 3.0, 2, 1, 2, 5);
        h2h("England",    "France",       0.40, 2.5, 1, 1, 2, 4);
        h2h("Netherlands","Germany",      0.35, 3.8, 2, 2, 4, 8);
        h2h("Uruguay",    "Brazil",       0.28, 2.8, 1, 1, 3, 5);
        h2h("Croatia",    "England",      0.45, 2.0, 1, 1, 1, 3);
    }

    private static void h2h(String a, String b, double ws, double es,
                            int hw, int d, int aw, int m) {
        String key = h2hKey(a, b);
        String desc = a + " vs " + b + "：历史交锋 " + m + " 次，"
                + a + " " + hw + " 胜 " + d + " 平 " + aw + " 负（有效样本量 " + String.format("%.1f", es) + "）";
        h2hStore.put(key, new HeadToHead(ws, es, hw, d, aw, m, desc));
    }

    private static String h2hKey(String a, String b) {
        return a.compareTo(b) < 0 ? a + "::" + b : b + "::" + a;
    }

    public static HeadToHead getHeadToHead(TeamProfile a, TeamProfile b) {
        HeadToHead h = h2hStore.get(h2hKey(a.getName(), b.getName()));
        if (h != null) {
            boolean aIsFirst = h2hKey(a.getName(), b.getName()).startsWith(a.getName());
            if (!aIsFirst) {
                // flip perspective
                return new HeadToHead(1.0 - h.weightedHomeScore, h.effectiveSample,
                        h.awayWins, h.draws, h.homeWins, h.meetings, h.description);
            }
        }
        return h;
    }

    public static String groupOf(TeamProfile p) {
        return p.getGroup() != null ? p.getGroup() : "?";
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
