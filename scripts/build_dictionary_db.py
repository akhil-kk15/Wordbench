#!/usr/bin/env python3
"""
Builds the offline English dictionary SQLite database (dictionary.db.gz) from:
  1. Princeton WordNet 3.1 (definitions, parts of speech, example sentences,
     synonyms, antonyms, related words, and sense frequency counts)
  2. CMU Pronouncing Dictionary (ARPAbet phonemes -> Dictionary.com-style
     phonetic respelling + standard IPA)

Output:
  app/src/main/assets/dictionary.db.gz
"""

import gzip
import os
import re
import shutil
import sqlite3
import tarfile
import urllib.request
from collections import defaultdict
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parent.parent
CACHE_DIR = PROJECT_ROOT / "scripts" / ".cache"
ASSETS_DIR = PROJECT_ROOT / "app" / "src" / "main" / "assets"
OUTPUT_DB = CACHE_DIR / "dictionary.db"
OUTPUT_GZ = ASSETS_DIR / "dictionary.db.bin"

WORDNET_URL = "https://wordnetcode.princeton.edu/wn3.1.dict.tar.gz"
CMUDICT_URL = "https://raw.githubusercontent.com/cmusphinx/cmudict/master/cmudict.dict"

# Curated pool of rich, engaging Dictionary.com-style Word of the Day candidates.
# We supplement this list with high-quality multi-syllable WordNet words with
# examples, pronunciations, and synonyms to ensure 400+ unique daily words.
CURATED_WOTD_SEEDS = [
    "ephemeral", "serendipity", "ubiquitous", "eloquent", "mellifluous",
    "perspicacious", "sanguine", "labyrinthine", "ineffable", "quixotic",
    "resplendent", "halcyon", "verisimilitude", "ebullient", "laconic",
    "magnanimous", "obfuscate", "pernicious", "reciprocity", "alacrity",
    "ambivalent", "ameliorate", "anachronism", "antithesis", "apocryphal",
    "arduous", "assiduous", "auspicious", "avarice", "bellicose",
    "benevolent", "bucolic", "cacophony", "cajole", "callous",
    "candor", "capricious", "castigate", "catalyst", "catharsis",
    "caustic", "celerity", "chicanery", "circumspect", "clandestine",
    "coalesce", "cogent", "commensurate", "compendious", "complacent",
    "conciliatory", "conflagration", "confluence", "conjecture", "connoisseur",
    "conspicuous", "contrite", "conundrum", "convivial", "copious",
    "corroborate", "credulous", "cryptic", "culpable", "cursory",
    "cynical", "dauntless", "dearth", "debacle", "decorum",
    "deferential", "deleterious", "delineate", "demagogue", "denigrate",
    "depravity", "deride", "desiccate", "desultory", "diaphanous",
    "diatribe", "dichotomy", "didactic", "diffident", "dilatory",
    "dilettante", "dirge", "discerning", "discomfit", "discordant",
    "discursive", "disingenuous", "disparate", "dissemble", "dissident",
    "diverge", "docile", "dogmatic", "dormant", "duplicity",
    "eclectic", "edify", "effervescent", "efficacious", "effrontery",
    "egregious", "elegy", "elicit", "elucidate", "emaciated",
    "embellish", "emollient", "empirical", "emulate", "enervate",
    "engender", "enigma", "ennui", "enthrall", "epiphany",
    "equanimity", "equivocal", "erudite", "eschew", "esoteric",
    "ethereal", "eulogy", "euphemism", "euphoria", "evanescent",
    "exacerbate", "exculpate", "execrable", "exhort", "exigent",
    "exonerate", "expedient", "explicit", "extemporaneous", "extol",
    "extraneous", "extricate", "exuberant", "facetious", "fallacious",
    "fastidious", "fatuous", "feckless", "fecund", "felicitous",
    "fervent", "fetid", "fickle", "finesse", "flagrant",
    "flippant", "florid", "flout", "foment", "forbearance",
    "fortuitous", "fractious", "frivolous", "frugal", "fulminate",
    "furtive", "gainsay", "garrulous", "gauche", "germane",
    "glib", "gossamer", "grandiloquent", "gregarious", "guile",
    "hackneyed", "hapless", "harangue", "harbinger", "haughty",
    "hedonist", "hegemony", "heresy", "hermetic", "heterogeneous",
    "hiatus", "hierarchy", "histrionic", "homogeneous", "hubris",
    "hyperbole", "iconoclast", "idiosyncrasy", "ignominious", "illicit",
    "imminent", "immutable", "impassive", "impecunious", "impede",
    "imperious", "imperturbable", "impervious", "impetuous", "implacable",
    "implicit", "impromptu", "impudent", "impugn", "inadvertent",
    "inane", "incandescent", "incendiary", "incessant", "inchoate",
    "incipient", "incisive", "incongruous", "incorrigible", "incredulous",
    "indefatigable", "indigenous", "indigent", "indolent", "indomitable",
    "ineluctable", "inept", "inert", "inexorable", "infallible",
    "infamous", "ingenuous", "inherent", "inimical", "inimitable",
    "iniquity", "innate", "innocuous", "inordinate", "insatiable",
    "inscrutable", "insidious", "insipid", "insolent", "insouciant",
    "instigate", "insular", "intangible", "intractable", "intransigent",
    "intrepid", "intrinsic", "inundate", "inure", "invective",
    "inveterate", "invidious", "irascible", "ironic", "irrevocable",
    "itinerant", "jaded", "jargon", "jocular", "jovial",
    "judicious", "juxtapose", "keen", "kismet", "knell",
    "labyrinth", "lacerate", "lachrymose", "lackadaisical", "languid",
    "largesse", "latent", "laudable", "lethargic", "levity",
    "lexicon", "libertine", "licentious", "limpid", "lithe",
    "livid", "loquacious", "lucid", "lugubrious", "luminous",
    "machination", "maelstrom", "maladroit", "malaise", "malevolent",
    "malinger", "malleable", "manifest", "maudlin", "maverick",
    "mawkish", "mendacious", "mercurial", "meretricious", "metamorphosis",
    "meticulous", "mettle", "microcosm", "militate", "mirth",
    "misanthrope", "mitigate", "modicum", "mollify", "monolithic",
    "moribund", "morose", "motley", "multifarious", "mundane",
    "munificent", "myopic", "myriad", "nadir", "nascent",
    "nebulous", "nefarious", "neologism", "neophyte", "nexus",
    "nimble", "nocturnal", "noisome", "nomadic", "nonchalant",
    "nonplussed", "nostalgia", "notorious", "novice", "noxious",
    "nuance", "obdurate", "obsequious", "obsolete", "obstinate",
    "obstreperous", "obtuse", "obviate", "occlude", "odious",
    "officious", "olfactory", "ominous", "omnipotent", "omniscient",
    "onerous", "opaque", "opprobrium", "opulent", "orator",
    "ornate", "orthodox", "oscillate", "ossify", "ostensible",
    "ostentatious", "ostracize", "overweening", "paean", "palatable",
    "palimpsest", "palliate", "pallid", "palpable", "panacea",
    "panache", "pandemic", "panegyric", "paradigm", "paradox",
    "paragon", "pariah", "parochial", "parsimonious", "partisan",
    "patent", "pathos", "paucity", "peccadillo", "pedantic",
    "pedestrian", "pejorative", "pellucid", "penchant", "penitent",
    "pensive", "penury", "peremptory", "perennial", "perfidious",
    "perfunctory", "peripatetic", "peripheral", "permeate", "perspicuous",
    "pertinacious", "pertinent", "perturb", "pervasive", "petulant",
    "philanthropy", "phlegmatic", "picaresque", "pied", "pithy",
    "placate", "placid", "platitude", "plausible", "plethora",
    "plucky", "poignant", "polemic", "politic", "polyglot",
    "polymath", "ponderous", "portent", "pragmatic", "prattle",
    "precarious", "precept", "precipitate", "precocious", "precursor",
    "predilection", "preeminent", "preempt", "prevaricate", "pristine",
    "probity", "proclivity", "procrastinate", "prodigal", "prodigious",
    "profligate", "profuse", "progeny", "prognosis", "prolific",
    "prolix", "promulgate", "propensity", "propitious", "prosaic",
    "proscribe", "protean", "protracted", "provident", "provincial",
    "provisional", "prowess", "prudent", "puerile", "pugnacious",
    "pulchritude", "punctilious", "pundit", "pungent", "punitive",
    "pusillanimous", "quagmire", "quail", "qualm", "quandary",
    "querulous", "quiescent", "quintessential", "raconteur", "ramification",
    "rancor", "rapacious", "rarefied", "raucous", "recalcitrant",
    "recant", "reclusive", "recondite", "redolent", "redoubtable",
    "redundant", "refractory", "refulgent", "refute", "relegate",
    "remonstrate", "reprehensible", "reprieve", "reproach", "reprobate",
    "repudiate", "requite", "rescind", "resilient", "resolute",
    "resonant", "respite", "restive", "reticent", "revere",
    "rhetoric", "ribald", "rife", "rigorous", "robust",
    "rococo", "ruminate", "rustic", "sacrosanct", "sagacious",
    "salient", "salubrious", "salutary", "sanctimonious", "sardonic",
    "sartorial", "satiate", "saturnine", "saunter", "savant",
    "scintillating", "scrupulous", "scrutinize", "scurrilous", "sedentary",
    "sedulous", "semblance", "seminal", "senescent", "sententious",
    "sentient", "sequester", "serene", "servile", "shibboleth",
    "simulacrum", "sinecure", "sinuous", "skeptic", "slothful",
    "sobriety", "solicitous", "soliloquy", "solipsism", "somnolent",
    "sonorous", "sophistry", "soporific", "sordid", "spartan",
    "specious", "spendthrift", "splenetic", "sporadic", "spurious",
    "squalid", "squander", "staid", "stalwart", "stanch",
    "steadfast", "stentorian", "stigma", "stint", "stipulate",
    "stoic", "stolid", "stratagem", "strident", "stringent",
    "stultify", "stupefy", "stygian", "suave", "subjugate",
    "sublime", "subliminal", "subpoena", "subsequent", "subservient",
    "subside", "substantiate", "subterfuge", "subtle", "subversive",
    "succinct", "succor", "suffuse", "sullen", "sumptuous",
    "sundry", "supercilious", "superfluous", "superlative", "supine",
    "supplant", "supple", "supplicant", "surfeit", "surmise",
    "surmount", "surreptitious", "susceptible", "sybarite", "sycophant",
    "syllogism", "sylvan", "symbiosis", "symmetry", "synchronous",
    "synergy", "synopsis", "synthesis", "tacit", "taciturn",
    "tactile", "talisman", "tangential", "tangible", "tantamount",
    "tawdry", "tedious", "temerity", "temperate", "tempestuous",
    "tenacious", "tendentious", "tenet", "tenuous", "tepid",
    "terse", "testy", "tether", "thespian", "thwart",
    "timorous", "tirade", "titular", "toady", "torpid",
    "torpor", "tortuous", "touchstone", "tout", "tractable",
    "tranquil", "transcend", "transgress", "transient", "translucent",
    "transmute", "transparent", "travail", "travesty", "treatise",
    "tremulous", "trenchant", "trepidation", "trite", "truculent",
    "truncate", "tumultuous", "turbid", "turgid", "turpitude",
    "tutelage", "tyro", "umbrage", "unanimous", "unassuming",
    "unbridled", "uncanny", "unctuous", "undermine", "underscore",
    "undulate", "unequivocal", "unfathomable", "unfettered", "ungainly",
    "unilateral", "unimpeachable", "unison", "unmitigated", "unobtrusive",
    "unprecedented", "unruly", "unscathed", "unscrupulous", "unseemly",
    "untoward", "unwieldy", "unwitting", "upbraid", "urbane",
    "usurp", "utilitarian", "utopian", "uxorious", "vacillate",
    "vacuous", "vagary", "vainglorious", "valedictory", "valiant",
    "validate", "valor", "vanguard", "vapid", "variegated",
    "vaunt", "vehement", "venal", "venerable", "venerate",
    "venial", "veracious", "verbiage", "verbose", "verdant",
    "veritable", "vernacular", "versatile", "vertigo", "verve",
    "vestige", "vex", "viable", "vicarious", "vicissitude",
    "vigilant", "vignette", "vilify", "vindicate", "vindictive",
    "virago", "virile", "virtuoso", "virulent", "visceral",
    "viscous", "vitiate", "vitriolic", "vituperate", "vivacious",
    "vivid", "vociferous", "volatile", "volition", "voluble",
    "voluminous", "voracious", "votary", "vouchsafe", "vulnerable",
    "waggish", "waive", "wane", "wanton", "warrant",
    "wary", "watershed", "waver", "welter", "wheedle",
    "whet", "whimsical", "wily", "winnow", "winsome",
    "wistful", "wizened", "wont", "worldly", "wraith",
    "wrangle", "wry", "xenophobia", "yearn", "yield",
    "yoke", "zeal", "zealot", "zenith", "zephyr",
]

