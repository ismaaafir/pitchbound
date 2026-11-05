"""Studio-style Play Store screenshots for Pitchbound.
Usage: python3 store/make_store_art.py <raw shots dir with phone/tab7/tab10> <out dir>
Writes <out>/<lang>/<size>/01..08.png (01 = key art, 02-08 = framed gameplay) for en-US, pt-BR, es-419, tr-TR.
"""
import sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageEnhance

HERE = os.path.dirname(os.path.abspath(__file__))
SRC, OUT = sys.argv[1], sys.argv[2]
CUT = Image.open(os.path.join(HERE, 'art', 'player_cut.png')).convert('RGBA')
BLACK = '/usr/share/fonts/opentype/inter/InterDisplay-Black.otf'
BOLD = '/usr/share/fonts/opentype/inter/Inter-Bold.otf'
SEMI = '/usr/share/fonts/opentype/inter/Inter-SemiBold.otf'
AMBER = (255, 190, 61); AMBER_D = (224, 138, 0); CHALK = (244, 241, 230); NIGHT = (7, 22, 15)
SIZES = {'phone': (1080, 1920), 'tab7': (1080, 1920), 'tab10': (1440, 2560)}
RAW = ['01-career-choice', '02-key-moment', '03-match-result', '04-season-end-offers', '06-career-history', '07-league-table', '08-upgrades']

T = {
 'en-US': dict(sub='FOOTBALL CAREER', tag=['YOUR CHOICES.', 'YOUR CAREER.'], usp=['Train every week', 'Take the decisive shot', 'Earn your dream transfer'], badge='18 SEASONS · 4 DIVISIONS', s=[
   ('EVERY CHOICE MATTERS', 'SEE THE PRICE', 'BEFORE YOU CHOOSE', 'EFFECTS SHOWN FIRST'),
   ('KEY MOMENTS', 'TAKE THE', 'DECISIVE SHOT', 'SEE YOUR ODDS'),
   ('MATCHDAY', 'WIN THE', 'BIG GAMES', 'RATINGS · GOALS · BONUSES'),
   ('TRANSFER WINDOW', 'EARN YOUR', 'DREAM TRANSFER', 'OFFERS FROM BIGGER CLUBS'),
   ('YOUR LEGACY', 'BUILD A', 'LEGEND', '18 SEASONS'),
   ('PROMOTION RACE', 'CLIMB FOUR', 'DIVISIONS', '24 CLUBS'),
   ('UPGRADES', 'TRAIN. UPGRADE.', 'RISE.', 'TRAINER · PHYSIO · AGENT')]),
 'pt-BR': dict(sub='CARREIRA NO FUTEBOL', tag=['SUAS ESCOLHAS.', 'SUA CARREIRA.'], usp=['Treine toda semana', 'Decida o lance', 'Conquiste a transferência'], badge='18 TEMPORADAS · 4 DIVISÕES', s=[
   ('CADA ESCOLHA CONTA', 'VEJA O PREÇO', 'ANTES DE ESCOLHER', 'EFEITOS MOSTRADOS ANTES'),
   ('LANCES DECISIVOS', 'DECIDA O', 'LANCE', 'VEJA SUAS CHANCES'),
   ('DIA DE JOGO', 'VENÇA OS', 'JOGOS GRANDES', 'NOTAS · GOLS · BÔNUS'),
   ('JANELA DE TRANSFERÊNCIAS', 'CONQUISTE A', 'GRANDE TRANSFERÊNCIA', 'PROPOSTAS DE CLUBES MAIORES'),
   ('SEU LEGADO', 'VIRE UMA', 'LENDA', '18 TEMPORADAS'),
   ('BRIGA PELO ACESSO', 'SUBA QUATRO', 'DIVISÕES', '24 CLUBES'),
   ('MELHORIAS', 'TREINE. EVOLUA.', 'BRILHE.', 'PREPARADOR · FISIO · EMPRESÁRIO')]),
 'es-419': dict(sub='CARRERA DE FÚTBOL', tag=['TUS DECISIONES.', 'TU CARRERA.'], usp=['Entrena cada semana', 'Define la jugada', 'Logra tu gran fichaje'], badge='18 TEMPORADAS · 4 DIVISIONES', s=[
   ('CADA DECISIÓN CUENTA', 'MIRA EL PRECIO', 'ANTES DE ELEGIR', 'EFECTOS VISIBLES ANTES'),
   ('JUGADAS CLAVE', 'DEFINE LA', 'JUGADA', 'MIRA TUS PROBABILIDADES'),
   ('DÍA DE PARTIDO', 'GANA LOS', 'PARTIDOS GRANDES', 'NOTAS · GOLES · BONOS'),
   ('MERCADO DE FICHAJES', 'LOGRA TU', 'GRAN FICHAJE', 'OFERTAS DE CLUBES MAYORES'),
   ('TU LEGADO', 'CONVIÉRTETE EN', 'LEYENDA', '18 TEMPORADAS'),
   ('LUCHA POR EL ASCENSO', 'SUBE CUATRO', 'DIVISIONES', '24 CLUBES'),
   ('MEJORAS', 'ENTRENA. MEJORA.', 'BRILLA.', 'ENTRENADOR · FISIO · AGENTE')]),
 'tr-TR': dict(sub='FUTBOL KARİYERİ', tag=['SENİN SEÇİMİN.', 'SENİN KARİYERİN.'], usp=['Her hafta antrenman yap', 'Kararı sen ver', 'Hayalindeki transferi yap'], badge='18 SEZON · 4 LİG', s=[
   ('HER SEÇİM ÖNEMLİ', 'BEDELİNİ GÖR', 'SEÇMEDEN ÖNCE', 'ETKİLER ÖNCEDEN GÖRÜNÜR'),
   ('KRİTİK ANLAR', 'KARARI', 'SEN VER', 'ŞANSINI GÖR'),
   ('MAÇ GÜNÜ', 'BÜYÜK MAÇLARI', 'KAZAN', 'REYTİNG · GOL · PRİM'),
   ('TRANSFER DÖNEMİ', 'HAYALİNDEKİ', 'TRANSFER', 'BÜYÜK KULÜPLERDEN TEKLİF'),
   ('EFSANEN', 'KENDİ', 'EFSANENİ YAZ', '18 SEZON'),
   ('ŞAMPİYONLUK YARIŞI', 'DÖRT LİGİ', 'TIRMAN', '24 KULÜP'),
   ('GELİŞİM', 'ANTRENMAN. GELİŞİM.', 'ZAFER.', 'ANTRENÖR · FİZYO · MENAJER')]),
}

