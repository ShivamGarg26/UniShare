package member1_items;

public class ItemNotFoundException extends ItemException {
    public ItemNotFoundException(int id) {
        super("Item with ID #" + id + " was not found.");
    }
}
