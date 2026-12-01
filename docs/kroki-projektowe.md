# Kroki projektowe — Zadania 2.1–2.8

Każda sekcja ma ten sam układ: **cel** → **co zostało zrobione** (pliki) →
**dlaczego tak** → **jak sprawdzić**. Projekt odpowiada stanowi *po* wykonaniu
wszystkich zadań. Tymczasowe kroki z instrukcji (np. przycisk testowy `onTestFxml`,
porównanie z `FlowPane`, komunikaty „obsługa zostanie dodana w Zadaniu…”) zostały już
zastąpione wersjami docelowymi.

---

## Zadanie 2.1 — Przygotowanie projektu JavaFX 27

**Cel:** projekt Maven `ekopanel-fx`, który kompiluje się z JavaFX 27 i współdzieli kod z Lab 1.

**Co zrobiono:**
- Do `ekopanel-fx/` skopiowano `src/` z projektu Lab 1 (`ekopanel-swing`).
  Katalog `data/` przeniesiono z `ekopanel-fx/ekopanel-swing/data` na wymagane miejsce
  `ekopanel-fx/data/`.
- `pom.xml`:
  - `artifactId` = `ekopanel-fx`, `maven.compiler.release` = `27`;
  - dodano `org.openjfx:javafx-controls:27` i `org.openjfx:javafx-fxml:27`;
  - w **istniejącej** sekcji `<build><plugins>` dodano `javafx-maven-plugin 0.0.8` z
    `mainClass = pl.uczelnia.ekopanel.fx.FxApp` i opcją `--enable-native-access=javafx.graphics`;
  - zostawiono zależności `flatlaf` i `jSystemThemeDetector`, żeby opcjonalny pakiet `swing`
    z Lab 1 dalej się kompilował (instrukcja na to pozwala).
- Utworzono pakiet `pl.uczelnia.ekopanel.fx` oraz katalogi `src/main/resources/fxml` i `css`.
- **Nie** tworzono `module-info.java`.

**Dlaczego:**
- Bez `module-info.java` aplikacja działa na *classpath*. Wtyczka `javafx-maven-plugin`
  sama dokłada moduły JavaFX na *module-path* przy `javafx:run`. Zielona strzałka w IDE
  tego nie robi i stąd błąd „JavaFX runtime components are missing”.
- Zasoby ładuje się ścieżką z wiodącym `/` (`getResource("/fxml/main-view.fxml")`).
  Ścieżka jest wtedy liczona od korzenia classpath, a nie od pakietu klasy.
  Bez `/` dostaje się `IllegalStateException: Location is not set`.

**Sprawdzenie:** `mvn clean compile` → **BUILD SUCCESS**.

---

## Zadanie 2.2 — Kontenery JavaFX i widok główny `main-view.fxml`

**Cel:** szkielet okna zbudowany w całości w FXML.

**Co zrobiono:**
- `FxApp` (klasa startowa): ładuje FXML, tworzy `ObservationService(new MemoryObservationRepository())`,
  wywołuje `controller.setService(...)`, ustawia scenę 1080×720, tytuł „EkoPanel — GUS BDL” i minimum 480×360.
- `main-view.fxml` ma korzeń `BorderPane`:
  - `<top>`: `MenuBar` + tytuł + `TilePane kpiPane` (4 kafelki, `prefColumns=4`);
  - `<center>`: `StackPane`, w którym są `TabPane` (Dane / Wykres / Kalkulator,
    `tabClosingPolicy=UNAVAILABLE`) i ukryta nakładka `loadingOverlay`
    (`visible=false managed=false`);
  - `<bottom>`: `statusLabel` (pasek statusu).
- W zakładce Dane: `SplitPane dataSplit`. Prawy panel ma pasek filtra w `HBox`:
  `filterIndicatorCombo`, `filterField` (`HBox.hgrow="ALWAYS"`) i `importButton`.

**Dlaczego tak:**
- `BorderPane` naturalnie dzieli okno na górę, środek i dół.
- `TilePane` zamiast `FlowPane`: wszystkie kafelki mają **jednakową szerokość** i przy zwężeniu
  okna zawijają się w równą siatkę. `FlowPane` dawał kafelki różnej szerokości zależnej od tekstu.
- `StackPane` nakłada `loadingOverlay` na zakładki. `managed=false` sprawia, że ukryta
  nakładka nie zajmuje miejsca w układzie.