# ARPAbet vowels
VOWELS = {
    "AA", "AE", "AH", "AO", "AW", "AY",
    "EH", "ER", "EY", "IH", "IY", "OW", "OY", "UH", "UW"
}

# Valid English syllable onsets (in ARPAbet) for Maximal Onset Principle
VALID_ONSETS_2 = {
    ("P", "L"), ("P", "R"), ("P", "Y"),
    ("B", "L"), ("B", "R"), ("B", "Y"),
    ("T", "R"), ("T", "W"), ("T", "Y"),
    ("D", "R"), ("D", "W"), ("D", "Y"),
    ("K", "L"), ("K", "R"), ("K", "W"), ("K", "Y"),
    ("G", "L"), ("G", "R"), ("G", "W"),
    ("F", "L"), ("F", "R"), ("F", "Y"),
    ("V", "Y"),
    ("TH", "R"), ("TH", "W"),
    ("SH", "R"),
    ("S", "P"), ("S", "T"), ("S", "K"), ("S", "M"), ("S", "N"),
    ("S", "L"), ("S", "W"), ("S", "F"),
    ("M", "Y"), ("N", "Y"), ("HH", "Y"), ("HH", "W"),
}

VALID_ONSETS_3 = {
    ("S", "P", "L"), ("S", "P", "R"), ("S", "P", "Y"),
    ("S", "T", "R"), ("S", "T", "Y"),
    ("S", "K", "L"), ("S", "K", "R"), ("S", "K", "W"), ("S", "K", "Y"),
}

