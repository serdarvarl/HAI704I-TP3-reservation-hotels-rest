package fr.umontpellier.hai704i.hotel.depot.memoire;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * Réalisation en mémoire : un échafaudage pour régler le comportement HTTP
 * sans base de données. Activation : --spring.profiles.active=memoire
 */
@Repository
@Profile("memoire")
public class OffreDepotMemoire implements OffreDepot {

    private final Map<String, Offre> offres = new ConcurrentHashMap<>();

    @Override
    public List<Offre> toutes() {
        List<Offre> resultat = new ArrayList<>(offres.values());
        resultat.sort(Comparator.comparing(Offre::id));
        return resultat;
    }

    @Override
    public Optional<Offre> parId(String id) {
        return Optional.ofNullable(offres.get(id));
    }

    @Override
    public Offre enregistrer(Offre offre) {
        offres.put(offre.id(), offre);
        return offre;
    }
}