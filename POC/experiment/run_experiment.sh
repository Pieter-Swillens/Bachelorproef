#!/usr/bin/env bash
# =================================================================================================
# run_experiment.sh - voert het volledige experiment van de bachelorproef uit, van data tot rapport.
#
#   1. controle van de benodigde tools
#   2. vastleggen van de omgeving (OS, hardware, JVM, Gradle, tools, broncode-hash)
#   3. binnenhalen van de datasets op vaste commits en controle van hun inhoud (boom-hash)
#   4. consolidatie van het SpamAssassin-corpus (datasets/legit/consolideer_spamassassin.sh)
#   5. bouwen van het project met de Gradle-wrapper (en uitvoeren van de bestaande tests)
#   6. uitvoeren van de pipeline: registreren -> dataset -> training -> evaluatie (REPEATS keer)
#   7. vergelijken van de herhalingen (reproduceerbaarheid)
#   8. opstellen van het rapport (Markdown, HTML, LaTeX en - indien pdflatex beschikbaar is - PDF)
#
# Gebruik:  ./experiment/run_experiment.sh [opties]      (zie --help)
# Compatibel met bash 3.2 (macOS) en nieuwer.
# =================================================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
CONFIG_FILE="$SCRIPT_DIR/config/experiment.env"
LIB="$SCRIPT_DIR/lib"

OFFLINE=0
RUN_TESTS=1
DO_CLEAN=1
REPORT_ONLY=""
CLI_SEED=""
CLI_SWEEP=""
SWEEP_GIVEN=0
DATA_ONLY=0
CLI_REPEATS=""
ORIGINAL_ARGS="$*"

usage() {
  cat <<'EOF'
Gebruik: ./experiment/run_experiment.sh [opties]

  --offline            geen netwerk: datasets moeten al in experiment/cache/ staan
  --skip-tests         voer `gradle test` niet uit
  --no-clean           doe geen `gradle clean` voor de build
  --seed N             seed voor de opsplitsing en de uitlegsteekproef (standaard: zie experiment.env)
  --sweep-seeds LIJST  komma-gescheiden extra seeds, of '' voor geen sweep
  --repeats N          aantal volledige herhalingen voor de reproduceerbaarheidscontrole
  --data-only          haal enkel de datasets binnen en consolideer ze (stap 1-4)
  --report-only MAP    stel enkel het rapport opnieuw op voor een bestaande run-map
  -h, --help           deze hulp

Alle versies en parameters staan in experiment/config/experiment.env.
EOF
}

while [ $# -gt 0 ]; do
  case "$1" in
    --offline) OFFLINE=1 ;;
    --skip-tests) RUN_TESTS=0 ;;
    --no-clean) DO_CLEAN=0 ;;
    --seed) CLI_SEED="$2"; shift ;;
    --sweep-seeds) CLI_SWEEP="$2"; SWEEP_GIVEN=1; shift ;;
    --data-only) DATA_ONLY=1 ;;
    --repeats) CLI_REPEATS="$2"; shift ;;
    --report-only) REPORT_ONLY="$2"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Onbekende optie: $1" >&2; usage; exit 2 ;;
  esac
  shift
done

# ---- hulpfuncties ---------------------------------------------------------------------------------
log()  { printf '[%s] %s\n' "$(date -u +%H:%M:%S)" "$*"; }
step() { printf '\n[%s] ===== %s =====\n' "$(date -u +%H:%M:%S)" "$*"; }
warn() { printf '[%s] WAARSCHUWING: %s\n' "$(date -u +%H:%M:%S)" "$*" >&2; }
die()  { printf '[%s] FOUT: %s\n' "$(date -u +%H:%M:%S)" "$*" >&2; exit 1; }

sha256() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -d' ' -f1
  else shasum -a 256 "$1" | cut -d' ' -f1; fi
}

need() { command -v "$1" >/dev/null 2>&1 || die "'$1' niet gevonden. $2"; }

