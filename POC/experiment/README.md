# Experiment: van data tot rapport

Eén commando voert het volledige experiment uit dat in de methodologie van de bachelorproef is beschreven:

```bash
./experiment/run_experiment.sh
```

## Wat het script doet

| Stap | Actie |
|---|---|
| 1 | Controle van Git, jq, Python 3, Java (>= 17) |
| 2 | Vastleggen van OS, hardware, JVM, Gradle, tools en een SHA-256 over alle broncode |
| 3 | Datasets ophalen **op vaste commits** (zie `config/experiment.env`) en de inhoud controleren via de Git-boomhash |
| 4 | SpamAssassin consolideren met `datasets/legit/consolideer_spamassassin.sh` (MD5-controle, 4149 verwacht) |
| 5 | `gradle clean :main:installDist` met de wrapper, daarna `gradle test` |
| 6 | Pipeline uitvoeren in één JVM: registreren → dataset (70/30) → training (5-fold CV) → evaluatie + uitlegcontrole |
| 7 | Stap 6 `REPEATS` keer herhalen in afzonderlijke JVM's en de uitkomsten vergelijken |
| 8 | Rapport opstellen: `rapport.tex` (vervangt de inhoud van `resultaten.tex`; begint met `\chapter{Resultaten}`), `samenvatting.tex` (ingevulde samenvatting; begint met `\chapter{Samenvatting}`), `rapport.html`, `rapport.md`, `rapport-standalone.tex` en, als `pdflatex` beschikbaar is, `rapport.pdf` |

Uitvoer staat in `experiment/runs/<tijdstip>/` (`runs/latest` verwijst naar de laatste run).

## Opties

```
--offline            geen netwerk (datasets moeten al in experiment/cache/ staan)
--skip-tests         sla `gradle test` over
--no-clean           geen `gradle clean`
--seed N             andere seed voor opsplitsing en uitlegsteekproef
--sweep-seeds LIJST  extra seeds voor een aanvullende gevoeligheidsanalyse (standaard uit; komt dan als extra sectie in het rapport)
--repeats N          aantal herhalingen voor de reproduceerbaarheidscontrole
--data-only          enkel datasets binnenhalen en consolideren
--report-only MAP    rapport opnieuw opstellen voor een bestaande run-map
```

## Reproduceerbaarheid: wat is vastgelegd

- **Datasets**: commit-SHA's in `config/experiment.env`; het script faalt als de uitgecheckte commit of een gewijzigde werkmap afwijkt.
  De boomhash van de gebruikte mappen komt in het rapport.
- **Opsplitsing / CV**: vaste seeds, deterministische sortering voor de shuffle.
- **Registratievolgorde**: legitiem eerst, dan phishing, gesorteerd op pad (bepaalt welke e-mail wint bij dezelfde Message-ID).
- **Labels**: komen uit de opgegeven mappen, niet uit een padfragment zoals in de CLI (`"legit"`/`"phishing"` in het pad).
- **JVM**: vaste taal, land, tijdzone en codering; heap via `HEAP`.
- **Build**: Gradle-wrapper (9.3.0), versiecatalogus, geen build- of configuratiecache.
- **Controle**: de pipeline draait `REPEATS` keer; het resultaat staat in de console en in `meta/repro.json` (resultaten, scores en registratie byte-voor-byte gelijk?).
- **Het rapport zelf** blijft bewust compact: OS, CPU, geheugen, Java/JVM, Kotlin, Gradle, commits en boomhashes van de datasets en de Tranco-lijst.
  Alle overige vastgelegde gegevens staan in `runs/<tijdstip>/meta/`: jars met SHA-256, opgeloste dependencies, broncode-hash, testresultaten en hash van `experiment.env`.

Een andere dataset-snapshot gebruiken? Pas enkel de commit-SHA's aan in `config/experiment.env`.

## Bestanden

- `run_experiment.sh` - orkestratie
- `config/experiment.env` - versies en parameters
- `lib/collect.py` - omgeving, hashes, JUnit-samenvatting, vergelijking van herhalingen
- `lib/report.py` - rapportgenerator (enkel Python-standaardbibliotheek)
- `code/main/src/main/kotlin/io/pieterswillens/poc/main/ExperimentEntrypoint.kt` - de runner; gebruikt dezelfde use cases als de CLI en wijzigt geen domeinlogica

## Let op

- De bewijsteksten in het rapport komen uit publieke corpora en kunnen adressen van derden bevatten.
- `experiment/cache/` bevat ongeveer 1,5 GB aan Phishing Pot.
- Voor Gradle- en dependency-downloads is netwerktoegang nodig (Maven Central, Gradle-services).
