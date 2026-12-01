package fr.umontpellier.hai704i.hotel.api.vue;

import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** La représentation d'une réservation : la version n'y figure pas, elle voyage dans l'ETag. */
public record ReservationVue(String reference, String offreId, String client, String statut) {

    public static ReservationVue depuis(Reservation r) {
        return new ReservationVue(r.reference(), r.offreId(), r.client(), "CONFIRMEE");
    }
}