# TP3 — HAI704I : Recherche et réservation de chambres d'hôtel en REST

Université de Montpellier — Master 1 Informatique (ICO) — HAI704I, Architectures logicielles distribuées.
Réalisé seul. Environnement : macOS, VS Code, terminal.

Ce document explique comment construire et lancer le projet, et où se trouve chaque élément de configuration. L'analyse, les choix de conception et les relevés commentés sont dans `Compte-Rendu.pdf`.

---

## 1. Le projet

### 1.1 Rôle de chaque projet

Quatre projets Maven indépendants, sans code partagé. Chacun a son propre `pom.xml`, sa propre configuration et ses propres classes de vue : un projet ne connaît des autres que leur contrat HTTP.

| Dossier | Rôle | Port(s) | Appelle |
|---|---|---|---|
| `source/hotel` | Serveur REST d'un hôtel : offres, réservations, authentification des agences, persistance H2 | 8081, 8082 (deux instances) | — |
| `source/agence` | Serveur REST d'une agence : interroge plusieurs hôtels, applique sa marge, réserve chez l'hôtel avec son secret | 8201, 8202 (deux instances) | les hôtels |
| `source/comparateur` | Serveur REST du comparateur : interroge les agences, fusionne et compare les offres | 8301 | les agences |
| `source/cli` | Client en ligne de commande (pas de serveur web) | — | le comparateur |

Chaîne d'appels : **CLI → comparateur → agences → hôtels**.

### 1.2 Structure des sources

```
source/
├── hotel/          api/ (contrôleurs, Authentification, GestionErreurs, vue/)
│                   service/ (ServiceOffre, ServiceReservation, exceptions métier)
│                   domaine/ (Offre, Reservation)
│                   depot/ (interfaces) + depot/jpa/ (profil par défaut) + depot/memoire/ (profil « memoire »)
│                   configuration/DonneesInitiales
├── agence/         api/ (+ vue/), client/ (ClientHotel et vues du contrat hôtel),
│                   configuration/Hotels, domaine/, service/ (RechercheAgence, ReservationAgence)
├── comparateur/    api/ (+ vue/), client/ (ClientAgence, ReponseAgence),
│                   configuration/Agences, domaine/, service/Comparaison
└── cli/            CliApplication, Console, client/ClientComparateur
```

Les tests se trouvent dans `source/hotel/src/test` : `ServiceOffreTest` (4 tests) et `ServiceReservationTest` (8 tests), soit 12 tests de la logique métier. `HotelApplicationTests` et `AgenceApplicationTests` sont les tests de démarrage générés par Spring Initializr.

### 1.3 Dépendances et versions

| Élément | Version |
|---|---|
| JDK (Homebrew) | 21.0.12 |
| Niveau de compilation (`java.version` dans les `pom.xml`) | 17 |
| Maven | 3.10.0 |
| Spring Boot (parent) | 4.1.3 |
| Base de données | H2 (fichier), via Spring Data JPA — hôtel uniquement |

Starters utilisés : `spring-boot-starter-webmvc` (serveur REST), `spring-boot-starter-restclient` (appels sortants avec `RestClient`), `spring-boot-starter-validation` (hôtel, agence, comparateur), `spring-boot-starter-data-jpa` + `h2` (hôtel). Le CLI n'utilise que `webmvc` et `restclient`.

Le JDK 21 compile au niveau 17 (`java.version=17`), choix hérité de la génération du projet. Les `mvnw` ne sont présents que dans `hotel` et `agence` ; pour `comparateur` et `cli`, on utilise `mvn`.

### 1.4 Où sont configurées les adresses

Aucune URL n'est écrite dans le code Java. Chaque niveau les lit dans son `application.properties` :

| Fichier | Propriété | Valeur par défaut |
|---|---|---|
| `agence/src/main/resources/application.properties` | `hotel.bases` | `atlantique=http://localhost:8081,mediterranee=http://localhost:8082` |
| `comparateur/src/main/resources/application.properties` | `agence.bases` | `agence-a=http://localhost:8201,agence-b=http://localhost:8202` |
| `cli/src/main/resources/application.properties` | `comparateur.base` | `http://localhost:8301` |

Les délais d'attente (timeouts) sont dans les mêmes fichiers : `hotel.delai-ms=2000` (agence → hôtel), `agence.delai-ms=5000` (comparateur → agence), `comparateur.delai-ms=10000` (CLI → comparateur).

