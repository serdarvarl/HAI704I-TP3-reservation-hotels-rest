package fr.umontpellier.hai704i.hotel.domaine;

/** Une réservation : le type du métier. La version sert d'ETag et change à chaque modification. */
public record Reservation(String reference, String offreId, String client, int version) {

    /** Modification : seul le client change, et la version avance. */
    public Reservation avec(String client) {
        return new Reservation(reference, offreId, client, version + 1);
    }
}