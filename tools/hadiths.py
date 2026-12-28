"""Produit app/src/main/assets/hadiths.json à partir de data.json (@kazishariar/nawawi-40-hadith-data).

Usage : python3 tools/hadiths.py data.json

Garde les hadiths d'an-Nawawi rapportés par al-Boukhari ou Mouslim. Les autres sont écartés, ainsi que
les numéros 8 et 14, des règles de droit qui demandent une explication. Les mots ne changent pas : seuls
la ponctuation, les espaces et les mentions de source tronquées sont nettoyés.
"""
import json
import re
import sys
from pathlib import Path

BOTH = ["bukhari", "muslim"]
SOURCES = {number: BOTH for number in (1, 3, 4, 5, 6, 9, 13, 15, 26, 37)}
SOURCES |= {number: ["bukhari"] for number in (16, 20, 38, 40)}
SOURCES |= {number: ["muslim"] for number in (2, 7, 10, 17, 21, 22, 23, 24, 25, 27, 34, 35, 36)}
# Suite du texte à retirer : la source, donnée à part, ou un second hadith d'un autre recueil.
TAILS = {
    1: "رَوَاهُ إِمَامَا", 13: "رَوَاهُ الْبُخَارِيُّ", 27: "رَوَاهُ مُسْلِمٌ", 36: "بهذا اللفظ", 37: "، ، في",
}


def clean(number, text):
    if number in TAILS:
        text, _, removed = text.partition(TAILS[number])
        assert removed, number
    text = re.sub("[\u200b-\u200f\u202a-\u202e]", "", text)
    text = text.replace("عليه و سلم", "عليه وسلم").replace("اَللَّ", "اللَّ").replace("وَ حَف", "وَحَف")
    # Signes mal placés dans la source.
    text = text.replace("قَالَ: رَسُولُ", "قَالَ رَسُولُ").replace("أَبَطْأَ", "أَبْطَأَ").replace("؟.", "؟")
    text = re.sub(r"\s+([.،؛:!؟])", r"\1", text)
    text = re.sub(r"\s+", " ", text)
    text = re.sub(r'[\s.،"]+$', "", text)
    opened = text.count('"')
    # Guillemets français, dans l'ordre où ils s'ouvrent et se ferment.
    if number == 10:
        parts = text.split('"')
        text = parts[0] + "«" + parts[1] + "﴿" + parts[2] + "﴾" + parts[3] + "﴿" + parts[4] + "﴾" + parts[5] + "»"
    elif number == 16:
        text = text.replace('"', "")
    elif number == 7:
        parts = text.split('"')
        text = parts[0] + "«" + parts[1] + "»" + parts[2] + "«" + parts[3] + "»"
    elif number == 40:
        parts = text.split('"')
        text = parts[0] + "«" + parts[1] + "»" + parts[2]
    else:
        assert opened == 1, (number, opened)
        text = text.replace('"', "«") + "»"
    text = re.sub(r"([«﴿])\s+", r"\1", text)
    text = re.sub(r"([^\s:])([«﴿])", r"\1 \2", text)
    return re.sub(r"[.\s]+»", "»", text)


items = {int(item["id"].split("_")[1]): item["arabic"] for item in json.load(open(sys.argv[1]))["data"]}
result = [
    {"number": number, "text": clean(number, items[number]), "sources": sources}
    for number, sources in sorted(SOURCES.items())
]
letters = lambda text: re.sub("[^\u0621-\u064a]", "", text)
for item in result:
    assert letters(item["text"]) in letters(items[item["number"]]), item["number"]
target = Path(__file__).parent.parent / "app/src/main/assets/hadiths.json"
target.write_text(json.dumps(result, ensure_ascii=False, indent=1) + "\n")
