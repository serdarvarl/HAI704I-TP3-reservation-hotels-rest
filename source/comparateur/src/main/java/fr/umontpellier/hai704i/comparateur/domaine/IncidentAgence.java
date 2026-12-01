package fr.umontpellier.hai704i.comparateur.domaine;

/**
 * Un incident chez une agence, dans le vocabulaire du comparateur.
 * Aucune classe de Spring ici : le métier ignore le transport.
 */
public class IncidentAgence extends RuntimeException {

    public enum Nature { INJOIGNABLE, LENT, EN_PANNE, REFUSE }

    private final String agence;
    private final Nature nature;
    private final String detail;
    private final Integer statut;

    public IncidentAgence(String agence, Nature nature, String detail) {
        this(agence, nature, detail, null);
    }

    /** statut : le code que l'agence a répondu, ou null si elle n'a pas répondu. */
    public IncidentAgence(String agence, Nature nature, String detail, Integer statut) {
        super(agence + " : " + nature + " : " + detail);
        this.agence = agence;
        this.nature = nature;
        this.detail = detail;
        this.statut = statut;
    }

    public String agence() {
        return agence;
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