# Uruchomienie i testy

## Wymagania

- JDK 27 GA (Project SDK i Maven Runner w IntelliJ ustawione na 27)
- Maven 3.9+ (zależności JavaFX 27 pobierają się automatycznie z Maven Central)
- IntelliJ IDEA 2026.3 (opcjonalnie)

## Budowanie i uruchomienie

Z wiersza poleceń, w katalogu `ekopanel-fx`:

```powershell
mvn clean compile
```

```powershell
mvn javafx:run
```

W IntelliJ IDEA: **File → Open… → `ekopanel-fx/pom.xml` → Open as Project**, potem
**Maven → ekopanel-fx → Plugins → javafx → javafx:run**.

> **Dlaczego nie zielona strzałka?** Projekt nie ma `module-info.java`. Przy zwykłym
> uruchomieniu JVM sprawdza, czy klasa startowa dziedziczy po `Application` i czy moduły JavaFX
> są na *module-path*. Nie są, więc pojawia się „JavaFX runtime components are missing”.
> Wtyczka `javafx-maven-plugin` sama buduje poprawną linię poleceń.

Katalogiem roboczym musi być `ekopanel-fx`, bo tam leży `data/`. Wtedy `FileChooser`
importu otwiera się od razu w `data/`.

## Dane testowe (`data/`)

| Plik | Zawartość | Oczekiwany wynik importu |
|---|---|---|
| `regions.csv` | 5 województw | słownik |
| `indicators.csv` | 3 wskaźniki | słownik |
| `observations.csv` | 75 obserwacji (5 × 3 × lata 2020–2024) | *Wczytano 75 obserwacji (5 regionów, 3 wskaźniki).* |
| `observations-bledne.csv` | błędna liczba w wierszu 77 | błąd *Wiersz 77: Wartość musi być poprawną liczbą dziesiętną.* |
| `observations-duplikat.csv` | powtórzona trójka w wierszu 77 | błąd *Wiersz 77: Duplikat obserwacji 2020 / PL82 / UNEMP_RATE.* |
| `observations-brak-klucza.csv` | nieznany region w wierszu 77 | błąd *Wiersz 77: Nieznany kod regionu: PL99.* |
| `observations-braki.csv` | dodatkowy plik z Lab 1 (puste wartości) | — |

Po każdym nieudanym imporcie w pamięci zostają poprzednie dane.

## Scenariusz końcowy (z instrukcji) — lista kontrolna

- [ ] `clean` + `compile` → BUILD SUCCESS, potem `javafx:run`
- [ ] Ctrl+O → `data/observations.csv` → 75 obserwacji; dla UNEMP_RATE 25 wierszy i
      karty **4,73 %**, **4,30 %**, **1,66 p.p.**
- [ ] Ctrl+O → `data/observations-bledne.csv` → błąd w wierszu 77; nadal 75 obserwacji
- [ ] Ctrl+N, Ctrl+S dla 2025 / PL82 / UNEMP_RATE / 5,80; dwuklik na 5,80 → 5,60 + Enter;
      zakładka Wykres: oś lat do 2025; odznaczyć i zaznaczyć *Analiza*; usunąć rekord 2025
      przyciskiem Usuń
- [ ] Ctrl+I dla PL82 → karta **6,10 %**, w tabeli UNEMP_RATE 5 lat i średnia **7,54**; Escape zamyka
- [ ] Kalkulator 4520,00 → 6980,00: *Przyrost: +2460,00; tempo zmian: +54,42 %; indeks dynamiki: 154,42 %*;
      dla 0,00 błąd *Nie można obliczyć zmiany względnej dla zera.*
- [ ] Zwężenie okna z 820 px do 700 px przełącza `SplitPane` w pion
- [ ] Motyw → Ciemny, Ctrl+Q, ponowne `javafx:run` → start w motywie ciemnym

## Co zostało zweryfikowane automatycznie

Przy implementacji uruchomiono program kontrolny (poza repozytorium). Ładował on prawdziwe
pliki FXML, wywoływał metody kontrolera i porównywał wyniki z wartościami z instrukcji.
Wszystkie poniższe kontrole przeszły:

| Kontrola | Wynik |
|---|---|
| Import `observations.csv` | 75 obserwacji |
| 3 pliki błędne | wyjątek z „Wiersz 77” |
| Karty dla UNEMP_RATE | N = 25 · 4,73 % · 4,30 % · 1,66 p.p. (d = 1,23 p.p.) |
| Karty dla AVG_WAGE | N = 25 · 6 562,80 PLN · 1 298,97 PLN (d = 1 046,91 PLN) |
| „Wszystkie wskaźniki” | „—” + „Wybierz jeden wskaźnik” |
| Wykres po imporcie | 5 serii |
| Kalkulator | `Przyrost: +2460,00; tempo zmian: +54,42 %; indeks dynamiki: 154,42 %` |
| Okno szczegółów PL82 | nagłówek z makroregionem, 6,10 %, 6 980,00 PLN, 5 lat, średnia 7,54 |
| `updateSplitOrientation` | 700 px → VERTICAL, 820 px → HORIZONTAL |
| `mvn javafx:run` | aplikacja startuje bez wyjątków |

Interakcji myszą i klawiaturą (skróty, dwuklik, okna dialogowe) oraz testów HiDPI nie da się
sprawdzić bez człowieka. Trzeba je wykonać ręcznie według listy powyżej i opisać w [lab2.md](lab2.md).

## Typowe problemy

| Objaw | Przyczyna / rozwiązanie |
|---|---|
| `JavaFX runtime components are missing` | Uruchomiono zieloną strzałką. Użyj `javafx:run`. |
| `IllegalStateException: Location is not set` | Ścieżka zasobu bez wiodącego `/` albo plik FXML nie leży w `src/main/resources/fxml`. |
| `LoadException … MainController` | Niezgodność `fx:id` / `onAction="#…"` z polem lub metodą kontrolera (literówka lub brak `@FXML`). |
| Import nie widzi `data/` | Katalog roboczy to nie `ekopanel-fx`. Uruchom Mavena z tego katalogu. |
| Motyw „zapamiętał się” niechcący | Wybór jest w `Preferences` (rejestr HKCU `…\JavaSoft\Prefs\pl\uczelnia\ekopanel\fx`). Wybierz Motyw → Systemowy. |
