package Views;

import Utilities.ValidationUtil;

import java.util.Objects;
import java.util.Scanner;

public class BookDeleteView {
    private final Scanner input;

    public BookDeleteView() {
        this(new Scanner(System.in));
    }

    public BookDeleteView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public String readBookId() {
        while (true) {
            System.out.print("Nhập mã tựa sách cần xóa: ");
            String value = input.nextLine().trim();
            try {
                ValidationUtil.requireText(value, "bookId", 20);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    public void displaySuccess(String message) {
        System.out.println(message);
    }

    public void displayFailure(String message, RuntimeException exception) {
        System.out.println(message + ": " + exception.getMessage());
    }
}
