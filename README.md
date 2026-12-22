## TEMPORARY DOCS
```text
TRAVEL_AGENCY 1 ─── N HOLIDAY
TRAVEL_AGENCY 1 ─── N CONTRACT
PERSON        1 ─── N CONTRACT (as client)
CONTRACT      N ─── M PERSON (participants, via CONTRACT_PARTICIPANT)

HOLIDAY       1 ─── N HOLIDAY_OFFERING N ─── 1 OFFERED_SERVICE
CONTRACT      1 ─── N CONTRACT_ITEM   N ─── 1 OFFERED_SERVICE
CONTRACT      1 ─── N CHARGE          1 ─── N PAYMENT
```

# Travel Agency Booking Model

This project models travel agencies, their holiday offers, customers, contracts,
optional services, charges, and payments. Hibernate maps the Java entities to the
database tables shown above.

## Overview, Stack & Architecture

This project is built with **Java**, **Spring Boot** (4.2.0), **Spring Data JPA**, **Bean Validation**, **H2**, and **Gradle** (Kotlin DSL in `build.gradle.kts`), with runtime properties configured in `src/main/resources/application.properties`.

### Key OOP and Persistence Mechanisms

* Shared primary-key mapping via `@MappedSuperclass` (`BaseEntity`) to avoid a separate table for the base type.
* Composite key modeled with an `@Embeddable` key class (`HolidayOfferingId`) for joining holidays and offered services.
* Pricing rules represented with the `PricingType` enum (`PER_PERSON`, `PER_UNIT`).
* Layered structure separating persistence (`*Repository`), business/application logic (`*Service`), startup seeding (`SampleDataConfiguration`), and application entry/console output (`PkbApplication`).

### Application Services

* `TravelAgencyService` — manages travel agency operations alongside `TravelAgencyRepository`.
* `PersonService` — manages clients and participants alongside `PersonRepository`.
* `HolidayService` — handles CRUD and lookups for `Holiday` via `HolidayRepository` and `TravelAgencyService`.
* `OfferedServiceService` — manages catalog services alongside `OfferedServiceRepository`.
* `ContractService` — creates and manages contracts (`Contract`), validates selected services against `HolidayOffering`, calculates totals and `Charge` records, and coordinates `ContractRepository`, `PersonService`, and `HolidayService`.

## Models

### `BaseEntity`

Mapped superclass that provides a generated `Long id` to entities that use a
single-column primary key. It does not create its own database table.
`HolidayOffering` uses a composite key instead: the pair of its foreign keys.

### `TravelAgency`

Represents a travel agency. It has a name and collections of its offers
(`holidays`) and contracts (`contracts`). Each `Holiday` and `Contract` points back
to the agency with a `ManyToOne` relationship.

### `Person`

Represents a customer or another traveler. It stores `firstName` and `lastName`.
In a contract, the customer signing the agreement is stored separately from the
other travelers.

### `Holiday`

Represents an offer published by one travel agency. It stores a name, description,
`basePrice` for the whole offer, and `maxParticipants`. The `basePrice` is not
automatically multiplied by the number of travelers. A contract copies this price
into `holidayBasePrice`, preserving the agreed amount if the catalog price changes.

### `OfferedService`

Represents a catalog service such as accommodation, breakfast, or an excursion.
It stores a name, description, current price, and `pricingType`. `PER_PERSON`
means the quantity is the number of people receiving the service; `PER_UNIT` means
the quantity is a count of ordered units, such as cars or rooms. Services can be
connected to offers through `HolidayOffering` and added to contracts through
`ContractItem`.

### `HolidayOffering`

Connects one `Holiday` with one `OfferedService`. Its `includedInPrice` field says
whether the service is included in the holiday's base price. The database primary
key is the combination `(holiday_id, offered_service_id)`, so the same service
cannot be assigned to the same offer twice.

### `Contract`

Represents an agreement between an agency and a client. It stores a unique
`number`, references the agency, client, and selected holiday, and keeps the
agreed `holidayBasePrice` and a `cancelled` flag. It also contains:

- `participants` — other people traveling with the client; the client is not
  repeated in this list;
