package member3_platform;

import member1_items.Item;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Stream-based search plus generic filter and sort helpers.
 */
public class ItemSearcher {
    public static <T> List<T> filter(List<T> source, Predicate<T> predicate) {
        if (source == null || predicate == null) return List.of();
        return source.stream().filter(predicate).toList();
    }

    public static <T> List<T> sortCopy(List<T> source, Comparator<? super T> comparator) {
        if (source == null) return List.of();
        return source.stream().sorted(comparator).toList();
    }

    public static List<Item> searchByKeyword(List<Item> items, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return List.of();
        String search = keyword.toLowerCase().trim();
        return filter(items, item -> item.getTitle().toLowerCase().contains(search));
    }
}
