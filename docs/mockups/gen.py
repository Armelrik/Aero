"""Génère des rendus HTML fidèles aux écrans SwiftUI d'AERO Files (données de DemoContent)."""
import math, sys
sys.path.insert(0, '.')
from treemap import layout

# ---------- Icônes (traits simples, style SF Symbols) ----------
def svg(path, size=22, stroke='currentColor', fill='none', sw=2, vb=24):
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 {vb} {vb}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round">{path}</svg>')

I = {
 'house': '<path d="M3 11 12 3l9 8"/><path d="M5 10v10h5v-6h4v6h5V10" fill="currentColor" stroke="none"/>',
 'folder': '<path d="M3 6a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" fill="currentColor" stroke="none"/>',
 'split': '<rect x="3" y="4" width="8" height="16" rx="2" fill="currentColor" stroke="none"/><rect x="13" y="4" width="8" height="16" rx="2" fill="currentColor" stroke="none"/>',
 'grid': '<rect x="3" y="3" width="8" height="8" rx="2" fill="currentColor" stroke="none"/><rect x="13" y="3" width="8" height="8" rx="2" fill="currentColor" stroke="none"/><rect x="3" y="13" width="8" height="8" rx="2" fill="currentColor" stroke="none"/><rect x="13" y="13" width="8" height="8" rx="2" fill="currentColor" stroke="none"/>',
 'sparkles': '<path d="M12 2l2.2 6.3L20 10l-5.8 1.9L12 18l-2.2-6.1L4 10l5.8-1.7z" fill="currentColor" stroke="none"/><path d="M19 16l.8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8z" fill="currentColor" stroke="none"/>',
 'search': '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
 'gear': '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9 7 7M17 17l2.1 2.1M4.9 19.1 7 17M17 7l2.1-2.1"/>',
 'list': '<rect x="4" y="3" width="16" height="18" rx="3"/><path d="M8 8h8M8 12h8M8 16h5"/>',
 'chev': '<path d="m9 6 6 6-6 6"/>', 'chevl': '<path d="m15 6-6 6 6 6"/>', 'chevd': '<path d="m6 9 6 6 6-6"/>',
 'doc': '<path d="M6 2h8l4 4v16H6z" fill="currentColor" stroke="none"/>',
 'photo': '<rect x="3" y="5" width="18" height="14" rx="2" fill="currentColor" stroke="none"/><path d="m5 17 5-5 3 3 2-2 4 4" stroke="#0005"/>',
 'play': '<rect x="3" y="5" width="18" height="14" rx="3" fill="currentColor" stroke="none"/><path d="m10 9 5 3-5 3z" fill="#0006" stroke="none"/>',
 'music': '<path d="M9 18V5l11-2v13" /><circle cx="6" cy="18" r="3" fill="currentColor"/><circle cx="17" cy="16" r="3" fill="currentColor"/>',
 'archive': '<rect x="3" y="4" width="18" height="5" rx="1" fill="currentColor" stroke="none"/><path d="M5 10h14v10H5z" fill="currentColor" stroke="none"/><path d="M10 13h4" stroke="#0006"/>',
 'code': '<path d="m8 7-5 5 5 5M16 7l5 5-5 5M14 4l-4 16"/>',
 'dots': '<circle cx="5" cy="12" r="1.6" fill="currentColor"/><circle cx="12" cy="12" r="1.6" fill="currentColor"/><circle cx="19" cy="12" r="1.6" fill="currentColor"/>',
 'map': '<rect x="3" y="3" width="18" height="18" rx="3"/><path d="M3 10h18M10 3v18M10 15h11"/>',
 'tray': '<path d="M3 13h5l1 3h6l1-3h5v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M5 13 7 5h10l2 8"/>',
 'clock': '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
 'copy': '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3"/>',
 'move': '<path d="M3 6a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M9 13h6m-2-2 2 2-2 2"/>',
 'swap': '<path d="M7 7h13l-3-3M17 17H4l3 3"/>',
 'sync': '<path d="M20 11a8 8 0 0 0-14-5L4 8M4 13a8 8 0 0 0 14 5l2-2"/><path d="M4 3v5h5M20 21v-5h-5"/>',
 'check': '<circle cx="12" cy="12" r="10" fill="currentColor" stroke="none"/><path d="m7.5 12.5 3 3 6-6.5" stroke="#05301f" stroke-width="2.4"/>',
 'circle': '<circle cx="12" cy="12" r="9.5"/>',
 'shield': '<path d="M12 2 4 5v6c0 5 3.5 9 8 11 4.5-2 8-6 8-11V5z" fill="currentColor" stroke="none"/><path d="m8.5 12 2.5 2.5 4.5-5" stroke="#05301f"/>',
 'phone': '<rect x="6" y="2" width="12" height="20" rx="3"/><path d="M10 18h4"/>',
 'seal': '<path d="M12 2l2.4 2 3.1-.3.9 3 2.7 1.6-1.1 2.9 1.1 2.9-2.7 1.6-.9 3-3.1-.3L12 22l-2.4-2-3.1.3-.9-3L2.9 15.7 4 12.8 2.9 9.9 5.6 8.3l.9-3 3.1.3z" fill="currentColor" stroke="none"/><path d="m8 12 3 3 5-6" stroke="#05301f" stroke-width="2.4"/>',
 'scissors': '<circle cx="6" cy="6" r="3"/><circle cx="6" cy="18" r="3"/><path d="M8.1 8.1 20 20M8.1 15.9 20 4"/>',
 'share': '<path d="M12 3v12M8 7l4-4 4 4"/><path d="M6 11H5v10h14V11h-1"/>',
 'trash': '<path d="M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14"/>',
 'lockshield': '<path d="M12 2 4 5v6c0 5 3.5 9 8 11 4.5-2 8-6 8-11V5z" fill="currentColor" stroke="none"/><rect x="9" y="10.5" width="6" height="5" rx="1" fill="#05301f" stroke="none"/><path d="M10.3 10.5V9a1.7 1.7 0 0 1 3.4 0v1.5" stroke="#05301f" stroke-width="1.4"/>',
 'faceid': '<path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M9 9v1.5M15 9v1.5M12 9v4h-1M9.5 16a4 4 0 0 0 5 0"/>',
 'lock': '<rect x="5" y="11" width="14" height="10" rx="2" fill="currentColor" stroke="none"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
 'timer': '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2 2M10 2h4"/>',
 'cloudx': '<path d="M7 18a4 4 0 0 1-.5-8 6 6 0 0 1 11.5 1.5A3.5 3.5 0 0 1 17.5 18z"/><path d="M12 10v3M12 15.5v.5"/>',
 'plus': '<path d="M12 5v14M5 12h14"/>',
 'drive': '<rect x="3" y="12" width="18" height="8" rx="2"/><path d="M5 12 7 4h10l2 8"/><circle cx="17" cy="16" r="1" fill="currentColor"/>',
}
def ic(name, size=22, color=None, **kw):
    s = svg(I[name], size, **kw)
    return f'<span class="ic" style="color:{color}">{s}</span>' if color else s

