#!/usr/bin/env python3
"""Γραφικά σε ύφος σατιρικής γελοιογραφίας: πρόσωπα, φανέλες, εικονίδια, μοτίβα.
Γράφει SVG και τα περνάει σε PNG με rsvg-convert."""
import os, random, subprocess, math

OUT = '/home/claude/proj/TrelosProedros/assets/img'
TMP = '/tmp/artsvg'
os.makedirs(TMP, exist_ok=True)
INK = '#1d1a1f'
SW = 6  # πάχος περιγράμματος

def render(name, svg, w, h, out=OUT):
    p = f'{TMP}/{name}.svg'
    open(p, 'w').write(svg)
    subprocess.run(['rsvg-convert', '-w', str(w), '-h', str(h), '-o', f'{out}/{name}.png', p], check=True)

def svg(w, h, body, defs=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}"><defs>{defs}</defs>{body}</svg>'

def S(fill, extra=''):
    sw = '' if 'stroke-width' in extra else f'stroke-width="{SW}"'
    return f'fill="{fill}" stroke="{INK}" {sw} stroke-linejoin="round" stroke-linecap="round" {extra}'

HALFTONE = '''<pattern id="ht" width="9" height="9" patternUnits="userSpaceOnUse" patternTransform="rotate(30)">
<circle cx="4.5" cy="4.5" r="2.1" fill="#000" fill-opacity="0.22"/></pattern>'''

SKINS = ['#f2c7a5', '#e8b48c', '#d99f74', '#c98b5e', '#f6d2b8', '#b97b52']
HAIRS = ['#2a2226', '#4a3528', '#6b4a2e', '#8c8c8c', '#bdbdbd', '#d9d9d9', '#1b1b1b', '#7a2e1f']
SUITS = ['#2b3a67', '#3b3b3b', '#5a2a2a', '#2f4f3a', '#6b5a2a', '#4a2b5a', '#7a7a7a', '#a33a2a', '#eeeeee']
TIES = ['#c8102e', '#f2c200', '#2a5bd7', '#2fa84f', '#f08a24', '#7a1fa2']


