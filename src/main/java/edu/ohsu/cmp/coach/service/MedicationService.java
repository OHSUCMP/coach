package edu.ohsu.cmp.coach.service;

import edu.ohsu.cmp.coach.entity.vsac.ValueSet;
import edu.ohsu.cmp.coach.exception.ConfigurationException;
import edu.ohsu.cmp.coach.exception.DataException;
import edu.ohsu.cmp.coach.model.MedicationModel;
import edu.ohsu.cmp.coach.service.vsac.ValueSetService;
import edu.ohsu.cmp.coach.util.FhirUtil;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

@Service
public class MedicationService extends BaseService {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final List<String> ANTIHYPERTENSIVE_RXCLASS_LIST = Arrays.asList("C02", "C03", "C07", "C08", "C09");
    private static final List<String> CHOLESTEROL_LOWERING_RXCLASS_LIST = List.of("C10");

    @Autowired
    private EHRService ehrService;

    @Autowired
    private ValueSetService valueSetService;

    @Autowired
    private MedicationFlagService medicationFlagService;

    @Scheduled(cron = "${vsac.antihypertensive-medication-valueset.refresh-cron}") // 0 0 5 * * SUN
    public void refreshAntihypertensiveMedicationValueSets() {
        logger.info("refreshing anti-hypertensive medication ValueSets -");

        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DAY_OF_MONTH, -14);
        Date twoWeeksAgo = cal.getTime();   // don't update any more often than once every two weeks.  this should only
                                            // apply if the application is restarted.  under normal circumstances,
                                            // this function will get called monthly by the scheduler

        for (String oid : getAntihypertensiveMedicationValueSetOIDsList()) {
            try {
                ValueSet existing = valueSetService.getValueSet(oid);
                if (existing == null || existing.getUpdated().before(twoWeeksAgo)) {
                    valueSetService.refresh(oid);
                }

            } catch (Exception e) {
                logger.error("caught {} refreshing ValueSet with OID={} - {}", e.getClass().getName(), oid, e.getMessage(), e);
            }
        }
        logger.info("done refreshing anti-hypertensive medication ValueSets.");
    }

    public List<MedicationModel> buildMedications(String sessionId) throws DataException, ConfigurationException, IOException {
        List<MedicationModel> list = new ArrayList<>();

//        Bundle medicationStatementsBundle = ehrService.getMedicationStatements(sessionId);
//        if (medicationStatementsBundle != null && medicationStatementsBundle.hasEntry()) {
//            for (Bundle.BundleEntryComponent entry : medicationStatementsBundle.getEntry()) {
//                if (entry.hasResource() && entry.getResource() instanceof MedicationStatement) {
//                    MedicationStatement medicationStatement = (MedicationStatement) entry.getResource();
//                    list.add(new MedicationModel(medicationStatement));
//                }
//            }
//        }

        Bundle medicationRequestsBundle = ehrService.getMedicationRequests(sessionId);
        if (medicationRequestsBundle != null && medicationRequestsBundle.hasEntry()) {
            for (Bundle.BundleEntryComponent entry : medicationRequestsBundle.getEntry()) {
                if (entry.hasResource() && entry.getResource() instanceof MedicationRequest medicationRequest) {
                    try {
                        list.add(new MedicationModel(medicationRequest, medicationRequestsBundle));

                    } catch (Exception e) {
                        logger.error("caught {} - {} -  attempting to build MedicationModel for MedicationRequest:\n{}",
                                e.getClass().getName(), e.getMessage(), FhirUtil.toJson(medicationRequest));
                        logger.warn("MedicationRequest {} not added to Medications list!", medicationRequest.getId());
                    }
                }
            }
        }

        for (MedicationModel mm : list) {
            medicationFlagService.appendMedicationFlags(mm);
        }

        return list;
    }

    public List<MedicationModel> getCholesterolLoweringMedications(String sessionId) {
        return filterByRxClass(userWorkspaceService.get(sessionId).getMedications(),
                CHOLESTEROL_LOWERING_RXCLASS_LIST,
                true);
    }

    public List<MedicationModel> getAntihypertensiveMedications(String sessionId) {
        return filterByRxClass(userWorkspaceService.get(sessionId).getMedications(),
                ANTIHYPERTENSIVE_RXCLASS_LIST,
                true);
    }

    public List<MedicationModel> getNonAntihypertensiveMedications(String sessionId) {
        return filterByRxClass(userWorkspaceService.get(sessionId).getMedications(),
                ANTIHYPERTENSIVE_RXCLASS_LIST,
                false);
    }

    private List<MedicationModel> filterByRxClass(List<MedicationModel> list, List<String> rxClassList, boolean includeOnMatch) {
        if (list == null) return null;

        List<MedicationModel> filtered = new ArrayList<>();

        logger.debug("in filterByValueSet(includeOnMatch={}) - list.size() = {}", includeOnMatch, list.size());

        for (MedicationModel item : list) {
            logger.debug(" - processing {} (id={}) -", item.getDescription(), item.getSourceId());

            boolean matches = false;
            for (String rxClass : rxClassList) {
                if (item.hasRxClass(rxClass)) {
                    logger.debug("   - matches rxClass={}!", rxClass);
                    matches = true;
                    break;
                }
            }

            if ((includeOnMatch && matches) || (!includeOnMatch && !matches)) {
                logger.debug("   - adding to filtered list");
                filtered.add(item);
            }
        }
        logger.debug("done filtering Medications.  filtered.size() = {}", filtered.size());

        return filtered;
    }

//    private List<MedicationModel> filterByValueSet(List<MedicationModel> list, String valueSetOID, boolean includeOnMatch) {
//        return filterByValueSet(list, Arrays.asList(valueSetOID), includeOnMatch);
//    }
//
//    private List<MedicationModel> filterByValueSet(List<MedicationModel> list, List<String> valueSetOIDList, boolean includeOnMatch) {
//        if (list == null) return null;
//
//        List<MedicationModel> filtered = new ArrayList<>();
//
//        logger.debug("in filterByValueSet(includeOnMatch={}) - list.size() = {}", includeOnMatch, list.size());
//
//        List<Concept> concepts = new ArrayList<>();
//        for (String oid : valueSetOIDList) {
//            ValueSet valueSet = valueSetService.getValueSet(oid);
//            if (valueSet != null && valueSet.getConcepts() != null) {
//                concepts.addAll(valueSet.getConcepts());
//            } else {
//                logger.warn("ValueSet with OID={} does not exist and / or has no concepts!", oid);
//            }
//        }
//
//        logger.debug("filtering Medications -");
//        for (MedicationModel item : list) {
//            logger.debug(" - processing {} (id={}) -", item.getDescription(), item.getSourceId());
//
//            boolean matches = false;
//            for (Concept c : concepts) {
//                String codeSystem = CodeSystemUtil.getUrl(c.getCodeSystem());
//                if (item.matches(codeSystem, c.getCode())) {
//                    logger.debug("   - matches codeSystem={}, code={}!", codeSystem, c.getCode());
//                    matches = true;
//                    break;
//                }
//            }
//
//            if ((includeOnMatch && matches) || (!includeOnMatch && !matches)) {
//                logger.debug("   - adding to filtered list");
//                filtered.add(item);
//            }
//        }
//        logger.debug("done filtering Medications.  filtered.size() = {}", filtered.size());
//
//        return filtered;
//    }

    private List<String> getAntihypertensiveMedicationValueSetOIDsList() {
        String csv = env.getProperty("vsac.antihypertensive-medication-valueset.oid.csv");
        return Arrays.asList(csv.split("\\s*,\\s*"));
    }
}
