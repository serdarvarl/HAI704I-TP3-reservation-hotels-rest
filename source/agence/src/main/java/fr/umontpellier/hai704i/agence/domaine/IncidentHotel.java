package fr.umontpellier.hai704i.agence.domaine;

/**
 * Un incident chez un hôtel, dans le vocabulaire de l'agence.
 * Aucune classe de Spring ici : le métier ignore le transport.
 */
public class IncidentHotel extends RuntimeException {

    public enum Nature { INJOIGNABLE, LENT, EN_PANNE, REFUSE }

    private final String hotel;
    private final Nature nature;
    private final String detail;
    private final Integer statut;

    public IncidentHotel(String hotel, Nature nature, String detail) {
        this(hotel, nature, detail, null);
    }

    /** statut : le code que l'hôtel a répondu, ou null s'il n'a pas répondu. */
    public IncidentHotel(String hotel, Nature nature, String detail, Integer statut) {
        super(hotel + " : " + nature + " : " + detail);
        this.hotel = hotel;
        this.nature = nature;
        this.detail = detail;
        this.statut = statut;
    }

    public String hotel() {
        return hotel;
    }

    public Nature nature() {
        return nature;
    }

    public String detail() {
        return detail;
    }

    public Integer statut() {
        return statut;
    }
}