# ARPAbet -> IPA mapping
ARPABET_TO_IPA = {
    "AA": "ɑː", "AE": "æ", "AH0": "ə", "AH1": "ʌ", "AH2": "ʌ",
    "AO": "ɔː", "AW": "aʊ", "AY": "aɪ",
    "EH": "ɛ", "ER0": "ər", "ER1": "ɜːr", "ER2": "ɜːr",
    "EY": "eɪ", "IH": "ɪ", "IY": "iː", "OW": "oʊ", "OY": "ɔɪ",
    "UH": "ʊ", "UW": "uː",
    "B": "b", "CH": "tʃ", "D": "d", "DH": "ð", "F": "f", "G": "ɡ",
    "HH": "h", "JH": "dʒ", "K": "k", "L": "l", "M": "m", "N": "n",
    "NG": "ŋ", "P": "p", "R": "r", "S": "s", "SH": "ʃ", "T": "t",
    "TH": "θ", "V": "v", "W": "w", "Y": "j", "Z": "z", "ZH": "ʒ",
}

CONSONANT_RESPELL = {
    "B": "b", "CH": "ch", "D": "d", "DH": "th", "F": "f", "G": "g",
    "HH": "h", "JH": "j", "K": "k", "L": "l", "M": "m", "N": "n",
    "NG": "ng", "P": "p", "R": "r", "S": "s", "SH": "sh", "T": "t",
    "TH": "th", "V": "v", "W": "w", "Y": "y", "Z": "z", "ZH": "zh",
}


def strip_stress(phone: str) -> str:
    return phone[:-1] if phone[-1].isdigit() else phone


def get_stress(phone: str) -> int:
    return int(phone[-1]) if phone[-1].isdigit() else -1


def is_vowel(phone: str) -> bool:
    return strip_stress(phone) in VOWELS


