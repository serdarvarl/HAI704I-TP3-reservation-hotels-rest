package fr.umontpellier.hai704i.comparateur.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.comparateur.client.ClientAgence;
import fr.umontpellier.hai704i.comparateur.client.ClientAgence.Creation;
import fr.umontpellier.hai704i.comparateur.client.ReponseAgence;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence;
import fr.umontpellier.hai704i.comparateur.domaine.IncidentAgence.Nature;
import fr.umontpellier.hai704i.comparateur.domaine.Offre;

/**
 * Interroge toutes les agences et classe les offres par prix croissant.
 * Une agence en échec ne fait pas perdre les offres des autres.
 * Réserve auprès de la bonne agence : l'identifiant commence par son nom.
 */
@Service
public class Comparaison {

    private final List<ClientAgence> agences;

    Comparaison(List<ClientAgence> agences) {
        this.agences = agences;
    }

    /** Un incident rapporté PAR une agence, à propos d'un de ses hôtels. */
    public record Probleme(String source, String nature, String cause) { }

    public record Resultat(List<Offre> offres, List<Probleme> problemes,
                           List<IncidentAgence> echecs) {
        /** Rien à rendre ET toutes les agences ont échoué. */
        public boolean toutEnEchec(int nombreAgences) {
            return offres.isEmpty() && echecs.size() == nombreAgences;
        }
    }

    public record Reservee(String reference, String offreId, String client, String statut,
                           boolean rejeu) { }

    public int nombreAgences() {
        return agences.size();
    }

    public Resultat chercher(String ville, LocalDate du, LocalDate au, Integer personnes) {
        List<Offre> offres = new ArrayList<>();
        List<Probleme> problemes = new ArrayList<>();
        List<IncidentAgence> echecs = new ArrayList<>();
        for (ClientAgence agence : agences) {
            try {
                ReponseAgence reponse = agence.chercher(ville, du, au, personnes);
                for (var v : reponse.offres()) {
                    offres.add(new Offre(agence.cle() + ":" + v.id(), agence.cle(), v.hotel(),
                            v.ville(), v.etoiles(), v.lits(), v.prix(), v.du(), v.au(),
                            v.reservee()));
                }
                for (var i : reponse.incidents()) {
                    problemes.add(new Probleme(agence.cle() + "/" + i.hotel(), i.nature(),
                            i.cause()));
                }
            } catch (IncidentAgence e) {
                echecs.add(e);
            }
        }
        offres.sort(Comparator.comparing(Offre::prix));
        return new Resultat(offres, problemes, echecs);
    }

    public Reservee reserver(String offrePubliee, String client, String cle) {
        int separateur = offrePubliee.indexOf(':');
        String nomAgence = separateur < 0 ? offrePubliee : offrePubliee.substring(0, separateur);
        String offreAgence = separateur < 0 ? "" : offrePubliee.substring(separateur + 1);

        ClientAgence agence = agences.stream()
                .filter(a -> a.cle().equals(nomAgence))
                .findFirst()
                .orElseThrow(() -> new IncidentAgence(nomAgence, Nature.REFUSE,
                        "agence inconnue : " + nomAgence, 404));

        Creation creation = agence.reserver(offreAgence, client, cle);
        var r = creation.reservation();
        return new Reservee(agence.cle() + ":" + r.reference(), offrePubliee, r.client(),
                r.statut(), creation.rejeu());
    }

    public Reservee lire(String referencePubliee) {
        int separateur = referencePubliee.indexOf(':');
        String nomAgence = separateur < 0 ? referencePubliee : referencePubliee.substring(0, separateur);
        String referenceAgence = separateur < 0 ? "" : referencePubliee.substring(separateur + 1);

        ClientAgence agence = agences.stream()
                .filter(a -> a.cle().equals(nomAgence))
                .findFirst()
                .orElseThrow(() -> new IncidentAgence(nomAgence, Nature.REFUSE,
                        "agence inconnue : " + nomAgence, 404));

        var r = agence.lire(referenceAgence);
        return new Reservee(agence.cle() + ":" + r.reference(), agence.cle() + ":" + r.offreId(),
                r.client(), r.statut(), false);
    }
}
