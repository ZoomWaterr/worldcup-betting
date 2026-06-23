package com.ldy.match.predict;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Poisson-based score distribution prediction.
 *
 * Uses two independent Poisson distributions (one per team's expected goals)
 * to generate a 6×6 probability matrix (0–5 goals each).  Selects the best
 * score for each outcome (home win / draw / away win) weighted by the overall
 * win/draw/lose probabilities from the 4-factor predictor.
 */
public class ScorePredictor {

    private static final int MAX_GOALS = 5;

    public static void attachScorePrediction(PredictionResult base, TeamProfile a, TeamProfile b) {
        double eloDiff = a.getEloRating() - b.getEloRating();

        // expected goals from Elo + matchup (same formula as the reference project)
        double homeMatchup = a.getAttackIndex() - b.getDefenseIndex();
        double awayMatchup = b.getAttackIndex() - a.getDefenseIndex();

        double expHome = EloPredictor.clamp(
                1.32 + homeMatchup * 0.018 + eloDiff / 900.0, 0.35, 3.4);
        double expAway = EloPredictor.clamp(
                1.12 + awayMatchup * 0.018 - eloDiff / 900.0, 0.30, 3.2);

        // outcome weights from the base prediction
        double wHome = base.getWinA();
        double wDraw = base.getDraw();
        double wAway = base.getWinB();

        List<Candidate> candidates = new ArrayList<>();

        for (int hg = 0; hg <= MAX_GOALS; hg++) {
            for (int ag = 0; ag <= MAX_GOALS; ag++) {
                double p = poisson(expHome, hg) * poisson(expAway, ag);
                String outcome = hg > ag ? "home" : hg < ag ? "away" : "draw";
                double outcomeWeight = hg > ag ? wHome : hg < ag ? wAway : wDraw;
                candidates.add(new Candidate(outcome, hg, ag, p, p * Math.sqrt(outcomeWeight)));
            }
        }

        // best per outcome
        PredictionResult.ScoreScenario[] scenarios = new PredictionResult.ScoreScenario[3];
        String[] outcomes = {"home", "draw", "away"};
        String[] labels = {a.getName() + "胜", "平局", b.getName() + "胜"};
        for (int i = 0; i < 3; i++) {
            final String oc = outcomes[i];
            Candidate best = candidates.stream()
                    .filter(c -> c.outcome.equals(oc))
                    .max(Comparator.comparingDouble(c -> c.rankScore))
                    .orElse(null);
            if (best != null) {
                int prob = Math.max(1, (int) Math.round(best.probability * 100));
                scenarios[i] = new PredictionResult.ScoreScenario(oc, labels[i],
                        best.homeGoals, best.awayGoals, prob, false);
            }
        }
        // mark recommended
        PredictionResult.ScoreScenario recommended = null;
        double bestRank = -1;
        for (PredictionResult.ScoreScenario s : scenarios) {
            if (s == null) continue;
            Candidate c = candidates.stream()
                    .filter(x -> x.outcome.equals(s.getOutcome()))
                    .max(Comparator.comparingDouble(x -> x.rankScore)).orElse(null);
            if (c != null && c.rankScore > bestRank) {
                bestRank = c.rankScore;
                recommended = s;
            }
        }
        if (recommended != null) recommended.setRecommended(true);

        base.setExpectedHomeGoals(EloPredictor.round2(expHome));
        base.setExpectedAwayGoals(EloPredictor.round2(expAway));
        base.setScoreScenarios(scenarios);
    }

    /* Poisson probability mass function */
    private static double poisson(double lambda, int k) {
        if (k < 0) return 0;
        double logP = -lambda + k * Math.log(lambda);
        // log factorial
        double logFact = 0;
        for (int i = 2; i <= k; i++) logFact += Math.log(i);
        return Math.exp(logP - logFact);
    }

    /* ---- internal candidate ---- */
    private static class Candidate {
        final String outcome;
        final int homeGoals;
        final int awayGoals;
        final double probability;
        final double rankScore;

        Candidate(String outcome, int hg, int ag, double p, double rs) {
            this.outcome = outcome;
            this.homeGoals = hg;
            this.awayGoals = ag;
            this.probability = p;
            this.rankScore = rs;
        }
    }
}
