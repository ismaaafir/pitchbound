"""Store screenshots: raw in-game captures (store-out/<locale>/*.png) -> 1080x1920 slides with a caption.
Order (brief): 3 moments, transfer offer, national team, trophy cabinet, league table, "full career free, offline".
usage: python3 compose_shots.py <raw_dir_with_locale_folders> <out_dir> [goal_frame_ms]
"""
import json, os, sys, glob
from PIL import Image, ImageDraw, ImageFont, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
CAP = json.load(open(os.path.join(HERE, 'captions.json')))
FONT = os.path.join(HERE, '..', '..', 'app', 'src', 'main', 'res', 'font', 'display_black.otf')
W, H = 1080, 1920
BG = [(13, 92, 232), (13, 92, 232), (13, 92, 232), (14, 120, 64), (196, 40, 40), (226, 160, 0), (14, 120, 64), (13, 92, 232)]

def lang(loc): return loc.split('-')[0]

def fit_font(draw, text, maxw, size):
    while size > 30:
        f = ImageFont.truetype(FONT, size)
        if all(draw.textlength(l, font=f) <= maxw for l in text.split('\n')): return f
        size -= 4
    return ImageFont.truetype(FONT, size)

def wrap(draw, text, font, maxw):
    out = []
    for para in text.split('\n'):
        line = ''
        for w in para.split(' '):
            t = (line + ' ' + w).strip()
            if draw.textlength(t, font=font) <= maxw: line = t
            else: out.append(line); line = w
        out.append(line)
    return out

def slide(raw, caption, bg, big=False):
    img = Image.new('RGB', (W, H), bg)
    # soft light from the top
    glow = Image.new('L', (W, H), 0); gd = ImageDraw.Draw(glow); gd.ellipse((-300, -700, W + 300, 700), fill=90)
    img = Image.composite(Image.new('RGB', (W, H), (255, 255, 255)), img, glow.filter(ImageFilter.GaussianBlur(120)))
    d = ImageDraw.Draw(img)
    size = 112 if big else 84
    f = ImageFont.truetype(FONT, size)
    lines = wrap(d, caption, f, W - 120)
    while len(lines) > (3 if big else 2) or any(d.textlength(l, font=f) > W - 120 for l in lines):
        size -= 4; f = ImageFont.truetype(FONT, size); lines = wrap(d, caption, f, W - 120)
    lh = int(size * 1.12)
    top = 90 if not big else 160
    for i, l in enumerate(lines):
        d.text((W / 2, top + i * lh), l, font=f, fill='white', anchor='ma')
    cap_bottom = top + len(lines) * lh
    # the phone screen, rounded, with a shadow; cropped at the bottom edge like a device rising into view
    shot = Image.open(raw).convert('RGB')
    sw = 860 if not big else 760
    sh = int(shot.height * sw / shot.width)
    shot = shot.resize((sw, sh), Image.LANCZOS)
    y = cap_bottom + (50 if not big else 90)
    x = (W - sw) // 2
    mask = Image.new('L', (sw, sh), 0); ImageDraw.Draw(mask).rounded_rectangle((0, 0, sw, sh), 48, fill=255)
    shadow = Image.new('L', (W, H), 0); ImageDraw.Draw(shadow).rounded_rectangle((x, y + 18, x + sw, y + sh + 18), 48, fill=110)
    img = Image.composite(Image.new('RGB', (W, H), (0, 0, 0)), img, shadow.filter(ImageFilter.GaussianBlur(28)))
    frame = Image.new('RGB', (sw + 24, sh + 24), (18, 18, 22)); fm = Image.new('L', frame.size, 0)
    ImageDraw.Draw(fm).rounded_rectangle((0, 0, sw + 24, sh + 24), 60, fill=255)
    img.paste(frame, (x - 12, y - 12), fm)
    img.paste(shot, (x, y), mask)
    return img

def main():
    raw_root, out_root = sys.argv[1], sys.argv[2]
    goal_ms = sys.argv[3] if len(sys.argv) > 3 else '1600'
    for loc in sorted(os.listdir(raw_root)):
        src = os.path.join(raw_root, loc)
        if not os.path.isdir(src): continue
        cap = CAP[lang(loc)]
        g = lambda pat: (sorted(glob.glob(os.path.join(src, pat))) or [None])[0]
        moments = sorted(glob.glob(os.path.join(src, 'm[0-9]-*.png')))
        goal = g(f'goal-{goal_ms}.png')
        order = [goal or (moments[2] if len(moments) > 2 else None)] + moments[:2]
        order += [g('04-offer.png'), g('05-national.png'), g('06-trophies.png'), g('07-league.png'), g('08-week.png')]
        os.makedirs(os.path.join(out_root, loc), exist_ok=True)
        missing = []
        for i, raw in enumerate(order):
            if raw is None: missing.append(i + 1); continue
            slide(raw, cap[i], BG[i], big=(i == 7)).save(os.path.join(out_root, loc, f'{i + 1:02d}.png'))
        print(loc, 'missing slides:', missing or 'none')

if __name__ == '__main__':
    main()
