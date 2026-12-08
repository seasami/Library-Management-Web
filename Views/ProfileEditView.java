package Views;

import Models.Librarian;
import Models.Manager;
import Models.Reader;
import Models.User;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Scanner;

public class ProfileEditView {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final Scanner input;

    public ProfileEditView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public User readUpdatedProfile(User profile) {
        Objects.requireNonNull(profile, "Hồ sơ không được null");
        System.out.println("\n=== CHỈNH SỬA HỒ SƠ ===");
        profile.setUsername(readRequiredText(
                "Tên đăng nhập", profile.getUsername(), "username", 50));
        profile.setEmail(readEmail(profile.getEmail()));
        profile.setFullName(readOptionalText(
                "Họ và tên", profile.getFullName(), "fullName", 150));
        profile.setPhone(readPhone(profile.getPhone()));

        if (profile instanceof Reader) {
            readReaderProfile((Reader) profile);
        } else if (profile instanceof Librarian) {
            readLibrarianProfile((Librarian) profile);
        } else if (profile instanceof Manager) {
            readManagerProfile((Manager) profile);
        }
        return profile;
    }

    private void readReaderProfile(Reader reader) {
        if (reader.getDob() == null) {
            reader.setDob(readDateOfBirth());
        }
        reader.setCitizenId(readCitizenId(reader.getCitizenId()));
    }

    private void readLibrarianProfile(Librarian librarian) {
        librarian.setWarehouseCode(readOptionalText(
                "Mã kho", librarian.getWarehouseCode(), "warehouseCode", 30));
        librarian.setWorkShift(readOptionalText(
                "Ca làm việc", librarian.getWorkShift(), "workShift", 30));
    }

    private void readManagerProfile(Manager manager) {
        manager.setEmployeeCode(readOptionalText(
                "Mã nhân viên", manager.getEmployeeCode(), "employeeCode", 30));
        manager.setOfficeLocation(readOptionalText(
                "Vị trí công tác", manager.getOfficeLocation(), "officeLocation", 100));
        manager.setAppointedAt(readOptionalDate(
                "Ngày bổ nhiệm", manager.getAppointedAt()));
    }

    private String readEmail(String currentValue) {
        while (true) {
            String value = readValue("Email", currentValue, false, 255);
            if (value == null) {
                return currentValue;
            }
            try {
                ValidationUtil.validateEmail(value);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readPhone(String currentValue) {
        while (true) {
            String value = readValue("Số điện thoại", currentValue, true, 10);
            if (value == null) {
                return currentValue;
            }
            if (value.isEmpty()) {
                return null;
            }
            try {
                ValidationUtil.validatePhoneNumber(value);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readCitizenId(String currentValue) {
        while (true) {
            String value = readValue("Căn cước công dân", currentValue, true, 20);
            if (value == null) {
                return currentValue;
            }
            if (value.isEmpty()) {
                return null;
            }
            try {
                ValidationUtil.validateCitizenId(value);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readRequiredText(
            String label, String currentValue, String field, int maxLength) {
        while (true) {
            String value = readValue(label, currentValue, false, maxLength);
            if (value == null) {
                return currentValue;
            }
            try {
                ValidationUtil.requireText(value, field, maxLength);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readOptionalText(
            String label, String currentValue, String field, int maxLength) {
        while (true) {
            String value = readValue(label, currentValue, true, maxLength);
            if (value == null) {
                return currentValue;
            }
            if (value.isEmpty()) {
                return null;
            }
            try {
                ValidationUtil.optionalText(value, field, maxLength);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readValue(String label, String currentValue, boolean clearable, int maxLength) {
        while (true) {
            System.out.printf(
                    "%s [%s] (Enter giữ nguyên%s): ",
                    label,
                    currentValue == null ? "" : currentValue,
                    clearable ? ", - để xóa" : "");
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return null;
            }
            if (clearable && "-".equals(value)) {
                return "";
            }
            if (value.length() > maxLength) {
                System.out.println(label + " không được vượt quá " + maxLength + " ký tự");
                continue;
            }
            return value;
        }
    }

    private LocalDate readDateOfBirth() {
        while (true) {
            System.out.print("Ngày sinh (dd/MM/yyyy, Enter để bỏ qua): ");
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return null;
            }
            try {
                LocalDate date = LocalDate.parse(value, DATE_FORMAT);
                if (date.isAfter(LocalDate.now())) {
                    System.out.println("Ngày sinh không thể ở tương lai.");
                    continue;
                }
                return date;
            } catch (DateTimeParseException exception) {
                System.out.println("Ngày không hợp lệ. Vui lòng nhập theo định dạng dd/MM/yyyy.");
            }
        }
    }

    private LocalDate readOptionalDate(String label, LocalDate currentValue) {
        while (true) {
            System.out.printf(
                    "%s [%s] (Enter giữ nguyên, - để xóa): ",
                    label, DateUtil.format(currentValue));
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return currentValue;
            }
            if ("-".equals(value)) {
                return null;
            }
            try {
                return LocalDate.parse(value, DATE_FORMAT);
            } catch (DateTimeParseException exception) {
                System.out.println("Ngày không hợp lệ. Vui lòng nhập theo định dạng dd/MM/yyyy.");
            }
        }
    }
}
