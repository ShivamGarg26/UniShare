package member1_items;

public abstract class Item {
    private int id;
    private String title;
    private ItemCategory category;
    private ItemStatus status;

    public Item(int id, String title, ItemCategory category) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.status = ItemStatus.AVAILABLE;
    }

    public abstract String getItemType();
    public abstract String getDetails();
    public abstract double calculateLateFee(int daysLate);

    public int getId() { return id; }
    public String getTitle() { return title; }
    public ItemCategory getCategory() { return category; }
    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }

    @Override
    public String toString() {
        return "[" + id + "] " + title + " | " + getItemType() + " | Category: " + category +
                " | Status: " + status + " | " + getDetails();
    }
}
