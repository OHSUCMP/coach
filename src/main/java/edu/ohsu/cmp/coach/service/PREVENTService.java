package edu.ohsu.cmp.coach.service;

import edu.ohsu.cmp.coach.exception.DataException;
import edu.ohsu.cmp.coach.model.BloodPressureSummaryModel;
import edu.ohsu.cmp.coach.model.MedicationModel;
import edu.ohsu.cmp.coach.model.PatientModel;
import edu.ohsu.cmp.coach.prevent.*;
import edu.ohsu.cmp.coach.workspace.UserWorkspace;
import org.hl7.fhir.r4.model.Bundle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PREVENTService extends BaseService {
    private static final Logger logger = LoggerFactory.getLogger(PREVENTService.class);

    @Autowired
    private BloodPressureService bpService;

    @Autowired
    private MedicationService medicationService;

    public double getRisk(String sessionId, PreventOutcome outcome, RiskHorizon horizon) throws DataException {
        UserWorkspace workspace = userWorkspaceService.get(sessionId);

        Bundle bundle = workspace.getPREVENTResources();

        PreventSex sex = getSex(bundle);
        double age = getAge(workspace);
        double totalCholesterol = getCholesterol(bundle);
        double HDL = getHDL(bundle);
        double systolic = getSystolic(sessionId);
        boolean hasDiabetes = determineHasDiabetes(bundle);
        boolean currentSmoker = determineCurrentSmoker(workspace);
        double BMI = getBMI(bundle);
        double eGFR = getEGFR(bundle);
        boolean onHypertensionMedications = determineOnHypertensionMedication(sessionId);
        boolean onCholesterolMedications = determineOnCholesterolMedication(bundle);

        PreventRiskFactors riskFactors = new PreventRiskFactors(sex, age, totalCholesterol, HDL,
                systolic, hasDiabetes, currentSmoker, BMI, eGFR,
                onHypertensionMedications, onCholesterolMedications);

        return calculateRisk(outcome, horizon, riskFactors);
    }

    public double calculateRisk(PreventOutcome outcome,
                                RiskHorizon horizon,
                                PreventRiskFactors riskFactors) {
        return PreventCalculator.calculateRisk(outcome, horizon, riskFactors);
    }

    private PreventSex getSex(Bundle bundle) {

        // todo : determine the patient's sex as birth - Observation with coding=https://loinc.org/76689-9
        //        perhaps there should be some kind of fallback mechanism in the event that such an
        //        Observation doesn't exist?  We could probably just fallback to the established gender
        //        in PatientModel

        return null;
    }

    private double getAge(UserWorkspace workspace) {
        PatientModel patientModel = workspace.getPatient();

        return patientModel.getAge() != null ?
                patientModel.getAge().doubleValue() :
                0.0;
    }

    private double getCholesterol(Bundle bundle) {
        // todo : determine the patient's total cholesterol - Observation with coding=https://loinc.org/2093-3

        return 0.0;
    }

    private double getHDL(Bundle bundle) {
        // todo : determine the patient's HDL cholesterol - Observation with coding=https://loinc.org/2085-9

        return 0.0;
    }

    private double getSystolic(String sessionId) throws DataException {
        // todo : determine the patient's systolic BP
        //        we probably want to use some sort of calculated average, such as what's displayed on the home page

        BloodPressureSummaryModel summaryModel = null;
        summaryModel = new BloodPressureSummaryModel(bpService.getBloodPressureReadings(sessionId));
        return summaryModel.getAvgSystolic().doubleValue();
    }

    private boolean determineHasDiabetes(Bundle bundle) {
        // todo : return whether or not the patient has diabetes
        //        this is most likely represented as a Condition with an appropriate SNOMED coding

        return false;
    }

    private boolean determineCurrentSmoker(UserWorkspace workspace) {
        Bundle smokingObservations = workspace.getSmokingObservations();

        // todo : return true if smoking observations indicate current smoker status

        return false;
    }

    private double getBMI(Bundle bundle) {
        // todo : determine the patient's BMI - Observation with coding=https://loinc.org/39156-5

        return 0.0;
    }

    private double getEGFR(Bundle bundle) {
        // todo : determine the patient's eGFR - Observation with coding=https://loinc.org/39156-5

        return 0.0;
    }

    private boolean determineOnHypertensionMedication(String sessionId) {
        List<MedicationModel> list = medicationService.getAntihypertensiveMedications(sessionId);
        return ! list.isEmpty();
    }

    private boolean determineOnCholesterolMedication(Bundle bundle) {
        // todo : we need one or more ValueSets that represent cholesterol medications.
        //        alternatively, we should integrate the RxClass logic from ecareplan-sbe and make
        //        the determination that way instead

        return false;
    }
}
