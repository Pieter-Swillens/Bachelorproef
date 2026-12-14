#!/usr/bin/env python3
"""Hulpprogramma voor run_experiment.sh (enkel Python-standaardbibliotheek, >= 3.8).

Subcommando's:
  env          verzamelt informatie over besturingssysteem, hardware en tools
  fingerprint  berekent een hash over de broncode van het proof of concept
  jars         berekent SHA-256 van alle runtime-jars
  deps         zet de Gradle-afhankelijkheidsboom om naar een lijst van opgeloste versies
  junit        vat JUnit-XML-testresultaten samen
  compare      vergelijkt herhaalde runs op identieke uitkomst
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
import os
import platform
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def run(cmd, cwd=None, env=None):
    """Voert een commando uit en geeft de uitvoer terug (of None als het niet bestaat/faalt)."""
    try:
        p = subprocess.run(cmd, cwd=cwd, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           universal_newlines=True, timeout=120)
        return p.stdout.strip() if p.returncode == 0 else None
    except (OSError, subprocess.SubprocessError):
        return None


def first_line(text):
    return text.splitlines()[0].strip() if text else None


# ----------------------------------------------------------------------------------------------
def cmd_env(args):
    info = {}
    info["tijdstipUtc"] = args.timestamp
    os_info = {
        "systeem": platform.system(),
        "release": platform.release(),
        "kernelVersie": platform.version(),
        "architectuur": platform.machine(),
    }
    if platform.system() == "Darwin":
        os_info["distributie"] = "macOS " + (run(["sw_vers", "-productVersion"]) or "?")
        os_info["build"] = run(["sw_vers", "-buildVersion"])
        os_info["cpu"] = run(["sysctl", "-n", "machdep.cpu.brand_string"])
        mem = run(["sysctl", "-n", "hw.memsize"])
        os_info["geheugenMiB"] = int(mem) // (1024 * 1024) if mem and mem.isdigit() else None
        os_info["logischeCores"] = int(run(["sysctl", "-n", "hw.logicalcpu"]) or 0) or None
    else:
        pretty = None
        try:
            for line in Path("/etc/os-release").read_text().splitlines():
                if line.startswith("PRETTY_NAME="):
                    pretty = line.split("=", 1)[1].strip().strip('"')
        except OSError:
            pass
        os_info["distributie"] = pretty
        cpu = None
        try:
            for line in Path("/proc/cpuinfo").read_text().splitlines():
                if line.lower().startswith("model name"):
                    cpu = line.split(":", 1)[1].strip()
                    break
        except OSError:
            pass
        os_info["cpu"] = cpu
        try:
            for line in Path("/proc/meminfo").read_text().splitlines():
                if line.startswith("MemTotal:"):
                    os_info["geheugenMiB"] = int(line.split()[1]) // 1024
        except OSError:
            os_info["geheugenMiB"] = None
        os_info["logischeCores"] = os.cpu_count()
    info["besturingssysteem"] = os_info
    info["omgevingsvariabelen"] = {k: os.environ.get(k) for k in
                                   ("LANG", "LC_ALL", "TZ", "JAVA_HOME", "JAVA_TOOL_OPTIONS", "GRADLE_OPTS")}

    env = dict(os.environ)
    java = args.java or "java"
    tools = {
        "java": run([java, "-version"], env=env),
        "git": first_line(run(["git", "--version"])),
        "jq": first_line(run(["jq", "--version"])),
        "python": sys.version.split()[0] + " (" + platform.python_implementation() + ")",
        "bash": os.environ.get("BASH_VERSION") or first_line(run(["bash", "--version"])),
    }
    gradle = run([args.gradlew, "--version", "--console=plain"], cwd=args.repo_root, env=env) if args.gradlew else None
    tools["gradle"] = gradle
    info["tools"] = tools
    info["pythonImplementatie"] = platform.python_implementation()
    Path(args.out).write_text(json.dumps(info, indent=2, ensure_ascii=False))


# ----------------------------------------------------------------------------------------------
SOURCE_EXCLUDE_DIRS = {"build", "out", ".gradle", ".idea", ".kotlin", "logs", "datasets", "experiment", ".git",
                       "__MACOSX", ".cache"}
SOURCE_SUFFIXES = {".kt", ".kts", ".toml", ".properties", ".xml", ".csv", ".eml", ".txt", ".sh"}


def cmd_fingerprint(args):
    root = Path(args.root)
    entries = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in SOURCE_EXCLUDE_DIRS)
        for name in sorted(filenames):
            p = Path(dirpath) / name
            if p.suffix in SOURCE_SUFFIXES or name in ("gradlew", "gradlew.bat"):
                entries.append((p.relative_to(root).as_posix(), sha256_file(p)))
    entries.sort()
    digest = hashlib.sha256("\n".join("%s  %s" % (h, f) for f, h in entries).encode()).hexdigest()
    git = {}
    if (root / ".git").exists():
        git["commit"] = run(["git", "rev-parse", "HEAD"], cwd=root)
        status = run(["git", "status", "--porcelain"], cwd=root)
        git["werkmapIsVuil"] = bool(status)
        git["branch"] = run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=root)
    out = {"aantalBestanden": len(entries), "sha256": digest, "git": git,
           "bestanden": [{"pad": f, "sha256": h} for f, h in entries]}
    Path(args.out).write_text(json.dumps(out, indent=2))


def cmd_jars(args):
    lib = Path(args.dir)
    jars = [{"bestand": p.name, "sha256": sha256_file(p), "bytes": p.stat().st_size}
            for p in sorted(lib.glob("*.jar"))]
    Path(args.out).write_text(json.dumps(jars, indent=2))


def cmd_deps(args):
    """Leest `gradle dependencies`-uitvoer en geeft de opgeloste group:artifact:versie terug."""
    pattern = re.compile(r"([A-Za-z0-9_.\-]+):([A-Za-z0-9_.\-]+):([^\s]+?)(?: -> ([^\s]+))?(?: \(\*\)| \(c\)| \(n\))?\s*$")
    resolved = {}
    for line in Path(args.file).read_text(errors="replace").splitlines():
        if not re.match(r"^[|\\+\- ]+", line):
            continue
        m = pattern.search(line.strip("|\\+- "))
        if not m:
            continue
        group, artifact, requested, actual = m.groups()
        version = actual or requested
        resolved[(group, artifact)] = version
    out = [{"group": g, "artifact": a, "versie": v} for (g, a), v in sorted(resolved.items())]
    Path(args.out).write_text(json.dumps(out, indent=2))


def cmd_junit(args):
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "bestanden": 0}
    per_module = {}
    for d in args.dirs:
        for xml in sorted(Path(d).rglob("TEST-*.xml")):
            try:
                root = ET.parse(xml).getroot()
            except ET.ParseError:
                continue
            suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
            module = "onbekend"
            parts = xml.parts
            if "build" in parts:
                module = parts[parts.index("build") - 1]
            for s in suites:
                for k, attr in (("tests", "tests"), ("failures", "failures"), ("errors", "errors"), ("skipped", "skipped")):
                    n = int(s.get(attr, 0))
                    totals[k] += n
                    per_module.setdefault(module, {"tests": 0, "failures": 0, "errors": 0, "skipped": 0})[k] += n
            totals["bestanden"] += 1
    Path(args.out).write_text(json.dumps({"totaal": totals, "perModule": per_module}, indent=2))


# ----------------------------------------------------------------------------------------------
def deterministic_core(result: dict) -> dict:
    """De velden die bij identieke invoer bit-voor-bit gelijk moeten zijn (dus zonder tijdstippen/duur)."""
    h = result.get("hoofdexperiment", {})
    return {
        "registratie": {k: v for k, v in result.get("registratie", {}).items() if k != "duurSeconden"},
        "dataset": h.get("dataset"),
        "model": h.get("model"),
        "evaluatie": h.get("evaluatie"),
        "herberekend": h.get("herberekendeConfusionmatrix"),
        "seedSweep": [{k: v for k, v in r.items()} for r in result.get("seedSweep", [])],
    }


def cmd_compare(args):
    runs = []
    for d in args.runs:
        d = Path(d)
        result = json.loads((d / "resultaat.json").read_text())
        core = json.dumps(deterministic_core(result), sort_keys=True)
        scores = d / "scores_testset.csv"
        runs.append({
            "map": d.name,
            "kernHash": hashlib.sha256(core.encode()).hexdigest(),
            "scoresHash": sha256_file(scores) if scores.exists() else None,
            "registratieHash": sha256_file(d / "registratie.csv") if (d / "registratie.csv").exists() else None,
            "scores": scores,
        })
    ref = runs[0]
    vergelijking = []
    for r in runs[1:]:
        max_diff = None
        if ref["scores"].exists() and r["scores"].exists() and ref["scoresHash"] != r["scoresHash"]:
            a = list(csv.reader(open(ref["scores"]), delimiter=";"))[1:]
            b = list(csv.reader(open(r["scores"]), delimiter=";"))[1:]
            if len(a) == len(b):
                max_diff = max((abs(float(x[2]) - float(y[2])) for x, y in zip(a, b)), default=0.0)
        vergelijking.append({
            "map": r["map"],
            "kernIdentiek": r["kernHash"] == ref["kernHash"],
            "scoresIdentiek": r["scoresHash"] == ref["scoresHash"],
            "registratieIdentiek": r["registratieHash"] == ref["registratieHash"],
            "maximaalScoreverschil": max_diff,
        })
    out = {
        "aantalRuns": len(runs),
        "referentie": ref["map"],
        "kernHash": ref["kernHash"],
        "scoresHash": ref["scoresHash"],
        "vergelijkingen": vergelijking,
        "volledigReproduceerbaar": all(v["kernIdentiek"] and v["scoresIdentiek"] and v["registratieIdentiek"]
                                       for v in vergelijking),
    }
    Path(args.out).write_text(json.dumps(out, indent=2))


def main():
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="cmd", required=True)
    e = sub.add_parser("env"); e.add_argument("--out", required=True); e.add_argument("--repo-root", default=".")
    e.add_argument("--java"); e.add_argument("--gradlew"); e.add_argument("--timestamp", required=True)
    f = sub.add_parser("fingerprint"); f.add_argument("--root", required=True); f.add_argument("--out", required=True)
    j = sub.add_parser("jars"); j.add_argument("--dir", required=True); j.add_argument("--out", required=True)
    d = sub.add_parser("deps"); d.add_argument("--file", required=True); d.add_argument("--out", required=True)
    t = sub.add_parser("junit"); t.add_argument("--dirs", nargs="+", required=True); t.add_argument("--out", required=True)
    c = sub.add_parser("compare"); c.add_argument("--runs", nargs="+", required=True); c.add_argument("--out", required=True)
    args = p.parse_args()
    {"env": cmd_env, "fingerprint": cmd_fingerprint, "jars": cmd_jars, "deps": cmd_deps,
     "junit": cmd_junit, "compare": cmd_compare}[args.cmd](args)


if __name__ == "__main__":
    main()
