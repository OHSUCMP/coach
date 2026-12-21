package edu.ohsu.cmp.coach.prevent;

import edu.ohsu.cmp.coach.service.PREVENTService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static edu.ohsu.cmp.coach.prevent.PreventOutcome.ASCVD;
import static edu.ohsu.cmp.coach.prevent.PreventSex.FEMALE;
import static edu.ohsu.cmp.coach.prevent.PreventSex.MALE;
import static edu.ohsu.cmp.coach.prevent.PreventRiskHorizon.TEN_YEAR;
import static edu.ohsu.cmp.coach.prevent.PreventRiskHorizon.THIRTY_YEAR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PreventCalculatorTests {
    private static final double EXACT_TOLERANCE = 1e-13;
    private static final PreventRiskFactors BASELINE_PATIENT = new PreventRiskFactors(
            FEMALE, 40, 200, 50, 120, true, true, 25, 70, true, true);
    private static final PreventRiskFactors WEB_APP_PATIENT = new PreventRiskFactors(
            FEMALE, 33.94837059452007, 130, 20, 199.99999999999997,
            false, true, 18.500000000000004, 139, false, true);

    // Exact baseline values from PyPREVENT/tests/test_{ascvd,cvd,heart_failure}.py.
    @ParameterizedTest
    @CsvSource({
            "ASCVD, TEN_YEAR, 4.723678963112583",
            "ASCVD, THIRTY_YEAR, 23.4074103963271",
            "CVD, TEN_YEAR, 7.899575424594809",
            "CVD, THIRTY_YEAR, 38.87732034588901",
            "HEART_FAILURE, TEN_YEAR, 4.3114057073104215",
            "HEART_FAILURE, THIRTY_YEAR, 26.005234843826347"
    })
    void matchesUpstreamBaseline(PreventOutcome outcome, PreventRiskHorizon horizon, double expected) {
        assertEquals(expected, PreventCalculator.calculateRisk(outcome, horizon, BASELINE_PATIENT),
                EXACT_TOLERANCE);
    }

    // This fractional patient exercises the lower BP and eGFR segments and the upper BMI segment.
    // Expected values come from the original Rust risk_equation.rs and model_coefficients.rs.
    @ParameterizedTest
    @CsvSource({
            "FEMALE, ASCVD, TEN_YEAR, 13.423918236427040",
            "FEMALE, CVD, TEN_YEAR, 25.045726644917622",
            "FEMALE, HEART_FAILURE, TEN_YEAR, 19.993521050500533",
            "FEMALE, ASCVD, THIRTY_YEAR, 33.840154572691034",
            "FEMALE, CVD, THIRTY_YEAR, 56.285284338205642",
            "FEMALE, HEART_FAILURE, THIRTY_YEAR, 49.675423227048874",
            "MALE, ASCVD, TEN_YEAR, 13.195172419140407",
            "MALE, CVD, TEN_YEAR, 24.875742126557778",
            "MALE, HEART_FAILURE, TEN_YEAR, 19.834079777472084",
            "MALE, ASCVD, THIRTY_YEAR, 31.511750932638154",
            "MALE, CVD, THIRTY_YEAR, 52.905845596476233",
            "MALE, HEART_FAILURE, THIRTY_YEAR, 46.719404251408051"
    })
    void matchesRustAcrossAllModels(PreventSex sex, PreventOutcome outcome, PreventRiskHorizon horizon, double expected) {
        PreventRiskFactors patient = new PreventRiskFactors(
                sex, 48.75, 211.4, 42.6, 103.2, true, true, 34.7, 42.8, true, true);
        assertEquals(expected, PreventCalculator.calculateRisk(outcome, horizon, patient), EXACT_TOLERANCE);
    }

    // Rounded PREVENT web app values from PyPREVENT/tests/fixtures.py.
    @ParameterizedTest
    @CsvSource({
            "ASCVD, TEN_YEAR, 7.6",
            "ASCVD, THIRTY_YEAR, 34.6",
            "CVD, TEN_YEAR, 9.7",
            "CVD, THIRTY_YEAR, 45.1",
            "HEART_FAILURE, TEN_YEAR, 2.7",
            "HEART_FAILURE, THIRTY_YEAR, 15.8"
    })
    void matchesRoundedWebAppValues(PreventOutcome outcome, PreventRiskHorizon horizon, double expected) {
        assertEquals(expected, PreventCalculator.calculateRisk(outcome, horizon, WEB_APP_PATIENT), 0.1);
    }

    // Rounded male baseline values from PyPREVENT/tests/test_{ascvd,cvd,heart_failure}.py.
    @ParameterizedTest
    @CsvSource({
            "CVD, TEN_YEAR, 8.1",
            "ASCVD, THIRTY_YEAR, 23.7",
            "CVD, THIRTY_YEAR, 37.7",
            "HEART_FAILURE, THIRTY_YEAR, 23.5"
    })
    void matchesRoundedUpstreamMaleBaselineValues(PreventOutcome outcome, PreventRiskHorizon horizon, double expected) {
        PreventRiskFactors patient = new PreventRiskFactors(
                MALE, 40, 200, 50, 120, true, true, 25, 70, true, true);
        assertEquals(expected, PreventCalculator.calculateRisk(outcome, horizon, patient), 0.1);
    }

    // Rounded values for the modified male patient in PyPREVENT/tests/test_{ascvd,cvd,heart_failure}.py.
    @ParameterizedTest
    @CsvSource({
            "68, ASCVD, TEN_YEAR, 12.9",
            "68, CVD, TEN_YEAR, 18.2",
            "68, HEART_FAILURE, TEN_YEAR, 13.1",
            "58, CVD, THIRTY_YEAR, 40.2"
    })
    void matchesRoundedUpstreamModifiedMaleValues(double age, PreventOutcome outcome, PreventRiskHorizon horizon,
                                                  double expected) {
        PreventRiskFactors patient = new PreventRiskFactors(
                MALE, age, 300, 85, 150, false, true, 35, 65, false, true);
        assertEquals(expected, PreventCalculator.calculateRisk(outcome, horizon, patient), 0.1);
    }

    @ParameterizedTest
    @EnumSource(PreventOutcome.class)
    void acceptsInclusiveLimitsAndEnforcesHorizonSpecificAges(PreventOutcome outcome) {
        PreventRiskFactors minimums = new PreventRiskFactors(
                FEMALE, 30, 130, 20, 90, false, false, 18.5, 15, false, false);
        PreventRiskFactors thirtyYearMaximums = new PreventRiskFactors(
                FEMALE, 59, 320, 100, 200, false, false, 39.9, 140, false, false);
        for (PreventRiskHorizon horizon : PreventRiskHorizon.values()) {
            assertValidPercentage(PreventCalculator.calculateRisk(outcome, horizon, minimums));
            assertValidPercentage(PreventCalculator.calculateRisk(outcome, horizon, thirtyYearMaximums));
        }
        assertValidPercentage(PreventCalculator.calculateRisk(outcome, TEN_YEAR, patientAtAge(79)));
        assertValidPercentage(PreventCalculator.calculateRisk(outcome, TEN_YEAR, patientAtAge(Math.nextUp(59.0))));
        assertEquals("Age must be between 30 and 59", assertThrows(IllegalArgumentException.class,
                () -> PreventCalculator.calculateRisk(outcome, THIRTY_YEAR, patientAtAge(Math.nextUp(59.0))))
                .getMessage());
        assertEquals("Age must be between 30 and 79", assertThrows(IllegalArgumentException.class,
                () -> PreventCalculator.calculateRisk(outcome, TEN_YEAR, patientAtAge(Math.nextUp(79.0))))
                .getMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "29, 200, 50, 120, 25, 70, Age",
            "40, 129, 50, 120, 25, 70, Total cholesterol",
            "40, 321, 50, 120, 25, 70, Total cholesterol",
            "40, 200, 19, 120, 25, 70, HDL cholesterol",
            "40, 200, 101, 120, 25, 70, HDL cholesterol",
            "40, 200, 50, 89, 25, 70, Systolic blood pressure",
            "40, 200, 50, 201, 25, 70, Systolic blood pressure",
            "40, 200, 50, 120, 18.4, 70, BMI",
            "40, 200, 50, 120, 40, 70, BMI",
            "40, 200, 50, 120, 25, 14.9, eGFR",
            "40, 200, 50, 120, 25, 140.1, eGFR",
            "NaN, 200, 50, 120, 25, 70, Age",
            "40, Infinity, 50, 120, 25, 70, Total cholesterol",
            "40, 200, -Infinity, 120, 25, 70, HDL cholesterol",
            "40, 200, 50, 120, 18.4, 14.9, BMI"
    })
    void rejectsInvalidMeasurements(double age, double totalCholesterol, double hdl, double systolic,
                                    double bmi, double egfr, String firstInvalidField) {
        PreventRiskFactors patient = new PreventRiskFactors(
                FEMALE, age, totalCholesterol, hdl, systolic, true, true, bmi, egfr, true, true);
        for (PreventRiskHorizon horizon : PreventRiskHorizon.values()) {
            for (PreventOutcome outcome : PreventOutcome.values()) {
                IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                        () -> PreventCalculator.calculateRisk(outcome, horizon, patient));
                assertTrue(error.getMessage().startsWith(firstInvalidField + " must be between"));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"male, MALE", "MALE, MALE", "mAlE, MALE", "female, FEMALE", "FeMaLe, FEMALE"})
    void parsesSexIgnoringAsciiCase(String label, PreventSex expected) {
        assertEquals(expected, PreventSex.parse(label));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"unknown", " male", "female ", "M", "1", "mále"})
    void rejectsInvalidSexLabels(String label) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> PreventSex.parse(label));
        assertEquals("Sex must be either 'male' or 'female'.", error.getMessage());
    }

    @Test
    void rejectsNullSex() {
        PreventRiskFactors patient = new PreventRiskFactors(
                null, 40, 200, 50, 120, true, true, 25, 70, true, true);
        for (PreventRiskHorizon horizon : PreventRiskHorizon.values()) {
            for (PreventOutcome outcome : PreventOutcome.values()) {
                IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                        () -> PreventCalculator.calculateRisk(outcome, horizon, patient));
                assertEquals("Sex must be either 'male' or 'female'.", error.getMessage());
            }
        }
    }

    @Test
    void serviceReturnsTheUnroundedRisk() {
        assertEquals(4.723678963112583, new PREVENTService().calculateRisk(ASCVD, TEN_YEAR, BASELINE_PATIENT),
                EXACT_TOLERANCE);
    }

    private static PreventRiskFactors patientAtAge(double age) {
        return new PreventRiskFactors(FEMALE, age, 200, 50, 120, true, true, 25, 70, true, true);
    }

    private static void assertValidPercentage(double risk) {
        assertTrue(risk >= 0 && risk <= 100);
    }
}
