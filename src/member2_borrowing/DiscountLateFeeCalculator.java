package member2_borrowing;

public class DiscountLateFeeCalculator implements FeeCalculator {
    @Override
    public double calculate(double baseDailyRate, int daysLate) {
        if (daysLate <= 0) return 0.0;
        return daysLate * baseDailyRate;
    }
}
