package com.epam.erms.service.validation;

import com.epam.erms.common.Violation;
import com.epam.erms.domain.Category;
import com.epam.erms.domain.LineItem;
import com.epam.erms.domain.Role;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Validation rules V-01 to V-07. */
@Configuration
public class PolicyRules {
    @Bean
    public PolicyRule atLeastOneItem() {
        return c -> c.items().isEmpty()
                ? List.of(new Violation(null, "V-01", "Claim has no line items")) : List.of();
    }

    @Bean
    public PolicyRule activeCategory() {
        return c -> perItem(c, i -> {
            Category category = c.categories().get(i.categoryId);
            return category == null || !category.active;
        }, "V-02", "Category is not active");
    }

    @Bean
    public PolicyRule notFutureDate() {
        return c -> perItem(c, i -> i.expenseDate.isAfter(c.today()), "V-03", "Expense date is in the future");
    }

    @Bean
    public PolicyRule withinWindow() {
        return c -> perItem(c, i -> i.expenseDate.isBefore(c.today().minusDays(c.config().submissionWindowDays)),
                "V-04", "Expense date is outside the submission window");
    }

    @Bean
    public PolicyRule withinLimit() {
        return c -> perItem(c, i -> {
            Category category = c.categories().get(i.categoryId);
            return category != null && i.amount.compareTo(category.perItemLimit) > 0;
        }, "V-05", "Amount exceeds the category limit");
    }

    @Bean
    public PolicyRule receiptPresent() {
        return c -> perItem(c, i -> i.amount.compareTo(c.config().receiptThreshold) > 0
                && !c.itemIdsWithReceipt().contains(i.id), "V-06", "Receipt is required");
    }

    @Bean
    public PolicyRule activeApprover() {
        return c -> c.approver() == null || !c.approver().active || !c.approver().roles.contains(Role.MANAGER)
                ? List.of(new Violation(null, "V-07", "No active approver is assigned")) : List.of();
    }

    private static List<Violation> perItem(SubmissionContext context, Predicate<LineItem> broken, String rule,
            String message) {
        return context.items().stream().filter(broken).map(i -> new Violation(i.id, rule, message)).toList();
    }
}
