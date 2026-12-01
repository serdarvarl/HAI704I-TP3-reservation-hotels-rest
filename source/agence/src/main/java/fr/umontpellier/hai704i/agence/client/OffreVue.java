package fr.umontpellier.hai704i.agence.client;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Ce que l'agence lit dans une offre rendue par l'hôtel : sa lecture du contrat. */
public record OffreVue(String id, String hotel, String ville, int etoiles, int lits,
                       BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) {
}