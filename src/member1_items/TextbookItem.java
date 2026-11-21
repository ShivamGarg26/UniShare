package member1_items;

public class TextbookItem extends LendItem {
    private String author;

    public TextbookItem(int id, String title, double dailyRate, double deposit, String author) {
        super(id, title, ItemCategory.TEXTBOOKS, dailyRate, deposit);
        this.author = author;
    }

    public String getAuthor() { return author; }

    @Override
    public String getDetails() {
        return super.getDetails() + " | Author: " + author;
    }
}
