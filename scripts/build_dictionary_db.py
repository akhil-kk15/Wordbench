#!/usr/bin/env python3
"""
Builds the comprehensive all-words offline English dictionary SQLite database
(app/src/main/assets/dictionary.db.bin) by merging:
  1. Open English WordNet 2024 (modern English lexicon, definitions, examples,
     synonyms, antonyms, derived forms, and irregular word forms)
  2. Princeton WordNet 3.1 (corpus frequency rankings + irregular morphology *.exc)
  3. GNU GCIDE 0.54 (complete unabridged English coverage: all prepositions,
     pronouns, conjunctions, interjections, articles, literary, scientific,
     and classic headwords missing from WordNet)
  4. CMU Pronouncing Dictionary (Dictionary.com-style phonetic respelling + IPA)

Output:
  app/src/main/assets/dictionary.db.bin (gzip-compressed SQLite DB)
"""

import gzip
import html
import re
import shutil
import sqlite3
import sys
import tarfile
import urllib.request
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from modern_lexicon import MODERN_LEXICON

PROJECT_ROOT = Path(__file__).resolve().parent.parent
CACHE_DIR = PROJECT_ROOT / "scripts" / ".cache"
ASSETS_DIR = PROJECT_ROOT / "app" / "src" / "main" / "assets"
OUTPUT_DB = CACHE_DIR / "dictionary.db"
OUTPUT_GZ = ASSETS_DIR / "dictionary.db.bin"

OEWN_URL = "https://en-word.net/static/english-wordnet-2024.xml.gz"
WORDNET_URL = "https://wordnetcode.princeton.edu/wn3.1.dict.tar.gz"
GCIDE_URL = "https://ftp.gnu.org/gnu/gcide/gcide-0.54.tar.xz"
CMUDICT_URL = "https://raw.githubusercontent.com/cmusphinx/cmudict/master/cmudict.dict"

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

VOWELS = {
    "AA", "AE", "AH", "AO", "AW", "AY",
    "EH", "ER", "EY", "IH", "IY", "OW", "OY", "UH", "UW"
}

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

EXTRA_PRONS = {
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
    "smartphone": ("SMAHRT-fohn", "/ˈsmɑːrt.foʊn/"),
    "podcast": ("POD-kast", "/ˈpɒd.kæst/"),
    "emoji": ("ih-MOH-jee", "/ɪˈmoʊ.dʒiː/"),
    "cryptocurrency": ("krip-toh-KER-uhn-see", "/ˌkrɪp.toʊˈkɜːr.ən.siː/"),
    "selfie": ("SEL-fee", "/ˈsɛl.fiː/"),
    "meme": ("meem", "/miːm/"),
    "wifi": ("WAHY-fahy", "/ˈwaɪ.faɪ/"),
}


def strip_stress(phone: str) -> str:
    return phone[:-1] if phone[-1].isdigit() else phone


def get_stress(phone: str) -> int:
    return int(phone[-1]) if phone[-1].isdigit() else -1


def is_vowel(phone: str) -> bool:
    return strip_stress(phone) in VOWELS


def syllabify_arpabet(phones: list[str]) -> list[tuple[list[str], int]]:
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
            split_offset = len(inter)
            if len(inter) >= 3 and tuple(inter[-3:]) in VALID_ONSETS_3:
                split_offset = len(inter) - 3
            elif len(inter) >= 2 and tuple(inter[-2:]) in VALID_ONSETS_2:
                split_offset = len(inter) - 2
            elif len(inter) >= 1 and inter[-1] != "NG":
                split_offset = len(inter) - 1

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
    out: list[str] = []
    n = len(syl_phones)
    i = 0
    while i < n:
        p = syl_phones[i]
        base = strip_stress(p)
        if base == "Y" and i + 1 < n and strip_stress(syl_phones[i + 1]) == "UW":
            out.append("yoo")
            i += 2
            continue
        if base == "K" and i + 1 < n and strip_stress(syl_phones[i + 1]) == "W":
            out.append("kw")
            i += 2
            continue
        if base in VOWELS:
            has_coda = i < n - 1
            if base == "AA": out.append("ah")
            elif base == "AE": out.append("a")
            elif base == "AH": out.append("uh")
            elif base == "AO": out.append("aw")
            elif base == "AW": out.append("ow")
            elif base == "AY": out.append("ahy" if has_coda or not is_only_syllable else "eye")
            elif base == "EH": out.append("e" if has_coda else "eh")
            elif base == "ER": out.append("er")
            elif base == "EY": out.append("ay")
            elif base == "IH": out.append("i" if has_coda else "ih")
            elif base == "IY": out.append("ee")
            elif base == "OW": out.append("oh")
            elif base == "OY": out.append("oi")
            elif base == "UH": out.append("oo")
            elif base == "UW": out.append("oo")
        else:
            out.append(CONSONANT_RESPELL.get(base, base.lower()))
        i += 1
    text = "".join(out)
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

    return "-".join(respell_parts), "/" + "".join(ipa_parts) + "/"


def download_file(url: str, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size > 0:
        print(f"Using cached {dest.name}")
        return
    print(f"Downloading {url} ...")
    dest.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "WordbenchBuilder/2.0"})
    with urllib.request.urlopen(req, timeout=120) as resp, open(dest, "wb") as f:
        shutil.copyfileobj(resp, f)
    print(f"Saved {dest} ({dest.stat().st_size / 1024 / 1024:.2f} MB)")


def load_cmudict(path: Path) -> dict[str, tuple[str, str]]:
    pron_map: dict[str, tuple[str, str]] = {}
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith(";;;"):
                continue
            if "#" in line:
                line = line.split("#", 1)[0].strip()
            parts = line.split()
            if len(parts) < 2:
                continue
            raw_word = parts[0]
            if "(" in raw_word:
                continue
            word_lower = raw_word.lower()
            pron_map[word_lower] = arpabet_to_phonetic_and_ipa(parts[1:])
    for k, v in EXTRA_PRONS.items():
        if k not in pron_map:
            pron_map[k] = v
    print(f"Loaded {len(pron_map):,} pronunciations from CMUdict + supplements")
    return pron_map


