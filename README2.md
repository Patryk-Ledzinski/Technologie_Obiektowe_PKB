# M2 — przypadki użycia biura podróży

Ten dokument opisuje przepływ danych od przygotowania oferty do obsługi umowy, usług dodatkowych i rozliczeń. Najważniejsze rozróżnienie jest takie: **`Holiday` jest ofertą przygotowaną przez biuro**, a **`Contract` zapisuje zakup dokonany przez klienta**. Usługi przypisane do oferty nie stają się automatycznie zamówieniami klienta.

## Model w skrócie

- `Holiday` — oferta biura z terminem startu, miejscem, typem i ceną bazową za osobę.
- `OfferedService` — usługa z katalogu, jej cena, sposób naliczania (`PER_PERSON` / `PER_UNIT`) i dostawca.
- `HolidayOffering` — powiązanie usługi z ofertą oraz jej rola: `INCLUDED`, `OPTIONAL_PAID` lub `SELECTABLE`.
- `Contract` — zakup wybranej oferty przez klienta, z listą osób podróżujących.
- `ContractItem` — konkretna, wybrana usługa w umowie; zapisuje ilość, termin i cenę z momentu zamówienia.
- `ContractWallet` — opcjonalny wspólny portfel jednej umowy, jeśli oferta określa limit na osobę.
- `Charge` i `Payment` — należność za umowę i wpłaty na tę należność.

## 1. Biuro tworzy ofertę wypoczynkową

**Aktor:** pracownik biura.

**Dane wejściowe:** nazwa, opis, data startu, miejsce, `HolidayType`, cena bazowa za osobę, biuro podróży i opcjonalny limit portfela na osobę.

**Przebieg:**

1. Biuro tworzy `Holiday`. Data startu, miejsce, typ, cena bazowa i biuro są wymagane. Limit portfela może pozostać pusty; wtedy przy umowie nie powstanie portfel.
2. Biuro tworzy lub wybiera usługę `OfferedService`, np. lot, masaż albo wycieczkę. Usługa wskazuje jednego `ServiceProvider`.
3. Biuro łączy usługę z ofertą przez `HolidayOffering` i wybiera jeden `OfferingType`:
   - `INCLUDED` — usługa jest objęta ceną bazową;
   - `OPTIONAL_PAID` — klient może ją zamówić dodatkowo;
   - `SELECTABLE` — klient wybiera ją jako składnik pakietu dynamicznego.
4. Biuro ustawia cenę usługi i jej `PricingType`. `PER_PERSON` oznacza cenę za jedną osobę, `PER_UNIT` — cenę za jedną zamawianą jednostkę.

**Rezultat:** oferta ma własną cenę bazową oraz listę usług, które mogą do niej należeć. `HolidayOffering` opisuje dostępność i rolę usługi, ale nie oznacza, że klient ją już zamówił.

## 2. Podróżnik wybiera ofertę i zawiera umowę

**Aktor:** klient (reprezentowany przez pracownika biura w obecnym przepływie tworzenia umowy).

**Dane wejściowe:** numer umowy, ID klienta, ID `Holiday`, ID osób towarzyszących, lista zamawianych usług, ilość i termin każdej usługi oraz termin płatności.

**Przebieg:**

1. Klient wybiera jedną ofertę `Holiday`. To oferta przygotowana wcześniej przez biuro — klient nie tworzy ani nie edytuje jej katalogu.
2. Klient wskazuje osoby jadące razem z nim. Klient jest osobą podpisującą umowę; pozostałe osoby trafiają do `Contract.participants`.
3. Klient wybiera usługi dodatkowe z listy `HolidayOffering`. Do każdej wybranej pozycji przekazuje ID usługi, ilość i termin realizacji.
4. Serwis sprawdza, czy wskazana usługa jest przypisana do wybranej oferty. Usługi `INCLUDED` nie wolno przesłać jako dodatkowego zamówienia.
5. Serwis tworzy `ContractItem` dla każdej zamówionej usługi i zapisuje snapshot jej ceny i `PricingType`.
6. Dla oferty `DYNAMIC` serwis wymaga co najmniej jednej pozycji `SELECTABLE`.
7. Serwis oblicza wartość umowy i tworzy `Charge` na kwotę pozostałą do zapłaty po uwzględnieniu ewentualnego portfela.