### 1.5 Où est configuré le secret d'une agence

- **Côté agence** (`agence/.../application.properties`) : `agence.nom=agence-a`, `agence.secret=essai-a`. L'agence envoie ce couple à l'hôtel en authentification HTTP Basic.
- **Côté hôtel** (`hotel/.../application.properties`) : `hotel.agences=agence-a:essai-a,agence-b:essai-b`, la liste des agences reconnues.

Ces identifiants sont **fictifs** et ne protègent rien. Aucun vrai secret ni donnée de paiement n'est utilisé dans le projet.

### 1.6 Autres propriétés utiles

| Propriété | Projet | Effet |
|---|---|---|
| `server.port` | tous | port d'écoute |
| `hotel.nom` | hôtel | nom de l'hôtel utilisé dans les données d'amorçage |
| `agence.marge-pourcent` | agence | marge appliquée au prix de l'hôtel (10 % pour `agence-a`) |
| `hotel.panne=true` | hôtel | l'hôtel répond en erreur serveur (simulation de panne) |
| `hotel.latence-ms=5000` | hôtel | l'hôtel attend 5 s avant de répondre (simulation de lenteur) |
| `spring.datasource.url` | hôtel | fichier H2 de l'instance (`./donnees/hotel`) |

`hotel.panne` et `hotel.latence-ms` ne servent qu'aux essais de pannes partielles.

### 1.7 Parties bonus

Aucune partie bonus n'a été réalisée.

### 1.8 Écarts par rapport à l'énoncé

- La méthode `PATCH` n'est pas proposée : les modifications passent par `PUT` avec `If-Match`.
- Le niveau de compilation est 17 alors que le JDK installé est le 21 (voir 1.3).

---

## 2. L'exécution

Toutes les commandes se lancent depuis `source/`. Chaque service occupe son propre terminal. Dans chaque terminal :

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

### 2.1 Construction

```bash
cd source/hotel       && ./mvnw clean package -DskipTests
cd ../agence          && ./mvnw clean package -DskipTests
cd ../comparateur     && mvn clean package -DskipTests
cd ../cli             && mvn clean package -DskipTests
```

Il n'est pas nécessaire de construire avant de lancer : `mvn spring-boot:run` (2.3) compile lui-même.

### 2.2 Ordre de démarrage

Du plus bas au plus haut de la chaîne : **hôtels → agences → comparateur → CLI**. L'ordre n'est pas imposé par le code (un service absent est géré comme une panne partielle) mais évite des erreurs au démarrage de la démonstration.

### 2.3 Lancement des services

| Terminal | Dossier | Commande |
|---|---|---|
| 1 — hôtel Atlantique (8081) | `source/hotel` | `./mvnw spring-boot:run` |
| 2 — hôtel Méditerranée (8082) | `source/hotel` | `./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=8082 --hotel.nom='Hotel Mediterranee' --spring.datasource.url=jdbc:h2:file:./donnees/hotel2"` |
| 3 — agence-a (8201) | `source/agence` | `./mvnw spring-boot:run` |
| 4 — agence-b (8202) | `source/agence` | `./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=8202 --agence.nom=agence-b --agence.secret=essai-b --agence.marge-pourcent=25"` |
| 5 — comparateur (8301) | `source/comparateur` | `mvn spring-boot:run` |

Si l'argument du terminal 2 pose un problème de guillemets, on peut le remplacer par `--hotel.nom=Mediterranee` (sans espace).

**Jeu de données fictif.** Au premier démarrage de chaque hôtel, quatre offres sont créées (si le dépôt est vide) :

| Offre | Ville | Personnes | Lits | Prix/nuit | Période |
|---|---|---|---|---|---|
| O-1001 | Montpellier | 3 | 2 | 89,00 | 10–15 janvier 2027 |
| O-1002 | Montpellier | 4 | 3 | 129,00 | 10–15 janvier 2027 |
| O-1003 | Sète | 2 | 2 | 65,00 | 1–7 février 2027 |
| O-1004 | Sète | 3 | 4 | 98,00 | 1–7 février 2027 |

Les deux hôtels portent les mêmes identifiants d'offre, avec leur propre nom d'hôtel.

