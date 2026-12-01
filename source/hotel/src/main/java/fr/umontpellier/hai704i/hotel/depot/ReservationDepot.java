package fr.umontpellier.hai704i.hotel.depot;

import java.util.Optional;

import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** La frontière de persistance des réservations. */
public interface ReservationDepot {

    Optional<Reservation> parReference(String reference);

    Reservation enregistrer(Reservation reservation);

    void supprimer(String reference);
}