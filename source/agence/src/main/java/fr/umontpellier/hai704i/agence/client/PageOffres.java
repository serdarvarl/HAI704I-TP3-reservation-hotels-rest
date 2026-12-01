package fr.umontpellier.hai704i.agence.client;

import java.util.List;

public record PageOffres(List<OffreVue> elements, int page, int taille, long total) {
}