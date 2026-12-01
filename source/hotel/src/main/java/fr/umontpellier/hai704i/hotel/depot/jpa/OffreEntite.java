package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * L'entité de persistance d'une offre : elle reste dans ce paquetage,
 * ni le métier, ni les contrôleurs, ni les représentations ne la voient.
 */
@Entity
@Table(name = "offre")
public class OffreEntite {

    @Id
    private String id;
    private String hotel;
    private String ville;
    private int etoiles;
    private int lits;
    private BigDecimal prix;
    @Column(name = "date_arrivee")
    private LocalDate du;
    @Column(name = "date_depart")
    private LocalDate au;
    private boolean reservee;

    /** Exigé par JPA. */
    protected OffreEntite() {
    }

    public OffreEntite(Offre o) {
        this.id = o.id();
        this.hotel = o.hotel();
        this.ville = o.ville();
        this.etoiles = o.etoiles();
        this.lits = o.lits();
        this.prix = o.prix();
        this.du = o.du();
        this.au = o.au();
        this.reservee = o.reservee();
    }

    public Offre versDomaine() {
        return new Offre(id, hotel, ville, etoiles, lits, prix, du, au, reservee);
    }
}
