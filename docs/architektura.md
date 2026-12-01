# Architektura aplikacji EkoPanel FX

## 1. Warstwy

Aplikacja ma klasyczny układ warstwowy. Lab 2 **wymienił tylko warstwę prezentacji**:
model, repozytorium, serwisy i czytnik CSV pochodzą bez zmian z Lab 1. To główny cel ćwiczenia.
Dobrze oddzielona logika biznesowa przenosi się między bibliotekami GUI bez przepisywania.

```mermaid
flowchart TB
    subgraph Prezentacja["Prezentacja — pakiet fx (NOWY w Lab 2)"]
        FXML["main-view.fxml<br/>metric-card.fxml<br/>region-details.fxml"]
        CSS["base.css + light.css / dark.css"]
        MC["MainController"]
        RDC["RegionDetailsController"]
        CARD["MetricCard (fx:root)"]
        TM["ThemeManager"]
    end
    subgraph Logika["Logika — pakiet service (Lab 1)"]
        OS["ObservationService"]
        SS["StatisticsService"]
        CC["ChangeCalculator"]
        V["ObservationValidator / Numbers"]
    end
    subgraph Dane["Dane — pakiety repository, io, model (Lab 1)"]
        REPO["MemoryObservationRepository"]
        CSV["GusCsvPackageReader"]
        M["Region · Indicator · Observation · Statistics"]
    end
    FXML --> MC
    FXML --> RDC
    CARD --> MC
    CSS --> TM
    MC --> OS
    MC --> SS
    MC --> CC
    MC --> CSV
    RDC --> SS
    OS --> V
    OS --> REPO
    CSV --> V
```

Zasada: **kontrolery nie zawierają reguł biznesowych**. Walidację roku, zakresu procentów
i duplikatów wykonuje `ObservationService`. Kontroler tylko przechwytuje
`IllegalArgumentException` i pokazuje komunikat w oknie `Alert`.

## 2. Model domenowy (rekordy Javy)

| Rekord | Pola | Rola |
|---|---|---|
| `Region` | `code, name, macroregion` | Słownik województw (np. `PL82 — Podkarpackie`) |
| `Indicator` | `code, name, unit, category` | Słownik wskaźników GUS |
| `Observation` | `id, year, regionCode, indicatorCode, value, included` | Pojedynczy pomiar. `included=false` wyklucza go ze statystyk, ale nie z tabeli |
| `Statistics` | `count, min, max, mean, median, sampleSd, meanAbsDeviation` | Wynik `StatisticsService.calculate(...)` |
| `RegionIndicatorSummary` *(nowy)* | `regionCode, regionName, indicatorCode, indicatorName, unit, count, mean, min, max` | Wiersz tabeli w oknie szczegółów województwa |

Rekordy są **niemutowalne**. Edycja obserwacji tworzy nowy obiekt z tym samym `id`
(`new Observation(old.id(), …, nowaWartość, …)`) i zapisuje go przez serwis.

Uwaga o nazwach: `javafx.scene.layout.Region` koliduje z domenowym `Region`.
Dlatego w `MainController` **nie ma** importu `javafx.scene.layout.*`. Kontenery layoutu
są importowane pojedynczo (`BorderPane`, `TilePane`, `VBox`).

## 3. Pakiet `fx` — klasy JavaFX

| Klasa | Odpowiedzialność |
|---|---|
| `FxApp` | Klasa startowa (`extends Application`). Ładuje `main-view.fxml`, tworzy `ObservationService` i `ThemeManager`, przekazuje je kontrolerowi, ustawia scenę 1080×720 (minimum 480×360). |
| `MainController` | Kontroler okna głównego: menu, formularz, tabela, filtry, karty KPI, wykres, kalkulator, import, responsywność. |
| `MetricCard` | Własny komponent (`extends VBox`) z szablonem `metric-card.fxml` i właściwością JavaFX `title`. |
| `RegionDetailsController` | Kontroler modalnego okna szczegółów województwa. |
| `ThemeManager` | Nakłada arkusze CSS na zarejestrowane sceny i dialogi, zapamiętuje tryb, nasłuchuje motywu systemu. |
| `ThemeMode` | `enum { SYSTEM, LIGHT, DARK }` |

