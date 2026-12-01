package fr.umontpellier.hai704i.hotel.service;

/** L'agence n'a pas prouvé son identité. Se traduit par un 401. */
public class NonAuthentifie extends RuntimeException {
    public NonAuthentifie(String message) {
        super(message);
    }
}