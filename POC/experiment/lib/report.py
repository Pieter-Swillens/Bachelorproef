#!/usr/bin/env python3
"""Stelt het experimentrapport op uit de gemeten resultaten (enkel Python-standaardbibliotheek, >= 3.8).

Invoer : een run-map met meta/*.json, rep1/resultaat.json, rep1/scores_testset.csv, ...
Uitvoer: rapport/rapport.md, rapport.html, rapport.tex (fragment voor \\input), rapport-standalone.tex en figuren/*.svg

Alle getallen in het rapport komen uit de meetbestanden; er wordt niets met de hand ingevuld.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import html
import json
import math
import re
import unicodedata
from pathlib import Path

# ------------------------------------------------------------------------------------------------
# Wat de bachelorproef zegt (hoofdstukken Methodologie en Inleiding). Het rapport toetst hieraan.
# ------------------------------------------------------------------------------------------------
THESIS = {
    "fprMax": 0.03,
    "precisionMin": 0.95,
    "uitlegSteekproef": 50,
    "trainFractie": 0.70,
    "legitTotaal": 4149,
    "legitPerPartitie": {"easy-ham-1": 2500, "easy-ham-2": 1400, "hard-ham-1": 249},
    "folds": 5,
    "costs": [0.01, 0.1, 1.0, 10.0, 100.0],
    "minimumRecall": 0.8,
    "drempel": 0.5,
    "maxIter": 1000,
    "eps": 0.01,
    "aantalKandidaatKenmerken": 32,
}

CANDIDATE_FEATURES = [
    ("A1", "`From` wijkt af van `Reply-To`"), ("A2", "`From` wijkt af van `Return-Path`"),
    ("A3", "`Reply-To` wijkt af van `Return-Path`"), ("A4", "Aantal verschillende domeinen over A1–A3"),
    ("A5", "Weergavenaam deelt geen token met het adres"), ("A6", "Merknaam in weergavenaam, maar niet in het domein"),
    ("A7", "Tekens uit meerdere alfabetten in het `From`-domein"), ("A8", "`From`-domein is geen geldig registreerbaar domein"),
    ("A9", "Lengte van het `From`-domein"), ("A10", "Cijfers in het `From`-domein"),
    ("A11", "Aantal koppeltekens in `From`-domein"), ("A12", "Labels in het `From`-domein"),
    ("B1", "Domein van `Message-ID` wijkt af van `From`-domein"), ("B2", "`Message-ID` ongeldig opgebouwd"),
    ("B3", "Domein van `Message-ID` is geen geldig domein"), ("B4", "Aantal `Received`-headers na opschoning"),
    ("B5", "Verschil tussen `Date` en oudste `Received`-tijdstempel"), ("B6", "`Received`-tijdstempels niet monotoon"),
    ("C1", "Aantal unieke URL's"), ("C2", "Maximale URL-lengte"), ("C3", "Maximaal aantal subdomeinen"),
    ("C4", "Maximaal aantal punten in de host"), ("C5", "Maximaal aantal koppeltekens in de host"),
    ("C6", "`@` in de URL"), ("C7", "Verdachte woorden in host, pad of gebruikersinfo"),
    ("C8", "Merknaam in URL buiten registreerbaar domein"), ("C9", "Registreerbaar domein in private sectie PSL"),
    ("C10", "Host is een IP-adres"), ("C11", "Tekens uit meerdere alfabetten in de link-host"),
    ("D1", "Link mismatch"), ("D2", "Geëncodeerde host in `href`"), ("D3", "Valse tooltip"),
]
FEATURE_NAME = {k: v.replace("`", "") for k, v in CANDIDATE_FEATURES}


def short_id(enum_name: str) -> str:
    return enum_name.split("_", 1)[0]


# ------------------------------------------------------------------------------------------------
# Opmaakhulpjes (Nederlandse getalnotatie)
# ------------------------------------------------------------------------------------------------
def num(x, d=2):
    if x is None or (isinstance(x, float) and (math.isnan(x) or math.isinf(x))):
        return "n.v.t."
    return f"{x:,.{d}f}".replace(",", "\u202f").replace(".", ",") if abs(x) >= 1000 else f"{x:.{d}f}".replace(".", ",")


def intf(x):
    return "n.v.t." if x is None else f"{int(x):,}".replace(",", "\u202f")


def pct(x, d=2):
    return "n.v.t." if x is None else num(x * 100, d) + "%"


def mean(xs):
    xs = list(xs)
    return sum(xs) / len(xs) if xs else None


def stdev(xs):
    xs = list(xs)
    if len(xs) < 2:
        return 0.0
    m = mean(xs)
    return math.sqrt(sum((x - m) ** 2 for x in xs) / (len(xs) - 1))


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def load(path: Path, default=None):
    try:
        return json.loads(path.read_text())
    except (OSError, ValueError):
        return default


# ------------------------------------------------------------------------------------------------
# Grafieken: neutrale tekenprimitieven die naar SVG én TikZ worden omgezet
# ------------------------------------------------------------------------------------------------
LEGIT_COLOR, PHISH_COLOR, GREY = "#4C72B0", "#DD8452", "#888888"


class Chart:
    def __init__(self, w, h):
        self.w, self.h, self.items = w, h, []

    def rect(self, x, y, w, h, fill):
        self.items.append(("rect", x, y, w, h, fill))

    def line(self, x1, y1, x2, y2, color="#333333", width=1, dash=False):
        self.items.append(("line", x1, y1, x2, y2, color, width, dash))

    def poly(self, pts, color, width=1.5):
        self.items.append(("poly", pts, color, width))

    def text(self, x, y, s, anchor="middle", size=10, bold=False):
        self.items.append(("text", x, y, s, anchor, size, bold))

    def svg(self):
        o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.w} {self.h}" width="{self.w}" '
             f'height="{self.h}" font-family="Helvetica,Arial,sans-serif">',
             f'<rect width="{self.w}" height="{self.h}" fill="white"/>']
        for it in self.items:
            if it[0] == "rect":
                _, x, y, w, h, fill = it
                o.append(f'<rect x="{x:.1f}" y="{y:.1f}" width="{max(w, 0):.1f}" height="{max(h, 0):.1f}" fill="{fill}"/>')
            elif it[0] == "line":
                _, x1, y1, x2, y2, c, wd, dash = it
                d = ' stroke-dasharray="4 3"' if dash else ""
                o.append(f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{c}" stroke-width="{wd}"{d}/>')
            elif it[0] == "poly":
                _, pts, c, wd = it
                p = " ".join(f"{x:.1f},{y:.1f}" for x, y in pts)
                o.append(f'<polyline points="{p}" fill="none" stroke="{c}" stroke-width="{wd}"/>')
            else:
                _, x, y, s, a, sz, b = it
                anc = {"middle": "middle", "start": "start", "end": "end"}[a]
                w = ' font-weight="bold"' if b else ""
                o.append(f'<text x="{x:.1f}" y="{y:.1f}" text-anchor="{anc}" font-size="{sz}"{w}>{html.escape(s)}</text>')
        o.append("</svg>")
        return "\n".join(o)

    def tikz(self):
        def col(c):
            return "{rgb,255:red,%d;green,%d;blue,%d}" % (int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16))

        o = [r"\begin{tikzpicture}[x=0.72pt,y=-0.72pt,font=\sffamily]"]
        for it in self.items:
            if it[0] == "rect":
                _, x, y, w, h, fill = it
                o.append(r"\fill[color=%s] (%.1f,%.1f) rectangle (%.1f,%.1f);" % (col(fill), x, y, x + w, y + h))
            elif it[0] == "line":
                _, x1, y1, x2, y2, c, wd, dash = it
                d = ",dash pattern=on 3pt off 2pt" if dash else ""
                o.append(r"\draw[color=%s,line width=%.1fpt%s] (%.1f,%.1f) -- (%.1f,%.1f);" % (col(c), wd * 0.72, d, x1, y1, x2, y2))
            elif it[0] == "poly":
                _, pts, c, wd = it
                p = " -- ".join("(%.1f,%.1f)" % pt for pt in pts)
                o.append(r"\draw[color=%s,line width=%.1fpt] %s;" % (col(c), wd * 0.72, p))
            else:
                _, x, y, s, a, sz, b = it
                anchor = {"middle": "south", "start": "south west", "end": "south east"}[a]
                f = r"\bfseries " if b else ""
                o.append(r"\node[anchor=%s,inner sep=0pt] at (%.1f,%.1f) {\fontsize{%.1f}{%.1f}\selectfont %s%s};" % (
                    anchor, x, y + 3, sz * 0.72, sz * 0.86, f, tex_escape(s)))
        o.append(r"\end{tikzpicture}")
        return "\n".join(o)


def _axes(ch, x0, y0, x1, y1, ymax, yticks, yfmt, ylabel=None):
    ch.line(x0, y1, x1, y1)
    ch.line(x0, y0, x0, y1)
    for t in yticks:
        y = y1 - (y1 - y0) * t / ymax
        ch.line(x0 - 3, y, x0, y)
        ch.line(x0, y, x1, y, "#dddddd", 0.6)
        ch.text(x0 - 6, y + 3, yfmt(t), "end", 9)
    if ylabel:
        ch.text(x0 - 6, y0 - 10, ylabel, "start", 9)


def chart_hist(scores_legit, scores_phish, drempel=0.5, bins=20):
    ch = Chart(520, 260)
    x0, y0, x1, y1 = 60, 35, 505, 205
    cl = [0] * bins; cp = [0] * bins
    for s in scores_legit:
        cl[min(int(s * bins), bins - 1)] += 1
    for s in scores_phish:
        cp[min(int(s * bins), bins - 1)] += 1
    top = max(cl + cp + [1])
    # logaritmische schaal: bij zeer scheve verdelingen zijn de kleine klassen anders onzichtbaar
    lt = math.log10(top + 1)
    ticks = [t for t in (0, 1, 10, 100, 1000, 10000, 100000) if t <= top]
    ch.line(x0, y1, x1, y1); ch.line(x0, y0, x0, y1)
    for t in ticks:
        y = y1 - (y1 - y0) * math.log10(t + 1) / lt
        ch.line(x0 - 3, y, x0, y); ch.line(x0, y, x1, y, "#dddddd", 0.6)
        ch.text(x0 - 6, y + 3, str(t), "end", 9)
    slot = (x1 - x0) / bins
    for i in range(bins):
        for j, (c, colr) in enumerate(((cl[i], LEGIT_COLOR), (cp[i], PHISH_COLOR))):
            h = (y1 - y0) * math.log10(c + 1) / lt
            ch.rect(x0 + slot * i + j * slot / 2, y1 - h, slot / 2 - 0.5, h, colr)
    for t in (0, .25, .5, .75, 1):
        ch.text(x0 + (x1 - x0) * t, y1 + 14, num(t, 2), "middle", 9)
    ch.line(x0 + (x1 - x0) * drempel, y0, x0 + (x1 - x0) * drempel, y1, "#222222", 1, True)
    ch.text((x0 + x1) / 2, y1 + 32, "risicoscore (aantal e-mails, logaritmische schaal)", "middle", 10)
    ch.rect(x0 + 10, 8, 10, 10, LEGIT_COLOR); ch.text(x0 + 24, 17, "legitiem", "start", 10)
    ch.rect(x0 + 90, 8, 10, 10, PHISH_COLOR); ch.text(x0 + 104, 17, "phishing", "start", 10)
    ch.text(x0 + (x1 - x0) * drempel + 4, y0 + 10, "drempel " + num(drempel, 3), "start", 9)
    return ch


# ------------------------------------------------------------------------------------------------
# Documentmodel en renderers
# ------------------------------------------------------------------------------------------------
class Group(str):
    """Rij die een groep inleidt en over alle kolommen loopt."""


class Doc:
    def __init__(self):
        self.blocks = []

    def h(self, level, text): self.blocks.append(("h", level, text))
    def p(self, text): self.blocks.append(("p", text))
    def bullets(self, items): self.blocks.append(("ul", items))
    def note(self, text): self.blocks.append(("note", text))

    def table(self, header, rows, caption, align=None, widths=None, label=None, short=None, bold_first=False, exact=False):
        opts = {"label": label or ("tab:experiment-" + slug(caption)), "short": short, "bold_first": bold_first, "exact": exact}
        self.blocks.append(("table", header, rows, caption, align, widths, opts))

    def fig(self, name, chart, caption, short=None):
        self.blocks.append(("fig", name, chart, caption, short))


def slug(s):
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z0-9]+", "-", s).strip("-")[:40]


# `code`, **vet** en @@label|vervangtekst@@ (kruisverwijzing: \ref in LaTeX, gewone tekst elders)
INLINE = re.compile(r"(`[^`]+`|\*\*[^*]+\*\*|@@[^@]+@@)")


def _ref(tok):
    label, _, fallback = tok[2:-2].partition("|")
    return label, fallback or label


def tex_escape(s: str) -> str:
    rep = {"\\": r"\textbackslash{}", "&": r"\&", "%": r"\%", "$": r"\$", "#": r"\#", "_": r"\_", "{": r"\{", "}": r"\}",
           "~": r"\textasciitilde{}", "^": r"\textasciicircum{}", "≥": r"$\geq$", "≤": r"$\leq$", "→": r"$\rightarrow$",
           "–": "--", "—": "---", "\u202f": r"\,", "≈": r"$\approx$", "×": r"$\times$", "−": r"$-$",
           "µ": r"$\mu$", "μ": r"$\mu$", "σ": r"$\sigma$", "Δ": r"$\Delta$", "\u00a0": "~"}
    return "".join(rep.get(c, c) for c in s)


def tex_mono(s: str) -> str:
    # breekpunten in lange tokens (hashes, URL's, adressen), zodat niets buiten de marge valt
    s = re.sub(r"[A-Za-z0-9]{16,}", lambda m: "\x00".join(m.group(0)[i:i + 12] for i in range(0, len(m.group(0)), 12)), s)
    s = re.sub(r"([/_.\-@:;,])", "\\1\x00", s)
    return r"\texttt{" + tex_escape(s).replace("\x00", r"\allowbreak{}") + "}"


def inline_html(s):
    out = []
    for t in INLINE.split(s):
        if t.startswith("`"): out.append(f"<code>{html.escape(t[1:-1])}</code>")
        elif t.startswith("**"): out.append(f"<strong>{html.escape(t[2:-2])}</strong>")
        elif t.startswith("@@"): out.append("" if _ref(t)[0].startswith("cite:") else html.escape(_ref(t)[1]))
        else: out.append(html.escape(t))
    return "".join(out)


def inline_tex(s):
    out = []
    for t in INLINE.split(s):
        if t.startswith("`"): out.append(tex_mono(t[1:-1]))
        elif t.startswith("**"): out.append(r"\textbf{" + inline_tex(t[2:-2]) + "}")
        elif t.startswith("@@"):
            label, _ = _ref(t)
            if label.startswith("cite:"):
                out.append(r"\footfullcite{" + label[5:] + "}")
            else:
                out.append(("Tabel~" if label.startswith("tab:") else "Figuur~") + r"\ref{" + label + "}")
        else: out.append(tex_escape(t))
    return "".join(out)


def inline_md(s):
    return INLINE.sub(lambda m: ("" if _ref(m.group(0))[0].startswith("cite:") else _ref(m.group(0))[1]) if m.group(0).startswith("@@") else m.group(0), s)


def sentence(s):
    return s if s.endswith((".", "!", "?")) else s + "."


def render_md(doc, figdir_name):
    o = []
    for b in doc.blocks:
        k = b[0]
        if k == "h":
            o.append("\n" + "#" * b[1] + " " + b[2] + "\n")
        elif k == "p":
            o.append(inline_md(b[1]) + "\n")
        elif k == "note":
            o.append("> " + inline_md(b[1]) + "\n")
        elif k == "ul":
            o.append("\n".join("- " + inline_md(i) for i in b[1]) + "\n")
        elif k == "table":
            _, header, rows, cap, align, _w, opts = b
            o.append(f"**{cap}**\n")
            o.append("| " + " | ".join(header) + " |")
            al = align or ["l"] * len(header)
            o.append("|" + "|".join(("---:" if a == "r" else ":---:" if a == "c" else "---") for a in al) + "|")
            for r in rows:
                if isinstance(r, Group):
                    o.append("| **" + inline_md(str(r)) + "** |" + " |" * (len(header) - 1))
                    continue
                cells = [inline_md(str(c)).replace("|", "\\|").replace("\n", " ") for c in r]
                if opts["bold_first"]:
                    cells[0] = "**" + cells[0] + "**"
                o.append("| " + " | ".join(cells) + " |")
            o.append("")
        elif k == "fig":
            o.append(f"![{b[3]}]({figdir_name}/{b[1]}.svg)\n\n*{b[3]}*\n")
    return "\n".join(o)


CSS = """
body{font-family:-apple-system,Segoe UI,Helvetica,Arial,sans-serif;max-width:980px;margin:2em auto;padding:0 1.2em;line-height:1.5;color:#222}
h1{border-bottom:2px solid #333;padding-bottom:.2em} h2{margin-top:2em;border-bottom:1px solid #ccc;padding-bottom:.15em}
table{border-collapse:collapse;margin:.4em 0 1.4em;font-size:.88em;width:100%} th,td{border:1px solid #ccc;padding:.25em .5em;vertical-align:top}
th{background:#f1f1f1;text-align:left} td.r{text-align:right} td.c{text-align:center} td.g{background:#f6f6f6}
caption{caption-side:top;text-align:left;font-weight:600;padding:.4em 0}
code{background:#f3f3f3;padding:0 .25em;border-radius:3px;font-size:.9em;word-break:break-all}
figure{margin:1em 0} figcaption{font-size:.9em;color:#555} .note{border-left:4px solid #e0a800;background:#fff8e1;padding:.5em .9em;margin:1em 0}
@media print{body{max-width:none;margin:0} h2{page-break-after:avoid} table,figure{page-break-inside:avoid}}
"""


def render_html(doc, title):
    o = [f"<!DOCTYPE html><html lang='nl'><head><meta charset='utf-8'><title>{html.escape(title)}</title><style>{CSS}</style></head><body>"]
    for b in doc.blocks:
        k = b[0]
        if k == "h":
            o.append(f"<h{b[1]}>{html.escape(b[2])}</h{b[1]}>")
        elif k == "p":
            o.append(f"<p>{inline_html(b[1])}</p>")
        elif k == "note":
            o.append(f"<div class='note'>{inline_html(b[1])}</div>")
        elif k == "ul":
            o.append("<ul>" + "".join(f"<li>{inline_html(i)}</li>" for i in b[1]) + "</ul>")
        elif k == "table":
            _, header, rows, cap, align, _w, opts = b
            al = align or ["l"] * len(header)
            o.append(f"<table><caption>{html.escape(cap)}</caption><tr>" + "".join(f"<th>{html.escape(h)}</th>" for h in header) + "</tr>")
            for r in rows:
                if isinstance(r, Group):
                    o.append(f"<tr><td class='g' colspan='{len(header)}'><strong>{inline_html(str(r))}</strong></td></tr>")
                    continue
                cells = []
                for i, (c, a) in enumerate(zip(r, al)):
                    txt = inline_html(str(c))
                    cells.append(f"<td class='{a}'>{'<strong>' + txt + '</strong>' if i == 0 and opts['bold_first'] else txt}</td>")
                o.append("<tr>" + "".join(cells) + "</tr>")
            o.append("</table>")
        elif k == "fig":
            o.append(f"<figure>{b[2].svg()}<figcaption>{html.escape(b[3])}</figcaption></figure>")
    o.append("</body></html>")
    return "\n".join(o)


def tex_colspec(al, widths, exact):
    n = len(al)
    ws = list(widths) if widths else [None] * n
    given = sum(w for w in ws if w)
    non_p = sum(1 for w in ws if not w)
    scale = 1.0
    if not exact and given:
        scale = min(1.0, (0.97 - 0.035 * n - 0.07 * non_p) / given)
    parts = []
    for a, w in zip(al, ws):
        if w:
            pre = r">{\raggedright\arraybackslash}"
            parts.append(pre + "p{%g\\linewidth}" % round(w * scale, 3))
        else:
            parts.append({"l": "l", "r": "r", "c": "c"}[a])
    return " ".join(parts)


def render_tex(doc, figdir_name):
    o = ["% Automatisch gegenereerd door experiment/lib/report.py - niet met de hand aanpassen.",
         "% Vereist: \\usepackage{booktabs,array,tikz,float}",
         "\\chapter{Resultaten}%", "\\label{ch:resultaten}", ""]
    for b in doc.blocks:
        k = b[0]
        if k == "h":
            if b[1] == 1:
                continue
            cmd = {2: "section", 3: "subsection", 4: "subsubsection"}[b[1]]
            o.append("\\%s{%s}" % (cmd, tex_escape(b[2])))
            o.append("")
        elif k == "p":
            o.append(inline_tex(b[1]) + "\n")
        elif k == "note":
            o.append("\\begin{quote}\\small " + inline_tex(b[1]) + "\\end{quote}\n")
        elif k == "ul":
            o.append("\\begin{itemize}\n" + "\n".join("    \\item " + inline_tex(i) for i in b[1]) + "\n\\end{itemize}\n")
        elif k == "table":
            _, header, rows, cap, align, widths, opts = b
            al = align or ["l"] * len(header)
            n = len(header)
            cap_cmd = "\\caption%s{\\label{%s}%s}" % (
                "[%s]" % tex_escape(opts["short"]) if opts["short"] else "", opts["label"], inline_tex(sentence(cap)))
            t = ["\\begin{table}[H]", "    \\centering", "    \\footnotesize", "    \\setlength{\\tabcolsep}{4pt}",
                 "    \\begin{tabular*}{\\linewidth}{@{\\extracolsep{\\fill}} %s @{}}" % tex_colspec(al, widths, opts["exact"]),
                 "        \\toprule",
                 "        " + " & ".join("\\textbf{%s}" % tex_escape(h) for h in header) + " \\\\",
                 "        \\midrule"]
            first_group = True
            for r in rows:
                if isinstance(r, Group):
                    if not first_group:
                        t.append("        \\midrule")
                    first_group = False
                    t.append("        \\multicolumn{%d}{@{}l}{\\textbf{%s}} \\\\" % (n, inline_tex(str(r))))
                    continue
                cells = [inline_tex(str(c)) for c in r]
                if opts["bold_first"]:
                    cells[0] = "\\textbf{%s}" % cells[0]
                t.append("        " + " & ".join(cells) + " \\\\")
            t += ["        \\bottomrule", "    \\end{tabular*}", "    " + cap_cmd, "\\end{table}", ""]
            o.append("\n".join(t))
        elif k == "fig":
            short = "[%s]" % tex_escape(b[4]) if b[4] else ""
            o.append("\\begin{figure}[H]\n    \\centering\n%s\n    \\caption%s{\\label{fig:experiment-%s}%s}\n\\end{figure}\n" % (
                b[2].tikz(), short, slug(b[1]), tex_escape(sentence(b[3]))))
    return "\n".join(o)


STANDALONE = r"""\documentclass[a4paper,11pt]{report}
\usepackage[utf8]{inputenc}
\usepackage[T1]{fontenc}
\usepackage{lmodern}
\usepackage[margin=2.5cm]{geometry}
\usepackage{booktabs,longtable,tikz,array,float}
\usepackage{hyperref}
\providecommand{\footfullcite}[1]{\footnote{Bronverwijzing: #1 (in de bachelorproef: volledige referentie via biblatex).}}
\setlength{\parindent}{0pt}\setlength{\parskip}{0.6em}
\begin{document}
\input{rapport.tex}
\end{document}
"""


# ------------------------------------------------------------------------------------------------
# Opstellen van de inhoud
# ------------------------------------------------------------------------------------------------
def ok(flag):
    return "ja" if flag else "nee"


REDEN = {
    "GEEN_CONCREET_BEWIJS": "Het kenmerk draagt bij aan de risicoscore, maar de uitleg verwijst niet naar een concreet, "
                            "controleerbaar element uit de e-mail (bijvoorbeeld een gemeten waarde zonder bron).",
    "KENMERK_NIET_VASTGESTELD": "Het kenmerk draagt bij aan de risicoscore, maar is in deze e-mail niet vastgesteld: "
                                "de uitleg beweert iets wat in de e-mail niet aantoonbaar is.",
}


MAANDEN = ["januari", "februari", "maart", "april", "mei", "juni", "juli", "augustus", "september", "oktober", "november", "december"]


def datum_nl(iso):
    """'2026-12-12T19:24:36Z' -> '12 december 2026'"""
    try:
        y, m, dd = iso[:10].split("-")
        return f"{int(dd)} {MAANDEN[int(m) - 1]} {y}"
    except (ValueError, IndexError):
        return iso or "?"


def drempel_nl(x):
    return num(x, 3) if x is not None else "n.v.t."


def succes(cm, uitleg):
    """De drie succescriteria uit de onderzoeksdoelstelling: (FPR, precision, uitleg, alles)."""
    c1 = bool(cm) and cm["fpr"] is not None and cm["fpr"] <= THESIS["fprMax"]
    c2 = bool(cm) and cm["precision"] is not None and cm["precision"] >= THESIS["precisionMin"]
    c3 = uitleg is not None and len(uitleg["tekortkomingen"]) == 0 and uitleg["steekproefGrootte"] > 0
    return c1, c2, c3, (c1 and c2 and c3)


def fmt_weight(w):
    return ("\u2212" + num(abs(w), 3)) if w < 0 else num(w, 3)


def feature_occurs(entry):
    """Komt het kenmerk in minstens één e-mail van de dataset effectief voor?"""
    for aard in ("LEGITIEM", "PHISHING"):
        x = entry[aard]
        if x["afwijkend"] > 0 or (x["gemeten"] > 0 and (x["gemetenGemiddelde"] or 0) != 0):
            return True
    return False


def build(run: Path, out: Path):
    meta = run / "meta"
    env = load(meta / "env.json", {})
    runinfo = load(meta / "run.json", {})
    ds = load(meta / "datasets.json", {})
    rep = run / "rep1"
    res = load(rep / "resultaat.json", {})
    cfg = res.get("configuratie", {})
    runner = res.get("runner", {})
    reg = res.get("registratie", {})
    hoofd = res.get("hoofdexperiment", {})
    model = hoofd.get("model", {})
    evaluatie = hoofd.get("evaluatie")
    fouten = res.get("fouten", [])
    cm = (evaluatie or {}).get("classificatie")
    uitleg = (evaluatie or {}).get("uitleg")

    d = Doc()
    title = "Resultaten van het experiment"
    d.h(1, title)
    d.p(f"In dit hoofdstuk worden de resultaten van het experiment gerapporteerd. Het experiment werd uitgevoerd op {datum_nl(runinfo.get('tijdstipUtc'))} "
        "en volgt de methodologie uit de voorgaande hoofdstukken. Eerst worden de resultaten getoetst aan de succescriteria uit de onderzoeksdoelstelling. "
        "Daarna komen de voorbereiding van de data, de kenmerken en hun gewichten, de training van het model, "
        "de classificatieprestaties op de testset en de kwaliteit van de uitleg aan bod. "
        "Tot slot worden de reproduceerbaarheid en de testomgeving besproken.")

    # ---- Samenvatting en succescriteria -----------------------------------------------------
    d.h(2, "Samenvatting en toetsing aan de succescriteria")
    geen_model = any("prestatie-eisen" in str(f.get("bericht")) for f in fouten)
    if (fouten or not evaluatie) and not geen_model:
        d.note("De pipeline is niet volledig doorlopen. " + "; ".join(f"stap '{f.get('stap')}': {f.get('bericht')}" for f in fouten) +
               ". De onderstaande resultaten zijn daarom onvolledig.")
    if cm:
        tn, fp, tp, fn = cm["trueNegatives"], cm["falsePositives"], cm["truePositives"], cm["falseNegatives"]
        c1, c2, c3, overall = succes(cm, uitleg)
        d.table(["Succescriterium", "Doel", "Gemeten", "Behaald"], [
            ["False-positive-rate", "≤ 3%", f"{pct(cm['fpr'])} ({fp} van {fp + tn} legitieme e-mails)", ok(c1)],
            ["Precision", "≥ 95%", f"{pct(cm['precision'])} ({tp} van {tp + fp} als phishing gemarkeerde e-mails)", ok(c2)],
            ["Uitleg: elk bijdragend kenmerk verwijst naar controleerbaar bewijs (steekproef van 50)", "0 tekortkomingen",
             f"{len(uitleg['tekortkomingen'])} tekortkoming(en) bij {uitleg['gecontroleerdeBijdragen']} gecontroleerde bijdragen", ok(c3)],
        ], "Toetsing aan de succescriteria uit de onderzoeksdoelstelling", ["l", "l", "l", "c"], [0.42, 0.14, 0.3, 0],
            label="tab:resultaten-succescriteria", short="Toetsing aan de succescriteria")
        d.p(f"Het onderzoek is volgens de vooropgestelde succescriteria {'geslaagd' if overall else 'niet geslaagd'}.")
    elif geen_model:
        d.p("Tijdens de training voldeed geen enkel model aan de prestatie-eisen. Er kon daarom geen model worden geëvalueerd op de testset, "
            "en het onderzoek is volgens de vooropgestelde succescriteria niet geslaagd.")
    else:
        d.p("Er zijn geen evaluatieresultaten beschikbaar.")

    # ---- Voorbereiding van de data ----------------------------------------------------------
    d.h(2, "Voorbereiding van de data")
    if reg:
        rows = []
        for aard, label in (("LEGITIEM", "Legitiem"), ("PHISHING", "Phishing")):
            r = reg.get("perAard", {}).get(aard, {})
            rows.append([label, intf(r.get("gevonden")), intf(r.get("geregistreerd")), intf(r.get("alGeregistreerd")), intf(r.get("mislukt"))])
        tot = [sum(reg.get("perAard", {}).get(a, {}).get(k, 0) for a in ("LEGITIEM", "PHISHING")) for k in ("gevonden", "geregistreerd", "alGeregistreerd", "mislukt")]
        rows.append(["Totaal"] + [intf(t) for t in tot])
        d.table(["Klasse", "Bestanden gevonden", "Geregistreerd", "Verworpen: Message-ID al aanwezig", "Verworpen: niet te parsen"], rows,
                "Inlezen en registreren van de e-mails", ["l", "r", "r", "r", "r"], [0.12, 0.17, 0.17, 0.27, 0.2],
                label="tab:resultaten-registratie")

    # ---- Kenmerkextractie (één geconsolideerde tabel met de gewichten) ----------------------
    d.h(2, "Kenmerkextractie")
    impl = [short_id(x) for x in cfg.get("geimplementeerdeKenmerken", [])]
    d.p("De onderstaande tabel toont voor elk kandidaat-kenmerk het gewicht dat het getrainde model eraan toekent. "
        "Een gewicht van exact 0 betekent dat het kenmerk door L1-regularisatie uit het model werd verwijderd en dus niet bijdraagt aan de risicoscore.")
    verd = (res.get("kenmerkverdeling") or {}).get("alleEmails", {})
    weights = model.get("gewichten", {})
    rows = []
    for fid, name in CANDIDATE_FEATURES:
        full = next((k for k in verd if short_id(k) == fid), None)
        if full is None and fid not in impl:
            cell = "nog niet geïmplementeerd"
        elif not model:
            cell = "n.v.t."
        else:
            w = weights.get(full, 0.0) if full else 0.0
            if full in verd and not feature_occurs(verd[full]):
                cell = "0 (komt in geen enkele e-mail van de dataset voor)"
            elif w == 0:
                cell = "0"
            else:
                cell = fmt_weight(w)
        rows.append([fid, name, cell])
    d.table(["ID", "Kenmerk", "Gewicht"], rows, "Kandidaat-kenmerken en hun gewicht in het getrainde model", ["l", "l", "l"],
            [0, 0.58, 0.3], label="tab:kenmerken-gewichten", short="Kenmerken en gewichten",
            bold_first=True, exact=True)

    # ---- Training ---------------------------------------------------------------------------
    d.h(2, "Training van het model")
    if model:
        min_rec = cfg.get("minimumRecall", THESIS["minimumRecall"])
        if not str(cfg.get("trainingsconfiguratieBron", "Dependencies")).startswith("Dependencies"):
            d.note("De trainingsconfiguratie kon niet uit de applicatie worden uitgelezen. De vermelde minimale recall is de standaardwaarde en kan afwijken van de waarde die tijdens de run werd gebruikt.")
        rows = []
        for r in model["crossValidatie"]:
            gekozen = "ja" if r["cost"] == model["gebruikteCost"] else "nee"
            if r.get("drempel") is None:
                rows.append([num(r["cost"], 2), "geen", "n.v.t.", "n.v.t.", "nee", gekozen])
            else:
                rows.append([num(r["cost"], 2), drempel_nl(r["drempel"]), pct(r["fpr"]), pct(r["recall"]), ok(r["recall"] >= min_rec), gekozen])
        d.table(["cost", "Drempel", "FPR", "Recall", f"Recall ≥ {pct(min_rec, 0)}", "Geselecteerd"], rows,
                f"Cross-validation op de trainingsset ({cfg.get('aantalFolds', 5)} folds): drempel en prestaties op de samengevoegde validatiescores, per cost-waarde",
                ["r", "r", "r", "r", "c", "c"], label="tab:resultaten-crossvalidatie", short="Resultaten van de cross-validation")
        if abs(min_rec - THESIS["minimumRecall"]) > 1e-9:
            d.p(f"Deze uitvoering hanteert een minimale recall van {pct(min_rec, 0)} in plaats van de {pct(THESIS['minimumRecall'], 0)} uit de methodologie. "
                "Met de strengere waarde was er geen model dat aan de voorwaarden voldeed.")
    else:
        d.p("Er is geen model getraind.")

    # ---- Evaluatie --------------------------------------------------------------------------
    d.h(2, "Evaluatie op de testset")
    drempel = model.get("beslissingsdrempel")
    if cm:
        n_test = tp + fp + tn + fn
        d.p(f"Op de testset van {intf(n_test)} e-mails ({intf(tp + fn)} phishing, {intf(tn + fp)} legitiem) bedraagt de false-positive-rate "
            f"{pct(cm['fpr'])}, de precision {pct(cm['precision'])} en de recall {pct(cm['recall'])}. "
            f"Het model hanteert hierbij een beslissingsdrempel van {drempel_nl(drempel)}, die tijdens de training werd bepaald.")
        d.table(["", "Voorspeld phishing", "Voorspeld legitiem"], [
            ["Werkelijk phishing", f"TP = {intf(tp)}", f"FN = {intf(fn)}"],
            ["Werkelijk legitiem", f"FP = {intf(fp)}", f"TN = {intf(tn)}"]],
            f"Confusionmatrix op de testset (phishing is de positieve klasse; drempel {drempel_nl(drempel)})", ["l", "r", "r"],
            label="tab:resultaten-confusionmatrix", short="Confusionmatrix op de testset")
        d.table(["Metriek", "Waarde"], [
            ["False-positive-rate (FPR)", pct(cm["fpr"])],
            ["Precision", pct(cm["precision"])],
            ["Recall", pct(cm["recall"])],
            ["Accuracy", pct(cm["accuracy"])],
            ["F1", pct(cm["f1"])]], "Classificatieprestaties op de testset", ["l", "r"], label="tab:resultaten-prestaties")
        sp = rep / "scores_testset.csv"
        if sp.exists():
            with open(sp) as f:
                rd = csv.reader(f, delimiter=";")
                next(rd)
                sc = [(r[1], float(r[2])) for r in rd]
            d.fig("scoreverdeling", chart_hist([s for a, s in sc if a == "LEGITIEM"], [s for a, s in sc if a == "PHISHING"], drempel if drempel is not None else 0.5),
                  "Verdeling van de risicoscores op de testset per werkelijke klasse", short="Verdeling van de risicoscores")

    # ---- Uitleg -----------------------------------------------------------------------------
    d.h(2, "Kwaliteit van de uitleg")
    if uitleg:
        d.p(f"Uit de testset is met een vaste seed een steekproef van {uitleg['steekproefGrootte']} e-mails getrokken. "
            f"Daarin dragen {uitleg['gecontroleerdeBijdragen']} kenmerken bij aan een risicoscore. Voor elk daarvan is automatisch gecontroleerd of het "
            "kenmerk effectief in de e-mail is vastgesteld (waarheidsgetrouw) en naar een concreet bewijs verwijst (controleerbaar). "
            "De uitgangspunten suggestief en toegankelijk worden, conform de methodologie, niet getoetst.")
        tk = uitleg["tekortkomingen"]
        if tk:
            from collections import Counter
            cnt = Counter((short_id(t["kenmerk"]), t["reden"]) for t in tk)
            d.table(["Kenmerk", "Reden van de tekortkoming", "Aantal"],
                    [[f"{k}: {FEATURE_NAME.get(k, '')}", REDEN.get(r, r), n] for (k, r), n in sorted(cnt.items())],
                    "Tekortkomingen in de uitleg, per kenmerk en reden", ["l", "l", "r"], [0.27, 0.58, 0.08],
                    label="tab:resultaten-tekortkomingen", short="Tekortkomingen in de uitleg")
        else:
            d.p("Er zijn geen tekortkomingen vastgesteld: de uitleg is waarheidsgetrouw en controleerbaar voor alle gecontroleerde kenmerken.")
        st = hoofd.get("uitlegSteekproef", [])
        if st:
            from collections import Counter
            met_tekortkoming = {t["bestandsnaam"] for t in tk}
            zonder = sum(1 for e in st if not e["bijdragendeKenmerken"])
            volledig = sum(1 for e in st if e["bijdragendeKenmerken"] and e["bestandsnaam"] not in met_tekortkoming)
            onvolledig = sum(1 for e in st if e["bijdragendeKenmerken"] and e["bestandsnaam"] in met_tekortkoming)
            d.p(f"Van de {len(st)} e-mails uit de steekproef kregen er {volledig} een volledige uitleg: ze hebben minstens één bijdragend kenmerk "
                f"en alle bijdragende kenmerken voldoen aan de uitgangspunten. Bij {onvolledig} e-mails is minstens één tekortkoming vastgesteld. "
                f"Bij {zonder} e-mails draagt geen enkel kenmerk bij aan de risicoscore.")
            ex = [e for e in st if e["aard"] == "PHISHING" and e["bijdragendeKenmerken"]][:3]
            if ex:
                rows = []
                for e in ex:
                    rows.append(Group(f"`{e['bestandsnaam']}`, risicoscore {num(e['score'], 3)}"))
                    for b in e["bijdragendeKenmerken"]:
                        r_ = b["resultaat"]
                        if r_["soort"] == "afwijkend":
                            bew = "`" + (r_.get("bewijs") or "").replace("`", "'") + "`"
                        elif r_["soort"] == "gemeten":
                            bew = (f"gemeten waarde {r_.get('waarde')}: `" + r_["bewijs"].replace("`", "'") + "`") if r_.get("bewijs") \
                                else f"gemeten waarde {r_.get('waarde')} (geen concreet bewijs)"
                        elif r_["soort"] == "nietAfwijkend":
                            bew = "niet afwijkend (kenmerk niet vastgesteld)"
                        else:
                            bew = "niet bepaalbaar"
                        rows.append([f"{short_id(b['kenmerk'])}", fmt_weight(b["bijdrage"]), bew])
                d.table(["Kenmerk", "Bijdrage", "Bewijs uit de e-mail"], rows,
                        "Voorbeelden van uitleg: de eerste drie phishingmails uit de steekproef, met hun bijdragende kenmerken",
                        ["l", "r", "l"], [0.1, 0.1, 0.65], label="tab:resultaten-uitleg-voorbeelden", short="Voorbeelden van uitleg")
                d.note("De bewijsteksten zijn rechtstreeks uit publieke corpora overgenomen en kunnen adressen of domeinen van derden bevatten.")

    # ---- Reproduceerbaarheid ----------------------------------------------------------------
    d.h(2, "Reproduceerbaarheid en testomgeving")
    d.p("De resultaten van het experiment kunnen afhangen van de omgeving waarin het wordt uitgevoerd: de versies van het besturingssysteem, "
        "de Java-runtime, de bibliotheken en de datasets kunnen de uitkomst beïnvloeden. Opeenvolgende uitvoeringen op dezelfde machine, "
        "met dezelfde versies en dezelfde seed, horen daarentegen telkens dezelfde resultaten op te leveren. "
        "Daarom worden hieronder de maatregelen voor reproduceerbaarheid en de exacte versies van de testomgeving vastgelegd.")
    d.bullets([
        "Datasets staan vast op een Git-commit.",
        "De opsplitsing in trainings- en testset gebruikt een vaste seed na een deterministische sortering op bestandsnaam; de cross-validation gebruikt eveneens een vaste seed.",
        "De JVM draait met vaste taal-, land-, tijdzone- en coderingsinstellingen (zie JVM-opties); de buildtool is vastgepind via de Gradle-wrapper en de versiecatalogus.",
    ])
    # ---- Testomgeving en versies ------------------------------------------------------------
    d.h(3, "Testomgeving")
    osd = env.get("besturingssysteem", {})
    d.table(["Onderdeel", "Waarde"], [
        ["Besturingssysteem", f"{osd.get('distributie') or osd.get('systeem')} (kernel {osd.get('release')}, {osd.get('architectuur')})"],
        ["OS-build / kernelversie", f"{osd.get('build') or ''} {osd.get('kernelVersie') or ''}".strip()],
        ["Processor", f"{osd.get('cpu')} ({osd.get('logischeCores')} cores)"],
        ["Geheugen", f"{intf(osd.get('geheugenMiB'))} MiB"],
        ["Datum van uitvoering", datum_nl(runinfo.get("tijdstipUtc"))],
    ], "Hardware en besturingssysteem", ["l", "l"], [0.3, 0.7], label="tab:resultaten-hardware")

    d.table(["Onderdeel", "Versie"], [
        ["Java-runtime", f"{runner.get('javaRuntimeName')} {runner.get('javaRuntimeVersion')}"],
        ["JVM", f"{runner.get('javaVmName')} {runner.get('javaVmVersion')} ({runner.get('javaVmVendor')})"],
        ["Java-specificatie / vendor", f"{runner.get('javaSpecificationVersion')} / {runner.get('javaVendor')}"],
        ["JVM-opties", f"`{runinfo.get('jvmOpties', '')}`"],
        ["Standaardcodering / taal / tijdzone (in de JVM)", f"{runner.get('fileEncoding')} / {runner.get('taal')}_{runner.get('land')} / {runner.get('tijdzone')}"],
        ["Kotlin (compiler volgens versiecatalogus)", runinfo.get("kotlinVersie", "?")],
        ["Kotlin (runtime in de JVM)", runner.get("kotlinVersie")],
        ["Gradle (wrapper)", runinfo.get("gradleWrapper", "?")],
    ], "Software en runtime", ["l", "l"], [0.35, 0.65], label="tab:resultaten-software")

    d.h(3, "Datasets")
    pp, sa, tr = ds.get("phishingPot", {}), ds.get("spamAssassin", {}), ds.get("tranco", {})
    d.table(["", "Phishing Pot", "SpamAssassin Public Corpus"], [
        ["Rol", "phishingmails (positieve klasse)", "legitieme e-mails (easy_ham en hard_ham)"],
        ["Repository", pp.get("url", "?"), sa.get("url", "?")],
        ["Commit", f"`{pp.get('commit', '?')}`", f"`{sa.get('commit', '?')}`"],
        ["Commitdatum", pp.get("commitDatum", "?"), sa.get("commitDatum", "?")],
        ["Boomhash van de gebruikte map", f"`{pp.get('treeHash', '?')}` ({pp.get('treePad', '')})",
         "; ".join(f"{k}: `{v}`" for k, v in (sa.get("treeHashes") or {}).items())],
        ["Aantal bestanden gebruikt", intf(pp.get("aantalBestanden")), intf(sa.get("aantalBestandenGebruikt"))],
    ], "Herkomst en exacte versies van de datasets", ["l", "l", "l"], [0.18, 0.41, 0.41], label="tab:resultaten-datasets")
    d.p("Als referentielijst voor merknamen wordt de Tranco-lijst gebruikt@@cite:LePochat2019@@. De onderstaande tabel geeft de exacte versie die in het proof of concept is opgenomen.")
    d.table(["Referentiegegeven", "Waarde"], [
        ["Tranco-lijst (bestand in de repository)", tr.get("bestand", "?")],
        ["SHA-256 van de Tranco-lijst", f"`{tr.get('sha256', '?')}`"],
        ["Aantal regels", intf(tr.get("regels"))],
    ], "Referentielijst voor merknamen", ["l", "l"], [0.3, 0.7], label="tab:resultaten-tranco")

    # ---- Optioneel: seed-sweep (enkel indien uitgevoerd) --------------------------------------
    sweep = res.get("seedSweep")
    if sweep:
        d.h(2, "Aanvullend: gevoeligheid voor de seed van de opsplitsing")
        rows, fprs, precs = [], [], []
        for r in sweep:
            if r.get("status") != "ok":
                rows.append([r["seed"], "mislukt", "", "", "", "", ""]); continue
            c_ = r["evaluatie"]["classificatie"]
            fprs.append(c_["fpr"]); precs.append(c_["precision"])
            rows.append([r["seed"], num(r["model"]["gebruikteCost"], 2), drempel_nl(r["model"].get("beslissingsdrempel")), pct(c_["fpr"]), pct(c_["recall"]), pct(c_["precision"]),
                         len(r["evaluatie"]["uitleg"]["tekortkomingen"])])
        d.table(["Seed", "Gekozen cost", "Drempel", "FPR", "Recall", "Precision", "Uitleg-tekortkomingen"], rows,
                "Resultaten per seed", ["r", "r", "r", "r", "r", "r", "r"], label="tab:resultaten-seeds")
        if fprs:
            d.p(f"FPR over {len(fprs)} seeds: gemiddeld {pct(mean(fprs))}, minimum {pct(min(fprs))}, maximum {pct(max(fprs))}.")

    return d, title


SAMENVATTING_JA = ("De resultaten tonen aan dat het mogelijk is om met de gekozen aanpak een lage false-positive-rate te combineren "
                   "met controleerbare verklaringen voor de risicoscore.")
SAMENVATTING_NEE = ("De resultaten tonen aan dat de gekozen aanpak potentieel biedt voor interpreteerbare phishingdetectie, "
                    "maar nog niet volledig voldoet aan de vooropgestelde succescriteria.")


def lijst_nl(items):
    return items[0] if len(items) == 1 else ", ".join(items[:-1]) + " en " + items[-1] if items else "n.v.t."


def lcfirst(t):
    return t if t.startswith("`") or not t else t[0].lower() + t[1:]


def build_samenvatting(run: Path) -> str:
    """Vult de samenvatting van de bachelorproef in met de resultaten van het experiment."""
    res = load(run / "rep1" / "resultaat.json", {})
    cfg = res.get("configuratie", {})
    hoofd = res.get("hoofdexperiment", {})
    model = hoofd.get("model", {})
    ev = hoofd.get("evaluatie") or {}
    cm, uitleg = ev.get("classificatie"), ev.get("uitleg")
    _, _, _, overall = succes(cm, uitleg)

    def p(x):
        return num(x * 100, 2) if x is not None else "n.v.t."

    aantal_impl = len(cfg.get("geimplementeerdeKenmerken", []))
    gewichten = {k: v for k, v in model.get("gewichten", {}).items() if v != 0}
    top = sorted(gewichten.items(), key=lambda kv: -abs(kv[1]))[:3]
    top_txt = lijst_nl([inline_tex(f"{short_id(k)} ({lcfirst(dict(CANDIDATE_FEATURES).get(short_id(k), ''))})") for k, _ in top])
    verwees = "verwees elk" if (uitleg is not None and not uitleg["tekortkomingen"]) else "verwees niet elk"

    return (
        "% Automatisch gegenereerd door experiment/lib/report.py - niet met de hand aanpassen.\n"
        "\\chapter{Samenvatting}\n\n"
        "Phishing via e-mail blijft een belangrijk beveiligingsrisico. Wanneer een phishingmail de filters passeert, moet de gebruiker zelf inschatten of het bericht te vertrouwen is. "
        "Mailclients tonen daarbij vaak niet de gegevens die voor die beoordeling relevant zijn, zoals het volledige afzenderadres of de werkelijke bestemming van een link. "
        "Deze bachelorproef onderzoekt daarom hoe een interpreteerbare risicoscore voor phishingmails kan worden opgebouwd uit structurele e-mailkenmerken, "
        "zodat phishing met een lage false-positive-rate wordt gedetecteerd en elke score herleidbaar is tot controleerbaar bewijs in de e-mail.\n\n"
        "Op basis van een literatuurstudie werden eerst de requirements en de kandidaat-kenmerken bepaald. "
        f"Vervolgens werd een proof of concept ontwikkeld dat {aantal_impl} kandi\\-daat-kenmerken berekent rond de afzenderidentiteit, het transport, de opbouw van URL's en misleidende hyperlinks. "
        "Een logistische regressie met L1-regularisatie combineert deze kenmerken tot een risicoscore. "
        "Het model werd getraind en getest op phishingmails uit de Phishing Pot dataset en legitieme e-mails uit het Spam\\-Assassin Public Corpus.\n\n"
        "Het onderzoek is geslaagd bij een false-positive-rate van hoogstens 3\\% en controleerbaar bewijs voor elk bijdragend kenmerk in een steekproef van 50 e-mails.\n\n"
        f"Het model behaalt op de testset een false-positive-rate van {p(cm['fpr']) if cm else 'n.v.t.'}\\%, een precision van {p(cm['precision']) if cm else 'n.v.t.'}\\% "
        f"en een recall van {p(cm['recall']) if cm else 'n.v.t.'}\\%. "
        f"Van de {aantal_impl} kandidaat-kenmerken behouden {len(gewichten)} een gewicht verschillend van nul, waarbij {top_txt} het zwaarst doorwegen. "
        f"In de steekproef {verwees} bijdragend kenmerk naar concreet bewijs in de e-mail.\n\n"
        f"{SAMENVATTING_JA if overall else SAMENVATTING_NEE}\n\n"
        "Het proof of concept vormt een technische basis voor ondersteuning van e-mail\\-gebruikers. "
        "Of de uitleg hen ook helpt om betere beslissingen te nemen, vraagt verder onderzoek.\n"
    )


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--run-dir", required=True)
    a = ap.parse_args()
    run = Path(a.run_dir)
    out = run / "rapport"
    (out / "figuren").mkdir(parents=True, exist_ok=True)
    for old in (out / "figuren").glob("*.svg"):
        old.unlink()
    doc, title = build(run, out)
    (out / "rapport.md").write_text(render_md(doc, "figuren"))
    (out / "rapport.html").write_text(render_html(doc, title))
    (out / "rapport.tex").write_text(render_tex(doc, "figuren"))
    (out / "rapport-standalone.tex").write_text(STANDALONE)
    (out / "samenvatting.tex").write_text(build_samenvatting(run))
    for b in doc.blocks:
        if b[0] == "fig":
            (out / "figuren" / f"{b[1]}.svg").write_text(b[2].svg())
    print(f"Rapport geschreven naar {out}")


if __name__ == "__main__":
    main()
