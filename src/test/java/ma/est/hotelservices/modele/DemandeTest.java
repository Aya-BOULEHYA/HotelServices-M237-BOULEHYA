package ma.est.hotelservices.modele;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class DemandeTest {

    @Test
    void datesValidesAvecDatesCorrectes() {
        Demande demande = new Demande(
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 12),
                2);

        assertTrue(demande.datesValides());
    }

    @Test
    void arriveeNulleDoitRendreLesDatesInvalides() {
        Demande demande = new Demande(null, LocalDate.of(2027, 6, 10), 2);

        assertFalse(demande.datesValides());
    }

    @Test
    void departNulDoitRendreLesDatesInvalides() {
        Demande demande = new Demande(LocalDate.of(2027, 6, 8), null, 2);

        assertFalse(demande.datesValides());
    }

    @Test
    void datesIdentiquesDoiventEtreInvalides() {
        Demande demande = new Demande(
                LocalDate.of(2027, 6, 10),
                LocalDate.of(2027, 6, 10),
                2);

        assertFalse(demande.datesValides());
    }

    @Test
    void datesInverseesDoiventEtreInvalides() {
        Demande demande = new Demande(
                LocalDate.of(2027, 6, 12),
                LocalDate.of(2027, 6, 10),
                2);

        assertFalse(demande.datesValides());
    }
}