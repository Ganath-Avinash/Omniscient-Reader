"""Python twin of the Kotlin Morphy + LookupEngine (app/src/main/java/.../data/dictionary).
Used to check the rules against the seed dictionary before porting. Keep both in step."""
import re, sqlite3, os, sys

VOWELS = "aeiou"

def clean(raw):
    s = raw.replace("\u2019", "'").strip()
    s = re.sub(r"^[^A-Za-z]+|[^A-Za-z]+$", "", s)       # quotes, punctuation, digits at both ends
    s = re.sub(r"'s$", "", s, flags=re.I)                # possessive
    return s.lower()

def candidates(w):
    out = []
    def add(x):
        if len(x) >= 2 and x not in out: out.append(x)
    def stems(b):
        """Order the possible stems of a word whose ending was cut off, e.g. hopp -> hop, hop -> hope, walk -> walk."""
        if len(b) >= 3 and b[-1] == b[-2] and b[-1] not in VOWELS:   # hopping -> hopp: undouble first
            add(b[:-1]); add(b); add(b + "e")
        elif len(b) >= 3 and b[-1] not in VOWELS + "wxy" and b[-2] in VOWELS and b[-3] not in VOWELS:  # hoping -> hop: silent e first
            add(b + "e"); add(b)
        else:
            add(b); add(b + "e")
    add(w)
    if w.endswith("ing") and len(w) > 4:
        stems(w[:-3])
    if w.endswith("ied") and len(w) > 4: add(w[:-3] + "y")
    elif w.endswith("ed") and len(w) > 3:
        stems(w[:-2])
    if w.endswith("ies") and len(w) > 4: add(w[:-3] + "y")
    if w.endswith("ves") and len(w) > 4: add(w[:-3] + "f"); add(w[:-3] + "fe")
    if w.endswith("men") and len(w) > 4: add(w[:-3] + "man")
    if w.endswith("es") and len(w) > 3: add(w[:-2]); add(w[:-1])
    elif w.endswith("s") and not w.endswith("ss") and len(w) > 3: add(w[:-1])
    if w.endswith("ier") and len(w) > 4: add(w[:-3] + "y")
    if w.endswith("iest") and len(w) > 5: add(w[:-4] + "y")
    if w.endswith("er") and len(w) > 3:
        stems(w[:-2])
    if w.endswith("est") and len(w) > 4:
        stems(w[:-3])
    if w.endswith("ily") and len(w) > 4: add(w[:-3] + "y")
    if w.endswith("ly") and len(w) > 3: add(w[:-2])
    return out

def lookup(db, raw):
    if len(raw.strip()) > 60: return ("TOO_LONG", None)
    w = clean(raw)
    if not w: return ("EMPTY", None)
    if re.search(r"\s", raw.strip()) and not re.fullmatch(r"[\W\d_]*[A-Za-z'\u2019-]+[\W\d_]*", raw.strip()):
        return ("TOO_LONG", None)
    def entry(t):
        return db.execute("SELECT lemma,pos,meaning,example,freq FROM entry WHERE lemma=? ORDER BY rowid LIMIT 1", (t,)).fetchone()
    exact = entry(w)
    irr = db.execute("SELECT lemma FROM irregular WHERE form=?", (w,)).fetchone()
    base = next((e for e in map(entry, ([irr[0]] if irr else []) + [c for c in candidates(w) if c != w]) if e), None)
    if exact is None: chosen = base
    elif base is None: chosen = exact
    elif exact[4] == 0 or base[4] >= 8 * exact[4]: chosen = base
    else: chosen = exact
    return ("FOUND", chosen[0]) if chosen else ("NOT_FOUND", w)

CASES = """Luminous luminous|“Luminous,” luminous|(fog) fog|Fog's fog|trees tree|lanterns lantern|running run|ran run|went go|was be
guides guide|guided guide|guiding guide|faded fade|fading fade|followed follow|following follow|hoping hope|hoped hope|hopped hop
hopping hop|stopped stop|stops stop|studies study|studied study|studying study|tried try|tries try|cried cry|cities city
boxes box|churches church|babies baby|wolves wolf|knives knife|mice mouse|children child|men man|women woman|happier happy
happiest happy|faster fast|fastest fast|bigger big|biggest big|better good|worse bad|whispered whisper|whispering whisper|shining shine
shone shine|dreams dream|brave brave|quietly quiet|swallowed swallow|walked walk|loving love|mysteries mystery""".replace("\n","|").split("|")

if __name__ == "__main__":
    db = sqlite3.connect(os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "dictionary.db"))
    bad = 0; n = 0
    for c in CASES:
        raw, exp = c.rsplit(" ", 1); n += 1
        st, got = lookup(db, raw)
        if st != "FOUND" or got != exp: bad += 1; print("FAIL", repr(raw), "->", st, got, "expected", exp)
    for raw, exp in [("zxqvk","NOT_FOUND"),("",  "EMPTY"),("   ","EMPTY"),("..!", "EMPTY"),("two words here","TOO_LONG"),("x"*80,"TOO_LONG")]:
        n += 1; st, _ = lookup(db, raw)
        if st != exp: bad += 1; print("FAIL", repr(raw), "->", st, "expected", exp)
    print(f"{n-bad}/{n} passed"); sys.exit(1 if bad else 0)