- `HBox.hgrow="ALWAYS"` pozwala polu wyszukiwania zająć całą wolną szerokość wiersza.

**Sprawdzenie:** okno 1080×720 z nagłówkiem, trzema nieusuwalnymi zakładkami i paskiem statusu.

---

## Zadanie 2.3 — Reużywalny komponent `MetricCard`

**Cel:** jedna klasa komponentu użyta wielokrotnie w FXML.

**Co zrobiono:**
- `metric-card.fxml` z korzeniem `<fx:root type="javafx.scene.layout.VBox">` i trzema etykietami.
- `MetricCard extends VBox`: konstruktor ładuje szablon (`setRoot(this)`, `setController(this)`).
  Ma właściwość `title` (`StringProperty` + getter, setter, `titleProperty()`) i metodę
  `setMetric(value, subtitle)`.
- W `main-view.fxml`: `<?import pl.uczelnia.ekopanel.fx.MetricCard?>` i cztery instancje
  `countCard`, `meanCard`, `medianCard`, `sdCard`.

**Dlaczego tak:** `fx:root` pozwala zrobić z fragmentu FXML pełnoprawną kontrolkę
z atrybutami (`title="…"`). Konwencja getter/setter/`xxxProperty()` sprawia, że `FXMLLoader`
rozpoznaje `title` jako właściwość, którą można ustawić w XML.

**Sprawdzenie:** zmiana `title` jednej karty w FXML zmienia tylko tę kartę.

---

## Zadanie 2.4 — Formularz `GridPane`, `TableView`, `MenuBar`, `ContextMenu`

**Cel:** wszystkie operacje dostępne z menu, skrótów klawiszowych i menu kontekstowego.

**Co zrobiono:**
- **MenuBar** z czterema menu: `_Plik`, `_Widok`, `_Motyw`, `P_omoc`. Ma mnemoniki (Alt+litera)
  i akceleratory `Shortcut+O/N/S/Q/I/DIGIT1..3`. Menu *Motyw* to trzy `RadioMenuItem`
  w jednej `ToggleGroup`, zdefiniowanej w `<fx:define>` i podpiętej przez `$themeGroup`.
- **O programie** (`onAbout`): `Alert` z wersją JDK (`System.getProperty("java.version")`).
- **Formularz** w `ScrollPane` → `GridPane` o dwóch kolumnach (etykiety `hgrow=NEVER`,
  pola `hgrow=ALWAYS`). Pola: rok, województwo, wskaźnik, wartość, „Uwzględnij w analizie”.
  Przyciski: Nowa, Zapisz (`defaultButton`), Usuń, Szczegóły regionu….
- Domyślny wybór **po kodzie**: `PL82` i `UNEMP_RATE` (`stream().filter(...).findFirst()`),
  a nie po indeksie listy.
- **TableView** z 7 kolumnami i `ContextMenu` (Edytuj w formularzu, Szczegóły regionu,
  Pokaż na wykresie, Usuń).

**Dlaczego tak:**
- `Shortcut` oznacza Ctrl w Windows/Linux i Cmd w macOS, więc ten sam FXML działa wszędzie.
- W każdym wierszu `GridPane` pole z `fx:id` stoi **przed** etykietą z `labelFor="$yearField"`.
  Odwołanie `$id` działa tylko do elementów już zdefiniowanych wyżej w pliku.
- Wybór po kodzie jest odporny na zmianę kolejności wierszy w `regions.csv`.

**Sprawdzenie:** Ctrl+2, Ctrl+3, Ctrl+1 przełączają zakładki. Alt+R ustawia kursor w polu Rok.
Prawy klik na tabeli otwiera menu kontekstowe.

---

## Zadanie 2.5 — Łańcuch kolekcji i CRUD

**Cel:** dane w tabeli są filtrowalne, sortowalne i edytowalne, a karty KPI liczą się na bieżąco.

**Co zrobiono (`MainController`):**
1. **Łańcuch** `masterRows → filtered → sorted → table` (opis w [architektura.md §4.3](architektura.md)).
   Fabryki wartości dla 7 kolumn i formatowanie kwot `NumberFormat` pl-PL.
2. **Dodawanie/edycja:** `fillForm(...)` po zaznaczeniu wiersza (zapamiętuje `editedId`).
   `onSave()` buduje `Observation` i woła `service.save(...)`. `onNew()` czyści tryb edycji.
3. **Usuwanie:** `onDelete()` z potwierdzeniem `Alert.CONFIRMATION`.
   Przycisk *Usuń* ma wiązanie `disableProperty().bind(selectedItemProperty().isNull())`.