CAT = {  # Aero.color(for:)
 'documents': ('Documents', 'doc', '#4090fa'), 'images': ('Images', 'photo', '#5ccc54'),
 'videos': ('Vidéos', 'play', '#8c61f2'), 'audio': ('Audio', 'music', '#ed549e'),
 'archives': ('Archives', 'archive', '#fab833'), 'development': ('Développement', 'code', '#5c6bf2'),
 'others': ('Autres', 'dots', '#9e9e9e')}
EXTCOL = {'pdf': '#e63833', 'xlsx': '#21994d', 'docx': '#2e6bdb', 'pptx': '#ed6b2e', 'txt': '#4090fa',
          'jpg': '#5ccc54', 'mp4': '#8c61f2', 'm4a': '#ed549e', 'zip': '#fab833', 'json': '#5c6bf2'}
EXTCAT = {'pdf': 'doc', 'xlsx': 'doc', 'docx': 'doc', 'pptx': 'doc', 'txt': 'doc', 'jpg': 'photo',
          'mp4': 'play', 'm4a': 'music', 'zip': 'archive', 'json': 'code'}

def folder_icon(size=36):
    return f'<div class="fold" style="width:{size}px;height:{size}px"></div>'

def file_icon(ext, size=36):
    c = EXTCOL[ext]
    lab = f'<b style="font-size:{max(7, size*.17):.0f}px">{ext.upper()}</b>' if len(ext) <= 4 else ''
    return (f'<div class="fi" style="width:{size}px;height:{size}px;border-radius:{size*.22:.0f}px;'
            f'background:linear-gradient({c}f2,{c}b3)">{svg(I[EXTCAT[ext]], size*.42, stroke="#fff" if EXTCAT[ext] in ("code","music") else "none")}{lab}</div>')

