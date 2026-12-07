package member1_items;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/**
 * CSV persistence for catalog items plus shared CSV read/write helpers.
 */
public class ItemStorage {
    private static final String HEADER = "id,itemClass,title,category,owner,status,listedDate,dailyRate,securityDeposit,pickupLocation,extraInfo";
    private final Path filePath;

    public ItemStorage(String filePath) { this.filePath = Paths.get(filePath); }
    public boolean exists() { return Files.exists(filePath); }

    public void saveItems(List<Item> items) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Item item : items) {
            String rate = (item instanceof LendItem l) ? String.valueOf(l.getDailyRate()) : "0";
            String dep = (item instanceof LendItem l) ? String.valueOf(l.getSecurityDeposit()) : "0";
            String pickup = (item instanceof DonationItem d) ? d.getPickupLocation() : "";
            rows.add(new String[]{
                    String.valueOf(item.getId()), item.getClass().getSimpleName(), item.getTitle(),
                    item.getCategory().name(), item.getOwnerUsername(), item.getStatus().name(),
                    item.getListedDate().toString(), rate, dep, pickup, extractExtraInfo(item)
            });
        }
        writeCsv(filePath, HEADER, rows);
    }

    public int loadItems(ItemCatalog catalog) throws IOException {
        catalog.clear();
        int loaded = 0;
        for (List<String> cols : readCsvRows(filePath)) {
            if (cols.size() < 11) continue;
            try {
                Item item = buildItem(cols.get(1).trim(), Integer.parseInt(cols.get(0).trim()), cols.get(2).trim(),
                        ItemCategory.valueOf(cols.get(3).trim().toUpperCase()), cols.get(4).trim(),
                        ItemStatus.valueOf(cols.get(5).trim().toUpperCase()), LocalDate.parse(cols.get(6).trim()),
                        Double.parseDouble(cols.get(7).trim()), Double.parseDouble(cols.get(8).trim()),
                        cols.get(9).trim(), cols.get(10).trim());
                catalog.addItemChecked(item);
                loaded++;
            } catch (Exception ignored) {
            }
        }
        return loaded;
    }

    public static String extractExtraInfo(Item item) {
        if (item instanceof TextbookItem t) return t.getAuthor();
        if (item instanceof ElectronicsItem e) return e.getWarrantyInfo();
        if (item instanceof SportsItem s) return s.getSportType();
        if (item instanceof LabEquipmentItem l) return l.getLabName();
        if (item instanceof StationeryItem st) return st.getCondition();
        return "";
    }

    public static Item buildItem(String cls, int id, String title, ItemCategory cat, String owner,
                                 ItemStatus status, LocalDate date, double rate, double dep, String pickup, String extra) {
        return switch (cls) {
            case "TextbookItem" -> new TextbookItem(id, title, owner, rate, dep, extra, status, date);
            case "ElectronicsItem" -> new ElectronicsItem(id, title, owner, rate, dep, extra, status, date);
            case "SportsItem" -> new SportsItem(id, title, owner, rate, dep, extra, status, date);
            case "LabEquipmentItem" -> new LabEquipmentItem(id, title, owner, pickup, extra, status, date);
            case "StationeryItem" -> new StationeryItem(id, title, owner, pickup, extra, status, date);
            case "DonationItem" -> new DonationItem(id, title, cat, owner, pickup, status, date);
            default -> new LendItem(id, title, cat, owner, rate, dep, status, date);
        };
    }

    public static void writeCsv(Path path, String header, List<String[]> rows) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            writer.write(header);
            writer.newLine();
            for (String[] row : rows) {
                writer.write(joinCsv(row));
                writer.newLine();
            }
        }
    }

    public static List<List<String>> readCsvRows(Path path) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(path)) return rows;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) rows.add(parseCsv(line));
            }
        }
        return rows;
    }

    public static String joinCsv(String... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            String v = cols[i] == null ? "" : cols[i].replace("\r", " ").replace("\n", " ");
            sb.append(v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v);
        }
        return sb.toString();
    }

    public static List<String> parseCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (ch == '"') inQuotes = false;
                else cur.append(ch);
            } else if (ch == '"') inQuotes = true;
            else if (ch == ',') { fields.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        fields.add(cur.toString());
        return fields;
    }
}
