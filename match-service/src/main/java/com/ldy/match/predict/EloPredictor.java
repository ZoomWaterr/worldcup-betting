package com.ldy.match.predict;

/**
 * 4-factor weighted prediction engine — inspired by the world-cup-2026-lab model.
 *
 * Factors (weights normalised to 100):
 *   elo     (50) — long‑term strength via Elo logistic
 *   form    (20) — opponent‑adjusted recent form, bounded log‑odds shift
 *   matchup (15) — attack‑defence cross‑comparison, bounded log‑odds shift
 *   history (15) — head‑to‑head record with shrinkage toward 0.5
 *
 * Each factor is applied as a bounded log‑odds adjustment so that weak‑opponent
 * streaks cannot overwhelm long‑term strength.
 *
 * Draw rate is dynamic: max(0.18, 0.29 – |rawHome – 0.5| * 0.2).
 * Confidence combines Elo‑form agreement and data coverage.
 * Upset risk is numeric (0‑100) rather than three coarse buckets.
 */
public class EloPredictor {

    /* ---------- weights (sum = 100) ---------- */
    private static final double W_ELO     = 50.0;
    private static final double W_FORM    = 20.0;
    private static final double W_MATCHUP = 15.0;
    private static final double W_HISTORY = 15.0;
    private static final double TOTAL_W   = W_ELO + W_FORM + W_MATCHUP + W_HISTORY;

    /* normalised multipliers — each factor is scaled by w_i / default_weight */
    private static final double ELO_SCALE     = (W_ELO     / TOTAL_W) / (W_ELO     / 100.0);
    private static final double FORM_SCALE    = (W_FORM    / TOTAL_W) / (W_FORM    / 100.0);
    private static final double MATCHUP_SCALE = (W_MATCHUP / TOTAL_W) / (W_MATCHUP / 100.0);
    private static final double HISTORY_SCALE = (W_HISTORY / TOTAL_W) / (W_HISTORY / 100.0);

    /* ---------- public API ---------- */

    public static PredictionResult predict(String teamAName, String teamBName) {
        TeamProfile a = TeamProfileRepository.getOrDefault(teamAName);
        TeamProfile b = TeamProfileRepository.getOrDefault(teamBName);
        PredictionResult result = predict(a, b, TeamProfileRepository.getHeadToHead(a, b));
        result.setTeamAName(teamAName);
        result.setTeamBName(teamBName);
        return result;
    }