def badge(cat, size=44):
    t, icn, c = CAT[cat]
    return (f'<div class="badge" style="width:{size}px;height:{size}px;border-radius:{size*.26:.0f}px;'
            f'background:linear-gradient({c},{c}a6)">{svg(I[icn], size*.45, stroke="#fff" if icn in ("code","music","dots") else "none")}</div>')

# ---------- Cadre commun ----------
CSS = open('style.css').read()

def tabbar(active):
    tabs = [('house', 'Accueil'), ('folder', 'Explorer'), ('split', 'Double panneau'), ('grid', 'Catégories'), ('sparkles', 'Nettoyage')]
    items = ''.join(f'<div class="tab {"on" if i == active else ""}">{svg(I[n], 21, stroke="none" if n not in ("sparkles",) else "none")}<span>{l}</span></div>'
                    for i, (n, l) in enumerate(tabs))
    return f'<div class="tabbar"><div class="tabs glass">{items}</div><div class="srch glass">{svg(I["search"], 22)}</div></div>'

def page(body, active=None, title=None, inline=None, trailing='', leading='', back=None, fill=False):
    nav = ''
    if inline:
        nav = (f'<div class="navi"><div class="nl">{leading}</div><div class="nt">{inline}</div><div class="nr">{trailing}</div></div>')
    elif title:
        nav = f'<div class="navi"><div class="nl">{leading}</div><div></div><div class="nr">{trailing}</div></div><h1>{title}</h1>'
    if back:
        nav = (f'<div class="navi"><div class="nl"><div class="cb glass">{svg(I["chevl"], 20)}</div></div>'
               f'<div class="nt">{back}</div><div class="nr">{trailing}</div></div>')
    tb = tabbar(active) if active is not None else ''
    return f'''<!DOCTYPE html><html><head><meta charset="utf-8"><style>{CSS}</style></head><body>
<div class="screen"><div class="aurora"></div><div class="streak"></div>
<div class="status"><span>9:41</span><span class="si"><svg width="18" height="11" viewBox="0 0 18 11"><rect x="0" y="7" width="3" height="4" rx="1" fill="#fff"/><rect x="5" y="5" width="3" height="6" rx="1" fill="#fff"/><rect x="10" y="2.5" width="3" height="8.5" rx="1" fill="#fff"/><rect x="15" y="0" width="3" height="11" rx="1" fill="#fff"/></svg><svg width="16" height="11" viewBox="0 0 16 11"><path d="M8 10.5 5.6 8a3.4 3.4 0 0 1 4.8 0zM3.5 5.9a6.4 6.4 0 0 1 9 0l-1.4 1.4a4.4 4.4 0 0 0-6.2 0zM1.3 3.7a9.5 9.5 0 0 1 13.4 0l-1.4 1.4a7.5 7.5 0 0 0-10.6 0z" fill="#fff"/></svg><svg width="26" height="12" viewBox="0 0 26 12"><rect x=".5" y=".5" width="22" height="11" rx="3.5" stroke="#fff8" fill="none"/><rect x="2" y="2" width="19" height="8" rx="2" fill="#fff"/><rect x="23.5" y="4" width="1.5" height="4" rx=".7" fill="#fff8"/></svg></span></div>
{nav}<div class="content{' fill' if fill else ''}">{body}</div>{tb}<div class="home-ind"></div></div></body></html>'''

def cb(name):  # bouton circulaire de barre d'outils
    return f'<div class="cb glass">{svg(I[name], 20)}</div>'

