package fr.umontpellier.hai704i.hotel.service;

/** L'état courant interdit l'opération (offre déjà réservée). Se traduit par un 409. */
public class Conflit extends RuntimeException {
    public Conflit(String message) {
        super(message);
    }
}