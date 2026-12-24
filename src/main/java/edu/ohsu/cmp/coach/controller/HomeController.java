package edu.ohsu.cmp.coach.controller;

import edu.ohsu.cmp.coach.entity.MyPatient;
import edu.ohsu.cmp.coach.entity.Outcome;
import edu.ohsu.cmp.coach.exception.DataException;
import edu.ohsu.cmp.coach.model.*;
import edu.ohsu.cmp.coach.model.cqfruler.CDSHook;
import edu.ohsu.cmp.coach.model.omron.OmronStatus;
import edu.ohsu.cmp.coach.model.omron.OmronStatusData;
import edu.ohsu.cmp.coach.model.recommendation.Card;
import edu.ohsu.cmp.coach.model.redcap.RandomizationGroup;
import edu.ohsu.cmp.coach.model.redcap.RedcapParticipantInfo;
import edu.ohsu.cmp.coach.prevent.PreventRiskScore;
import edu.ohsu.cmp.coach.service.*;
import edu.ohsu.cmp.coach.session.ProvisionalSessionCacheData;
import edu.ohsu.cmp.coach.util.FhirUtil;
import edu.ohsu.cmp.coach.workspace.UserWorkspace;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpServerErrorException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

@Controller
public class HomeController extends BaseController {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Autowired
    private SessionService sessionService;

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private BloodPressureService bpService;

    @Autowired
    private PulseService pulseService;

    @Autowired
    private GoalService goalService;

    @Autowired
    private PREVENTService preventService;

    @Autowired
    private MedicationService medicationService;

    @Autowired
    private OmronService omronService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private REDCapService redCapService;

    @Autowired
    private AdverseEventService adverseEventService;

    @Value("${system.status-message}")
    private String systemStatusMessage;

    @Value("${end-of-study.control-message-html}")
    private String endOfStudyControlMessage;

    @Value("${end-of-study.intervention-message-html}")
    private String endOfStudyInterventionMessage;

