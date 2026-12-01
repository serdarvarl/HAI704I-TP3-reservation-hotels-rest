package fr.umontpellier.hai704i.hotel.api;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import fr.umontpellier.hai704i.hotel.service.NonAuthentifie;

/**
 * Authentifie l'agence : en-tête Authorization de type Basic (nom:secret).
 * Les agences connues et leurs secrets viennent de la propriété hotel.agences.
 */
@Component
public class Authentification {

    private final Map<String, String> secrets = new HashMap<>();

    Authentification(@Value("${hotel.agences}") List<String> agences) {
        for (String agence : agences) {
            String[] morceaux = agence.split(":", 2);
            secrets.put(morceaux[0], morceaux[1]);
        }
    }

    /** @return le nom de l'agence, ou NonAuthentifie */
    public String verifier(String autorisation) {
        if (autorisation == null || !autorisation.startsWith("Basic ")) {
            throw new NonAuthentifie("identifiants absents");
        }
        String nom;
        String secret;
        try {
            String decode = new String(Base64.getDecoder().decode(autorisation.substring(6)),
                    StandardCharsets.UTF_8);
            int i = decode.indexOf(':');
            nom = decode.substring(0, i);
            secret = decode.substring(i + 1);
        } catch (IllegalArgumentException | StringIndexOutOfBoundsException e) {
            throw new NonAuthentifie("identifiants illisibles");
        }
        if (!secret.equals(secrets.get(nom))) {
            throw new NonAuthentifie("agence inconnue ou secret erroné");
        }
        return nom;
    }
}