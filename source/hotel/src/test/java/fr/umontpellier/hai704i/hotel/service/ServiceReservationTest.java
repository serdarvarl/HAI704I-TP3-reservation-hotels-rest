package fr.umontpellier.hai704i.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.hotel.depot.memoire.OffreDepotMemoire;
import fr.umontpellier.hai704i.hotel.depot.memoire.ReservationDepotMemoire;
import fr.umontpellier.hai704i.hotel.domaine.Offre;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/**
 * Tests du métier des réservations : ni réseau, ni base, ni Spring.
 * Les dépôts en mémoire suffisent, c'est la raison d'être de l'interface.
 */
class ServiceReservationTest {

    private OffreDepotMemoire offres;
    private ServiceReservation service;

    @BeforeEach
    void preparer() {
        offres = new OffreDepotMemoire();
        offres.enregistrer(new Offre("O-1", "Hotel Test", "Sete", 3, 2,
                new BigDecimal("80.00"), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 7), false));
        service = new ServiceReservation(new ReservationDepotMemoire(), offres);
    }

    @Test
    void creerMarqueLOffreCommeReservee() {
        var creation = service.creer("agence-a", "O-1", "Dupont", "k1");

        assertFalse(creation.rejeu());
        assertEquals(1, creation.reservation().version());
        assertTrue(offres.parId("O-1").orElseThrow().reservee());
    }

    @Test
    void laMemeCleRejoueSansRecreer() {
        var premiere = service.creer("agence-a", "O-1", "Dupont", "k1");
        var seconde = service.creer("agence-a", "O-1", "Dupont", "k1");

        assertTrue(seconde.rejeu());
        assertEquals(premiere.reservation().reference(), seconde.reservation().reference());
    }

    @Test
    void uneOffreDejaReserveeLeveUnConflit() {
        service.creer("agence-a", "O-1", "Dupont", "k1");

        assertThrows(Conflit.class, () -> service.creer("agence-b", "O-1", "Martin", "k2"));
    }

    @Test
    void uneOffreInconnueLeveIntrouvable() {
        assertThrows(Introuvable.class, () -> service.creer("agence-a", "O-999", "Dupont", "k1"));
    }

    @Test
    void annulerLibereLOffreEtSupprimeLaReservation() {
        String reference = service.creer("agence-a", "O-1", "Dupont", "k1").reservation().reference();

        service.annuler(reference);

        assertFalse(offres.parId("O-1").orElseThrow().reservee());
        assertThrows(Introuvable.class, () -> service.parReference(reference));
    }

    @Test
    void remplacerAvecLaBonneVersionFaitAvancerLaVersion() {
        String reference = service.creer("agence-a", "O-1", "Dupont", "k1").reservation().reference();

        Reservation modifiee = service.remplacer(reference, "Martin", "\"1\"");

        assertEquals("Martin", modifiee.client());
        assertEquals(2, modifiee.version());
    }

    @Test
    void remplacerAvecUneVersionPerimeeEstRefuse() {
        String reference = service.creer("agence-a", "O-1", "Dupont", "k1").reservation().reference();
        service.remplacer(reference, "Martin", "\"1\"");

        assertThrows(PreconditionEchouee.class, () -> service.remplacer(reference, "Durand", "\"1\""));
    }

    @Test
    void remplacerSansVersionEstRefuse() {
        String reference = service.creer("agence-a", "O-1", "Dupont", "k1").reservation().reference();

        assertThrows(PreconditionEchouee.class, () -> service.remplacer(reference, "Durand", null));
    }
}
