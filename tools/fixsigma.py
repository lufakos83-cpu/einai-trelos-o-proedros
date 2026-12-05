# Κοντύτερη «ουρά» για το τελικό σίγμα (ς): στη Commissioner κατεβαίνει όσο το ρ και δείχνει «πεσμένο».
from fontTools.ttLib import TTFont
import sys
D='/home/claude/proj/TrelosProedros/assets/fonts/'
for name, k in [('Body', 0.38), ('BodyBold', 0.38), ('Paper', 0.6), ('Head', 0.7)]:
    t = TTFont(D + name + '.ttf')
    gn = t.getBestCmap()[0x3C2]
    g = t['glyf'][gn]
    if g.isComposite(): print(name, 'composite, skip'); continue
    c = g.coordinates
    for i in range(len(c)):
        x, y = c[i]
        if y < 0: c[i] = (x, int(round(y * k)))
    g.recalcBounds(t['glyf'])
    t.save(D + name + '.ttf')
    print(name, 'ς yMin now', g.yMin)
