package member2_borrowing;

public class DiscountLateFeeCalculator implements FeeCalculator {
    @Override
    public double calculate(double baseDailyRate, int daysLate) {
        return daysLate <= 0 ? 0.0 : daysLate * baseDailyRate;
    }
}
