package member3_platform;

import member1_items.Item;

import java.util.ArrayList;
import java.util.List;

public class ItemSearcher {
    public static List<Item> searchByKeyword(List<Item> items, String keyword) {
        List<Item> matches = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return matches;
        }

        String search = keyword.toLowerCase().trim();
        for (Item item : items) {
            if (item.getTitle().toLowerCase().contains(search)) {
                matches.add(item);
            }
        }
        return matches;
    }
}
