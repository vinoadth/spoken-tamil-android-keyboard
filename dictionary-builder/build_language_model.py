#!/usr/bin/env python3
"""Build the keyboard's language model from the Spoken Tamil (SST) database.

    make language-model                          # the usual way, from the project root
    python3 build_language_model.py --data DIR   # DIR = the sst-lingua-data folder

Reads (never writes) the sst-lingua-data folder of the book project:
  build/sst.duckdb       words, their grammatical forms and the example sentences
  tools/sst_morph.py     the book's noun rules, for nouns that have no case forms in the database yet
and endings.tsv next to this script. Writes app/src/main/assets/language_model.tsv.

The DuckDB file and the Neo4j graph are built from the same data/ files. After improving the data, rebuild
the DuckDB file (tools/build_duckdb.py) and run this again; no app code changes.

What goes into the model
  - every form of every word, with a tag (its grammatical role), a person and a weight;
  - which word follows which, and which kind of word follows which, counted in the verified sentences;
  - the joining rules of endings.tsv.
A form the author has not checked yet is included with a lower weight, so a checked form wins when both fit.
"""

import argparse
import re
import sys
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parent
DEFAULT_DATA = PROJECT.parent / "spoken-tamil-doc" / "sst-lingua-data"
DEFAULT_OUTPUT = PROJECT / "app" / "src" / "main" / "assets" / "language_model.tsv"
LAYOUT = PROJECT / "app/src/main/java/com/standardspokentamil/layout/TamSstLayout.kt"

FORMAT_VERSION = 1
START = "<s>"
UNKNOWN = "x"
SCALE = 10000               # weights are written as whole numbers of 1/SCALE

UNVERIFIED_FACTOR = 0.5     # weight of a rule-built form the author has not checked, against a checked one
UNSEEN_SHARE = 0.6          # how much weight forms get from their word and tag, next to their own count

# The subject pronoun and the person ending its verb takes (book ch4, human and non-human person endings).
SUBJECTS = {
    "náŋ": "1sg", "náma": "1pl", "náňga": "1pl", "ní": "2sg", "níňga": "2pl",
    "avaŋ": "3sg_m", "ivaŋ": "3sg_m", "ava": "3sg_f", "iva": "3sg_f", "avarù": "3sg_resp", "ivarù": "3sg_resp",
    "avaňga": "3pl", "ivaňga": "3pl", "adù": "3sg_n", "idù": "3sg_n",
}

NOMINAL = {"noun": "n", "name": "n", "pronoun": "p"}
SIMPLE_TAGS = {"adverb": "adv", "adjective": "adj", "interjection": "intj", "postposition": "post",
               "conjunction": "conj", "number": "num", "interrogative": "wh", "demonstrative": "dem",
               "quantifier": "quant", "expressive": "intj"}
CASE_TAGS = {"nominative": "nom", "oblique": "obl", "possessive": "obl", "objective": "obj", "dative": "dat",
             "locative": "loc", "instrumental": "ins", "causal": "ins", "sociative": "soc"}
FORM_TAGS = {"imperative": "v.imp", "converb": "v.conv", "infinitive": "v.inf", "modifier": "v.mod",
             "nominalized": "v.nomz", "conditional": "v.cond", "concessive": "v.cond", "permissive": "v.perm",
             "desiderative": "v.need", "without": "v.without", "reported": "v.hear", "joined": "join"}
TENSE_TAGS = {"past": "v.past", "present_continuous": "v.pres", "habitual": "v.hab"}

STEM = "stem"               # a base that is looked up when typed but is not a word by itself


def nfc(text):
    return unicodedata.normalize("NFC", text)


def tag_of(pos, lexeme_id, feats):
    """The grammatical role of one form, as a short tag."""
    if feats.get("mood") == "question":
        return "e.question"
    if feats.get("clitic") == "nu":
        return "e.quote"
    if feats.get("clitic") == "ó" and pos == "verb":
        return "e.whether"
    if lexeme_id == "particle:illà":
        return "v.neg"
    if lexeme_id == "auxiliary:máţţù":
        return "v.wont" if "person_id" in feats else STEM
    if pos == "auxiliary":
        return "v.modal"
    if pos in ("verb", "verb_loan"):
        form = feats.get("form")
        if form in ("root", "stem"):
            return STEM
        if form == "finite":
            if "evidential" in feats:
                return "v.hear"
            if feats.get("polarity") == "negative":
                return "v.neg"
            tag = TENSE_TAGS.get(feats.get("tense"), "v.pres")
            return tag + ".n" if feats.get("gender") == "nonhuman" else tag
        if form == "imperative" and feats.get("polarity") == "negative":
            return "v.proh"
        return FORM_TAGS.get(form, "join" if pos == "verb_loan" else "v.other")
    derivation = feats.get("derivation", "")
    if derivation.startswith("adjective"):
        return "adj"
    if derivation.startswith("adverb"):
        return "adv"
    if feats.get("form") == "joined":
        return "join"
    if pos in NOMINAL:
        return f"{NOMINAL[pos]}.{CASE_TAGS.get(feats.get('case'), 'nom')}"
    if pos in SIMPLE_TAGS:
        case = CASE_TAGS.get(feats.get("case"), "nom")
        return SIMPLE_TAGS[pos] if case in ("nom", "obl") else f"p.{case}"
    return "part"


