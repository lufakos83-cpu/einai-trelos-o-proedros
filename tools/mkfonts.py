import os, glob
from fontTools.ttLib import TTFont
from fontTools.ttLib.scaleUpem import scale_upem
from fontTools.merge import Merger
from fontTools import subset
F='/tmp/fnt'; OUT='/home/claude/proj/TrelosProedros/assets/fonts'; TMP='/tmp/fntw'; os.makedirs(TMP,exist_ok=True)
SYMS="▶◀●○★☆✓✉⚔♥·•→←↑↓…–—€«»⏰✗✔▲▼■□"
def part(pkg, name, w, sub):
    p=f'{F}/{pkg}/files/{name}-{sub}-{w}-normal.woff'
    if not os.path.exists(p): return None
    t=TTFont(p); t.flavor=None
    o=f'{TMP}/{name}-{sub}-{w}.ttf'; t.save(o); return o
def sym(upem, bold):
    src='/home/claude/proj/TrelosProedros/assets/fonts/' + ('DejaVuSans-Bold.ttf' if bold else 'DejaVuSans.ttf')
    t=TTFont(src)
    opts=subset.Options(); opts.layout_features=[]; opts.notdef_outline=True
    s=subset.Subsetter(opts); s.populate(text=SYMS); s.subset(t)
    if t['head'].unitsPerEm!=upem: scale_upem(t, upem)
    o=f'{TMP}/sym{int(bold)}.ttf'; t.save(o); return o
def build(pkg,name,w,out,bold):
    parts=[x for x in (part(pkg,name,w,s) for s in ['latin','greek','latin-ext']) if x]
    upem=TTFont(parts[0])['head'].unitsPerEm
    # μόνο σύμβολα που λείπουν
    have=set()
    for p in parts: have|=set(TTFont(p).getBestCmap().keys())
    global SYMS
    keep=''.join(ch for ch in SYMS if ord(ch) not in have)
    old=SYMS; SYMS=keep or '▶'
    parts.append(sym(upem,bold)); SYMS=old
    m=Merger(); f=m.merge(parts)
    f['name'].setName(out,1,3,1,0x409); f.save(f'{OUT}/{out}.ttf')
    cm=f.getBestCmap(); miss=[c for c in SYMS+"αβγΆΈΏάέώϊΐ€" if ord(c) not in cm]
    print(out,'missing',miss)
build('fontsource-commissioner-5.3.0','commissioner',400,'Body',False)
build('fontsource-commissioner-5.3.0','commissioner',700,'BodyBold',True)
build('fontsource-sofia-sans-extra-condensed','sofia-sans-extra-condensed',900,'Head',True)
build('fontsource-gfs-didot-5.3.0','gfs-didot',400,'Paper',True)
