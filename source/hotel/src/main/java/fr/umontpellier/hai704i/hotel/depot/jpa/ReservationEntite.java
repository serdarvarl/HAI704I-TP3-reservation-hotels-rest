package fr.umontpellier.hai704i.hotel.depot.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** L'entité de persistance d'une réservation (invisible hors de ce paquetage). */
@Entity
@Table(name = "reservation")
public class ReservationEntite {

    @Id
    private String reference;
    private String offreId;
    private String client;
    private int version;

    /** Exigé par JPA. */
    protected ReservationEntite() {
    }

    public ReservationEntite(Reservation r) {
        this.reference = r.reference();
        this.offreId = r.offreId();
        this.client = r.client();
        this.version = r.version();
    }

    public Reservation versDomaine() {
        return new Reservation(reference, offreId, client, version);
    }
}
