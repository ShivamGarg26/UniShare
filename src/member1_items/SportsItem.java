package member1_items;

public class SportsItem extends LendItem {
    private String sportType;

    public SportsItem(int id, String title, double dailyRate, double deposit, String sportType) {
        super(id, title, ItemCategory.SPORTS, dailyRate, deposit);
        this.sportType = sportType;
    }

    public String getSportType() { return sportType; }

    @Override
    public String getDetails() {
        return super.getDetails() + " | Sport: " + sportType;
    }
}
