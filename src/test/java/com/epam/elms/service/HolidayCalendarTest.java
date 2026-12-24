package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Holiday;
import com.epam.elms.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import java.time.*;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** EPMCDMETST-83514: holiday calendar acceptance criteria and QA notes. */
@ExtendWith(MockitoExtension.class)
class HolidayCalendarTest {
    @Mock HolidayRepository holidays;
    @Mock AuditService audit;
    @Mock LeaveRequestRepository requests;
    @Mock EmployeeRepository employees;
    @Mock LeaveTypeRepository leaveTypes;
    @Mock BalanceService balances;
    @Mock AccessService access;
    @Mock ApplicationEventPublisher events;

    private final Clock clock = Clock.fixed(Instant.parse("2025-03-03T09:00:00Z"), ZoneOffset.UTC);
    private HolidayService service;
    private LeaveRequestService leaveService;

    @BeforeEach
    void setUp() {
        service = new HolidayService(holidays, audit, clock);
        leaveService = new LeaveRequestService(requests, employees, leaveTypes, holidays, balances,
                access, audit, events, clock);
    }

    private static Holiday holiday(LocalDate date) {
        Holiday holiday = new Holiday();
        holiday.date = date;
        holiday.name = "Holiday";
        return holiday;
    }

    private int daysWithHoliday(LocalDate start, LocalDate end, LocalDate off) {
        when(holidays.findByDateBetweenOrderByDate(start, end)).thenReturn(List.of(holiday(off)));
        return leaveService.chargeableDays(start, end);
    }

    @Test
    void pastHolidayCannotBeChanged() {
        when(holidays.findById(1L)).thenReturn(Optional.of(holiday(LocalDate.of(2025, 1, 1))));
        ApiException error = assertThrows(ApiException.class,
                () -> service.update(1L, LocalDate.of(2025, 6, 2), "Moved"));
        assertEquals("PAST_HOLIDAY", error.getCode());
    }

    @Test
    void pastHolidayCannotBeRemoved() {
        when(holidays.findById(1L)).thenReturn(Optional.of(holiday(LocalDate.of(2025, 1, 1))));
        ApiException error = assertThrows(ApiException.class, () -> service.delete(1L));
        assertEquals("PAST_HOLIDAY", error.getCode());
        verify(holidays, never()).delete(any(Holiday.class));
    }

    @Test
    void todayIsNotAFutureDate() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.create(LocalDate.of(2025, 3, 3), "Today"));
        assertEquals("PAST_HOLIDAY", error.getCode());
        verify(holidays, never()).save(any());
    }

    @Test
    void holidayOnWeekendIsNotExcludedTwice() {
        assertEquals(2, daysWithHoliday(LocalDate.of(2025, 3, 7), LocalDate.of(2025, 3, 10),
                LocalDate.of(2025, 3, 8)));
    }

    @Test
    void leapDayHolidayIsExcluded() {
        assertEquals(2, daysWithHoliday(LocalDate.of(2028, 2, 28), LocalDate.of(2028, 3, 1),
                LocalDate.of(2028, 2, 29)));
    }

    @Test
    void holidayAcrossYearBoundaryIsExcluded() {
        assertEquals(2, daysWithHoliday(LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 2),
                LocalDate.of(2026, 1, 1)));
    }

    @Test
    void listDefaultsToCurrentYear() {
        service.list(null);
        verify(holidays).findByDateBetweenOrderByDate(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
    }
}
