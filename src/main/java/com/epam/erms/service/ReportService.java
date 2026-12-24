package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {
    public record SearchFilter(ClaimStatus status, Long employeeId, Long categoryId, LocalDate startDate,
            LocalDate endDate, BigDecimal minAmount, BigDecimal maxAmount) {
    }

    public record UnpaidReport(PageResponse<Claim> claims, BigDecimal total) {
    }

    private final ClaimRepository claims;
    private final LineItemRepository items;
    private final CategoryRepository categories;
    private final UserRepository users;

    public ReportService(ClaimRepository claims, LineItemRepository items, CategoryRepository categories,
            UserRepository users) {
        this.claims = claims;
        this.items = items;
        this.categories = categories;
        this.users = users;
    }

    public PageResponse<Claim> search(CurrentUser me, SearchFilter f, int page, int size) {
        checkRange(f.startDate(), f.endDate());
        if (f.minAmount() != null && f.maxAmount() != null && f.minAmount().compareTo(f.maxAmount()) > 0) {
            throw ApiException.badRequest("minAmount must not exceed maxAmount");
        }
        Specification<Claim> spec = (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            List<Predicate> visible = new ArrayList<>();
            visible.add(cb.equal(root.get("ownerId"), me.id()));
            if (me.has(Role.FINANCE) || me.has(Role.AUDITOR)) {
                visible.add(cb.notEqual(root.get("status"), ClaimStatus.DRAFT));
            }
            if (me.has(Role.MANAGER)) {
                visible.add(cb.and(cb.equal(root.get("assignedManagerId"), me.id()),
                        cb.notEqual(root.get("status"), ClaimStatus.DRAFT)));
            }
            all.add(cb.or(visible.toArray(Predicate[]::new)));
            if (f.status() != null) {
                all.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.employeeId() != null) {
                all.add(cb.equal(root.get("ownerId"), f.employeeId()));
            }
            if (f.minAmount() != null) {
                all.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("totalAmount"), f.minAmount()));
            }
            if (f.maxAmount() != null) {
                all.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("totalAmount"), f.maxAmount()));
            }
            if (f.categoryId() != null || f.startDate() != null || f.endDate() != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<LineItem> item = sub.from(LineItem.class);
                List<Predicate> where = new ArrayList<>();
                if (f.categoryId() != null) {
                    where.add(cb.equal(item.get("categoryId"), f.categoryId()));
                }
                if (f.startDate() != null) {
                    where.add(cb.greaterThanOrEqualTo(item.<LocalDate>get("expenseDate"), f.startDate()));
                }
                if (f.endDate() != null) {
                    where.add(cb.lessThanOrEqualTo(item.<LocalDate>get("expenseDate"), f.endDate()));
                }
                sub.select(item.<Long>get("claimId")).where(where.toArray(Predicate[]::new));
                all.add(root.get("id").in(sub));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
        return PageResponse.of(claims.findAll(spec, PageResponse.request(page, size)), c -> c);
    }

    /** Totals over submitted claims; the date range applies to the UTC submission date. */
    public Map<String, BigDecimal> totals(CurrentUser me, String groupBy, LocalDate start, LocalDate end) {
        me.require(Role.FINANCE, Role.AUDITOR);
        checkRange(start, end);
        List<Claim> included = claims.findAll().stream()
                .filter(c -> c.status != ClaimStatus.DRAFT && c.status != ClaimStatus.CANCELLED)
                .filter(c -> start == null || !submittedOn(c).isBefore(start))
                .filter(c -> end == null || !submittedOn(c).isAfter(end))
                .toList();
        Map<String, BigDecimal> result = new TreeMap<>();
        switch (groupBy) {
            case "status" -> included.forEach(c -> result.merge(c.status.name(), c.totalAmount, BigDecimal::add));
            case "period" -> included.forEach(c ->
                    result.merge(submittedOn(c).toString().substring(0, 7), c.totalAmount, BigDecimal::add));
            case "department" -> {
                Map<Long, User> owners = users.findAll().stream()
                        .collect(Collectors.toMap(u -> u.id, Function.identity()));
                included.forEach(c -> result.merge(
                        Objects.requireNonNullElse(owners.get(c.ownerId).department, "UNASSIGNED"),
                        c.totalAmount, BigDecimal::add));
            }
            case "category" -> {
                Map<Long, String> names = categories.findAll().stream()
                        .collect(Collectors.toMap(c -> c.id, c -> c.name));
                if (!included.isEmpty()) {
                    items.findByClaimIdIn(included.stream().map(c -> c.id).toList())
                            .forEach(i -> result.merge(names.get(i.categoryId), i.amount, BigDecimal::add));
                }
            }
            default -> throw ApiException.badRequest("groupBy must be status, category, department or period");
        }
        return result;
    }

    public UnpaidReport unpaid(CurrentUser me, int page, int size) {
        me.require(Role.FINANCE, Role.AUDITOR);
        Specification<Claim> spec = (root, query, cb) -> cb.equal(root.get("status"), ClaimStatus.FINANCE_APPROVED);
        BigDecimal total = claims.findByStatus(ClaimStatus.FINANCE_APPROVED).stream().map(c -> c.totalAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        return new UnpaidReport(PageResponse.of(claims.findAll(spec, PageResponse.request(page, size)), c -> c), total);
    }

    private static LocalDate submittedOn(Claim claim) {
        return LocalDate.ofInstant(claim.submittedAt, ZoneOffset.UTC);
    }

    private static void checkRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw ApiException.badRequest("startDate must not be after endDate");
        }
    }
}
