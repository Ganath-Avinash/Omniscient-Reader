"""Builds app/src/main/assets/dictionary.db from Princeton WordNet 3.0 (licence: assets/licenses/wordnet.txt).

Input:  build/wordnet-dl/WordNet-3.0/dict  (index.*, data.*, *.exc extracted from WordNet-3.0.tar.gz)
Output: one row per (single word, part of speech): its most common sense's meaning and first example,
        plus an `irregular` table (went -> go, mice -> mouse, ...).
Run:    python tools/build_wordnet_dictionary.py
"""
import os, re, sqlite3, shutil

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DICT = os.path.join(ROOT, "build", "wordnet-dl", "WordNet-3.0", "dict")
LIC = os.path.join(ROOT, "build", "wordnet-dl", "WordNet-3.0", "LICENSE")
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "dictionary.db")
POS_NAME = {"n": "noun", "v": "verb", "a": "adjective", "r": "adverb"}
POS_FILE = {"n": "noun", "v": "verb", "a": "adj", "r": "adv"}
POS_ORDER = {"n": 0, "v": 1, "a": 2, "r": 3}
WORD = re.compile(r"^[a-z][a-z'-]*$")

def read_glosses(pos):
    glosses = {}
    with open(os.path.join(DICT, "data." + POS_FILE[pos]), encoding="utf-8") as f:
        for line in f:
            if line.startswith("  "): continue                      # licence header
            head, _, gloss = line.partition(" | ")
            glosses[head.split(" ", 1)[0]] = gloss.strip()
    return glosses

def split_gloss(gloss):
    """'bright; shining; "a luminous glow"; "luminous stars"' -> ('Bright; shining', 'A luminous glow')"""
    parts = [p.strip() for p in re.split(r";\s+(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", gloss)]
    defs = [p for p in parts if not p.startswith('"')]
    exs = [p.strip('"').strip() for p in parts if p.startswith('"')]
    meaning = "; ".join(defs).strip()
    meaning = meaning[:1].upper() + meaning[1:]
    return meaning, (exs[0][:1].upper() + exs[0][1:] if exs else None)

entries = {}          # lemma -> list of (rank tuple, pos, meaning, example)
lemmas = set()
freq = {}                                                         # lemma -> WordNet sense-tag count (how common)
for pos in "nvar":
    glosses = read_glosses(pos)
    with open(os.path.join(DICT, "index." + POS_FILE[pos]), encoding="utf-8") as f:
        for line in f:
            if line.startswith("  "): continue
            t = line.split()
            lemma, synset_cnt, p_cnt = t[0], int(t[2]), int(t[3])
            if not WORD.match(lemma): continue
            tagsense = int(t[4 + p_cnt + 1])
            offsets = t[4 + p_cnt + 2:]
            assert len(offsets) == synset_cnt, line[:60]
            meaning, example = split_gloss(glosses[offsets[0]])
            if example is None:                                     # borrow an example from the next senses
                for off in offsets[1:3]:
                    example = split_gloss(glosses[off])[1]
                    if example: break
            lemmas.add(lemma)
            freq[lemma] = freq.get(lemma, 0) + tagsense
            entries.setdefault(lemma, []).append(((-tagsense, POS_ORDER[pos]), POS_NAME[pos], meaning, example))

irregular = {}
for pos in "nvar":
    with open(os.path.join(DICT, POS_FILE[pos] + ".exc"), encoding="utf-8") as f:
        for line in f:
            t = line.split()
            if len(t) < 2: continue
            form, base = t[0], t[1]
            if not (WORD.match(form) and base in lemmas): continue
            irregular.setdefault(form, base)      # noun, verb, adj, adv order: first wins. The app decides between the form and its base by usage

os.makedirs(os.path.dirname(OUT), exist_ok=True)
if os.path.exists(OUT): os.remove(OUT)
db = sqlite3.connect(OUT)
db.executescript("""
CREATE TABLE entry (lemma TEXT NOT NULL, pos TEXT NOT NULL, meaning TEXT NOT NULL, example TEXT, freq INTEGER NOT NULL DEFAULT 0);
CREATE TABLE irregular (form TEXT PRIMARY KEY, lemma TEXT NOT NULL) WITHOUT ROWID;
""")
rows = []
for lemma in sorted(entries):
    for _, pos, meaning, example in sorted(entries[lemma], key=lambda e: e[0]):   # most common part of speech first
        rows.append((lemma, pos, meaning, example, freq[lemma]))
db.executemany("INSERT INTO entry VALUES (?,?,?,?,?)", rows)
db.execute("CREATE INDEX idx_entry_lemma ON entry(lemma)")
db.executemany("INSERT INTO irregular VALUES (?,?)", sorted(irregular.items()))
db.commit(); db.execute("VACUUM"); db.close()

lic_dir = os.path.join(ROOT, "app", "src", "main", "assets", "licenses")
os.makedirs(lic_dir, exist_ok=True)
shutil.copyfile(LIC, os.path.join(lic_dir, "wordnet.txt"))
print(f"{len(entries)} words, {len(rows)} entries, {len(irregular)} irregular forms, {os.path.getsize(OUT)/1e6:.1f} MB -> {os.path.normpath(OUT)}")