def face(seed, role='president', bg=None, ring=None, expr=None):
    r = random.Random(seed)
    skin = r.choice(SKINS)
    hair = r.choice(HAIRS)
    W = 256
    parts = []
    defs = HALFTONE
    if bg:
        parts.append(f'<circle cx="128" cy="128" r="122" fill="{bg}"/>')
        defs += '<clipPath id="cc"><circle cx="128" cy="128" r="122"/></clipPath>'
        parts.append('<g clip-path="url(#cc)">')
    # ---- σώμα ----
    if role == 'referee':
        suit = '#1b1b1b'
    elif role == 'coach':
        suit = r.choice(['#c8102e', '#2a5bd7', '#2f4f3a', '#3b3b3b'])
    elif role == 'priest':
        suit = '#111111'
    elif role == 'journalist':
        suit = r.choice(['#8aa4c8', '#c8b48a', '#7a8a6a'])
    else:
        suit = r.choice(SUITS)
    wide = r.uniform(0.95, 1.15)
    parts.append(f'<path d="M{128-100*wide},262 C{128-96*wide},205 {128-60*wide},188 128,186 C{128+60*wide},188 {128+96*wide},205 {128+100*wide},262 Z" {S(suit)}/>')
    if role in ('president', 'agent', 'mayor', 'shark', 'koumparos', 'judge'):
        parts.append(f'<path d="M108,190 L128,236 L148,190 Z" {S("#f4f1ea")}/>')
        if role != 'koumparos' and r.random() < 0.75:
            parts.append(f'<path d="M122,198 L134,198 L138,230 L128,242 L118,230 Z" {S(r.choice(TIES), "")}/>')
        else:  # ανοιχτό πουκάμισο με αλυσίδα
            pass
    if role == 'referee':
        parts.append(f'<path d="M110,188 L128,206 L146,188" fill="none" stroke="#f2c200" stroke-width="6"/>')
        parts.append(f'<path d="M128,206 L150,238" stroke="{INK}" stroke-width="3"/><circle cx="153" cy="242" r="8" {S("#c0c0c0")}/>')
    if role == 'priest':
        parts.append(f'<rect x="116" y="188" width="24" height="10" {S("#ffffff")}/>')
        parts.append(f'<path d="M128,206 L128,240 M116,218 L140,218" stroke="#f2c200" stroke-width="7" stroke-linecap="round"/>')
    if role == 'coach':
        parts.append(f'<path d="M100,192 L128,214 L156,192" fill="none" stroke="#ffffff" stroke-width="6"/>')
    # λαιμός
    parts.append(f'<path d="M108,165 L108,196 Q128,206 148,196 L148,165 Z" {S(skin)}/>')
    if role in ('president', 'koumparos', 'shark') and r.random() < 0.6:
        parts.append('<path d="M102,192 Q128,226 154,192" fill="none" stroke="#e0a800" stroke-width="7" stroke-dasharray="2 5" stroke-linecap="round"/>')
    # ---- κεφάλι ----
    hw = r.uniform(56, 68); hh = r.uniform(66, 80); cy = 104
    shape = r.choice(['oval', 'jaw', 'pear', 'round'])
    if shape == 'oval':
        head = f'<ellipse cx="128" cy="{cy}" rx="{hw}" ry="{hh}" {S(skin)}/>'
    elif shape == 'round':
        head = f'<ellipse cx="128" cy="{cy+4}" rx="{hw+6}" ry="{hh-4}" {S(skin)}/>'
    elif shape == 'jaw':
        head = f'<path d="M{128-hw},{cy-20} C{128-hw},{cy-hh-10} {128+hw},{cy-hh-10} {128+hw},{cy-20} L{128+hw-4},{cy+40} Q128,{cy+hh+12} {128-hw+4},{cy+40} Z" {S(skin)}/>'
    else:
        head = f'<path d="M{128-hw+12},{cy-30} C{128-hw+6},{cy-hh-8} {128+hw-6},{cy-hh-8} {128+hw-12},{cy-30} C{128+hw+10},{cy+10} {128+hw},{cy+hh} 128,{cy+hh} C{128-hw},{cy+hh} {128-hw-10},{cy+10} {128-hw+12},{cy-30} Z" {S(skin)}/>'
    # αυτιά
    parts.append(f'<ellipse cx="{128-hw+2}" cy="{cy+6}" rx="12" ry="17" {S(skin)}/><ellipse cx="{128+hw-2}" cy="{cy+6}" rx="12" ry="17" {S(skin)}/>')
    parts.append(head)
    # σκίαση halftone στη μία πλευρά
    parts.append(f'<clipPath id="hc{seed}"><ellipse cx="128" cy="{cy}" rx="{hw}" ry="{hh}"/></clipPath>')
    parts.append(f'<rect x="{128+hw*0.25}" y="{cy-hh}" width="{hw}" height="{hh*2}" fill="url(#ht)" clip-path="url(#hc{seed})"/>')
    # ---- μαλλιά ----
    style = r.choice(['bald', 'sides', 'comb', 'slick', 'curly', 'pomp', 'sides', 'slick'])
    if role == 'agent': style = r.choice(['slick', 'pomp'])
    if role == 'priest': style = 'priest'
    top = cy - hh
    if style == 'bald':
        parts.append(f'<path d="M{128-22},{top+18} Q{128-6},{top+8} {128+8},{top+16}" fill="none" stroke="#ffffff" stroke-width="6" stroke-linecap="round" opacity="0.8"/>')
    if style in ('sides', 'comb', 'bald'):
        parts.append(f'<path d="M{128-hw-4},{cy+8} C{128-hw-8},{cy-30} {128-hw+10},{cy-44} {128-hw+22},{cy-38} C{128-hw+14},{cy-20} {128-hw+12},{cy} {128-hw+8},{cy+16} Z" {S(hair)}/>')
        parts.append(f'<path d="M{128+hw+4},{cy+8} C{128+hw+8},{cy-30} {128+hw-10},{cy-44} {128+hw-22},{cy-38} C{128+hw-14},{cy-20} {128+hw-12},{cy} {128+hw-8},{cy+16} Z" {S(hair)}/>')
    if style == 'comb':
        for k in range(4):
            parts.append(f'<path d="M{128-hw+16},{top+30+k*7} Q128,{top+6+k*7} {128+hw-10},{top+26+k*7}" fill="none" stroke="{hair}" stroke-width="5" stroke-linecap="round"/>')
    if style == 'slick':
        parts.append(f'<path d="M{128-hw-2},{cy-6} C{128-hw-6},{top-10} {128+hw+6},{top-10} {128+hw+2},{cy-6} C{128+hw-8},{top+30} {128-hw+8},{top+26} {128-hw-2},{cy-6} Z" {S(hair)}/>')
        parts.append(f'<path d="M{128-20},{top+8} Q{128+10},{top} {128+34},{top+12}" fill="none" stroke="#ffffff" stroke-width="4" opacity="0.5" stroke-linecap="round"/>')
    if style == 'pomp':
        parts.append(f'<path d="M{128-hw},{cy-10} C{128-hw-4},{top-30} {128+hw+14},{top-34} {128+hw},{cy-10} C{128+hw-10},{top+26} {128-hw+10},{top+24} {128-hw},{cy-10} Z" {S(hair)}/>')
    if style == 'curly':
        for k in range(9):
            a = math.pi * (0.05 + 0.9 * k / 8)
            x = 128 - math.cos(a) * hw * 0.95; y = cy - math.sin(a) * hh * 0.95 + 6
            parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="17" {S(hair)}/>')
    if style == 'priest':
        parts.append(f'<path d="M{128-hw-6},{cy-14} L{128-hw+6},{top-50} L{128+hw-6},{top-50} L{128+hw+6},{cy-14} Z" {S("#111111")}/>')
    if role == 'coach' and r.random() < 0.6:
        cap = r.choice(['#c8102e', '#2a5bd7', '#1b1b1b'])
        parts.append(f'<path d="M{128-hw-2},{cy-18} C{128-hw},{top-14} {128+hw},{top-14} {128+hw+2},{cy-18} Z" {S(cap)}/><path d="M{128-hw-2},{cy-18} L{128-hw-34},{cy-10} L{128-hw+10},{cy-8} Z" {S(cap)}/>')
    # ---- φρύδια, μάτια ----
    ex = r.uniform(22, 28); ey = cy - 8
    mood = expr or r.choice(['smug', 'angry', 'happy', 'shifty', 'worried'])
    if role == 'referee': mood = expr or r.choice(['worried', 'shifty', 'worried'])
    ang = {'smug': -6, 'angry': 14, 'happy': -10, 'shifty': 4, 'worried': -18}[mood]
    for side in (-1, 1):
        x = 128 + side * ex
        parts.append(f'<path d="M{x-16},{ey-18 + (ang if side<0 else -ang)*0.5} L{x+16},{ey-18 - (ang if side<0 else -ang)*0.5}" stroke="{hair if hair not in ("#bdbdbd","#d9d9d9") else "#6a6a6a"}" stroke-width="9" stroke-linecap="round"/>')
    glasses = 'sun' if role in ('agent', 'koumparos') else ('round' if role in ('journalist', 'judge') or r.random() < 0.2 else '')
    if glasses == 'sun':
        parts.append(f'<path d="M{128-ex-20},{ey-8} L{128-4},{ey-8} L{128-8},{ey+10} Q{128-ex},{ey+18} {128-ex-18},{ey+6} Z" {S("#111111")}/>')
        parts.append(f'<path d="M{128+ex+20},{ey-8} L{128+4},{ey-8} L{128+8},{ey+10} Q{128+ex},{ey+18} {128+ex+18},{ey+6} Z" {S("#111111")}/>')
        parts.append(f'<path d="M{128-ex-8},{ey-4} L{128-ex+4},{ey+4}" stroke="#ffffff" stroke-width="3" opacity="0.7"/>')
    else:
        for side in (-1, 1):
            x = 128 + side * ex
            if mood == 'smug' or mood == 'shifty':
                parts.append(f'<path d="M{x-11},{ey} Q{x},{ey-6} {x+11},{ey}" fill="none" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>')
                parts.append(f'<circle cx="{x + (4 if mood=="shifty" else 0)}" cy="{ey+2}" r="3.5" fill="{INK}"/>')
            else:
                parts.append(f'<ellipse cx="{x}" cy="{ey}" rx="11" ry="{12 if mood=="worried" else 10}" fill="#ffffff" stroke="{INK}" stroke-width="4"/>')
                parts.append(f'<circle cx="{x + r.uniform(-2,2)}" cy="{ey+1}" r="5" fill="{INK}"/>')
            if glasses == 'round':
                parts.append(f'<circle cx="{x}" cy="{ey}" r="18" fill="none" stroke="{INK}" stroke-width="4"/>')
        if glasses == 'round':
            parts.append(f'<path d="M{128-ex+18},{ey} L{128+ex-18},{ey}" stroke="{INK}" stroke-width="4"/>')
    # ---- μύτη ----
    nose = r.choice(['bulb', 'hook', 'big'])
    ny = cy + 18
    if nose == 'bulb':
        parts.append(f'<path d="M124,{ey+6} Q118,{ny} 112,{ny+8} Q128,{ny+22} 144,{ny+8} Q138,{ny} 132,{ey+6}" {S(skin)}/>')
    elif nose == 'hook':
        parts.append(f'<path d="M126,{ey+4} Q150,{ny} 140,{ny+12} Q128,{ny+16} 118,{ny+8}" {S(skin)}/>')
    else:
        parts.append(f'<ellipse cx="128" cy="{ny+4}" rx="16" ry="14" {S(skin)}/>')
    parts.append(f'<circle cx="{128-ex-10}" cy="{ny+10}" r="9" fill="#e06666" opacity="0.35"/><circle cx="{128+ex+10}" cy="{ny+10}" r="9" fill="#e06666" opacity="0.35"/>')
    # ---- στόμα ----
    my = cy + 46
    if mood in ('happy', 'smug'):
        parts.append(f'<path d="M{128-24},{my-4} Q128,{my+22} {128+24},{my-4} Z" {S("#7a1f1f")}/><path d="M{128-18},{my-1} L{128+18},{my-1} L{128+16},{my+6} L{128-16},{my+6} Z" fill="#ffffff"/>')
    elif mood == 'angry':
        parts.append(f'<path d="M{128-22},{my+10} Q128,{my-14} {128+22},{my+10} Q128,{my+2} {128-22},{my+10} Z" {S("#7a1f1f")}/>')
    elif mood == 'worried':
        parts.append(f'<path d="M{128-16},{my+6} Q{128-8},{my-4} 128,{my+4} Q{128+8},{my-4} {128+16},{my+6}" fill="none" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>')
        parts.append(f'<path d="M{128+hw-10},{cy-36} q6,12 0,18 q-6,-6 0,-18 Z" fill="#8fd3ff" stroke="{INK}" stroke-width="3"/>')
    else:
        parts.append(f'<path d="M{128-18},{my+2} Q{128+4},{my+8} {128+22},{my-6}" fill="none" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>')
    # μουστάκι
    must = r.choice(['', 'chev', 'handle', 'thick', 'chev', 'thick'])
    if role in ('priest',): must = 'beard'
    if role == 'agent' and r.random() < 0.5: must = ''
    mcol = hair if hair not in ('#d9d9d9',) else '#bdbdbd'
    if must == 'chev':
        parts.append(f'<path d="M{128-26},{my-4} Q128,{my-22} {128+26},{my-4} Q128,{my-10} {128-26},{my-4} Z" {S(mcol)}/>')
    elif must == 'handle':
        parts.append(f'<path d="M{128-34},{my-14} Q{128-30},{my} {128-14},{my-8} Q128,{my-16} {128+14},{my-8} Q{128+30},{my} {128+34},{my-14} Q{128+20},{my-24} 128,{my-14} Q{128-20},{my-24} {128-34},{my-14} Z" {S(mcol)}/>')
    elif must == 'thick':
        parts.append(f'<path d="M{128-30},{my} Q{128-30},{my-22} 128,{my-18} Q{128+30},{my-22} {128+30},{my} Q128,{my-8} {128-30},{my} Z" {S(mcol)}/>')
    elif must == 'beard':
        parts.append(f'<path d="M{128-hw+6},{cy+6} Q{128-hw+4},{cy+hh+40} 128,{cy+hh+46} Q{128+hw-4},{cy+hh+40} {128+hw-6},{cy+6} Q{128+30},{my+6} 128,{my+10} Q{128-30},{my+6} {128-hw+6},{cy+6} Z" {S("#5a5a5a")}/>')
    # αξεσουάρ
    if role in ('president', 'shark', 'koumparos') and r.random() < 0.3:
        parts.append(f'<g transform="rotate(-12 {128+30} {my})"><rect x="{128+18}" y="{my-4}" width="44" height="11" rx="3" {S("#8a5a2b")}/><rect x="{128+56}" y="{my-4}" width="6" height="11" fill="#ff7a00"/></g>')
    if role == 'journalist':
        parts.append(f'<rect x="170" y="190" width="22" height="46" rx="6" {S("#3b3b3b")}/><circle cx="181" cy="186" r="16" {S("#666666")}/>')
    if bg:
        parts.append('</g>')
    if ring:
        parts.append(f'<circle cx="128" cy="128" r="122" fill="none" stroke="{INK}" stroke-width="10"/><circle cx="128" cy="128" r="116" fill="none" stroke="{ring}" stroke-width="6"/>')
    return svg(W, W, ''.join(parts), defs)


