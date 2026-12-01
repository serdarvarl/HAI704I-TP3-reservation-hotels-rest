package fr.umontpellier.hai704i.hotel.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/**
 * Les règles métier des réservations. Aucune annotation web ici.
 */
@Service
public class ServiceReservation {

    private final ReservationDepot reservations;
    private final OffreDepot offres;

    /**
     * Mémoire des clés d'idempotence : « agence:clé » -> référence créée.
     * Une seconde demande portant la même clé rend la même réservation
     * au lieu d'en créer une autre.
     */
    private final Map<String, String> clesIdempotence = new ConcurrentHashMap<>();

    ServiceReservation(ReservationDepot reservations, OffreDepot offres) {
        this.reservations = reservations;
        this.offres = offres;
    }

    /** synchronized : deux demandes simultanées ne doivent pas prendre la même offre. */
    public synchronized Creation creer(String agence, String offreId, String client, String cle) {
        String cleComplete = (cle == null || cle.isBlank()) ? null : agence + ":" + cle;
        if (cleComplete != null) {
            String deja = clesIdempotence.get(cleComplete);
            if (deja != null) {
                return new Creation(parReference(deja), true);
            }
        }
        Offre offre = offres.parId(offreId)
                .orElseThrow(() -> new Introuvable("aucune offre d'identifiant " + offreId));
        if (offre.reservee()) {
            throw new Conflit("l'offre " + offreId + " est déjà réservée");
        }
        offres.enregistrer(new Offre(offre.id(), offre.hotel(), offre.ville(), offre.etoiles(),
                offre.lits(), offre.prix(), offre.du(), offre.au(), true));
        String reference = "R-" + UUID.randomUUID().toString().substring(0, 8);
        Reservation creee = reservations.enregistrer(new Reservation(reference, offreId, client, 1));
        if (cleComplete != null) {
            clesIdempotence.put(cleComplete, reference);
        }
        return new Creation(creee, false);
    }

    public Reservation parReference(String reference) {
        return reservations.parReference(reference)
                .orElseThrow(() -> new Introuvable("aucune réservation de référence " + reference));
    }

    /**
     * Remplacement (PUT) sous condition sur la version.
     * synchronized : vérifier puis écrire doit être atomique.
     */
    public synchronized Reservation remplacer(String reference, String client, String versionAttendue) {
        Reservation actuelle = parReference(reference);
        verifierVersion(actuelle, versionAttendue);
        return reservations.enregistrer(actuelle.avec(client));
    }

    /** Annulation : la réservation disparaît et l'offre redevient disponible. */
    public synchronized void annuler(String reference) {
        Reservation r = parReference(reference);
        offres.parId(r.offreId()).ifPresent(o -> offres.enregistrer(new Offre(o.id(), o.hotel(),
                o.ville(), o.etoiles(), o.lits(), o.prix(), o.du(), o.au(), false)));
        reservations.supprimer(reference);
        clesIdempotence.values().removeIf(ref -> ref.equals(reference));
    }

    private void verifierVersion(Reservation actuelle, String versionAttendue) {
        if (versionAttendue == null || versionAttendue.isBlank()) {
            throw new PreconditionEchouee("en-tête If-Match attendu");
        }
        String attendue = versionAttendue.replace("\"", "").replace("W/", "").trim();
        if (!attendue.equals(String.valueOf(actuelle.version()))) {
            throw new PreconditionEchouee(
                    "la réservation a changé depuis la version " + attendue);
        }
    }

    /** La réservation, et s'il s'agit d'un rejeu (rien n'a été créé). */
    public record Creation(Reservation reservation, boolean rejeu) { }
}