make_report() {
  local run_dir="$1"
  step "Rapport opstellen"
  python3 "$LIB/report.py" --run-dir "$run_dir"
  if command -v pdflatex >/dev/null 2>&1; then
    log "pdflatex gevonden: PDF compileren"
    ( cd "$run_dir/rapport" \
      && pdflatex -interaction=nonstopmode -halt-on-error rapport-standalone.tex >pdflatex.log 2>&1 \
      && pdflatex -interaction=nonstopmode -halt-on-error rapport-standalone.tex >>pdflatex.log 2>&1 \
      && mv rapport-standalone.pdf rapport.pdf \
      && rm -f rapport-standalone.aux rapport-standalone.log rapport-standalone.out rapport-standalone.toc ) \
      || warn "PDF compileren mislukt; zie $run_dir/rapport/pdflatex.log. Markdown, HTML en TeX zijn wel beschikbaar."
  else
    log "pdflatex niet gevonden: geen PDF gemaakt (rapport.tex kan met \\input in de bachelorproef worden opgenomen)"
  fi
}

if [ -n "$REPORT_ONLY" ]; then
  need python3 "Installeer Python 3 (>= 3.8)."
  make_report "$(cd "$REPORT_ONLY" && pwd)"
  exit 0
fi

# ---- configuratie inlezen -------------------------------------------------------------------------
[ -f "$CONFIG_FILE" ] || die "Configuratiebestand ontbreekt: $CONFIG_FILE"
# shellcheck disable=SC1090
. "$CONFIG_FILE"
[ -n "$CLI_SEED" ] && SEED="$CLI_SEED"
[ "$SWEEP_GIVEN" -eq 1 ] && SWEEP_SEEDS="$CLI_SWEEP"
[ -n "$CLI_REPEATS" ] && REPEATS="$CLI_REPEATS"
[ "$REPEATS" -ge 1 ] 2>/dev/null || die "REPEATS moet minstens 1 zijn"

# ---- run-map en logging ---------------------------------------------------------------------------
RUN_ID="$(date -u +%Y%m%dT%H%M%SZ)"
RUN_DIR="$SCRIPT_DIR/runs/$RUN_ID"
META="$RUN_DIR/meta"
WORK="$RUN_DIR/work"
CACHE="$SCRIPT_DIR/cache"
mkdir -p "$META" "$WORK" "$CACHE"
exec > >(tee -a "$RUN_DIR/run.log") 2>&1

START_EPOCH="$(date +%s)"
TIMESTAMP_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
log "Run-map: $RUN_DIR"

# ---- 1. tools -------------------------------------------------------------------------------------
step "1/8 Controle van de tools"
need git "Installeer Git."
need jq "Installeer jq (macOS: brew install jq; Debian/Ubuntu: apt install jq). Het consolidatiescript heeft het nodig."
need python3 "Installeer Python 3 (>= 3.8)."
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then JAVA="$JAVA_HOME/bin/java"; else need java "Installeer een JDK (>= 17) of zet JAVA_HOME."; JAVA="$(command -v java)"; fi
[ -x "$PROJECT_ROOT/gradlew" ] || die "gradlew niet uitvoerbaar in $PROJECT_ROOT"
JAVA_MAJOR="$("$JAVA" -version 2>&1 | head -1 | sed -E 's/.*"([0-9]+)(\.[0-9]+)*.*/\1/')"
[ "${JAVA_MAJOR:-0}" -ge 17 ] 2>/dev/null || die "Java $JAVA_MAJOR gevonden; Gradle 9 vereist minstens Java 17."
log "java: $("$JAVA" -version 2>&1 | head -1)"
log "git: $(git --version)   jq: $(jq --version)   python: $(python3 --version 2>&1)"
export TZ=UTC

# ---- 2. omgeving ----------------------------------------------------------------------------------
step "2/8 Omgeving vastleggen"
python3 "$LIB/collect.py" env --out "$META/env.json" --repo-root "$PROJECT_ROOT" --java "$JAVA" \
  --gradlew "$PROJECT_ROOT/gradlew" --timestamp "$TIMESTAMP_UTC"
python3 "$LIB/collect.py" fingerprint --root "$PROJECT_ROOT" --out "$META/source.json"
CONFIG_HASH="$(sha256 "$CONFIG_FILE")"
log "broncode-hash: $(jq -r .sha256 "$META/source.json")"
log "configuratie-hash: $CONFIG_HASH"

