package fr.umontpellier.hai704i.hotel.service;

/** L'offre demandée n'existe pas. Se traduit par un 404 (couche API). */
public class Introuvable extends RuntimeException {
    public Introuvable(String message) {
        super(message);
    }
}