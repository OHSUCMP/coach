package edu.ohsu.cmp.coach.service;

import edu.ohsu.cmp.coach.entity.vsac.Concept;
import edu.ohsu.cmp.coach.entity.vsac.ValueSet;
import edu.ohsu.cmp.coach.exception.DataException;
import edu.ohsu.cmp.coach.model.BloodPressureSummaryModel;
import edu.ohsu.cmp.coach.model.MedicationModel;
import edu.ohsu.cmp.coach.model.PatientModel;
import edu.ohsu.cmp.coach.prevent.*;
import edu.ohsu.cmp.coach.service.vsac.ValueSetService;
import edu.ohsu.cmp.coach.util.CodeSystemUtil;
import edu.ohsu.cmp.coach.util.FhirUtil;
import edu.ohsu.cmp.coach.util.ObservationUtil;
import edu.ohsu.cmp.coach.workspace.UserWorkspace;
import jakarta.annotation.PostConstruct;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Observation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class PREVENTService extends BaseService {
    private static final Logger logger = LoggerFactory.getLogger(PREVENTService.class);

    @Autowired
    private BloodPressureService bpService;

    @Autowired
    private MedicationService medicationService;

    @Autowired
    private ValueSetService valueSetService;

    private Pattern diabetesICD10CMPattern;
    private List<String> tobaccoUserValueSetOIDsList;

    @PostConstruct
    private void init() {
        String prefixes = String.join("|", fcm.getPreventDiabetesICD10Prefixes());
        String patternStr = "^(" + prefixes + ")(\\.[0-9A-Z]{1,4})?$";
        diabetesICD10CMPattern = Pattern.compile(patternStr);

        String csv = env.getProperty("vsac.prevent-valueset.tobacco-user.oid");
        tobaccoUserValueSetOIDsList = Arrays.asList(csv.split("\\s*,\\s*"));
    }

    @Scheduled(cron = "${vsac.prevent-valueset.refresh-cron}") // 0 0 5 * * SUN
    public void refreshValueSets() {
        logger.info("refreshing PREVENT ValueSets -");

        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DAY_OF_MONTH, -14);
        Date twoWeeksAgo = cal.getTime();   // don't update any more often than once every two weeks.  this should only
                                            // apply if the application is restarted.  under normal circumstances,
                                            // this function will get called monthly by the scheduler

        for (String oid : tobaccoUserValueSetOIDsList) {
            try {
                ValueSet existing = valueSetService.getValueSet(oid);
                if (existing == null || existing.getUpdated().before(twoWeeksAgo)) {
                    valueSetService.refresh(oid);
                }

            } catch (Exception e) {
                logger.error("caught {} refreshing ValueSet with OID={} - {}", e.getClass().getName(), oid, e.getMessage(), e);
            }
        }
        logger.info("done refreshing PREVENT ValueSets.");
    }

    public double getRisk(String sessionId, PreventOutcome outcome, RiskHorizon horizon) throws DataException {
        UserWorkspace workspace = userWorkspaceService.get(sessionId);

        PreventSex sex = getSex(workspace);
        double age = getAge(workspace);
        double totalCholesterol = getCholesterol(workspace); // get from Observation labs
        double HDL = getHDL(workspace); // get from Observation labs
        double systolic = getSystolic(sessionId); // get from BloodPressureSummaryModel
        boolean hasDiabetes = determineHasDiabetes(workspace); // get from Problem List Conditions
        boolean currentSmoker = determineCurrentSmoker(workspace); // get from Problem List Conditions
        double BMI = getBMI(workspace); // get from Observation vitals
        double eGFR = getEGFR(workspace); // get from Observation labs
        boolean onHypertensionMedications = determineOnHypertensionMedication(sessionId);
        boolean onCholesterolMedications = determineOnCholesterolMedication(sessionId);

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

    private PreventSex getSex(UserWorkspace workspace) {
        PatientModel patientModel = workspace.getPatient();
        if (patientModel.hasBirthSex()) {
            if (PatientModel.BIRTHSEX_MALE.equals(patientModel.getBirthSex())) {
                return PreventSex.MALE;
            } else if (PatientModel.BIRTHSEX_FEMALE.equals(patientModel.getBirthSex())) {
                return PreventSex.FEMALE;
            } else {
                logger.warn("Unable to determine patient's sex from birth sex: {}", patientModel.getBirthSex());
            }
        }

        if (patientModel.hasGender()) {
            if (PatientModel.GENDER_MALE.equalsIgnoreCase(patientModel.getGender())) {
                return PreventSex.MALE;
            } else if (PatientModel.GENDER_FEMALE.equalsIgnoreCase(patientModel.getGender())) {
                return PreventSex.FEMALE;
            } else {
                logger.warn("Unable to determine patient's sex from gender: {}", patientModel.getGender());
            }
        }

        return null;
    }

    private double getAge(UserWorkspace workspace) {
        PatientModel patientModel = workspace.getPatient();
        return patientModel.getAge() != null ?
                patientModel.getAge().doubleValue() :
                0.0;
    }

    private double getCholesterol(UserWorkspace workspace) {
        Bundle bundle = workspace.getOtherSupplementalResources();
        Observation o = ObservationUtil.getMostRecentObservation(bundle, fcm.getPreventCholesterolCoding());
        return o != null && o.hasValueQuantity() ?
                o.getValueQuantity().getValue().doubleValue() :
                0.0;
    }

    private double getHDL(UserWorkspace workspace) {
        Bundle bundle = workspace.getOtherSupplementalResources();
        Observation o = ObservationUtil.getMostRecentObservation(bundle, fcm.getPreventHDLCoding());
        return o != null && o.hasValueQuantity() ?
                o.getValueQuantity().getValue().doubleValue() :
                0.0;
    }

    private double getSystolic(String sessionId) throws DataException {
        BloodPressureSummaryModel summaryModel = new BloodPressureSummaryModel(bpService.getBloodPressureReadings(sessionId));
        return summaryModel.getAvgSystolic().doubleValue();
    }

    private boolean determineHasDiabetes(UserWorkspace workspace) {
        Bundle bundle = workspace.getProblemListConditions();
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.hasResource() && entry.getResource() instanceof Condition) {
                Condition c = (Condition) entry.getResource();
                if (c.hasCode()) {
                    for (Coding coding : c.getCode().getCoding()) {
                        if (CodeSystemUtil.matches(coding.getSystem(), "ICD10CM")) {
                            if (diabetesICD10CMPattern.matcher(coding.getCode()).matches()) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean determineCurrentSmoker(UserWorkspace workspace) {
        Bundle bundle = workspace.getSmokingObservations();
        Observation o = ObservationUtil.getMostRecentObservation(bundle, fcm.getSmokingCodings());
        if (o.hasValueCodeableConcept()) {
            for (String oid : tobaccoUserValueSetOIDsList) {
                ValueSet valueSet = valueSetService.getValueSet(oid);
                if (valueSet != null) {
                    List<Coding> codingList = new ArrayList<>();
                    for (Concept concept : valueSet.getConcepts()) {
                        codingList.add(new Coding(concept.getCodeSystem(), concept.getCode(), concept.getDisplayName()));
                    }
                    if (FhirUtil.hasCoding(o.getValueCodeableConcept(), codingList)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private double getBMI(UserWorkspace workspace) {
        Bundle bundle = workspace.getOtherSupplementalResources();
        Observation o = ObservationUtil.getMostRecentObservation(bundle, fcm.getBmiCoding());
        return o != null ?
                o.getValueQuantity().getValue().doubleValue() :
                0.0;
    }

    private double getEGFR(UserWorkspace workspace) {
        Bundle bundle = workspace.getSmokingObservations();
        Observation o = ObservationUtil.getMostRecentObservation(bundle, fcm.getPreventEGFRCodings());
        return o != null && o.hasValueQuantity() ?
                o.getValueQuantity().getValue().doubleValue() :
                0.0;
    }

    private boolean determineOnHypertensionMedication(String sessionId) {
        List<MedicationModel> list = medicationService.getAntihypertensiveMedications(sessionId);
        return ! list.isEmpty();
    }

    private boolean determineOnCholesterolMedication(String sessionId) {
        List<MedicationModel> list = medicationService.getCholesterolLoweringMedications(sessionId);
        return ! list.isEmpty();
    }
}
