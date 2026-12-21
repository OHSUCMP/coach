package edu.ohsu.cmp.coach.prevent;

public class PreventRiskScore {
    private final PreventOutcome outcome;
    private final PreventRiskHorizon riskHorizon;
    private final double score;

    public PreventRiskScore(PreventOutcome outcome, PreventRiskHorizon riskHorizon, double score) {
        this.outcome = outcome;
        this.riskHorizon = riskHorizon;
        this.score = score;
    }

    public PreventOutcome getOutcome() {
        return outcome;
    }

    public PreventRiskHorizon getRiskHorizon() {
        return riskHorizon;
    }

    public double getScore() {
        return score;
    }
}
