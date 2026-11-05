"""1024x500 feature graphics in the studio style (stadium + player cutout + logo), one per language."""
import os, sys
sys.argv = sys.argv[:1] + ['/dev/null', '/dev/null']
HERE = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(HERE, 'make_store_art.py')).read().split('made = 0')[0])
OUTROOT = os.path.join(HERE)
TXT = {'en-US': ('FOOTBALL CAREER', 'YOUR CHOICES. YOUR CAREER.'), 'pt-BR': ('CARREIRA NO FUTEBOL', 'SUAS ESCOLHAS. SUA CARREIRA.'),
       'es-419': ('CARRERA DE FÚTBOL', 'TUS DECISIONES. TU CARRERA.'), 'tr-TR': ('FUTBOL KARİYERİ', 'SENİN SEÇİMİN. SENİN KARİYERİN.')}
for lang, (sub, tag) in TXT.items():
    W, H = 1024, 500
    c = stadium(2048, 1000).resize((W, H), Image.LANCZOS)
    c = ImageEnhance.Brightness(c.convert('RGB')).enhance(0.85).convert('RGBA')
    shade = Image.new('RGBA', (W, H)); sd = ImageDraw.Draw(shade)
    for x in range(W): sd.line([(x, 0), (x, H)], fill=(4, 14, 10, int(215 * max(0, 1 - x / (W * 0.62)))))
    c.alpha_composite(shade)
    glow = Image.new('RGBA', (W, H)); ImageDraw.Draw(glow).ellipse((W * 0.52, H * 0.05, W * 1.02, H * 1.1), fill=(255, 190, 61, 80))
    c.alpha_composite(glow.filter(ImageFilter.GaussianBlur(60)))
    ph = int(H * 1.06); pw = int(CUT.width * ph / CUT.height)
    p = CUT.resize((pw, ph), Image.LANCZOS)
    c.alpha_composite(p, (int(W - pw - 4), int(H - ph + 30)))
    d = ImageDraw.Draw(c)
    fl = fit(d, 'PITCHBOUND', BLACK, 96, W * 0.52)
    d.text((60 + 4, 120 + 5), 'PITCHBOUND', font=fl, fill=(0, 0, 0, 150)); d.text((60, 120), 'PITCHBOUND', font=fl, fill=CHALK)
    y = 120 + fl.size * 1.08
    fs = fit(d, sub, BLACK, 34, W * 0.5); sw_ = d.textlength(sub, font=fs)
    d.rounded_rectangle((60, y, 60 + sw_ + 36, y + fs.size * 1.5), 10, fill=AMBER)
    d.text((60 + 18, y + fs.size * 0.75), sub, font=fs, fill=NIGHT, anchor='lm')
    y += fs.size * 1.5 + 26
    ft = fit(d, tag, BOLD, 30, W * 0.5)
    d.text((62, y), tag, font=ft, fill=CHALK)
    out = os.path.join(sys.argv[0] if False else HERE, '1-graphics' if lang == 'en-US' else os.path.join('7-translations', lang))
    os.makedirs(out, exist_ok=True)
    c.convert('RGB').save(os.path.join(out, 'feature-graphic-1024x500.png'), optimize=True)
print('ok')
