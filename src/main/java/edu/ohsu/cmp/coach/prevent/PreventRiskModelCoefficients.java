/*
 * Ported from PyPREVENT/src/model_coefficients.rs.
 *
 * MIT License
 *
 * Copyright (c) 2024 Lars Hegstrom, MD
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package edu.ohsu.cmp.coach.prevent;

/** Published PREVENT coefficients for one outcome, horizon, and sex. */
record PreventRiskModelCoefficients(
        double constant,
        double diabetesFactor,
        double smokerFactor,
        double htnMedsFactor,
        double cholesterolMedsFactor,
        double ageAdjustmentFactor,
        double ageSquaredFactor,
        double cholesterolBaseMultiplier,
        double totalCholesterolDiffFactor,
        double hdlCholesterolDiffFactor,
        double systolicBpMinFactor,
        double systolicBpMaxFactor,
        double egfrMaxFactor,
        double egfrMinFactor,
        double htnMedsSystolicBpMaxFactor,
        double cholesterolMedsCholesterolDiffFactor,
        double ageAdjustmentCholesterolDiffFactor,
        double ageAdjustmentHdlCholesterolDiffFactor,
        double ageAdjustmentSystolicBpMaxFactor,
        double ageMinEgfrFactor,
        double diabetesAgeFactor,
        double smokerAgeFactor,
        double bmiMinFactor,
        double bmiMaxFactor,
        double ageBmiMaxFactor
) {
    private static final PreventRiskModelCoefficients FEMALE_10_YR_ASCVD = new PreventRiskModelCoefficients(
            -3.819975, // constant
            0.8348585, // diabetesFactor
            0.4831078, // smokerFactor
            0.2265309, // htnMedsFactor
            -0.0592374, // cholesterolMedsFactor
            0.719883, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.1176967, // totalCholesterolDiffFactor
            -0.151185, // hdlCholesterolDiffFactor
            -0.0835358, // systolicBpMinFactor
            0.3592852, // systolicBpMaxFactor
            0.0397779, // egfrMaxFactor
            0.4864619, // egfrMinFactor
            -0.0395762, // htnMedsSystolicBpMaxFactor
            0.0844423, // cholesterolMedsCholesterolDiffFactor
            -0.0567839, // ageAdjustmentCholesterolDiffFactor
            0.0325692, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1035985, // ageAdjustmentSystolicBpMaxFactor
            -0.1671492, // ageMinEgfrFactor
            -0.2417542, // diabetesAgeFactor
            -0.0791142, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_10_YR_ASCVD = new PreventRiskModelCoefficients(
            -3.500655, // constant
            0.7189597, // diabetesFactor
            0.3956973, // smokerFactor
            0.2036522, // htnMedsFactor
            -0.0865581, // cholesterolMedsFactor
            0.7099847, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.1658663, // totalCholesterolDiffFactor
            -0.1144285, // hdlCholesterolDiffFactor
            -0.2837212, // systolicBpMinFactor
            0.3239977, // systolicBpMaxFactor
            0.0203619, // egfrMaxFactor
            0.3690075, // egfrMinFactor
            -0.0322916, // htnMedsSystolicBpMaxFactor
            0.114563, // cholesterolMedsCholesterolDiffFactor
            -0.0300005, // ageAdjustmentCholesterolDiffFactor
            0.0232747, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0927024, // ageAdjustmentSystolicBpMaxFactor
            -0.1217081, // ageMinEgfrFactor
            -0.2018525, // diabetesAgeFactor
            -0.0970527, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients FEMALE_30_YR_ASCVD = new PreventRiskModelCoefficients(
            -1.974074, // constant
            0.6296707, // diabetesFactor
            0.268292, // smokerFactor
            0.1875292, // htnMedsFactor
            0.0152476, // cholesterolMedsFactor
            0.4669202, // ageAdjustmentFactor
            -0.0893118, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.1256901, // totalCholesterolDiffFactor
            -0.1542255, // hdlCholesterolDiffFactor
            -0.0018093, // systolicBpMinFactor
            0.322949, // systolicBpMaxFactor
            0.0499663, // egfrMaxFactor
            0.100106, // egfrMinFactor
            -0.0276123, // htnMedsSystolicBpMaxFactor
            0.0736147, // cholesterolMedsCholesterolDiffFactor
            -0.0521962, // ageAdjustmentCholesterolDiffFactor
            0.0316918, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1046101, // ageAdjustmentSystolicBpMaxFactor
            -0.1299149, // ageMinEgfrFactor
            -0.2727793, // diabetesAgeFactor
            -0.1530907, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_30_YR_ASCVD = new PreventRiskModelCoefficients(
            -1.736444, // constant
            0.4790257, // diabetesFactor
            0.1782635, // smokerFactor
            0.1421182, // htnMedsFactor
            0.0135996, // cholesterolMedsFactor
            0.3994099, // ageAdjustmentFactor
            -0.0937484, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.1744643, // totalCholesterolDiffFactor
            -0.120203, // hdlCholesterolDiffFactor
            -0.0665117, // systolicBpMinFactor
            0.2753037, // systolicBpMaxFactor
            0.0602553, // egfrMaxFactor
            -0.0218789, // egfrMinFactor
            -0.0218265, // htnMedsSystolicBpMaxFactor
            0.1013148, // cholesterolMedsCholesterolDiffFactor
            -0.0312619, // ageAdjustmentCholesterolDiffFactor
            0.020673, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0920935, // ageAdjustmentSystolicBpMaxFactor
            -0.0712547, // ageMinEgfrFactor
            -0.2159947, // diabetesAgeFactor
            -0.1548811, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients FEMALE_10_YR_CVD = new PreventRiskModelCoefficients(
            -3.307728, // constant
            0.8667604, // diabetesFactor
            0.5360739, // smokerFactor
            0.3151672, // htnMedsFactor
            -0.1477655, // cholesterolMedsFactor
            0.7939329, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.0305239, // totalCholesterolDiffFactor
            -0.1606857, // hdlCholesterolDiffFactor
            -0.2394003, // systolicBpMinFactor
            0.3600781, // systolicBpMaxFactor
            0.0433769, // egfrMaxFactor
            0.6045917, // egfrMinFactor
            -0.0663612, // htnMedsSystolicBpMaxFactor
            0.1197879, // cholesterolMedsCholesterolDiffFactor
            -0.0819715, // ageAdjustmentCholesterolDiffFactor
            0.0306769, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0946348, // ageAdjustmentSystolicBpMaxFactor
            -0.1637806, // ageMinEgfrFactor
            -0.27057, // diabetesAgeFactor
            -0.078715, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_10_YR_CVD = new PreventRiskModelCoefficients(
            -3.031168, // constant
            0.7692857, // diabetesFactor
            0.4386871, // smokerFactor
            0.288879, // htnMedsFactor
            -0.1337349, // cholesterolMedsFactor
            0.7688528, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.0736174, // totalCholesterolDiffFactor
            -0.0954431, // hdlCholesterolDiffFactor
            -0.4347345, // systolicBpMinFactor
            0.3362658, // systolicBpMaxFactor
            0.0164827, // egfrMaxFactor
            0.5378979, // egfrMinFactor
            -0.0475924, // htnMedsSystolicBpMaxFactor
            0.150273, // cholesterolMedsCholesterolDiffFactor
            -0.0517874, // ageAdjustmentCholesterolDiffFactor
            0.0191169, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1049477, // ageAdjustmentSystolicBpMaxFactor
            -0.1543702, // ageMinEgfrFactor
            -0.2251948, // diabetesAgeFactor
            -0.0895067, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients FEMALE_30_YR_CVD = new PreventRiskModelCoefficients(
            -1.318827, // constant
            0.6793894, // diabetesFactor
            0.3196112, // smokerFactor
            0.2894, // htnMedsFactor
            -0.075688, // cholesterolMedsFactor
            0.5503079, // ageAdjustmentFactor
            -0.0928369, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.0409794, // totalCholesterolDiffFactor
            -0.1663306, // hdlCholesterolDiffFactor
            -0.1628654, // systolicBpMinFactor
            0.3299505, // systolicBpMaxFactor
            0.0553528, // egfrMaxFactor
            0.1857101, // egfrMinFactor
            -0.056367, // htnMedsSystolicBpMaxFactor
            0.1071019, // cholesterolMedsCholesterolDiffFactor
            -0.0751438, // ageAdjustmentCholesterolDiffFactor
            0.0301786, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0998776, // ageAdjustmentSystolicBpMaxFactor
            -0.1450788, // ageMinEgfrFactor
            -0.3206166, // diabetesAgeFactor
            -0.1607862, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_30_YR_CVD = new PreventRiskModelCoefficients(
            -1.148204, // constant
            0.5331276, // diabetesFactor
            0.2141914, // smokerFactor
            0.232714, // htnMedsFactor
            -0.0272112, // cholesterolMedsFactor
            0.4627309, // ageAdjustmentFactor
            -0.0984281, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.0836088, // totalCholesterolDiffFactor
            -0.1029824, // hdlCholesterolDiffFactor
            -0.2140352, // systolicBpMinFactor
            0.2904325, // systolicBpMaxFactor
            0.0603775, // egfrMaxFactor
            0.1155556, // egfrMinFactor
            -0.0384488, // htnMedsSystolicBpMaxFactor
            0.134192, // cholesterolMedsCholesterolDiffFactor
            -0.0511759, // ageAdjustmentCholesterolDiffFactor
            0.0165865, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1101437, // ageAdjustmentSystolicBpMaxFactor
            -0.1166776, // ageMinEgfrFactor
            -0.2585943, // diabetesAgeFactor
            -0.1566406, // smokerAgeFactor
            0.0, // bmiMinFactor
            0.0, // bmiMaxFactor
            0.0 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients FEMALE_10_YR_HF = new PreventRiskModelCoefficients(
            -4.310409, // constant
            1.038346, // diabetesFactor
            0.583916, // smokerFactor
            0.3534442, // htnMedsFactor
            0.0, // cholesterolMedsFactor
            0.8998235, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.02586, // cholesterolBaseMultiplier
            0.0, // totalCholesterolDiffFactor
            0.0, // hdlCholesterolDiffFactor
            -0.4559771, // systolicBpMinFactor
            0.3576505, // systolicBpMaxFactor
            0.0557087, // egfrMaxFactor
            0.7451638, // egfrMinFactor
            -0.0981511, // htnMedsSystolicBpMaxFactor
            0.0, // cholesterolMedsCholesterolDiffFactor
            0.0, // ageAdjustmentCholesterolDiffFactor
            0.0, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0946663, // ageAdjustmentSystolicBpMaxFactor
            -0.1884289, // ageMinEgfrFactor
            -0.3581041, // diabetesAgeFactor
            -0.1159453, // smokerAgeFactor
            -0.0072294, // bmiMinFactor
            0.2997706, // bmiMaxFactor
            -0.003878 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_10_YR_HF = new PreventRiskModelCoefficients(
            -3.946391, // constant
            0.923776, // diabetesFactor
            0.5023736, // smokerFactor
            0.2980922, // htnMedsFactor
            0.0, // cholesterolMedsFactor
            0.8972642, // ageAdjustmentFactor
            0.0, // ageSquaredFactor
            0.0, // cholesterolBaseMultiplier
            0.0, // totalCholesterolDiffFactor
            0.0, // hdlCholesterolDiffFactor
            -0.6811466, // systolicBpMinFactor
            0.3634461, // systolicBpMaxFactor
            0.0251827, // egfrMaxFactor
            0.6926917, // egfrMinFactor
            -0.0497731, // htnMedsSystolicBpMaxFactor
            0.0, // cholesterolMedsCholesterolDiffFactor
            0.0, // ageAdjustmentCholesterolDiffFactor
            0.0, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1289201, // ageAdjustmentSystolicBpMaxFactor
            -0.1797778, // ageMinEgfrFactor
            -0.3040924, // diabetesAgeFactor
            -0.1401688, // smokerAgeFactor
            -0.0485841, // bmiMinFactor
            0.3726929, // bmiMaxFactor
            0.0068126 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients FEMALE_30_YR_HF = new PreventRiskModelCoefficients(
            -2.205379, // constant
            0.8330787, // diabetesFactor
            0.3438651, // smokerFactor
            0.333921, // htnMedsFactor
            0.0, // cholesterolMedsFactor
            0.6254374, // ageAdjustmentFactor
            -0.0983038, // ageSquaredFactor
            0.0, // cholesterolBaseMultiplier
            0.0, // totalCholesterolDiffFactor
            0.0, // hdlCholesterolDiffFactor
            -0.3919241, // systolicBpMinFactor
            0.3142295, // systolicBpMaxFactor
            0.0667159, // egfrMaxFactor
            0.2981642, // egfrMinFactor
            -0.0893177, // htnMedsSystolicBpMaxFactor
            0.0, // cholesterolMedsCholesterolDiffFactor
            0.0, // ageAdjustmentCholesterolDiffFactor
            0.0, // ageAdjustmentHdlCholesterolDiffFactor
            -0.0974299, // ageAdjustmentSystolicBpMaxFactor
            -0.1564215, // ageMinEgfrFactor
            -0.404855, // diabetesAgeFactor
            -0.1982991, // smokerAgeFactor
            0.0594874, // bmiMinFactor
            0.2525536, // bmiMaxFactor
            -0.0035619 // ageBmiMaxFactor
    );

    private static final PreventRiskModelCoefficients MALE_30_YR_HF = new PreventRiskModelCoefficients(
            -1.95751, // constant
            0.6840338, // diabetesFactor
            0.2656273, // smokerFactor
            0.2583631, // htnMedsFactor
            0.0, // cholesterolMedsFactor
            0.5681541, // ageAdjustmentFactor
            -0.1048388, // ageSquaredFactor
            0.0, // cholesterolBaseMultiplier
            0.0, // totalCholesterolDiffFactor
            0.0, // hdlCholesterolDiffFactor
            -0.4761564, // systolicBpMinFactor
            0.30324, // systolicBpMaxFactor
            0.0638923, // egfrMaxFactor
            0.2541805, // egfrMinFactor
            -0.0391938, // htnMedsSystolicBpMaxFactor
            0.0, // cholesterolMedsCholesterolDiffFactor
            0.0, // ageAdjustmentCholesterolDiffFactor
            0.0, // ageAdjustmentHdlCholesterolDiffFactor
            -0.1269124, // ageAdjustmentSystolicBpMaxFactor
            -0.1342618, // ageMinEgfrFactor
            -0.3273572, // diabetesAgeFactor
            -0.2043019, // smokerAgeFactor
            0.0833107, // bmiMinFactor
            0.26999, // bmiMaxFactor
            -0.0182831 // ageBmiMaxFactor
    );

    static PreventRiskModelCoefficients select(PreventOutcome outcome, PreventRiskHorizon horizon, PreventSex sex) {
        return switch (outcome) {
            case ASCVD -> switch (horizon) {
                case TEN_YEAR -> sex == PreventSex.FEMALE ? FEMALE_10_YR_ASCVD : MALE_10_YR_ASCVD;
                case THIRTY_YEAR -> sex == PreventSex.FEMALE ? FEMALE_30_YR_ASCVD : MALE_30_YR_ASCVD;
            };
            case CVD -> switch (horizon) {
                case TEN_YEAR -> sex == PreventSex.FEMALE ? FEMALE_10_YR_CVD : MALE_10_YR_CVD;
                case THIRTY_YEAR -> sex == PreventSex.FEMALE ? FEMALE_30_YR_CVD : MALE_30_YR_CVD;
            };
            case HEART_FAILURE -> switch (horizon) {
                case TEN_YEAR -> sex == PreventSex.FEMALE ? FEMALE_10_YR_HF : MALE_10_YR_HF;
                case THIRTY_YEAR -> sex == PreventSex.FEMALE ? FEMALE_30_YR_HF : MALE_30_YR_HF;
            };
        };
    }
}