ROLES = ([('president', i) for i in range(24)] + [('referee', i) for i in range(8)] + [('agent', i) for i in range(4)] +
         [('journalist', i) for i in range(4)] + [('coach', i) for i in range(4)] +
         [('koumparos', 0), ('shark', 0), ('judge', 0), ('priest', 0), ('journalist', 9), ('mayor', 0), ('coach', 9), ('president', 99)])


def faces():
    os.makedirs(OUT + '/faces', exist_ok=True)
    for k, (role, i) in enumerate(ROLES):
        render(f'faces/f{k}', face(1000 + k * 37 + i, role), 192, 192, OUT)
    # Πορτρέτα παίκτη (6), με κύκλο φόντου
    cols = [('#7a2a2a', '#f2c200'), ('#173f75', '#f2c200'), ('#2f5a3a', '#f2c200'), ('#4a2b5a', '#f2c200'), ('#6b5a2a', '#f2c200'), ('#2b2b2b', '#c8102e')]
    seeds = [11, 23, 37, 41, 59, 73]
    roles = ['president', 'president', 'president', 'president', 'president', 'koumparos']
    for i in range(6):
        render(f'portrait{i}', face(seeds[i] * 101, roles[i], bg=cols[i][0], ring=cols[i][1], expr=['smug', 'happy', 'smug', 'angry', 'happy', 'shifty'][i]), 384, 384)
    print('faces', len(ROLES))


