package fr.umontpellier.hai704i.cli;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import fr.umontpellier.hai704i.cli.client.ClientComparateur;
import fr.umontpellier.hai704i.cli.client.ClientComparateur.Creation;
import fr.umontpellier.hai704i.cli.client.ClientComparateur.Offre;
import fr.umontpellier.hai704i.cli.client.ClientComparateur.Resultat;
import fr.umontpellier.hai704i.cli.client.ClientComparateur.ServiceIndisponible;
import fr.umontpellier.hai704i.cli.client.ClientComparateur.ServiceRefuse;

/**
 * Le dialogue avec l'utilisateur. Aucune URL, aucun code de statut :
 * tout cela vit dans ClientComparateur.
 */
@Component
public class Console implements CommandLineRunner {

    private final ClientComparateur comparateur;

    // Ce que la session retient entre deux choix du menu.
    private List<Offre> derniereListe = List.of();
    private String derniereCle;
    private String derniereOffre;
    private String dernierClient;

    Console(ClientComparateur comparateur) {
        this.comparateur = comparateur;
    }

    @Override
    public void run(String... args) {
        Scanner entree = new Scanner(System.in);
        System.out.println("=== Recherche et réservation de chambres ===");
        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            String choix = lire(entree, "Votre choix");
            if (choix == null) {
                break;
            }
            try {
                switch (choix.trim()) {
                    case "1" -> chercher(entree);
                    case "2" -> reserver(entree);
                    case "3" -> retrouver(entree);
                    case "4" -> rejouer();
                    case "0" -> continuer = false;
                    default -> System.out.println("Choix inconnu.");
                }
            } catch (ServiceRefuse e) {
                System.out.println("Demande refusée : " + e.getMessage());
            } catch (ServiceIndisponible e) {
                System.out.println("Service indisponible : " + e.getMessage());
            }
        }
        System.out.println("Au revoir.");
    }

    private void afficherMenu() {
        System.out.println();
        System.out.println("1. Chercher des offres");
        System.out.println("2. Réserver une offre de la dernière recherche");
        System.out.println("3. Retrouver une réservation");
        System.out.println("4. Rejouer la dernière réservation (même clé)");
        System.out.println("0. Quitter");
    }

    private void chercher(Scanner entree) {
        String ville = lire(entree, "Ville (vide = toutes)");
        LocalDate du = date(entree, "Arrivée AAAA-MM-JJ (vide = indifférent)");
        LocalDate au = date(entree, "Départ AAAA-MM-JJ (vide = indifférent)");
        Integer personnes = entier(entree, "Personnes (vide = indifférent)");

        Resultat resultat = comparateur.chercher(
                ville == null || ville.isBlank() ? null : ville.trim(), du, au, personnes);
        derniereListe = resultat.offres();

        if (derniereListe.isEmpty()) {
            System.out.println("Aucune offre.");
        }
        for (int i = 0; i < derniereListe.size(); i++) {
            Offre o = derniereListe.get(i);
            System.out.printf("%d. %s, %s, %d étoiles, %d lits, %s EUR, du %s au %s [%s]%s%n",
                    i + 1, o.hotel(), o.ville(), o.etoiles(), o.lits(), o.prix(), o.du(), o.au(),
                    o.agence(), o.reservee() ? " (déjà réservée)" : "");
        }
        resultat.incidents().forEach(i -> System.out.println(
                "Attention : " + i.source() + " n'a pas répondu (" + i.nature() + ", " + i.cause() + ")"));
    }

    private void reserver(Scanner entree) {
        if (derniereListe.isEmpty()) {
            System.out.println("Faites d'abord une recherche.");
            return;
        }
        Integer numero = entier(entree, "Numéro de l'offre");
        if (numero == null || numero < 1 || numero > derniereListe.size()) {
            System.out.println("Numéro invalide.");
            return;
        }
        Offre offre = derniereListe.get(numero - 1);
        if (offre.reservee()) {
            System.out.println("Cette offre est déjà réservée.");
            return;
        }
        String client = lire(entree, "Nom du client");
        if (client == null || client.isBlank()) {
            System.out.println("Le nom du client est obligatoire.");
            return;
        }
        derniereCle = UUID.randomUUID().toString();
        derniereOffre = offre.id();
        dernierClient = client.trim();
        afficher(comparateur.reserver(derniereOffre, dernierClient, derniereCle));
    }

    private void rejouer() {
        if (derniereCle == null) {
            System.out.println("Aucune réservation à rejouer.");
            return;
        }
        afficher(comparateur.reserver(derniereOffre, dernierClient, derniereCle));
    }

    private void retrouver(Scanner entree) {
        String reference = lire(entree, "Référence");
        if (reference == null || reference.isBlank()) {
            System.out.println("La référence est obligatoire.");
            return;
        }
        var r = comparateur.retrouver(reference.trim());
        System.out.println("Réservation " + r.reference() + " : offre " + r.offreId()
                + ", client " + r.client() + ", statut " + r.statut());
    }

    private void afficher(Creation creation) {
        var r = creation.reservation();
        if (creation.rejeu()) {
            System.out.println("Demande déjà traitée : aucune nouvelle réservation. Référence : "
                    + r.reference());
        } else {
            System.out.println("Réservation confirmée. Référence : " + r.reference());
        }
    }

    private String lire(Scanner entree, String invite) {
        System.out.print(invite + " > ");
        return entree.hasNextLine() ? entree.nextLine() : null;
    }

    private LocalDate date(Scanner entree, String invite) {
        String texte = lire(entree, invite);
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim());
        } catch (DateTimeParseException e) {
            System.out.println("Date ignorée (format attendu AAAA-MM-JJ).");
            return null;
        }
    }

    private Integer entier(Scanner entree, String invite) {
        String texte = lire(entree, invite);
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(texte.trim());
        } catch (NumberFormatException e) {
            System.out.println("Nombre ignoré.");
            return null;
        }
    }
}
