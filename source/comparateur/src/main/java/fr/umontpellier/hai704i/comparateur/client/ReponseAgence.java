package fr.umontpellier.hai704i.comparateur.client;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Ce que l'agence rend : ses offres, et les incidents qu'elle a rencontrés chez ses hôtels. */
public record ReponseAgence(List<OffreAgenceVue> offres, List<Incident> incidents) {

    public record OffreAgenceVue(String id, String hotel, String ville, int etoiles, int lits,
                                 BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) { }

    public record Incident(String hotel, String nature, String cause) { }
}