package fr.umontpellier.hai704i.hotel.depot;

import java.util.List;
import java.util.Optional;

import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * La frontière de persistance : ce que le métier voit du stockage.
 * Pour l'instant une seule réalisation, en mémoire ; une réalisation JPA/H2
 * viendra à l'étape A8 sans rien changer ailleurs.
 */
public interface OffreDepot {

    List<Offre> toutes();

    Optional<Offre> parId(String id);

    Offre enregistrer(Offre offre);
}