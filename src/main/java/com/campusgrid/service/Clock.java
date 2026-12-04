package com.campusgrid.service;

import com.campusgrid.model.Period;
import com.campusgrid.repo.PeriodRepository;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Working week and "what period is it now". */
@Component
@RequiredArgsConstructor
public class Clock {
    public static final List<String> DAYS = List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");
    /** The generator fills Monday to Friday; Saturday is only used when someone moves a class there. */
    public static final int AUTO_DAYS = 5;

    private final PeriodRepository periods;

    /** @param live false outside teaching hours, when day/period fall back to the next teaching slot of the day */
    public record Now(int day, int period, boolean live) {}

    public Now now() {
        LocalDateTime t = LocalDateTime.now();
        int day = t.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        if (day >= DAYS.size()) return new Now(0, 0, false);
        LocalTime time = t.toLocalTime();
        for (Period p : periods.findAllByOrderByOrdinalNo()) {
            if (time.isBefore(LocalTime.parse(p.getEndTime()))) {
                return new Now(day, p.getOrdinalNo(), !time.isBefore(LocalTime.parse(p.getStartTime())));
            }
        }
        return new Now(day, 0, false);
    }
}
