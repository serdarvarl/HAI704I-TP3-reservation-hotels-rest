package fr.umontpellier.hai704i.agence.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.agence.client.ClientHotel;
import fr.umontpellier.hai704i.agence.domaine.IncidentHotel;
import fr.umontpellier.hai704i.agence.domaine.Offre;

/**
 * Interroge tous les hôtels. Un hôtel en échec ne fait pas perdre
 * les offres des autres : on rend ce qu'on a, plus la liste des incidents.
 * Chaque offre rendue porte la marge de l'agence et un identifiant préfixé
 * par l'hôtel (deux hôtels peuvent employer les mêmes identifiants).
 */
@Service
public class RechercheAgence {

    private final List<ClientHotel> hotels;
    private final BigDecimal coefficient;

    RechercheAgence(List<ClientHotel> hotels,
                    @Value("${agence.marge-pourcent:10}") BigDecimal margePourcent) {
        this.hotels = hotels;
        this.coefficient = BigDecimal.ONE.add(margePourcent.divide(BigDecimal.valueOf(100)));
    }

    public record Resultat(List<Offre> offres, List<IncidentHotel> incidents) {
        /** Rien à rendre ET tous les hôtels ont échoué. */
        public boolean toutEnEchec(int nombreHotels) {
            return offres.isEmpty() && incidents.size() == nombreHotels;
        }
    }

    public int nombreHotels() {
        return hotels.size();
    }

    public Resultat chercher(String ville, LocalDate du, LocalDate au, Integer personnes) {
        List<Offre> offres = new ArrayList<>();
        List<IncidentHotel> incidents = new ArrayList<>();
        for (ClientHotel hotel : hotels) {
            try {
                for (Offre o : hotel.chercher(ville, du, au, personnes)) {
                    offres.add(publiee(hotel, o));
                }
            } catch (IncidentHotel e) {
                incidents.add(e);
            }
        }
        return new Resultat(offres, incidents);
    }

    /** L'offre telle que l'agence la publie : identifiant préfixé, prix avec marge. */
    private Offre publiee(ClientHotel hotel, Offre o) {
        BigDecimal prix = o.prix().multiply(coefficient).setScale(2, RoundingMode.HALF_UP);
        return new Offre(hotel.cle() + ":" + o.id(), o.hotel(), o.ville(), o.etoiles(),
                o.lits(), prix, o.du(), o.au(), o.reservee());
    }
}