**Rezultat:** `Contract` wskazuje klienta, osoby towarzyszące i jedną ofertę. Dodatkowo zawiera tylko usługi faktycznie wybrane przez klienta; usługi w cenie bazowej pozostają opisane przez ofertę.

## 3. System tworzy i wykorzystuje wspólny portfel umowy

**Aktor:** system.

**Warunek:** oferta ma ustawiony `walletLimitPerPerson`.

**Przebieg:**

1. Po ustaleniu liczby podróżujących system oblicza limit portfela: `walletLimitPerPerson × liczba podróżujących`.
2. System tworzy jeden `ContractWallet` powiązany z umową. Portfel jest wspólny dla jej grupy; nie ma osobnych sald pasażerów.
3. Przy zamówieniu usługi `OPTIONAL_PAID` system pobiera z portfela kwotę do wysokości jego aktualnego salda.
4. Obciążenie jest zapisywane jako `WalletTransaction`, powiązane z portfelem i `ContractItem`.
5. Kwota, której portfel nie pokrył, pozostaje w `Charge`. Jeśli portfela nie ma, cała kwota usługi zwiększa należność.

**Rezultat:** `ContractWallet.balance` pokazuje pozostałe środki, a `WalletTransaction` historię obciążeń. Portfel nie obniża ceny usługi ani wartości umowy — pokrywa część kwoty do zapłaty.

## 4. System liczy cenę i interpretuje ilość

**Aktor:** system podczas tworzenia umowy.

1. Cena bazowa umowy to `Holiday.basePricePerPerson × Contract.getTravelerCount()`; klient jest liczony jako pierwsza osoba, a `participants` to pozostali podróżujący.
2. Dla każdej pozycji dodatkowej cena wynosi `ContractItem.unitPrice × ContractItem.quantity`.
3. Przy `PER_PERSON` ilość oznacza liczbę osób objętych zamówieniem. Masaż dla dwóch osób może być jedną pozycją z ilością `2`.
4. Przy `PER_UNIT` ilość oznacza liczbę jednostek. Wynajem jednego samochodu to np. ilość `1`.
5. `Contract.getTotalPrice()` sumuje cenę bazową i pełne ceny wszystkich dodatkowych pozycji. Nie odejmuje portfela.
6. Kwota `Charge` jest kwotą do dopłaty: pełna cena umowy pomniejszona o część pokrytą portfelem.

**Przykład:** baza dla dwóch osób wynosi 2 000 zł. Usługa kosztuje 250 zł za osobę i zostaje zamówiona dla dwóch osób, więc jej pozycja ma wartość 500 zł. Wartość umowy wynosi 2 500 zł. Jeśli portfel pokryje 300 zł usługi, należność do dopłaty wynosi 2 200 zł.

## 5. System przypisuje role i ogranicza dostęp

**Aktorzy:** biuro, księgowość, wykonawca usług.

**Wymagany dostęp:** biuro widzi i edytuje wszystkie zamówienia; księgowość widzi wszystkie zamówienia; wykonawca widzi listę pozycji dotyczących usług jego dostawcy.

**Przebieg docelowy:**

1. Konto `User` ma przypisaną encję `Role`; rola ma zbiór `Permission`.
2. Konto wykonawcy jest powiązane z jego `ServiceProvider`.
3. Serwis/warstwa bezpieczeństwa ustala rolę zalogowanego użytkownika. ID dostawcy bierze z jego konta, a nie z parametrów żądania.
4. Dla wykonawcy system pobiera `ContractItem` tylko dla usług, których `OfferedService.provider` odpowiada temu dostawcy.
5. Serwis blokuje edycję, jeśli rola nie ma odpowiedniego uprawnienia.