- `items` — optional services selected for this contract;
- `charges` — amounts due under the contract.

The traveler count is the client plus the participants. It can be compared with
`Holiday.maxParticipants`; the model currently exposes the values but does not
automatically reject a contract that exceeds the limit.

### `ContractItem`

Represents one service added to a contract. It references the contract and the
`OfferedService`, and stores snapshots of `unitPrice`, `pricingType`, and
`quantity`. Its line total is `unitPrice × quantity`. For a `PER_PERSON` service,
quantity is the number of travelers who selected it; for `PER_UNIT`, quantity is
the number of units. The price and pricing type are copied onto the contract item
so later catalog changes do not alter an existing contract. The model does not
automatically choose a quantity or validate it against the traveler count.

### `Charge`

Represents an amount due for a contract, with an amount and due date. A contract
can have multiple charges, for example a deposit and a final payment.

### `Payment`

Represents money actually received for a charge. It stores the amount, payment
date, and optional payment method. One charge can be settled by multiple payments.

The contract's `cancelled` flag indicates whether the contract has been cancelled.
Payment state is separate from cancellation: it can be determined from the charge
amount and its recorded payments (`unpaid`, `partially paid`, or `paid`). An overdue
state would additionally be based on the charge due date.

## Relationship summary

- One `TravelAgency` has many `Holiday` offers and many `Contract` records.
- One `Holiday` belongs to one `TravelAgency` and can contain many services through
  `HolidayOffering`.
- One `Contract` belongs to one agency, one client, and one selected holiday.
- A contract can have many participant people; one person may participate in many
  contracts. The join table is `contract_participant`.
- One `Contract` has many `ContractItem` records and many `Charge` records.
- Each `ContractItem` refers to one `OfferedService`.
- One `Charge` has many `Payment` records.

## Sample data and repository examples

`SampleDataConfiguration` inserts example agencies, people, offers, services,
contracts, charges, and payments when the database contains no travel agencies.
`PkbApplication` has a second `CommandLineRunner` bean that demonstrates repository
lookups and prints their results to the console after the sample data loader runs.

## CSV Export and Import (`pl.edu.agh.pkb.csv`)

The application supports exporting all domain tables to `.csv` files and restoring a database snapshot from CSV files while preserving relational integrity.

### CSV Classes and Responsibilities

* `DatabaseCsvExporter` — interface defining full database export (`exportAll(Path)`), returning a `CsvTransferSummary`.
* `DatabaseCsvImporter` — interface defining full database import (`importAll(Path)`), returning a `CsvTransferSummary`.
* `DatabaseCsvService` — `@Service` implementing both `DatabaseCsvExporter` and `DatabaseCsvImporter`. Coordinates Spring Data repositories and `EntityManager` to export sorted rows across all tables, validate headers/types/unique IDs/foreign keys before mutating data, clear existing records in foreign-key-safe order, and remap CSV IDs to persisted entities.
* `CsvCodec` — utility class with RFC 4180-compliant CSV reading and writing (UTF-8, quoted fields, embedded commas/line breaks, escaped quotes, and BOM handling).
* `CsvFileNames` — constants holder defining canonical `.csv` file names and expected column headers for all ten tables.
* `CsvTransferSummary` — immutable record holding the target directory, per-file row counts (exposed as an unmodifiable map), and total row count (`totalRows()`)
* `CsvException` — unchecked domain exception (`RuntimeException`) thrown on CSV I/O, formatting, header, type, or referential integrity errors.

### Exported and Imported CSV Files

* `travel_agencies.csv` (`id`, `name`)
* `people.csv` (`id`, `first_name`, `last_name`)
* `holidays.csv` (`id`, `name`, `description`, `base_price`, `max_participants`, `agency_id`)
* `offered_services.csv` (`id`, `name`, `description`, `price`, `pricing_type`)
* `holiday_offerings.csv` (`holiday_id`, `offered_service_id`, `included_in_price`)
* `contracts.csv` (`id`, `number`, `agency_id`, `client_id`, `holiday_id`, `holiday_base_price`, `cancelled`)
* `contract_participants.csv` (`contract_id`, `person_id`)
* `contract_items.csv` (`id`, `contract_id`, `offered_service_id`, `unit_price`, `pricing_type`, `quantity`)
* `charges.csv` (`id`, `contract_id`, `amount`, `due_date`)
* `payments.csv` (`id`, `charge_id`, `amount`, `payment_date`, `method`)