def lookup_pronunciation(
    word: str,
    pron_map: dict[str, tuple[str, str]],
    oewn_ipa: dict[str, str],
) -> tuple[str | None, str | None]:
    w = word.lower().strip()
    if w in pron_map:
        return pron_map[w]

    clean = w.replace("'", "")
    if clean in pron_map:
        return pron_map[clean]

    # Multi-word or hyphenated phrase composition
    tokens = re.split(r"([\s\-]+)", w)
    if len(tokens) > 1:
        ph_out, ipa_out = [], []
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

    # Common prefix + stem decomposition (un-, re-, non-, pre-, dis-, mis-, over-, under-, out-, sub-, anti-, semi-)
    prefix_prons = [
        ("un", "uhn", "ʌn"),
        ("re", "ree", "riː"),
        ("non", "non", "nɒn"),
        ("pre", "pree", "priː"),
        ("dis", "dis", "dɪs"),
        ("mis", "mis", "mɪs"),
        ("sub", "suhb", "sʌb"),
        ("over", "oh-ver", "oʊvər"),
        ("under", "uhn-der", "ʌndər"),
        ("anti", "an-tee", "ænti"),
        ("semi", "sem-ee", "sɛmi"),
    ]
    for pre, pre_ph, pre_ipa in prefix_prons:
        if len(w) > len(pre) + 3 and w.startswith(pre):
            stem = w[len(pre):]
            if stem in pron_map:
                s_ph, s_ipa = pron_map[stem]
                return f"{pre_ph}-{s_ph}", f"/{pre_ipa}.{s_ipa.strip('/')}/"

    # Common suffix decomposition
    suffix_prons = [
        ("ness", "nis", "nəs"),
        ("less", "lis", "ləs"),
        ("ment", "muhnt", "mənt"),
        ("ship", "ship", "ʃɪp"),
        ("like", "lahyk", "laɪk"),
        ("ful", "fuhl", "fəl"),
        ("able", "uh-buhl", "əbəl"),
        ("ible", "uh-buhl", "əbəl"),
        ("ing", "ing", "ɪŋ"),
        ("ism", "iz-uhm", "ɪzəm"),
        ("ist", "ist", "ɪst"),
        ("ize", "ahyz", "aɪz"),
        ("ise", "ahyz", "aɪz"),
        ("ly", "lee", "li"),
        ("ed", "d", "d"),
        ("er", "er", "ər"),
        ("es", "iz", "ɪz"),
        ("s", "s", "s"),
    ]
    for suf, suf_ph, suf_ipa in suffix_prons:
        if len(w) > len(suf) + 3 and w.endswith(suf):
            stem = w[:-len(suf)]
            if stem in pron_map:
                s_ph, s_ipa = pron_map[stem]
                if suf in ("s", "ed"):
                    return s_ph + suf_ph, f"/{s_ipa.strip('/')}{suf_ipa}/"
                return f"{s_ph}-{suf_ph}", f"/{s_ipa.strip('/')}.{suf_ipa}/"

    if w in oewn_ipa:
        return None, oewn_ipa[w]

    return None, None


def load_wordnet31_freq_and_exc(wn_dir: Path):
    """Load corpus frequency counts, sense order, and irregular inflection exceptions from WN 3.1."""
    word_freq: dict[str, int] = defaultdict(int)
    sense_path = wn_dir / "index.sense"
    if sense_path.exists():
        with open(sense_path, "r", encoding="utf-8", errors="ignore") as f:
            for line in f:
                parts = line.strip().split()
                if len(parts) < 4:
                    continue
                sense_key, tag_cnt = parts[0], int(parts[3])
                if "%" not in sense_key:
                    continue
                lemma = sense_key.split("%", 1)[0].replace("_", " ").lower()
                word_freq[lemma] += max(1, tag_cnt)

    inflections: dict[str, str] = {}
    for exc_name in ("noun.exc", "verb.exc", "adj.exc", "adv.exc"):
        p = wn_dir / exc_name
        if not p.exists():
            continue
        with open(p, "r", encoding="utf-8", errors="ignore") as f:
            for line in f:
                parts = line.strip().split()
                if len(parts) >= 2:
                    form = parts[0].replace("_", " ").lower()
                    lemma = parts[1].replace("_", " ").lower()
                    if form != lemma:
                        inflections.setdefault(form, lemma)

    print(f"Loaded {len(word_freq):,} WN 3.1 frequencies and {len(inflections):,} irregular inflections")
    return word_freq, inflections