## 4. Kluczowe mechanizmy

### 4.1 FXML + kontroler

FXML opisuje **co** jest na ekranie, a kontroler **jak** to działa:

- `fx:controller="pl.uczelnia.ekopanel.fx.MainController"`: `FXMLLoader` tworzy obiekt kontrolera.
- `fx:id="statusLabel"` w FXML odpowiada polu `@FXML private Label statusLabel;` w kontrolerze.
  Loader wstrzykuje je refleksją.
- `onAction="#onSave"` odpowiada metodzie `@FXML private void onSave()`.
- `@FXML private void initialize()` jest wołana **po** wstrzyknięciu wszystkich pól.
  Wtedy jest jeszcze **przed** `setService(...)`, więc serwisu nie wolno w niej używać.

Kolejność w `FxApp.start()`: `loader.load()` → (`initialize()`) → `getController()` →
`setService(service)` → `setThemeManager(tm)` → `stage.show()`.

### 4.2 Komponent `MetricCard` (wzorzec `fx:root`)

```xml
<fx:root type="javafx.scene.layout.VBox" ... styleClass="metric-card">
    <Label fx:id="titleLabel" .../> <Label fx:id="valueLabel" .../> <Label fx:id="subtitleLabel" .../>
</fx:root>
```

Konstruktor `MetricCard` wywołuje `loader.setRoot(this)` i `loader.setController(this)`.
Obiekt Javy jest więc jednocześnie korzeniem i kontrolerem własnego szablonu. Właściwość
`StringProperty title` z getterem, setterem i `titleProperty()` pozwala pisać w FXML
`<MetricCard title="Mediana (Me)"/>`. Etykieta tytułu jest z nią związana przez `bind(title)`.
Komponent występuje 4 razy w oknie głównym i 3 razy w oknie szczegółów. Każda instancja
ma niezależny stan.

### 4.3 Łańcuch kolekcji: `ObservableList → FilteredList → SortedList`

```mermaid
flowchart LR
    S["ObservationService<br/>findAllObservations()"] -- "masterRows.setAll(...)" --> A["masterRows<br/>ObservableList"]
    A --> B["filtered<br/>FilteredList (predykat: wskaźnik + tekst)"]
    B --> C["sorted<br/>SortedList (komparator z nagłówków tabeli)"]
    C --> T["TableView.setItems(sorted)"]
    B --> K["StatisticsService.calculate(filtered)<br/>→ karty MetricCard"]
```

- `masterRows` to kopia danych z serwisu. Po każdej zmianie (zapis, usunięcie, import,
  edycja w miejscu) jest odświeżana przez `masterRows.setAll(service.findAllObservations())`.
- `filtered.setPredicate(...)` zmienia się przy zmianie listy `filterIndicatorCombo`
  lub pola `filterField`.
- `sorted.comparatorProperty().bind(table.comparatorProperty())`: kliknięcie nagłówka sortuje
  widok, a oryginalna kolejność zostaje w `masterRows`.
- Karty KPI liczą statystyki z **przefiltrowanej** listy. Wiersze z `included=false` są widoczne
  w tabeli, ale `StatisticsService` je pomija.

### 4.4 Fabryki komórek tabeli

- `setCellValueFactory(...)` mówi, **jaką wartość** pokazać w kolumnie, np. nazwę województwa
  z mapy `regionsByCode`.
- `setCellFactory(...)` mówi, **jak ją narysować**: kwota przez `NumberFormat` (pl-PL)
  jako `6 980,00`, kolumna *Analiza* jako `CheckBox`, kolumna *Wartość* jako `TextField`
  podczas edycji.
- Komórki są **recyklingowane** przy przewijaniu, dlatego `updateItem(item, empty)` musi
  zawsze ustawić tekst i grafikę, również przy pustym wierszu.

### 4.5 Formatowanie liczb a parsowanie

Do wyświetlania służy `NumberFormat` dla `pl-PL`. Separatorem tysięcy jest **spacja
nierozdzielająca** (U+00A0 / U+202F). Do pól edycji służy `formatForEdit(...)`, który daje
`6980,00` bez separatora. Dzięki temu `Numbers.parseDecimal(...)` zawsze przyjmie tekst,
który aplikacja sama wpisała. Dodatkowo `Numbers.parseDecimal` usuwa teraz spacje
nierozdzielające (zabezpieczenie przy wklejaniu wartości skopiowanych z tabeli).