def syllabify_arpabet(phones: list[str]) -> list[tuple[list[str], int]]:
    """
    Syllabify a sequence of ARPAbet phonemes using the Maximal Onset Principle.
    Returns list of (syllable_phones, stress_level) where stress_level is 0, 1, or 2.
    """
    vowel_indices = [i for i, p in enumerate(phones) if is_vowel(p)]
    if not vowel_indices:
        return [(phones, 0)]

    syllables: list[tuple[list[str], int]] = []
    start = 0

    for idx_pos, v_idx in enumerate(vowel_indices):
        stress = max(0, get_stress(phones[v_idx]))
        if idx_pos == len(vowel_indices) - 1:
            syllables.append((phones[start:], stress))
        else:
            next_v = vowel_indices[idx_pos + 1]
            inter = phones[v_idx + 1:next_v]
            # Find largest valid onset for the next syllable
            split_offset = len(inter)  # default: all consonants in coda
            if len(inter) >= 3 and tuple(inter[-3:]) in VALID_ONSETS_3:
                split_offset = len(inter) - 3
            elif len(inter) >= 2 and tuple(inter[-2:]) in VALID_ONSETS_2:
                split_offset = len(inter) - 2
            elif len(inter) >= 1 and inter[-1] != "NG":
                split_offset = len(inter) - 1

            # Special English rule: lax stressed vowels (AE, EH, IH, UH, AH1)
            # prefer taking a following single consonant if another vowel follows
            # (keeps respellings like ih-FEM-er-uhl, yoo-BIK-wi-tuhs, ser-uhn-DIP-i-tee super natural!)
            base_v = strip_stress(phones[v_idx])
            if (
                stress in (1, 2)
                and base_v in {"AE", "EH", "IH", "UH", "AH"}
                and len(inter) == 1
                and split_offset == 0
                and inter[0] not in {"HH", "W", "Y"}
            ):
                split_offset = 1

            end = v_idx + 1 + split_offset
            syllables.append((phones[start:end], stress))
            start = end

    return syllables


def respell_syllable(syl_phones: list[str], stress: int, is_only_syllable: bool) -> str:
    """Convert one syllabified ARPAbet syllable into Dictionary.com-style phonetic respelling."""
    out: list[str] = []
    n = len(syl_phones)
    i = 0
    while i < n:
        p = syl_phones[i]
        base = strip_stress(p)
        st = get_stress(p)

        # Special cluster: Y + UW -> yoo
        if base == "Y" and i + 1 < n and strip_stress(syl_phones[i + 1]) == "UW":
            out.append("yoo")
            i += 2
            continue

        # Special cluster: K + W -> kw
        if base == "K" and i + 1 < n and strip_stress(syl_phones[i + 1]) == "W":
            out.append("kw")
            i += 2
            continue

        if base in VOWELS:
            has_coda = i < n - 1
            if base == "AA":
                out.append("ah")
            elif base == "AE":
                out.append("a")
            elif base == "AH":
                out.append("uh")
            elif base == "AO":
                out.append("aw")
            elif base == "AW":
                out.append("ow")
            elif base == "AY":
                out.append("ahy" if has_coda or not is_only_syllable else "eye")
            elif base == "EH":
                out.append("e" if has_coda else "eh")
            elif base == "ER":
                out.append("er")
            elif base == "EY":
                out.append("ay")
            elif base == "IH":
                out.append("i" if has_coda else "ih")
            elif base == "IY":
                out.append("ee")
            elif base == "OW":
                out.append("oh")
            elif base == "OY":
                out.append("oi")
            elif base == "UH":
                out.append("oo")
            elif base == "UW":
                out.append("oo")
        else:
            out.append(CONSONANT_RESPELL.get(base, base.lower()))
        i += 1

    text = "".join(out)
    # In Dictionary.com style, primary stressed syllable is UPPERCASE when multi-syllabic
    if stress == 1 and not is_only_syllable:
        return text.upper()
    return text


def arpabet_to_phonetic_and_ipa(phones: list[str]) -> tuple[str, str]:
    syllables = syllabify_arpabet(phones)
    is_only = len(syllables) == 1

    respell_parts: list[str] = []
    ipa_parts: list[str] = []

    for idx, (syl_phones, stress) in enumerate(syllables):
        respell_parts.append(respell_syllable(syl_phones, stress, is_only))

        ipa_syl = []
        for p in syl_phones:
            if p in ARPABET_TO_IPA:
                ipa_syl.append(ARPABET_TO_IPA[p])
            else:
                ipa_syl.append(ARPABET_TO_IPA.get(strip_stress(p), ""))
        ipa_str = "".join(ipa_syl)
        if stress == 1 and not is_only:
            ipa_str = "ˈ" + ipa_str
        elif stress == 2 and not is_only:
            ipa_str = "ˌ" + ipa_str
        elif idx > 0:
            ipa_str = "." + ipa_str
        ipa_parts.append(ipa_str)

    phonetic = "-".join(respell_parts)
    ipa = "/" + "".join(ipa_parts) + "/"
    return phonetic, ipa


