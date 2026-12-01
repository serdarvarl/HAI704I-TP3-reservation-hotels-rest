package fr.umontpellier.hai704i.hotel.service;

/** La demande est bien formée mais son contenu est inacceptable. Se traduit par un 422. */
public class Inacceptable extends RuntimeException {
    public Inacceptable(String message) {
        super(message);
    }
}