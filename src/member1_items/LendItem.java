package member1_items;

public class LendItem extends Item implements Lendable {
    private double dailyRate;
    private double securityDeposit;

    public LendItem(int id, String title, ItemCategory category, double dailyRate, double securityDeposit) {
        super(id, title, category);
        this.dailyRate = dailyRate;
        this.securityDeposit = securityDeposit;
    }

    @Override
    public String getItemType() {
        return "LEND";
    }

    @Override
    public String getDetails() {
        return "Rate: Rs." + dailyRate + "/day, Deposit: Rs." + securityDeposit;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        if (daysLate <= 0) return 0.0;
        return daysLate * (dailyRate * 1.5);
    }

    @Override
    public double getDailyRate() { return dailyRate; }

    @Override
    public double getSecurityDeposit() { return securityDeposit; }
}
