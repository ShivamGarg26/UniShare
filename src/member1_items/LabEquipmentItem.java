package member1_items;

import java.time.LocalDate;

public class LabEquipmentItem extends DonationItem {
    private final String labName;

    public LabEquipmentItem(int id, String title, String pickupLocation, String labName) {
        this(id, title, "campus", pickupLocation, labName, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public LabEquipmentItem(int id, String title, String ownerUsername, String pickupLocation, String labName,
                            ItemStatus status, LocalDate listedDate) {
        super(id, title, ItemCategory.LAB, ownerUsername, pickupLocation, status, listedDate);
        this.labName = (labName == null || labName.trim().isEmpty()) ? "General Lab" : labName.trim();
    }

    public String getLabName() { return labName; }

    @Override
    public String getDetails() { return super.getDetails() + " | Lab: " + labName; }
}
