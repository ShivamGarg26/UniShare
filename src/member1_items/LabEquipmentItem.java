package member1_items;

public class LabEquipmentItem extends DonationItem {
    private String labName;

    public LabEquipmentItem(int id, String title, String pickupLocation, String labName) {
        super(id, title, ItemCategory.LAB, pickupLocation);
        this.labName = labName;
    }

    public String getLabName() { return labName; }

    @Override
    public String getDetails() {
        return super.getDetails() + " | Lab: " + labName;
    }
}
