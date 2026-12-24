package com.epam.erms.service.validation;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.epam.erms.common.Violation;
import com.epam.erms.domain.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** EPMCDMETST-83602 */
class PolicyValidationServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2025, 6, 30);

    private final PolicyRules rules = new PolicyRules();
    private final PolicyValidationService service = new PolicyValidationService(List.of(rules.atLeastOneItem(),
            rules.activeCategory(), rules.notFutureDate(), rules.withinWindow(), rules.withinLimit(),
            rules.receiptPresent(), rules.activeApprover()));

    private List<String> validate(String amount, LocalDate date, Set<Long> withReceipt) {
        Category meals = new Category();
        meals.id = 1L;
        meals.perItemLimit = new BigDecimal("75.00");
        LineItem line = item(10, 1, amount, "Cafe");
        line.expenseDate = date;
        return service.validate(new SubmissionContext(List.of(line), Map.of(1L, meals), withReceipt,
                new PolicyConfig(), TODAY, user(2, "m", null, Role.MANAGER)))
                .stream().map(Violation::rule).toList();
    }

    @Test
    void allViolationsAreReturnedTogether() {
        assertEquals(List.of("V-05", "V-06"), validate("80.00", TODAY, Set.of()));
    }

    @Test
    void boundariesAreInclusive() {
        assertEquals(List.of(), validate("25.00", TODAY.minusDays(90), Set.of()));
        assertEquals(List.of(), validate("75.00", TODAY, Set.of(10L)));
    }

    @Test
    void valuesJustOutsideTheBoundariesFail() {
        assertEquals(List.of("V-04", "V-06"), validate("25.01", TODAY.minusDays(91), Set.of()));
    }
}
