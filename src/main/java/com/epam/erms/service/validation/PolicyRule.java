package com.epam.erms.service.validation;

import com.epam.erms.common.Violation;
import java.util.List;

public interface PolicyRule {
    List<Violation> check(SubmissionContext context);
}
