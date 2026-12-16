"""Frames 1.0.0 store screenshots: 8 per listing, captions in the listing's language, 1080x1920 (9:16).
Order (relaunch brief): 1-2 the animated deciding moment, then training, a choice with consequences, the transfer
window, the league table, the player card, "plays offline".
Usage: python3 frame_shots.py <moments stills dir> <store-shots dir (per locale)> <out dir>
"""
import sys, os, glob
from PIL import Image, ImageDraw, ImageFont, ImageFilter

STILLS, SHOTS, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
FONT = '/usr/share/fonts/opentype/inter/InterDisplay-Black.otf'
SUB = '/usr/share/fonts/opentype/inter/InterDisplay-SemiBold.otf'

# screen sources: ('moment', kind, frame) or ('ui', file stem)
SOURCES = [('moment', 'goal', None), ('moment', 'penalty', None), ('ui', '05-training-week'), ('ui', '05b-event'),
           ('ui', '04-season-end-offers'), ('ui', '07-league-table'), ('ui', '06-career-history'), ('ui', '08-upgrades')]

CAP = {
 'en-GB': ["TAKE THE DECISIVE SHOT", "WATCH IT HIT THE NET", "TRAIN LIKE A PRO", "EVERY CHOICE HAS A PRICE", "EARN YOUR BIG TRANSFER", "CLIMB FOUR DIVISIONS", "BECOME A LEGEND", "PLAYS OFFLINE"],
 'en-US': ["TAKE THE DECISIVE SHOT", "WATCH IT HIT THE NET", "TRAIN LIKE A PRO", "EVERY CHOICE HAS A PRICE", "EARN YOUR BIG TRANSFER", "CLIMB FOUR DIVISIONS", "BECOME A SOCCER LEGEND", "PLAYS OFFLINE"],
 'pt-BR': ["DÊ O CHUTE DECISIVO", "VEJA A BOLA NA REDE", "TREINE COMO UM PROFISSIONAL", "TODA ESCOLHA TEM UM PREÇO", "CONQUISTE A GRANDE TRANSFERÊNCIA", "SUBA QUATRO DIVISÕES", "VIRE UMA LENDA", "JOGUE OFFLINE"],
 'es-419': ["DA EL TIRO DECISIVO", "MÍRALA ENTRAR", "ENTRENA COMO UN PRO", "CADA DECISIÓN TIENE UN PRECIO", "GANA TU GRAN FICHAJE", "SUBE CUATRO DIVISIONES", "CONVIÉRTETE EN LEYENDA", "SE JUEGA OFFLINE"],
 'tr-TR': ["KRİTİK ŞUTU SEN AT", "TOPU AĞLARDA İZLE", "PROFESYONEL GİBİ ÇALIŞ", "HER SEÇİMİN BİR BEDELİ VAR", "BÜYÜK TRANSFERİNİ KAZAN", "DÖRT LİGİ TIRMAN", "EFSANE OL", "İNTERNETSİZ OYNA"],
 'id-ID': ["AMBIL TENDANGAN PENENTU", "LIHAT BOLA MENGOYAK JALA", "BERLATIH SEPERTI PRO", "SETIAP PILIHAN ADA HARGANYA", "RAIH TRANSFER BESARMU", "NAIKI EMPAT DIVISI", "JADILAH LEGENDA", "MAIN OFFLINE"],
 'fr-FR': ["PRENDS LA FRAPPE DÉCISIVE", "REGARDE-LA FAIRE TREMBLER LES FILETS", "ENTRAÎNE-TOI COMME UN PRO", "CHAQUE CHOIX A UN PRIX", "DÉCROCHE TON GRAND TRANSFERT", "GRIMPE QUATRE DIVISIONS", "DEVIENS UNE LÉGENDE", "JOUABLE HORS LIGNE"],
 'it-IT': ["CALCIA IL TIRO DECISIVO", "GUARDALA GONFIARE LA RETE", "ALLENATI DA PRO", "OGNI SCELTA HA UN PREZZO", "CONQUISTA IL GRANDE TRASFERIMENTO", "SCALA QUATTRO DIVISIONI", "DIVENTA UNA LEGGENDA", "SI GIOCA OFFLINE"],
 'de-DE': ["NIMM DEN ENTSCHEIDENDEN SCHUSS", "SIEH IHN IM NETZ EINSCHLAGEN", "TRAINIERE WIE EIN PROFI", "JEDE ENTSCHEIDUNG HAT IHREN PREIS", "HOL DIR DEN GROSSEN WECHSEL", "KLETTERE VIER LIGEN HOCH", "WERDE ZUR LEGENDE", "OFFLINE SPIELBAR"],
 'vi-VN': ["THỰC HIỆN CÚ SÚT QUYẾT ĐỊNH", "XEM BÓNG RUNG LƯỚI", "TẬP LUYỆN NHƯ CHUYÊN NGHIỆP", "MỌI LỰA CHỌN ĐỀU CÓ GIÁ", "GIÀNH VỤ CHUYỂN NHƯỢNG LỚN", "VƯỢT QUA BỐN HẠNG ĐẤU", "TRỞ THÀNH HUYỀN THOẠI", "CHƠI OFFLINE"],
}
# Play listing locale -> capture locale used for the in-game screens
CAPTURE = {'en-GB': 'en-GB', 'en-US': 'en-US', 'pt-BR': 'pt-BR', 'es-419': 'es-419', 'tr-TR': 'tr-TR', 'id-ID': 'id-ID',
           'fr-FR': 'fr-FR', 'it-IT': 'it-IT', 'de-DE': 'de-DE', 'vi-VN': 'vi-VN'}
