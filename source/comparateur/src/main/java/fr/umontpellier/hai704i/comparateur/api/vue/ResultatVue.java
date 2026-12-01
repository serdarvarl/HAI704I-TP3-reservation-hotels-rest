package fr.umontpellier.hai704i.comparateur.api.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import fr.umontpellier.hai704i.comparateur.domaine.Offre;
import fr.umontpellier.hai704i.comparateur.service.Comparaison.Resultat;

/** Ce que le comparateur publie : les offres classées, et ce qui a échoué avec la cause. */
public record ResultatVue(List<OffreVue> offres, List<Incident> incidents) {

    public record OffreVue(String id, String agence, String hotel, String ville, int etoiles,
                           int lits, BigDecimal prix, LocalDate du, LocalDate au,
                           boolean reservee) {
        public static OffreVue depuis(Offre o) {
            return new OffreVue(o.id(), o.agence(), o.hotel(), o.ville(), o.etoiles(), o.lits(),
                    o.prix(), o.du(), o.au(), o.reservee());
        }
    }

    public record Incident(String source, String nature, String cause) { }

    public static ResultatVue depuis(Resultat r) {
        List<Incident> incidents = new ArrayList<>();
        // Une agence entière en échec, puis les hôtels que les agences ont signalés.
        r.echecs().forEach(e ->
                incidents.add(new Incident(e.agence(), e.nature().name(), e.detail())));
        r.problemes().forEach(p ->
                incidents.add(new Incident(p.source(), p.nature(), p.cause())));
        return new ResultatVue(r.offres().stream().map(OffreVue::depuis).toList(), incidents);
    }
}