**Stan:** encje użytkownika, roli i uprawnień oraz filtrowanie pozycji repozytorium po dostawcy istnieją. Egzekwowanie ról w serwisach lub endpointach nie jest jeszcze zrealizowane.

## 6. Klient dokupuje usługę po zawarciu umowy

**Aktor:** pracownik biura w imieniu klienta; później może to być samoobsługa klienta.

**Dane wejściowe:** ID umowy, ID usługi, ilość, termin realizacji.

**Przebieg docelowy:**

1. Serwis pobiera umowę i jej ofertę `Holiday`.
2. Sprawdza w `HolidayOffering`, czy usługa jest dostępna i nie ma typu `INCLUDED`.
3. Tworzy nowy `ContractItem` z ceną katalogową zapisaną jako snapshot i podanym terminem.
4. Dla `OPTIONAL_PAID` pobiera kwotę ze wspólnego `ContractWallet`, jeśli istnieje, i zapisuje `WalletTransaction`.
5. Serwis aktualizuje należność `Charge` o kwotę niepokrytą portfelem.

**Rezultat:** usługa jest osobną pozycją umowy, a wcześniejsze pozycje i ceny nie zmieniają się. Obecne `ContractService.create(...)` obsługuje usługi przekazane przy tworzeniu umowy; osobna metoda dokupienia usługi do już istniejącej umowy i aktualizacji jej należności pozostaje do implementacji.

## 7. Księgowość zapisuje wpłatę

**Aktor:** księgowość.

**Dane wejściowe:** ID `Charge`, kwota otrzymanej wpłaty, data i opcjonalna metoda płatności.

**Przebieg:** księgowość zapisuje `Payment` powiązany z wybraną `Charge`. Jedna należność może mieć wiele wpłat.

**Rezultat:** historię wpłat można odczytać z `Charge.payments`. Stan „nieopłacona / częściowo opłacona / opłacona” powinien wynikać z porównania sumy wpłat z kwotą należności; odrębna logika wyliczająca ten stan wymaga implementacji.

## 8. Dostawca odczytuje swoje zlecenia

**Aktor:** wykonawca zalogowany jako konto związane z `ServiceProvider`.

**Dane wyświetlane:** klient umowy, usługa, ilość i termin realizacji.

**Przebieg docelowy:** system bierze ID dostawcy z konta wykonawcy, pobiera `ContractItem` dla `OfferedService` należących do tego dostawcy i sortuje wynik po `serviceDate`.

**Rezultat:** dostawca widzi zlecenia swoich usług, nie zlecenia innych firm. Repozytorium ma metodę filtrowania po dostawcy; zabezpieczony endpoint i gotowy widok pozostają do implementacji. „Kto zamówił” oznacza w tym modelu klienta wskazanego przez powiązany `Contract`, bo `ContractItem` nie ma osobnego pola osoby zamawiającej.

## 9. Biuro zmienia katalog usług

**Aktor:** pracownik biura.

1. Biuro zmienia cenę lub opis `OfferedService` dla przyszłych zamówień.
2. W istniejących `ContractItem` pozostają zapisane ceny z momentu zamówienia.
3. `Contract` przechowuje snapshot ceny bazowej za osobę w chwili utworzenia umowy.

**Rezultat:** aktualizacja katalogu nie zmienia wartości już zawartych umów.

## 10. Biuro anuluje umowę

**Aktor:** pracownik biura.

1. Biuro wskazuje umowę do anulowania.
2. Serwis oznacza ją przez `Contract.cancelled`.
3. Przed anulowaniem lub po nim należy rozstrzygnąć, co zrobić z istniejącymi należnościami, wpłatami i obciążeniami portfela.