4. **Filtrowanie i KPI:** `updateFilter()` ustawia predykat (wskaźnik + tekst w kodzie lub nazwie
   województwa). `refreshSummary()` wypełnia karty wynikami `StatisticsService`:
   - średnia $\bar{x} = \frac{1}{n}\sum x_i$, mediana $Me$;
   - odchylenie z próby $s = \sqrt{\frac{1}{n-1}\sum (x_i-\bar{x})^2}$;
   - przeciętne odchylenie $d = \frac{1}{n}\sum |x_i-\bar{x}|$;
   - dla `%` jednostką odchylenia są **punkty procentowe (p.p.)**;
   - przy „Wszystkie wskaźniki” średnia nie ma sensu (mieszanie % i PLN), więc karty pokazują „—”.
5. **Edycja w miejscu:** kolumna *Analiza* to `CheckBox` zapisujący od razu. Kolumna *Wartość*
   to `TextField` (Enter zatwierdza i parsuje, Escape anuluje).

**Dlaczego tak:**
- Walidacja (duplikat, zakres 0–100 %, rok 1990–2035) jest w serwisie z Lab 1.
  Kontroler pokazuje tylko komunikat wyjątku. Te same reguły obowiązują przy imporcie CSV.
- `formatForEdit(...)` daje tekst **bez** separatora tysięcy (`6980,00`), więc wartość
  z tabeli zawsze da się sparsować z powrotem.

**Sprawdzenie (wartości kontrolne):** po imporcie `observations.csv` z filtrem `UNEMP_RATE`
karty pokazują **N = 25; 4,73 %; 4,30 %; 1,66 p.p. (d = 1,23 p.p.)**.
Dla `AVG_WAGE`: **N = 25; 6 562,80 PLN; 6 490,00 PLN; 1 298,97 PLN (d = 1 046,91 PLN)**.
Ponowny zapis 2025/PL82/UNEMP_RATE daje błąd *„Obserwacja dla tego roku, regionu i wskaźnika już istnieje.”*

---

## Zadanie 2.6 — Drugie okno z `region-details.fxml`

**Cel:** wiele widoków FXML i przekazywanie danych między kontrolerami.

**Co zrobiono:**
- Rekord `RegionIndicatorSummary` (wiersz tabeli podsumowania).
- `region-details.fxml`: nagłówek, `TilePane` z 3 kartami `MetricCard` (bezrobocie, płaca
  i inwestycje za 2024 r.), tabela 7 kolumn, przycisk Zamknij (`cancelButton`).
- `RegionDetailsController`: `initialize()` konfiguruje kolumny. `setRegionData(region,
  indicators, observations)` wypełnia nagłówek, karty i tabelę (statystyki per wskaźnik).
- `MainController.onShowRegionDetails()`: region bierze z zaznaczonego wiersza albo, gdy
  nic nie jest zaznaczone, z `regionCombo`. Tworzy nowy `Stage` z `initOwner(...)` i
  `Modality.WINDOW_MODAL`, scena 760×440.

**Dlaczego tak:** dane trafiają do drugiego kontrolera **po** `loader.load()` przez
`loader.getController()`. Okno modalne z właścicielem jest wyśrodkowane nad oknem głównym
i blokuje je do zamknięcia.

**Sprawdzenie:** dla PL82 nagłówek *„PL82 — Podkarpackie (Makroregion: Wschodni)”*.
Po imporcie karty pokazują 6,10 % / 6 980,00 PLN / 7 650,00 PLN, a wiersz UNEMP_RATE:
5 lat, średnia 7,54.

![Okno szczegółów — motyw ciemny](img/details-dark.png)

---

## Zadanie 2.7 — Import w `Task`, wykres `LineChart`, kalkulator

**Co zrobiono:**
1. **Import** (`onImport`): `FileChooser` (filtr `*.csv`, katalog startowy `data/`) i
   `Task<LoadedBatch>` w wątku `gus-csv-import`. Słowniki `regions.csv` / `indicators.csv` są
   czytane z katalogu wybranego pliku. Po sukcesie: `service.replaceDataset(...)`,
   `reloadDictionaries()`, `updateFilter()`, `onNew()`. Po błędzie: okno z komunikatem
   (np. *„Wiersz 77: …”*), a stare dane zostają.