def download_file(url: str, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size > 0:
        print(f"Using cached {dest.name}")
        return
    print(f"Downloading {url} ...")
    dest.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "DictionaryAppBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp, open(dest, "wb") as f:
        shutil.copyfileobj(resp, f)
    print(f"Saved {dest} ({dest.stat().st_size / 1024 / 1024:.2f} MB)")


def load_cmudict(path: Path) -> dict[str, tuple[str, str]]:
    """Load CMUdict and map lowercase word -> (phonetic_respelling, ipa)."""
    pron_map: dict[str, tuple[str, str]] = {}
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith(";;;"):
                continue
            # Remove inline comments (# ...)
            if "#" in line:
                line = line.split("#", 1)[0].strip()
            parts = line.split()
            if len(parts) < 2:
                continue
            raw_word = parts[0]
            # Skip alternate pronunciations like word(2)
            if "(" in raw_word:
                continue
            word_lower = raw_word.lower()
            phones = parts[1:]
            phonetic, ipa = arpabet_to_phonetic_and_ipa(phones)
            pron_map[word_lower] = (phonetic, ipa)
    print(f"Loaded {len(pron_map):,} pronunciations from CMUdict")
    return pron_map


def lookup_pronunciation(word: str, pron_map: dict[str, tuple[str, str]]) -> tuple[str | None, str | None]:
    w = word.lower().strip()
    if w in pron_map:
        return pron_map[w]

    # Try stripping possessive or simple punctuation
    clean = w.replace("'", "")
    if clean in pron_map:
        return pron_map[clean]

    # Multi-word or hyphenated phrase: compose if all tokens are found
    tokens = re.split(r"([\s\-]+)", w)
    if len(tokens) > 1:
        ph_out = []
        ipa_out = []
        ok = True
        for tok in tokens:
            if not tok:
                continue
            if re.fullmatch(r"[\s\-]+", tok):
                ph_out.append(" " if " " in tok else "-")
                ipa_out.append(" ")
            elif tok in pron_map:
                ph, ip = pron_map[tok]
                ph_out.append(ph)
                ipa_out.append(ip.strip("/"))
            else:
                ok = False
                break
        if ok and ph_out:
            return "".join(ph_out), "/" + "".join(ipa_out) + "/"

    # Simple suffix fallback (e.g. -ness, -ly, -less, -ful, -ment, -ship, -like)
    suffix_prons = [
        ("ness", "nis", "nəs"),
        ("less", "lis", "ləs"),
        ("ment", "muhnt", "mənt"),
        ("ship", "ship", "ʃɪp"),
        ("like", "lahyk", "laɪk"),
        ("ful", "fuhl", "fəl"),
        ("ly", "lee", "li"),
        ("s", "s", "s"),
    ]
    for suf, suf_ph, suf_ipa in suffix_prons:
        if len(w) > len(suf) + 3 and w.endswith(suf):
            stem = w[:-len(suf)]
            if stem in pron_map:
                stem_ph, stem_ipa = pron_map[stem]
                if suf == "s":
                    return stem_ph + "s", stem_ipa[:-1] + "s/"
                return f"{stem_ph}-{suf_ph}", f"{stem_ipa[:-1]}.{suf_ipa}/"

    return None, None


def parse_gloss(gloss: str) -> tuple[str, list[str]]:
    """Split WordNet gloss into (definition, [examples])."""
    gloss = gloss.strip()
    # WordNet separates definition and quoted examples with "; "
    # Quoted examples are wrapped in double quotes "..."
    examples: list[str] = []
    # Find first quoted example segment
    parts = gloss.split(";")
    def_parts: list[str] = []
    in_examples = False
    for part in parts:
        p = part.strip()
        if not p:
            continue
        if p.startswith('"') or in_examples:
            in_examples = True
            ex = p.strip().strip('"').strip()
            if ex:
                examples.append(ex)
        else:
            def_parts.append(p)

    definition = "; ".join(def_parts).strip()
    if not definition:
        definition = gloss
    # Capitalize first character for clean display
    if definition and definition[0].islower():
        definition = definition[0].upper() + definition[1:]
    return definition, examples


def parse_wordnet(wn_dir: Path):
    """
    Parse Princeton WordNet 3.1 data.* and index.sense files.
    Returns:
      synsets: dict[(pos_code, offset)] -> {
          'pos': full pos name,
          'lemmas': [word1, word2, ...],
          'definition': str,
          'examples': [str, ...],
          'pointers': [(symbol, target_pos, target_offset, src_idx, dst_idx), ...]
      }
      word_freq: dict[word_lower] -> int
    """
    pos_files = {
        "n": ("data.noun", "noun"),
        "v": ("data.verb", "verb"),
        "a": ("data.adj", "adjective"),
        "r": ("data.adv", "adverb"),
    }

    synsets = {}
    for pos_code, (fname, pos_name) in pos_files.items():
        fpath = wn_dir / fname
        with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
            for line in f:
                if line.startswith("  ") or not line.strip():
                    continue
                if "|" not in line:
                    continue
                meta, gloss = line.split("|", 1)
                tokens = meta.strip().split()
                if len(tokens) < 6:
                    continue
                offset = tokens[0]
                ss_type = tokens[2]  # n, v, a, s (satellite adj), r
                actual_pos = "a" if ss_type == "s" else ss_type
                w_cnt = int(tokens[3], 16)
                lemmas = []
                idx = 4
                for _ in range(w_cnt):
                    raw_lemma = tokens[idx]
                    # Remove syntactic markers on adjectives like (a), (p), (ip)
                    raw_lemma = re.sub(r"\([a-z]+\)$", "", raw_lemma)
                    lemmas.append(raw_lemma.replace("_", " "))
                    idx += 2  # skip lex_id
                p_cnt = int(tokens[idx])
                idx += 1
                pointers = []
                for _ in range(p_cnt):
                    sym = tokens[idx]
                    t_off = tokens[idx + 1]
                    t_pos = "a" if tokens[idx + 2] == "s" else tokens[idx + 2]
                    src_dst = tokens[idx + 3]
                    src_i = int(src_dst[:2], 16)
                    dst_i = int(src_dst[2:], 16)
                    pointers.append((sym, t_pos, t_off, src_i, dst_i))
                    idx += 4

                definition, examples = parse_gloss(gloss)
                synsets[(actual_pos, offset)] = {
                    "pos": pos_name,
                    "lemmas": lemmas,
                    "definition": definition,
                    "examples": examples,
                    "pointers": pointers,
                }

    # Load frequency counts from index.sense (word%... synset_offset sense_num tag_cnt)
    word_freq: dict[str, int] = defaultdict(int)
    sense_order_map: dict[tuple[str, str, str], tuple[int, int]] = {}
    sense_path = wn_dir / "index.sense"
    if sense_path.exists():
        ss_type_to_pos = {"1": "n", "2": "v", "3": "a", "4": "r", "5": "a"}
        with open(sense_path, "r", encoding="utf-8", errors="ignore") as f:
            for line in f:
                parts = line.strip().split()
                if len(parts) < 4:
                    continue
                sense_key, offset, sense_num, tag_cnt = parts[0], parts[1], int(parts[2]), int(parts[3])
                if "%" not in sense_key:
                    continue
                lemma, rest = sense_key.split("%", 1)
                ss_type = rest.split(":", 1)[0]
                pos_code = ss_type_to_pos.get(ss_type, "n")
                w_display = lemma.replace("_", " ").lower()
                word_freq[w_display] += max(1, tag_cnt)
                sense_order_map[(w_display, pos_code, offset)] = (tag_cnt, sense_num)

    print(f"Loaded {len(synsets):,} WordNet synsets and {len(word_freq):,} sense frequency entries")
    return synsets, word_freq, sense_order_map


def build_database():
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    ASSETS_DIR.mkdir(parents=True, exist_ok=True)

    wn_tar = CACHE_DIR / "wn3.1.dict.tar.gz"
    cmu_file = CACHE_DIR / "cmudict.dict"
    download_file(WORDNET_URL, wn_tar)
    download_file(CMUDICT_URL, cmu_file)

    wn_extract_dir = CACHE_DIR / "wn3.1"
    if not (wn_extract_dir / "dict" / "data.noun").exists():
        print("Extracting WordNet 3.1...")
        wn_extract_dir.mkdir(parents=True, exist_ok=True)
        with tarfile.open(wn_tar, "r:gz") as tar:
            tar.extractall(wn_extract_dir)
    wn_dir = wn_extract_dir / "dict"

    pron_map = load_cmudict(cmu_file)
    # Supplement notable literary words absent from CMUdict 0.7b
    extra_prons = {
        "mellifluous": ("muh-LIF-loo-uhs", "/məˈlɪf.lu.əs/"),
        "labyrinthine": ("lab-uh-RIN-thin", "/ˌlæb.əˈrɪn.θɪn/"),
        "verisimilitude": ("ver-uh-si-MIL-i-tood", "/ˌvɛr.ɪ.sɪˈmɪl.ɪ.tuːd/"),
        "halcyon": ("HAL-see-uhn", "/ˈhæl.si.ən/"),
        "quixotic": ("kwik-SOT-ik", "/kwɪkˈsɒt.ɪk/"),
        "resplendent": ("ri-SPLEN-duhnt", "/rɪˈsplɛn.dənt/"),
        "perspicacious": ("per-spi-KAY-shuhs", "/ˌpɜːr.spɪˈkeɪ.ʃəs/"),
        "pulchritude": ("PUHL-kri-tood", "/ˈpʌl.krɪ.tuːd/"),
        "sybarite": ("SIB-uh-rahyt", "/ˈsɪb.ə.raɪt/"),
        "palimpsest": ("PAL-imp-sest", "/ˈpæl.ɪmp.sɛst/"),
        "shibboleth": ("SHIB-uh-leth", "/ˈʃɪb.ə.lɛθ/"),
        "lachrymose": ("LAK-ruh-mohs", "/ˈlæk.rə.moʊs/"),
        "pusillanimous": ("pyoo-suh-LAN-uh-muhs", "/ˌpjuː.səˈlæn.ə.məs/"),
        "scintillating": ("SIN-tl-ay-ting", "/ˈsɪn.tɪ.leɪ.tɪŋ/"),
        "obstreperous": ("uhb-STREP-er-uhs", "/əbˈstrɛp.ər.əs/"),
        "grandiloquent": ("gran-DIL-uh-kwuhnt", "/ɡrænˈdɪl.ə.kwənt/"),
        "effervescent": ("ef-er-VES-uhnt", "/ˌɛf.ərˈvɛs.ənt/"),
        "ineffable": ("in-EF-uh-buhl", "/ɪnˈɛf.ə.bəl/"),
        "apocryphal": ("uh-POK-ruh-fuhl", "/əˈpɒk.rə.fəl/"),
        "diaphanous": ("dahy-AF-uh-nuhs", "/daɪˈæf.ə.nəs/"),
        "esoteric": ("es-uh-TER-ik", "/ˌɛs.əˈtɛr.ɪk/"),
        "evanescent": ("ev-uh-NES-uhnt", "/ˌɛv.əˈnɛs.ənt/"),
        "fastidious": ("fa-STID-ee-uhs", "/fæˈstɪd.i.əs/"),
        "garrulous": ("GAR-uh-luhs", "/ˈɡær.ə.ləs/"),
        "harbinger": ("HAHR-bin-jer", "/ˈhɑːr.bɪn.dʒər/"),
        "insouciant": ("in-SOO-see-uhnt", "/ɪnˈsuː.si.ənt/"),
        "loquacious": ("loh-KWAY-shuhs", "/loʊˈkweɪ.ʃəs/"),
        "lugubrious": ("loo-GOO-bree-uhs", "/luːˈɡuː.bri.əs/"),
        "meretricious": ("mer-i-TRISH-uhs", "/ˌmɛr.ɪˈtrɪʃ.əs/"),
        "munificent": ("myoo-NIF-uh-suhnt", "/mjuːˈnɪf.ə.sənt/"),
        "nefarious": ("ni-FAIR-ee-uhs", "/nɪˈfɛər.i.əs/"),
        "obsequious": ("uhb-SEE-kwee-uhs", "/əbˈsiː.kwi.əs/"),
        "pellucid": ("puh-LOO-sid", "/pəˈluː.sɪd/"),
        "perfidious": ("per-FID-ee-uhs", "/pərˈfɪd.i.əs/"),
        "peripatetic": ("per-uh-puh-TET-ik", "/ˌpɛr.ə.pəˈtɛt.ɪk/"),
        "redolent": ("RED-l-uhnt", "/ˈrɛd.ə.lənt/"),
        "sagacious": ("suh-GAY-shuhs", "/səˈɡeɪ.ʃəs/"),
        "salubrious": ("suh-LOO-bree-uhs", "/səˈluː.bri.əs/"),
        "soporific": ("sop-uh-RIF-ik", "/ˌsɒp.əˈrɪf.ɪk/"),
        "stentorian": ("sten-TAWR-ee-uhn", "/stɛnˈtɔːr.i.ən/"),
        "surreptitious": ("sur-uhp-TISH-uhs", "/ˌsɜːr.əpˈtɪʃ.əs/"),
        "taciturn": ("TAS-i-tern", "/ˈtæs.ɪ.tɜːrn/"),
        "ubiquitous": ("yoo-BIK-wi-tuhs", "/juːˈbɪk.wɪ.təs/"),
        "unctuous": ("UHNGK-choo-uhs", "/ˈʌŋk.tʃu.əs/"),
        "vicissitude": ("vi-SIS-i-tood", "/vɪˈsɪs.ɪ.tuːd/"),
        "vituperate": ("vahy-TOO-puh-rayt", "/vaɪˈtuː.pə.reɪt/"),
        "zephyr": ("ZEF-er", "/ˈzɛf.ər/"),
    }
    for k, v in extra_prons.items():
        if k not in pron_map:
            pron_map[k] = v
    synsets, word_freq, sense_order_map = parse_wordnet(wn_dir)

    # Group synsets by lowercase word
    word_entries: dict[str, dict] = {}
    # Collect definitions and relations per word
    word_defs: dict[str, list[dict]] = defaultdict(list)
    word_rels: dict[str, set[tuple[str, str]]] = defaultdict(set)

    for (pos_code, offset), ss in synsets.items():
        lemmas = ss["lemmas"]
        for lemma_idx, lemma in enumerate(lemmas):
            w_lower = lemma.lower()
            if not w_lower or len(w_lower) > 64:
                continue

            # Keep best display capitalization (prefer lowercase if any lowercase lemma exists)
            if w_lower not in word_entries:
                word_entries[w_lower] = {"word": lemma}
            else:
                if word_entries[w_lower]["word"] != w_lower and lemma == w_lower:
                    word_entries[w_lower]["word"] = lemma

            # Sense-level synonyms (other lemmas in same synset)
            sense_syns = [l for l in lemmas if l.lower() != w_lower]
            sense_ants: list[str] = []

            for sym, t_pos, t_off, src_i, dst_i in ss["pointers"]:
                target = synsets.get((t_pos, t_off))
                if not target:
                    continue
                if sym == "!":  # Antonym
                    if src_i == 0 or src_i == lemma_idx + 1:
                        if dst_i > 0 and dst_i <= len(target["lemmas"]):
                            ant = target["lemmas"][dst_i - 1]
                            if ant.lower() != w_lower:
                                sense_ants.append(ant)
                                word_rels[w_lower].add((ant, "ant"))
                        else:
                            for ant in target["lemmas"][:2]:
                                if ant.lower() != w_lower:
                                    sense_ants.append(ant)
                                    word_rels[w_lower].add((ant, "ant"))
                elif sym == "&":  # Similar to (adjectives)
                    for sim in target["lemmas"][:3]:
                        if sim.lower() != w_lower:
                            word_rels[w_lower].add((sim, "sim"))
                elif sym == "+":  # Derivationally related form
                    if src_i == 0 or src_i == lemma_idx + 1:
                        if dst_i > 0 and dst_i <= len(target["lemmas"]):
                            der = target["lemmas"][dst_i - 1]
                            if der.lower() != w_lower:
                                word_rels[w_lower].add((der, "der"))

            for syn in sense_syns:
                word_rels[w_lower].add((syn, "syn"))

            tag_cnt, order = sense_order_map.get((w_lower, pos_code, offset), (0, 999))
            word_defs[w_lower].append({
                "pos": ss["pos"],
                "tag_cnt": tag_cnt,
                "order": order,
                "definition": ss["definition"],
                "examples": ss["examples"],
                "synonyms": sense_syns[:8],
                "antonyms": list(dict.fromkeys(sense_ants))[:6],
            })

    print(f"Aggregated {len(word_entries):,} unique headwords from WordNet")

    # Sort definitions for each word: highest corpus frequency (tag_cnt) first, then sense_order
    pos_priority = {"noun": 0, "verb": 1, "adjective": 2, "adverb": 3}
    for w_lower, defs in word_defs.items():
        defs.sort(key=lambda d: (-d["tag_cnt"], d["order"], pos_priority.get(d["pos"], 9)))

    # Select Word of the Day pool (curated seeds that exist in WordNet + have pronunciation)
    wotd_list: list[str] = []
    seen_wotd: set[str] = set()
    for seed in CURATED_WOTD_SEEDS:
        s = seed.lower()
        if s in word_entries and s not in seen_wotd:
            ph, _ = lookup_pronunciation(s, pron_map)
            if ph and word_defs[s]:
                wotd_list.append(s)
                seen_wotd.add(s)

    print(f"Selected {len(wotd_list)} curated Word of the Day entries")
    wotd_rank_map = {w: idx for idx, w in enumerate(wotd_list)}

    # Build SQLite database
    if OUTPUT_DB.exists():
        OUTPUT_DB.unlink()

    conn = sqlite3.connect(str(OUTPUT_DB))
    cur = conn.cursor()
    cur.executescript("""
        PRAGMA journal_mode = OFF;
        PRAGMA synchronous = OFF;
        PRAGMA temp_store = MEMORY;
        PRAGMA page_size = 4096;

        CREATE TABLE metadata (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );

        CREATE TABLE words (
            id INTEGER PRIMARY KEY,
            word TEXT NOT NULL,
            word_lower TEXT NOT NULL UNIQUE,
            phonetic TEXT,
            ipa TEXT,
            frequency INTEGER NOT NULL DEFAULT 0,
            wotd_rank INTEGER,
            primary_pos TEXT NOT NULL,
            short_def TEXT NOT NULL
        );

        CREATE TABLE definitions (
            id INTEGER PRIMARY KEY,
            word_id INTEGER NOT NULL,
            pos TEXT NOT NULL,
            sense_order INTEGER NOT NULL,
            definition TEXT NOT NULL,
            examples TEXT,
            synonyms TEXT,
            antonyms TEXT
        );

        CREATE TABLE word_relations (
            word_id INTEGER NOT NULL,
            related_word TEXT NOT NULL,
            relation_type TEXT NOT NULL,
            PRIMARY KEY (word_id, related_word, relation_type)
        );
    """)

    # Insert words sorted alphabetically for optimal B-tree locality
    sorted_words = sorted(word_entries.keys())
    word_id_map: dict[str, int] = {}
    pron_hits = 0

    word_rows = []
    def_rows = []
    rel_rows = []

    def_id = 1
    for wid, w_lower in enumerate(sorted_words, start=1):
        word_id_map[w_lower] = wid
        display_word = word_entries[w_lower]["word"]
        ph, ipa = lookup_pronunciation(display_word, pron_map)
        if ph:
            pron_hits += 1
        freq = word_freq.get(w_lower, 0)
        wotd_rank = wotd_rank_map.get(w_lower)
        defs = word_defs[w_lower]
        primary_pos = defs[0]["pos"]
        short_def = defs[0]["definition"]
        if len(short_def) > 180:
            short_def = short_def[:177].rstrip() + "..."

        word_rows.append((wid, display_word, w_lower, ph, ipa, freq, wotd_rank, primary_pos, short_def))

        for s_idx, d in enumerate(defs):
            ex_str = "\n".join(d["examples"]) if d["examples"] else None
            syn_str = ", ".join(d["synonyms"]) if d["synonyms"] else None
            ant_str = ", ".join(d["antonyms"]) if d["antonyms"] else None
            def_rows.append((def_id, wid, d["pos"], s_idx, d["definition"], ex_str, syn_str, ant_str))
            def_id += 1

        # Cap relations per type to keep thesaurus crisp and compact
        by_type: dict[str, list[str]] = defaultdict(list)
        for rel_word, rtype in word_rels.get(w_lower, set()):
            if rel_word.lower() in word_entries:
                by_type[rtype].append(rel_word)
        for rtype, rwords in by_type.items():
            # Prefer higher-frequency related words
            rwords.sort(key=lambda rw: (-word_freq.get(rw.lower(), 0), rw.lower()))
            limit = 20 if rtype in ("syn", "ant") else 12
            for rw in rwords[:limit]:
                rel_rows.append((wid, rw, rtype))

    cur.executemany(
        "INSERT INTO words (id, word, word_lower, phonetic, ipa, frequency, wotd_rank, primary_pos, short_def) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        word_rows,
    )
    cur.executemany(
        "INSERT INTO definitions (id, word_id, pos, sense_order, definition, examples, synonyms, antonyms) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        def_rows,
    )
    cur.executemany(
        "INSERT OR IGNORE INTO word_relations (word_id, related_word, relation_type) VALUES (?, ?, ?)",
        rel_rows,
    )

    cur.executemany(
        "INSERT INTO metadata (key, value) VALUES (?, ?)",
        [
            ("schema_version", "1"),
            ("word_count", str(len(word_rows))),
            ("definition_count", str(len(def_rows))),
            ("wotd_count", str(len(wotd_list))),
            ("source", "Princeton WordNet 3.1 + CMU Pronouncing Dictionary"),
        ],
    )

    print("Creating indexes...")
    cur.executescript("""
        CREATE INDEX idx_words_lower ON words(word_lower);
        CREATE INDEX idx_words_wotd ON words(wotd_rank) WHERE wotd_rank IS NOT NULL;
        CREATE INDEX idx_definitions_word ON definitions(word_id, sense_order);
        CREATE INDEX idx_relations_word ON word_relations(word_id, relation_type);
    """)

    conn.commit()
    cur.execute("VACUUM")
    conn.close()

    raw_mb = OUTPUT_DB.stat().st_size / 1024 / 1024
    print(f"Built {OUTPUT_DB} ({raw_mb:.2f} MB) — {len(word_rows):,} words, {len(def_rows):,} definitions, {pron_hits:,} pronunciations")

    # Compress to assets/dictionary.db.gz
    print(f"Compressing to {OUTPUT_GZ} ...")
    with open(OUTPUT_DB, "rb") as f_in, gzip.open(OUTPUT_GZ, "wb", compresslevel=9) as f_out:
        shutil.copyfileobj(f_in, f_out)
    gz_mb = OUTPUT_GZ.stat().st_size / 1024 / 1024
    print(f"Compressed asset ready: {OUTPUT_GZ} ({gz_mb:.2f} MB)")

    # Print sample check of pronunciations & definitions
    conn = sqlite3.connect(str(OUTPUT_DB))
    print("\nSample entries:")
    for sample in ["ephemeral", "serendipity", "ubiquitous", "eloquent", "mellifluous", "dictionary", "pronunciation", "perspicacious"]:
        row = conn.execute(
            "SELECT word, phonetic, ipa, primary_pos, short_def FROM words WHERE word_lower = ?",
            (sample,),
        ).fetchone()
        if row:
            print(f"  {row[0]} [{row[1]}] {row[2]} ({row[3]}): {row[4]}")
    conn.close()


if __name__ == "__main__":
    build_database()
