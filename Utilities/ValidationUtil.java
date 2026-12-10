package Utilities;

import java.time.LocalDate;

public final class ValidationUtil {
    private ValidationUtil() {
    }

    public static void requireText(String value, String field, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " không được để trống");
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(
                    field + " không được vượt quá " + maxLength + " ký tự");
        }
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static void optionalText(String value, String field, int maxLength) {
        if (value != null) {
            requireText(value, field, maxLength);
        }
    }

    public static Integer parseInteger(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " phải là số nguyên");
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " phải là số nguyên hợp lệ", exception);
        }
    }

    public static void validateEmail(String email) {
        String pattern = "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+"
                + "(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@"
                + "(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+"
                + "[A-Za-z]{2,63}$";
        if (email == null || email.length() > 254 || !email.matches(pattern)) {
            throw new IllegalArgumentException("Email không đúng định dạng.");
        }
    }

    public static void validatePhoneNumber(String phoneNumber) {
        if (phoneNumber == null || !phoneNumber.matches("0[0-9]{9}")) {
            throw new IllegalArgumentException(
                    "Số điện thoại không đúng định dạng.");
        }
    }

    public static void validateCitizenId(String citizenId) {
        if (citizenId == null || !citizenId.matches("0[0-9]{11}")) {
            throw new IllegalArgumentException(
                    "Căn cước công dân không đúng định dạng.");
        }
    }

    public static void integerRange(Integer value, int minimum, int maximum, String field) {
        if (value != null && (value < minimum || value > maximum)) {
            throw new IllegalArgumentException(
                    field + " phải nằm trong khoảng " + minimum + " đến " + maximum);
        }
    }

    public static void oneOf(String value, String field, String... allowedValues) {
        for (String allowedValue : allowedValues) {
            if (allowedValue.equals(value)) {
                return;
            }
        }
        throw new IllegalArgumentException(
                field + " chỉ nhận: " + String.join(", ", allowedValues));
    }

    public static String displayString(String value) {
        return value == null || value.trim().isEmpty() ? "Chưa cập nhật" : value;
    }

    public static String displayInt(int value) {
        return value < 0 ? "Chưa cập nhật" : String.valueOf(value);
    }

    public static String isAgeRestrict(Integer minReaderAge) {
        if (minReaderAge == null) {
            return "Chưa cập nhật";
        }
        return minReaderAge == 0 ? "Không giới hạn tuổi" : String.valueOf(minReaderAge);
    }

    public static String displayDate(LocalDate date) {
        return DateUtil.format(date);
    }

    public static String displayCategory(String value) {
        return value == null || value.trim().isEmpty() ? "Trống" : value;
    }
}