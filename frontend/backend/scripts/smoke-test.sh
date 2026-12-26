#!/usr/bin/env bash
set -euo pipefail

API="${API:-http://localhost:8080/api/v1}"
PASSWORD="${DEMO_PASSWORD:-Estin2026dev}"
STUDENT_EMAIL="${SMOKE_STUDENT:-riad.demo@estin.dz}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

json() { python3 -c "import sys, json; d = json.load(sys.stdin); print(eval('d' + sys.argv[1]))" "$1"; }

call() {
    local method="$1" path="$2" token="$3" body="${4:-}"
    local status
    if [ -n "$body" ]; then
        status=$(curl -s -o "$WORK/out" -w '%{http_code}' -X "$method" "$API$path" \
            -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d "$body")
    else
        status=$(curl -s -o "$WORK/out" -w '%{http_code}' -X "$method" "$API$path" -H "Authorization: Bearer $token")
    fi
    echo "$status"
}

expect() {
    local expected="$1" actual="$2" label="$3"
    if [ "$expected" != "$actual" ]; then
        echo "FAIL  $label (attendu $expected, reçu $actual)"
        cat "$WORK/out"; echo
        exit 1
    fi
    echo "OK    $label"
}

login() {
    curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
        -d "{\"email\":\"$1\",\"password\":\"$PASSWORD\"}" | json "['data']['accessToken']"
}

upload() {
    local token="$1" path="$2" kind="${3:-}"
    local query=""
    [ -n "$kind" ] && query="?kind=$kind"
    curl -s -o "$WORK/out" -w '%{http_code}' -X POST "$API$path/documents$query" \
        -H "Authorization: Bearer $token" -F "file=@$WORK/proof.pdf;type=application/pdf"
}

printf '%%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%%%EOF\n' > "$WORK/proof.pdf"
printf 'PK\003\004 not a pdf' > "$WORK/fake.pdf"

STUDENT=$(login "$STUDENT_EMAIL")
REVIEWER=$(login examinateur.demo@estin.dz)
SUPER=$(login superadmin.demo@estin.dz)
echo "OK    connexions étudiant, examinateur, administrateur habilité"

expect 403 "$(call GET /admin/records "$STUDENT")" "un étudiant n'accède pas à l'administration"

declare -a IDS=()
for i in 1 2; do
    body="{\"title\":\"Certification smoke $i $RANDOM\",\"issuer\":\"Cisco\",\"domain\":\"Cybersecurite\",\"obtainedAt\":\"2026-0$i-15\",\"durationHours\":40}"
    expect 201 "$(call POST /certifications "$STUDENT" "$body")" "brouillon certification $i"
    id=$(json "['data']['id']" < "$WORK/out")
    expect 422 "$(call POST "/certifications/$id/submit" "$STUDENT")" "soumission refusée sans justificatif"
    expect 201 "$(upload "$STUDENT" "/certifications/$id")" "justificatif PDF déposé"
    expect 200 "$(call POST "/certifications/$id/submit" "$STUDENT")" "certification $i soumise"
    IDS+=("$id")
done

for i in 1 2; do
    body="{\"title\":\"Stage smoke $i\",\"organization\":\"Entreprise $RANDOM\",\"startDate\":\"2025-0$((i + 1))-01\",\"endDate\":\"2025-0$((i + 2))-28\",\"missions\":\"Developpement backend\"}"
    expect 201 "$(call POST /internships "$STUDENT" "$body")" "brouillon stage $i"
    id=$(json "['data']['id']" < "$WORK/out")
    status=$(curl -s -o "$WORK/out" -w '%{http_code}' -X POST "$API/internships/$id/documents?kind=INTERNSHIP_ATTESTATION" \
        -H "Authorization: Bearer $STUDENT" -F "file=@$WORK/fake.pdf;type=application/pdf")
    expect 415 "$status" "faux PDF rejeté"
    for kind in INTERNSHIP_ATTESTATION INTERNSHIP_AGREEMENT INTERNSHIP_REPORT; do
        expect 201 "$(upload "$STUDENT" "/internships/$id" "$kind")" "pièce $kind"
    done
    expect 200 "$(call POST "/internships/$id/submit" "$STUDENT")" "stage $i soumis"
    IDS+=("$id")
done

expect 200 "$(call GET /me/eligibility "$STUDENT")" "admissibilité lue"
echo "      statut : $(json "['data']['status']" < "$WORK/out")"

expect 422 "$(call POST "/admin/records/${IDS[0]}/decision" "$REVIEWER" '{"decision":"REJECTED"}')" "refus sans motif impossible"

for index in 0 1 2; do
    expect 200 "$(call POST "/admin/records/${IDS[$index]}/decision" "$REVIEWER" '{"decision":"APPROVED"}')" "dossier $((index + 1)) validé"
done
expect 200 "$(call GET /me/eligibility "$STUDENT")" "admissibilité après 3 validations"
echo "      statut : $(json "['data']['status']" < "$WORK/out") (attendu PENDING_REVIEW)"

expect 200 "$(call POST "/admin/records/${IDS[3]}/decision" "$REVIEWER" '{"decision":"APPROVED"}')" "4e dossier validé"
expect 200 "$(call GET /me/eligibility "$STUDENT")" "admissibilité après 4 validations"
echo "      statut : $(json "['data']['status']" < "$WORK/out") (attendu ELIGIBLE)"

expect 403 "$(call POST "/admin/records/${IDS[3]}/cancel-approval" "$REVIEWER" '{"newStatus":"REJECTED","reason":"Test"}')" "l'examinateur ne peut pas annuler une validation"
expect 200 "$(call POST "/admin/records/${IDS[3]}/cancel-approval" "$SUPER" '{"newStatus":"NEEDS_COMPLETION","reason":"Rapport illisible"}')" "annulation motivée par l'administrateur habilité"
expect 200 "$(call GET /me/eligibility "$STUDENT")" "admissibilité recalculée"
echo "      statut : $(json "['data']['status']" < "$WORK/out") (attendu PENDING_REVIEW)"

expect 200 "$(call GET /me/notifications "$STUDENT")" "notifications de l'étudiant"
expect 200 "$(call GET "/admin/records/${IDS[3]}" "$REVIEWER")" "détail administrateur avec historique"
expect 200 "$(call GET /admin/dashboard "$REVIEWER")" "tableau de bord"

status=$(curl -s -o "$WORK/export.xlsx" -w '%{http_code}' -X POST "$API/admin/exports" \
    -H "Authorization: Bearer $SUPER" -H 'Content-Type: application/json' -d '{"format":"XLSX","report":"ELIGIBILITY"}')
expect 200 "$status" "export Excel"
status=$(curl -s -o "$WORK/export.pdf" -w '%{http_code}' -X POST "$API/admin/exports" \
    -H "Authorization: Bearer $SUPER" -H 'Content-Type: application/json' -d '{"format":"PDF","report":"DOSSIERS"}')
expect 200 "$status" "export PDF"

echo
echo "Scénario complet réussi. Pour rejouer depuis zéro : docker compose down -v && docker compose up --build"
