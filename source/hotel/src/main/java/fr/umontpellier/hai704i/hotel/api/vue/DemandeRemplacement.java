package fr.umontpellier.hai704i.hotel.api.vue;

import jakarta.validation.constraints.NotBlank;

/** Ce que l'agence envoie pour remplacer une réservation (PUT) : le client est obligatoire. */
public record DemandeRemplacement(@NotBlank String client) { }