def row(icon, name, sub, chevron=False, sel=None):
    s = ''
    if sel is not None:
        s = f'<span class="selc">{ic("check", 22, "#94e345") if sel else ic("circle", 22, "#ffffff80")}</span>'
    ch = f'<span class="chev">{svg(I["chev"], 14)}</span>' if chevron else ''
    return f'<div class="row">{s}{icon}<div class="rt"><div class="rn">{name}</div><div class="rs">{sub}</div></div>{ch}</div>'

# ---------- 1. Accueil ----------
def home():
    frac = 0.70
    r, w = 47, 14
    circ = 2 * math.pi * r
    ring = (f'<svg width="110" height="110" viewBox="0 0 110 110"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'
            f'<stop offset="0" stop-color="#21c4cc"/><stop offset=".5" stop-color="#0fa86e"/><stop offset="1" stop-color="#94e345"/></linearGradient></defs>'
            f'<circle cx="55" cy="55" r="{r}" stroke="#ffffff26" stroke-width="{w}" fill="none"/>'
            f'<circle cx="55" cy="55" r="{r}" stroke="url(#g)" stroke-width="{w}" fill="none" stroke-linecap="round" '
            f'stroke-dasharray="{circ*frac:.1f} {circ:.1f}" transform="rotate(-90 55 55)"/>'
            f'<text x="55" y="56" text-anchor="middle" font-size="22" font-weight="700" fill="#fff">70 %</text>'
            f'<text x="55" y="73" text-anchor="middle" font-size="12" fill="#fff">Utilisé</text></svg>')
    storage = f'''<div class="card glass tint-em"><div class="lbl">{svg(I["phone"],18)} <b>Stockage iPhone</b></div>
<div class="hs"><div>{ring}</div><div class="leg">
<div class="lg"><i style="background:#21c4cc"></i><div><b>178,4 Go</b><small>Utilisé</small></div></div>
<div class="lg"><i style="background:#94e345"></i><div><b>77,6 Go</b><small>Disponible</small></div></div>
<small class="sec">Total 256 Go</small></div></div>
<div class="div"></div><div class="foot">{ic("shield",16,"#94e345")} Analysé par AERO : 26,9 Mo dans 1 emplacement(s) autorisé(s)</div></div>'''
    cats = [('documents', '1,9 Mo'), ('images', '4,8 Mo'), ('videos', '12,8 Mo'), ('audio', '3,1 Mo'),
            ('archives', '4,3 Mo'), ('development', '8 ko'), ('others', '0 octet')]
    grid = '<div class="cgrid">' + ''.join(
        f'<div class="ctile glass" style="--t:{CAT[c][2]}">{badge(c, 40)}<b>{CAT[c][0]}</b><small>{v}</small></div>' for c, v in cats) + '</div>'
    quick = f'''<div class="card glass tint-lime qa">{ic("sparkles",28,"#94e345")}<div><b>Nettoyage intelligent</b><small>2,4 Mo de doublons libérables</small></div><span class="chev">{svg(I["chev"],16)}</span></div>'''
    tools = '<div class="tools">' + ''.join(f'<div class="tool glass">{svg(I[n],22)}<small>{l}</small></div>'
             for n, l in [('map', 'Carte'), ('tray', 'Drop Zone'), ('clock', 'Historique'), ('lockshield', 'Vault')]) + '</div>'
    fav = f'''<div class="sh">{ic("folder",18,"#94e345")}<b>Favoris</b></div><div class="chips">
<div class="chip glass">{svg(I["folder"],16)} Travail</div><div class="chip glass">{svg(I["doc"],16)} Cahier_des_charges.pdf</div></div>'''
    return page(storage + grid + quick + tools + fav, 0, 'Accueil', trailing=cb('list') + cb('gear'))