    public static PredictionResult predict(TeamProfile a, TeamProfile b, HeadToHead h2h) {
        // 1 — Elo logistic (long‑term strength)
        double eloDiff = a.getEloRating() - b.getEloRating();
        double eloHome = logistic(eloDiff);

        // 2 — recent form adjustment (bounded ±0.14)
        double formDiff = a.getRecentForm() - b.getRecentForm();
        double formAdj = clamp(formDiff * 0.005, -0.14, 0.14) * FORM_SCALE;

        // 3 — attack‑defence matchup (bounded ±0.10)
        double matchupDiff = a.getAttackIndex() - b.getDefenseIndex()
                           - (b.getAttackIndex() - a.getDefenseIndex());
        double matchupAdj = clamp(matchupDiff * 0.10, -0.10, 0.10) * MATCHUP_SCALE;

        // 4 — head‑to‑head history (bounded ±0.06)
        double historicalHome;
        double historyReliability;
        if (h2h != null && h2h.effectiveSample > 0) {
            historyReliability = h2h.effectiveSample / (h2h.effectiveSample + 1.5);
            historicalHome = 0.5 + (h2h.weightedHomeScore - 0.5) * historyReliability;
        } else {
            historicalHome = 0.5;
            historyReliability = 0;
        }
        double historyAdj = clamp((historicalHome - 0.5) * 0.6, -0.06, 0.06) * HISTORY_SCALE;

        // combine in logit space
        double rawHome = sigmoid(logit(eloHome) * ELO_SCALE + formAdj + matchupAdj + historyAdj);

        // dynamic draw rate
        double drawRate = Math.max(0.18, 0.29 - Math.abs(rawHome - 0.5) * 0.2);
        double remaining = 1.0 - drawRate;
        double winA = Math.min(0.82, Math.max(0.08, rawHome * remaining));
        double winB = remaining - winA;

        // confidence: Elo‑form agreement (18 pts) + data coverage (8 pts)
        boolean modelsAgree = (formDiff >= 0) == (eloHome > 0.5);
        double agreement = modelsAgree ? 1.0 : 0.5;
        double dataCoverage = historyReliability; // 0‑1 from H2H reliability
        int confidence = (int) clamp(52 + agreement * 18 + dataCoverage * 8, 52, 88);

        // upset risk (numeric 0‑100)
        int upsetRisk = (int) Math.round(Math.min(winA, winB) * 100 + drawRate * 45);

        // ----- build factors for explainability -----
        PredictionResult.Factor[] factors = new PredictionResult.Factor[4];
        factors[0] = new PredictionResult.Factor("elo", "长期实力",
                a.getName() + " Elo " + a.getEloRating() + " · " + b.getName() + " Elo " + b.getEloRating(),
                "Elo 差 " + Math.abs((int) eloDiff) + " 分，不考虑其他因素时 "
                        + a.getName() + " 基础优势约 " + Math.round(eloHome * 100) + "%");
        factors[1] = new PredictionResult.Factor("form", "近期状态",
                "已按对手强度校正：" + a.getName() + " " + round2(a.getRecentForm())
                        + " · " + b.getName() + " " + round2(b.getRecentForm()),
                "近期状态使用有界对数几率修正，避免弱队连胜数据淹没长期实力");
        factors[2] = new PredictionResult.Factor("matchup", "攻防匹配",
                a.getName() + " 攻" + round2(a.getAttackIndex()) + "/守" + round2(a.getDefenseIndex())
                        + " · " + b.getName() + " 攻" + round2(b.getAttackIndex()) + "/守" + round2(b.getDefenseIndex()),
                "攻防交叉对比，判断一队攻击特点是否能突破另一队防线");
        factors[3] = new PredictionResult.Factor("history", "历史交锋",
                h2h != null ? h2h.description : "暂无直接交锋记录，回归整体实力",
                h2h != null
                        ? "有效样本量 " + round2(h2h.effectiveSample) + "，已向整体实力收缩以避免过拟合"
                        : "两队无可用直接交锋，此项保持中性不影响预测");

        PredictionResult r = new PredictionResult();
        r.setTeamAName(a.getName());
        r.setTeamBName(b.getName());
        r.setWinA(round2(winA));
        r.setDraw(round2(drawRate));
        r.setWinB(round2(winB));
        r.setConfidence(confidence);
        r.setUpsetRisk(upsetRisk);
        r.setFactors(factors);

        // attach Poisson score prediction
        ScorePredictor.attachScorePrediction(r, a, b);

        return r;
    }

    /* ---------- math helpers ---------- */

    static double logistic(double diff) {
        return 1.0 / (1.0 + Math.pow(10.0, -diff / 400.0));
    }

    static double logit(double p) {
        return Math.log(p / (1.0 - p));
    }

    static double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /* ---- Elo learning update ---- */

    private static final double K_FACTOR = 22.0;

    /**
     * Update Elo ratings after a match is settled.
     * K=22, tournament importance multiplier = 1.0 for group stage (default).
     */
    public static void updateElo(String teamAName, String teamBName, Integer winner) {
        TeamProfile a = TeamProfileRepository.getOrDefault(teamAName);
        TeamProfile b = TeamProfileRepository.getOrDefault(teamBName);

        double expectedA = logistic(a.getEloRating() - b.getEloRating());
        double actualA = winner == 1 ? 1.0 : (winner == 0 ? 0.5 : 0.0);

        double delta = K_FACTOR * (actualA - expectedA);
        a.setEloRating(a.getEloRating() + delta);
        b.setEloRating(b.getEloRating() - delta);
    }
}
