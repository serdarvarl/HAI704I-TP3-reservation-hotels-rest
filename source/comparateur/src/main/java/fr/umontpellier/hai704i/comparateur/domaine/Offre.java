package fr.umontpellier.hai704i.comparateur.domaine;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Une offre telle que le comparateur la connaît : l'agence qui la propose est une donnée. */
public record Offre(String id, String agence, String hotel, String ville, int etoiles, int lits,
                    BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) { }