def shirt():
    # Λευκή φανέλα με μαύρο περίγραμμα: βάφεται με tint στο παιχνίδι, το περίγραμμα μένει μαύρο.
    body = f'''<path d="M40,22 L58,14 Q64,26 76,14 L94,22 L110,44 L94,56 L90,48 L90,104 L44,104 L44,48 L40,56 L24,44 Z" {S("#ffffff", 'stroke-width="7"')}/>'''
    render('shirt', svg(134, 118, body), 67, 59)
    stripe = '<path d="M60,16 L74,16 L74,104 L60,104 Z" fill="#ffffff"/>'
    render('shirt_mark', svg(134, 118, f'<path d="M44,60 L90,60 L90,72 L44,72 Z" fill="#ffffff"/>'), 67, 59)


def halftone():
    body = '<rect width="64" height="64" fill="#ffffff" fill-opacity="0"/>' + ''.join(
        f'<circle cx="{x}" cy="{y}" r="2.2" fill="#ffffff"/>' for x, y in [(8, 8), (40, 8), (24, 24), (56, 24), (8, 40), (40, 40), (24, 56), (56, 56)])
    render('halftone', svg(64, 64, body), 64, 64)


def burst():
    pts = []
    for k in range(28):
        a = 2 * math.pi * k / 28
        rad = 240 if k % 2 == 0 else 170 + (k % 4) * 12
        pts.append(f'{256 + math.cos(a) * rad:.1f},{256 + math.sin(a) * rad * 0.8:.1f}')
    b = f'<polygon points="{" ".join(pts)}" fill="#f2c200" stroke="{INK}" stroke-width="12" stroke-linejoin="round"/>'
    pts2 = []
    for k in range(28):
        a = 2 * math.pi * k / 28 + 0.05
        rad = 200 if k % 2 == 0 else 140
        pts2.append(f'{256 + math.cos(a) * rad:.1f},{256 + math.sin(a) * rad * 0.8:.1f}')
    b += f'<polygon points="{" ".join(pts2)}" fill="#c8102e" stroke="{INK}" stroke-width="8" stroke-linejoin="round"/>'
    render('burst', svg(512, 512, b), 512, 512)


