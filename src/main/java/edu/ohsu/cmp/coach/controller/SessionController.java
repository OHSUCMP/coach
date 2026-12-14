package edu.ohsu.cmp.coach.controller;

import edu.ohsu.cmp.coach.entity.MyPatient;
import edu.ohsu.cmp.coach.exception.CaseNotHandledException;
import edu.ohsu.cmp.coach.exception.ConfigurationException;
import edu.ohsu.cmp.coach.exception.REDCapException;
import edu.ohsu.cmp.coach.model.Audience;
import edu.ohsu.cmp.coach.model.AuditSeverity;
import edu.ohsu.cmp.coach.model.RedcapDataAccessGroup;
import edu.ohsu.cmp.coach.model.fhir.FHIRCredentials;
import edu.ohsu.cmp.coach.model.redcap.RandomizationGroup;
import edu.ohsu.cmp.coach.model.redcap.RedcapParticipantInfo;
import edu.ohsu.cmp.coach.service.PatientService;
import edu.ohsu.cmp.coach.service.REDCapService;
import edu.ohsu.cmp.coach.service.SessionService;
import edu.ohsu.cmp.coach.workspace.UserWorkspace;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.Duration;

@Controller
public class SessionController extends BaseController {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    public static final String PATIENT_NOT_ACTIVE_RESPONSE = "PATIENT_NOT_ACTIVE";

    private static final Duration AUDIENCE_COOKIE_MAX_AGE = Duration.ofDays(400);

    @Autowired
    private SessionService sessionService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private REDCapService redCapService;

    @Value("#{new Boolean('${security.browser.cache-credentials}')}")
    private Boolean cacheCredentials;

    @Value("${smart.patient.scope}")
    private String patientScope;

    @Value("${smart.patient.iss}")
    private String patientIss;

    @Value("${smart.patient.clientId}")
    private String patientClientId;

    @Value("${smart.provider.scope}")
    private String providerScope;

    @Value("${smart.provider.iss}")
    private String providerIss;

    @Value("${smart.provider.clientId}")
    private String providerClientId;

    @Value("${smart.redirectUri}")
    private String redirectURI;

    @Value("${redcap.data-access-group}")
    private String redcapDataAccessGroupStr;

    @Value("#{new Boolean('${end-of-study.permit-continued-use}')}")
    protected Boolean endOfStudyPermitContinuedUse;

    @GetMapping("health")
    public String health() {
        return "health";
    }

    @GetMapping(value = {"launch-provider", "launch-ehr"} ) // launch-ehr is deprecated
    public String launchProvider(HttpSession session, Model model) {
        sessionService.forceExpiration(session.getId());
        setCommonViewComponents(model);
        model.addAttribute("clientId", providerClientId);
        model.addAttribute("scope", providerScope);
        model.addAttribute("redirectUri", redirectURI);
        model.addAttribute("iss", providerIss);
        return "launch-provider";
    }

    @GetMapping("launch-patient")
    public String launchPatient(HttpSession session, Model model) {
        sessionService.forceExpiration(session.getId());
        setCommonViewComponents(model);
        model.addAttribute("clientId", patientClientId);
        model.addAttribute("scope", patientScope);
        model.addAttribute("redirectUri", redirectURI);
        model.addAttribute("iss", patientIss);
        return "launch-patient";
    }

    @GetMapping("smart-callback")
    public String smartCallback(Model model) {
        setCommonViewComponents(model);
        model.addAttribute("cacheCredentials", cacheCredentials);
        model.addAttribute("patientNotActiveEndpoint", "/patient-not-active");
        model.addAttribute("patientNotActiveResponse", SessionController.PATIENT_NOT_ACTIVE_RESPONSE);
        return "smart-callback";

    }

