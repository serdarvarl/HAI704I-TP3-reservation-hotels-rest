package fr.umontpellier.hai704i.agence.client;

/** Ce que l'hôtel rend après une réservation. */
public record ReservationHotelVue(String reference, String offreId, String client, String statut) { }