# ---------- 2. Explorateur ----------
def explorer():
    tabs = (f'<div class="tstrip"><div class="tchip glass on">{ic("folder",15,"#94e345")} Sur l\'iPhone</div>'
            f'<div class="tchip glass">{ic("folder",15,"#ffffff90")} Travail <span class="x">✕</span></div>'
            f'<div class="tchip glass plus">+</div></div>')
    head = (f'<div class="phead"><div class="cb glass dim">{svg(I["chevl"],18)}</div><div class="cb glass dim">{svg(I["chev"],18)}</div>'
            f'<div class="crumb glass"><b>Sur l\'iPhone</b></div><div class="cb glass">{svg(I["dots"],18)}</div></div>')
    rows = [row(folder_icon(), 'Personnel', '2 éléments', True), row(folder_icon(), 'Projets', '3 éléments', True),
            row(folder_icon(), 'Téléchargements', '3 éléments', True), row(folder_icon(), 'Travail', '3 éléments', True),
            row(file_icon('txt'), 'Notes.txt', '1 ko • 20 déc. 2026 à 08:00')]
    panel = f'<div class="panel list">{"".join(rows)}</div>'
    # Ouverture du dossier Travail dans un second rendu
    return page(tabs + head + panel, 1, inline='Explorateur', leading=cb('drive'), trailing=cb('list'), fill=True)

def explorer_travail():
    tabs = (f'<div class="tstrip"><div class="tchip glass">{ic("folder",15,"#ffffff90")} Sur l\'iPhone <span class="x">✕</span></div>'
            f'<div class="tchip glass on">{ic("folder",15,"#94e345")} Travail <span class="x">✕</span></div>'
            f'<div class="tchip glass plus">+</div></div>')
    head = (f'<div class="phead"><div class="cb glass">{svg(I["chevl"],18)}</div><div class="cb glass dim">{svg(I["chev"],18)}</div>'
            f'<div class="crumb glass">Sur l\'iPhone <span class="sep">›</span> <b>Travail</b></div>'
            f'<div class="cb glass">{svg(I["dots"],18)}</div></div>')
    rows = [row(file_icon('xlsx'), 'Budget.xlsx', '110 ko • 20 déc. 2026 à 08:00', sel=True),
            row(file_icon('pdf'), 'Cahier_des_charges.pdf', '420 ko • 20 déc. 2026 à 08:00', sel=True),
            row(file_icon('docx'), 'Planning.docx', '34 ko • 20 déc. 2026 à 08:00', sel=False)]
    panel = f'<div class="panel list short">{"".join(rows)}</div>'
    bar = (f'<div class="selbar glass"><b>2 sélectionné(s)</b><span class="sp"></span>'
           + ''.join(f'<div class="cb glass sm">{svg(I[n],17)}</div>' for n in ['copy', 'scissors', 'dots', 'share'])
           + f'<div class="cb glass sm red">{svg(I["trash"],17)}</div><div class="okb">OK</div></div>')
    return page(tabs + head + panel + bar, 1, inline='Explorateur', leading=cb('drive'), trailing=cb('list'), fill=True)

# ---------- 3. Double panneau ----------
def dual():
    def pane(loc, crumb, rows, active):
        return (f'<div class="dloc">{svg(I["phone"],14)} {loc}</div>'
                f'<div class="phead sm"><div class="cb glass sm">{svg(I["chevl"],15)}</div><div class="cb glass sm dim">{svg(I["chev"],15)}</div>'
                f'<div class="crumb glass">{crumb}</div><div class="cb glass sm">{svg(I["dots"],15)}</div></div>'
                f'<div class="panel list {"act" if active else ""}">{"".join(rows)}</div>')
    top = pane("Sur l'iPhone", 'Sur l\'iPhone <span class="sep">›</span> <b>Travail</b>',
               [row(file_icon('xlsx', 32), 'Budget.xlsx', '110 ko', sel=True),
                row(file_icon('pdf', 32), 'Cahier_des_charges.pdf', '420 ko', sel=False),
                row(file_icon('docx', 32), 'Planning.docx', '34 ko', sel=False)], True)
    bot = pane("Sur l'iPhone", 'Sur l\'iPhone <span class="sep">›</span> <b>Projets</b>',
               [row(file_icon('json', 32), 'Architecture.json', '8 ko'),
                row(file_icon('pptx', 32), 'Présentation.pptx', '1,3 Mo'),
                row(file_icon('xlsx', 32), 'Roadmap.xlsx', '110 ko')], False)
    bar = '<div class="tbar">' + ''.join(
        f'<div class="tb glass {cls}"><div>{svg(I[n],20)}{"<span class=ar>↓</span>" if a else ""}</div><small>{l}</small></div>'
        for n, l, a, cls in [('copy', 'Copier', 1, ''), ('move', 'Déplacer', 1, ''), ('swap', 'Inverser', 0, ''), ('sync', 'Synchro.', 0, '')]) + '</div>'
    return page(f'<div class="dual">{top}{bot}</div>{bar}', 2, inline='Double panneau', trailing=cb('list'), fill=True)

