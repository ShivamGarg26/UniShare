package member3_platform;

public class Review {
    private int itemId;
    private int rating;
    private String comment;

    public Review(int itemId, int rating, String comment) {
        this.itemId = itemId;
        this.rating = Math.max(1, Math.min(5, rating));
        this.comment = comment;
    }

    public int getItemId() { return itemId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }

    @Override
    public String toString() {
        return "Item #" + itemId + " | " + rating + " Stars: \"" + comment + "\"";
    }
}