    @GetMapping(value = {"", "/"})
    public String view(HttpSession session, Model model,
                       @RequestParam(name = "bandwidth", required = false) Number bandwidthOverride) throws Exception {

        String sessionId = session.getId();
        if (userWorkspaceService.exists(sessionId)) {
            logger.info("session exists.  requesting data for session {}", sessionId);

            UserWorkspace workspace = userWorkspaceService.get(sessionId);
            logger.info("Randomization group for user: {}", workspace.getRandomizationGroup());

            setCommonViewComponents(sessionId, model);
            model.addAttribute("sessionEstablished", true);
            model.addAttribute("loessBandwidth", bandwidthOverride == null ? -1:bandwidthOverride);
            model.addAttribute("pageStyles", new String[] { "home.css?v=17", "recommendations.css?v=5" });
            model.addAttribute("pageWebjars", new String[] {
                    "jquery.inputmask/jquery.inputmask.js",
                    "jquery.inputmask/bindings/inputmask.binding.js",
                    "chart.js/dist/chart.min.js",
                    "chartjs-adapter-date-fns/dist/chartjs-adapter-date-fns.bundle.min.js",
                    "chartjs-plugin-annotation/dist/chartjs-plugin-annotation.min.js"
            });

            model.addAttribute("pageScripts", new String[] {
                    "science.js/science.v1.js",
                    "science.js/lib/d3/d3.js",
                    "home.js?v=11",
                    "recommendations.js?v=6",
                    "bpchart.js"
            });
            model.addAttribute("patient", workspace.getPatient());
            model.addAttribute("bpGoal", goalService.getCurrentBPGoal(sessionId));
            model.addAttribute("bpGoalUpdated", workspace.getBpGoalUpdated());
            model.addAttribute("randomizationGroup", String.valueOf(workspace.getActiveRandomizationGroup()));

            Boolean showClearSupplementalData = StringUtils.equalsIgnoreCase(env.getProperty("feature.clear-supplemental-data.enabled"), "true");
            model.addAttribute("showClearSupplementalData", showClearSupplementalData);

            model.addAttribute("omronAuthRequestUrl", omronService.getAuthorizationRequestUrl());

            // initial Omron status display; mirrors populateOmronStatus() in home.js, which refreshes it client-side
            OmronStatusData omronStatus = workspace.getOmronSynchronizationStatus();
            model.addAttribute("omronSynchronizing", omronStatus.getStatus() == OmronStatus.INITIATING_SYNC ||
                    omronStatus.getStatus() == OmronStatus.SYNCHRONIZING);
            if (omronStatus.getStatus() == OmronStatus.READY && omronStatus.getLastUpdated() != null) {
                model.addAttribute("omronLastUpdated", omronStatus.getLastUpdatedString());
            }

            List<PreventRiskScore> preventRisk = null;   // remains null if FHIR-derived risk factors are missing or out of range
            try {
                preventRisk = preventService.calculateRisk(preventService.getRiskFactors(sessionId));
            } catch (IllegalArgumentException iae) {
                logger.warn("unable to calculate PREVENT risk for session {} - {}", sessionId, iae.getMessage());
            }
            model.addAttribute("preventRisk", preventRisk);
            model.addAttribute("hasPreventRisk", preventRisk != null && ! preventRisk.isEmpty());

            try {
                List<CDSHook> list = recommendationService.getOrderedCDSHooks(sessionId);
                model.addAttribute("cdshooks", list);

            } catch (Exception e) {
                // fail gracefully if the recommendation engine isn't running for some reason
                logger.error("caught {} getting recommendations list - {}", e.getClass().getName(), e.getMessage(), e);
                model.addAttribute("cdshooks", new ArrayList<CDSHook>());
            }

            // Only show the AE Survey link if REDCap is enabled and this is a patient. The link may not exist otherwise.
            if (redCapService.isRedcapEnabled() && Audience.PATIENT.equals(workspace.getAudience())) {
                RedcapParticipantInfo redcapParticipantInfo = redCapService.getParticipantInfo(workspace.getRedcapId());
                if (redCapService.isUsersWithoutRedcapRecordBypassStudyEnabled() && ! redcapParticipantInfo.getExists()) {
                    // this is fine.  do not add AE survey link
                    logger.debug("not adding AE survey link for session {}, user is not in study", sessionId);

                } else {
                    model.addAttribute("aeSurveyLink", redCapService.getAESurveyLink(workspace.getRedcapId()));
                }
            }
            // If this is a Care Team login and the patient needs to be enrolled, show a banner
            if (Audience.CARE_TEAM.equals(workspace.getAudience()) && workspace.getRequiresEnrollment()) {
                model.addAttribute("enrollmentBanner", true);
            }

            if (Audience.PATIENT.equals(workspace.getAudience()) && workspace.isHasCompletedStudy() && ! workspace.isConfirmedEndOfStudy()) {
                model.addAttribute("showEndOfStudyMessage", true);
                if (workspace.getRandomizationGroup() == RandomizationGroup.BASIC && StringUtils.isNotBlank(endOfStudyControlMessage)) {
                    model.addAttribute("endOfStudyMessage", endOfStudyControlMessage);
                } else if (workspace.getRandomizationGroup() == RandomizationGroup.ENHANCED && StringUtils.isNotBlank(endOfStudyInterventionMessage)) {
                    model.addAttribute("endOfStudyMessage", endOfStudyInterventionMessage);
                }
            }

            if (StringUtils.isNotBlank(systemStatusMessage)) {
                model.addAttribute("systemStatusMessage", systemStatusMessage);
            }

            auditService.doAudit(sessionId, AuditSeverity.INFO, "visited home page");

            return "home";

        } else if (sessionService.existsProvisional(sessionId)) {
            logger.info("provisional session exists.  starting REDCap workflow for session {}", sessionId);

            // we get here if the user hasn't completed REDCap enrollment, has denied consent, or withdrew
            ProvisionalSessionCacheData cacheData = sessionService.getProvisionalSessionData(sessionId);
            MyPatient patient = patientService.getMyPatient(cacheData.getCredentials().getPatientId());
            sessionService.expireProvisional(sessionId);

            RedcapParticipantInfo redcapParticipantInfo = redCapService.getParticipantInfo(patient.getRedcapId());
            if ( ! redcapParticipantInfo.getExists() ) {
                // If they are not in REDCap yet, create them and forward them to the entry survey
                logger.info("REDCap workflow: Creating REDCap participant record with REDCap COACH Id {} and forwarding to the entry survey", redcapParticipantInfo.getCoachId());
                String recordId = redCapService.createSubjectInfoRecord(redcapParticipantInfo.getCoachId());
                String entrySurveyLink = redCapService.getEntrySurveyLink(recordId);

                auditService.doAudit(patient, AuditSeverity.INFO, "accessed REDCap entry survey", "participant info did not exist");

                return "redirect:" + entrySurveyLink;

            } else if ( ! redcapParticipantInfo.getIsInformationSheetComplete() ) {
                // If they haven't gotten past the entry survey and don't have a queue yet, send them back to the entry survey
                logger.info("REDCap workflow: Forwarding {} to the entry survey", redcapParticipantInfo.getCoachId());
                String entrySurveyLink = redCapService.getEntrySurveyLink(redcapParticipantInfo.getRecordId());

                auditService.doAudit(patient, AuditSeverity.INFO, "accessed REDCap entry survey", "information sheet was incomplete");

                return "redirect:" + entrySurveyLink;

            } else if (redcapParticipantInfo.getHasConsentRecord() && ! redcapParticipantInfo.getIsConsentGranted()) {
                // If consent record exists and the answer is no, exit
                logger.info("REDCap workflow: Participant {} denied consent. Forwarding to consent-previously-denied.", redcapParticipantInfo.getCoachId());
                setCommonViewComponents(model);

                auditService.doAudit(patient, AuditSeverity.INFO, "access denied", "participant did not grant consent");

                return "consent-previously-denied";

            } else if ( ! redcapParticipantInfo.getHasConsentRecord() || ! redcapParticipantInfo.getIsRandomized()) {
                // If there is no consent or randomization record, forward them to their survey queue
                logger.info("REDCap workflow: Forwarding {} to the survey queue to complete enrollment.", redcapParticipantInfo.getCoachId());
                String surveyQueueLink = redCapService.getSurveyQueueLink(redcapParticipantInfo.getRecordId());

                auditService.doAudit(patient, AuditSeverity.INFO, "accessed REDCap survey queue", "participant has no consent record, or has not been randomized");

                return "redirect:" + surveyQueueLink;

            } else if (redcapParticipantInfo.getIsWithdrawn()) {
                // If withdrawn, exit
                logger.info("REDCap workflow: Participant {} has withdrawn. Forwarding to withdrawn page.", redcapParticipantInfo.getCoachId());
                setCommonViewComponents(model);

                auditService.doAudit(patient, AuditSeverity.INFO, "access denied", "participant has withdrawn from the study");

                return "withdrawn";

            } else if (redcapParticipantInfo.isHasCompletedStudy()) {
                // if they've completed the study, and we're working with a provisional session, continued use has been prohibited,
                // so display the end-of-study message in a static page.

                logger.info("REDCap workflow: Participant {} has completed the study.", redcapParticipantInfo.getCoachId());
                setCommonViewComponents(model);

                if (redcapParticipantInfo.getRandomizationGroup() == RandomizationGroup.BASIC) {
                    model.addAttribute("endOfStudyMessage", endOfStudyControlMessage);
                } else if (redcapParticipantInfo.getRandomizationGroup() == RandomizationGroup.ENHANCED) {
                    model.addAttribute("endOfStudyMessage", endOfStudyInterventionMessage);
                }

                patientService.setConfirmedEndOfStudy(patient.getId(), true);

                auditService.doAudit(patient, AuditSeverity.INFO, "access denied", "participant has completed their participation in the COACH study");

                return "end-of-study";

            } else {
                logger.error("REDCap workflow: Participant {} is actively enrolled but cannot access COACH.", redcapParticipantInfo.getRecordId());

                auditService.doAudit(patient, AuditSeverity.ERROR, "enrolled but cannot access COACH");

                return "error";
            }

        } else {
            return "redirect:" + getLaunchRedirect();
        }
    }