def parse_oewn_2024(xml_gz_path: Path):
    """Stream-parse Open English WordNet 2024 LMF XML."""
    print("Parsing Open English WordNet 2024 XML...")
    pos_map = {"n": "noun", "v": "verb", "a": "adjective", "s": "adjective", "r": "adverb"}

    # Store entries & synsets cleanly
    entry_lemma: dict[str, tuple[str, str]] = {}  # entry_id -> (writtenForm, pos_name)
    sense_to_entry: dict[str, str] = {}           # sense_id -> entry_id
    sense_to_synset: dict[str, str] = {}          # sense_id -> synset_id
    entry_senses: dict[str, list[str]] = defaultdict(list)  # entry_id -> [sense_ids in order]
    sense_rels: list[tuple[str, str, str]] = []   # (src_sense_id, rel_type, dst_sense_id)
    oewn_forms: dict[str, str] = {}               # inflected_lower -> lemma_lower
    oewn_ipa: dict[str, str] = {}                 # word_lower -> /ipa/

    synsets: dict[str, dict] = {}                 # synset_id -> {pos, definition, examples, members, similar}

    with gzip.open(xml_gz_path, "rb") as f:
        context = ET.iterparse(f, events=("end",))
        for _, elem in context:
            tag = elem.tag
            if tag == "LexicalEntry":
                eid = elem.attrib.get("id", "")
                lemma_el = elem.find("Lemma")
                if lemma_el is not None:
                    wform = lemma_el.attrib.get("writtenForm", "").strip()
                    pcode = lemma_el.attrib.get("partOfSpeech", "n")
                    pname = pos_map.get(pcode, "noun")
                    entry_lemma[eid] = (wform, pname)
                    wlower = wform.lower()

                    for pron_el in lemma_el.findall("Pronunciation"):
                        if pron_el.text and wlower not in oewn_ipa:
                            ipa_txt = pron_el.text.strip()
                            if ipa_txt and not ipa_txt.startswith("/"):
                                ipa_txt = f"/{ipa_txt}/"
                            oewn_ipa[wlower] = ipa_txt

                    for form_el in elem.findall("Form"):
                        f_written = form_el.attrib.get("writtenForm", "").strip().lower()
                        if f_written and f_written != wlower:
                            oewn_forms.setdefault(f_written, wlower)

                    for s_el in elem.findall("Sense"):
                        sid = s_el.attrib.get("id", "")
                        ssid = s_el.attrib.get("synset", "")
                        if sid and ssid:
                            sense_to_entry[sid] = eid
                            sense_to_synset[sid] = ssid
                            entry_senses[eid].append(sid)
                            for sr in s_el.findall("SenseRelation"):
                                rtype = sr.attrib.get("relType", "")
                                target = sr.attrib.get("target", "")
                                if rtype in ("antonym", "derivation", "similar") and target:
                                    sense_rels.append((sid, rtype, target))
                elem.clear()

            elif tag == "Synset":
                ssid = elem.attrib.get("id", "")
                pcode = elem.attrib.get("partOfSpeech", "n")
                pname = pos_map.get(pcode, "noun")
                members = elem.attrib.get("members", "").split()
                def_el = elem.find("Definition")
                definition = (def_el.text or "").strip() if def_el is not None else ""
                if definition and definition[0].islower():
                    definition = definition[0].upper() + definition[1:]
                examples = [
                    (ex.text or "").strip()
                    for ex in elem.findall("Example")
                    if ex.text and ex.text.strip()
                ]
                similar_targets = [
                    sr.attrib.get("target", "")
                    for sr in elem.findall("SynsetRelation")
                    if sr.attrib.get("relType") == "similar" and sr.attrib.get("target")
                ]
                synsets[ssid] = {
                    "pos": pname,
                    "definition": definition,
                    "examples": examples[:3],
                    "members": members,
                    "similar": similar_targets,
                }
                elem.clear()

    print(f"Parsed OEWN 2024: {len(entry_lemma):,} lexical entries, {len(synsets):,} synsets, {len(oewn_forms):,} forms")
    return entry_lemma, sense_to_entry, sense_to_synset, entry_senses, sense_rels, oewn_forms, oewn_ipa, synsets


# GCIDE SGML entity & tag cleaner
GCIDE_ENTITY_MAP = {
    "&mdash;": " — ", "&ndash;": "–", "&rsquo;": "'", "&lsquo;": "'",
    "&rdquo;": '"', "&ldquo;": '"', "&amp;": "&", "&lt;": "<", "&gt;": ">",
    "&eacute;": "é", "&egrave;": "è", "&ecirc;": "ê", "&euml;": "ë",
    "&aacute;": "á", "&agrave;": "à", "&acirc;": "â", "&auml;": "ä", "&aring;": "å",
    "&iacute;": "í", "&igrave;": "ì", "&icirc;": "î", "&iuml;": "ï",
    "&oacute;": "ó", "&ograve;": "ò", "&ocirc;": "ô", "&ouml;": "ö",
    "&uacute;": "ú", "&ugrave;": "ù", "&ucirc;": "û", "&uuml;": "ü",
    "&ntilde;": "ñ", "&ccedil;": "ç", "&aelig;": "æ", "&oelig;": "œ",
    "&deg;": "°", "&times;": "×", "&divide;": "÷", "&plusmn;": "±",
    "&frac12;": "½", "&frac14;": "¼", "&frac34;": "¾", "&sect;": "§",
    "&para;": "¶", "&copy;": "©", "&reg;": "®", "&middot;": "·",
    "&hellip;": "...", "&nbsp;": " ",
}
RE_GCIDE_ENTITY = re.compile(r"&[a-zA-Z0-9#]+;")
RE_GCIDE_TAG = re.compile(r"<[^>]+>")
RE_WHITESPACE = re.compile(r"\s+")

CLOSED_CLASS_POS = {"preposition", "conjunction", "pronoun", "interjection", "article", "determiner", "auxiliary"}


def clean_gcide_text(raw: str) -> str:
    s = raw
    # Remove <source>...</source> and <ety>...</ety> blocks if present inside def
    s = re.sub(r"<source>.*?</source>", "", s, flags=re.S)
    s = RE_GCIDE_TAG.sub("", s)
    def repl_ent(m: re.Match) -> str:
        tok = m.group(0)
        if tok in GCIDE_ENTITY_MAP:
            return GCIDE_ENTITY_MAP[tok]
        unesc = html.unescape(tok)
        if unesc != tok:
            return unesc
        return ""
    s = RE_GCIDE_ENTITY.sub(repl_ent, s)
    s = RE_WHITESPACE.sub(" ", s).strip()
    # Strip trailing dangling punctuation artifacts like "[Obs.]" or leading "--"
    s = s.lstrip(";-: ").strip()
    if s and s[0].islower():
        s = s[0].upper() + s[1:]
    return s


def normalize_gcide_pos(raw_pos: str) -> str:
    p = clean_gcide_text(raw_pos).lower().strip(".")
    if not p:
        return "noun"
    if "prep" in p:
        return "preposition"
    if "conj" in p:
        return "conjunction"
    if "pron" in p:
        return "pronoun"
    if "interj" in p:
        return "interjection"
    if "art" in p:
        return "article"
    if "adv" in p:
        return "adverb"
    if p.startswith("v") or "verb" in p or "imp" in p or "p. p" in p or "p. pr" in p:
        return "verb"
    if p.startswith("a") or "adj" in p:
        return "adjective"
    if "pref" in p:
        return "prefix"
    if "suf" in p:
        return "suffix"
    if p.startswith("n") or "noun" in p or "pl" in p:
        return "noun"
    return "noun"


