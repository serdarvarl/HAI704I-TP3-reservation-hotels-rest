package fr.umontpellier.hai704i.hotel.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * Les règles métier. Aucune annotation web ici : ce service ignore
 * qu'il existe un protocole HTTP.
 */
@Service
public class ServiceOffre {

    private final OffreDepot depot;
    private final boolean panne;
    private final long latenceMs;

    ServiceOffre(OffreDepot depot,
                 @Value("${hotel.panne:false}") boolean panne,
                 @Value("${hotel.latence-ms:0}") long latenceMs) {
        this.depot = depot;
        this.panne = panne;
        this.latenceMs = latenceMs;
    }

    /**
     * Recherche : chaque filtre absent (null) ne filtre rien.
     * Une offre convient si son séjour couvre les dates demandées
     * et si elle a assez de lits.
     */
    public List<Offre> lister(String ville, LocalDate du, LocalDate au, Integer personnes) {
        if (latenceMs > 0) {
            // Lenteur simulée pour les essais de l'agence (hotel.latence-ms=5000).
            try {
                Thread.sleep(latenceMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (panne) {
            // Panne simulée pour les essais de l'agence (hotel.panne=true).
            throw new IllegalStateException("panne simulée de l'hôtel");
        }
        if (du != null && au != null && au.isBefore(du)) {
            throw new Inacceptable("la date de départ " + au
                    + " précède la date d'arrivée " + du);
        }
        return depot.toutes().stream()
                .filter(o -> ville == null || o.ville().equalsIgnoreCase(ville))
                .filter(o -> du == null || !o.du().isAfter(du))
                .filter(o -> au == null || !o.au().isBefore(au))
                .filter(o -> personnes == null || o.lits() >= personnes)
                .toList();
    }

    public Offre parId(String id) {
        return depot.parId(id)
                .orElseThrow(() -> new Introuvable("aucune offre d'identifiant " + id));
    }

    /** La photo de la chambre : les octets du JPEG. Introuvable si l'offre n'existe pas. */
    public byte[] photo(String id) {
        parId(id);
        try {
            return new ClassPathResource("photos/chambre.jpg").getContentAsByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}