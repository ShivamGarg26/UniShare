# UniShare — Campus Peer-to-Peer Sharing Network

UniShare is a role-based Java 21 console application developed for **25CSE0202 (Programming in Java)**. It enables campus students to list, search, borrow, rent, donate, review, and report issues on shared items, backed by **MySQL JDBC persistence** (`unishare_db`) with automatic **CSV fallback** (`data/*.csv`).

---

## 1. Team Ownership & File Distribution (62 Java Files in `src/`)

| Member | Package (Files) | Core Classes & OOP/Exceptions | Collections & Sorting | Generics, Streams & Lambdas | Concurrency & JDBC/File Persistence |
|---|---|---|---|---|---|
| **Shivam** | `member1_items` (21 files) | `Item` (`Comparable`, `LocalDate`, `ownerUsername`), `Lendable`, `Donatable`, `ItemCategory`, `ItemStatus`, `LendItem`, `DonationItem`, `TextbookItem`, `ElectronicsItem`, `LabEquipmentItem`, `SportsItem`, `StationeryItem`, `ItemException`, `ItemNotFoundException`, `ItemAlreadyBorrowedException`, `InvalidItemException` | `ItemCatalog` (`ArrayList`, `HashMap`, `HashSet` duplicate guard, `TreeSet`, safe `Iterator` removal) | `CatalogRepository<T extends Item>`, `filterItems(Predicate)`, `Collectors.groupingBy`, `summarizingDouble`, `Optional<Item>` | `ItemCatalog.runAuditTask()` (`ExecutorService` + `Callable` + `Future`), `JdbcConnection` (`DriverManager`, `DatabaseMetaData`), `ItemDao` (`PreparedStatement`, `ResultSetMetaData`), `ItemStorage` (CSV) |
| **Rahi** | `member2_borrowing` (20 files) | `BorrowRequest` (`Comparable`, `LocalDate` due dates), `RequestStatus`, `FeeCalculator` (`@FunctionalInterface`), `StandardLateFeeCalculator`, `DiscountLateFeeCalculator`, `ZeroFeeCalculator`, `RentalTransaction`, `DonationTransaction`, `BorrowException`, `InvalidBorrowDurationException`, `RequestNotFoundException`, `RequestAlreadyProcessedException` | `BorrowManager`, `RequestQueue` (`LinkedList` FIFO + `PriorityQueue`), `LinkedHashMap`, `Iterator` | `TransactionLedger<T>`, Stream revenue/late-fee reductions, `Collectors.groupingBy`, `Optional` | `NotificationBuffer` (`wait`/`notifyAll`), `NotificationDispatcherThread`, `OverdueMonitorThread`, `ExecutorService` + `Future`, `BorrowStorage` (CSV), `BorrowDao` (JDBC `commit`/`rollback`) |
| **Leeladhar** | `member3_platform` (21 files) | `User` (SHA-256 auth, `Role`), `AuthManager`, `PlatformException`, `Review`, `IssueType`, `IssueReport`, `UserFeedback`, `InputReader`, `ConsolePrinter`, concise `Main` CLI | `ReviewManager` (`HashMap`, `ListIterator`), `IssueManager`, `FeedbackManager`, `ItemPriceComparator`, `ItemTitleComparator`, `TreeMap` | `ItemSearcher.filter`/`sortCopy` generics, `CategoryFilter`, `RatingFilter`, `PlatformSummary` (`partitioningBy`, `groupingBy`, `summarizingDouble`, `joining`) | `PlatformStorage` (`ScheduledExecutorService` auto-save + CSV/TXT), `PlatformService` (service coordinator & platform SQL sync) |

---

## 2. Default Catalog & Login Accounts

UniShare seeds the 6 default campus items (`CLRS Algorithms Textbook`, `Casio FX-991EX Calculator`, `White Lab Coat (Size L)`, `Arduino Uno Starter Kit`, `Engineering Drawing Drafter`, `Badminton Racket Set`) on startup when both MySQL `items` and `data/items.csv` are empty.

- **Admin Account:** `admin` / `admin123` (can approve/reject requests, remove any available item)
- **Student Accounts:** `shivam` / `pass123`, `rahi` / `pass123`, `leeladhar` / `pass123` (or register new students at login)

---

## 3. Architecture & Data Flow

```text
+-------------------------------------------------------------------+
| member3_platform: Main (concise CLI) -> PlatformService           |
|  AuthManager / ReviewManager / IssueManager / FeedbackManager     |
|  CategoryFilter / ItemSearcher / RatingFilter / PlatformSummary   |
+----------------------------------+--------------------------------+
                                   |
          +------------------------+------------------------+
          v                                                 v
+-----------------------------------+   +---------------------------+
| member2_borrowing: BorrowManager  |   | Persistence (JDBC + CSV)  |
|  RequestQueue & TransactionLedger |   | member1_items:            |
|  FeeCalculator Strategies         |-->|  JdbcConnection + ItemDao |
|  NotificationBuffer + Dispatcher  |   |  ItemStorage              |
|  OverdueMonitorThread             |   | member2_borrowing:        |
+-----------------------------------+   |  BorrowDao + BorrowStorage|
          |                             | member3_platform:         |
          v                             |  PlatformStorage + Service|
+-----------------------------------+   +---------------------------+
| member1_items: ItemCatalog        |
|  CatalogRepository<T extends Item>|
+-----------------------------------+
```

---

## 4. Setup, Execution & Tests

### MySQL JDBC Setup (Direct Connection in `JdbcConnection.java`)
1. Place `mysql-connector-j-26.10.0.jar` in `lib/`.
2. Load `sql/schema.sql` into MySQL (optional — `JdbcConnection` also auto-creates `unishare_db` and tables):
   ```powershell
   mysql -u root -p < sql/schema.sql
   ```
3. Set your MySQL `URL`, `USERNAME`, and `PASSWORD` directly at the top of `src/member1_items/JdbcConnection.java`.
4. Compile and run:
   ```powershell
   New-Item -ItemType Directory -Path bin -Force | Out-Null
   $files = Get-ChildItem -Path src,test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
   javac -d bin $files
   java -cp "bin;lib/*" member3_platform.Main
   ```
   If MySQL is stopped or unreachable, `JdbcConnection` catches `SQLException` cleanly and operates via `data/*.csv`.

### Automated Test Suite
```powershell
java -ea -cp "bin;lib/*" tests.UniShareTestSuite
```
Verifies all 3 member modules, live `JdbcConnection` + `ItemDao` `ResultSetMetaData`, login/registration, `FeeCalculator` strategies, `wait`/`notifyAll` notifications, `OverdueMonitorThread`, `ExecutorService`/`Future`, Stream analytics, and CSV round-trips.

---

## 5. Known Limitations
- Single-terminal CLI session (one logged-in user per process).
- Borrow durations are tracked at day granularity (`LocalDate`).
- `mysql-connector-j-*.jar` is excluded from Git via `.gitignore`.
