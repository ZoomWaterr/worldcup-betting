package com.ldy.match.predict;

public class PredictionResult {
    private String teamAName;
    private String teamBName;
    private double winA;
    private double draw;
    private double winB;
    private int confidence;
    private int upsetRisk;           // 0-100 numeric
    private Factor[] factors;        // explainability breakdown
    // ---- Score prediction fields (populated by ScorePredictor) ----
    private double expectedHomeGoals;
    private double expectedAwayGoals;
    private ScoreScenario[] scoreScenarios;

    public PredictionResult() {}

    public static class Factor {
        private String id;
        private String label;
        private String value;
        private String detail;
        public Factor() {}
        public Factor(String id, String label, String value, String detail) {
            this.id = id; this.label = label; this.value = value; this.detail = detail;
        }
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
    }

    public static class ScoreScenario {
        private String outcome;   // "home" | "draw" | "away"
        private String label;
        private int homeGoals;
        private int awayGoals;
        private int probability;  // percentage 1-100
        private boolean recommended;
        public ScoreScenario() {}
        public ScoreScenario(String outcome, String label, int homeGoals, int awayGoals,
                             int probability, boolean recommended) {
            this.outcome = outcome; this.label = label; this.homeGoals = homeGoals;
            this.awayGoals = awayGoals; this.probability = probability;
            this.recommended = recommended;
        }
        public String getOutcome() { return outcome; }
        public void setOutcome(String outcome) { this.outcome = outcome; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public int getHomeGoals() { return homeGoals; }
        public void setHomeGoals(int homeGoals) { this.homeGoals = homeGoals; }
        public int getAwayGoals() { return awayGoals; }
        public void setAwayGoals(int awayGoals) { this.awayGoals = awayGoals; }
        public int getProbability() { return probability; }
        public void setProbability(int probability) { this.probability = probability; }
        public boolean isRecommended() { return recommended; }
        public void setRecommended(boolean recommended) { this.recommended = recommended; }
    }

    // ---- accessors ----
    public String getTeamAName() { return teamAName; }
    public void setTeamAName(String teamAName) { this.teamAName = teamAName; }
    public String getTeamBName() { return teamBName; }
    public void setTeamBName(String teamBName) { this.teamBName = teamBName; }
    public double getWinA() { return winA; }
    public void setWinA(double winA) { this.winA = winA; }
    public double getDraw() { return draw; }
    public void setDraw(double draw) { this.draw = draw; }
    public double getWinB() { return winB; }
    public void setWinB(double winB) { this.winB = winB; }
    public int getConfidence() { return confidence; }
    public void setConfidence(int confidence) { this.confidence = confidence; }
    public int getUpsetRisk() { return upsetRisk; }
    public void setUpsetRisk(int upsetRisk) { this.upsetRisk = upsetRisk; }
    public Factor[] getFactors() { return factors; }
    public void setFactors(Factor[] factors) { this.factors = factors; }
    public double getExpectedHomeGoals() { return expectedHomeGoals; }
    public void setExpectedHomeGoals(double expectedHomeGoals) { this.expectedHomeGoals = expectedHomeGoals; }
    public double getExpectedAwayGoals() { return expectedAwayGoals; }
    public void setExpectedAwayGoals(double expectedAwayGoals) { this.expectedAwayGoals = expectedAwayGoals; }
    public ScoreScenario[] getScoreScenarios() { return scoreScenarios; }
    public void setScoreScenarios(ScoreScenario[] scoreScenarios) { this.scoreScenarios = scoreScenarios; }
}
