package ma.est.hotelservices.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ma.est.hotelservices.modele.Chambre;
import ma.est.hotelservices.modele.Demande;
import ma.est.hotelservices.modele.Reservation;

import org.junit.jupiter.api.Test;

class HotelServicesSystemTest {

    @Test
    void parcoursCompletClientEtReception() {
        DisponibiliteService dispo = new DisponibiliteService();
        NotificationService notif = new NotificationService();
        RechercheService recherche = new RechercheService();
        ReservationService reservationService =
                new ReservationService(dispo, notif);
        List<Chambre> catalogue = List.of(
                new Chambre("CH101", 2), new Chambre("CH102", 4));
        Demande sejour = new Demande(
                LocalDate.of(2027, 8, 10), LocalDate.of(2027, 8, 15), 2);

        // 1. Recherche initiale
        List<Chambre> dispoAvant = recherche.rechercher(
                catalogue, sejour, reservationService.getReservations(), dispo);
        // 2. Réservation par C01 sur CH101
        Reservation r1 = reservationService.reserver(
                dispoAvant.get(0), sejour, "C01");
        // 3. Tentative concurrente de C02 sur CH101 -> refusée
        Reservation r2 = reservationService.reserver(
                catalogue.get(0), sejour, "C02");
        // 4. Annulation par la réception
        boolean annulee = reservationService.annuler(r1.getId(), "REC01", true);
        // 5. Nouvelle recherche après annulation
        List<Chambre> dispoApres = recherche.rechercher(
                catalogue, sejour, reservationService.getReservations(), dispo);

        assertAll(
                () -> assertEquals(2, dispoAvant.size()),
                () -> assertNotNull(r1),
                () -> assertNull(r2),
                () -> assertTrue(annulee),
                () -> assertEquals(2, dispoApres.size()),
                () -> assertEquals(2, notif.getNotifications().size())
        );
    }

    @Test
    void parcoursClientAvecErreursMetier_puisReservationAlternative() {
        DisponibiliteService dispo = new DisponibiliteService();
        NotificationService notif = new NotificationService();
        RechercheService recherche = new RechercheService();
        ReservationService reservationService =
                new ReservationService(dispo, notif);
        Chambre ch101 = new Chambre("CH101", 2);
        Chambre ch102 = new Chambre("CH102", 4);
        List<Chambre> catalogue = List.of(ch101, ch102);

        Demande invalide = new Demande(
                LocalDate.of(2027, 9, 15), LocalDate.of(2027, 9, 10), 4);
        Demande corrigee = new Demande(
                LocalDate.of(2027, 9, 10), LocalDate.of(2027, 9, 14), 4);

        List<Chambre> recherche1 = recherche.rechercher(
                catalogue, invalide, reservationService.getReservations(), dispo);
        List<Chambre> recherche2 = recherche.rechercher(
                catalogue, corrigee, reservationService.getReservations(), dispo);
        Reservation surCh101 = reservationService.reserver(ch101, corrigee, "C03");
        Reservation surCh102 = reservationService.reserver(ch102, corrigee, "C03");

        assertAll(
                () -> assertEquals(0, recherche1.size()),
                () -> assertEquals(1, recherche2.size()),
                () -> assertEquals("CH102", recherche2.get(0).getNumero()),
                () -> assertNull(surCh101),
                () -> assertNotNull(surCh102),
                () -> assertEquals(1, notif.getNotifications().size())
        );
    }

    @Test
    void performanceRechercheCatalogueVolumineux_moinsDe100ms() {
        DisponibiliteService dispo = new DisponibiliteService();
        NotificationService notif = new NotificationService();
        RechercheService recherche = new RechercheService();
        ReservationService reservationService =
                new ReservationService(dispo, notif);

        List<Chambre> catalogue = new ArrayList<>();
        for (int i = 1; i <= 500; i++) {
            catalogue.add(new Chambre(String.format("CH%03d", i), 2));
        }
        Demande periode = new Demande(
                LocalDate.of(2027, 10, 1), LocalDate.of(2027, 10, 5), 2);
        for (int i = 0; i < 200; i++) {
            reservationService.reserver(catalogue.get(i), periode, "C01");
        }
        assertEquals(200, reservationService.getReservations().size());

        List<Chambre> resultat = assertTimeout(Duration.ofMillis(100), () -> {
            return recherche.rechercher(
                    catalogue, periode, reservationService.getReservations(), dispo);
        });

        assertEquals(300, resultat.size());
        assertEquals("CH201", resultat.get(0).getNumero());
    }
}