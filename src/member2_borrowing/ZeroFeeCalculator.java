package member2_borrowing;

public class ZeroFeeCalculator implements FeeCalculator {
    @Override
    public double calculate(double baseDailyRate, int daysLate) {
        return 0.0;
    }
}
