package com.ldy.match.predict;

public class TeamProfile {
    private String name;
    private double eloRating;
    private double recentForm;
    private double attackIndex;
    private double defenseIndex;

    public TeamProfile() {}

    public TeamProfile(String name, double eloRating, double recentForm, double attackIndex, double defenseIndex) {
        this.name = name;
        this.eloRating = eloRating;
        this.recentForm = recentForm;
        this.attackIndex = attackIndex;
        this.defenseIndex = defenseIndex;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getEloRating() { return eloRating; }
    public void setEloRating(double eloRating) { this.eloRating = eloRating; }
    public double getRecentForm() { return recentForm; }
    public void setRecentForm(double recentForm) { this.recentForm = recentForm; }
    public double getAttackIndex() { return attackIndex; }
    public void setAttackIndex(double attackIndex) { this.attackIndex = attackIndex; }
    public double getDefenseIndex() { return defenseIndex; }
    public void setDefenseIndex(double defenseIndex) { this.defenseIndex = defenseIndex; }
}
