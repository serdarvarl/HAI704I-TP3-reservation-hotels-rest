package fr.umontpellier.hai704i.hotel.api.vue;

import java.util.List;
import java.util.Map;

/**
 * L'enveloppe d'une collection : elle permet d'ajouter plus tard
 * pagination et liens sans casser les clients déjà écrits.
 */
public record PageVue<T>(List<T> elements, int page, int taille, long total,
                         Map<String, String> liens) {
}