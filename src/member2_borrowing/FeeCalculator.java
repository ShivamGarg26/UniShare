package member2_borrowing;

@FunctionalInterface
public interface FeeCalculator {
    double calculate(double baseDailyRate, int daysLate);
}
