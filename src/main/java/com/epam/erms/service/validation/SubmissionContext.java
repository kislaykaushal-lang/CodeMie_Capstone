package com.epam.erms.service.validation;

import com.epam.erms.domain.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** approver is null when the owner has no assigned manager. */
public record SubmissionContext(List<LineItem> items, Map<Long, Category> categories, Set<Long> itemIdsWithReceipt,
        PolicyConfig config, LocalDate today, User approver) {
}
