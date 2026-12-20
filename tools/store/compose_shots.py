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
BG = [(13, 92, 232), (214, 40, 40), (13, 92, 232), (14, 128, 64), (196, 40, 40), (226, 150, 0), (14, 128, 64), (13, 92, 232)]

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

def caption_text(img, caption, top_y, band_h, big, cx=W / 2, maxw=W - 110):
    d = ImageDraw.Draw(img)
    size = 120 if big else 92
    f = ImageFont.truetype(FONT, size)
    lines = wrap(d, caption, f, maxw)
    while len(lines) > (3 if big else 2) or any(d.textlength(l, font=f) > maxw for l in lines):
        size -= 4; f = ImageFont.truetype(FONT, size); lines = wrap(d, caption, f, maxw)
    lh = int(size * 1.1)
    top = top_y + max(20, (band_h - 70 - len(lines) * lh) // 2 + 6)
    for i, l in enumerate(lines):
        d.text((cx + 4, top + i * lh + 5), l, font=f, fill=(0, 0, 0), anchor='ma')
        d.text((cx, top + i * lh), l, font=f, fill='white', anchor='ma')


def band_img(bg, band):
    bandimg = Image.new('RGB', (W, band), bg)
    light = Image.new('L', (W, band), 0); ImageDraw.Draw(light).ellipse((-200, -band, W + 200, band), fill=60)
    return Image.composite(Image.new('RGB', (W, band), (255, 255, 255)), bandimg, light.filter(ImageFilter.GaussianBlur(80)))


def slide(raw, caption, bg, big=False, moment=False, hero_side=None):
    """Full-bleed real screens, no device frame, status bar cropped off.
    Screens: a coloured caption band with a slanted edge on top, the screen below.
    Moments: the screen fills the slide from the top (score and odds stay visible) and the caption sits on a
    slanted ribbon over the crowd, where nothing of the game is hidden."""
    img = Image.new('RGB', (W, H), bg)
    shot = Image.open(raw).convert('RGB')
    sw, sh = shot.size
    shot = shot.crop((0, 0 if moment else int(sh * 0.035), sw, sh))  # match screens hide the status bar already
    shot = shot.resize((W, int(shot.height * W / sw)), Image.LANCZOS)
    if moment:
        # the crowd between the score band and the action is cut out (a seamless strip of fans), so the
        # score, the odds or the verdict, the goal and the player all fit under the caption band
        a, b = moment
        s0 = int(shot.height * a); s1 = int(shot.height * b)
        cut = Image.new('RGB', (W, shot.height - (s1 - s0)))
        cut.paste(shot.crop((0, 0, W, s0)), (0, 0)); cut.paste(shot.crop((0, s1, W, shot.height)), (0, s0))
        shot = cut
    band = 520 if big else 400
    img.paste(shot, (0, band - 70))
    mask = Image.new('L', (W, band), 0); ImageDraw.Draw(mask).polygon([(0, 0), (W, 0), (W, band - 70), (0, band)], fill=255)
    img.paste(band_img(bg, band), (0, 0), mask)
    ImageDraw.Draw(img).line([(0, band), (W, band - 70)], fill=(255, 255, 255), width=6)
    if hero_side:
        caption_text(img, caption, 0, band, big, cx=(W * 0.36 if hero_side == 'right' else W * 0.64), maxw=int(W * 0.64))
    else:
        caption_text(img, caption, 0, band, big)
    return img


def best_goal_frame(g, tag):
    """The film frame where the GOAL word is fully up: the most gold lettering in the middle of the screen."""
    import glob
    best, score = None, -1
    for ms in (1600, 1900, 2200, 2500, 2800, 3100, 3400, 3800, 4100, 4400, 4700):
        path = g(f'{tag}-{ms}.png')
        if not path: continue
        im = Image.open(path).convert('RGB'); w, h = im.size
        band = im.crop((0, int(h * 0.38), w, int(h * 0.62))).resize((w // 8, int(h * 0.24) // 8))
        n = sum(1 for (r, gg, b) in (band.get_flattened_data() if hasattr(band, "get_flattened_data") else band.getdata()) if r > 225 and 180 < gg < 235 and b < 120)
        if n > score: best, score = path, n
    return best if score > 20 else None


def with_hero(img, pose, side):
    """The player (same look as the icon and the trailer) leaning out of the caption band onto the screen."""
    art = Image.open(os.path.join(HERE, 'art', pose + '.png')).convert('RGBA')
    h = 350; art = art.resize((int(art.width * h / art.height), h), Image.LANCZOS)
    x = W - art.width - 20 if side == 'right' else 20
    img.paste(art, (x, 24), art)  # inside the caption band, clear of the screen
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
        goal = best_goal_frame(g, 'goal') if goal_ms == 'auto' else g(f'goal-{goal_ms}.png')
        goalb = best_goal_frame(g, 'goalb') if goal_ms == 'auto' else g(f'goalb-{goal_ms}.png')
        order = [goal or (moments[2] if len(moments) > 2 else None), moments[0] if moments else None, goalb or (moments[1] if len(moments) > 1 else None)]
        order += [g('04-offer.png'), g('05-national.png'), g('06-trophies.png'), (g('07-life.png') or g('07-league.png')), g('08-week.png')]
        os.makedirs(os.path.join(out_root, loc), exist_ok=True)
        missing = []
        for i, raw in enumerate(order):
            if raw is None: missing.append(i + 1); continue
            side = ('right' if i % 2 else 'left') if 3 <= i <= 6 else None
            im = slide(raw, cap[i], BG[i], big=(i == 7), moment=((0.06, 0.235) if (i == 0 or (i == 2 and goalb)) else (0.165, 0.245)) if i < 3 else None, hero_side=side)
            if side: im = with_hero(im, ['plane', 'pump', 'arms', 'slide'][i - 3], side)
            im.save(os.path.join(out_root, loc, f'{i + 1:02d}.png'))
        print(loc, 'missing slides:', missing or 'none')

if __name__ == '__main__':
    main()
