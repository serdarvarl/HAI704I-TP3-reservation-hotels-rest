package fr.umontpellier.hai704i.agence.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.umontpellier.hai704i.agence.api.vue.ResultatVue;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel.Nature;
import fr.umontpellier.hai704i.agence.service.RechercheAgence;
import fr.umontpellier.hai704i.agence.service.RechercheAgence.Resultat;

/**
 * Le point d'accès HTTP de l'agence : un serveur pour le comparateur,
 * un client pour les hôtels. Aucune règle métier ici.
 */
@RestController
@RequestMapping("/api/v1/offres")
public class OffresController {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private final RechercheAgence recherche;

    OffresController(RechercheAgence recherche) {
        this.recherche = recherche;
    }

    @GetMapping
    public ResponseEntity<Object> chercher(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(required = false) Integer personnes) {

        Resultat r = recherche.chercher(ville, du, au, personnes);
        ResultatVue vue = ResultatVue.depuis(r);

        if (r.toutEnEchec(recherche.nombreHotels())) {
            HttpStatus statut = statut(r.incidents());
            ProblemDetail p = ProblemDetail.forStatusAndDetail(statut,
                    "aucun hôtel n'a pu répondre");
            p.setType(URI.create(BASE + "amont-indisponible"));
            p.setTitle("Amont indisponible");
            p.setProperty("incidents", vue.incidents());
            return ResponseEntity.status(statut).body(p);
        }
        return ResponseEntity.ok(vue);
    }

    /** Le code dit où est le problème : chez les hôtels, jamais « chez moi ». */
    private static HttpStatus statut(List<IncidentHotel> incidents) {
        if (incidents.stream().allMatch(i -> i.nature() == Nature.REFUSE)) {
            return HttpStatus.UNPROCESSABLE_ENTITY;
        }
        if (incidents.stream().allMatch(i -> i.nature() == Nature.LENT)) {
            return HttpStatus.GATEWAY_TIMEOUT;
        }
        return HttpStatus.BAD_GATEWAY;
    }
}