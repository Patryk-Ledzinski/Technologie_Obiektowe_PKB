# Dokumentacja projektowa M1 — Sekcja 3: Import/eksport CSV i warstwa prezentacji umów

Dokument opisuje elementy zrealizowane w ramach **Sekcji 3** kamienia milowego **M1**:
- eksport i import wszystkich tabel bazy danych do/z plików `.csv`,
- warstwę prezentacji generującą czytelne podsumowanie wprowadzonych umów (numer umowy, typ wypoczynku, klient, współpasażerowie, kwota oraz rozliczenie).

---

## 1. Struktura pakietów i odpowiedzialności klas

Funkcjonalność Sekcji 3 została podzielona na dwa pakiety w `pl.edu.agh.pkb`:

### Pakiet `pl.edu.agh.pkb.csv` — import i eksport CSV

| Element | Typ | Odpowiedzialność |
|---|---|---|
| `DatabaseCsvExporter` | interfejs | Kontrakt eksportu wszystkich tabel bazy do wskazanego katalogu (`exportAll(Path)`). |
| `DatabaseCsvImporter` | interfejs | Kontrakt pełnego odtworzenia stanu bazy z plików CSV (`importAll(Path)`). |
| `DatabaseCsvService` | klasa (`@Service`) | Implementuje `DatabaseCsvExporter` oraz `DatabaseCsvImporter`; odpowiada za serializację encji do CSV, walidację spójności plików wejściowych, czyszczenie bazy w kolejności kluczy obcych oraz odtwarzanie relacji z remapowaniem ID. |
| `CsvCodec` | klasa narzędziowa | Odczyt i zapis plików CSV zgodny z RFC 4180 (UTF-8, cudzysłowy dla przecinków, znaków nowej linii i `""`, walidacja nagłówków oraz liczby kolumn). |
| `CsvFileNames` | klasa stałych | Kanoniczne nazwy 10 plików `.csv` i ich nagłówki kolumn dopasowane do schematu encji z Sekcji 1. |
| `CsvTransferSummary` | `record` | Niemutowalne podsumowanie operacji eksportu/importu (katalog oraz mapa liczby rekordów na plik). |
| `CsvException` | wyjątek (`RuntimeException`) | Wyjątek zgłaszany przy błędach I/O, nieprawidłowym formacie CSV lub naruszeniu integralności kluczy obcych. |

### Pakiet `pl.edu.agh.pkb.presentation` — warstwa prezentacji i outputu

| Element | Typ | Odpowiedzialność |
|---|---|---|
| `ContractPresenter` | interfejs | Kontrakt formatowania danych umów (tabela podsumowująca, raport szczegółowy, pojedyncza umowa). |
| `ConsoleContractPresenter` | klasa (`@Component`) | Implementuje `ContractPresenter`; renderuje dynamicznie wyrównaną tabelę ASCII w konsoli oraz szczegółowy opis każdej umowy i podsumowanie zbiorcze. |
| `ContractPresentationService` | klasa (`@Service`) | W transakcji `@Transactional(readOnly = true)` pobiera umowy z `ContractRepository`, mapuje je na niemutowalne widoki DTO (bez ryzyka `LazyInitializationException`) i deleguje formatowanie do `ContractPresenter`. |
| `ContractSummaryView` | `record` | Niemutowalny widok podsumowania umowy (numer umowy, biuro, typ wypoczynku, klient, współpasażerowie, usługi dodatkowe, cena bazowa, łączna kwota, wpłaty, saldo, status anulowania). |
| `ContractExtraItemView` | `record` | Niemutowalny widok wybranej usługi dodatkowej na umowie (nazwa, ilość, cena jednostkowa, wartość pozycji, typ wyceny). |
| `CsvAndPresentationRunner` | klasa (`@Component`, `@Order(3)`) | `CommandLineRunner` uruchamiany po załadowaniu danych startowych; wypisuje czytelne podsumowanie umów, wykonuje eksport bazy do `.csv`, a opcjonalnie również import z zadanego katalogu. |

### Drobne dostosowanie w modelu domeny

- W `Contract` dodano setter `setHolidayBasePrice(BigDecimal)` w celu wiernego odtworzenia historycznej ceny bazowej umowy podczas importu z CSV (nawet jeśli bieżąca cena katalogowa w `Holiday` uległa zmianie).

---

## 2. Schemat powiązań (Sekcja 3)

