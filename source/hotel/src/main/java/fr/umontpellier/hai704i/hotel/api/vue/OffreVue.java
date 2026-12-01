package fr.umontpellier.hai704i.hotel.api.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * La représentation d'une offre : ce qui circule sur le réseau.
 * Elle ajoute un lien vers la photo de la chambre.
 */
public record OffreVue(String id,
                       String hotel,
                       String ville,
                       int etoiles,
                       int lits,
                       BigDecimal prix,
                       LocalDate du,
                       LocalDate au,
                       boolean reservee,
                       String photo) {

    public static OffreVue depuis(Offre o, String base) {
        return new OffreVue(o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(),
                o.prix(), o.du(), o.au(), o.reservee(),
                base + "/api/v1/offres/" + o.id() + "/photo");
    }
}