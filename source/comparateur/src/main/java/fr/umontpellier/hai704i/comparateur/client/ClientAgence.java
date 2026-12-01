package fr.umontpellier.hai704i.comparateur.client;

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

import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence.Nature;

/**
 * Le client REST d'UNE agence : c'est ici, et seulement ici, que vit le transport.
 * Il traduit chaque échec en incident dans le vocabulaire du comparateur.
 */
public class ClientAgence {

    private final RestClient client;
    private final String cle;

    public ClientAgence(RestClient.Builder builder, String cle, String base, long delaiMs) {
        this.cle = cle;
        Duration delai = Duration.ofMillis(delaiMs);
        this.client = builder.clone()
                .baseUrl(base)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    public String cle() {
        return cle;
    }

    /** Le seul endroit où les exceptions du framework sont interceptées. */
    private <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException e) {
            // L'agence a RÉPONDU : 4xx = elle refuse, 5xx = elle est en panne.
            ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
            String detail = (p != null && p.getDetail() != null) ? p.getDetail() : e.getMessage();
            Nature nature = e.getStatusCode().is5xxServerError() ? Nature.EN_PANNE : Nature.REFUSE;
            int code = e.getStatusCode().value();
            throw new IncidentAgence(cle, nature, code + " " + detail, code);
        } catch (ResourceAccessException e) {
            // L'agence n'a PAS répondu : trop lente, ou injoignable.
            Throwable cause = e.getMostSpecificCause();
            boolean delai = cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException;
            throw new IncidentAgence(cle, delai ? Nature.LENT : Nature.INJOIGNABLE,
                    cause.getClass().getSimpleName());
        }
    }

    public ReponseAgence chercher(String ville, LocalDate du, LocalDate au, Integer personnes) {
        ReponseAgence reponse = appeler(() -> client.get()
                .uri(uri -> uri.path("/api/v1/offres")
                        .queryParamIfPresent("ville", Optional.ofNullable(ville))
                        .queryParamIfPresent("du", Optional.ofNullable(du))
                        .queryParamIfPresent("au", Optional.ofNullable(au))
                        .queryParamIfPresent("personnes", Optional.ofNullable(personnes))
                        .build())
                .retrieve()
                .body(ReponseAgence.class));
        return reponse != null ? reponse : new ReponseAgence(List.of(), List.of());
    }

    public record DemandeAgence(String offreId, String client) { }

    public record ReservationAgenceVue(String reference, String offreId, String client,
                                       String statut) { }

    /** rejeu = l'agence a répondu 200 au lieu de 201 : rien n'a été recréé. */
    public record Creation(ReservationAgenceVue reservation, boolean rejeu) { }

    public Creation reserver(String offreId, String nomClient, String cleIdempotence) {
        var reponse = appeler(() -> client.post()
                .uri("/api/v1/reservations")
                .header("Idempotency-Key", cleIdempotence)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new DemandeAgence(offreId, nomClient))
                .retrieve()
                .toEntity(ReservationAgenceVue.class));
        return new Creation(reponse.getBody(), reponse.getStatusCode().value() == 200);
    }

    public ReservationAgenceVue lire(String reference) {
        return appeler(() -> client.get()
                .uri("/api/v1/reservations/{reference}", reference)
                .retrieve()
                .body(ReservationAgenceVue.class));
    }
}