```mermaid
classDiagram
    class DatabaseCsvExporter {
        <<interface>>
        +exportAll(Path) CsvTransferSummary
    }
    class DatabaseCsvImporter {
        <<interface>>
        +importAll(Path) CsvTransferSummary
    }
    class DatabaseCsvService {
        +exportAll(Path) CsvTransferSummary
        +importAll(Path) CsvTransferSummary
    }
    class CsvCodec {
        +writeCsv(Path, List, List)
        +readCsv(Path, List) List
    }
    class CsvFileNames
    class CsvTransferSummary {
        <<record>>
        +directory Path
        +rowCountsByFile Map
        +totalRows() int
    }

    class ContractPresenter {
        <<interface>>
        +formatSummaryTable(List) String
        +formatDetailedReport(List) String
        +formatSingleContract(ContractSummaryView) String
    }
    class ConsoleContractPresenter {
        +formatSummaryTable(List) String
        +formatDetailedReport(List) String
        +formatSingleContract(ContractSummaryView) String
    }
    class ContractPresentationService {
        +getAllContractSummaries() List
        +getContractSummaryByNumber(String) ContractSummaryView
        +renderSummaryTable() String
        +renderDetailedReport() String
        +printContractsSummary()
    }
    class ContractSummaryView {
        <<record>>
    }
    class ContractExtraItemView {
        <<record>>
    }
    class CsvAndPresentationRunner {
        +run(String...)
    }

    DatabaseCsvExporter <|.. DatabaseCsvService
    DatabaseCsvImporter <|.. DatabaseCsvService
    DatabaseCsvService ..> CsvCodec : używa
    DatabaseCsvService ..> CsvFileNames : używa
    DatabaseCsvService ..> CsvTransferSummary : zwraca

    ContractPresenter <|.. ConsoleContractPresenter
    ContractPresentationService --> ContractPresenter : formatuje przez
    ContractPresentationService ..> ContractSummaryView : buduje
    ContractSummaryView *-- ContractExtraItemView

    CsvAndPresentationRunner --> ContractPresentationService
    CsvAndPresentationRunner --> DatabaseCsvExporter
    CsvAndPresentationRunner --> DatabaseCsvImporter
```

---

## 3. Specyfikacja formatu plików CSV

Eksport i import obejmują **wszystkie 10 tabel** modelu relacyjnego (kodowanie **UTF-8**, separator `,`, format zgodny z **RFC 4180**):

| Plik CSV | Kolumny (nagłówek) | Opis |
|---|---|---|
| `travel_agencies.csv` | `id,name` | Biura podróży (`travel_agency`). |
| `people.csv` | `id,first_name,last_name` | Klienci i współpasażerowie (`person`). |
| `holidays.csv` | `id,name,description,base_price,max_participants,agency_id` | Oferty wypoczynku (`holiday`). |
| `offered_services.csv` | `id,name,description,price,pricing_type` | Katalog usług dodatkowych (`offered_service`). `pricing_type`: `PER_PERSON` lub `PER_UNIT`. |
| `holiday_offerings.csv` | `holiday_id,offered_service_id,included_in_price` | Powiązanie oferty z usługami (`holiday_offering`, klucz złożony). |
| `contracts.csv` | `id,number,agency_id,client_id,holiday_id,holiday_base_price,cancelled` | Umowy (`contract`). |
| `contract_participants.csv` | `contract_id,person_id` | Tabela łącząca współpasażerów (`contract_participant`). |
| `contract_items.csv` | `id,contract_id,offered_service_id,unit_price,pricing_type,quantity` | Wybrane usługi dodatkowe na umowie (`contract_item`). |
| `charges.csv` | `id,contract_id,amount,due_date` | Należności / raty (`charge`, data ISO-8601 `YYYY-MM-DD`). |
| `payments.csv` | `id,charge_id,amount,payment_date,method` | Zarejestrowane wpłaty (`payment`, data ISO-8601 `YYYY-MM-DD`). |

### Zasady bezpiecznego importu (`DatabaseCsvService.importAll`)

1. **Faza parsowania i walidacji (przed modyfikacją bazy):** wszystkie 10 plików jest wczytywanych do pamięci; sprawdzane są nagłówki, liczba kolumn, typy danych (`Long`, `int`, `BigDecimal`, `boolean`, `LocalDate`, `PricingType`), unikalność ID oraz poprawność wszystkich kluczy obcych. W przypadku błędu rzucany jest `CsvException`, a stan bazy pozostaje nienaruszony.
2. **Faza czyszczenia:** istniejące rekordy są usuwane w kolejności respektującej ograniczenia kluczy obcych (`contract` wraz z kaskadami -> `holiday_offering` -> `holiday`, `offered_service`, `person`, `travel_agency`).
3. **Faza zapisu i remapowania ID:** encje są zapisywane w kolejności zależności FK z utrzymaniem map `csvId -> zapisanaEncja`. Dzięki temu import działa niezależnie od bieżących wartości sekwencji `GenerationType.IDENTITY` w H2. Cała operacja jest objęta jedną transakcją `@Transactional`.

