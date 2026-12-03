package member1_items;

import java.time.LocalDate;

public class LendItem extends Item implements Lendable {
    private final double dailyRate;
    private final double securityDeposit;

    public LendItem(int id, String title, ItemCategory category, double dailyRate, double securityDeposit) {
        this(id, title, category, "campus", dailyRate, securityDeposit, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public LendItem(int id, String title, ItemCategory category, String ownerUsername,
                    double dailyRate, double securityDeposit, ItemStatus status, LocalDate listedDate) {
        super(id, title, category, ownerUsername, status, listedDate);
        if (dailyRate <= 0) throw new IllegalArgumentException("Daily rate must be greater than 0.");
        if (securityDeposit < 0) throw new IllegalArgumentException("Security deposit cannot be negative.");
        this.dailyRate = dailyRate;
        this.securityDeposit = securityDeposit;
    }

    @Override
    public String getItemType() { return "LEND"; }

    @Override
    public String getDetails() {
        return String.format("Rate: Rs.%.2f/day, Deposit: Rs.%.2f", dailyRate, securityDeposit);
    }

    @Override
    public double calculateLateFee(int daysLate) {
        return daysLate <= 0 ? 0.0 : daysLate * (dailyRate * 1.5);
    }

    @Override
    public double getDailyRate() { return dailyRate; }

    @Override
    public double getSecurityDeposit() { return securityDeposit; }
}
