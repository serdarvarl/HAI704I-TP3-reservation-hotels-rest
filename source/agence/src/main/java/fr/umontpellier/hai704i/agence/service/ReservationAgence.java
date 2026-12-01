package fr.umontpellier.hai704i.agence.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.agence.client.ClientHotel;
import fr.umontpellier.hai704i.agence.client.ClientHotel.Creation;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel.Nature;

/**
 * Réserve et retrouve chez le bon hôtel : l'identifiant publié par l'agence
 * commence par le nom de l'hôtel. La clé d'idempotence reçue est transmise telle quelle.
 */
@Service
public class ReservationAgence {

    private final List<ClientHotel> hotels;
    private final String autorisation;

    ReservationAgence(List<ClientHotel> hotels,
                      @Value("${agence.nom}") String nom,
                      @Value("${agence.secret}") String secret) {
        this.hotels = hotels;
        this.autorisation = "Basic " + Base64.getEncoder()
                .encodeToString((nom + ":" + secret).getBytes(StandardCharsets.UTF_8));
    }

    public record Reservee(String reference, String offreId, String client, String statut,
                           boolean rejeu) { }

    private ClientHotel hotelDe(String nomHotel) {
        return hotels.stream()
                .filter(h -> h.cle().equals(nomHotel))
                .findFirst()
                .orElseThrow(() -> new IncidentHotel(nomHotel, Nature.REFUSE,
                        "hôtel inconnu : " + nomHotel, 404));
    }

    public Reservee reserver(String offrePubliee, String client, String cle) {
        int separateur = offrePubliee.indexOf(':');
        String nomHotel = separateur < 0 ? offrePubliee : offrePubliee.substring(0, separateur);
        String offreHotel = separateur < 0 ? "" : offrePubliee.substring(separateur + 1);

        ClientHotel hotel = hotelDe(nomHotel);
        Creation creation = hotel.reserver(offreHotel, client, cle, autorisation);
        var r = creation.reservation();
        return new Reservee(hotel.cle() + ":" + r.reference(), offrePubliee, r.client(),
                r.statut(), creation.rejeu());
    }

    public Reservee lire(String referencePubliee) {
        int separateur = referencePubliee.indexOf(':');
        String nomHotel = separateur < 0 ? referencePubliee : referencePubliee.substring(0, separateur);
        String referenceHotel = separateur < 0 ? "" : referencePubliee.substring(separateur + 1);

        ClientHotel hotel = hotelDe(nomHotel);
        var r = hotel.lire(referenceHotel, autorisation);
        return new Reservee(hotel.cle() + ":" + r.reference(), hotel.cle() + ":" + r.offreId(),
                r.client(), r.statut(), false);
    }
}