def frame():
    # Πλαίσιο κόμικ: λευκό στρογγυλεμένο με μαύρο περίγραμμα (nine-patch 96x96, γωνίες 30)
    b = f'<rect x="5" y="5" width="86" height="86" rx="22" fill="#ffffff" stroke="#000000" stroke-width="0"/>'
    render('round2', svg(96, 96, b), 96, 96)


ICONS = {}
def icon(name, body):
    render('icons/' + name, svg(128, 128, body), 96, 96)

def icons():
    os.makedirs(OUT + '/icons', exist_ok=True)
    k = INK
    icon('fix', f'<rect x="20" y="40" width="88" height="58" rx="8" {S("#f2c200")}/><path d="M20,48 L64,76 L108,48" fill="none" stroke="{k}" stroke-width="6"/><circle cx="96" cy="34" r="20" {S("#2fa84f")}/><text x="96" y="43" font-size="26" font-weight="900" text-anchor="middle" font-family="DejaVu Sans" fill="{k}">€</text>')
    icon('ref', f'<path d="M24,70 Q24,44 50,44 L92,44 L92,62 L72,62 Q72,96 46,96 Q24,96 24,70 Z" {S("#c0c0c0")}/><rect x="86" y="38" width="24" height="16" rx="4" {S("#888888")}/><circle cx="46" cy="70" r="9" fill="{k}"/><path d="M98,30 l10,-12 M104,40 l14,-6" stroke="{k}" stroke-width="5" stroke-linecap="round"/>')
    icon('var', f'<rect x="16" y="36" width="72" height="52" rx="8" {S("#3b3b3b")}/><path d="M88,52 L112,40 L112,84 L88,72 Z" {S("#3b3b3b")}/><circle cx="52" cy="62" r="16" {S("#2a5bd7")}/><circle cx="30" cy="48" r="5" fill="#c8102e"/>')
    icon('force', f'<path d="M30,30 L50,20 Q64,34 78,20 L98,30 L112,56 L94,64 L94,108 L34,108 L34,64 L16,56 Z" {S("#c8102e")}/><text x="64" y="90" font-size="40" font-weight="900" text-anchor="middle" font-family="DejaVu Sans" fill="#ffffff" stroke="{k}" stroke-width="2">10</text>')
    icon('fans', f'<path d="M20,80 L84,52 L84,108 Z" {S("#f2c200")}/><rect x="84" y="56" width="18" height="48" rx="4" {S("#c8102e")}/><path d="M20,80 L20,92 L36,92 L40,82" {S("#f2c200")}/><path d="M108,62 q12,-8 14,-20 M110,80 q14,0 18,4 M108,98 q12,8 12,18" fill="none" stroke="{k}" stroke-width="5" stroke-linecap="round"/>')
    icon('special', f'<polygon points="64,12 78,46 116,48 86,72 96,110 64,88 32,110 42,72 12,48 50,46" {S("#f2c200")}/>')
    icon('fed', f'<rect x="22" y="54" width="84" height="56" rx="6" {S("#2a5bd7")}/><rect x="40" y="18" width="48" height="44" rx="4" {S("#ffffff")}/><path d="M50,40 l10,10 l18,-22" fill="none" stroke="#2fa84f" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/><rect x="34" y="50" width="60" height="10" rx="3" fill="{k}"/>')
    icon('plot', f'<circle cx="64" cy="64" r="44" {S("#2fa84f")}/><path d="M40,46 L88,46 M40,64 L88,64 M40,82 L88,82" stroke="#ffffff" stroke-width="5"/><path d="M34,30 L94,98" stroke="{k}" stroke-width="7"/><circle cx="96" cy="32" r="14" {S("#f2c200")}/>')
    icon('phone', f'<path d="M24,40 Q24,22 44,22 L84,22 Q104,22 104,40 L104,50 L86,50 L82,38 L46,38 L42,50 L24,50 Z" {S("#c8102e")}/><path d="M34,56 L94,56 L104,104 L24,104 Z" {S("#c8102e")}/><circle cx="64" cy="80" r="14" {S("#f4f1ea")}/>')
    icon('paper', f'<rect x="18" y="22" width="92" height="84" rx="4" {S("#f4f1ea")}/><rect x="28" y="32" width="72" height="14" fill="{k}"/><path d="M28,58 L62,58 M28,70 L62,70 M28,82 L62,82 M28,94 L62,94" stroke="{k}" stroke-width="4"/><rect x="70" y="56" width="30" height="40" {S("#c8b48a", 'stroke-width="4"')}/>')
    print('icons')


if __name__ == '__main__':
    faces(); shirt(); halftone(); burst(); icons()
