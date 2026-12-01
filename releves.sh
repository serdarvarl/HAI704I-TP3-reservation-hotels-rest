#!/bin/bash
# Rejoue les échanges HTTP demandés par le sujet et enregistre chaque réponse dans releves/.
#
# Usage (depuis le dossier TP_3_pratique) :
#   ./releves.sh a0       étape A0  : services publics (réseau nécessaire)
#   ./releves.sh hotel    étapes A3 et A5 : un hôtel NEUF sur le port 8081 (profil memoire)
#   ./releves.sh chaine   étape A8.2 (trace) : 2 hôtels, 2 agences, comparateur, tous lancés
#
# Les secrets qui apparaissent (agence-a:essai-a, agence-b:essai-b) sont FICTIFS.
# Les adresses IP personnelles sont masquées automatiquement après chaque enregistrement.

set -u
RACINE="$(cd "$(dirname "$0")" && pwd)"
OUT="$RACINE/releves"

# curl sans barre de progression, erreurs réseau affichées.
curl() { command curl -sS "$@"; }

# Masque les IPv4 (sauf 127.0.0.1) et les IPv6 d'un fichier.
masquer() {
  perl -0pi -e '
    s/(?<![\w.:])(?!127\.0\.0\.1(?![\d.]))\d{1,3}(?:\.\d{1,3}){3}(?![\w.])/[IP masquée]/g;
    s/(?<![\w:])(?:[0-9a-fA-F]{1,4}:){4,7}[0-9a-fA-F]{1,4}(?![\w:])/[IP masquée]/g;
    s/(?<![\w:])[0-9a-fA-F:]*[0-9a-fA-F]::[0-9a-fA-F:]*(?![\w:])/[IP masquée]/g;
  ' "$1"
}

# capturer <sous-dossier> <nom> <commande>
capturer() {
  mkdir -p "$OUT/$1"
  local f="$OUT/$1/$2.txt"
  { echo "\$ $3"; echo; eval "$3" 2>&1; echo; } > "$f"
  masquer "$f"
  echo "  $1/$2.txt"
}

a0() {
  local G="https://data.geopf.fr/geocodage/search/"
  echo "A0.1 : géocodage IGN"
  capturer A0 01-geopf-200 "curl -i '$G?q=montpellier&limit=1'"
  capturer A0 02-geopf-verbose "curl -v '$G?q=montpellier&limit=1' -o /dev/null"
  capturer A0 03-geopf-sans-q-400 "curl -i '$G?limit=1'"
  local etag
  etag=$(command curl -sSI "$G?q=montpellier&limit=1" | tr -d '\r' | awk -F': ' 'tolower($1)=="etag"{print $2}')
  if [ -n "$etag" ]; then
    capturer A0 04-geopf-304 "curl -i -H 'If-None-Match: $etag' '$G?q=montpellier&limit=1'"
  else
    echo "  (pas d'ETag renvoyé par le service : relevé 04 non réalisé)"
  fi

  echo "A0.2 : GitHub et httpbingo"
  local GH="https://api.github.com/repos/spring-projects/spring-boot"
  capturer A0 05-github-200 "curl -i $GH | head -n 60"
  etag=$(command curl -sSI "$GH" | tr -d '\r' | awk -F': ' 'tolower($1)=="etag"{print $2}')
  if [ -n "$etag" ]; then
    capturer A0 06-github-304 "curl -i -H 'If-None-Match: $etag' $GH"
  fi
  capturer A0 07-github-404 "curl -i https://api.github.com/repos/spring-projects/depot-inexistant-hai704i"
  capturer A0 08-httpbingo-get "curl -i https://httpbingo.org/get"
  capturer A0 09-httpbingo-post "curl -i -X POST https://httpbingo.org/post -d 'a=1'"
  capturer A0 10-httpbingo-put "curl -i -X PUT https://httpbingo.org/put -d 'a=1'"
  capturer A0 11-httpbingo-patch "curl -i -X PATCH https://httpbingo.org/patch -d 'a=1'"
  capturer A0 12-httpbingo-delete "curl -i -X DELETE https://httpbingo.org/delete"
  capturer A0 13-httpbingo-409 "curl -i https://httpbingo.org/status/409"
  capturer A0 14-httpbingo-422 "curl -i https://httpbingo.org/status/422"
  capturer A0 15-httpbingo-503 "curl -i https://httpbingo.org/status/503"
  echo "Terminé. A0.3 (trois appels dans Postman) : captures d'écran à faire à la main."
}