### 4.6 Import w tle (`Task`)

```mermaid
sequenceDiagram
    participant U as Użytkownik
    participant FX as Wątek JavaFX
    participant W as Wątek "gus-csv-import"
    U->>FX: Ctrl+O, wybór pliku (FileChooser)
    FX->>W: new Thread(task).start()
    FX->>FX: setOnRunning → pokaż loadingOverlay
    W->>W: call(): readRegions, readIndicators, readObservations
    alt sukces
        W-->>FX: setOnSucceeded
        FX->>FX: service.replaceDataset(...), reloadDictionaries(), updateFilter()
    else wyjątek (np. "Wiersz 77: …")
        W-->>FX: setOnFailed → showError(...)
        Note over FX: dotychczasowe dane pozostają bez zmian
    end
```

Czytanie plików odbywa się poza wątkiem JavaFX, więc okno nie zamarza.
Kontrolki modyfikuje się **tylko** w `setOnSucceeded` / `setOnFailed`, które JavaFX wykonuje
w wątku aplikacji. Wątek jest *daemon*, więc nie blokuje zamknięcia programu.

### 4.7 Drugie okno (`Stage` + `Modality.WINDOW_MODAL`)

`onShowRegionDetails()` ładuje `region-details.fxml` osobnym `FXMLLoader`. Potem pobiera
jego kontroler (`loader.getController()`) i przekazuje dane metodą `setRegionData(...)`.
Okno ma właściciela (`initOwner`) i modalność `WINDOW_MODAL`, więc blokuje tylko okno główne.
Przycisk *Zamknij* ma `cancelButton="true"`, dlatego reaguje też na klawisz Escape.

### 4.8 Motywy CSS (looked-up colors)

- `base.css` zawiera reguły wspólne. Używa tylko nazw kolorów: `-fx-accent`, `-fx-background`,
  `app-muted`, `app-border`.
- `light.css` / `dark.css` definiują wyłącznie **wartości** tych kolorów na `.root`.
- `ThemeManager.applyStylesheets(...)` ustawia `[base.css, light|dark.css]` na każdej
  zarejestrowanej scenie i w każdym dialogu (`styleDialog`). Zmiana motywu nie przebudowuje
  widoku, więc wpisane dane i stan tabeli zostają.
- Tryb zapisuje się w `java.util.prefs.Preferences` (w Windows: rejestr HKCU).
  W trybie `SYSTEM` nasłuchuje `Platform.getPreferences().colorSchemeProperty()`.

### 4.9 Responsywność

Nasłuchiwacz `root.widthProperty()` wywołuje `updateSplitOrientation(width)`:

- `< 760 px` → `SplitPane` w pionie (formularz nad tabelą), podział 0.45;
- `≥ 760 px` → w poziomie (formularz obok tabeli), podział 0.32.

Węzły nie są tworzone od nowa, zmienia się tylko orientacja kontenera. Dlatego zawartość pól
formularza zostaje.

## 5. Mapa skrótów klawiszowych

| Skrót | Akcja |
|---|---|
| Ctrl+O | Importuj pakiet GUS CSV |
| Ctrl+N / Ctrl+S | Nowa obserwacja / Zapisz |
| Ctrl+Q | Zakończ |
| Ctrl+1 / 2 / 3 | Zakładka Dane / Wykres / Kalkulator |
| Ctrl+I | Szczegóły wybranego regionu |
| Alt+P, Alt+W, Alt+M, Alt+O | Menu Plik, Widok, Motyw, Pomoc (mnemoniki `_`) |
| Alt+R, Alt+S, Alt+A | Fokus na pola formularza Rok, Wskaźnik, Wartość (`labelFor`) |
| Alt+W | Mnemonik etykiety *Województwo* (zgodnie z instrukcją), ale ten sam klawisz otwiera menu *Widok*, więc wygrywa menu |
| Enter w formularzu | Zapisz (`defaultButton="true"`) |
| Escape w oknie szczegółów | Zamknij (`cancelButton="true"`) |
