"""Makes the README screenshot strip (screenshots.png and screenshots-dark.png in .github/assets).
Phone screenshots are looked up by file name in the folder A (the owner's uploads); change the
list `shots` to change the phones and their labels. Full-phone screenshots (2856 px tall) lose
their status bar. Run it, then copy the two PNGs to .github/assets.
"""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math,random
A='/mnt/user-data/attachments/acb66cc5-bad6-56ef-b299-f33085a6be40/'
shots=[("73359c2a","Home"),("3208e732","Unread"),("44fe4e14","Reading"),("817fd9ad","Triage"),
       ("bc9e723c","Podcasts"),("ce77c990","Filters"),("b9605675","Reading stats"),("36d83c22","Settings")]
FONT='/home/claude/briefyou/app/src/main/res/font/google_sans_flex.ttf'
def font(sz,w=650):
    f=ImageFont.truetype(FONT,sz)
    try: f.set_variation_by_axes([w,100,100,0] if False else [w])
    except Exception:
        try:
            axes=f.get_variation_axes(); f.set_variation_by_axes([{'Weight':w}.get(a.get('name',b'').decode() if isinstance(a.get('name'),bytes) else a.get('name'),a['default']) for a in axes])
        except Exception as e: pass
    return f
T={
 'dark':dict(bg=(29,27,32),b1=(79,55,139),b2=(70,42,52),b3=(54,50,62),pill=[(79,55,139),(99,59,72),(74,68,88)],pt=[(234,221,255),(255,216,228),(232,222,248)]),
 'light':dict(bg=(247,242,250),b1=(234,221,255),b2=(255,216,228),b3=(232,222,248),pill=[(208,188,255),(239,184,200),(204,194,220)],pt=[(33,0,93),(49,17,29),(29,25,43)]),
}
def blob(d,cx,cy,r,col,k=9,amp=.08,rot=0):
    pts=[(cx+r*(1+amp*math.cos(k*t+rot))*math.cos(t),cy+r*(1+amp*math.cos(k*t+rot))*math.sin(t)) for t in [i*2*math.pi/240 for i in range(240)]]
    d.polygon(pts,fill=col)

def frame(fn,w):
    im=Image.open(A+fn+"-image.png").convert("RGB")
    if im.height==2856: im=im.crop((0,135,im.width,im.height))  # the status bar
    im=im.crop((0,0,im.width,min(im.height,int(im.width*2.18))))
    h=int(im.height*w/im.width); im=im.resize((w,h),Image.LANCZOS)
    r=int(w*0.11); pad=int(w*0.028)
    out=Image.new("RGBA",(w+2*pad,h+2*pad),(0,0,0,0))
    d=ImageDraw.Draw(out)
    d.rounded_rectangle([0,0,out.width-1,out.height-1],radius=r+pad,fill=(8,8,10,255))
    m=Image.new("L",im.size,0); ImageDraw.Draw(m).rounded_rectangle([0,0,im.width-1,im.height-1],radius=r,fill=255)
    out.paste(im,(pad,pad),m)
    return out
def make(mode):
    c=T[mode]; W=1800; cols=4; pw=360; gx=(W-cols*(pw+20))//(cols+1)
    frames=[frame(f,pw) for f,_ in shots]
    rowh=max(fr.height for fr in frames)
    H=2*(rowh+110)+90
    img=Image.new("RGBA",(W,H),c['bg']+(255,)); d=ImageDraw.Draw(img)
    blob(d,150,200,330,c['b1']+(255,),rot=1); blob(d,1650,H-250,380,c['b2']+(255,),k=7,rot=2); blob(d,900,H//2,300,c['b3']+(255,),k=6,rot=0.5)
    img=img.filter(ImageFilter.GaussianBlur(0)) 
    d=ImageDraw.Draw(img)
    lab=font(34,650)
    for i,((f,name),fr) in enumerate(zip(shots,frames)):
        col=i%cols; row=i//cols
        x=gx+col*(pw+20+gx)-10; y=50+row*(rowh+130)+(40 if col%2 else 0)
        img.alpha_composite(fr,(x,y))
        tw=d.textlength(name,font=lab); px=x+(fr.width-tw)/2-26; py=y+fr.height+18
        d.rounded_rectangle([px,py,px+tw+52,py+62],radius=31,fill=c['pill'][i%3]+(255,))
        d.text((px+26,py+9),name,font=lab,fill=c['pt'][i%3]+(255,))
    return img
for mode,name in (('dark','screenshots-dark.png'),('light','screenshots.png')):
    im=make(mode); im.save(name); print(name,im.size)
