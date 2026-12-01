# EkoPanel FX — dokumentacja projektu (Lab 2)

EkoPanel to desktopowy pulpit analizy danych z **Banku Danych Lokalnych GUS** (BDL).
Prezentuje trzy wskaźniki dla pięciu województw w latach 2020–2024:

| Kod | Wskaźnik | Jednostka |
|---|---|---|
| `UNEMP_RATE` | Stopa bezrobocia rejestrowanego | % |
| `AVG_WAGE` | Przeciętne miesięczne wynagrodzenie brutto | PLN |
| `INV_PER_CAPITA` | Nakłady inwestycyjne na 1 mieszkańca | PLN |

W Lab 1 aplikacja miała interfejs w Swingu. W Lab 2 ten sam model danych, serwisy
i czytnik CSV dostały nowy interfejs: **JavaFX 27 + FXML + CSS**.

![Okno główne — motyw jasny](img/main-light.png)

## Spis dokumentów

| Plik | Zawartość |
|---|---|
| [architektura.md](architektura.md) | Warstwy aplikacji, pakiety, klasy, przepływ danych, kluczowe wzorce JavaFX |
| [kroki-projektowe.md](kroki-projektowe.md) | Zadania 2.1–2.8 krok po kroku: co zrobiono, dlaczego i jak to sprawdzić |
| [uruchomienie-i-testy.md](uruchomienie-i-testy.md) | Jak zbudować i uruchomić projekt, scenariusz testów ręcznych, wartości kontrolne |
| [lab2.md](lab2.md) | Wymagany raport responsywności, motywów i skalowania HiDPI (do uzupełnienia po własnych próbach) |
| `img/` | Zrzuty ekranu aplikacji (motyw jasny i ciemny, wykres, okno szczegółów) |

## Szybki start

```powershell
cd ekopanel-fx
mvn clean compile
mvn javafx:run
```

W IntelliJ IDEA: panel **Maven → ekopanel-fx → Plugins → javafx → javafx:run**.
Nie uruchamiaj zielonej strzałki przy `main()`. Bez wtyczki zobaczysz błąd
*„JavaFX runtime components are missing”* (szczegóły w [uruchomienie-i-testy.md](uruchomienie-i-testy.md)).

Po starcie wybierz **Plik → Importuj pakiet GUS CSV… (Ctrl+O)** i wskaż `data/observations.csv`.
Zostanie wczytanych 75 obserwacji.

## Funkcje w skrócie

- **Tabela obserwacji** z filtrowaniem po wskaźniku i województwie, sortowaniem po kliknięciu nagłówka
  i edycją w miejscu (kolumny *Wartość* i *Analiza*).
- **Formularz CRUD**: dodawanie, edycja i usuwanie (z potwierdzeniem). Walidacja odbywa się w serwisie
  z Lab 1, np. odrzucenie duplikatu „rok + region + wskaźnik”.
- **Cztery karty KPI** (`MetricCard`): liczba obserwacji, średnia, mediana, odchylenie standardowe *s*
  i przeciętne odchylenie *d*. Obliczenia są na `BigDecimal`.
- **Wykres liniowy** dla wybranego wskaźnika: jedna seria na każde województwo.
- **Kalkulator dynamiki**: przyrost, tempo zmian, indeks dynamiki.
- **Okno szczegółów województwa**: modalne, ładowane z osobnego FXML.
- **Import CSV w tle** (`Task`) z nakładką „Przetwarzanie danych GUS…”. Błędny plik nie psuje
  danych już wczytanych.
- **Responsywny układ**: poniżej 760 px szerokości formularz przechodzi nad tabelę.
- **Motywy**: Systemowy / Jasny / Ciemny. Wybór jest zapamiętywany w `Preferences`, a tryb
  systemowy reaguje na zmianę motywu Windows w trakcie działania.

## Struktura katalogów

```
ekopanel-fx/
├── pom.xml                      ← JavaFX 27 + javafx-maven-plugin (mainClass = FxApp)
├── data/                        ← pakiet CSV GUS BDL (słowniki, 75 obserwacji, pliki z błędami)
├── docs/                        ← ta dokumentacja
└── src/main/
    ├── java/pl/uczelnia/ekopanel/
    │   ├── fx/                  ← NOWE: FxApp, MainController, MetricCard,
    │   │                           RegionDetailsController, ThemeManager, ThemeMode
    │   ├── io/                  ← GusCsvPackageReader (Lab 1)
    │   ├── model/               ← Region, Indicator, Observation, Statistics (Lab 1)
    │   │                           + NOWY RegionIndicatorSummary
    │   ├── repository/          ← ObservationRepository, MemoryObservationRepository (Lab 1)
    │   ├── service/             ← ObservationService, StatisticsService, ChangeCalculator,
    │   │                           Numbers, ObservationValidator (Lab 1)
    │   └── swing/               ← stary interfejs Swing z Lab 1 (zachowany opcjonalnie)
    └── resources/
        ├── fxml/                ← main-view.fxml, metric-card.fxml, region-details.fxml
        └── css/                 ← base.css, light.css, dark.css
```
