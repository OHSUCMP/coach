package edu.ohsu.cmp.coach.controller;

import edu.ohsu.cmp.coach.entity.GoalHistory;
import edu.ohsu.cmp.coach.entity.MyGoal;
import edu.ohsu.cmp.coach.model.AchievementStatus;
import edu.ohsu.cmp.coach.model.AuditSeverity;
import edu.ohsu.cmp.coach.model.GoalHistoryModel;
import edu.ohsu.cmp.coach.model.GoalModel;
import edu.ohsu.cmp.coach.model.redcap.RandomizationGroup;
import edu.ohsu.cmp.coach.prevent.PreventOutcome;
import edu.ohsu.cmp.coach.prevent.PreventRiskFactors;
import edu.ohsu.cmp.coach.prevent.PreventSex;
import edu.ohsu.cmp.coach.prevent.RiskHorizon;
import edu.ohsu.cmp.coach.service.GoalService;
import edu.ohsu.cmp.coach.service.PREVENTService;
import edu.ohsu.cmp.coach.workspace.UserWorkspace;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Controller
@RequestMapping("/goals")
public class GoalsController extends BaseController {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Autowired
    private GoalService goalService;

    @Autowired
    private PREVENTService preventService;

    @GetMapping(value={"", "/"})
    public String view(HttpSession session, Model model) {
        String sessionId = session.getId();
        if (userWorkspaceService.exists(sessionId)) {
            setCommonViewComponents(sessionId, model);
            UserWorkspace workspace = userWorkspaceService.get(sessionId);
            model.addAttribute("randomizationGroup", workspace.getActiveRandomizationGroup());
            model.addAttribute("isEnhancedView", workspace.getActiveRandomizationGroup() == RandomizationGroup.ENHANCED);
            model.addAttribute("patient", workspace.getPatient());
            model.addAttribute("bpGoal", goalService.getCurrentBPGoal(sessionId));
            model.addAttribute("hasOtherGoals", goalService.hasAnyLocalNonBPGoals(sessionId));
            model.addAttribute("pageStyles", new String[] { "goals.css?v=1" });
            model.addAttribute("pageScripts", new String[] { "goals.js?v=2" });
            model.addAttribute("pageWebjars", new String[] {
                    "jquery.inputmask/jquery.inputmask.js",
                    "jquery.inputmask/bindings/inputmask.binding.js"
            });

            PreventRiskFactors defaultPreventRiskFactors = preventService.getRiskFactors(sessionId);
            if (defaultPreventRiskFactors.age() <= 79) {
                PreventOutcome defaultPreventOutcome = PreventOutcome.ASCVD;
                RiskHorizon defaultPreventRiskHorizon = RiskHorizon.TEN_YEAR;
                Double defaultPreventRisk = null;   // remains null if FHIR-derived risk factors are missing or out of range
                try {
                    defaultPreventRisk = preventService.calculateRisk(defaultPreventOutcome, defaultPreventRiskHorizon, defaultPreventRiskFactors);
                } catch (IllegalArgumentException iae) {
                    logger.warn("unable to calculate default PREVENT risk for session {} - {}", sessionId, iae.getMessage());
                }
                model.addAttribute("showPrevent", true);
                model.addAttribute("defaultPreventRiskFactors", defaultPreventRiskFactors);
                model.addAttribute("defaultPreventOutcome", PreventOutcome.ASCVD);
                model.addAttribute("defaultPreventRiskHorizon", RiskHorizon.TEN_YEAR);
                model.addAttribute("defaultPreventRisk", defaultPreventRisk);
            } else {
                model.addAttribute("showPrevent", false);
            }

            auditService.doAudit(sessionId, AuditSeverity.INFO, "visited goals page");

            return "goals";

        } else {
            return "redirect:" + getLaunchRedirect();
        }
    }

    @PostMapping("other-goals")
    public ResponseEntity<List<GoalModel>> getOtherGoalsList(HttpSession session) {
        List<GoalModel> list = new ArrayList<GoalModel>();
        for (MyGoal g : goalService.getAllLocalNonBPGoals(session.getId())) {
            list.add(new GoalModel(g));
        }

        Collections.sort(list);

        return ResponseEntity.ok(list);
    }

    @PostMapping("create")
    public ResponseEntity<GoalModel> create(HttpSession session,
                                            @RequestParam String extGoalId,
                                            @RequestParam String referenceSystem,
                                            @RequestParam String referenceCode,
                                            @RequestParam String referenceDisplay,
                                            @RequestParam String goalText,
                                            @RequestParam Long targetDateTS) {

        Date targetDate = new Date(targetDateTS);

        MyGoal myGoal = goalService.getLocalGoal(session.getId(), extGoalId);
        if (myGoal == null) {
            myGoal = new MyGoal(extGoalId, referenceSystem, referenceCode, referenceDisplay, goalText, targetDate);
            myGoal = goalService.create(session.getId(), myGoal);

            auditService.doAudit(session.getId(), AuditSeverity.INFO, "created goal", "id=" + myGoal.getId());

            // the goal was created in response to a suggestion.
            // they took the suggestion, so remove it from the list to consider
            UserWorkspace workspace = userWorkspaceService.get(session.getId());
            workspace.deleteSuggestion(extGoalId);

            return ResponseEntity.ok(new GoalModel(myGoal));

        } else {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
        }
    }

