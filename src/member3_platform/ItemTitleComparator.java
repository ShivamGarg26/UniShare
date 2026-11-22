package member3_platform;

import member1_items.Item;

import java.util.Comparator;

public class ItemTitleComparator implements Comparator<Item> {
    @Override
    public int compare(Item a, Item b) {
        return a.getTitle().compareToIgnoreCase(b.getTitle());
    }
}
