package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import fr.umontpellier.hai704i.hotel.api.vue.DemandeRemplacement;
import fr.umontpellier.hai704i.hotel.api.vue.DemandeReservation;
import fr.umontpellier.hai704i.hotel.api.vue.ReservationVue;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import fr.umontpellier.hai704i.hotel.service.ServiceReservation;
import jakarta.validation.Valid;

/**
 * Le point d'accès HTTP des réservations : aucune règle métier ici.
 */
@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationsController {

    private final ServiceReservation service;
    private final Authentification authentification;

    ReservationsController(ServiceReservation service, Authentification authentification) {
        this.service = service;
        this.authentification = authentification;
    }

    private static String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }

    private static String etag(Reservation r) {
        return "\"" + r.version() + "\"";
    }

    @PostMapping
    public ResponseEntity<ReservationVue> creer(
            @RequestHeader(name = "Authorization", required = false) String autorisation,
            @RequestHeader(name = "Idempotency-Key", required = false) String cle,
            @Valid @RequestBody DemandeReservation demande) {

        String agence = authentification.verifier(autorisation);
        var creation = service.creer(agence, demande.offreId(), demande.client(), cle);
        Reservation r = creation.reservation();
        ReservationVue vue = ReservationVue.depuis(r);
        URI emplacement = URI.create(base() + "/api/v1/reservations/" + r.reference());

        // Un rejeu ne crée rien (200, non 201).
        if (creation.rejeu()) {
            return ResponseEntity.ok()
                    .location(emplacement)
                    .eTag(etag(r))
                    .header("Idempotent-Replay", "true")
                    .body(vue);
        }
        return ResponseEntity.created(emplacement).eTag(etag(r)).body(vue);
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ReservationVue> une(
            @RequestHeader(name = "Authorization", required = false) String autorisation,
            @PathVariable String reference) {

        authentification.verifier(autorisation);
        Reservation r = service.parReference(reference);
        return ResponseEntity.ok().eTag(etag(r)).body(ReservationVue.depuis(r));
    }

    @PutMapping("/{reference}")
    public ResponseEntity<ReservationVue> remplacer(
            @RequestHeader(name = "Authorization", required = false) String autorisation,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @PathVariable String reference,
            @Valid @RequestBody DemandeRemplacement demande) {

        authentification.verifier(autorisation);
        Reservation r = service.remplacer(reference, demande.client(), ifMatch);
        return ResponseEntity.ok().eTag(etag(r)).body(ReservationVue.depuis(r));
    }

    @DeleteMapping("/{reference}")
    public ResponseEntity<Void> annuler(
            @RequestHeader(name = "Authorization", required = false) String autorisation,
            @PathVariable String reference) {

        authentification.verifier(autorisation);
        service.annuler(reference);
        return ResponseEntity.noContent().build();
    }
}