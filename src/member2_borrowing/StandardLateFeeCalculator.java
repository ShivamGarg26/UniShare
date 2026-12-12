package member2_borrowing;

public class StandardLateFeeCalculator implements FeeCalculator {
    @Override
    public double calculate(double baseDailyRate, int daysLate) {
        return daysLate <= 0 ? 0.0 : daysLate * (baseDailyRate * 1.5);
    }
}
