package ma.est.hotelservices.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import ma.est.hotelservices.modele.Chambre;
import ma.est.hotelservices.modele.Demande;
import ma.est.hotelservices.modele.Reservation;
import ma.est.hotelservices.modele.StatutReservation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationIntegrationTest {

    private DisponibiliteService dispo;
    private NotificationService notif;
    private ReservationService reservationService;

    @BeforeEach
    void prepare() {
        dispo = new DisponibiliteService();
        notif = new NotificationService();
        reservationService = new ReservationService(dispo, notif);
    }

    @Test
    void conflitEntreDeuxClients_bloqueLaSecondeReservation() {
        Chambre ch101 = new Chambre("CH101", 2);
        Demande demandeC01 = new Demande(
                LocalDate.of(2027, 7, 10), LocalDate.of(2027, 7, 15), 2);
        Demande demandeC02 = new Demande(
                LocalDate.of(2027, 7, 12), LocalDate.of(2027, 7, 14), 2);

        Reservation r1 = reservationService.reserver(ch101, demandeC01, "C01");
        Reservation r2 = reservationService.reserver(ch101, demandeC02, "C02");

        assertNotNull(r1);
        assertNull(r2);
        assertEquals(1, reservationService.getReservations().size());
        assertEquals(1, notif.getNotifications().size());
    }

    @Test
    void annulationLibereLaChambre_pourUnAutreClient() {
        Chambre ch101 = new Chambre("CH101", 2);
        Demande demandeC01 = new Demande(
                LocalDate.of(2027, 7, 10), LocalDate.of(2027, 7, 15), 2);
        Demande demandeC02 = new Demande(
                LocalDate.of(2027, 7, 12), LocalDate.of(2027, 7, 14), 2);

        Reservation r1 = reservationService.reserver(ch101, demandeC01, "C01");
        Reservation refus = reservationService.reserver(ch101, demandeC02, "C02");
        assertNull(refus);
        assertTrue(reservationService.annuler(r1.getId(), "C01", false));

        Reservation r2 = reservationService.reserver(ch101, demandeC02, "C02");

        List<Reservation> actives = reservationService.getReservations().stream()
                .filter(r -> r.getStatut() == StatutReservation.CONFIRMEE)
                .toList();

        assertAll(
                () -> assertNotNull(r2),
                () -> assertEquals(1, actives.size()),
                () -> assertSame(r2, actives.get(0)),
                () -> assertEquals(3, notif.getNotifications().size())
        );
    }

    @Test
    void consultationClient_filtreUniquementSesReservations() {
        Chambre ch101 = new Chambre("CH101", 2);
        Chambre ch102 = new Chambre("CH102", 2);

        Reservation c01a = reservationService.reserver(ch101,
                new Demande(LocalDate.of(2027, 9, 1), LocalDate.of(2027, 9, 5), 2),
                "C01");
        Reservation c01b = reservationService.reserver(ch101,
                new Demande(LocalDate.of(2027, 9, 10), LocalDate.of(2027, 9, 15), 2),
                "C01");
        Reservation c02a = reservationService.reserver(ch102,
                new Demande(LocalDate.of(2027, 9, 1), LocalDate.of(2027, 9, 5), 2),
                "C02");

        List<Reservation> toutes = reservationService.getReservations();
        List<Reservation> deC01 = toutes.stream()
                .filter(r -> r.appartientA("C01")).toList();
        List<Reservation> deC02 = toutes.stream()
                .filter(r -> r.appartientA("C02")).toList();

        assertAll(
                () -> assertEquals(2, deC01.size()),
                () -> assertTrue(deC01.contains(c01a) && deC01.contains(c01b)),
                () -> assertEquals(1, deC02.size()),
                () -> assertSame(c02a, deC02.get(0)),
                () -> assertEquals(3, toutes.size()),
                // cloisonnement via consulter()
                () -> assertNull(reservationService.consulter(
                        c02a.getId(), "C01", false)),
                () -> assertSame(c02a, reservationService.consulter(
                        c02a.getId(), "REC01", true))
        );
    }
}