package fr.umontpellier.hai704i.cli.client;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * La couche client de la console : seule classe qui connaît les URL, les en-têtes
 * et les codes de statut. La console ne voit que des types métier et deux exceptions :
 * « refusé » (la demande est mauvaise) et « indisponible » (le service ne peut pas répondre).
 */
@Component
public class ClientComparateur {

    private final RestClient client;

    ClientComparateur(RestClient.Builder builder,
                      @Value("${comparateur.base:http://localhost:8301}") String base,
                      @Value("${comparateur.delai-ms:10000}") long delaiMs) {
        Duration delai = Duration.ofMillis(delaiMs);
        this.client = builder.clone()
                .baseUrl(base)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    public record Offre(String id, String agence, String hotel, String ville, int etoiles,
                        int lits, BigDecimal prix, LocalDate du, LocalDate au, boolean reservee) { }

    public record Incident(String source, String nature, String cause) { }

    public record Resultat(List<Offre> offres, List<Incident> incidents) { }

    public record Reservation(String reference, String offreId, String client, String statut) { }

    /** rejeu = le service a reconnu la clé : rien n'a été recréé. */
    public record Creation(Reservation reservation, boolean rejeu) { }

    public record Demande(String offreId, String client) { }

    public static class ServiceRefuse extends RuntimeException {
        public ServiceRefuse(String message) {
            super(message);
        }
    }

    public static class ServiceIndisponible extends RuntimeException {
        public ServiceIndisponible(String message) {
            super(message);
        }
    }

    private <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException e) {
            ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
            String detail = (p != null && p.getDetail() != null) ? p.getDetail() : e.getMessage();
            if (e.getStatusCode().is4xxClientError()) {
                throw new ServiceRefuse(detail);
            }
            throw new ServiceIndisponible(detail);
        } catch (ResourceAccessException e) {
            throw new ServiceIndisponible("le comparateur ne répond pas ("
                    + e.getMostSpecificCause().getClass().getSimpleName() + ")");
        }
    }

    public Resultat chercher(String ville, LocalDate du, LocalDate au, Integer personnes) {
        Resultat resultat = appeler(() -> client.get()
                .uri(uri -> uri.path("/api/v1/offres")
                        .queryParamIfPresent("ville", Optional.ofNullable(ville))
                        .queryParamIfPresent("du", Optional.ofNullable(du))
                        .queryParamIfPresent("au", Optional.ofNullable(au))
                        .queryParamIfPresent("personnes", Optional.ofNullable(personnes))
                        .build())
                .retrieve()
                .body(Resultat.class));
        return resultat != null ? resultat : new Resultat(List.of(), List.of());
    }

    public Creation reserver(String offreId, String nomClient, String cle) {
        var reponse = appeler(() -> client.post()
                .uri("/api/v1/reservations")
                .header("Idempotency-Key", cle)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Demande(offreId, nomClient))
                .retrieve()
                .toEntity(Reservation.class));
        return new Creation(reponse.getBody(), reponse.getStatusCode().value() == 200);
    }

    public Reservation retrouver(String reference) {
        return appeler(() -> client.get()
                .uri("/api/v1/reservations/{reference}", reference)
                .retrieve()
                .body(Reservation.class));
    }
}
