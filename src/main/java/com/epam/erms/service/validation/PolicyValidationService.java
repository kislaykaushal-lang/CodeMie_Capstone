package com.epam.erms.service.validation;

import com.epam.erms.common.Violation;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PolicyValidationService {
    private final List<PolicyRule> rules;

    public PolicyValidationService(List<PolicyRule> rules) {
        this.rules = rules;
    }

    /** Runs every rule and returns all violations together. */
    public List<Violation> validate(SubmissionContext context) {
        return rules.stream().flatMap(r -> r.check(context).stream()).toList();
    }
}
