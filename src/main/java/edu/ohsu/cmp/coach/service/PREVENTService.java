package edu.ohsu.cmp.coach.service;

import edu.ohsu.cmp.coach.prevent.PreventCalculator;
import edu.ohsu.cmp.coach.prevent.PreventOutcome;
import edu.ohsu.cmp.coach.prevent.PreventRiskFactors;
import edu.ohsu.cmp.coach.prevent.RiskHorizon;
import org.springframework.stereotype.Service;

@Service
public class PREVENTService extends BaseService {

    public double calculateRisk(PreventOutcome outcome,
                                RiskHorizon horizon,
                                PreventRiskFactors riskFactors) {
        return PreventCalculator.calculateRisk(outcome, horizon, riskFactors);
    }

}
