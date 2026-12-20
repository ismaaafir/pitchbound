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
    shot = shot.crop((0, 0 if moment else int(sh * 0.042), sw, sh))  # match screens hide the status bar already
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
    if moment:
        img.paste(shot, (0, band - 12))  # match screens start below the slant so the team names stay whole
    else:
        # menu screens sit as a phone card on the slide colour: lighter, with room around them
        cw = int(W * 0.88); ch = int(shot.height * cw / W)
        card = shot.resize((cw, ch), Image.LANCZOS)
        x0 = (W - cw) // 2; y0 = band - 10
        sh_ = Image.new('L', (W, H), 0); ImageDraw.Draw(sh_).rounded_rectangle((x0 + 10, y0 + 22, x0 + cw + 10, y0 + ch + 40), 56, fill=150)
        img.paste(Image.new('RGB', (W, H), (0, 0, 0)), (0, 0), sh_.filter(ImageFilter.GaussianBlur(26)))
        frame = Image.new('L', (cw + 28, ch + 28), 0); ImageDraw.Draw(frame).rounded_rectangle((0, 0, cw + 27, ch + 27), 62, fill=255)
        img.paste(Image.new('RGB', (cw + 28, ch + 28), (14, 18, 22)), (x0 - 14, y0 - 14), frame)
        m = Image.new('L', (cw, ch), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, cw - 1, ch - 1), 50, fill=255)
        img.paste(card, (x0, y0), m)
    mask = Image.new('L', (W, band), 0); ImageDraw.Draw(mask).polygon([(0, 0), (W, 0), (W, band - 70), (0, band)], fill=255)
    img.paste(band_img(bg, band), (0, 0), mask)
    ImageDraw.Draw(img).line([(0, band), (W, band - 70)], fill=(255, 255, 255), width=6)
    if hero_side:
        caption_text(img, caption, 0, band, big, cx=(W * 0.36 if hero_side == 'right' else W * 0.64), maxw=int(W * 0.64))
    else:
        caption_text(img, caption, 0, band, big)
    return img


GRID_LABELS = json.load(open(os.path.join(HERE, 'grid_labels.json'), encoding='utf-8'))


