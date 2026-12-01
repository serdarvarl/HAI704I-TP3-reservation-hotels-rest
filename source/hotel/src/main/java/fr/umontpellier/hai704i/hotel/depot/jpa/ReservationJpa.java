package fr.umontpellier.hai704i.hotel.depot.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data fournit l'implémentation : rien à écrire. */
public interface ReservationJpa extends JpaRepository<ReservationEntite, String> {
}
