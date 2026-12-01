package fr.umontpellier.hai704i.hotel.domaine;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Une offre : une chambre proposée par l'hôtel.
 * C'est le type du métier : il ne circule pas sur le réseau.
 */
public record Offre(String id,
                    String hotel,
                    String ville,
                    int etoiles,
                    int lits,
                    BigDecimal prix,
                    LocalDate du,
                    LocalDate au,
                    boolean reservee) {
}