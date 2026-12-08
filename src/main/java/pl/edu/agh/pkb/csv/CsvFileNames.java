package pl.edu.agh.pkb.csv;

import java.util.List;

/**
 * Canonical CSV file names and column headers for all database tables.
 */
public final class CsvFileNames {

    public static final String TRAVEL_AGENCIES = "travel_agencies.csv";
    public static final String PEOPLE = "people.csv";
    public static final String HOLIDAYS = "holidays.csv";
    public static final String OFFERED_SERVICES = "offered_services.csv";
    public static final String HOLIDAY_OFFERINGS = "holiday_offerings.csv";
    public static final String CONTRACTS = "contracts.csv";
    public static final String CONTRACT_PARTICIPANTS = "contract_participants.csv";
    public static final String CONTRACT_ITEMS = "contract_items.csv";
    public static final String CHARGES = "charges.csv";
    public static final String PAYMENTS = "payments.csv";

    public static final List<String> TRAVEL_AGENCIES_HEADER = List.of("id", "name");
    public static final List<String> PEOPLE_HEADER = List.of("id", "first_name", "last_name");
    public static final List<String> HOLIDAYS_HEADER = List.of(
            "id", "name", "description", "base_price", "max_participants", "agency_id");
    public static final List<String> OFFERED_SERVICES_HEADER = List.of(
            "id", "name", "description", "price", "pricing_type");
    public static final List<String> HOLIDAY_OFFERINGS_HEADER = List.of(
            "holiday_id", "offered_service_id", "included_in_price");
    public static final List<String> CONTRACTS_HEADER = List.of(
            "id", "number", "agency_id", "client_id", "holiday_id", "holiday_base_price", "cancelled");
    public static final List<String> CONTRACT_PARTICIPANTS_HEADER = List.of(
            "contract_id", "person_id");
    public static final List<String> CONTRACT_ITEMS_HEADER = List.of(
            "id", "contract_id", "offered_service_id", "unit_price", "pricing_type", "quantity");
    public static final List<String> CHARGES_HEADER = List.of(
            "id", "contract_id", "amount", "due_date");
    public static final List<String> PAYMENTS_HEADER = List.of(
            "id", "charge_id", "amount", "payment_date", "method");

    private CsvFileNames() {
    }
}
