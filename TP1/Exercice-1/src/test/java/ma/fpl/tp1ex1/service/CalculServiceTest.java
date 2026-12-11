package ma.fpl.tp1ex1.service;

import ma.fpl.tp1ex1.entities.Nombres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculServiceTest {

    private final CalculService calculService = new CalculService();

    @ParameterizedTest
    @CsvSource({
            "10, 20, 30.0",
            "5.5, 2.3, 7.8",
            "-5, 3, -2.0",
            "-10, -20, -30.0",
            "0, 0, 0.0"
    })
    void calculerSomme_valeursValides_retourneSommeAttendue(double n1, double n2, double expected) {
        double result = calculService.calculerSomme(new Nombres(n1, n2));
        assertEquals(expected, result, 1e-9);
    }

    @Test
    void calculerSomme_objetNull_leveException() {
        assertThrows(IllegalArgumentException.class, () -> calculService.calculerSomme(null));
    }

    @Test
    void calculerSomme_valeursNonFinies_leveException() {
        assertThrows(IllegalArgumentException.class,
                () -> calculService.calculerSomme(new Nombres(Double.NaN, 20)));
        assertThrows(IllegalArgumentException.class,
                () -> calculService.calculerSomme(new Nombres(Double.POSITIVE_INFINITY, 20)));
        assertThrows(IllegalArgumentException.class,
                () -> calculService.calculerSomme(new Nombres(10, Double.NEGATIVE_INFINITY)));
    }

    @Test
    void calculerSomme_debordementResultatNonFini_leveException() {
        assertThrows(IllegalArgumentException.class,
                () -> calculService.calculerSomme(new Nombres(Double.MAX_VALUE, Double.MAX_VALUE)));
    }
}
