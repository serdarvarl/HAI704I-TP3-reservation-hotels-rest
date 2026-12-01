package fr.umontpellier.hai704i.agence.api.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

import fr.umontpellier.hai704i.agence.domaine.Offre;

/** L'offre telle que l'agence la publie : le prix est celui de l'agence, jamais celui de l'hôtel. */
public record OffreAgenceVue(String id, String hotel, String ville, int etoiles, int lits,
                             BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) {

    public static OffreAgenceVue depuis(Offre o) {
        return new OffreAgenceVue(o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(),
                o.prix(), o.du(), o.au(), o.reservee());
    }
}