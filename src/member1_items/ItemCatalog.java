package member1_items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemCatalog {
    private List<Item> itemList = new ArrayList<>();
    private Map<Integer, Item> itemMap = new HashMap<>();

    public void addItem(Item item) {
        itemList.add(item);
        itemMap.put(item.getId(), item);
    }

    public Item findById(int id) throws ItemNotFoundException {
        Item item = itemMap.get(id);
        if (item == null) {
            throw new ItemNotFoundException(id);
        }
        return item;
    }

    public List<Item> getAllItems() {
        return itemList;
    }

    public int getNextId() {
        return itemList.size() + 1;
    }
}