    @PostMapping("complete-handshake")
    public ResponseEntity<?> completeHandshake(HttpSession session,
                                               HttpServletResponse response,
                                               @RequestParam String clientId,
                                               @RequestParam String serverUrl,
                                               @RequestParam String bearerToken,
                                               @RequestParam String patientId,
                                               @RequestParam String userId) throws ConfigurationException, REDCapException, IOException {

        Audience audience;
        if (StringUtils.equals(clientId, patientClientId)) {
            audience = Audience.PATIENT;
        } else if (StringUtils.equals(clientId, providerClientId)) {
            audience = Audience.CARE_TEAM;
        } else {
            throw new CaseNotHandledException("couldn't determine audience from clientId=" + clientId);
        }

        ResponseCookie audienceCookie = ResponseCookie.from(AUDIENCE_COOKIE_NAME, audience.name())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(AUDIENCE_COOKIE_MAX_AGE)
                .build();
        response.addHeader("Set-Cookie", audienceCookie.toString());

        // serverUrl is supplied by the client; only permit the configured FHIR server for the resolved launch audience.
        // Use the canonical configured URL from application properties after validation, not the user-supplied value.
        String permittedServerUrl = resolvePermittedServerUrl(serverUrl, audience);
        if (permittedServerUrl == null) {
            logger.warn("rejecting prepare-session for session {} - serverUrl does not match configured issuer for audience={}",
                    session.getId(), audience);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        logger.debug("preparing {} session {}", audience, session.getId());

        FHIRCredentials credentials = new FHIRCredentials(clientId, permittedServerUrl, bearerToken, patientId, userId);
        MyPatient myPatient = patientService.getMyPatient(patientId);

        boolean requiresEnrollment = false;
        boolean hasCompletedStudy = false;
        RandomizationGroup randomizationGroup = RandomizationGroup.ENHANCED;

        if (redCapService.isRedcapEnabled()) {
            redCapService.clearCaches(myPatient.getRedcapId());
            RedcapParticipantInfo redcapParticipantInfo = redCapService.getParticipantInfo(myPatient.getRedcapId());
            if (redCapService.isUsersWithoutRedcapRecordBypassStudyEnabled() && ! redcapParticipantInfo.getExists()) {
                // literally do nothing; behave as if REDCap is not enabled.  retain all defaults from above
                logger.debug("user does not have a REDCap record, and bypass is enabled.  permitting full access for session {} -",
                        session.getId());

            } else if (redcapParticipantInfo.getIsActivelyEnrolled()) {
                randomizationGroup = redcapParticipantInfo.getRandomizationGroup();

            } else if (redcapParticipantInfo.isHasCompletedStudy()) {
                randomizationGroup = redcapParticipantInfo.getRandomizationGroup();
                hasCompletedStudy = true;

            } else {
                requiresEnrollment = true;
            }
            logger.debug("REDCap requiresEnrollment = {}", requiresEnrollment);
        }

        if (Audience.PATIENT.equals(audience)) {
            if (requiresEnrollment) {
                // REDCap is enabled and the participant is not actively enrolled (for any number of reasons)
                // cache session data somewhere well-segregated from the UserWorkspace, as a UserWorkspace must only be
                // set up for authorized users.
                // HomeController.view will handle the next step of this workflow

                sessionService.prepareProvisionalSession(session.getId(), credentials, audience);
                return ResponseEntity.ok("session provisionally established");

            } else if (hasCompletedStudy) {
                if (endOfStudyPermitContinuedUse) {
                    sessionService.prepareSession(session.getId(), credentials, audience, randomizationGroup, false, true);
                    return ResponseEntity.ok("session configured successfully");

                } else {
                    sessionService.prepareProvisionalSession(session.getId(), credentials, audience);
                    return ResponseEntity.ok("session provisionally established");
                }

            } else {
                sessionService.prepareSession(session.getId(), credentials, audience, randomizationGroup, false, false);
                return ResponseEntity.ok("session configured successfully");
            }

        } else if (Audience.CARE_TEAM.equals(audience)) {
            RedcapDataAccessGroup dag = RedcapDataAccessGroup.fromTag(redcapDataAccessGroupStr);  // this is for sure a valid value at this point, see RedcapConfigurationValidator for details

            if (dag == RedcapDataAccessGroup.OHSU || dag == RedcapDataAccessGroup.MU) {
                // for OHSU and MU, simply display the enhanced view for the patient, irrespective of the patient's
                // randomization group, and irrespective of whether or not the patient is actively enrolled

                sessionService.prepareSession(session.getId(), credentials, audience, RandomizationGroup.ENHANCED, requiresEnrollment, false);
                return ResponseEntity.ok("care team session established");

            } else if (dag == RedcapDataAccessGroup.VUMC) {
                // for VUMC, the flow is a little different.  we still want to display the enhanced view for the patient
                // irrespective of their randomization group, but if the patient is not actively enrolled, we want to display
                // a static "patient not active" page to the care team

                if (requiresEnrollment) {
                    // REDCap is enabled and the patient isn't actively enrolled.  display static "patient not active" page
                    return ResponseEntity.ok(PATIENT_NOT_ACTIVE_RESPONSE);

                } else {
                    sessionService.prepareSession(session.getId(), credentials, audience, RandomizationGroup.ENHANCED, requiresEnrollment, false);
                    return ResponseEntity.ok("care team session established");
                }

            } else {
                throw new CaseNotHandledException("no case exists for handling data access group=" + dag);
            }

        } else {
            throw new CaseNotHandledException("no case exists for handling audience=" + audience);
        }
    }

    private String resolvePermittedServerUrl(String serverUrl, Audience audience) {
        String normalizedServerUrl = StringUtils.removeEnd(serverUrl, "/");

        if (StringUtils.isBlank(normalizedServerUrl)) {
            return null;
        }

        String configuredIssuer = switch (audience) {
            case PATIENT -> patientIss;
            case CARE_TEAM -> providerIss;
        };

        return StringUtils.equals(normalizedServerUrl, StringUtils.removeEnd(configuredIssuer, "/")) ?
                configuredIssuer :
                null;
    }

    @PostMapping("validate-session")
    public ResponseEntity<?> validateSession(HttpSession session) {
        logger.debug("validating session {} - exists? --> {}", session.getId(), userWorkspaceService.exists(session.getId()));
        return userWorkspaceService.exists(session.getId()) ?
                ResponseEntity.ok(true) :
                ResponseEntity.ok(false);
    }

    @GetMapping("unauthorized")
    public String unauthorized(HttpSession session) {
        return "unauthorized";
    }

    @GetMapping("patient-not-active")
    public String patientNotActive(HttpSession session, Model model) {
        setCommonViewComponents(model);
        return "patient-not-active";
    }

    @GetMapping("logout")
    public String logout(HttpSession session) {
        if (userWorkspaceService.exists(session.getId())) {
            auditService.doAudit(session.getId(), AuditSeverity.INFO, "logged out"); // must occur before expire action
            sessionService.forceExpiration(session.getId());
        }

        session.invalidate();

        return "logout";
    }

    @GetMapping("inactivity-logout")
    public String inactivityLogout(HttpSession session) {
        if (userWorkspaceService.exists(session.getId())) {
            auditService.doAudit(session.getId(), AuditSeverity.INFO, "logged out due to inactivity"); // must occur before expire action
            sessionService.forceExpiration(session.getId());
        }

        session.invalidate();

        return "inactivity-logout";
    }

    @PostMapping("clear-session")
    public ResponseEntity<?> clearSession(HttpSession session) {
        String sessionId = session.getId();
        boolean sessionExists = userWorkspaceService.exists(sessionId);

        if (sessionExists) {
            sessionService.forceExpiration(sessionId);
        }

        session.invalidate();

        return sessionExists ?
                ResponseEntity.ok("session cleared") :
                ResponseEntity.ok("no session");
    }

    @PostMapping("confirm-end-of-study")
    public ResponseEntity<?> confirmEndOfStudy(HttpSession session) {
        userWorkspaceService.get(session.getId()).setConfirmedEndOfStudy(Boolean.TRUE);
        return ResponseEntity.ok("end-of-study confirmed");
    }

    @PostMapping("refresh")
    public ResponseEntity<?> refresh(HttpSession session) {
        UserWorkspace workspace = userWorkspaceService.get(session.getId());
        logger.info("refreshing data for session={}", session.getId());
        workspace.clearCaches();
        workspace.populate();
        return ResponseEntity.ok("refreshing");
    }

    @PostMapping("clear-supplemental-data")
    public ResponseEntity<?> clearSupplementalData(HttpSession session) {
        UserWorkspace workspace = userWorkspaceService.get(session.getId());
        boolean permitClearSupplementalData = StringUtils.equalsIgnoreCase(env.getProperty("feature.clear-supplemental-data.enabled"), "true");
        if (permitClearSupplementalData) {
            logger.info("clearing supplemental data for session={}", session.getId());
            workspace.clearSupplementalData();

            auditService.doAudit(session.getId(), AuditSeverity.INFO, "cleared supplemental data");

            return ResponseEntity.ok("supplemental data cleared");

        } else {
            logger.warn("attempted to clear supplemental data for session={}, but this action is not permitted.", session.getId());

            auditService.doAudit(session.getId(), AuditSeverity.WARN, "unauthorized attempt to clear supplemental data");

            return ResponseEntity.badRequest().build();
        }
    }
}
