package fr.umontpellier.hai704i.agence.domaine;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Une offre telle que l'agence la connaît : ce que le métier de l'agence manipule. */
public record Offre(String id, String hotel, String ville, int etoiles, int lits,
                    BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) { }