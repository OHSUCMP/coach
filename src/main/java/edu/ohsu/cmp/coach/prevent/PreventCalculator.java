package edu.ohsu.cmp.coach.prevent;

import java.math.BigDecimal;

/** Single-patient equations ported from PyPREVENT (license in PreventRiskModelCoefficients). */
public final class PreventCalculator {
    private PreventCalculator() {
    }

    /** Returns the unrounded risk percentage for the selected outcome and horizon. */
    public static double calculateRisk(PreventOutcome outcome, RiskHorizon horizon,
                                       PreventRiskFactors riskFactors) {
        validate(horizon, riskFactors);
        PreventSex sex = riskFactors.sex();
        if (sex == null) {
            throw new IllegalArgumentException("Sex must be either 'male' or 'female'.");
        }
        PreventRiskModelCoefficients coefficients = PreventRiskModelCoefficients.select(outcome, horizon, sex);
        double odds = Math.exp(calculateLogOdds(coefficients, riskFactors));
        return odds / (1.0 + odds) * 100.0;
    }

    private static void validate(RiskHorizon horizon, PreventRiskFactors riskFactors) {
        int maximumAge = switch (horizon) {
            case TEN_YEAR -> 79;
            case THIRTY_YEAR -> 59;
        };
        requireWithinRange(riskFactors.age(), 30, maximumAge, "Age");
        requireWithinRange(riskFactors.totalCholesterol(), 130, 320, "Total cholesterol");
        requireWithinRange(riskFactors.HDL(), 20, 100, "HDL cholesterol");
        requireWithinRange(riskFactors.systolic(), 90, 200, "Systolic blood pressure");
        requireWithinRange(riskFactors.BMI(), 18.5, 39.9, "BMI");
        requireWithinRange(riskFactors.eGFR(), 15, 140, "eGFR");
    }

    private static void requireWithinRange(double value, double minimum, double maximum, String label) {
        if (!(minimum <= value && value <= maximum)) {
            throw new IllegalArgumentException(label + " must be between "
                    + BigDecimal.valueOf(minimum).stripTrailingZeros().toPlainString() + " and "
                    + BigDecimal.valueOf(maximum).stripTrailingZeros().toPlainString());
        }
    }

    private static double calculateLogOdds(PreventRiskModelCoefficients coefficients,
                                           PreventRiskFactors riskFactors) {
        double cholesterolDiff = riskFactors.totalCholesterol() - riskFactors.HDL();
        double adjustedAge = (riskFactors.age() - 55.0) / 10.0;
        double adjustedAgeSquared = adjustedAge * adjustedAge;
        double systolicBpAdjustedMin = (Math.min(riskFactors.systolic(), 110.0) - 110.0) / 20.0;
        double systolicBpAdjustedMax = (Math.max(riskFactors.systolic(), 110.0) - 130.0) / 20.0;
        double cholesterolDiffFactor = coefficients.cholesterolBaseMultiplier() * cholesterolDiff - 3.5;
        double centeredHdl = coefficients.cholesterolBaseMultiplier() * riskFactors.HDL() - 1.3;
        double hdlCholesterolDiffFactor = centeredHdl / 0.3;
        double egfrAdjustedMin = (Math.min(riskFactors.eGFR(), 60.0) - 60.0) / -15.0;
        double egfrAdjustedMax = (Math.max(riskFactors.eGFR(), 60.0) - 90.0) / -15.0;
        double bmiAdjustedMin = (Math.min(riskFactors.BMI(), 30.0) - 25.0) / 5.0;
        double bmiAdjustedMax = (Math.max(riskFactors.BMI(), 30.0) - 30.0) / 5.0;

        double diabetesTerm = riskFactors.hasDiabetes() ? coefficients.diabetesFactor() : 0.0;
        double smokerTerm = riskFactors.currentSmoker() ? coefficients.smokerFactor() : 0.0;
        double htnMedsTerm = riskFactors.onHypertensionMedications() ? coefficients.htnMedsFactor() : 0.0;
        double cholesterolMedsTerm = riskFactors.onCholesterolMedications() ? coefficients.cholesterolMedsFactor() : 0.0;
        double htnMedsSystolicBpTerm = riskFactors.onHypertensionMedications()
                ? coefficients.htnMedsSystolicBpMaxFactor() * systolicBpAdjustedMax : 0.0;
        double cholesterolMedsDiffTerm = riskFactors.onCholesterolMedications()
                ? coefficients.cholesterolMedsCholesterolDiffFactor() * cholesterolDiffFactor : 0.0;
        double diabetesAgeTerm = riskFactors.hasDiabetes() ? coefficients.diabetesAgeFactor() * adjustedAge : 0.0;
        double smokerAgeTerm = riskFactors.currentSmoker() ? coefficients.smokerAgeFactor() * adjustedAge : 0.0;

        // Keep the summation and multiplication order from PyPREVENT's risk_equation.rs.
        return coefficients.ageAdjustmentFactor() * adjustedAge
                + coefficients.ageSquaredFactor() * adjustedAgeSquared
                + coefficients.constant()
                + coefficients.totalCholesterolDiffFactor() * cholesterolDiffFactor
                + coefficients.hdlCholesterolDiffFactor() * hdlCholesterolDiffFactor
                + coefficients.systolicBpMinFactor() * systolicBpAdjustedMin
                + coefficients.systolicBpMaxFactor() * systolicBpAdjustedMax
                + diabetesTerm
                + smokerTerm
                + coefficients.egfrMinFactor() * egfrAdjustedMin
                + coefficients.egfrMaxFactor() * egfrAdjustedMax
                + htnMedsTerm
                + cholesterolMedsTerm
                + htnMedsSystolicBpTerm
                + cholesterolMedsDiffTerm
                + coefficients.ageAdjustmentCholesterolDiffFactor() * adjustedAge * cholesterolDiffFactor
                + coefficients.ageAdjustmentHdlCholesterolDiffFactor() * adjustedAge * centeredHdl / 0.3
                + coefficients.ageAdjustmentSystolicBpMaxFactor() * adjustedAge * systolicBpAdjustedMax
                + diabetesAgeTerm
                + smokerAgeTerm
                + coefficients.ageMinEgfrFactor() * adjustedAge * egfrAdjustedMin
                + coefficients.bmiMinFactor() * bmiAdjustedMin
                + coefficients.bmiMaxFactor() * bmiAdjustedMax
                + coefficients.ageBmiMaxFactor() * adjustedAge * bmiAdjustedMax;
    }
}
