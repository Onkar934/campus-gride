package com.campusgrid.util;

import com.campusgrid.model.Period;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/** Working week and "what period is it now". */
public class Clock {
    public static final List<String> DAYS = Arrays.asList("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");
    /** The generator fills Monday to Friday; Saturday is only used when someone moves a class there. */
    public static final int AUTO_DAYS = 5;

    /** day and period of now; live is false outside teaching hours. */
    public static class Now {
        private final int day;
        private final int period;
        private final boolean live;

        public Now(int day, int period, boolean live) {
            this.day = day;
            this.period = period;
            this.live = live;
        }

        public int getDay() { return day; }
        public int getPeriod() { return period; }
        public boolean isLive() { return live; }
    }

    public static Now now(List<Period> periods) {
        LocalDateTime t = LocalDateTime.now();
        int day = t.getDayOfWeek().getValue() - 1;
        if (day >= DAYS.size()) return new Now(0, 0, false);
        LocalTime time = t.toLocalTime();
        for (Period p : periods) {
            if (time.isBefore(LocalTime.parse(p.getEndTime()))) {
                return new Now(day, p.getOrdinalNo(), !time.isBefore(LocalTime.parse(p.getStartTime())));
            }
        }
        return new Now(day, 0, false);
    }
}
