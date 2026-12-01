package fr.umontpellier.hai704i.hotel.api.vue;

import jakarta.validation.constraints.NotBlank;

/** Ce que l'agence envoie pour réserver. */
public record DemandeReservation(@NotBlank String offreId, @NotBlank String client) { }