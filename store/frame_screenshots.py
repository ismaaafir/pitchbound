"""Frames raw emulator captures into Play Store screenshots with a headline band.
Usage: python3 store/frame_screenshots.py <device-out/shots dir> <output dir>
Produces <out>/<lang>/<size>/NN.png for en-US, pt-BR, es-419, tr-TR at phone / tab7 / tab10 sizes (all 9:16).
"""
import sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter
SRC, OUT = sys.argv[1], sys.argv[2]
BLACK = '/usr/share/fonts/opentype/inter/InterDisplay-Black.otf'
ORDER = ['02b-aim', '02-key-moment', '04-season-end-offers', '05b-event', '07-league-table', '08-upgrades', '06-career-history', '03-match-result']
HEAD = {
 'en-US': ["YOUR SHOT. YOUR CAREER.", "SEE THE ODDS. TAKE THE CHANCE.", "CLUBS WANT TO SIGN YOU.", "EVERY ANSWER HAS A PRICE.", "FROM 4TH DIVISION TO THE TOP.", "TRAIN 6 SKILLS.", "18 SEASONS. ONE LEGEND.", "WIN THE BIG GAMES."],
 'pt-BR': ["SEU CHUTE. SUA CARREIRA.", "VEJA AS CHANCES. ARRISQUE.", "CLUBES QUEREM VOCÊ.", "TODA RESPOSTA TEM UM PREÇO.", "DA 4ª DIVISÃO AO TOPO.", "TREINE 6 HABILIDADES.", "18 TEMPORADAS. UMA LENDA.", "VENÇA OS JOGOS GRANDES."],
 'es-419': ["TU TIRO. TU CARRERA.", "MIRA LAS PROBABILIDADES. ARRIESGA.", "LOS CLUBES TE QUIEREN.", "CADA RESPUESTA TIENE UN PRECIO.", "DE 4ª DIVISIÓN A LA CIMA.", "ENTRENA 6 HABILIDADES.", "18 TEMPORADAS. UNA LEYENDA.", "GANA LOS PARTIDOS GRANDES."],
 'tr-TR': ["SENİN ŞUTUN. SENİN KARİYERİN.", "ŞANSINI GÖR. RİSKİ AL.", "KULÜPLER SENİ İSTİYOR.", "HER CEVABIN BİR BEDELİ VAR.", "4. LİGDEN ZİRVEYE.", "6 YETENEK GELİŞTİR.", "18 SEZON. TEK EFSANE.", "BÜYÜK MAÇLARI KAZAN."],
 'id': ["TENDANGANMU. KARIERMU.", "LIHAT PELUANG. AMBIL RISIKO.", "KLUB INGIN MEREKRUTMU.", "SETIAP JAWABAN ADA HARGANYA.", "DARI DIVISI 4 KE PUNCAK.", "LATIH 6 SKILL.", "18 MUSIM. SATU LEGENDA.", "MENANGKAN LAGA BESAR."],
}
SIZES = {'phone': (1080, 1920), 'tab7': (1080, 1920), 'tab10': (1440, 2560)}

def wrap(d, text, font, maxw):
    words, lines, cur = text.split(), [], ''
    for w in words:
        t = (cur + ' ' + w).strip()
        if d.textlength(t, font=font) <= maxw: cur = t
        else: lines.append(cur); cur = w
    lines.append(cur); return lines

def upper(text, lang):
    if lang == 'tr-TR': text = text.replace('i', 'İ')  # Turkish dotted capital I
    return text.upper()

def frame(shot, headline, size, lang='en-US'):
    W, H = size
    bg = Image.new('RGB', (W, H), (7, 22, 15))
    g = ImageDraw.Draw(bg)
    for y in range(H):  # subtle floodlight gradient
        t = y / H; g.line([(0, y), (W, y)], fill=(int(7 + 18 * (1 - t)), int(22 + 40 * (1 - t)), int(15 + 22 * (1 - t))))
    font = ImageFont.truetype(BLACK, int(W * 0.078))
    lines = wrap(g, upper(headline, lang), font, W * 0.88)
    y = int(H * 0.045)
    for ln in lines:
        w = g.textlength(ln, font=font); g.text(((W - w) / 2, y), ln, font=font, fill=(255, 190, 61)); y += int(W * 0.092)
    top = y + int(H * 0.02)
    avail_h = H - top - int(H * 0.03)
    s = shot.copy()
    scale = min(W * 0.86 / s.width, avail_h / s.height)
    s = s.resize((int(s.width * scale), int(s.height * scale)), Image.LANCZOS)
    r = int(W * 0.04)
    m = Image.new('L', s.size, 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, s.width - 1, s.height - 1), r, fill=255)
    x = (W - s.width) // 2
    shadow = Image.new('L', (s.width + 80, s.height + 80), 0)
    ImageDraw.Draw(shadow).rounded_rectangle((40, 50, s.width + 40, s.height + 50), r, fill=170)
    bg.paste((0, 0, 0), (x - 40, top - 40), shadow.filter(ImageFilter.GaussianBlur(28)))
    bg.paste(s, (x, top), m)
    ImageDraw.Draw(bg).rounded_rectangle((x - 2, top - 2, x + s.width + 1, top + s.height + 1), r, outline=(255, 190, 61), width=3)
    return bg

made = 0
for lang, heads in HEAD.items():
    for size_name, size in SIZES.items():
        src_dir = os.path.join(SRC, size_name)
        if not os.path.isdir(src_dir): continue
        out_dir = os.path.join(OUT, lang, size_name); os.makedirs(out_dir, exist_ok=True)
        n = 0
        for i, name in enumerate(ORDER):
            p = os.path.join(src_dir, name + '.png')
            if not os.path.exists(p):  # same 9:16 UI at another size (e.g. a key moment that only happened in one run)
                alts = [os.path.join(SRC, o, name + '.png') for o in SIZES if os.path.exists(os.path.join(SRC, o, name + '.png'))]
                if not alts: continue
                p = alts[0]
            n += 1
            frame(Image.open(p).convert('RGB'), heads[i], size, lang).save(os.path.join(out_dir, f'{n:02d}.png'), optimize=True)
            made += 1
print('framed', made)
