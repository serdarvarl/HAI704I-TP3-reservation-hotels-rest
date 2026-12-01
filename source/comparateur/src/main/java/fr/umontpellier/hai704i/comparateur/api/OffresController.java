package fr.umontpellier.hai704i.comparateur.api;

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

import fr.umontpellier.hai704i.comparateur.api.vue.ResultatVue;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence.Nature;
import fr.umontpellier.hai704i.comparateur.service.Comparaison;
import fr.umontpellier.hai704i.comparateur.service.Comparaison.Resultat;

/**
 * Le point d'accès HTTP du comparateur : aucune règle métier ici.
 */
@RestController
@RequestMapping("/api/v1/offres")
public class OffresController {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private final Comparaison comparaison;

    OffresController(Comparaison comparaison) {
        this.comparaison = comparaison;
    }

    @GetMapping
    public ResponseEntity<Object> chercher(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(required = false) Integer personnes) {

        Resultat r = comparaison.chercher(ville, du, au, personnes);
        ResultatVue vue = ResultatVue.depuis(r);

        if (r.toutEnEchec(comparaison.nombreAgences())) {
            HttpStatus statut = statut(r.echecs());
            ProblemDetail p = ProblemDetail.forStatusAndDetail(statut,
                    "aucune agence n'a pu répondre");
            p.setType(URI.create(BASE + "amont-indisponible"));
            p.setTitle("Amont indisponible");
            p.setProperty("incidents", vue.incidents());
            return ResponseEntity.status(statut).body(p);
        }
        return ResponseEntity.ok(vue);
    }

    /** Le code dit où est le problème : chez les agences, jamais « chez moi ». */
    private static HttpStatus statut(List<IncidentAgence> echecs) {
        if (echecs.stream().allMatch(e -> e.nature() == Nature.REFUSE)) {
            return HttpStatus.UNPROCESSABLE_ENTITY;
        }
        if (echecs.stream().allMatch(e -> e.nature() == Nature.LENT)) {
            return HttpStatus.GATEWAY_TIMEOUT;
        }
        return HttpStatus.BAD_GATEWAY;
    }
}