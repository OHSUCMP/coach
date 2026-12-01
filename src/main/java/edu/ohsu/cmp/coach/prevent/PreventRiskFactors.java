package edu.ohsu.cmp.coach.prevent;

public record PreventRiskFactors(PreventSex sex,
                                 double age,
                                 double totalCholesterol,
                                 double HDL,
                                 double systolic,
                                 boolean hasDiabetes,
                                 boolean currentSmoker,
                                 double BMI,
                                 double eGFR,
                                 boolean onHypertensionMedications,
                                 boolean onCholesterolMedications) {
}
