package member3_platform;

import member1_items.Item;
import java.util.List;

public class ConsolePrinter {
    public static void printHeader(String title) {
        System.out.println("\n==================================================");
        System.out.println("   " + title);
        System.out.println("==================================================");
    }

    public static void printItemsList(List<Item> items) {
        if (items.isEmpty()) {
            System.out.println("No items found.");
            return;
        }
        for (Item item : items) {
            System.out.println(item);
        }
    }
}