# ---------- 4. Catégories ----------
def categories():
    data = [('documents', 6, '1,9 Mo'), ('images', 2, '4,8 Mo'), ('videos', 1, '12,8 Mo'), ('audio', 1, '3,1 Mo'),
            ('archives', 1, '4,3 Mo'), ('development', 1, '8 ko'), ('others', 0, '0 octet')]
    rows = ''.join(f'<div class="crow glass" style="--t:{CAT[c][2]}">{badge(c)}<div class="rt"><b>{CAT[c][0]}</b>'
                   f'<small>{n} {"fichiers" if n > 1 else "fichier"} • {s}</small></div><span class="chev">{svg(I["chev"],16)}</span></div>' for c, n, s in data)
    note = '<p class="note">Basé sur l\'analyse de 1 emplacement(s) autorisé(s), à l\'instant.</p>'
    return page(rows + note, 3, 'Catégories')

# ---------- 5. Nettoyage ----------
def cleaning():
    summ = (f'<div class="summ"><div class="seal">{svg(I["seal"],58, stroke="none")}</div><h2>Analyse terminée</h2>'
            f'<small>2,4 Mo récupérables en supprimant les doublons</small></div>')
    links = (f'<div class="group"><div class="gl">{ic("map",20,"#94e345")} Carte du stockage<span class="chev">{svg(I["chev"],14)}</span></div>'
             f'<div class="gl">{ic("clock",20,"#94e345")} Historique des nettoyages<span class="chev">{svg(I["chev"],14)}</span></div></div>')
    seg = '<div class="seg"><span class="on">&gt; 10 Mo</span><span>&gt; 50 Mo</span><span>&gt; 100 Mo</span><span>&gt; 1 Go</span></div>'
    big = (f'<div class="gh">{svg(I["drive"],14)} GROS FICHIERS • 12,8 MO</div><div class="group">{seg}'
           + row(file_icon('mp4'), 'Demo.mp4', '12,8 Mo • 20 déc. 2026 à 08:00', sel=False) + '</div>')
    dup = (f'<div class="gh">{svg(I["copy"],14)} DOUBLONS EXACTS (COPIES) • 2,4 MO</div><div class="group">'
           + row(file_icon('jpg'), 'Photo vacances.jpg', '2,4 Mo • 20 déc. 2026 à 08:00', sel=True) + '</div>')
    old = (f'<div class="gh">{svg(I["clock"],14)} FICHIERS NON MODIFIÉS DEPUIS 1 AN • 0 OCTET</div>'
           f'<div class="group"><div class="empty">Aucun élément</div></div>')
    btn = f'<div class="primary">{svg(I["sparkles"],20, stroke="none")} Libérer 2,4 Mo</div>'
    return page(summ + links + big + dup + old + btn, 4, 'Nettoyage', trailing=cb('list'))