    @PostMapping("blood-pressure-observations-list")
    public ResponseEntity<List<BloodPressureModel>> getBloodPressureObservations(HttpSession session) throws DataException {
        List<BloodPressureModel> list = bpService.getBloodPressureReadings(session.getId());
        return ResponseEntity.ok(list);
    }

    @PostMapping("pulse-observations-list")
    public ResponseEntity<List<PulseModel>> getPulseObservations(HttpSession session) throws DataException {
        List<PulseModel> list = pulseService.getPulseReadings(session.getId());
        return ResponseEntity.ok(list);
    }

    @PostMapping("recommendation")
    public Callable<ResponseEntity<List<Card>>> getRecommendation(HttpSession session,
                                                                  @RequestParam("id") String hookId) {
        return new Callable<>() {
            public ResponseEntity<List<Card>> call() throws Exception {
                try {
                    UserWorkspace workspace = userWorkspaceService.get(session.getId());

                    List<Card> cards = workspace.getCards(hookId);
                    logger.info("got cards for hookId={}!", hookId);

                    return ResponseEntity.ok(cards);

                } catch (RuntimeException re) {
                    logger.error("caught {} getting recommendations for {} - {}",
                            re.getClass().getName(), hookId, re.getMessage(), re);

                    auditService.doAudit(session.getId(), AuditSeverity.ERROR, "recommendation exception", "encountered " +
                            re.getClass().getSimpleName() + " getting recommendations for " + hookId + " - " +
                            re.getMessage());

                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                }
            }
        };
    }

