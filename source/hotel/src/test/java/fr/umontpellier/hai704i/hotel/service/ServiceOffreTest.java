package fr.umontpellier.hai704i.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.hotel.depot.memoire.OffreDepotMemoire;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Tests du métier des offres : ni réseau, ni base, ni Spring. */
class ServiceOffreTest {

    private ServiceOffre service;

    @BeforeEach
    void preparer() {
        OffreDepotMemoire depot = new OffreDepotMemoire();
        depot.enregistrer(new Offre("O-1", "Hotel Test", "Montpellier", 3, 2,
                new BigDecimal("89.00"), LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 15), false));
        depot.enregistrer(new Offre("O-2", "Hotel Test", "Sete", 2, 4,
                new BigDecimal("65.00"), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 7), false));
        service = new ServiceOffre(depot, false, 0);
    }

    @Test
    void sansFiltreToutesLesOffresSontRendues() {
        assertEquals(2, service.lister(null, null, null, null).size());
    }

    @Test
    void lesFiltresSeCombinent() {
        var resultat = service.lister("sete", null, null, 3);

        assertEquals(1, resultat.size());
        assertEquals("O-2", resultat.get(0).id());
    }

    @Test
    void uneDateDeDepartAvantLArriveeEstInacceptable() {
        assertThrows(Inacceptable.class, () -> service.lister(null,
                LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 10), null));
    }

    @Test
    void uneOffreInconnueLeveIntrouvable() {
        assertThrows(Introuvable.class, () -> service.parId("O-999"));
    }
}