# ---- 3. datasets ----------------------------------------------------------------------------------
step "3/8 Datasets binnenhalen op vaste commits"

fetch_repo() { # url commit dir
  local url="$1" commit="$2" dir="$3"
  if [ ! -d "$dir/.git" ]; then
    mkdir -p "$dir"; git init -q "$dir"; git -C "$dir" remote add origin "$url"
  fi
  if ! git -C "$dir" cat-file -e "${commit}^{commit}" 2>/dev/null; then
    [ "$OFFLINE" -eq 0 ] || die "Offline, maar commit $commit ontbreekt in $dir"
    log "ophalen van $url @ $commit"
    git -C "$dir" fetch -q --depth 1 origin "$commit" \
      || die "Kon commit $commit niet ophalen van $url (bestaat de commit nog?)"
  fi
  git -C "$dir" -c advice.detachedHead=false checkout -q --force "$commit"
  [ "$(git -C "$dir" rev-parse HEAD)" = "$commit" ] || die "Uitgecheckte commit in $dir wijkt af van $commit"
}

PP_DIR="$CACHE/phishing_pot"
SA_DIR="$CACHE/datasets-spam-assassin"
fetch_repo "$PHISHING_POT_URL" "$PHISHING_POT_COMMIT" "$PP_DIR"
fetch_repo "$SPAMASSASSIN_URL" "$SPAMASSASSIN_COMMIT" "$SA_DIR"

# Controleer dat de werkmap niet is aangepast ten opzichte van de commit (anders zou de boom-hash liegen)
for d in "$PP_DIR" "$SA_DIR"; do
  [ -z "$(git -C "$d" status --porcelain --untracked-files=no)" ] || die "Werkmap $d heeft wijzigingen ten opzichte van de commit"
done

PP_TREE="$(git -C "$PP_DIR" rev-parse "HEAD:$PHISHING_POT_SUBDIR")"
PP_COUNT="$(find "$PP_DIR/$PHISHING_POT_SUBDIR" -type f -name '*.eml' | wc -l | tr -d ' ')"
PP_DATE="$(git -C "$PP_DIR" log -1 --format=%cI)"
PP_MSG="$(git -C "$PP_DIR" log -1 --format=%s)"
SA_DATE="$(git -C "$SA_DIR" log -1 --format=%cI)"
log "Phishing Pot: $PP_COUNT .eml-bestanden, boom-hash $PP_TREE"

SA_TREES="{}"
for part in easy-ham-1 easy-ham-2 hard-ham-1; do
  t="$(git -C "$SA_DIR" rev-parse "HEAD:data/$part")"
  SA_TREES="$(printf '%s' "$SA_TREES" | jq -c --arg k "$part" --arg v "$t" '. + {($k): $v}')"
done

# ---- 4. consolidatie ------------------------------------------------------------------------------
step "4/8 Consolidatie van het SpamAssassin-corpus"
LEGIT_DIR="$WORK/spamassassin"
mkdir -p "$LEGIT_DIR/data"
for part in easy-ham-1 easy-ham-2 hard-ham-1; do cp -R "$SA_DIR/data/$part" "$LEGIT_DIR/data/$part"; done
bash "$PROJECT_ROOT/datasets/legit/consolideer_spamassassin.sh" "$LEGIT_DIR" --apply | tee "$META/consolidatie.log"

PER_PART="{}"
LEGIT_TOTAL=0
for part in easy-ham-1 easy-ham-2 hard-ham-1; do
  c="$(find "$LEGIT_DIR" -maxdepth 1 -name "${part}_*.txt" | wc -l | tr -d ' ')"
  PER_PART="$(printf '%s' "$PER_PART" | jq -c --arg k "$part" --argjson v "$c" '. + {($k): $v}')"
  LEGIT_TOTAL=$((LEGIT_TOTAL + c))
done
EXCLUDED=0; [ -f "$LEGIT_DIR/verwijderd.log" ] && EXCLUDED="$(wc -l < "$LEGIT_DIR/verwijderd.log" | tr -d ' ')"
MANIFEST_SHA="$(sha256 "$LEGIT_DIR/manifest.jsonl")"
log "legitieme e-mails na consolidatie: $LEGIT_TOTAL (uitgesloten: $EXCLUDED)"
if [ "$LEGIT_TOTAL" -ne "$EXPECTED_LEGIT_TOTAL" ]; then
  msg="Aantal legitieme e-mails ($LEGIT_TOTAL) wijkt af van de methodologie ($EXPECTED_LEGIT_TOTAL)"
  if [ "$EXPECTED_COUNT_POLICY" = "fail" ]; then die "$msg"; else warn "$msg"; fi
