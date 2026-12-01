package fr.umontpellier.hai704i.agence.client;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import fr.umontpellier.hai704i.agence.domaine.IncidentHotel;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel.Nature;
import fr.umontpellier.hai704i.agence.domaine.Offre;

/**
 * Le client REST d'UN hôtel : c'est ici, et seulement ici, que vit le transport.
 * Il traduit chaque échec en incident dans le vocabulaire de l'agence.
 * Il est créé une fois par hôtel (voir configuration/Hotels).
 */
public class ClientHotel {

    private final RestClient client;
    private final String cle;

    public ClientHotel(RestClient.Builder builder, String cle, String base, long delaiMs) {
        this.cle = cle;
        Duration delai = Duration.ofMillis(delaiMs);
        this.client = builder.clone()
                .baseUrl(base)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    /** Le nom court de l'hôtel pour l'agence (préfixe des identifiants, nom dans les incidents). */
    public String cle() {
        return cle;
    }

    /** Le seul endroit où les exceptions du framework sont interceptées. */
    private <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException e) {
            // L'hôtel a RÉPONDU : 4xx = il refuse, 5xx = il est en panne.
            ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
            String detail = (p != null && p.getDetail() != null) ? p.getDetail() : e.getMessage();
            Nature nature = e.getStatusCode().is5xxServerError() ? Nature.EN_PANNE : Nature.REFUSE;
            int code = e.getStatusCode().value();
            throw new IncidentHotel(cle, nature, code + " " + detail, code);
        } catch (ResourceAccessException e) {
            // L'hôtel n'a PAS répondu : trop lent, ou injoignable.
            Throwable cause = e.getMostSpecificCause();
            boolean delai = cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException;
            throw new IncidentHotel(cle, delai ? Nature.LENT : Nature.INJOIGNABLE,
                    cause.getClass().getSimpleName());
        }
    }

    public List<Offre> chercher(String ville, LocalDate du, LocalDate au, Integer personnes) {
        var reponse = appeler(() -> client.get()
                .uri(uri -> uri.path("/api/v1/offres")
                        .queryParamIfPresent("ville", Optional.ofNullable(ville))
                        .queryParamIfPresent("du", Optional.ofNullable(du))
                        .queryParamIfPresent("au", Optional.ofNullable(au))
                        .queryParamIfPresent("personnes", Optional.ofNullable(personnes))
                        .build())
                .retrieve()
                .toEntity(PageOffres.class));
        PageOffres page = reponse.getBody();
        if (page == null) {
            return List.of();
        }
        return page.elements().stream()
                .map(v -> new Offre(v.id(), v.hotel(), v.ville(), v.etoiles(), v.lits(),
                        v.prix(), v.du(), v.au(), v.reservee()))
                .toList();
    }

    public record DemandeHotel(String offreId, String client) { }

    /** rejeu = l'hôtel a reconnu la clé et répondu 200 au lieu de 201 : rien n'a été recréé. */
    public record Creation(ReservationHotelVue reservation, boolean rejeu) { }

    public Creation reserver(String offreId, String nomClient, String cleIdempotence,
                             String autorisation) {
        var reponse = appeler(() -> client.post()
                .uri("/api/v1/reservations")
                .header("Authorization", autorisation)
                .header("Idempotency-Key", cleIdempotence)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new DemandeHotel(offreId, nomClient))
                .retrieve()
                .toEntity(ReservationHotelVue.class));
        return new Creation(reponse.getBody(), reponse.getStatusCode().value() == 200);
    }

    public ReservationHotelVue lire(String reference, String autorisation) {
        return appeler(() -> client.get()
                .uri("/api/v1/reservations/{reference}", reference)
                .header("Authorization", autorisation)
                .retrieve()
                .body(ReservationHotelVue.class));
    }
}
