package lms.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** One place for the date format used everywhere (ISO for storage, friendly for the screen). */
public final class Dates {

    public static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter PRETTY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Dates() { }

    public static String today() {
        return LocalDate.now().format(ISO);
    }

    public static String plusDays(String isoDate, int days) {
        return LocalDate.parse(isoDate, ISO).plusDays(days).format(ISO);
    }

    public static String pretty(String isoDate) {
        if (isoDate == null || isoDate.isEmpty()) {
            return "-";
        }
        return LocalDate.parse(isoDate, ISO).format(PRETTY);
    }

    public static long daysBetween(String fromIso, String toIso) {
        return ChronoUnit.DAYS.between(LocalDate.parse(fromIso, ISO), LocalDate.parse(toIso, ISO));
    }

    public static boolean isValid(String isoDate) {
        if (isoDate == null) {
            return false;
        }
        try {
            LocalDate.parse(isoDate, ISO);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