def keyboard_letters():
    """Every character on the letter keys, read from the layout so the two can't drift apart."""
    source = LAYOUT.read_text(encoding="utf-8")
    keys = re.findall(r'KeyDef\("A[BCD]\d+",\s*((?:"[^"]*"(?:,\s*)?){4})\)', source)
    chars = {c for key in keys for c in re.findall(r'"([^"]*)"', key)}
    letters = {chr(int(c[2:], 16)) if c.startswith("\\u") else c for c in chars}
    if len(letters) < 60:
        sys.exit(f"error: read only {len(letters)} letters from {LAYOUT}; has its format changed?")
    return letters


def sentences_to_words(text):
    """Split a text into sentences and each sentence into words; file names, dates and the like are dropped."""
    for part in re.split(r"[.?!;:…]+(?=\s|$)|\n", nfc(text)):
        words = []
        for chunk in part.split():
            chunk = chunk.strip("\"'“”‘’(),.?!*-–—…/[]")
            if chunk:
                words.append(chunk if all(ch.isalpha() for ch in chunk) else None)
        # A dropped chunk splits the sentence, so its neighbours are not counted as following each other.
        run = []
        for w in words + [None]:
            if w is not None:
                run.append(w)
            elif run:
                yield run
                run = []


def load_endings(path):
    rows, header = [], None
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cells = nfc(line).split("\t")
        if header is None:
            header = cells
            continue
        if len(cells) != len(header):
            sys.exit(f"error: {path.name}: expected {len(header)} columns: {line!r}")
        row = dict(zip(header, cells))
        row["tags"] = row["tags"].split(",")
        rows.append(row)
    return rows


class Entry:
    __slots__ = ("word", "lexeme", "tag", "person", "verified", "weight")

    def __init__(self, word, lexeme, tag, person, verified):
        self.word, self.lexeme, self.tag, self.person, self.verified = word, lexeme, tag, person, verified
        self.weight = 0.0


def load_forms(con, morph, typeable, report):
    """{(word, lexeme, tag, person): Entry} for every form the keyboard can type."""
    lexemes = {i: (nfc(lemma), pos) for i, lemma, pos in con.execute("select id, lemma, pos from lexemes").fetchall()}
    entries, with_case, phrases = {}, set(), set()

    def add(word, lexeme, tag, person, verified):
        if not all(ch in typeable for ch in word):
            if all(ch.isalpha() or ch == " " for ch in word) and verified:
                phrases.add(word)
            else:
                report["not typeable"].append(word)
            return
        key = (word, lexeme, tag, person)
        if key in entries:
            entries[key].verified |= verified
        else:
            entries[key] = Entry(word, lexeme, tag, person, verified)

    for word, lexeme, feature_list, verified, rule in con.execute(
            "select sst, lexeme_id, features, verified, rule from forms order by id").fetchall():
        word, feats = nfc(word), dict(f.split("=", 1) for f in feature_list)
        lemma, pos = lexemes[lexeme]
        if feats.get("naturalness") == "accepted_not_natural":
            continue
        if feats.get("case", "nominative") != "nominative":
            with_case.add(lexeme)
        # The book's noun rules only cover a word that ends in a vowel or -oŋ (sst_morph.noun_class_from_ending).
        if rule.startswith("noun_") and not verified and not morph.noun_class_from_ending(lemma, VOWELS):
            report["noun forms outside the rules"].append(word)
            continue
        tag = tag_of(pos, lexeme, feats)
        add(word, lexeme, tag, feats.get("person_id", "-") if tag.startswith("v.") else "-", verified)

    # Nouns without any case form (one that has some but not all is irregular, like mínù): the noun group is read off the ending, as the book describes. Plurals in
    # -ňga take a different join (avaňga -> avaňgaļà) that the noun rules do not cover.
    for lexeme, (lemma, pos) in lexemes.items():
        if pos != "noun" or lexeme in with_case or " " in lemma or lemma.endswith("ňga"):
            continue
        noun_class = morph.noun_class_from_ending(lemma, VOWELS)
        if noun_class:
            report["nouns given case forms by rule"].append(lemma)
            for form in morph.noun_paradigm(lemma, noun_class):
                add(nfc(form["sst"]), lexeme, "n." + CASE_TAGS[form["features"]["case"]], "-", False)

    # "won't": máţţù takes the person endings (suffixes.csv, negative_maattu).
    if "auxiliary:máţţù" in lexemes:
        for pid, ending, *_ in morph.PERSON_ENDINGS:
            add("máţţ" + nfc(ending), "auxiliary:máţţù", "v.wont", pid, False)
    return lexemes, entries, phrases


