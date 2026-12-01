package fr.umontpellier.hai704i.agence.api.vue;

import java.util.List;

import fr.umontpellier.hai704i.agence.domaine.IncidentHotel;
import fr.umontpellier.hai704i.agence.service.RechercheAgence.Resultat;

/** Un résultat partiel : les offres obtenues, et ce qui a échoué avec la cause. */
public record ResultatVue(List<OffreAgenceVue> offres, List<Incident> incidents) {

    public record Incident(String hotel, String nature, String cause) {
        public static Incident depuis(IncidentHotel e) {
            return new Incident(e.hotel(), e.nature().name(), e.detail());
        }
    }

    public static ResultatVue depuis(Resultat r) {
        return new ResultatVue(
                r.offres().stream().map(OffreAgenceVue::depuis).toList(),
                r.incidents().stream().map(Incident::depuis).toList());
    }
}