W, H = 1080, 1920


def upper(t, lang):
    return t.replace('i', 'İ').upper() if lang == 'tr-TR' else t.upper()


def wrap(d, text, font, maxw):
    words, lines, cur = text.split(), [], ''
    for w in words:
        t = (cur + ' ' + w).strip()
        if d.textlength(t, font=font) <= maxw: cur = t
        else: lines.append(cur); cur = w
    lines.append(cur); return lines


def pick_moment(kind, cap_loc):
    """The burst frame with the most amber (the GOAL! banner) for 'goal', the latest-in-flight frame for 'penalty'."""
    fs = sorted(glob.glob(os.path.join(STILLS, f'{cap_loc}-{kind}-*.png'))) or sorted(glob.glob(os.path.join(STILLS, f'en-GB-{kind}-*.png')))
    if not fs: return None
    best, score = fs[0], -1
    for f in fs:
        im = Image.open(f).convert('RGB').resize((108, 240))
        px = im.get_flattened_data() if hasattr(im, 'get_flattened_data') else im.getdata()
        amber = sum(1 for r, g, b in px if r > 200 and 150 < g < 210 and b < 90)
        s = amber if kind == 'goal' else -abs(amber - 40)
        if s > score: best, score = f, s
    im = Image.open(best).convert('RGB')
    # crop to the key-moment card (everything that differs from the dark background), with a small margin
    small = im.resize((im.width // 4, im.height // 4))
    bgc = small.getpixel((small.width // 2, int(small.height * 0.06)))
    xs, ys = [], []
    for yy in range(int(small.height * 0.05), int(small.height * 0.95)):
        for xx in range(small.width):
            r, g, b = small.getpixel((xx, yy))
            if abs(r - bgc[0]) + abs(g - bgc[1]) + abs(b - bgc[2]) > 40: xs.append(xx); ys.append(yy)
    if xs:
        m = 6
        im = im.crop((max(0, (min(xs) - m) * 4), max(0, (min(ys) - m) * 4), min(im.width, (max(xs) + m) * 4), min(im.height, (max(ys) + m) * 4)))
        im.info['cropped'] = True
    return im


def frame(shot, caption, lang):
    bg = Image.new('RGB', (W, H), (7, 22, 15)); g = ImageDraw.Draw(bg)
    for y in range(H):
        t = y / H; g.line([(0, y), (W, y)], fill=(int(7 + 18 * (1 - t)), int(22 + 40 * (1 - t)), int(15 + 22 * (1 - t))))
    size = 86
    while True:
        font = ImageFont.truetype(FONT, size)
        lines = wrap(g, upper(caption, lang), font, W * 0.88)
        if len(lines) <= 2 or size <= 60: break
        size -= 4
    y = 80
    for ln in lines:
        w = g.textlength(ln, font=font); g.text(((W - w) / 2, y), ln, font=font, fill=(255, 190, 61)); y += int(size * 1.12)
    top = y + 40
    avail = H - top - 60
    s = shot.copy()
    # crop the status bar and the gesture bar of the raw capture (moment frames are already cropped to the card)
    if not shot.info.get('cropped'): s = s.crop((0, int(s.height * 0.035), s.width, int(s.height * 0.965)))
    sc = min(W * 0.84 / s.width, avail / s.height)
    s = s.resize((int(s.width * sc), int(s.height * sc)), Image.LANCZOS)
    r = 44; x = (W - s.width) // 2
    m = Image.new('L', s.size, 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, s.width - 1, s.height - 1), r, fill=255)
    sh = Image.new('L', (s.width + 80, s.height + 80), 0); ImageDraw.Draw(sh).rounded_rectangle((40, 50, s.width + 40, s.height + 50), r, fill=170)
    bg.paste((0, 0, 0), (x - 40, top - 40), sh.filter(ImageFilter.GaussianBlur(28)))
    bg.paste(s, (x, top), m)
    ImageDraw.Draw(bg).rounded_rectangle((x - 2, top - 2, x + s.width + 1, top + s.height + 1), r, outline=(255, 190, 61), width=4)
    return bg


made = 0
for lang, caps in CAP.items():
    cap_loc = CAPTURE[lang]
    out = os.path.join(OUT, lang); os.makedirs(out, exist_ok=True)
    for i, (src, caption) in enumerate(zip(SOURCES, caps), 1):
        if src[0] == 'moment':
            shot = pick_moment(src[1], cap_loc)
        else:
            f = os.path.join(SHOTS, cap_loc, src[1] + '.png')
            if not os.path.exists(f): f = os.path.join(SHOTS, 'en-GB', src[1] + '.png')
            shot = Image.open(f).convert('RGB') if os.path.exists(f) else None
        if shot is None: print('missing', lang, src); continue
        frame(shot, caption, lang).save(os.path.join(out, f'{i:02d}.png')); made += 1
print('made', made)
