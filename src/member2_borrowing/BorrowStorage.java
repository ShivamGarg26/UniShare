package member2_borrowing;

import member1_items.ItemStorage;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/**
 * CSV persistence for borrow requests and transactions using ItemStorage's shared CSV helpers.
 */
public class BorrowStorage {
    private static final String REQ_HEADER = "requestId,itemId,itemTitle,borrowerName,borrowDays,requestDate,dueDate,status,lateFee";
    private static final String TX_HEADER = "txType,txId,requestId,dailyRate,days,pickupLocation,transactionDate";

    private final Path requestsPath;
    private final Path transactionsPath;

    public BorrowStorage(String requestsFilePath, String transactionsFilePath) {
        this.requestsPath = Paths.get(requestsFilePath);
        this.transactionsPath = Paths.get(transactionsFilePath);
    }

    public void saveAll(BorrowManager manager) throws IOException {
        List<String[]> reqRows = new ArrayList<>();
        for (BorrowRequest r : manager.getAllRequests()) {
            reqRows.add(new String[]{
                    String.valueOf(r.getRequestId()), String.valueOf(r.getItemId()), r.getItemTitle(),
                    r.getBorrowerName(), String.valueOf(r.getBorrowDays()), r.getRequestDate().toString(),
                    r.getDueDate().toString(), r.getStatus().name(), String.valueOf(r.getLateFee())
            });
        }
        ItemStorage.writeCsv(requestsPath, REQ_HEADER, reqRows);

        List<String[]> txRows = new ArrayList<>();
        for (RentalTransaction r : manager.getRentalTransactions()) {
            txRows.add(new String[]{"RENTAL", String.valueOf(r.getTransactionId()), String.valueOf(r.getRequestId()),
                    String.valueOf(r.getDailyRate()), String.valueOf(r.getDays()), "", r.getTransactionDate().toString()});
        }
        for (DonationTransaction d : manager.getDonationTransactions()) {
            txRows.add(new String[]{"DONATION", String.valueOf(d.getDonationId()), String.valueOf(d.getRequestId()),
                    "0", "0", d.getPickupLocation(), d.getHandoverDate().toString()});
        }
        ItemStorage.writeCsv(transactionsPath, TX_HEADER, txRows);
    }

    public int loadAll(BorrowManager manager) throws IOException {
        manager.clearAll();
        int loaded = 0;
        for (List<String> c : ItemStorage.readCsvRows(requestsPath)) {
            if (c.size() < 9) continue;
            try {
                manager.addLoadedRequest(new BorrowRequest(
                        Integer.parseInt(c.get(0).trim()), Integer.parseInt(c.get(1).trim()),
                        c.get(2).trim(), c.get(3).trim(), Integer.parseInt(c.get(4).trim()),
                        LocalDate.parse(c.get(5).trim()), LocalDate.parse(c.get(6).trim()),
                        RequestStatus.valueOf(c.get(7).trim().toUpperCase()), Double.parseDouble(c.get(8).trim())));
                loaded++;
            } catch (RuntimeException ignored) {
            }
        }
        for (List<String> c : ItemStorage.readCsvRows(transactionsPath)) {
            if (c.size() < 7) continue;
            try {
                String type = c.get(0).trim().toUpperCase();
                int txId = Integer.parseInt(c.get(1).trim()), reqId = Integer.parseInt(c.get(2).trim());
                LocalDate date = LocalDate.parse(c.get(6).trim());
                if ("RENTAL".equals(type)) {
                    manager.addLoadedRentalTransaction(new RentalTransaction(txId, reqId,
                            Double.parseDouble(c.get(3).trim()), Integer.parseInt(c.get(4).trim()), date));
                } else if ("DONATION".equals(type)) {
                    manager.addLoadedDonationTransaction(new DonationTransaction(txId, reqId, c.get(5).trim(), date));
                }
            } catch (RuntimeException ignored) {
            }
        }
        return loaded;
    }
}
