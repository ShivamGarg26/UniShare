package member3_platform;

import member1_items.ItemCategory;
import java.util.*;

public class InputReader {
    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            try { return Integer.parseInt(scanner.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Enter a valid whole number."); }
        }
    }

    public static int readIntInRange(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            int val = readInt(scanner, prompt);
            if (val >= min && val <= max) return val;
            System.out.println("Value must be between " + min + " and " + max + ".");
        }
    }

    public static int readNonNegativeInt(Scanner scanner, String prompt) {
        while (true) {
            int val = readInt(scanner, prompt);
            if (val >= 0) return val;
            System.out.println("Value cannot be negative.");
        }
    }

    public static double readDouble(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            try { return Double.parseDouble(scanner.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Enter a valid number."); }
        }
    }

    public static double readPositiveDouble(Scanner scanner, String prompt) {
        while (true) {
            double val = readDouble(scanner, prompt);
            if (val > 0) return val;
            System.out.println("Value must be greater than 0.");
        }
    }

    public static double readNonNegativeDouble(Scanner scanner, String prompt) {
        while (true) {
            double val = readDouble(scanner, prompt);
            if (val >= 0) return val;
            System.out.println("Value cannot be negative.");
        }
    }

    public static String readString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new NoSuchElementException("Input stream closed.");
        return scanner.nextLine().trim();
    }

    public static String readChoice(Scanner scanner, String... options) {
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
        return readString(scanner, "Choice: ");
    }

    public static String readNonEmptyString(Scanner scanner, String prompt) {
        while (true) {
            String val = readString(scanner, prompt);
            if (!val.isEmpty()) return val;
            System.out.println("Input cannot be blank.");
        }
    }

    public static ItemCategory readCategory(Scanner scanner, String prompt) {
        while (true) {
            try { return ItemCategory.valueOf(readNonEmptyString(scanner, prompt).toUpperCase()); }
            catch (IllegalArgumentException e) { System.out.println("Options: " + Arrays.toString(ItemCategory.values())); }
        }
    }

    public static IssueType readIssueType(Scanner scanner, String prompt) {
        while (true) {
            try { return IssueType.valueOf(readNonEmptyString(scanner, prompt).toUpperCase()); }
            catch (IllegalArgumentException e) { System.out.println("Options: " + Arrays.toString(IssueType.values())); }
        }
    }
}