**Persistance.** Chaque hôtel stocke ses données dans un fichier H2 sous `./donnees/` (dossier `source/hotel/donnees/`) : offres et réservations survivent à un redémarrage. Pour repartir de zéro, arrêter l'hôtel et supprimer le dossier `donnees/`. Pour un essai sans fichier, lancer avec le profil mémoire : `./mvnw spring-boot:run -Dspring-boot.run.profiles=memoire` (les données sont alors perdues à l'arrêt).

Les clés d'idempotence sont conservées en mémoire côté hôtel : elles sont perdues au redémarrage (voir 4).

### 2.4 Le client en ligne de commande

Dans un 6ᵉ terminal :

```bash
cd source/cli
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
mvn spring-boot:run
```

Menu : `1` rechercher, `2` réserver, `3` retrouver une réservation, `4` rejouer la dernière demande (même clé d'idempotence), `0` quitter. Le CLI conserve entre deux choix la dernière liste d'offres, la dernière clé et la dernière réservation.

Conventions de saisie :
- recherche : la ville peut rester vide (toutes les villes) ; les dates s'écrivent `AAAA-MM-JJ` ; une date ou un nombre invalide est ignoré avec un message (« Date ignorée… », « Nombre ignoré. ») ;
- réservation (choix `2`) : on saisit le **numéro** de l'offre dans la liste de la dernière recherche, puis le nom du client (obligatoire) ;
- retrouver une réservation (choix `3`) : on saisit la **référence complète** telle qu'elle a été affichée à la création (obligatoire) ;
- les refus et indisponibilités sont affichés (« Demande refusée… », « Service indisponible… ») sans interrompre le programme.

Arrêt : choisir `0` dans le menu pour le CLI ; `Ctrl+C` dans chaque terminal de serveur. 

### 2.5 Scénario minimal de vérification

1. Démarrer les cinq services (2.3), puis le CLI.
2. **Recherche** : choix `1`, ville `Montpellier`, dates du 10 au 15 janvier 2027. Le comparateur affiche les offres des deux agences, triées par prix (marges différentes : 10 % et 25 %).
3. **Réservation** : choix `2`, numéro d'une offre, nom du client ; la réservation est confirmée.
4. **Rejeu** : choix `4` ; la même clé d'idempotence ne crée pas de nouvelle réservation (« Demande déjà traitée »).
5. **Refus métier** : tenter de réserver de nouveau la même offre ; elle est signalée comme déjà réservée.
6. **Panne partielle** : arrêter un hôtel (ou le relancer avec `--hotel.panne=true`), relancer une recherche ; les offres de l'autre hôtel sont renvoyées avec l'incident signalé.
7. **Persistance** : arrêter et relancer un hôtel ; ses réservations sont toujours là.

### 2.6 Tests automatisés

```bash
cd source/hotel
./mvnw test -Dtest='ServiceReservationTest,ServiceOffreTest'
```

Ces 12 tests couvrent la logique métier de l'hôtel (conflits, version, idempotence, annulation). On cible volontairement ces deux classes : `HotelApplicationTests` démarre toute l'application et ne fait pas partie de la vérification fonctionnelle.

---

## 3. Autres éléments rendus

| Élément | Emplacement |
|---|---|
| Compte-rendu | `Compte-Rendu.pdf` |
| Relevés d'échanges HTTP | `releves/A0/` (appels de référence), `releves/A3/` (erreurs de l'hôtel), `releves/A5/` (cycle de vie d'une réservation) |
| Script qui produit les relevés | `releves.sh` (sections `a0`, `hotel`, `chaine`) |
| Vidéo de démonstration | `video/` ou lien dans `liens.txt` |
| Dépôt Git | lien dans `liens.txt` |

Dans les relevés, les adresses IP et IPv6 sont masquées. Les identifiants d'agence utilisés sont fictifs.

---

## 4. Limites connues

- Les clés d'idempotence sont stockées en mémoire côté hôtel : un redémarrage de l'hôtel les oublie (les réservations, elles, sont persistées).
- Les secrets d'agence sont en clair dans les fichiers de configuration : acceptable pour un TP, pas pour une production.
- Authentification en HTTP Basic sans TLS : les échanges ne sont pas chiffrés.
- Pas de PATCH, pas de partie bonus.
- Le projet suppose que les cinq ports (8081, 8082, 8201, 8202, 8301) sont libres sur la machine.