    @PostMapping("medications-list")
    public ResponseEntity<List<MedicationModel>> getMedications(HttpSession session) {
        try {
            List<MedicationModel> list = filterDuplicates(medicationService.getAntihypertensiveMedications(session.getId()));

            return ResponseEntity.ok(new ArrayList<>(list));

        } catch (HttpServerErrorException.InternalServerError ise) {
            logger.error("caught {} getting medications - {}", ise.getClass().getName(), ise.getMessage(), ise);
            throw ise;
        }
    }

    @PostMapping("adverse-events-list")
    public ResponseEntity<List<AdverseEventModel>> getAdverseEvents(HttpSession session) {
        try {
            List<AdverseEventModel> list = new ArrayList<>();

            for (AdverseEventModel ae : adverseEventService.getAdverseEvents(session.getId())) {
                if (ae.hasOutcome(Outcome.ONGOING)) {
                    list.add(ae);
                }
            }

            return ResponseEntity.ok(new ArrayList<>(list));

        } catch (HttpServerErrorException.InternalServerError ise) {
            logger.error("caught {} getting adverse events - {}", ise.getClass().getName(), ise.getMessage(), ise);
            throw ise;
        }
    }

    private List<MedicationModel> filterDuplicates(List<MedicationModel> modelList) {
        Map<String, MedicationModel> map = new LinkedHashMap<String, MedicationModel>();

        for (MedicationModel m : modelList) {
            String key = m.getDescription();

            if (map.containsKey(key)) {
                Long tsNew = m.getEffectiveTimestamp();
                if (tsNew != null) {    // if the new one has no timestamp, keep the existing one
                    Long tsMapped = map.get(key).getEffectiveTimestamp();
                    if (tsMapped == null || tsNew > tsMapped) {
                        map.put(key, m);
                    }
                }

            } else {
                map.put(key, m);
            }
        }

        return new ArrayList<>(map.values());
    }

    @GetMapping("metadata")
    public ResponseEntity<String> getMetadata(HttpSession session) {
        UserWorkspace workspace = userWorkspaceService.get(session.getId());
        return ResponseEntity.ok(FhirUtil.toJson(workspace.getFhirCredentialsWithClient().getMetadata()));
    }

    @GetMapping("recommendation-service-status")
    public ResponseEntity<String> getRecommendationServiceStatus() {
        return recommendationService.isRunning() ?
            ResponseEntity.ok("Running") :
            ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Not Running");
    }
}
