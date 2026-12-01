package pl.uczelnia.ekopanel.model;

import java.math.BigDecimal;

/** Wiersz tabeli podsumowującej jeden wskaźnik GUS w jednym województwie (okno szczegółów). */
public record RegionIndicatorSummary(
        String regionCode, String regionName,
        String indicatorCode, String indicatorName, String unit,
        long count, BigDecimal mean, BigDecimal min, BigDecimal max) {}
