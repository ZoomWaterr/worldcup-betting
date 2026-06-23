package com.ldy.match.predict;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Dark horse detection — evaluates non-favourite teams in each group by:
 *   expected group points  45%
 *   stronger‑non‑loss      25%
 *   recent form            15%
 *   defensive strength     15%
 *
 * Returns a ranked list of DarkHorseEntry per group, sorted by index descending.
 */
public class DarkHorseDetector {

    public static List<DarkHorseEntry> detect() {
        List<TeamProfile> all = new ArrayList<>(TeamProfileRepository.getAll());
        // Group by first letter of group (A-L) — we use a simple grouping map
        java.util.Map<String, List<TeamProfile>> groups = all.stream()
                .collect(Collectors.groupingBy(TeamProfileRepository::groupOf));

        List<DarkHorseEntry> result = new ArrayList<>();

        for (java.util.Map.Entry<String, List<TeamProfile>> e : groups.entrySet()) {
            String groupName = e.getKey();
            List<TeamProfile> members = e.getValue();
            if (members.size() < 2) continue;

            double maxElo = members.stream().mapToDouble(TeamProfile::getEloRating).max().orElse(1800);

            for (TeamProfile t : members) {
                if (t.getEloRating() >= maxElo) continue; // skip favourite

                List<TeamProfile> opponents = members.stream()
                        .filter(o -> !o.getName().equals(t.getName()))
                        .collect(Collectors.toList());

                double expectedPoints = 0;
                double strongerNonLossSum = 0;
                int strongerCount = 0;

                for (TeamProfile opp : opponents) {
                    PredictionResult pr = EloPredictor.predict(t.getName(), opp.getName());
                    expectedPoints += pr.getWinA() * 3 + pr.getDraw() * 1;
                    if (opp.getEloRating() > t.getEloRating()) {
                        strongerNonLossSum += pr.getWinA() + pr.getDraw();
                        strongerCount++;
                    }
                }

                double strongerNonLoss = strongerCount > 0
                        ? strongerNonLossSum / strongerCount * 100
                        : 50;

                double expectedPointsScore = EloPredictor.clamp(expectedPoints / 6.0 * 100, 0, 100);
                double form = t.getRecentForm() * 100;
                double defense = t.getDefenseIndex() * 100;

                int index = (int) Math.round(
                        expectedPointsScore * 0.45 + strongerNonLoss * 0.25 + form * 0.15 + defense * 0.15);

                String strongestSignal;
                if (defense >= 70) strongestSignal = "防守韧性 " + Math.round(defense);
                else if (form >= 55) strongestSignal = "近期超预期状态 " + Math.round(form);
                else strongestSignal = "对强队不败概率 " + Math.round(strongerNonLoss) + "%";

                String reason = strongestSignal + "，小组预期积分 " + String.format("%.1f", expectedPoints);

                result.add(new DarkHorseEntry(
                        t.getName(), groupName, index,
                        Math.round(expectedPoints * 10) / 10.0,
                        (int) Math.round(strongerNonLoss), reason));
            }
        }

        result.sort(Comparator.comparingInt(DarkHorseEntry::getIndex).reversed());
        return result;
    }

    /* ---------- entry ---------- */
    public static class DarkHorseEntry {
        private String teamName;
        private String group;
        private int index;              // 0–100
        private double expectedPoints;  // expected group-stage points
        private int strongerNonLoss;    // probability (%) of not losing to stronger opponents
        private String reason;

        public DarkHorseEntry() {}
        public DarkHorseEntry(String teamName, String group, int index,
                              double expectedPoints, int strongerNonLoss, String reason) {
            this.teamName = teamName; this.group = group; this.index = index;
            this.expectedPoints = expectedPoints; this.strongerNonLoss = strongerNonLoss;
            this.reason = reason;
        }
        public String getTeamName() { return teamName; }
        public void setTeamName(String teamName) { this.teamName = teamName; }
        public String getGroup() { return group; }
        public void setGroup(String group) { this.group = group; }
        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        public double getExpectedPoints() { return expectedPoints; }
        public void setExpectedPoints(double expectedPoints) { this.expectedPoints = expectedPoints; }
        public int getStrongerNonLoss() { return strongerNonLoss; }
        public void setStrongerNonLoss(int strongerNonLoss) { this.strongerNonLoss = strongerNonLoss; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