def parse_gcide_054(tar_xz_path: Path):
    """
    Parse GNU GCIDE 0.54 (CIDE.A .. CIDE.Z) to recover all English words missing
    from WordNet (including pronouns, prepositions, conjunctions, interjections,
    articles, archaic/literary/scientific terms, and extra unabridged headwords).
    """
    print("Parsing GNU GCIDE 0.54 (CIDE.A - CIDE.Z)...")
    gcide_entries: dict[str, dict] = {}
    gcide_defs: dict[str, list[dict]] = defaultdict(list)
    gcide_syns: dict[str, list[str]] = defaultdict(list)

    re_para = re.compile(r"<p>(.*?)</p>", re.S)
    re_ent = re.compile(r"<ent>(.*?)</ent>", re.S)
    re_pos = re.compile(r"<pos>(.*?)</pos>", re.S)
    re_def = re.compile(r"<def>(.*?)</def>", re.S)
    re_q = re.compile(r"<q>(.*?)</q>", re.S)
    re_syn = re.compile(r"<syn>(.*?)</syn>", re.S)
    re_valid_word = re.compile(r"^[A-Za-z][A-Za-z0-9'\-\s]{0,58}$")

    with tarfile.open(tar_xz_path, "r:xz") as tf:
        cide_members = sorted(
            [m for m in tf.getmembers() if re.search(r"/CIDE\.[A-Z]$", m.name)],
            key=lambda m: m.name,
        )
        for member in cide_members:
            raw_bytes = tf.extractfile(member).read()
            text = raw_bytes.decode("latin-1", errors="ignore")
            current_word = None
            current_pos = "noun"

            for p_match in re_para.finditer(text):
                block = p_match.group(1)
                ent_m = re_ent.search(block)
                if ent_m:
                    raw_ent = clean_gcide_text(ent_m.group(1))
                    # Strip GCIDE syllable markers or trailing dots/asterisks
                    raw_ent = raw_ent.replace("*", "").replace("`", "").replace('"', "").strip(" .;,")
                    if raw_ent and re_valid_word.match(raw_ent):
                        current_word = raw_ent
                        pos_m = re_pos.search(block)
                        current_pos = normalize_gcide_pos(pos_m.group(1)) if pos_m else "noun"
                    else:
                        current_word = None
                        continue
                else:
                    pos_m = re_pos.search(block)
                    if pos_m:
                        current_pos = normalize_gcide_pos(pos_m.group(1))

                if not current_word:
                    continue

                w_lower = current_word.lower()
                # Skip overly obscure numeric/single punctuation junk
                if len(w_lower) == 1 and w_lower not in ("a", "i", "o"):
                    continue

                defs_found = re_def.findall(block)
                if not defs_found:
                    continue

                quotes = [clean_gcide_text(q) for q in re_q.findall(block)]
                quotes = [q for q in quotes if 8 <= len(q) <= 180][:1]

                syn_m = re_syn.search(block)
                if syn_m:
                    syn_txt = clean_gcide_text(syn_m.group(1))
                    syn_txt = re.sub(r"^Syn\.?\s*—?\s*", "", syn_txt, flags=re.I)
                    for tok in re.split(r"[,;]", syn_txt):
                        tok = tok.strip(" .")
                        if tok and re_valid_word.match(tok) and len(tok) <= 30 and tok.lower() != w_lower:
                            gcide_syns[w_lower].append(tok)

                if w_lower not in gcide_entries:
                    # Prefer lowercase display unless all-caps acronym or proper noun
                    disp = current_word.lower() if current_word.istitle() and len(current_word) > 1 else current_word
                    gcide_entries[w_lower] = {"word": disp}

                for raw_d in defs_found:
                    clean_d = clean_gcide_text(raw_d)
                    if len(clean_d) < 4:
                        continue
                    # Cap senses per GCIDE word to keep DB crisp and fast
                    if len(gcide_defs[w_lower]) < 5:
                        gcide_defs[w_lower].append({
                            "pos": current_pos,
                            "definition": clean_d,
                            "examples": quotes if not gcide_defs[w_lower] else [],
                        })

    print(f"Parsed GCIDE 0.54: {len(gcide_entries):,} headwords, {sum(len(v) for v in gcide_defs.values()):,} definitions")
    return gcide_entries, gcide_defs, gcide_syns


