package member3_platform;

import member1_items.Item;
import member1_items.LendItem;

import java.util.Comparator;

public class ItemPriceComparator implements Comparator<Item> {
    @Override
    public int compare(Item a, Item b) {
        double priceA = (a instanceof LendItem lendA) ? lendA.getDailyRate() : 0.0;
        double priceB = (b instanceof LendItem lendB) ? lendB.getDailyRate() : 0.0;
        return Double.compare(priceA, priceB);
    }
}
