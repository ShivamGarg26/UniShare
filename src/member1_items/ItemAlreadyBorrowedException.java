package member1_items;

public class ItemAlreadyBorrowedException extends ItemException {
    public ItemAlreadyBorrowedException(int id) {
        super("Item #" + id + " is already borrowed or not available.");
    }
}
