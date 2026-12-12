package member3_platform;

import member1_items.Item;
import java.util.List;

public class ConsolePrinter {
    public static void printHeader(String title) {
        System.out.println("\n============================================================");
        System.out.println("   " + title);
        System.out.println("============================================================");
    }

    public static void printItemsList(List<Item> items) {
        printList("No items found.", items);
    }

    public static <T> void printList(String emptyMessage, List<T> entries) {
        if (entries == null || entries.isEmpty()) {
            System.out.println(emptyMessage);
            return;
        }
        for (T entry : entries) {
            System.out.println(entry);
        }
    }
}
