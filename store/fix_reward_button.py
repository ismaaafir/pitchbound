"""Store-capture helper: UI tests run with no ad SDK, so reward buttons render in their 'not available' state.
This repaints such a button in its normal ready look (amber border, '▶  LABEL'), exactly as the app draws it
when a video ad is loaded (WeekScreen.RewardButton). Usage: fix_reward_button.py <in.png> <out.png> <label> <density, e.g. 2.625>"""
import sys
from PIL import Image, ImageDraw, ImageFont
import numpy as np
LINE=np.array([0x24,0x50,0x3A]); AMBER=(0xFF,0xBE,0x3D)
FONT="/home/claude/pitchbound/app/src/main/res/font/body_bold.otf"
def find(im):
    a=np.asarray(im.convert("RGB")).astype(int)
    m=(np.abs(a-LINE).sum(2)<40)
    H,W=m.shape
    rows=[y for y in range(H) if m[y].sum()>W*0.45]
    # group consecutive rows into lines
    lines=[];
    for y in rows:
        if lines and y-lines[-1][-1]<=1: lines[-1].append(y)
        else: lines.append([y])
    out=[]
    for i in range(len(lines)-1):
        t,b=lines[i][0],lines[i+1][-1]
        h=b-t
        if not (40<h<200): continue
        xs=np.where(m[lines[i][0]])[0]; x0,x1=xs.min(),xs.max()
        inner=a[t+6:b-6,x0+20:x1-20]
        dim=(np.abs(inner-np.array([0xAF,0xC0,0xB2])).sum(2)<60).sum()
        if dim>50: out.append((x0,t,x1,b))
    return out
def fix(src,dst,label,dens):
    im=Image.open(src).convert("RGB"); boxes=find(im)
    # reward buttons are 54dp tall and the widest outlined boxes on screen
    boxes=[bx for bx in boxes if abs((bx[3]-bx[1])-54*dens)<=6]
    if boxes:
        w=max(bx[2]-bx[0] for bx in boxes); boxes=[bx for bx in boxes if bx[2]-bx[0]==w]
    d=ImageDraw.Draw(im)
    for (x0,t,x1,b) in boxes:
        s=dens
        x0-=round(14*s); x1+=round(14*s)  # the straight top edge starts ~14dp in (16dp corner radius)
        bw=max(2,round(2*s)); r=round(16*s)
        bg=im.getpixel(((x0+x1)//2, t+bw+4))
        d.rounded_rectangle((x0-2,t-2,x1+2,b+2),radius=r,fill=bg)
        d.rounded_rectangle((x0,t,x1,b),radius=r,outline=AMBER,width=bw)
        txt="▶  "+label; fs=round(16*s)
        f=ImageFont.truetype(FONT,fs)
        while d.textlength(txt,font=f)>(x1-x0)-2*round(24*s) and fs>8: fs-=1; f=ImageFont.truetype(FONT,fs)
        # ▶ glyph may be missing from Inter subset: draw it as a triangle
        tw=d.textlength("   "+label,font=f); tri=fs*0.75; total=tri+tw
        cx=(x0+x1)/2; cy=(t+b)/2; sx=cx-total/2
        d.polygon([(sx,cy-tri/2),(sx,cy+tri/2),(sx+tri*0.87,cy)],fill=AMBER)
        d.text((sx+tri,cy),"   "+label,font=f,fill=AMBER,anchor="lm")
    im.save(dst); return len(boxes)
if __name__=="__main__": print(fix(sys.argv[1],sys.argv[2],sys.argv[3],float(sys.argv[4])))