## Contract Summary Output (`pl.edu.agh.pkb.presentation`)

Readable reporting for contracts (contract number, agency, holiday offer, client, co-travelers, extra items, and amounts) is implemented in `pl.edu.agh.pkb.presentation`:

* `ContractPresentationService` — `@Service` running read-only transactions over `ContractRepository` to build `ContractSummaryView` objects (calculating `holidayBasePrice`, `extrasTotal`, `totalAmount`, `paidAmount`, and `remainingAmount`) and delegate rendering to `ContractPresenter`.
* `ContractPresenter` — interface defining formatting of contract summaries into a table (`formatSummaryTable`) and a detailed report (`formatDetailedReport`).
* `ConsoleContractPresenter` — implementation of `ContractPresenter` formatting summary views for console output.
* `ContractSummaryView` — immutable record carrying contract summary data and helper `totalTravelerCount()`.
* `ContractExtraItemView` — immutable record representing an individual extra service line inside `ContractSummaryView`.
* `CsvAndPresentationRunner` — startup `CommandLineRunner` (`@Order(3)`) that optionally imports CSV data (`pkb.csv.import-dir`), prints the contract summary report, and exports all tables to CSV (`pkb.csv.export-dir`).

## Complete example: a family holiday booking

The sample data creates a booking with the following records:

1. **Agency:** `North Travel` is saved as a `TravelAgency`.
2. **People:** Anna Kowalska is the customer. Piotr Kowalski and Maja Kowalska
   are saved as `Person` records and added as the contract's participants.
   There are three travelers in total; the offer allows up to four.
3. **Offer:** `Greece by the Sea` is saved as a `Holiday` owned by North Travel.
   Its base price is **8,400.00** for the whole offer, and `maxParticipants` is 4.
4. **Included services:** `Hotel accommodation`, `Breakfast`, and one `Rental car`
   are connected to the offer through `HolidayOffering` with `includedInPrice = true`.
   The car is `PER_UNIT`, but because it is included, it is not added as a separate
   charge on this contract.
5. **Optional service:** `Boat trip` is connected to the same offer with
   `includedInPrice = false`. Its catalog price is **350.00**.
6. **Contract:** contract `NT-2027-001` connects North Travel, Anna, and the
   Greece offer. It copies the offer's base price into `holidayBasePrice` and
   stores Piotr and Maja in `participants`. Its `cancelled` flag is false.
7. **Selected extra:** a `ContractItem` adds three boat trip tickets:
   `pricingType = PER_PERSON`, `unitPrice = 350.00`, and `quantity = 3` (one for
   each traveler), line total **1,050.00**.
8. **Contract total:** base offer **8,400.00** plus extras **1,050.00** gives
   **9,450.00**. Included accommodation and breakfast are not added a second time.
9. **Amounts due:** two `Charge` records split the total into a **3,000.00**
   deposit and a **6,450.00** final charge.
10. **Payment:** a `Payment` of **1,500.00** is recorded against the deposit.
    The deposit is therefore partially paid; the remaining total balance is
    **7,950.00**.

The relation chain for this example is:

```text
North Travel ──owns──> Greece by the Sea
Greece by the Sea ──includes──> Hotel accommodation, Breakfast
Greece by the Sea ──offers as extra──> Boat trip
NT-2027-001 ──belongs to──> North Travel
NT-2027-001 ──signed by──> Anna Kowalska
NT-2027-001 ──has participants──> Piotr Kowalski, Maja Kowalska
NT-2027-001 ──selects──> Greece by the Sea
NT-2027-001 ──adds──> 3 × Boat trip
NT-2027-001 ──is billed through──> 3,000.00 deposit + 6,450.00 final charge
3,000.00 deposit ──has payment──> 1,500.00 by card
```



---

# M2 — Extended model, roles and integration