def font(path, size): return ImageFont.truetype(path, int(size))

def fit(draw, text, path, size, maxw):
    f = font(path, size)
    while draw.textlength(text, font=f) > maxw and size > 20:
        size -= 2; f = font(path, size)
    return f

def stadium(W, H):
    """Procedural floodlit stadium at night: sky, light towers and beams, crowd bokeh, striped pitch."""
    import random
    rnd = random.Random(7)
    img = Image.new('RGBA', (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):  # sky -> stands
        t = y / H
        col = tuple(int(a + (b - a) * min(1, t / 0.6)) for a, b in zip((5, 14, 12), (14, 38, 26)))
        d.line([(0, y), (W, y)], fill=col + (255,))
    # pitch in perspective
    top = int(H * 0.60)
    for i in range(14):
        y0 = top + (H - top) * (i / 14) ** 1.35; y1 = top + (H - top) * ((i + 1) / 14) ** 1.35
        c = (24, 104, 52) if i % 2 == 0 else (20, 92, 46)
        d.polygon([(-W * 0.3 * (y0 - top) / (H - top), y0), (W + W * 0.3 * (y0 - top) / (H - top), y0),
                   (W + W * 0.3 * (y1 - top) / (H - top), y1), (-W * 0.3 * (y1 - top) / (H - top), y1)], fill=c + (255,))
    lw = max(3, int(W / 300))
    d.line([(0, top + 4), (W, top + 4)], fill=(230, 240, 230, 140), width=lw)
    d.ellipse((W * 0.18, H * 0.72, W * 0.82, H * 0.9), outline=(230, 240, 230, 110), width=lw)
    d.line([(W * 0.5, top + 4), (W * 0.5, H)], fill=(230, 240, 230, 90), width=lw)
    # stands + crowd bokeh
    d.rectangle((0, int(H * 0.42), W, top), fill=(9, 22, 18, 255))
    bok = Image.new('RGBA', (W, H)); bd = ImageDraw.Draw(bok)
    for _ in range(int(W * 1.2)):
        x = rnd.uniform(0, W); y = rnd.uniform(H * 0.43, top - 6); r = rnd.uniform(1.5, 4.5) * W / 1080
        col = rnd.choice([(255, 220, 160), (255, 255, 255), (255, 190, 61), (120, 200, 255)])
        bd.ellipse((x - r, y - r, x + r, y + r), fill=col + (rnd.randint(40, 140),))
    img.alpha_composite(bok.filter(ImageFilter.GaussianBlur(W / 900)))
    # light towers + beams
    beams = Image.new('RGBA', (W, H)); bm = ImageDraw.Draw(beams)
    for cx, cy in ((0.1, 0.1), (0.9, 0.1), (0.32, 0.03), (0.68, 0.03)):
        x, y = W * cx, H * cy
        bm.polygon([(x - W * 0.03, y), (x + W * 0.03, y), (W * 0.5 + (cx - 0.5) * W * 0.4, top), (W * 0.5 + (cx - 0.5) * W * 1.4, top)], fill=(255, 236, 190, 26))
    img.alpha_composite(beams.filter(ImageFilter.GaussianBlur(W / 40)))
    lights = Image.new('RGBA', (W, H)); ld = ImageDraw.Draw(lights)
    for cx, cy in ((0.1, 0.1), (0.9, 0.1), (0.32, 0.03), (0.68, 0.03)):
        x, y = W * cx, H * cy
        ld.ellipse((x - W * 0.16, y - W * 0.12, x + W * 0.16, y + W * 0.12), fill=(255, 220, 150, 90))
        for k in range(3):
            for j in range(4):
                rx = x + (j - 1.5) * W * 0.018; ry = y + (k - 1) * W * 0.016; rr = W * 0.006
                ld.ellipse((rx - rr, ry - rr, rx + rr, ry + rr), fill=(255, 255, 245, 255))
    img.alpha_composite(lights.filter(ImageFilter.GaussianBlur(W / 200)))
    return img

_BG = {}
def background(W, H, blur=6, dark=0.62):
    key = (W, H, blur, dark)
    if key not in _BG:
        bg = stadium(W, H).filter(ImageFilter.GaussianBlur(blur * W / 1080))
        bg = ImageEnhance.Brightness(bg.convert('RGB')).enhance(dark).convert('RGBA')
        over = Image.new('RGBA', (W, H)); od = ImageDraw.Draw(over)
        for y in range(int(H * 0.45)):  # darker top for the headline
            od.line([(0, y), (W, y)], fill=(4, 14, 10, int(150 * (1 - y / (H * 0.45)))))
        _BG[key] = Image.alpha_composite(bg, over)
    return _BG[key].copy()

def rounded_mask(size, r):
    m = Image.new('L', size, 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), r, fill=255); return m