---

## 4. Warstwa prezentacji i przykładowy output

`ContractPresentationService` wylicza dla każdej umowy:
- **Numer umowy** (`Contract.number`),
- **Typ wypoczynku** (`Holiday.name`),
- **Klient** (`Person.firstName + " " + Person.lastName`),
- **Współpasażerowie** (posortowana lista uczestników z `Contract.participants`, albo `brak`),
- **Kwota całkowita** (`holidayBasePrice + suma(ContractItem.totalPrice)` — zgodnie z logiką `ContractService` z Sekcji 2),
- **Rozliczenie płatności** (suma wpłat z `Charge.payments` oraz pozostała kwota do zapłaty).

### Przykładowy wynik uruchomienia aplikacji

```text
=== PODSUMOWANIE WPROWADZONYCH UMÓW ===

+-------------+-------------------+---------------+-------------------------------+---------+-------------+
| Numer umowy | Typ wypoczynku    | Klient        | Współpasażerowie              | Status  | Kwota       |
+-------------+-------------------+---------------+-------------------------------+---------+-------------+
| NT-2027-001 | Greece by the Sea | Anna Kowalska | Maja Kowalska, Piotr Kowalski | AKTYWNA | 9450.00 PLN |
| ST-2027-002 | Prague City Break | Jan Nowak     | brak                          | AKTYWNA | 1920.00 PLN |
+-------------+-------------------+---------------+-------------------------------+---------+-------------+
Podsumowanie: 2 umów (aktywne: 2, anulowane: 0) | Łączna wartość aktywnych umów: 11370.00 PLN

=== SZCZEGÓŁY UMÓW ===
Umowa: NT-2027-001 [AKTYWNA]
  Biuro podróży    : North Travel
  Typ wypoczynku   : Greece by the Sea
  Klient           : Anna Kowalska
  Współpasażerowie : Maja Kowalska, Piotr Kowalski (łącznie osób: 3)
  Cena bazowa      : 8400.00 PLN
  Usługi dodatkowe :
    - Boat trip x3 (350.00 PLN, PER_PERSON) = 1050.00 PLN
  Kwota całkowita  : 9450.00 PLN
  Rozliczenie      : wpłacono 1500.00 PLN | pozostało 7950.00 PLN

Umowa: ST-2027-002 [AKTYWNA]
  Biuro podróży    : Sunny Trips
  Typ wypoczynku   : Prague City Break
  Klient           : Jan Nowak
  Współpasażerowie : brak (łącznie osób: 1)
  Cena bazowa      : 1800.00 PLN
  Usługi dodatkowe :
    - Museum pass x1 (120.00 PLN, PER_PERSON) = 120.00 PLN
  Kwota całkowita  : 1920.00 PLN
  Rozliczenie      : wpłacono 0.00 PLN | pozostało 1920.00 PLN

=== EKSPORT BAZY DANYCH DO CSV ===
Katalog: .../exports
  - travel_agencies.csv: 2 rekordów
  - people.csv: 4 rekordów
  - holidays.csv: 2 rekordów
  - offered_services.csv: 5 rekordów
  - holiday_offerings.csv: 5 rekordów
  - contracts.csv: 2 rekordów
  - contract_participants.csv: 2 rekordów
  - contract_items.csv: 2 rekordów
  - charges.csv: 3 rekordów
  - payments.csv: 1 rekordów
Łącznie wyeksportowano: 28 rekordów
```

---

## 5. Konfiguracja i uruchamianie

`CsvAndPresentationRunner` wspiera następujące właściwości Spring Boot (wszystkie opcjonalne):

| Właściwość | Domyślnie | Opis |
|---|---|---|
| `pkb.csv.demo.enabled` | `true` | Włącza/wyłącza uruchomienie podsumowania i eksportu CSV przy starcie aplikacji. |
| `pkb.csv.export-dir` | `exports` | Katalog docelowy dla wyeksportowanych plików `.csv`. |
| `pkb.csv.import-dir` | *(puste)* | Jeśli podane, aplikacja przed wypisaniem podsumowania importuje pełny stan bazy z plików `.csv` w tym katalogu. |

Przykładowe uruchomienie z importem z katalogu `exports`:

```bash
./gradlew bootRun --args="--pkb.csv.import-dir=exports"
```