M2 extends the M1 application; everything from M1 keeps working (the original sample
contract `NT-2027-001` is still verified by the integration tests).

## What M2 added to the model

| Area | Classes | Purpose |
|---|---|---|
| Holiday forms | `HolidayType` (`ALL_INCLUSIVE`, `CRUISE`, `DYNAMIC`, `OTHER`) | `Holiday` now has a type, start date, place, **price per person** and an optional `walletLimitPerPerson` (replaces M1 `basePrice`/`maxParticipants`). |
| Service rules | `OfferingType` (`INCLUDED`, `OPTIONAL_PAID`, `SELECTABLE`) | Replaces the M1 flag `includedInPrice` on `HolidayOffering`: included in the price / paid extra / chosen by the client (dynamic packaging). |
| Providers | `ServiceProvider` | Every `OfferedService` has an external provider (airline, hotel/ship, restaurant, SPA, local companies, ...). |
| Extra services | `ContractItem.serviceDate`, `ServiceOrder` | A client orders extra services with a quantity and a date; the unit price is a snapshot. |
| Passenger wallet | `ContractWallet`, `WalletTransaction`, `WalletService` | Cruise-style wallet: `OPTIONAL_PAID` services are paid from the wallet first, the rest becomes a `Charge`. |
| Accounting | `AccountingService`, `PaymentStatus` | Registering payments, paid/remaining amount, `UNPAID` / `PARTIALLY_PAID` / `PAID`. |
| Security data | `Role`, `User`, `Permission` | Roles with permission sets, user accounts (optionally bound to a provider). |

## Roles and permissions (`pl.edu.agh.pkb.security`)

| Role (seeded) | Permissions | Can do |
|---|---|---|
| `OFFICE` (user `biuro`) | `VIEW_ALL_ORDERS`, `EDIT_ALL_ORDERS` | See and edit all orders: create, add a service, rename, cancel. May also read any provider's report. |
| `ACCOUNTING` (user `ksiegowosc`) | `VIEW_ALL_ORDERS`, `MANAGE_PAYMENTS` | See all orders and the accounting view, register payments. **Cannot edit orders.** |
| `PROVIDER` (users `hotel`, `restauracja`, `lokalne`) | `VIEW_PROVIDER_ORDERS` | Sees only the simple "who - what - for when" list of orders for **its own** provider. Sees no other provider, no client/financial data. |
| `ADMIN` (user `admin`) | `ADMIN_FULL_ACCESS` | Implies every permission. |

All seeded accounts use the demo password `demo123`.

> Design decision: the M2 slides say accounting "sees all orders". Registering payments
> is accounting's job, so it got an extra permission `MANAGE_PAYMENTS` (office does not
> have it). Editing orders stays exclusive to the office.

### How it works

```text
caller ──> SecuredOrderService ──> AuthorizationService ──> CurrentUserContext
              (permission check)        (require/has)          (who is logged in)
                     │
                     └─> ContractService / AccountingService / *PresentationService / ProviderReportService
                         (existing business logic, unaware of roles)
```

* `AuthService` — `login(username, password)` verifies a PBKDF2-HMAC-SHA256 hash
  (`PasswordHasher`, random salt); `switchUser(username)` changes the active user without
  a password (the "user switching" option from the M2 specification); `logout()`.
* `CurrentUserContext` — application-wide holder of an immutable `AuthenticatedUser`
  snapshot (id, role, permissions, provider). A snapshot avoids lazy-loading problems.
* `AuthorizationService` — `require(permission)` throws `NotAuthenticatedException`
  (nobody logged in) or `AccessDeniedException` (permission missing). `ADMIN_FULL_ACCESS` implies all.
* `SecuredOrderService` — the only permission-checked entry point to orders:
  `viewAllOrders`, `viewOrder`, `viewAccountingSummaries`, `createOrder`, `addServiceToOrder`,
  `changeOrderNumber`, `cancelOrder`, `recordPayment`, `viewMyProviderOrders`, `viewProviderOrders`.
* `SecuritySeedRunner` (`@Order(2)`) — creates roles and demo accounts if there are none;
  `RoleSwitchingDemoRunner` (`@Order(4)`) prints a read-only demonstration of who may do what
  (`pkb.security.demo.enabled=false` disables it).