hotel() {
  local H="http://localhost:8081/api/v1"
  local AUTH="-u agence-a:essai-a"
  local JSON="-H 'Content-Type: application/json'"

  echo "A3 : erreurs qui ne dépendent d'aucun état"
  capturer A3 400-parametre-invalide "curl -i '$H/offres?du=pas-une-date'"
  capturer A3 404-offre-inconnue "curl -i $H/offres/O-9999"
  capturer A3 405-methode-non-permise-Allow "curl -i -X DELETE $H/offres/O-1001"
  capturer A3 422-dates-incoherentes "curl -i '$H/offres?du=2027-01-15&au=2027-01-10'"
  capturer A3 415-type-non-supporte "curl -i $AUTH -X POST $H/reservations -H 'Content-Type: text/plain' -H 'Idempotency-Key: k-415' -d bonjour"
  capturer A3 400-json-illisible "curl -i $AUTH -X POST $H/reservations $JSON -H 'Idempotency-Key: k-400' -d '{\"offreId\":'"
  capturer A3 401-sans-secret "curl -i -X POST $H/reservations $JSON -H 'Idempotency-Key: k-401' -d '{\"offreId\":\"O-1001\",\"client\":\"Dupont\"}'"
  capturer A3 401-mauvais-secret "curl -i -u agence-a:mauvais -X POST $H/reservations $JSON -H 'Idempotency-Key: k-401b' -d '{\"offreId\":\"O-1001\",\"client\":\"Dupont\"}'"

  echo "A5 : cycle de vie d'une réservation"
  capturer A5 01-creation-201 "curl -i $AUTH -X POST $H/reservations $JSON -H 'Idempotency-Key: k-a5-1' -d '{\"offreId\":\"O-1001\",\"client\":\"Dupont\"}'"
  local REF
  REF=$(grep -o 'R-[0-9a-f]\{8\}' "$OUT/A5/01-creation-201.txt" | head -1)
  if [ -z "$REF" ]; then
    echo "ERREUR : pas de référence dans le relevé 01 (hôtel lancé ? profil memoire ? offre déjà prise ?)"
    return 1
  fi
  echo "  référence obtenue : $REF"
  capturer A5 02-lecture-200 "curl -i $AUTH $H/reservations/$REF"
  capturer A5 03-rejeu-meme-cle-200 "curl -i $AUTH -X POST $H/reservations $JSON -H 'Idempotency-Key: k-a5-1' -d '{\"offreId\":\"O-1001\",\"client\":\"Dupont\"}'"
  capturer A3 409-offre-deja-reservee "curl -i $AUTH -X POST $H/reservations $JSON -H 'Idempotency-Key: k-a5-2' -d '{\"offreId\":\"O-1001\",\"client\":\"Martin\"}'"
  capturer A5 04-modification-If-Match-200 "curl -i $AUTH -X PUT $H/reservations/$REF $JSON -H 'If-Match: \"1\"' -d '{\"client\":\"Martin\"}'"
  capturer A3 412-version-perimee "curl -i $AUTH -X PUT $H/reservations/$REF $JSON -H 'If-Match: \"1\"' -d '{\"client\":\"Durand\"}'"
  capturer A3 412-sans-If-Match "curl -i $AUTH -X PUT $H/reservations/$REF $JSON -d '{\"client\":\"Durand\"}'"
  capturer A3 422-corps-invalide "curl -i $AUTH -X PUT $H/reservations/$REF $JSON -H 'If-Match: \"2\"' -d '{\"client\":\"\"}'"
  capturer A5 05-annulation-204 "curl -i $AUTH -X DELETE $H/reservations/$REF"
  capturer A5 06-annulation-repetee-404 "curl -i $AUTH -X DELETE $H/reservations/$REF"
  capturer A5 07-offre-de-nouveau-libre "curl -i $H/offres/O-1001"
  echo "Terminé."
}

chaine() {
  local CMP="http://localhost:8301/api/v1"
  local JSON="-H 'Content-Type: application/json'"

  echo "Trace de bout en bout : comparateur -> agences -> hôtels"
  capturer A8 01-agence-A-marge-10 "curl -i 'http://localhost:8201/api/v1/offres?ville=Sete'"
  capturer A8 02-agence-B-marge-25 "curl -i 'http://localhost:8202/api/v1/offres?ville=Sete'"
  capturer A8 03-comparateur-offres-classees "curl -i '$CMP/offres?ville=Sete'"

  local OFFRE
  OFFRE=$(command curl -s "$CMP/offres" | python3 -c 'import sys,json; o=[x for x in json.load(sys.stdin)["offres"] if x["agence"]=="agence-a" and not x["reservee"]]; print(o[0]["id"] if o else "")')
  if [ -z "$OFFRE" ]; then
    echo "ERREUR : aucune offre libre via agence-a (relancer les hôtels avec un état neuf)."
    return 1
  fi
  local AUTRE="agence-b:${OFFRE#agence-a:}"
  local CLE="trace-$(date +%s)"
  echo "  offre utilisée : $OFFRE"

  capturer A8 04-reservation-201 "curl -i -X POST $CMP/reservations $JSON -H 'Idempotency-Key: $CLE' -d '{\"offreId\":\"$OFFRE\",\"client\":\"Dupont\"}'"
  local REF
  REF=$(grep -o '"reference":"[^"]*"' "$OUT/A8/04-reservation-201.txt" | head -1 | cut -d'"' -f4)
  if [ -z "$REF" ]; then
    echo "ERREUR : pas de référence dans le relevé 04."
    return 1
  fi
  echo "  référence obtenue : $REF"
  capturer A8 05-rejeu-meme-cle-200 "curl -i -X POST $CMP/reservations $JSON -H 'Idempotency-Key: $CLE' -d '{\"offreId\":\"$OFFRE\",\"client\":\"Dupont\"}'"
  capturer A8 06-meme-chambre-autre-agence-409 "curl -i -X POST $CMP/reservations $JSON -H 'Idempotency-Key: $CLE-b' -d '{\"offreId\":\"$AUTRE\",\"client\":\"Martin\"}'"
  capturer A8 07-lecture-200 "curl -i $CMP/reservations/$REF"
  capturer A8 08-lecture-inconnue-404 "curl -i $CMP/reservations/agence-a:atlantique:R-00000000"
  capturer A8 09-dates-incoherentes-422 "curl -i '$CMP/offres?du=2027-01-15&au=2027-01-10'"
  echo "Terminé."
}

case "${1:-}" in
  a0) a0 ;;
  hotel) hotel ;;
  chaine) chaine ;;
  *) echo "Usage : ./releves.sh a0 | hotel | chaine"; exit 1 ;;
esac
