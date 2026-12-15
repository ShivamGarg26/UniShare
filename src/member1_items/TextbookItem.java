package member1_items;

import java.time.LocalDate;

public class TextbookItem extends LendItem {
    private final String author;

    public TextbookItem(int id, String title, double dailyRate, double deposit, String author) {
        this(id, title, "campus", dailyRate, deposit, author, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public TextbookItem(int id, String title, String ownerUsername, double dailyRate, double deposit,
                        String author, ItemStatus status, LocalDate listedDate) {
        super(id, title, ItemCategory.TEXTBOOKS, ownerUsername, dailyRate, deposit, status, listedDate);
        this.author = normalizeText(author, "Unknown", 150, "Author");
    }

    public String getAuthor() { return author; }

    @Override
    public String getDetails() { return super.getDetails() + " | Author: " + author; }
}