VOWELS = set("aáàæeéèiíìoóuúù")


def split_ending(word, by_word, endings):
    """The ending row that turns a known form into [word], or None."""
    for row in endings:
        if word.endswith(row["to"]):
            base = word[: -len(row["to"])] + row["from"]
            if any(accepts(row, e) for e in by_word.get(base, ())):
                return row
    return None


def accepts(row, entry):
    return entry.tag in row["tags"] and (row["person"] == "-" or entry.person in row["person"].split(","))


def build(args):
    sys.dont_write_bytecode = True          # leave no __pycache__ in the book project
    sys.path.insert(0, str(args.data / "tools"))
    try:
        import duckdb
    except ImportError:
        sys.exit("error: the duckdb package is missing; run with the Python of the sst-lingua-data .venv (make language-model)")
    import sst_morph as morph

    db = args.data / "build" / "sst.duckdb"
    if not db.is_file():
        sys.exit(f"error: {db} not found; build it with tools/build_duckdb.py")
    newer = [p.name for p in sorted((args.data / "data").glob("*.*")) if p.stat().st_mtime > db.stat().st_mtime]
    if newer:
        print(f"warning: changed after {db.name} was built, so not included: {', '.join(newer)}", file=sys.stderr)

    con = duckdb.connect(str(db), read_only=True)
    built_at = con.execute("select value from meta where key = 'built_at'").fetchone()[0]
    typeable, report = keyboard_letters(), defaultdict(list)
    endings = load_endings(HERE / "endings.tsv")
    lexemes, entries, phrases = load_forms(con, morph, typeable, report)

    texts = [t for (t,) in con.execute("select sst from sentences where verified order by id").fetchall()]
    if args.holdout:
        held = texts[::args.holdout]
        texts = [t for i, t in enumerate(texts) if i % args.holdout]
        args.holdout_file.write_text("\n".join(" ".join(s) for t in held for s in sentences_to_words(t)) + "\n",
                                     encoding="utf-8")
    sentences = [s for t in texts for s in sentences_to_words(t)]

    by_word = defaultdict(list)
    for e in entries.values():
        if e.tag != STEM:
            by_word[e.word].append(e)

    # Words the sentences use that the database has no form for: kept as they are, unless they are
    # a known form plus one of the endings (the keyboard builds those itself).
    counts = Counter(w for s in sentences for w in s)
    ending_counts = Counter()
    ending_of = {}
    for word, n in counts.items():
        if word in by_word:
            continue
        row = split_ending(word, by_word, endings)
        if row:
            ending_of[word] = row["id"]
            ending_counts[row["id"]] += n
        elif all(ch in typeable for ch in word):
            tag = "part" if word == "dáŋ" else UNKNOWN
            entries[(word, "-", tag, "-")] = Entry(word, "-", tag, "-", True)
            by_word[word].append(entries[(word, "-", tag, "-")])
            report["only in sentences"].append(word)
        else:
            report["not typeable"].append(word)

    # Set phrases (sani keǯamà) teach the next word; their words become words of their own.
    for phrase in sorted(phrases):
        words = phrase.split()
        sentences.append([None] + words)
        for w in words:
            if w not in by_word and w not in ending_of:
                entries[(w, "-", UNKNOWN, "-")] = Entry(w, "-", UNKNOWN, "-", True)
                by_word[w].append(entries[(w, "-", UNKNOWN, "-")])

    # Weights: a form's own count, plus a share of what its word and its tag were seen doing elsewhere.
    lexeme_count, role_count, pos_count = Counter(), Counter(), Counter()
    for word, es in by_word.items():
        for e in es:
            share = counts[word] / len(es)
            pos = lexemes[e.lexeme][1] if e.lexeme != "-" else "-"
            e.weight = share
            lexeme_count[e.lexeme] += share
            role_count[(pos, e.tag, e.person)] += share
            pos_count[pos] += share
    roles_of_pos = defaultdict(set)
    for e in entries.values():
        if e.tag != STEM and e.lexeme != "-":
            roles_of_pos[lexemes[e.lexeme][1]].add((e.tag, e.person))
    for e in entries.values():
        if e.tag == STEM or e.lexeme == "-":
            continue
        pos = lexemes[e.lexeme][1]
        p_role = (role_count[(pos, e.tag, e.person)] + 0.1) / (pos_count[pos] + 0.1 * len(roles_of_pos[pos]))
        e.weight += UNSEEN_SHARE * (lexeme_count[e.lexeme] + 0.5) * p_role * (1 if e.verified else UNVERIFIED_FACTOR)

    def tags_of(word):
        if word in ending_of:
            return {"e." + ending_of[word]: 1.0}
        es = by_word.get(word)
        if not es:
            return {UNKNOWN: 1.0}
        total = sum(e.weight for e in es)
        out = Counter()
        for e in es:
            out[e.tag] += e.weight / total if total else 1 / len(es)
        return out

    pairs, triples, tag_pairs = Counter(), Counter(), Counter()
    for s in sentences:
        phrase = s[0] is None               # a set phrase does not start a sentence
        words = s[1:] if phrase else [START] + s
        for i in range(1, len(words)):
            pairs[(words[i - 1], words[i])] += 1
            if i > 1:
                triples[(words[i - 2], words[i - 1], words[i])] += 1
            if not phrase:
                before = {START: 1.0} if words[i - 1] == START else tags_of(words[i - 1])
                for a, x in before.items():
                    for b, y in tags_of(words[i]).items():
                        tag_pairs[(a, b)] += x * y

    host_total = {}
    for row in endings:
        hosts = {t for r in endings if r["id"] == row["id"] for t in r["tags"]}
        host_total[row["id"]] = sum(n for (_, t, _), n in role_count.items() if t in hosts)

    rows = [
        "# Spoken Tamil language model for the keyboard. Generated by dictionary-builder/build_language_model.py; do not edit.",
        f"# Built from the SST database of {built_at}.",
        f"V\t{FORMAT_VERSION}",
    ]
    lexeme_no = {l: i for i, l in enumerate(sorted({e.lexeme for e in entries.values()} - {"-"}))}
    for e in sorted(entries.values(), key=lambda e: (e.word, e.lexeme, e.tag, e.person)):
        rows.append(f"W\t{e.word}\t{lexeme_no.get(e.lexeme, -1)}\t{e.tag}\t{e.person}\t{max(0 if e.tag == STEM else 1, round(e.weight * SCALE))}")
    rows += [f"S\t{p}\t{pid}" for p, pid in SUBJECTS.items() if p in by_word]
    for r in endings:
        rate = (ending_counts[r["id"]] + 0.5) / (host_total[r["id"]] + 1)
        rows.append(f"E\t{r['id']}\t{','.join(r['tags'])}\t{r['person']}\t{r['from']}\t{r['to']}\t{round(rate * SCALE)}")
    rows += [f"T\t{a}\t{b}\t{round(n * SCALE)}" for (a, b), n in sorted(tag_pairs.items()) if n * SCALE >= 1]
    rows += [f"2\t{a}\t{b}\t{n}" for (a, b), n in sorted(pairs.items())]
    rows += [f"3\t{a}\t{b}\t{c}\t{n}" for (a, b, c), n in sorted(triples.items())]
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text("\n".join(rows) + "\n", encoding="utf-8", newline="\n")

    real = [e for e in entries.values() if e.tag != STEM]
    print(f"Wrote {args.output} ({args.output.stat().st_size // 1024} KB) from the database of {built_at}")
    print(f"  {len({e.word for e in real})} spellings, {len({e.word for e in real if e.verified})} of them checked, "
          f"{len(lexeme_no)} words")
    print(f"  {len(sentences)} sentences and phrases, {sum(counts.values())} running words, "
          f"{len(pairs)} word pairs; endings seen: {dict(ending_counts)}")
    for name, words in report.items():
        words = sorted(set(words))
        shown = words if args.verbose else words[:8]
        print(f"  {name}: {len(words)} ({', '.join(shown)}{'' if len(shown) == len(words) else ', …'})")


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--data", type=Path, default=DEFAULT_DATA, help=f"the sst-lingua-data folder (default: {DEFAULT_DATA})")
    p.add_argument("-o", "--output", type=Path, default=DEFAULT_OUTPUT, help="file to write")
    p.add_argument("--holdout", type=int, default=0, metavar="N",
                   help="leave out every Nth sentence and write those to --holdout-file, to measure the predictions")
    p.add_argument("--holdout-file", type=Path, default=Path("holdout.txt"))
    p.add_argument("-v", "--verbose", action="store_true", help="list every skipped or added word")
    build(p.parse_args())


if __name__ == "__main__":
    main()
