package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.LeaveTypeRequest;
import com.epam.elms.domain.LeaveType;
import com.epam.elms.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class LeaveTypeService {
    private final LeaveTypeRepository leaveTypes;
    private final AuditService audit;

    public LeaveTypeService(LeaveTypeRepository leaveTypes, AuditService audit) {
        this.leaveTypes = leaveTypes;
        this.audit = audit;
    }

    public LeaveType create(LeaveTypeRequest data) {
        requireUnique(data.name());
        LeaveType type = new LeaveType();
        apply(type, data);
        leaveTypes.save(type);
        audit.record("CREATE_LEAVE_TYPE", "LeaveType", type.id, null, type);
        return type;
    }

    public LeaveType update(Long id, LeaveTypeRequest data) {
        LeaveType type = get(id);
        if (!type.name.equalsIgnoreCase(data.name().trim())) {
            requireUnique(data.name());
        }
        String old = audit.snapshot(type);
        apply(type, data);
        audit.record("UPDATE_LEAVE_TYPE", "LeaveType", id, old, type);
        return type;
    }

    public void deactivate(Long id) {
        LeaveType type = get(id);
        String old = audit.snapshot(type);
        type.active = false;
        audit.record("DEACTIVATE_LEAVE_TYPE", "LeaveType", id, old, type);
    }

    @Transactional(readOnly = true)
    public LeaveType get(Long id) {
        return leaveTypes.findById(id).orElseThrow(() -> ApiException.notFound("Leave type"));
    }

    @Transactional(readOnly = true)
    public List<LeaveType> list(Boolean active) {
        return active == null ? leaveTypes.findAll() : leaveTypes.findByActive(active);
    }

    private void requireUnique(String name) {
        if (leaveTypes.existsByNameIgnoreCase(name.trim())) {
            throw ApiException.conflict("DUPLICATE_LEAVE_TYPE", "Leave type name already exists");
        }
    }

    private void apply(LeaveType type, LeaveTypeRequest data) {
        if (data.annualEntitlement().signum() < 0 || data.carryForwardLimit().signum() < 0
                || data.carryForwardLimit().compareTo(data.annualEntitlement()) > 0) {
            throw ApiException.badRequest("INVALID_POLICY",
                    "Limits must be non-negative and carry-forward cannot exceed entitlement");
        }
        type.name = data.name().trim();
        type.paid = data.paid();
        type.balanceControlled = data.balanceControlled();
        type.annualEntitlement = data.annualEntitlement();
        type.accrualMethod = data.accrualMethod();
        type.carryForwardLimit = data.carryForwardLimit();
        type.maxConsecutiveDays = data.maxConsecutiveDays();
        type.minNoticeDays = data.minNoticeDays();
        type.backdatingWindowDays = data.backdatingWindowDays();
    }
}