fi

TRANCO_DIR="$PROJECT_ROOT/code/infra/backend-adapters/tranco-adapter/src/main/resources/tranco"
TRANCO_CSV="$(find "$TRANCO_DIR" -maxdepth 1 -name '*.csv' | sort | head -1)"
TRANCO_REF="$(grep -m1 'We use the Tranco list' "$TRANCO_DIR/reference.md" | cut -c1-300 || true)"
[ -n "$TRANCO_REF" ] || TRANCO_REF="$(head -c 300 "$TRANCO_DIR/reference.md" | tr '\n' ' ')"

jq -n \
  --arg ppUrl "$PHISHING_POT_URL" --arg ppCommit "$PHISHING_POT_COMMIT" --arg ppDate "$PP_DATE" --arg ppMsg "$PP_MSG" \
  --arg ppTree "$PP_TREE" --arg ppSub "$PHISHING_POT_SUBDIR" --argjson ppCount "$PP_COUNT" \
  --arg saUrl "$SPAMASSASSIN_URL" --arg saCommit "$SPAMASSASSIN_COMMIT" --arg saDate "$SA_DATE" \
  --argjson saTrees "$SA_TREES" --argjson perPart "$PER_PART" --argjson legitTotal "$LEGIT_TOTAL" \
  --argjson excluded "$EXCLUDED" --arg manifest "$MANIFEST_SHA" \
  --arg trFile "$(basename "$TRANCO_CSV")" --arg trSha "$(sha256 "$TRANCO_CSV")" \
  --argjson trLines "$(wc -l < "$TRANCO_CSV" | tr -d ' ')" --arg trRef "$TRANCO_REF" \
  '{phishingPot:{url:$ppUrl,commit:$ppCommit,commitDatum:$ppDate,commitBericht:$ppMsg,treeHash:$ppTree,treePad:$ppSub,aantalBestanden:$ppCount},
    spamAssassin:{url:$saUrl,commit:$saCommit,commitDatum:$saDate,treeHashes:$saTrees,aantalBestandenGebruikt:$legitTotal,
      consolidatie:{perPartitie:$perPart,totaal:$legitTotal,uitgesloten:$excluded,manifestSha256:$manifest}},
    tranco:{bestand:$trFile,sha256:$trSha,regels:$trLines,referentie:$trRef}}' > "$META/datasets.json"

if [ "$DATA_ONLY" -eq 1 ]; then
  step "Klaar (--data-only)"; log "Legitiem: $LEGIT_DIR   Phishing: $PP_DIR/$PHISHING_POT_SUBDIR"; exit 0
fi

# ---- 5. build en tests ----------------------------------------------------------------------------
step "5/8 Project bouwen"
GRADLE_FLAGS="--no-daemon --console=plain --no-configuration-cache --no-build-cache"
cd "$PROJECT_ROOT"
if [ "$DO_CLEAN" -eq 1 ]; then ./gradlew $GRADLE_FLAGS clean 2>&1 | tail -3; fi
./gradlew $GRADLE_FLAGS :main:installDist 2>&1 | tail -15
INSTALL="$PROJECT_ROOT/code/main/build/install/poc"
[ -d "$INSTALL/lib" ] || die "installDist leverde geen $INSTALL/lib op"
[ -n "$(find "$INSTALL/lib" -maxdepth 1 -name 'main*.jar')" ] || die "main.jar ontbreekt in $INSTALL/lib"
python3 "$LIB/collect.py" jars --dir "$INSTALL/lib" --out "$META/jars.json"
./gradlew $GRADLE_FLAGS -q :main:dependencies --configuration runtimeClasspath > "$META/dependencies.txt" 2>&1 || warn "dependency-overzicht mislukt"
python3 "$LIB/collect.py" deps --file "$META/dependencies.txt" --out "$META/deps.json"