**Rezultat:** model przechowuje flagę anulowania. Polityka zwrotów i cofania obciążeń portfela nie jest jeszcze określona ani zaimplementowana.

## 11. Prezentacja umów i rozliczeń (warstwa prezentacji)

**Aktor:** pracownik biura, księgowość.

**Przebieg:**

1. `ContractPresentationService` pobiera umowy w transakcji tylko do odczytu (`@Transactional(readOnly = true)`) i mapuje je na niemutowalne obiekty widoku: `ContractSummaryView` oraz `ContractExtraItemView`.
2. Prezentacja uwzględnia rozszerzone dane oferty (`HolidayType`, miejsce `place`, data startu `startDate`), listę współpasażerów oraz zamówione usługi dodatkowe wraz z dostawcą (`ServiceProvider`) i terminem realizacji (`serviceDate`).
3. Jeśli do umowy istnieje wspólny portfel (`ContractWallet`), serwis pobiera go przez `ContractWalletRepository`, a wykorzystaną kwotę oblicza na podstawie zapisanych transakcji z `WalletTransactionRepository`.
4. `ConsoleContractPresenter` formatuje dane do czytelnej tabeli zbiorczej oraz szczegółowego raportu pojedynczej umowy (cena bazowa, usługi dodatkowe, kwota całkowita, wykorzystanie i saldo portfela, wpłaty i pozostała kwota do zapłaty).

**Rezultat:** system wyświetla pełne podsumowanie umowy, uwzględniające nowe pola M2 oraz stan wspólnego portfela pasażera bez modyfikowania logiki encji domenowych.

## 12. Raporty dla dostawców i widok księgowości

**Aktor:** dostawca usług, księgowość.

**Przebieg:**

1. `ProviderReportService` pobiera pozycje zamówień (`ContractItem`) dla każdego dostawcy z `ContractItemRepository` (posortowane po `serviceDate`) i formatuje raport w formie „kto – co zamówił – na kiedy” z użyciem `ProviderOrderView`.
2. `AccountingPresentationService` buduje widok finansowy (`AccountingSummaryView`) na podstawie `ContractSummaryView`, prezentując wartość umowy, kwotę pokrytą z portfela, należność po portfelu, wpłaty oraz pozostałą kwotę do zapłaty wraz ze statusem płatności (obecnie wyliczanym tymczasowo w warstwie prezentacji, oznaczonym jako `TODO`).
3. `CsvAndPresentationRunner` uruchamia przy starcie aplikacji prezentację podsumowań umów, widok księgowości oraz raporty dla dostawców.

**Rezultat:** system udostępnia gotowe widoki konsolowe dla biura, księgowości i dostawców, spójne z modelem danych M2.

## 13. Import i eksport danych CSV (rozszerzony model M2)

**Aktor:** system, pracownik biura.

**Przebieg:**

1. `CsvFileNames` i `DatabaseCsvService` obsługują rozszerzony zestaw 13 plików CSV — dodano tabele `service_providers.csv`, `contract_wallets.csv` oraz `wallet_transactions.csv`.
2. Zaktualizowano strukturę kolumn dla istniejących plików (`holidays.csv`, `offered_services.csv`, `holiday_offerings.csv`, `contracts.csv`, `contract_items.csv`) o nowe pola M2 (`start_date`, `place`, `holiday_type`, `base_price_per_person`, `wallet_limit_per_person`, `provider_id`, `offering_type`, `service_date`, `wallet_amount_applied`).
3. Przed zapisem do bazy `importAll(...)` waliduje poprawność nagłówków, typów oraz integralność wszystkich kluczy obcych, czyści tabele w kolejności bezpiecznej dla relacji i odtwarza powiązania między encjami.

**Rezultat:** pełny zrzut i przywracanie stanu bazy danych M2 z plików `.csv` z zachowaniem spójności relacyjnej.