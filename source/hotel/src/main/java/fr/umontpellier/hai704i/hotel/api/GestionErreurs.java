package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import fr.umontpellier.hai704i.hotel.service.Conflit;
import fr.umontpellier.hai704i.hotel.service.Inacceptable;
import fr.umontpellier.hai704i.hotel.service.Introuvable;
import fr.umontpellier.hai704i.hotel.service.NonAuthentifie;
import fr.umontpellier.hai704i.hotel.service.PreconditionEchouee;

/**
 * Un seul endroit traduit les fautes du métier en réponses HTTP.
 * Format : RFC 9457, application/problem+json.
 */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private static ProblemDetail probleme(HttpStatus statut, String type, String titre,
                                          String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(statut, detail);
        p.setType(URI.create(BASE + type));
        p.setTitle(titre);
        return p;
    }

    @ExceptionHandler(Introuvable.class)
    ProblemDetail introuvable(Introuvable e) {
        return probleme(HttpStatus.NOT_FOUND, "ressource-inconnue",
                "Ressource inconnue", e.getMessage());
    }

    @ExceptionHandler(Inacceptable.class)
    ProblemDetail inacceptable(Inacceptable e) {
        return probleme(HttpStatus.UNPROCESSABLE_ENTITY, "demande-inacceptable",
                "Demande inacceptable", e.getMessage());
    }

    @ExceptionHandler(Conflit.class)
    ProblemDetail conflit(Conflit e) {
        return probleme(HttpStatus.CONFLICT, "conflit-etat",
                "Conflit avec l'état courant", e.getMessage());
    }

    @ExceptionHandler(PreconditionEchouee.class)
    ProblemDetail precondition(PreconditionEchouee e) {
        return probleme(HttpStatus.PRECONDITION_FAILED, "precondition-echouee",
                "Précondition non satisfaite", e.getMessage());
    }

    /** 401 : WWW-Authenticate est obligatoire, il dit comment s'authentifier. */
    @ExceptionHandler(NonAuthentifie.class)
    ResponseEntity<ProblemDetail> nonAuthentifie(NonAuthentifie e) {
        ProblemDetail p = probleme(HttpStatus.UNAUTHORIZED, "non-authentifie",
                "Authentification requise", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"hotel\"")
                .body(p);
    }

    /**
     * Échec de validation : 422, parce que le JSON est bien formé et que
     * c'est le CONTENU qui est inacceptable. Un corps illisible mérite un 400
     * (Spring le rend déjà pour nous).
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders entetes,
            HttpStatusCode statut, WebRequest requete) {

        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("demande invalide");
        return ResponseEntity.unprocessableEntity()
                .body(probleme(HttpStatus.UNPROCESSABLE_ENTITY, "demande-invalide",
                        "Demande invalide", detail));
    }
}