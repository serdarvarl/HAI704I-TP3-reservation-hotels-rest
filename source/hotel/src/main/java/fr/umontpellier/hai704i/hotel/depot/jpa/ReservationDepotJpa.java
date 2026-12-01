package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Réalisation JPA/H2 du dépôt des réservations (active hors profil « memoire »). */
@Repository
@Profile("!memoire")
public class ReservationDepotJpa implements ReservationDepot {

    private final ReservationJpa jpa;

    ReservationDepotJpa(ReservationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Reservation> parReference(String reference) {
        return jpa.findById(reference).map(ReservationEntite::versDomaine);
    }

    @Override
    public Reservation enregistrer(Reservation reservation) {
        jpa.save(new ReservationEntite(reservation));
        return reservation;
    }

    @Override
    public void supprimer(String reference) {
        jpa.deleteById(reference);
    }
}