# ---------- 6. Carte du stockage ----------
def storage_map():
    items = [('Téléchargements', 20.16, True), ('Personnel', 4.8, True), ('Projets', 1.378, True),
             ('Travail', 0.564, True), ('Notes.txt', 0.0012, False)]
    W, H = 353, 420
    rects = layout([(i, v) for i, (_, v, _) in enumerate(items)], (0, 0, W, H))
    def col(name, d):
        if not d: return '#4090fa'
        seed = 0
        for ch in name: seed = (seed * 31 + ord(ch)) % 1000
        import colorsys
        r, g, b = colorsys.hsv_to_rgb(0.36 + (seed % 100) / 100 * 0.16, 0.65, 0.62)  # Color(hue:saturation:brightness:)
        return '#%02x%02x%02x' % (round(r * 255), round(g * 255), round(b * 255))
    def fmt(v):
        return f'{v:.1f} Mo'.replace('.', ',') if v >= 1 else f'{v*1000:.0f} ko'.replace('.', ',')
    tiles = ''
    for i, (n, v, d) in enumerate(items):
        x, y, w, h = rects[i]
        x, y, w, h = x + 1.5, y + 1.5, w - 3, h - 3
        c = col(n, d)
        lab = (f'<div class="tl">{svg(I["folder"],12, stroke="none") if d else ""} {n}<small>{fmt(v)}</small></div>'
               if w > 60 and h > 34 else '')
        tiles += (f'<div class="tile" style="left:{x:.1f}px;top:{y:.1f}px;width:{max(0,w):.1f}px;height:{max(0,h):.1f}px;'
                  f'background:linear-gradient({c},{c}b3);border-radius:{min(8, w/4, h/4):.1f}px">{lab}</div>')
    crumb = '<div class="mcrumb glass"><b>Sur l\'iPhone</b><span class="sp"></span><span class="sec">26,9 Mo</span></div>'
    tm = f'<div class="panel tm" style="height:{H+8}px"><div class="tmi" style="width:{W}px;height:{H}px">{tiles}</div></div>'
    total = sum(v for _, v, _ in items)
    leg = '<div class="leg2">' + ''.join(
        f'<div><i style="background:{col(n,d)}"></i><span>{n}</span><span class="sp"></span><span class="sec">{v/total*100:.0f} %</span><b>{fmt(v)}</b></div>'
        for n, v, d in items) + '</div>'
    return page(crumb + tm + leg, 0, back='Carte du stockage', trailing=cb('drive'))

# ---------- 8. Vault verrouillé ----------
def vault_locked():
    feats = [('lock', "Chiffrement AES-256 de chaque fichier et de leurs noms, sur l'appareil."),
             ('faceid', "Clé gardée dans le trousseau, accessible seulement après Face ID."),
             ('timer', "Verrouillage automatique à la mise en arrière-plan et après inactivité."),
             ('cloudx', "Non sauvegardé dans iCloud : exportez ce que vous voulez conserver avant de changer d'appareil.")]
    body = (f'<div class="vlock"><div class="vshield glass tint-em">{ic("lockshield",64,"#94e345")}</div>'
            f'<h2 class="vt">AERO Vault</h2><small class="vs">Votre coffre est verrouillé.</small>'
            f'<div class="primary inline">{svg(I["faceid"],22)} Déverrouiller avec Face ID</div>'
            f'<div class="card glass vfeat">' + ''.join(f'<div>{ic(n,20,"#94e345")}<span>{t}</span></div>' for n, t in feats)
            + '</div></div>')
    return page(body, 0, back='AERO Vault')

# ---------- 9. Vault déverrouillé ----------
def vault_unlocked():
    head = (f'<div class="group vh">{ic("lockshield",20,"#94e345")} <span>3 élément(s) • 7,9 Mo</span>'
            f'<span class="sp"></span><small class="sec">Verrou : 5 min</small></div>')
    rows = [row(file_icon('pdf'), 'Contrat de bail.pdf', '1,2 Mo • 18 déc. 2026 à 14:32'),
            row(file_icon('zip'), 'Papiers identité.zip', '4,3 Mo • 12 déc. 2026 à 09:10'),
            row(file_icon('jpg'), 'Carte vitale.jpg', '2,4 Mo • 3 déc. 2026 à 19:45')]
    tb = cb('timer') + cb('plus') + cb('lock')
    return page(head + f'<div class="panel list">{"".join(rows)}</div>', 0, back='AERO Vault', trailing=tb)

SCREENS = {'01-accueil': home, '02-explorateur': explorer, '03-explorateur-selection': explorer_travail,
           '04-double-panneau': dual, '05-categories': categories, '06-nettoyage': cleaning, '07-carte-du-stockage': storage_map,
           '08-vault-verrouille': vault_locked, '09-vault-deverrouille': vault_unlocked}
for name, fn in SCREENS.items():
    open(f'{name}.html', 'w').write(fn())
print('ok', len(SCREENS))
