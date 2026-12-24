package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Holiday;
import com.epam.elms.repository.HolidayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class HolidayService {
    private final HolidayRepository holidays;
    private final AuditService audit;
    private final Clock clock;

    public HolidayService(HolidayRepository holidays, AuditService audit, Clock clock) {
        this.holidays = holidays;
        this.audit = audit;
        this.clock = clock;
    }

    public Holiday create(LocalDate date, String name) {
        requireFuture(date);
        requireFree(date);
        Holiday holiday = new Holiday();
        holiday.date = date;
        holiday.name = name;
        holidays.save(holiday);
        audit.record("CREATE_HOLIDAY", "Holiday", holiday.id, null, holiday);
        return holiday;
    }

    /** A null date keeps the current date. */
    public Holiday update(Long id, LocalDate date, String name) {
        Holiday holiday = get(id);
        requireFuture(holiday.date);
        String old = audit.snapshot(holiday);
        if (date != null && !date.equals(holiday.date)) {
            requireFuture(date);
            requireFree(date);
            holiday.date = date;
        }
        holiday.name = name;
        audit.record("UPDATE_HOLIDAY", "Holiday", id, old, holiday);
        return holiday;
    }

    public void delete(Long id) {
        Holiday holiday = get(id);
        requireFuture(holiday.date);
        String old = audit.snapshot(holiday);
        holidays.delete(holiday);
        audit.record("DELETE_HOLIDAY", "Holiday", id, old, null);
    }

    @Transactional(readOnly = true)
    public Holiday get(Long id) {
        return holidays.findById(id).orElseThrow(() -> ApiException.notFound("Holiday"));
    }

    @Transactional(readOnly = true)
    public List<Holiday> list(Integer year) {
        int y = year == null ? LocalDate.now(clock).getYear() : year;
        return holidays.findByDateBetweenOrderByDate(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31));
    }

    private void requireFuture(LocalDate date) {
        if (!date.isAfter(LocalDate.now(clock))) {
            throw ApiException.badRequest("PAST_HOLIDAY", "Only future holidays can be added, changed or removed");
        }
    }

    private void requireFree(LocalDate date) {
        if (holidays.existsByDate(date)) {
            throw ApiException.conflict("DUPLICATE_HOLIDAY", "A holiday already exists on this date");
        }
    }
}