def grid_slide(raws, caption, bg, labels=None):
    """Four different match moments in a 2 x 2 grid under the caption: the variety at a glance."""
    img = Image.new('RGB', (W, H), bg)
    band = 400
    top = band - 40; gap = 14
    cw = (W - gap * 3) // 2; ch = (H - top - gap * 3) // 2
    for k, raw in enumerate(raws[:4]):
        shot = Image.open(raw).convert('RGB'); sw, sh = shot.size
        # the action: from just above the goal to below the player
        crop = shot.crop((0, int(sh * 0.2), sw, int(sh * 0.86)))
        r = max(cw / crop.width, ch / crop.height)
        crop = crop.resize((int(crop.width * r), int(crop.height * r)), Image.LANCZOS)
        ox = (crop.width - cw) // 2; oy = (crop.height - ch) // 2
        crop = crop.crop((ox, oy, ox + cw, oy + ch))
        m = Image.new('L', (cw, ch), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, cw - 1, ch - 1), 34, fill=255)
        x = gap + (k % 2) * (cw + gap); y = top + gap + (k // 2) * (ch + gap)
        img.paste(crop, (x, y), m)
        d = ImageDraw.Draw(img)
        d.rounded_rectangle((x, y, x + cw - 1, y + ch - 1), 34, outline=(255, 255, 255), width=5)
        if labels:
            f = ImageFont.truetype(FONT, 44); t = labels[k]
            while d.textlength(t, font=f) > cw - 60 and f.size > 26: f = ImageFont.truetype(FONT, f.size - 2)
            tw = d.textlength(t, font=f)
            d.rounded_rectangle((x + 18, y + ch - 86, x + 18 + tw + 36, y + ch - 22), 22, fill=(10, 16, 12))
            d.text((x + 36, y + ch - 54), t, font=f, fill=(255, 213, 74), anchor='lm')
    mask = Image.new('L', (W, band), 0); ImageDraw.Draw(mask).polygon([(0, 0), (W, 0), (W, band - 70), (0, band)], fill=255)
    img.paste(band_img(bg, band), (0, 0), mask)
    ImageDraw.Draw(img).line([(0, band), (W, band - 70)], fill=(255, 255, 255), width=6)
    caption_text(img, caption, 0, band, False)
    return img


def best_goal_frame(g, tag):
    """The film frame where the GOAL word is fully up: the most gold lettering in the middle of the screen."""
    import glob
    best, score = None, -1
    cands = []
    for ms in (1600, 1900, 2200, 2500, 2800, 3100, 3400, 3800, 4100, 4400, 4700):
        path = g(f'{tag}-{ms}.png')
        if not path: continue
        im = Image.open(path).convert('RGB'); w, h = im.size
        band = im.crop((0, int(h * 0.38), w, int(h * 0.62))).resize((w // 8, int(h * 0.24) // 8))
        n = sum(1 for (r, gg, b) in (band.get_flattened_data() if hasattr(band, "get_flattened_data") else band.getdata()) if r > 225 and 180 < gg < 235 and b < 120)
        cands.append((ms, path, n))
        if n > score: best, score = path, n
    # the latest frame that still has most of the word: by then the scorer's name is in the ribbon
    late = [p for (ms, p, n) in cands if n >= score * 0.75]
    if late: best = late[-1]
    return best if score > 20 else None


ILLUSTRATED = {'plane': 'sam_sky', 'pump': 'sam_fistpump', 'arms': 'sam_stand', 'slide': 'sam_kneeslide'}


def recolor_kit(im, kit):
    """The illustrated player's royal-blue kit repainted in the club colour shown on that screen (shading kept)."""
    import colorsys
    import numpy as np
    k = kit.strip('#'); kr, kg, kb = int(k[0:2], 16) / 255, int(k[2:4], 16) / 255, int(k[4:6], 16) / 255
    kh, ks, kv = colorsys.rgb_to_hsv(kr, kg, kb)
    a = np.asarray(im.convert('RGBA')).astype(np.float32) / 255
    r, g, b, al = a[..., 0], a[..., 1], a[..., 2], a[..., 3]
    mx = a[..., :3].max(-1); mn = a[..., :3].min(-1); sat = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1e-6), 0)
    blue = (b > r + 0.15) & (b > g + 0.08) & (sat > 0.35)
    v = mx / 0.85                                    # the kit's light tone is about 0.85 bright
    out = a.copy()
    for i, c in enumerate((kr, kg, kb)):
        out[..., i] = np.where(blue, np.clip(c * v, 0, 1), a[..., i])
    return Image.fromarray((out * 255).astype('uint8'), 'RGBA')


def hero_art(pose, kit):
    f = os.path.join(HERE, 'art', ILLUSTRATED.get(pose, '') + '.png')
    if pose in ILLUSTRATED and os.path.exists(f):
        im = Image.open(f).convert('RGBA')
        return recolor_kit(im, kit) if kit else im
    return hero_drawn(pose, kit)


def hero_drawn(pose, kit):
    """The drawn player in the club's kit (rendered once per kit by tools/store/HeroCutouts.kt), else the stock art."""
    cp = os.environ.get('HERO_CP')
    if kit and cp:
        d = f'/tmp/cut-{kit.strip("#").lower()}'
        if not os.path.exists(os.path.join(d, pose + '.png')):
            import subprocess
            subprocess.run(['java', '-cp', cp, 'HeroCutoutsKt', kit, d], capture_output=True)
        f = os.path.join(d, pose + '.png')
        if os.path.exists(f):
            im = Image.open(f).convert('RGBA'); return im.crop(im.getbbox())
    return Image.open(os.path.join(HERE, 'art', pose + '.png')).convert('RGBA')


def with_hero(img, pose, side, kit=None):
    """The player (same look as the icon and the trailer) leaning out of the caption band onto the screen."""
    art = hero_art(pose, kit)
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
        # 1: the mechanic (aiming with live odds), 2: the payoff (a goal), 3: four different moments at once
        aim = moments[0] if moments else None
        # four visibly different moments, drawn by the game's renderer (tools/store/GridFrames.kt)
        gdir = os.environ.get('GRID_DIR', '/tmp/grid')
        grid = [os.path.join(gdir, f + '.png') for f in ('free_kick', 'corner_header', 'penalty', 'last_ditch')]
        grid = grid if all(os.path.exists(x) for x in grid) else []
        order = [aim, goal or (moments[2] if len(moments) > 2 else None), grid or None]
        order += [g('04-offer.png'), g('05-national.png'), g('06-trophies.png'), (g('09-league.png') or g('07-league.png')), (g('07-life.png') or g('08-week.png'))]  # brief: league rankings 7th; the life gallery backs the last slide
        os.makedirs(os.path.join(out_root, loc), exist_ok=True)
        missing = []
        for i, raw in enumerate(order):
            if raw is None: missing.append(i + 1); continue
            side = ('right' if i % 2 else 'left') if 3 <= i <= 6 else None
            capi = [0, 8, 2][i] if i < 3 else i    # "You take the shot" over the aim, "Score. Replay. Share." over the goal
            if i == 2:
                im = grid_slide(raw, cap[capi], BG[i], GRID_LABELS.get(lang(loc), GRID_LABELS['en']))
            else:
                im = slide(raw, cap[capi], BG[i], big=(i == 7), moment=((0.06, 0.235) if i == 1 else (0.2, 0.26)) if i < 2 else None, hero_side=side)
            if side:
                kf = os.path.splitext(raw)[0] + '.kit'
                kit = open(kf).read().strip() if os.path.exists(kf) else None
                im = with_hero(im, ['plane', 'pump', 'arms', 'slide'][i - 3], side, kit)
            im.save(os.path.join(out_root, loc, f'{i + 1:02d}.png'))
        print(loc, 'missing slides:', missing or 'none')

if __name__ == '__main__':
    main()
