package pl.uczelnia.ekopanel.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Numbers {
    public static BigDecimal parseDecimal(String text){
        try {
            // Usuwamy spacje zwykłe i nierozdzielające ( ,  ), którymi
            // polski NumberFormat oddziela tysiące, np. "6 980,00" -> "6980.00".
            String cleaned = text.strip().replace(" ", "").replace(" ", "")
                    .replace(" ", "").replace(",", ".");
            return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(
                    "Wartość musi być poprawną liczbą dziesiętną."
            );
        }
    }
}
