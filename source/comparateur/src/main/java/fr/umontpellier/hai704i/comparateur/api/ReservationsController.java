package fr.umontpellier.hai704i.comparateur.api;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence.Nature;
import fr.umontpellier.hai704i.comparateur.service.Comparaison;

/**
 * Le point d'accès HTTP des réservations du comparateur : aucune règle métier ici.
 */
@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationsController {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private final Comparaison comparaison;

    ReservationsController(Comparaison comparaison) {
        this.comparaison = comparaison;
    }

    public record Demande(@NotBlank String offreId, @NotBlank String client) { }

    public record Vue(String reference, String offreId, String client, String statut) { }

    @PostMapping
    public ResponseEntity<Object> creer(
            @RequestHeader("Idempotency-Key") String cle,
            @Valid @RequestBody Demande demande) {

        try {
            var r = comparaison.reserver(demande.offreId(), demande.client(), cle);
            Vue vue = new Vue(r.reference(), r.offreId(), r.client(), r.statut());
            // Un rejeu ne crée rien (200, non 201).
            if (r.rejeu()) {
                return ResponseEntity.ok().header("Idempotent-Replay", "true").body(vue);
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(vue);
        } catch (IncidentAgence e) {
            return probleme(e);
        }
    }

    @GetMapping("/{reference}")
    public ResponseEntity<Object> une(@PathVariable String reference) {
        try {
            var r = comparaison.lire(reference);
            return ResponseEntity.ok(new Vue(r.reference(), r.offreId(), r.client(), r.statut()));
        } catch (IncidentAgence e) {
            return probleme(e);
        }
    }

    private static ResponseEntity<Object> probleme(IncidentAgence e) {
        HttpStatus statut = statut(e);
        ProblemDetail p = ProblemDetail.forStatusAndDetail(statut, e.getMessage());
        p.setType(URI.create(BASE + "reservation-impossible"));
        p.setTitle("Réservation impossible");
        return ResponseEntity.status(statut).body(p);
    }

    /**
     * Un refus métier de l'agence (409, 404, 422) est rendu tel quel.
     * Un 504 de l'agence reste un 504 : son hôtel a dépassé le délai.
     */
    private static HttpStatus statut(IncidentAgence e) {
        if (e.nature() == Nature.REFUSE && e.statut() != null
                && e.statut() != 401 && e.statut() != 403) {
            return HttpStatus.valueOf(e.statut());
        }
        if (e.nature() == Nature.LENT || (e.statut() != null && e.statut() == 504)) {
            return HttpStatus.GATEWAY_TIMEOUT;
        }
        return HttpStatus.BAD_GATEWAY;
    }
}