def shadow(canvas, box, r, blur, alpha=170, offset=(0, 30)):
    x0, y0, x1, y1 = box
    sh = Image.new('RGBA', canvas.size); ImageDraw.Draw(sh).rounded_rectangle((x0 + offset[0], y0 + offset[1], x1 + offset[0], y1 + offset[1]), r, fill=(0, 0, 0, alpha))
    canvas.alpha_composite(sh.filter(ImageFilter.GaussianBlur(blur)))

def chip(canvas, text, cx, cy, s):
    d = ImageDraw.Draw(canvas)
    f = font(BLACK, 34 * s)
    tw = d.textlength(text, font=f); h = int(84 * s); w = int(tw + 92 * s)
    x0, y0 = int(cx - w / 2), int(cy - h / 2)
    shadow(canvas, (x0, y0, x0 + w, y0 + h), h // 2, 18 * s, 160, (0, int(12 * s)))
    pill = Image.new('RGBA', (w, h)); pd = ImageDraw.Draw(pill)
    for y in range(h): pd.line([(0, y), (w, y)], fill=tuple(int(AMBER[i] + (AMBER_D[i] - AMBER[i]) * y / h) for i in range(3)) + (255,))
    canvas.paste(pill, (x0, y0), rounded_mask((w, h), h // 2))
    d.text((x0 + w / 2, y0 + h / 2 + 2 * s), text, font=f, fill=NIGHT, anchor='mm')

def headline(canvas, eyebrow, white, amber, s, top):
    W = canvas.width; d = ImageDraw.Draw(canvas)
    fe = font(BOLD, 34 * s)
    # eyebrow with letter spacing
    spaced = '  '.join(eyebrow.split(' ')); ew = d.textlength(spaced, font=fe)
    d.text(((W - ew) / 2, top), spaced, font=fe, fill=AMBER)
    d.line([((W - ew) / 2 - 70 * s, top + 22 * s), ((W - ew) / 2 - 20 * s, top + 22 * s)], fill=AMBER, width=int(4 * s))
    d.line([((W + ew) / 2 + 20 * s, top + 22 * s), ((W + ew) / 2 + 70 * s, top + 22 * s)], fill=AMBER, width=int(4 * s))
    y = top + 70 * s
    for text, col in ((white, CHALK), (amber, AMBER)):
        f = fit(d, text, BLACK, 112 * s, W * 0.9)
        d.text((W / 2 + 3 * s, y + 5 * s), text, font=f, fill=(0, 0, 0, 120), anchor='ma')
        d.text((W / 2, y), text, font=f, fill=col, anchor='ma')
        y += f.size * 1.02
    return y

def phone(canvas, shot, top, s):
    W, H = canvas.size
    sw = int(W * 0.74); sh_ = int(shot.height * sw / shot.width)
    screen = shot.resize((sw, sh_), Image.LANCZOS).convert('RGBA')
    bez = int(22 * s); r = int(70 * s)
    x0 = (W - sw) // 2 - bez; y0 = int(top); x1 = x0 + sw + 2 * bez; y1 = y0 + sh_ + 2 * bez
    shadow(canvas, (x0, y0, x1, y1), r, 40 * s, 200, (0, int(36 * s)))
    body = Image.new('RGBA', (x1 - x0, y1 - y0)); bd = ImageDraw.Draw(body)
    bd.rounded_rectangle((0, 0, body.width - 1, body.height - 1), r, fill=(16, 18, 18, 255))
    bd.rounded_rectangle((2, 2, body.width - 3, body.height - 3), r - 2, outline=(90, 96, 92, 255), width=max(2, int(3 * s)))
    canvas.alpha_composite(body, (x0, y0))
    canvas.paste(screen, (x0 + bez, y0 + bez), rounded_mask((sw, sh_), r - bez))
    # glass highlight
    hl = Image.new('RGBA', (sw, sh_)); ImageDraw.Draw(hl).polygon([(0, 0), (sw * 0.55, 0), (0, sh_ * 0.35)], fill=(255, 255, 255, 14))
    canvas.alpha_composite(hl, (x0 + bez, y0 + bez))
    return (x0, y0, x1, y1)

def gameplay(lang, idx, shot, size):
    W, H = size; s = W / 1080
    eyebrow, white, amber, callout = T[lang]['s'][idx]
    c = background(W, H)
    bottom = headline(c, eyebrow, white, amber, s, 96 * s)
    box = phone(c, shot, bottom + 86 * s, s)
    chip(c, callout, W / 2, box[1] + 4 * s, s)
    return c.convert('RGB')

def key_art(lang, size):
    W, H = size; s = W / 1080; t = T[lang]
    c = background(W, H, blur=1, dark=0.9)
    # player, big, bottom
    pw = int(W * 1.18); ph = int(CUT.height * pw / CUT.width)
    p = CUT.resize((pw, ph), Image.LANCZOS)
    glow = Image.new('RGBA', c.size); ImageDraw.Draw(glow).ellipse((W * 0.05, H * 0.42, W * 0.95, H * 0.98), fill=(255, 190, 61, 90))
    c.alpha_composite(glow.filter(ImageFilter.GaussianBlur(120 * s)))
    sh = Image.new('RGBA', c.size); sh.paste((0, 0, 0, 170), (int(W * 0.5 - pw / 2 + 20 * s), int(H - ph - 130 * s)), p.split()[3])
    c.alpha_composite(sh.filter(ImageFilter.GaussianBlur(30 * s)))
    c.alpha_composite(p, (int(W * 0.5 - pw / 2), int(H - ph - 150 * s)))
    # bottom fade so the USP panel reads
    fade = Image.new('RGBA', c.size); fd = ImageDraw.Draw(fade)
    for y in range(int(H * 0.78), H):
        a = int(235 * (y - H * 0.78) / (H * 0.22)); fd.line([(0, y), (W, y)], fill=(7, 22, 15, a))
    c.alpha_composite(fade)
    d = ImageDraw.Draw(c)
    # logo block
    fl = fit(d, 'PITCHBOUND', BLACK, 170 * s, W * 0.88)
    d.text((W / 2 + 5 * s, 112 * s + 7 * s), 'PITCHBOUND', font=fl, fill=(0, 0, 0, 140), anchor='ma')
    d.text((W / 2, 112 * s), 'PITCHBOUND', font=fl, fill=CHALK, anchor='ma')
    y = 112 * s + fl.size * 1.0
    fs = fit(d, t['sub'], BLACK, 58 * s, W * 0.8)
    sw_ = d.textlength(t['sub'], font=fs)
    d.rounded_rectangle(((W - sw_) / 2 - 30 * s, y, (W + sw_) / 2 + 30 * s, y + fs.size * 1.45), int(16 * s), fill=AMBER)
    d.text((W / 2, y + fs.size * 0.72), t['sub'], font=fs, fill=NIGHT, anchor='mm')
    y += fs.size * 1.45 + 34 * s
    for line in t['tag']:
        ft = fit(d, line, BLACK, 74 * s, W * 0.9)
        d.text((W / 2, y), line, font=ft, fill=CHALK, anchor='ma'); y += ft.size * 1.05
    # USPs + badge on a dark glass card at the bottom
    fu = font(BOLD, 44 * s)
    yb = H - 330 * s
    card = (int(70 * s), int(yb - 44 * s), int(W - 70 * s), int(H - 60 * s))
    reg = c.crop(card).filter(ImageFilter.GaussianBlur(18 * s))
    reg = Image.alpha_composite(reg, Image.new('RGBA', reg.size, (7, 22, 15, 190)))
    c.paste(reg, card[:2], rounded_mask(reg.size, int(36 * s)))
    d = ImageDraw.Draw(c)
    d.rounded_rectangle(card, int(36 * s), outline=(255, 190, 61, 120), width=int(2 * s))
    maxw = max(d.textlength(u, font=fu) for u in t['usp'])
    x = (W - maxw) / 2 + 30 * s
    for u in t['usp']:
        d.ellipse((x - 64 * s, yb + 4 * s, x - 24 * s, yb + 44 * s), fill=AMBER)
        d.line([(x - 54 * s, yb + 24 * s), (x - 46 * s, yb + 33 * s), (x - 33 * s, yb + 15 * s)], fill=NIGHT, width=int(6 * s))
        d.text((x, yb), u, font=fu, fill=CHALK); yb += 70 * s
    fb = font(BOLD, 30 * s); bw = d.textlength(t['badge'], font=fb)
    d.rounded_rectangle(((W - bw) / 2 - 26 * s, yb + 14 * s, (W + bw) / 2 + 26 * s, yb + 70 * s), int(28 * s), outline=AMBER, width=int(3 * s))
    d.text((W / 2, yb + 42 * s), t['badge'], font=fb, fill=AMBER, anchor='mm')
    return c.convert('RGB')

made = 0
LANGS = os.environ.get('LANGS', ','.join(T)).split(',')
ONLY = os.environ.get('SIZES', ','.join(SIZES)).split(',')
for lang in LANGS:
    for size_name, size in [(k, v) for k, v in SIZES.items() if k in ONLY]:
        out = os.path.join(OUT, lang, size_name); os.makedirs(out, exist_ok=True)
        key_art(lang, size).save(os.path.join(out, '01.png'), optimize=True); made += 1
        n = 1
        for i, name in enumerate(RAW):
            cand = [os.path.join(SRC, size_name, name + '.png')] + [os.path.join(SRC, o, name + '.png') for o in SIZES]
            p = next((c for c in cand if os.path.exists(c)), None)
            if not p: continue
            n += 1
            gameplay(lang, i, Image.open(p).convert('RGB'), size).save(os.path.join(out, f'{n:02d}.png'), optimize=True); made += 1
print('made', made)
