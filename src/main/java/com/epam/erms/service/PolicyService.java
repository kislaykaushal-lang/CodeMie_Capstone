package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.CurrentUser;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PolicyService {
    public record CategoryRequest(@NotBlank @Size(max = 50) String name, @NotBlank @Size(max = 20) String code,
            @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal perItemLimit, Boolean active) {
    }

    public record ConfigRequest(@NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal receiptThreshold,
            @NotNull @Positive Integer submissionWindowDays) {
    }

    private final CategoryRepository categories;
    private final PolicyConfigRepository configs;
    private final LineItemRepository items;
    private final AuditService audit;

    public PolicyService(CategoryRepository categories, PolicyConfigRepository configs, LineItemRepository items,
            AuditService audit) {
        this.categories = categories;
        this.configs = configs;
        this.items = items;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return categories.findAll();
    }

    public Category create(CurrentUser me, CategoryRequest r) {
        me.require(Role.ADMIN);
        checkUnique(null, r);
        Category c = new Category();
        apply(c, r);
        categories.save(c);
        audit.record(me, Role.ADMIN, "CATEGORY", c.id, "CREATE", null, describe(c), null);
        return c;
    }

    public Category update(CurrentUser me, Long id, CategoryRequest r) {
        me.require(Role.ADMIN);
        Category c = find(id);
        checkUnique(id, r);
        String before = describe(c);
        apply(c, r);
        audit.record(me, Role.ADMIN, "CATEGORY", c.id, "UPDATE", before, describe(c), null);
        return c;
    }

    public void delete(CurrentUser me, Long id) {
        me.require(Role.ADMIN);
        Category c = find(id);
        if (items.existsByCategoryId(id)) {
            throw ApiException.conflict("Category is in use; deactivate it instead");
        }
        categories.delete(c);
        audit.record(me, Role.ADMIN, "CATEGORY", id, "DELETE", describe(c), null, null);
    }

    @Transactional(readOnly = true)
    public PolicyConfig config() {
        return configs.findById(PolicyConfig.SINGLETON_ID).orElseGet(PolicyConfig::new);
    }

    public PolicyConfig updateConfig(CurrentUser me, ConfigRequest r) {
        me.require(Role.ADMIN);
        PolicyConfig config = config();
        String before = describe(config);
        config.receiptThreshold = r.receiptThreshold();
        config.submissionWindowDays = r.submissionWindowDays();
        PolicyConfig saved = configs.save(config);
        audit.record(me, Role.ADMIN, "POLICY", saved.id, "UPDATE", before, describe(saved), null);
        return saved;
    }

    private Category find(Long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.notFound("Category"));
    }

    private void checkUnique(Long id, CategoryRequest r) {
        boolean nameTaken = categories.findByNameIgnoreCase(r.name().trim()).filter(c -> !c.id.equals(id)).isPresent();
        boolean codeTaken = categories.findByCodeIgnoreCase(r.code().trim()).filter(c -> !c.id.equals(id)).isPresent();
        if (nameTaken || codeTaken) {
            throw ApiException.conflict("Category name or code already exists");
        }
    }

    private void apply(Category c, CategoryRequest r) {
        c.name = r.name().trim();
        c.code = r.code().trim();
        c.perItemLimit = r.perItemLimit();
        if (r.active() != null) {
            c.active = r.active();
        }
    }

    private String describe(Category c) {
        return "name=" + c.name + ", code=" + c.code + ", limit=" + c.perItemLimit + ", active=" + c.active;
    }

    private String describe(PolicyConfig c) {
        return "receiptThreshold=" + c.receiptThreshold + ", windowDays=" + c.submissionWindowDays;
    }
}
