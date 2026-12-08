package Utilities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class DateUtil {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private DateUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now();
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    public static String format(LocalDate date) {
        return date == null ? "Chưa cập nhật" : DATE_FORMAT.format(date);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "Chưa cập nhật" : DATE_TIME_FORMAT.format(dateTime);
    }

    public static LocalDate addDays(LocalDate date, long days) {
        return Objects.requireNonNull(date, "date không được null").plusDays(days);
    }

    public static LocalDateTime addDays(LocalDateTime dateTime, long days) {
        return Objects.requireNonNull(dateTime, "dateTime không được null").plusDays(days);
    }

    public static int calculateAge(LocalDate birthDate, LocalDate onDate) {
        Objects.requireNonNull(birthDate, "birthDate không được null");
        Objects.requireNonNull(onDate, "onDate không được null");
        if (birthDate.isAfter(onDate)) {
            throw new IllegalArgumentException("birthDate không thể ở sau ngày tính tuổi");
        }
        return Period.between(birthDate, onDate).getYears();
    }

    public static long daysBetween(LocalDate startDate, LocalDate endDate) {
        Objects.requireNonNull(startDate, "startDate không được null");
        Objects.requireNonNull(endDate, "endDate không được null");
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    public static boolean isAfter(LocalDate date, LocalDate comparedTo) {
        Objects.requireNonNull(date, "date không được null");
        Objects.requireNonNull(comparedTo, "comparedTo không được null");
        return date.isAfter(comparedTo);
    }

    public static boolean isWithinInclusiveRange(
            LocalDate date, LocalDate startDate, LocalDate endDate) {
        Objects.requireNonNull(date, "date không được null");
        Objects.requireNonNull(startDate, "startDate không được null");
        Objects.requireNonNull(endDate, "endDate không được null");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate không thể ở trước startDate");
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}