if [ "$RUN_TESTS" -eq 1 ]; then
  step "5b/8 Bestaande tests uitvoeren"
  ./gradlew $GRADLE_FLAGS test --continue 2>&1 | tail -15 || warn "sommige tests zijn mislukt (zie rapport)"
  python3 "$LIB/collect.py" junit --dirs "$PROJECT_ROOT/code" --out "$META/tests.json"
fi

# ---- 6. experiment --------------------------------------------------------------------------------
step "6/8 Experiment uitvoeren ($REPEATS herhaling(en))"
JVM_OPTS="-Xmx$HEAP $JVM_FIXED_OPTS"
PIPELINE_RC=0
REPS=""
i=1
while [ "$i" -le "$REPEATS" ]; do
  REP="$RUN_DIR/rep$i"
  mkdir -p "$REP/logs"
  log "--- herhaling $i van $REPEATS ---"
  rc=0
  # shellcheck disable=SC2086
  "$JAVA" $JVM_OPTS -Dpoc.log.dir="$REP/logs" -cp "$INSTALL/lib/*" \
    io.pieterswillens.poc.main.ExperimentEntrypointKt \
    --legit-dir "$LEGIT_DIR" --phishing-dir "$PP_DIR/$PHISHING_POT_SUBDIR" \
    --output-dir "$REP" --seed "$SEED" --sweep-seeds "$SWEEP_SEEDS" || rc=$?
  if [ "$rc" -ne 0 ] && [ "$rc" -ne 3 ]; then
    [ -f "$REP/resultaat.json" ] || die "Runner crashte (exitcode $rc) zonder resultaat; zie $REP/logs"
  fi
  [ "$rc" -eq 0 ] || PIPELINE_RC=3
  REPS="$REPS $REP"
  i=$((i + 1))
done

# ---- 7. reproduceerbaarheid -----------------------------------------------------------------------
step "7/8 Herhalingen vergelijken"
if [ "$REPEATS" -gt 1 ]; then
  # shellcheck disable=SC2086
  python3 "$LIB/collect.py" compare --runs $REPS --out "$META/repro.json"
  jq -r '"volledig reproduceerbaar: \(.volledigReproduceerbaar)"' "$META/repro.json"
else
  log "slechts 1 herhaling: geen vergelijking"
fi

# ---- 8. rapport -----------------------------------------------------------------------------------
KOTLIN_VERSION="$(grep -E '^kotlin = ' "$PROJECT_ROOT/gradle/libs.versions.toml" | head -1 | sed -E 's/.*"([^"]+)".*/\1/')"
GRADLE_WRAPPER="$(grep distributionUrl "$PROJECT_ROOT/gradle/wrapper/gradle-wrapper.properties" | sed -E 's/.*gradle-([0-9.]+)-.*/\1/')"
jq -n --arg t "$TIMESTAMP_UTC" --arg jvm "$JVM_OPTS" --arg k "$KOTLIN_VERSION" --arg g "$GRADLE_WRAPPER" \
  --arg c "$CONFIG_HASH" --arg cmd "./experiment/run_experiment.sh $ORIGINAL_ARGS" --arg seed "$SEED" \
  --arg sweep "$SWEEP_SEEDS" --argjson reps "$REPEATS" \
  '{tijdstipUtc:$t,jvmOpties:$jvm,kotlinVersie:$k,gradleWrapper:$g,configHash:$c,commando:$cmd,seed:$seed,sweepSeeds:$sweep,herhalingen:$reps}' \
  > "$META/run.json"

make_report "$RUN_DIR"
ln -sfn "$RUN_ID" "$SCRIPT_DIR/runs/latest"

ELAPSED=$(( $(date +%s) - START_EPOCH ))
step "Klaar in ${ELAPSED}s"
log "Rapport:  $RUN_DIR/rapport/rapport.html  (ook .md, .tex en - indien beschikbaar - .pdf)"
log "Samenvatting voor de bachelorproef: $RUN_DIR/rapport/samenvatting.tex"
log "Ruwe data: $RUN_DIR/rep1/resultaat.json"
[ "$PIPELINE_RC" -eq 0 ] || { warn "De pipeline meldde fouten; zie het rapport en de logs."; exit 3; }