# Essential high-frequency closed-class grammar words with crystal-clear modern definitions
MODERN_FUNCTION_WORDS = {
    "the": ("article", "Used before a noun to refer to a specific or previously mentioned person, thing, or group.", ["The sun rose over the quiet hills."]),
    "a": ("article", "Used before a singular countable noun when referring to something for the first time or non-specifically.", ["She picked up a book from the shelf."]),
    "an": ("article", "Form of the indefinite article 'a' used before words starting with a vowel sound.", ["He waited for an hour."]),
    "and": ("conjunction", "Used to connect words, phrases, or clauses that are to be taken jointly.", ["Salt and pepper stood on the table."]),
    "or": ("conjunction", "Used to link alternatives or indicate a choice between possibilities.", ["Would you prefer tea or coffee?"]),
    "but": ("conjunction", "Used to introduce a phrase or clause contrasting with what has already been mentioned.", ["It was raining, but they walked anyway."]),
    "because": ("conjunction", "For the reason that; since.", ["We stayed inside because the storm was approaching."]),
    "although": ("conjunction", "In spite of the fact that; even though.", ["Although it was late, the library remained open."]),
    "whereas": ("conjunction", "In contrast or comparison with the fact that.", ["She prefers mornings, whereas he works best at night."]),
    "if": ("conjunction", "Introducing a conditional clause; on the condition or supposition that.", ["Call me if you need any help."]),
    "unless": ("conjunction", "Except if; used to introduce the case in which a statement is not true.", ["We will leave at noon unless it rains."]),
    "while": ("conjunction", "During the time that; at the same time as; whereas.", ["Read a chapter while you wait."]),
    "until": ("preposition", "Up to the point in time or the event mentioned.", ["Wait here until the rain stops."]),
    "between": ("preposition", "At, into, or across the space separating two objects, regions, or points.", ["The village lies between two rivers."]),
    "through": ("preposition", "Moving in one side and out of the other side of an opening, channel, or location.", ["Sunlight streamed through the window."]),
    "against": ("preposition", "In opposition to; in physical contact with and supported by.", ["Lean the ladder against the wall."]),
    "toward": ("preposition", "In the direction of; getting closer to achieving or reaching.", ["They walked steadily toward the harbor."]),
    "towards": ("preposition", "Variant of toward; in the direction of.", ["The trail winds towards the summit."]),
    "beneath": ("preposition", "Extending or directly underneath; at a lower level than.", ["Cool water flowed beneath the stone bridge."]),
    "among": ("preposition", "Surrounded by; in the company of; being a member or members of a larger set.", ["She felt at home among fellow readers."]),
    "during": ("preposition", "Throughout the course or duration of a period of time.", ["No phones are allowed during the performance."]),
    "without": ("preposition", "In the absence of; not having the use or benefit of.", ["He solved the puzzle without a hint."]),
    "within": ("preposition", "Inside the range, limits, or boundaries of something.", ["The package arrived within two days."]),
    "upon": ("preposition", "More formal term for 'on'; immediately after or as a consequence of.", ["Upon hearing the news, everyone cheered."]),
    "from": ("preposition", "Indicating the point in space or time at which a journey, process, or action starts.", ["A letter arrived from an old friend."]),
    "with": ("preposition", "Accompanied by; having or possessing; using as an instrument.", ["Write the note with a fountain pen."]),
    "into": ("preposition", "Expressing movement or action with the result that someone or something becomes enclosed or surrounded.", ["She stepped into the warm room."]),
    "onto": ("preposition", "Moving to a location on the surface of something.", ["The cat leaped onto the windowsill."]),
    "for": ("preposition", "Intended to belong to, benefit, or be used by; in support of; representing.", ["This dictionary was built for offline reading."]),
    "of": ("preposition", "Expressing the relationship between a part and a whole, origin, possession, or composition.", ["A cup of freshly brewed coffee."]),
    "to": ("preposition", "Expressing motion in the direction of a particular location, state, or recipient.", ["We drove to the coast at dawn."]),
    "in": ("preposition", "Expressing the situation of something that is enclosed or surrounded by something else.", ["The keys are in the top drawer."]),
    "on": ("preposition", "Physically in contact with and supported by a surface.", ["The notebook rests on the workbench."]),
    "at": ("preposition", "Expressing location or arrival in a particular place or position, or a specific time.", ["Meet me at the station at noon."]),
    "by": ("preposition", "Identifying the agent performing an action; near or beside; not later than.", ["A cottage stood by the lake."]),
    "they": ("pronoun", "Used to refer to two or more people or things previously mentioned, or to a person of unspecified gender.", ["They finished the project ahead of schedule."]),
    "them": ("pronoun", "Objective form of 'they'; used as the object of a verb or preposition.", ["Give them a warm welcome."]),
    "their": ("determiner", "Belonging to or associated with the people or things previously mentioned.", ["They packed their bags early."]),
    "theirs": ("pronoun", "Used to refer to a thing or things belonging to or associated with people or things previously mentioned.", ["The winning design was theirs."]),
    "themselves": ("pronoun", "Reflexive and emphatic form of 'they'.", ["They built the entire cabin themselves."]),
    "we": ("pronoun", "Used by a speaker to refer to themselves and one or more other people.", ["We explored the old bookstore together."]),
    "us": ("pronoun", "Objective form of 'we'; used as the object of a verb or preposition.", ["Join us for dinner tonight."]),
    "our": ("determiner", "Belonging to or associated with the speaker and one or more other people.", ["Our garden bloomed early this spring."]),
    "ours": ("pronoun", "Belonging to or associated with the speaker and one or more other people.", ["The blue umbrella is ours."]),
    "you": ("pronoun", "Used to refer to the person or people that the speaker is addressing.", ["You can look up any word offline."]),
    "your": ("determiner", "Belonging to or associated with the person or people being addressed.", ["Keep your saved words organized."]),
    "yours": ("pronoun", "Used to refer to a thing or things belonging to the person being addressed.", ["Is this notebook yours?"]),
    "yourself": ("pronoun", "Reflexive and emphatic form of 'you'.", ["Quiz yourself with flashcards."]),
    "myself": ("pronoun", "Reflexive and emphatic form of 'I'.", ["I brewed a pot of tea for myself."]),
    "himself": ("pronoun", "Reflexive and emphatic form of 'he'.", ["He taught himself woodworking."]),
    "herself": ("pronoun", "Reflexive and emphatic form of 'she'.", ["She designed the icon herself."]),
    "itself": ("pronoun", "Reflexive and emphatic form of 'it'.", ["The mechanism resets itself automatically."]),
    "who": ("pronoun", "What or which person or people; used to introduce a relative clause about a person.", ["The author who wrote that essay spoke today."]),
    "whom": ("pronoun", "Objective form of 'who'; used instead of 'who' as the object of a verb or preposition.", ["To whom should I address the letter?"]),
    "whose": ("determiner", "Belonging to or associated with which person.", ["Whose coat is hanging by the door?"]),
    "which": ("pronoun", "Asking for information specifying one or more people or things from a definite set.", ["Which pronunciation style do you prefer?"]),
    "what": ("pronoun", "Asking for information specifying something; the thing or things that.", ["What does ephemeral mean?"]),
    "this": ("determiner", "Used to identify a specific person or thing close at hand or being experienced.", ["This edition works completely offline."]),
    "that": ("determiner", "Used to identify a specific person or thing observed or heard, or further away.", ["That mountain peak is covered in snow."]),
    "these": ("determiner", "Plural of 'this'; referring to specific people or things close at hand.", ["These synonyms capture subtle shades of meaning."]),
    "those": ("determiner", "Plural of 'that'; referring to specific people or things further away.", ["Those stars are clearest in winter."]),
    "could": ("auxiliary", "Past tense of 'can'; used to indicate possibility, polite requests, or conditional ability.", ["Could you pronounce that word slowly?"]),
    "would": ("auxiliary", "Past tense of 'will'; used to indicate consequence of an imagined event, polite requests, or habitual past action.", ["She would read for an hour every evening."]),
    "should": ("auxiliary", "Used to indicate obligation, duty, correctness, or what is probable.", ["You should try the daily vocabulary quiz."]),
    "shall": ("auxiliary", "Used to express the future tense, strong assertion, or a formal offer or suggestion.", ["Shall we begin?"]),
    "must": ("auxiliary", "Be obliged to; should; expressing strong likelihood or necessity.", ["Every word must have a clear definition."]),
    "might": ("auxiliary", "Used tentatively to ask permission or to express a slight possibility.", ["It might clear up before sunset."]),
    "hello": ("interjection", "Used as a greeting or to begin a conversation.", ["Hello! Welcome to Wordbench."]),
    "goodbye": ("interjection", "Used to express good wishes when parting or ending a conversation.", ["They waved goodbye from the platform."]),
    "alas": ("interjection", "An expression of grief, pity, regret, or concern.", ["Alas, the summer passed too quickly."]),
    "bravo": ("interjection", "Used to express approval and admiration when a performer or speaker has done well.", ["Bravo on an eloquent speech!"]),
    "wow": ("interjection", "Expressing astonishment, admiration, or delight.", ["Wow, what a crisp interface!"]),
    "okay": ("interjection", "Used to express assent, agreement, acceptance, or satisfaction.", ["Okay, let's get started."]),
}


