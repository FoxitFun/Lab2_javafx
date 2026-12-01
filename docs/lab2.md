# Lab 2 — Raport responsywności, motywów i skalowania HiDPI (JavaFX 27)

> **Do uzupełnienia przez autora.** Wiersz 100% to wzór z instrukcji. Wiersze 150% i 200%
> oraz sekcję prób trwałości motywu wypełnij **na podstawie własnych prób** na swoim
> komputerze. Te testy wymagają ręcznej obserwacji okna, więc nie zostały wypełnione automatycznie.

- **Środowisko:** JDK 27 GA, JavaFX 27, system Windows 10 Pro (19045), rozdzielczość ekranu: ...
- **Sposób uzyskania skali:** skala systemowa Windows / skala wymuszona JVM (`-Dglass.win.uiScale=...`)

## Macierz 12 prób GUI (w trybie Motyw → Systemowy)

| Skala | Jasny, wąskie (700 px) | Jasny, szerokie (1080 px) | Ciemny, wąskie (700 px) | Ciemny, szerokie (1080 px) |
|---|---|---|---|---|
| 100% | OK — formularz nad tabelą (`VERTICAL`), karty MetricCard zawinięte, kwoty czytelne | OK — formularz obok tabeli (`HORIZONTAL`), 4 karty w 1 rzędzie, osie wykresu czytelne | OK — kontrast tekstu i kart `#5EEAD4` poprawny, ScrollPane dostępny | OK — pełna tabela, dialog szczegółów PL82 i Alert w ciemnym motywie |
| 150% | ... | ... | ... | ... |
| 200% | ... | ... | ... | ... |

## Próby trwałości motywu i reakcji na system
- Zmiana motywu podczas edycji formularza (zachowanie wpisanej wartości `7,25`): ...
- Odtworzenie wybranego motywu `Ciemny` po restarcie aplikacji: ...
- Reakcja w locie w trybie `Systemowy` vs blokada nadpisania w trybie ręcznym: ...

## Jak wymusić skalę bez zmiany ustawień Windows

Tymczasowo dopisz w `pom.xml`, w `<options>` wtyczki `javafx-maven-plugin`:

```xml
<option>-Dglass.win.uiScale=150%</option>
```

Potem powtórz próby z `200%`. **Po zakończeniu prób usuń tę opcję**, zostawiając
`--enable-native-access=javafx.graphics`.

## Zrzuty ekranu (skala 100%)

| Motyw jasny | Motyw ciemny |
|---|---|
| ![](img/main-light.png) | ![](img/main-dark.png) |
| ![](img/details-light.png) | ![](img/details-dark.png) |
