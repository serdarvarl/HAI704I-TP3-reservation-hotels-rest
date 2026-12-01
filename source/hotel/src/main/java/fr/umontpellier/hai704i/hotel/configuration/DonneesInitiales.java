package fr.umontpellier.hai704i.hotel.configuration;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * Amorçage : quatre offres fictives, pour que l'hôtel soit utilisable dès le
 * premier démarrage. Le nom de l'hôtel vient de la propriété hotel.nom.
 * Si le dépôt contient déjà des offres, on n'y touche pas.
 */
@Configuration
public class DonneesInitiales {

    @Bean
    ApplicationRunner amorcer(OffreDepot depot, @Value("${hotel.nom}") String hotel) {
        return args -> {
            if (!depot.toutes().isEmpty()) {
                System.out.println("Dépôt déjà peuplé : " + depot.toutes().size() + " offre(s).");
                return;
            }
            depot.enregistrer(new Offre("O-1001", hotel, "Montpellier", 3, 2,
                    new BigDecimal("89.00"), LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 15), false));
            depot.enregistrer(new Offre("O-1002", hotel, "Montpellier", 4, 3,
                    new BigDecimal("129.00"), LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 15), false));
            depot.enregistrer(new Offre("O-1003", hotel, "Sete", 2, 2,
                    new BigDecimal("65.00"), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 7), false));
            depot.enregistrer(new Offre("O-1004", hotel, "Sete", 3, 4,
                    new BigDecimal("98.00"), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 7), false));
            System.out.println("Depôt initialisé : " + depot.toutes().size() + " offre(s).");
        };
    }
}