def build_database():
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    ASSETS_DIR.mkdir(parents=True, exist_ok=True)

    oewn_file = CACHE_DIR / "english-wordnet-2024.xml.gz"
    wn_tar = CACHE_DIR / "wn3.1.dict.tar.gz"
    gcide_tar = CACHE_DIR / "gcide-0.54.tar.xz"
    cmu_file = CACHE_DIR / "cmudict.dict"

    download_file(OEWN_URL, oewn_file)
    download_file(WORDNET_URL, wn_tar)
    download_file(GCIDE_URL, gcide_tar)
    download_file(CMUDICT_URL, cmu_file)

    wn_extract_dir = CACHE_DIR / "wn3.1"
    if not (wn_extract_dir / "dict" / "index.sense").exists():
        print("Extracting Princeton WordNet 3.1...")
        wn_extract_dir.mkdir(parents=True, exist_ok=True)
        with tarfile.open(wn_tar, "r:gz") as tar:
            tar.extractall(wn_extract_dir)
    wn_dir = wn_extract_dir / "dict"

    pron_map = load_cmudict(cmu_file)
    wn31_freq, inflections = load_wordnet31_freq_and_exc(wn_dir)
    (
        entry_lemma,
        sense_to_entry,
        sense_to_synset,
        entry_senses,
        sense_rels,
        oewn_forms,
        oewn_ipa,
        oewn_synsets,
    ) = parse_oewn_2024(oewn_file)
    gcide_entries, gcide_defs, gcide_syns = parse_gcide_054(gcide_tar)

    # Merge OEWN irregular forms into inflections map
    for form, lemma in oewn_forms.items():
        inflections.setdefault(form, lemma)

    # Master dictionary structures
    word_entries: dict[str, dict] = {}
    word_defs: dict[str, list[dict]] = defaultdict(list)
    word_rels: dict[str, set[tuple[str, str]]] = defaultdict(set)

    # Build quick map: sense_id -> (word_lower, display_word)
    sense_word: dict[str, tuple[str, str]] = {}
    for sid, eid in sense_to_entry.items():
        wform, _ = entry_lemma[eid]
        sense_word[sid] = (wform.lower(), wform)

    # Index sense-level relations (antonym, derivation)
    sense_antonyms: dict[str, list[str]] = defaultdict(list)
    sense_derivations: dict[str, list[str]] = defaultdict(list)
    for src_sid, rtype, dst_sid in sense_rels:
        dst_info = sense_word.get(dst_sid)
        if not dst_info:
            continue
        if rtype == "antonym":
            sense_antonyms[src_sid].append(dst_info[1])
        elif rtype == "derivation":
            sense_derivations[src_sid].append(dst_info[1])

    # 1. Populate from Open English WordNet 2024 (primary modern source)
    for eid, (wform, pos_name) in entry_lemma.items():
        w_lower = wform.lower()
        if not w_lower or len(w_lower) > 64:
            continue

        if w_lower not in word_entries:
            word_entries[w_lower] = {"word": wform}
        elif word_entries[w_lower]["word"] != w_lower and wform == w_lower:
            word_entries[w_lower]["word"] = wform

        sids = entry_senses.get(eid, [])
        for order_idx, sid in enumerate(sids):
            ssid = sense_to_synset.get(sid)
            ss = oewn_synsets.get(ssid) if ssid else None
            if not ss or not ss["definition"]:
                continue

            # Synonyms: other entries in same synset
            syns = []
            for m_eid in ss["members"]:
                m_info = entry_lemma.get(m_eid)
                if m_info and m_info[0].lower() != w_lower:
                    syns.append(m_info[0])
                    word_rels[w_lower].add((m_info[0], "syn"))

            ants = [a for a in sense_antonyms.get(sid, []) if a.lower() != w_lower]
            for a in ants:
                word_rels[w_lower].add((a, "ant"))

            for d in sense_derivations.get(sid, []):
                if d.lower() != w_lower:
                    word_rels[w_lower].add((d, "der"))

            for sim_ssid in ss["similar"][:3]:
                sim_ss = oewn_synsets.get(sim_ssid)
                if sim_ss:
                    for m_eid in sim_ss["members"][:2]:
                        m_info = entry_lemma.get(m_eid)
                        if m_info and m_info[0].lower() != w_lower:
                            word_rels[w_lower].add((m_info[0], "sim"))

            word_defs[w_lower].append({
                "pos": ss["pos"],
                "priority": 100 - min(order_idx, 50),
                "order": order_idx,
                "definition": ss["definition"],
                "examples": ss["examples"],
                "synonyms": list(dict.fromkeys(syns))[:8],
                "antonyms": list(dict.fromkeys(ants))[:6],
            })

    oewn_word_count = len(word_entries)
    print(f"After OEWN 2024: {oewn_word_count:,} unique headwords")

    # 2. Inject crisp modern definitions for essential closed-class English function words
    for w_lower, (pos, defn, exs) in MODERN_FUNCTION_WORDS.items():
        word_entries[w_lower] = {"word": w_lower}
        word_defs[w_lower].insert(0, {
            "pos": pos,
            "priority": 500,
            "order": -1,
            "definition": defn,
            "examples": exs,
            "synonyms": [],
            "antonyms": [],
        })
        wn31_freq[w_lower] = max(wn31_freq.get(w_lower, 0), 5000)

    # 3. Merge GNU GCIDE 0.54:
    #    - Add EVERY word in GCIDE not already present in OEWN (~80k-110k+ extra English words!)
    #    - Also supplement closed-class POS (preposition, conjunction, pronoun, interjection, article)
    #      if an existing word lacks that grammatical role.
    gcide_added_words = 0
    for w_lower, g_info in gcide_entries.items():
        g_defs = gcide_defs.get(w_lower)
        if not g_defs:
            continue
        if w_lower not in word_entries:
            word_entries[w_lower] = {"word": g_info["word"]}
            for idx, gd in enumerate(g_defs):
                word_defs[w_lower].append({
                    "pos": gd["pos"],
                    "priority": 10 - idx,
                    "order": 100 + idx,
                    "definition": gd["definition"],
                    "examples": gd["examples"],
                    "synonyms": [],
                    "antonyms": [],
                })
            for syn in gcide_syns.get(w_lower, [])[:8]:
                word_rels[w_lower].add((syn, "syn"))
            gcide_added_words += 1
        else:
            existing_pos = {d["pos"] for d in word_defs[w_lower]}
            for idx, gd in enumerate(g_defs):
                if gd["pos"] in CLOSED_CLASS_POS and gd["pos"] not in existing_pos:
                    word_defs[w_lower].append({
                        "pos": gd["pos"],
                        "priority": 200 - idx,
                        "order": 50 + idx,
                        "definition": gd["definition"],
                        "examples": gd["examples"],
                        "synonyms": [],
                        "antonyms": [],
                    })
                    existing_pos.add(gd["pos"])

    print(f"After merging GCIDE 0.54: {len(word_entries):,} total unique headwords (+{gcide_added_words:,} new words)")

    # 4. Merge curated modern English, psychology, cultural, literary, internet, gaming, tech & Reddit lexicon
    modern_added_words = 0
    modern_enriched_words = 0
    modern_override_primary = {
        "til", "sus", "steelman", "op", "oc", "ama", "dm", "pm", "irl", "afk", "brb",
        "gg", "llm", "rag", "vpn", "api", "nft", "dps", "otp", "mic", "saas", "aita",
        "eli5", "tl;dr", "tifu", "cmv", "dae", "imo", "imho", "ftfy", "ymmv", "ianal",
        "icymi", "iirc", "afaik", "fwiw", "nsfw", "sfw", "nsfl", "smh", "tbh", "ngl",
        "iykyk", "fomo", "jomo", "yolo", "npc", "darvo",
    }
    for entry in MODERN_LEXICON:
        display_word = entry["word"]
        w_lower = display_word.lower()
        is_new = w_lower not in word_entries
        existing_max_prio = max((d["priority"] for d in word_defs.get(w_lower, [])), default=0)

        if is_new:
            word_entries[w_lower] = {"word": display_word}
            modern_added_words += 1
        else:
            modern_enriched_words += 1
            if w_lower in modern_override_primary and display_word != w_lower:
                word_entries[w_lower]["word"] = display_word

        # Register pronunciation directly in pron_map if missing or overridden for modern acronyms/neologisms
        ph = entry.get("phonetic")
        ipa = entry.get("ipa")
        if ph and (w_lower not in pron_map or is_new or w_lower in modern_override_primary):
            pron_map[w_lower] = (ph, ipa)

        # Determine priority: new words, GCIDE-only obscure stubs, and acronyms lead;
        # established everyday OEWN words keep classic primary sense first + add modern sense right after.
        base_prio = 250 if (is_new or existing_max_prio <= 15 or w_lower in modern_override_primary) else 95
        for idx, sense in enumerate(entry["senses"]):
            pos, defn, examples, syns, ants = sense
            word_defs[w_lower].append({
                "pos": pos,
                "priority": base_prio - idx,
                "order": -10 + idx if base_prio >= 200 else 1 + idx,
                "definition": defn,
                "examples": list(examples),
                "synonyms": list(syns),
                "antonyms": list(ants),
            })
            for s in syns:
                word_rels[w_lower].add((s, "syn"))
            for a in ants:
                word_rels[w_lower].add((a, "ant"))

        for rel in entry.get("related", []):
            if rel.lower() != w_lower:
                word_rels[w_lower].add((rel, "sim"))

        # Give curated modern entries healthy search/description frequency weight
        wn31_freq[w_lower] = max(wn31_freq.get(w_lower, 0), 35)

        if entry.get("wotd"):
            CURATED_WOTD_SEEDS.append(w_lower)

        for alias in entry.get("aliases", []):
            a_lower = alias.strip().lower()
            if a_lower and a_lower != w_lower and a_lower not in word_entries:
                inflections[a_lower] = w_lower

    print(
        f"After merging modern/internet/Reddit lexicon: {len(word_entries):,} total headwords "
        f"(+{modern_added_words:,} new, {modern_enriched_words:,} enriched with modern senses)"
    )

    # Sort definitions per word so most relevant / modern senses appear first
    pos_priority = {
        "article": 0, "pronoun": 0, "preposition": 0, "conjunction": 0, "auxiliary": 0, "interjection": 0,
        "noun": 1, "verb": 2, "adjective": 3, "adverb": 4,
    }
    for w_lower, defs in word_defs.items():
        defs.sort(key=lambda d: (-d["priority"], d["order"], pos_priority.get(d["pos"], 9)))

    # Select curated Word of the Day pool
    wotd_list: list[str] = []
    seen_wotd: set[str] = set()
    for seed in CURATED_WOTD_SEEDS:
        s = seed.lower()
        if s in word_entries and s not in seen_wotd and word_defs[s]:
            ph, _ = lookup_pronunciation(s, pron_map, oewn_ipa)
            if ph:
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

        CREATE TABLE inflections (
            form_lower TEXT PRIMARY KEY,
            lemma_lower TEXT NOT NULL
        );

        -- Contentless FTS4 (supported since SQLite 3.7.9 / Android 4.1+) with Porter stemmer:
        -- stores only the compact inverted index (no duplicate definition text) and joins on
        -- docid = words.id for blazing-fast multi-word Search by Description on Android 8–16.
        CREATE VIRTUAL TABLE words_fts USING fts4(
            content="",
            body,
            tokenize=porter
        );
    """)

    sorted_words = sorted(word_entries.keys())
    word_rows = []
    def_rows = []
    rel_rows = []
    fts_rows = []
    pron_hits = 0
    def_id = 1

    for wid, w_lower in enumerate(sorted_words, start=1):
        defs = word_defs.get(w_lower)
        if not defs:
            continue
        display_word = word_entries[w_lower]["word"]
        ph, ipa = lookup_pronunciation(display_word, pron_map, oewn_ipa)
        if ph or ipa:
            pron_hits += 1
        freq = wn31_freq.get(w_lower, 0)
        # Boost single-word modern OEWN entries slightly over archaic multi-word GCIDE entries
        if freq == 0 and " " not in w_lower:
            freq = 1
        wotd_rank = wotd_rank_map.get(w_lower)
        primary_pos = defs[0]["pos"]
        short_def = defs[0]["definition"]
        if len(short_def) > 180:
            short_def = short_def[:177].rstrip() + "..."

        word_rows.append((wid, display_word, w_lower, ph, ipa, freq, wotd_rank, primary_pos, short_def))

        fts_parts = [display_word]
        for s_idx, d in enumerate(defs[:12]):
            ex_str = "\n".join(d["examples"]) if d["examples"] else None
            syn_str = ", ".join(d["synonyms"]) if d["synonyms"] else None
            ant_str = ", ".join(d["antonyms"]) if d["antonyms"] else None
            def_rows.append((def_id, wid, d["pos"], s_idx, d["definition"], ex_str, syn_str, ant_str))
            fts_parts.append(d["definition"])
            if syn_str:
                fts_parts.append(syn_str)
            def_id += 1
        fts_rows.append((wid, " ".join(fts_parts)))

        by_type: dict[str, list[str]] = defaultdict(list)
        for rel_word, rtype in word_rels.get(w_lower, set()):
            if rel_word.lower() in word_entries:
                by_type[rtype].append(rel_word)
        for rtype, rwords in by_type.items():
            rwords.sort(key=lambda rw: (-wn31_freq.get(rw.lower(), 0), rw.lower()))
            limit = 18 if rtype in ("syn", "ant") else 10
            for rw in rwords[:limit]:
                rel_rows.append((wid, rw, rtype))

    # Filter inflections to those whose lemma exists in word_entries
    infl_rows = [
        (form, lemma)
        for form, lemma in inflections.items()
        if lemma in word_entries and form not in word_entries
    ]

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
        "INSERT OR IGNORE INTO inflections (form_lower, lemma_lower) VALUES (?, ?)",
        infl_rows,
    )
    print(f"Building FTS4 description search index for {len(fts_rows):,} entries...")
    cur.executemany(
        "INSERT INTO words_fts (docid, body) VALUES (?, ?)",
        fts_rows,
    )
    cur.execute("INSERT INTO words_fts(words_fts) VALUES('optimize')")
    cur.executemany(
        "INSERT INTO metadata (key, value) VALUES (?, ?)",
        [
            ("schema_version", "4"),
            ("word_count", str(len(word_rows))),
            ("definition_count", str(len(def_rows))),
            ("wotd_count", str(len(wotd_list))),
            ("inflection_count", str(len(infl_rows))),
            ("source", "Open English WordNet 2024 + GNU GCIDE 0.54 + CMU Pronouncing Dictionary + Modern/Internet Lexicon"),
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
    print(
        f"Built {OUTPUT_DB} ({raw_mb:.2f} MB) — "
        f"{len(word_rows):,} words, {len(def_rows):,} definitions, "
        f"{pron_hits:,} pronunciations, {len(infl_rows):,} irregular inflections"
    )

    print(f"Compressing to {OUTPUT_GZ} ...")
    with open(OUTPUT_DB, "rb") as f_in, gzip.open(OUTPUT_GZ, "wb", compresslevel=9) as f_out:
        shutil.copyfileobj(f_in, f_out)
    gz_mb = OUTPUT_GZ.stat().st_size / 1024 / 1024
    print(f"Compressed asset ready: {OUTPUT_GZ} ({gz_mb:.2f} MB)")

    conn = sqlite3.connect(str(OUTPUT_DB))
    print("\nCoverage spot-check (modern, literary, internet, Reddit, function words):")
    for sample in [
        "limerence", "sonder", "petrichor", "enshittification", "subreddit", "TL;DR", "ELI5", "AITA",
        "doomscrolling", "parasocial", "tsundoku", "komorebi", "vibe coding", "slop",
        "ephemeral", "serendipity", "the", "because", "although",
    ]:
        row = conn.execute(
            "SELECT word, phonetic, ipa, primary_pos, short_def FROM words WHERE word_lower = ?",
            (sample.lower(),),
        ).fetchone()
        if row:
            print(f"  ✓ {row[0]} [{row[1]}] ({row[3]}): {row[4][:90]}")
        else:
            print(f"  ✗ {sample} MISSING")
    conn.close()


if __name__ == "__main__":
    build_database()
