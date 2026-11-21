package member3_platform;

import member1_items.Item;

import java.util.ArrayList;
import java.util.List;

public class CategoryFilter {
    public static List<Item> filterByCategory(List<Item> items, String categoryName) {
        List<Item> filtered = new ArrayList<>();
        for (Item item : items) {
            if (item.getCategory().name().equalsIgnoreCase(categoryName.trim())) {
                filtered.add(item);
            }
        }
        return filtered;
    }
}
