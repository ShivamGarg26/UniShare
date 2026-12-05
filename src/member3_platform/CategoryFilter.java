package member3_platform;

import member1_items.Item;

import java.util.List;

public class CategoryFilter {
    public static List<Item> filterByCategory(List<Item> items, String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) return List.of();
        String normalized = categoryName.trim();
        return ItemSearcher.filter(items, item -> item.getCategory().name().equalsIgnoreCase(normalized));
    }
}