    @PostMapping("update-bp")
    public ResponseEntity<GoalModel> updatebp(HttpSession session,
                                              @RequestParam Integer systolicTarget,
                                              @RequestParam Integer diastolicTarget) {

        MyGoal goal = goalService.getCurrentLocalBPGoal(session.getId());
        if (goal != null) {
            goal.setGoalText("Target BP: " + systolicTarget + "/" + diastolicTarget);
            goal.setSystolicTarget(systolicTarget);
            goal.setDiastolicTarget(diastolicTarget);
            goal.setCreatedDate(new Date()); // ensure that this BP goal is now considered the most recent
            goal = goalService.update(goal);

            auditService.doAudit(session.getId(), AuditSeverity.INFO, "updated BP goal", "id=" + goal.getId() +
                    ", new target=" + systolicTarget + "/" + diastolicTarget);

        } else {
            goal = goalService.create(session.getId(), new MyGoal(fcm.getBpPanelCommonCoding(),
                    systolicTarget, diastolicTarget));

            auditService.doAudit(session.getId(), AuditSeverity.INFO, "created BP goal", "id=" + goal.getId() +
                    ", target=" + systolicTarget + "/" + diastolicTarget);
        }

        UserWorkspace workspace = userWorkspaceService.get(session.getId());
        if ( ! workspace.getBpGoalUpdated() ) {
            workspace.setBpGoalUpdated(true);
        }

        return ResponseEntity.ok(new GoalModel(goal));
    }

    @PostMapping("update-status")
    public ResponseEntity<GoalHistoryModel> updateStatus(HttpSession session,
                                                         @RequestParam String extGoalId,
                                                         @RequestParam("achievementStatus") String achievementStatusStr) {

        // todo : this may need to be adjusted to handle a case where there is no persisted Goal
        //        for the specified extGoalId (there see the "BehaviorGoal Exists" patient in Logica)
        //        note that the Logica test patient above may trigger an unrealistic scenario, in
        //        which case this is probably a non-issue, but this should be considered

        MyGoal g = goalService.getLocalGoal(session.getId(), extGoalId);
        GoalHistory gh = new GoalHistory(AchievementStatus.valueOf(achievementStatusStr), g);
        gh = goalService.createHistory(gh);

        auditService.doAudit(session.getId(), AuditSeverity.INFO, "updated goal status", "goalId=" + g.getId() +
                ", historyId=" + gh.getId() + ", achievementStatus=" + achievementStatusStr);

        return ResponseEntity.ok(new GoalHistoryModel(gh));
    }

    @PostMapping("calculate-prevent-risk")
    public ResponseEntity<?> calculatePREVENTRisk(HttpSession session,
                                                  @RequestParam("outcome") String outcomeStr,
                                                  @RequestParam("riskHorizon") String riskHorizonStr,
                                                  @RequestParam("sex") String sexStr,
                                                  @RequestParam("age") Double age,
                                                  @RequestParam("totalCholesterol") Double totalCholesterol,
                                                  @RequestParam("hdlCholesterol") Double hdlCholesterol,
                                                  @RequestParam("systolic") Double systolic,
                                                  @RequestParam("hasDiabetes") Boolean hasDiabetes,
                                                  @RequestParam("currentSmoker") Boolean currentSmoker,
                                                  @RequestParam("BMI") Double BMI,
                                                  @RequestParam("eGFR") Double eGFR,
                                                  @RequestParam("onHypertensionMedications") Boolean onHypertensionMedications,
                                                  @RequestParam("onCholesterolMedications") Boolean onCholesterolMedications) {

        try {
            PreventOutcome outcome = PreventOutcome.valueOf(outcomeStr);
            RiskHorizon horizon = RiskHorizon.valueOf(riskHorizonStr);
            PreventSex sex = PreventSex.parse(sexStr);
            PreventRiskFactors riskFactors = new PreventRiskFactors(sex, age, totalCholesterol, hdlCholesterol, systolic,
                    hasDiabetes, currentSmoker, BMI, eGFR, onHypertensionMedications, onCholesterolMedications);

            return ResponseEntity.ok(preventService.calculateRisk(outcome, horizon, riskFactors));

        } catch (IllegalArgumentException iae) {
            logger.warn("unable to calculate PREVENT risk for session {} - {}", session.getId(), iae.getMessage());
            return ResponseEntity.badRequest().body(iae.getMessage());
        }
    }
}