2. **Wykres:** `LineChart<Number, Number>`, po jednej serii na województwo (`TreeMap` daje stałą
   kolejność serii). Wskaźnik wybiera się w `chartIndicatorCombo`, województwa filtruje
   `filterField`. Uwzględniane są tylko rekordy `included`. Zakres osi X dopasowuje się do lat
   w danych. *Pokaż na wykresie* z menu kontekstowego ustawia wskaźnik i region, potem
   przełącza zakładkę.
3. **Kalkulator:** `ChangeCalculator` z Lab 1 liczy:
   - przyrost $\Delta = x_1 - x_0$;
   - tempo zmian $r = \frac{x_1-x_0}{x_0}\cdot 100\%$;
   - indeks dynamiki $i = \frac{x_1}{x_0}\cdot 100\%$.

   Dla $x_0 = 0$ pojawia się błąd *„Nie można obliczyć zmiany względnej dla zera.”*

**Dlaczego tak:** operacje plikowe w wątku JavaFX zamroziłyby okno. `Task` oddziela
pracę w tle (`call()`) od aktualizacji GUI (`setOnSucceeded`/`setOnFailed` w wątku JavaFX).
Walidacja całego pakietu przed podmianą danych („wszystko albo nic”) chroni przed
połowicznym importem.

**Sprawdzenie:** *Wczytano 75 obserwacji (5 regionów, 3 wskaźniki).* Każdy z plików
`observations-bledne.csv`, `-duplikat.csv`, `-brak-klucza.csv` daje błąd w wierszu 77.
Kalkulator dla 4520,00 → 6980,00: *Przyrost: +2460,00; tempo zmian: +54,42 %; indeks dynamiki: 154,42 %*.

![Wykres — 5 województw](img/chart-light.png)

---

## Zadanie 2.8 — Responsywność, CSS i trzy tryby motywu

**Co zrobiono:**
1. `updateSplitOrientation(width)` z nasłuchiwaczem `root.widthProperty()`: poniżej 760 px
   orientacja `VERTICAL` (podział 0.45), od 760 px `HORIZONTAL` (0.32).
2. Arkusze `base.css` (reguły), `light.css` (akcent `#0F766E`) i `dark.css` (akcent `#5EEAD4`)
   oparte na *looked-up colors*.
3. `ThemeMode` + `ThemeManager`: rejestracja scen (okno główne i okno szczegółów), stylizacja
   dialogów `Alert`, zapis wyboru w `Preferences`, reakcja na motyw systemu w trybie *Systemowy*.
4. `MainController.setThemeManager(...)` zaznacza w menu aktualny tryb. `onThemeChange()`
   przełącza motyw.

**Dlaczego tak:** zmiana arkuszy CSS sceny nie odtwarza węzłów, więc formularz, zaznaczenie
i tabela zachowują stan. Rozdzielenie *reguł* (base) od *palety* (light/dark) oznacza, że
nowy motyw wymaga jedynie nowego pliku z kilkoma kolorami.

**Sprawdzenie:** Motyw → Ciemny, potem Ctrl+Q i ponowne uruchomienie: aplikacja startuje
w ciemnym motywie. Raport z testów HiDPI: [lab2.md](lab2.md).

![Okno główne — motyw ciemny](img/main-dark.png)

---

## Drobne usprawnienia ponad instrukcję

| Zmiana | Powód |
|---|---|
| `Numbers.parseDecimal` usuwa też spacje nierozdzielające (U+00A0, U+202F) | Polski `NumberFormat` używa ich jako separatora tysięcy. Wklejenie wartości `6 980,00` skopiowanej z tabeli nie kończy się już błędem. |
| Oś lat wykresu ma własny `StringConverter` | Domyślny format pl-PL wyświetlał lata jako „2 020”. |
| Przyrost w kalkulatorze jest formatowany bez separatora tysięcy | Instrukcja oczekuje dokładnie `+2460,00`. |
| `replaceDataset` w `setOnSucceeded` jest w `try/catch` | Błąd spójności pakietu (np. powtórzony kod regionu) pokazuje okno błędu zamiast wyjątku w wątku JavaFX. |
| `filterIndicatorCombo` korzysta z jednej klasy `AllIndicatorsCell` | Przycisk i lista używały identycznego kodu, który był zduplikowany. |
| W okienku szczegółów pusta komórka tabeli pozostaje pusta | Wcześniej puste wiersze pokazywały „—”. Teraz „—” pojawia się tylko przy braku wartości w istniejącym wierszu. |