The startup runners (`SampleDataConfiguration`, `CsvAndPresentationRunner`) work directly on the
services as the system itself; permission checks apply to everything that goes through `SecuredOrderService`.

## Integration of the modules

* **CSV + accounts (13 CSV files).** M2 expands the CSV snapshot from 10 to **13 files** by adding `service_providers.csv`, `contract_wallets.csv`, and `wallet_transactions.csv` (and extending headers for `holidays.csv`, `offered_services.csv`, `holiday_offerings.csv`, `contracts.csv`, and `contract_items.csv`). Roles and users are not part of the CSV snapshot. A CSV import deletes
  and recreates providers, so `DatabaseCsvService` detaches provider accounts before the import
  and re-links them **by provider name** afterwards. Provider ids change during an import,
  therefore a logged-in provider must log in again after an import.
* **Presentation + permissions.** M2 adds `AccountingPresentationService` (`AccountingSummaryView`) and `ProviderReportService` (`ProviderOrderView`) alongside the extended `ContractPresentationService`. Views (`ContractSummaryView`, `AccountingSummaryView`,
  `ProviderOrderView`) are immutable records, so what a role may see is decided by which view
  `SecuredOrderService` hands out: a provider only ever gets `ProviderOrderView`.
* **Wallet + accounting.** The charge created for a contract is `total price - wallet used`;
  accounting reads the same numbers (`AccountingPresentationService`), and the integration test
  checks that both views agree.

## Web Dashboard (`pl.edu.agh.pkb.web` + `static/index.html`)

Running `./gradlew bootRun` starts a lightweight web interface at `http://localhost:8080`:

* `AuthController` (`/api/auth/*`) — login with password, quick user switching (`biuro`, `ksiegowosc`, `hotel`, `restauracja`, `lokalne`, `admin`), session state, and logout.
* `OrderApiController` (`/api/orders`, `/api/accounting`, `/api/providers`, `/api/catalog`, `/api/csv/*`) — thin REST layer delegating to `SecuredOrderService` and `AuthorizationService`.
* `ApiExceptionHandler` — maps `NotAuthenticatedException` → `401`, `AccessDeniedException` → `403`, `NoSuchElementException` → `404`, validation/CSV errors → `400`.
* `src/main/resources/static/index.html` — single-page dashboard with role switcher, contracts management, accounting & payment registration, provider order reports, and CSV export/import.

## Tests

`./gradlew test` — 86 tests (57 unit, 29 integration), all passing.

| Group | Classes |
|---|---|
| Unit — model | `ContractTest`, `ContractItemTest`, `ChargeTest`, `PaymentTest`, `HolidayOfferingTest`, `HolidayOfferingIdTest` |
| Unit — services | `ContractServiceTest`, `HolidayServiceTest`, `OfferedServiceServiceTest`, `PersonServiceTest`, `TravelAgencyServiceTest` |
| Unit — CSV / presentation | `CsvCodecTest`, `CsvTransferSummaryTest`, `ContractPresentationServiceTest` |
| Unit — security | `PasswordHasherTest`, `AuthorizationServiceTest` |
| Integration (`@SpringBootTest`, in-memory H2) | `RolesAndPermissionsIntegrationTest` (login, switching, office/accounting/provider/admin rules), `OrderLifecycleIntegrationTest` (M1 sample contract, cruise wallet, dynamic packaging, payments, cancellation, provider isolation), `CsvRoundTripIntegrationTest` (export -> import, accounts survive, corrupted file leaves the DB untouched), `WebApiIntegrationTest` (REST API & dashboard HTTP 200/401/403 verification) |

The integration tests found one defect that is fixed: `ContractService.addService` passed the
*transient* item to `WalletService` after `saveAndFlush` merged it, so adding a wallet-paid
service to an existing contract failed with `TransientPropertyValueException`.

## Running

```bash
./gradlew bootRun                                   # sample data + roles demo + CSV export to ./exports
./gradlew bootRun --args="--pkb.csv.import-dir=exports"   # restore a snapshot first
./gradlew test
```
