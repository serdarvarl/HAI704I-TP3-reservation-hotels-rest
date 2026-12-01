package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * Deuxième réalisation de l'interface : JPA/H2. Active par défaut ;
 * le profil « memoire » la remplace par la réalisation en mémoire.
 */
@Repository
@Profile("!memoire")
public class OffreDepotJpa implements OffreDepot {

    private final OffreJpa jpa;

    OffreDepotJpa(OffreJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Offre> toutes() {
        return jpa.findAll(Sort.by("id")).stream().map(OffreEntite::versDomaine).toList();
    }

    @Override
    public Optional<Offre> parId(String id) {
        return jpa.findById(id).map(OffreEntite::versDomaine);
    }

    @Override
    public Offre enregistrer(Offre offre) {
        jpa.save(new OffreEntite(offre));
        return offre;
    }
}
