#!/usr/bin/env python3
"""Gera TODAS as texturas procedurais do Arcane Legacy (emblemas, ícones, sigilos, itens, chefes, partículas)."""
import math, random, os, json
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "arcane_legacy", "textures")
def out(path): 
    p = os.path.join(ROOT, path); os.makedirs(os.path.dirname(p), exist_ok=True); return p

CLASSES = {
 "infernal":(0xFF5A1A,0xFFC247), "tempestade":(0x55D8FF,0xF5FBFF), "abismo":(0x7A2CFF,0xD29BFF), "glacial":(0xAEEBFF,0xFFFFFF),
 "natureza":(0x4CD964,0xC6FF8A), "divino":(0xFFE27A,0xFFFFFF), "cosmico":(0xFF4FD8,0x6D7BFF), "sanguineo":(0xC8102E,0xFF6B6B)}
ORDER = list(CLASSES.keys())
def rgb(c): return ((c>>16)&255,(c>>8)&255,c&255)
def mix(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
def dark(c,f): return tuple(int(v*f) for v in c)

# ---------- utilidades de desenho em coordenadas unitárias ----------
class Cv:
    def __init__(self, size, ss=4):
        self.n=size; self.ss=ss; self.N=size*ss
        self.im=Image.new("RGBA",(self.N,self.N),(0,0,0,0)); self.d=ImageDraw.Draw(self.im)
    def P(self,x,y,cx=0,cy=0,r=1): 
        return ((cx+x*r+1)/2*self.N, (cy+y*r+1)/2*self.N)
    def poly(self,pts,fill,cx=0,cy=0,r=1,outline=None,w=0):
        pp=[self.P(x,y,cx,cy,r) for x,y in pts]; self.d.polygon(pp,fill=fill,outline=outline)
        if outline and w: self.d.line(pp+[pp[0]],fill=outline,width=int(w*self.N))
    def line(self,a,b,fill,w,cx=0,cy=0,r=1):
        self.d.line([self.P(*a,cx,cy,r),self.P(*b,cx,cy,r)],fill=fill,width=max(1,int(w*self.N)))
    def circle(self,x,y,rad,fill=None,outline=None,w=0.02):
        a=self.P(x-rad,y-rad); b=self.P(x+rad,y+rad)
        self.d.ellipse([a,b],fill=fill,outline=outline,width=max(1,int(w*self.N)) if outline else 0)
    def ellipse_pts(self,cx,cy,rx,ry,rot=0,n=64,a0=0,a1=2*math.pi):
        pts=[]
        for i in range(n+1):
            t=a0+(a1-a0)*i/n; x=rx*math.cos(t); y=ry*math.sin(t)
            pts.append((cx+x*math.cos(rot)-y*math.sin(rot), cy+x*math.sin(rot)+y*math.cos(rot)))
        return pts
    def path(self,pts,fill,w):
        self.d.line([self.P(*p) for p in pts],fill=fill,width=max(1,int(w*self.N)),joint="curve")
    def done(self,blur=0):
        im=self.im
        if blur: pass
        return im.resize((self.n,self.n),Image.LANCZOS)

def glow_of(im, radius, strength=1.0):
    g=im.filter(ImageFilter.GaussianBlur(radius))
    a=g.split()[3].point(lambda v:min(255,int(v*strength))); g.putalpha(a); return g

# ---------- glifos por classe ----------
def glyph(cv, cls, cx, cy, r, col, acc):
    hi=acc+(255,); main=col+(255,); dk=dark(col,0.45)+(255,)
    if cls=="infernal":
        outer=[(0,-1),(.22,-.55),(.5,-.2),(.58,.25),(.4,.72),(0,1),(-.4,.72),(-.58,.25),(-.46,-.1),(-.3,.12),(-.24,-.35)]
        cv.poly(outer,main,cx,cy,r,outline=dk,w=0.03)
        cv.poly([(0,-.15),(.2,.25),(.26,.55),(0,.82),(-.26,.55),(-.2,.25)],hi,cx,cy,r)
        cv.poly([(0,.2),(.1,.5),(0,.7),(-.1,.5)],(255,255,255,255),cx,cy,r)
    elif cls=="tempestade":
        b=[(0.28,-1),(-0.42,0.12),(-0.04,0.12),(-0.28,1),(0.46,-0.26),(0.06,-0.26),(0.52,-1)]
        cv.poly(b,main,cx,cy,r,outline=dk,w=0.03)
        cv.poly([(0.3,-.85),(-.22,.08),(.08,.08),(-.1,.7),(.3,-.2),(0,-.2),(.38,-.85)],hi,cx,cy,r)
    elif cls=="abismo":
        pts=cv.ellipse_pts(0,0,1,1,n=80,a0=math.radians(60),a1=math.radians(300))
        inner=cv.ellipse_pts(0.35,0,0.78,0.86,n=80,a0=math.radians(300),a1=math.radians(60)+0)
        # crescente = círculo grande menos círculo deslocado
        pts=[]; 
        for i in range(61):
            t=math.radians(70+220*i/60); pts.append((math.cos(t),math.sin(t)))
        for i in range(61):
            t=math.radians(290-220*i/60); pts.append((0.38+0.8*math.cos(t),0.8*math.sin(t)))
        cv.poly(pts,main,cx,cy,r,outline=dk,w=0.03)
        # olho
        cv.poly(cv.ellipse_pts(0.32,0,0.4,0.2),hi,cx,cy,r)
        cv.poly(cv.ellipse_pts(0.32,0,0.09,0.2),(20,0,40,255),cx,cy,r)
        cv.poly(cv.ellipse_pts(-.45,-.55,0.07,0.07,n=12),(255,255,255,255),cx,cy,r)
    elif cls=="glacial":
        for k in range(6):
            a=math.radians(60*k+90); ux,uy=math.cos(a),math.sin(a); px_,py_=-uy,ux
            cv.line((0,0),(ux,uy),main,0.07,cx,cy,r)
            for t,l in ((.45,.34),(.72,.24)):
                bx,by=ux*t,uy*t
                for s in (-1,1):
                    cv.line((bx,by),(bx+(ux*.5+px_*s*.8)*l,by+(uy*.5+py_*s*.8)*l),hi,0.05,cx,cy,r)
        cv.circle(cx and 0 or 0,0,0.0)
        cv.poly(cv.ellipse_pts(0,0,.16,.16,n=6),hi,cx,cy,r)
    elif cls=="natureza":
        leaf=[]; 
        for i in range(41):
            t=-1+2*i/40; leaf.append((t*0.95, -0.6*(1-t*t)**0.8))
        for i in range(41):
            t=1-2*i/40; leaf.append((t*0.95, 0.6*(1-t*t)**0.8))
        rot=math.radians(-40); leaf=[(x*math.cos(rot)-y*math.sin(rot), x*math.sin(rot)+y*math.cos(rot)) for x,y in leaf]
        cv.poly(leaf,main,cx,cy,r,outline=dk,w=0.03)
        cv.line((-.7,.7),(.7,-.7),hi,0.05,cx,cy,r)
        for t in (-.3,0,.3):
            bx,by=t*.7,-t*.7
            cv.line((bx,by),(bx+.28,by+.28),hi,0.035,cx,cy,r); cv.line((bx,by),(bx-.28,by-.28),hi,0.035,cx,cy,r)
        cv.line((-.7,.7),(-.98,.98),dk,0.07,cx,cy,r)
    elif cls=="divino":
        star=[]
        for i in range(16):
            rad=1 if i%2==0 else 0.42; a=math.radians(i*22.5-90); star.append((rad*math.cos(a),rad*math.sin(a)))
        cv.poly(star,main,cx,cy,r,outline=dk,w=0.025)
        cv.poly(cv.ellipse_pts(0,0,.4,.4,n=40),hi,cx,cy,r)
        cv.poly(cv.ellipse_pts(0,0,.2,.2,n=30),(255,255,255,255),cx,cy,r)
    elif cls=="cosmico":
        cv.poly(cv.ellipse_pts(0,0,.5,.5,n=60),main,cx,cy,r,outline=dk,w=0.03)
        cv.poly(cv.ellipse_pts(-.12,-.15,.28,.2,rot=-.5,n=30),mix(col,(255,255,255),0.45)+(255,),cx,cy,r)
        ring=cv.ellipse_pts(0,0,1,.3,rot=math.radians(-25),n=80)
        cv.path([(cv.P(x,y,cx,cy,r)[0]/cv.N*2-1,cv.P(x,y,cx,cy,r)[1]/cv.N*2-1) for x,y in ring],hi,0.07)
        for sx,sy,sr in ((.8,-.7,.09),(-.85,.5,.07),(.6,.75,.06),(-.6,-.8,.05)):
            cv.poly([(sx,sy-sr*2),(sx+sr*.5,sy-sr*.5),(sx+sr*2,sy),(sx+sr*.5,sy+sr*.5),(sx,sy+sr*2),(sx-sr*.5,sy+sr*.5),(sx-sr*2,sy),(sx-sr*.5,sy-sr*.5)],(255,255,255,255),cx,cy,r)
    elif cls=="sanguineo":
        drop=[(0,-1)]
        for i in range(0,41):
            a=math.radians(-150+ (i/40)*(360-60)+ 0); 
        drop=[(0,-1),(.18,-.6),(.42,-.15),(.55,.2),(.5,.5),(.3,.8),(0,.95),(-.3,.8),(-.5,.5),(-.55,.2),(-.42,-.15),(-.18,-.6)]
        cv.poly(drop,main,cx,cy,r,outline=dk,w=0.03)
        cv.poly(cv.ellipse_pts(-.2,.3,.1,.22,rot=.3,n=20),hi,cx,cy,r)
        # presas
        cv.poly([(-.2,.1),(-.1,.1),(-.15,.4)],(255,240,240,255),cx,cy,r); cv.poly([(.2,.1),(.1,.1),(.15,.4)],(255,240,240,255),cx,cy,r)

def disc_bg(cv, col, acc, ring=True):
    n=cv.N; 
    arr=np.zeros((n,n,4),dtype=np.uint8)
    yy,xx=np.mgrid[0:n,0:n]; d=np.sqrt(((xx-n/2)/(n/2))**2+((yy-n/2)/(n/2))**2)
    base=np.array(dark(col,0.12)); edge=np.array(dark(col,0.55))
    t=np.clip(d,0,1)[...,None]
    c=base*(1-t**2)+edge*(t**2)
    arr[...,:3]=c.astype(np.uint8); arr[...,3]=(d<=0.98).astype(np.uint8)*255
    img=Image.fromarray(arr,"RGBA"); cv.im.alpha_composite(img)
    if ring:
        cv.circle(0,0,0.96,outline=acc+(255,),w=0.035); cv.circle(0,0,0.88,outline=col+(200,),w=0.015)

def compose_glow(cv, rad, strength=1.4):
    g=glow_of(cv.im, rad*cv.ss/4, strength)
    base=Image.new("RGBA",cv.im.size,(0,0,0,0)); base.alpha_composite(g); base.alpha_composite(cv.im); cv.im=base; cv.d=ImageDraw.Draw(cv.im)

def make_emblem(name):
    col,acc=map(rgb,CLASSES[name]); cv=Cv(128,4)
    disc_bg(cv,col,acc)
    # runas na borda
    rnd=random.Random(name)
    for i in range(48):
        a=2*math.pi*i/48; l=0.07 if i%4 else 0.12
        cv.line((math.cos(a)*(0.88),math.sin(a)*0.88),(math.cos(a)*(0.88-l),math.sin(a)*(0.88-l)),col+(220,),0.012)
    layer=Cv(128,4); glyph(layer,name,0,0,0.58,col,acc)
    compose_glow(layer,10,1.3)
    cv.im.alpha_composite(layer.im)
    cv.im.alpha_composite(Image.new("RGBA",cv.im.size,(0,0,0,0)))
    img=cv.done(); img.save(out(f"gui/emblem/{name}.png"))
    return img

def make_icon(name, slot):
    col,acc=map(rgb,CLASSES[name]); cv=Cv(64,4)
    disc_bg(cv,col,acc, ring=True)
    L=Cv(64,4)
    gold=(255,214,92)
    if slot==0:
        for k,(y0,w) in enumerate(((-.3,.05),(0,.07),(.3,.05))): L.line((-.9,y0),(-.35,y0),col+(200,),w)
        glyph(L,name,0.18,0,0.52,col,acc)
    elif slot==1:
        for rr,w in ((.82,.05),(.66,.035)):
            L.path(cv.ellipse_pts(0,0,rr,rr,n=40,a0=math.radians(-40),a1=math.radians(120)),acc+(230,),w)
            L.path(cv.ellipse_pts(0,0,rr,rr,n=40,a0=math.radians(140),a1=math.radians(300)),acc+(230,),w)
        glyph(L,name,0,0,0.46,col,acc)
    elif slot==2:
        L.path(cv.ellipse_pts(0,.38,.82,.28,n=60),acc+(240,),0.045)
        L.path(cv.ellipse_pts(0,.38,.55,.18,n=60),col+(220,),0.03)
        for i in range(10):
            a=2*math.pi*i/10; L.line((math.cos(a)*.82,.38+math.sin(a)*.28),(math.cos(a)*.9,.38+math.sin(a)*.32),acc+(255,),0.03)
        glyph(L,name,0,-.12,0.44,col,acc)
    elif slot==3:
        hexa=[(.84*math.cos(math.radians(60*i+30)),.84*math.sin(math.radians(60*i+30))) for i in range(6)]
        L.path(hexa+[hexa[0]],acc+(255,),0.045)
        hexb=[(.7*math.cos(math.radians(60*i+30)),.7*math.sin(math.radians(60*i+30))) for i in range(6)]
        L.path(hexb+[hexb[0]],col+(200,),0.02)
        glyph(L,name,0,0,0.38,col,acc)
        for i in range(3):
            a=math.radians(120*i-30); L.circle(math.cos(a)*.6,math.sin(a)*.6,0.06,fill=(255,255,255,255))
    else:
        for i in range(12):
            a=math.radians(30*i); L.poly([(0,0),(math.cos(a-.12)*1.0,math.sin(a-.12)*1.0),(math.cos(a+.12)*1.0,math.sin(a+.12)*1.0)],acc+(120,))
        L.circle(0,0,0.9,outline=gold+(255,),w=0.05); L.circle(0,0,0.8,outline=gold+(180,),w=0.02)
        glyph(L,name,0,.05,0.52,col,acc)
        crown=[(-.4,-.55),(-.4,-.85),(-.2,-.7),(0,-.95),(.2,-.7),(.4,-.85),(.4,-.55)]
        L.poly(crown,gold+(255,),outline=(120,80,0,255),w=0.02)
    compose_glow(L,5,1.0)
    cv.im.alpha_composite(L.im)
    img=cv.done(); img.save(out(f"gui/ability/{name}_{slot}.png")); return img

def make_sigil(name):
    idx=ORDER.index(name); rnd=random.Random(1000+idx)
    cv=Cv(128,4); W=(255,255,255,255); w2=(255,255,255,170)
    cv.circle(0,0,0.97,outline=W,w=0.02); cv.circle(0,0,0.92,outline=w2,w=0.008)
    for i in range(72):
        a=2*math.pi*i/72; l=0.06 if i%6==0 else 0.03
        cv.line((math.cos(a)*.86,math.sin(a)*.86),(math.cos(a)*(.86-l),math.sin(a)*(.86-l)),w2,0.008)
    cv.circle(0,0,0.74,outline=W,w=0.012)
    n,k=[(5,2),(7,3),(8,3),(6,2),(9,4),(12,5),(7,2),(9,2)][idx]
    star=[(.7*math.cos(2*math.pi*(i*k%n)/n-math.pi/2),.7*math.sin(2*math.pi*(i*k%n)/n-math.pi/2)) for i in range(n+1)]
    cv.path(star,W,0.014)
    n2=n if idx%2 else n+1
    st2=[(.42*math.cos(2*math.pi*i/n2-math.pi/2),.42*math.sin(2*math.pi*i/n2-math.pi/2)) for i in range(n2+1)]
    cv.path(st2,w2,0.012)
    cv.circle(0,0,0.42,outline=W,w=0.012); cv.circle(0,0,0.2,outline=W,w=0.01)
    for i in range(28):  # runas
        a=2*math.pi*i/28+rnd.random()*.05; r0=.76+rnd.random()*.02
        x0,y0=math.cos(a)*r0,math.sin(a)*r0; ux,uy=math.cos(a),math.sin(a); tx,ty=-uy,ux
        for _ in range(rnd.randint(2,3)):
            s=rnd.random()*.04-.02; l=.025+rnd.random()*.05
            cv.line((x0+tx*s,y0+ty*s),(x0+tx*s+ux*l+tx*(rnd.random()-.5)*.03,y0+ty*s+uy*l+ty*(rnd.random()-.5)*.03),W,0.011)
    compose_glow(cv,4,1.0)
    img=cv.done(); img.save(out(f"gui/sigil/{name}.png"))

def make_halo():
    cv=Cv(128,4); W=(255,255,255,255)
    cv.circle(0,0,0.82,outline=W,w=0.09); cv.circle(0,0,0.64,outline=(255,255,255,200),w=0.02); cv.circle(0,0,0.95,outline=(255,255,255,200),w=0.02)
    for i in range(24):
        a=2*math.pi*i/24; r0=.9; r1=.98 if i%2 else 1.0
        cv.poly([(math.cos(a-.05)*.9,math.sin(a-.05)*.9),(math.cos(a)*r1,math.sin(a)*r1),(math.cos(a+.05)*.9,math.sin(a+.05)*.9)],W)
    compose_glow(cv,5,1.2)
    cv.done().save(out("gui/halo.png"))

def make_swirl():
    n=64; yy,xx=np.mgrid[0:n,0:n]/n; v=np.zeros((n,n)); rnd=np.random.RandomState(7)
    for _ in range(14):
        fx,fy=rnd.randint(-4,5),rnd.randint(-4,5)
        if fx==0 and fy==0: continue
        v+=rnd.uniform(.4,1)*np.sin(2*np.pi*(fx*xx+fy*yy)+rnd.uniform(0,6.28))
    v=(v-v.min())/(v.max()-v.min()); v=np.clip((v-.35)*2.2,0,1)**1.4
    a=np.zeros((n,n,4),dtype=np.uint8); a[...,0]=(40+215*v); a[...,1]=(40+215*v); a[...,2]=(60+195*v); a[...,3]=255
    Image.fromarray(a,"RGBA").save(out("entity/aura_swirl.png"))

def make_spark():
    n=16; yy,xx=np.mgrid[0:n,0:n]; d=np.sqrt((xx-7.5)**2+(yy-7.5)**2)/8
    core=np.clip(1-d,0,1)**2.2; cross=np.exp(-((xx-7.5)**2)/1.2)*np.clip(1-abs(yy-7.5)/8,0,1)+np.exp(-((yy-7.5)**2)/1.2)*np.clip(1-abs(xx-7.5)/8,0,1)
    v=np.clip(core+cross*.7,0,1)
    a=np.zeros((n,n,4),dtype=np.uint8); a[...,:3]=255; a[...,3]=(v*255).astype(np.uint8)
    Image.fromarray(a,"RGBA").save(out("particle/arcane_spark.png"))

# ---------- itens 16x16 ----------
RAR={"common":((205,210,222),(245,248,255),(70,74,92),(150,110,70),(200,200,220)),
     "uncommon":((120,230,140),(215,255,220),(30,90,55),(190,150,60),(120,255,150)),
     "rare":((90,200,255),(200,240,255),(25,70,120),(255,255,255),(90,200,255)),
     "epic":((190,110,255),(235,200,255),(70,30,120),(255,120,255),(200,120,255)),
     "legendary":((255,205,70),(255,243,170),(130,80,0),(255,255,255),(255,200,60)),
     "mythic":((255,70,90),(255,200,200),(95,0,25),(255,255,255),(255,60,90))}
def item_img(): return Image.new("RGBA",(16,16),(0,0,0,0))
def px(im,x,y,c):
    if 0<=x<16 and 0<=y<16: im.putpixel((x,y),tuple(c)+((255,) if len(c)==3 else ()))
def sparkle(im,rar,rnd):
    n={"epic":2,"legendary":3,"mythic":4}.get(rar,0)
    for _ in range(n):
        x,y=rnd.randint(1,14),rnd.randint(1,14)
        if im.getpixel((x,y))[3]==0: px(im,x,y,(255,255,255))
def make_blade(rar):
    main,hi,dk,acc,glow=RAR[rar]; im=item_img(); rnd=random.Random("b"+rar)
    for k in range(10):
        x,y=4+k,11-k
        for ox,oy in ((-1,0),(0,1),(2,0),(1,-1)): px(im,x+ox,y+oy,dk)
    for k in range(10):
        x,y=4+k,11-k; px(im,x,y,main); px(im,x+1,y,hi if k%3 else main)
    px(im,14,1,hi); px(im,15,0,dk); px(im,14,0,dk)
    # guarda
    for j in range(-3,4):
        x,y=4+j+1,11+j; 
        for ox,oy in ((1,0),(-1,0),(0,1),(0,-1)):
            if im.getpixel((min(15,max(0,x+ox)),min(15,max(0,y+oy))))[3]==0: px(im,x+ox,y+oy,dk)
    for j in range(-3,4): px(im,4+j+1,11+j,acc)
    px(im,5,11,(255,255,255)); 
    # cabo
    for t in range(3): px(im,3-t,12+t,(110,70,40)); px(im,3-t+1,12+t,(80,50,28)) if t<2 else None
    px(im,0,15,acc)
    sparkle(im,rar,rnd); return im
def make_spear(rar):
    main,hi,dk,acc,glow=RAR[rar]; im=item_img(); rnd=random.Random("s"+rar)
    for k in range(11):
        x,y=2+k,14-k
        for ox,oy in ((-1,0),(0,1),(1,0),(0,-1)): px(im,x+ox,y+oy,dk)
    for k in range(11):
        x,y=2+k,14-k; px(im,x,y,(120,80,48) if k%2 else (140,96,58))
    for (x,y) in [(11,4),(12,3),(13,2),(14,1),(12,4),(13,3),(14,2),(11,3),(12,2),(13,1),(14,3),(13,4),(12,5)]:
        px(im,x,y,main)
    for (x,y) in [(13,2),(12,3),(14,1)]: px(im,x,y,hi)
    for (x,y) in [(10,4),(10,3),(11,2),(12,1),(13,0),(14,0),(15,1),(15,2),(15,3),(14,4),(13,5),(12,6),(11,5),(11,6)]:
        if im.getpixel((x,y))[3]==0: px(im,x,y,dk)
    px(im,9,6,acc); px(im,8,7,acc); px(im,10,5,acc)
    px(im,1,15,acc)
    sparkle(im,rar,rnd); return im
def make_staff(rar):
    main,hi,dk,acc,glow=RAR[rar]; im=item_img(); rnd=random.Random("t"+rar)
    for k in range(10):
        x,y=2+k,14-k
        for ox,oy in ((-1,0),(0,1),(1,0),(0,-1)): px(im,x+ox,y+oy,(40,26,18))
    for k in range(10):
        x,y=2+k,14-k; px(im,x,y,(110,74,44) if k%2 else (134,92,56))
    # engaste
    for (x,y) in [(10,6),(11,5),(12,6),(11,7),(10,5),(12,4)]: px(im,x,y,dk)
    px(im,10,6,acc); px(im,11,6,acc)
    # orbe
    cx,cy=12,3
    for dx in range(-2,3):
        for dy in range(-2,3):
            d=dx*dx+dy*dy
            if d<=5: px(im,cx+dx,cy+dy,mix(main,dk,0.4) if d>=4 else (main if d>=2 else hi))
    px(im,cx-1,cy-1,(255,255,255)); px(im,cx,cy-1,hi)
    for dx,dy in [(0,-3),(3,0),(0,3),(-3,0)]:
        if im.getpixel((cx+dx,cy+dy) if 0<=cx+dx<16 and 0<=cy+dy<16 else (0,0))[3]==0: px(im,cx+dx,cy+dy,mix(glow,(0,0,0),0.3))
    sparkle(im,rar,rnd); return im
def make_core():
    im=item_img(); 
    pts={ (7,1):(250,220,255),(8,1):(250,220,255),(6,2):(215,150,255),(7,2):(255,255,255),(8,2):(230,170,255),(9,2):(170,90,240),
          (5,3):(200,120,255),(6,3):(235,190,255),(7,3):(190,110,255),(8,3):(160,80,240),(9,3):(130,60,210),(10,3):(110,40,190),
          (4,4):(180,100,250),(5,4):(215,150,255),(6,4):(170,90,245),(7,4):(255,230,255),(8,4):(140,70,225),(9,4):(120,50,200),(10,4):(100,36,175),(11,4):(80,28,150),
          (4,5):(160,80,235),(5,5):(190,120,255),(6,5):(255,200,255),(7,5):(255,255,255),(8,5):(215,150,255),(9,5):(110,44,190),(10,5):(90,32,160),(11,5):(70,24,135),
          (4,6):(140,66,220),(5,6):(165,90,240),(6,6):(220,150,255),(7,6):(255,240,255),(8,6):(200,120,255),(9,6):(100,40,175),(10,6):(80,28,150),(11,6):(60,20,120),
          (5,7):(130,60,210),(6,7):(150,76,230),(7,7):(190,110,250),(8,7):(130,60,215),(9,7):(90,34,165),(10,7):(66,22,130),
          (5,8):(110,48,190),(6,8):(125,56,210),(7,8):(140,66,225),(8,8):(100,40,180),(9,8):(76,28,145),(10,8):(56,18,110),
          (6,9):(95,38,170),(7,9):(105,44,185),(8,9):(80,30,150),(9,9):(60,20,120),
          (6,10):(75,28,140),(7,10):(80,30,150),(8,10):(62,22,122),(7,11):(60,20,115),(8,11):(48,14,95)}
    for (x,y),c in pts.items(): px(im,x,y,c)
    for (x,y) in [(7,0),(8,0),(6,1),(9,1),(5,2),(10,2),(4,3),(11,3),(3,4),(12,4),(3,5),(12,5),(3,6),(12,6),(4,7),(11,7),(4,8),(11,8),(5,9),(10,9),(5,10),(9,10),(6,11),(9,11),(7,12),(8,12)]:
        if im.getpixel((x,y))[3]==0: px(im,x,y,(28,8,60))
    for (x,y) in [(2,2),(13,3),(2,9),(13,10),(8,14),(1,5)]: px(im,x,y,(255,200,255)); 
    for (x,y) in [(2,3),(1,2),(3,2),(2,1),(13,4),(12,3),(14,3),(13,2)]: px(im,x,y,(170,90,230))
    return im
def make_essence():
    im=item_img()
    shards=[((7,3),(7,4),(7,5),(7,6),(7,7),(6,7),(8,7)),((4,6),(4,7),(4,8),(5,8),(5,9)),((10,5),(10,6),(10,7),(11,7),(10,8))]
    cols=[((130,255,235),(220,255,250),(40,120,140)),((120,200,255),(210,240,255),(40,80,150)),((190,150,255),(235,215,255),(70,40,140))]
    for sh,(m,h,d) in zip(shards,cols):
        for (x,y) in sh: px(im,x,y,m)
        px(im,*sh[0],h); px(im,*sh[1],h)
        for (x,y) in sh[-2:]: px(im,x,y,d)
    for (x,y) in [(6,9),(7,9),(8,9),(7,10),(5,10),(9,9),(4,9),(10,9)]: px(im,x,y,(70,200,200)); 
    for (x,y) in [(3,3),(12,3),(2,10),(13,9),(8,1)]: px(im,x,y,(255,255,255))
    return im
def make_heart():
    im=item_img()
    rows=["..aaa..aaa..","aabbbaabbbaa","abbwbbbbbbba","abbbbbbbbbba","abbbbbbbbbda",".abbbbbbbdda","..abbbbbddd.","...abbbbdd..","....abbdd...",".....add...."]
    pal={"a":(40,0,12),"b":(190,16,44),"w":(255,170,170),"d":(110,6,30)}
    for j,r in enumerate(rows):
        for i,ch in enumerate(r):
            if ch in pal: px(im,2+i,3+j,pal[ch])
    for (x,y) in [(4,6),(7,5),(9,8),(6,9)]: px(im,x,y,(255,60,80))
    for (x,y) in [(1,2),(14,3),(3,13),(12,12)]: px(im,x,y,(255,210,120))
    return im
def make_seal(name,col,acc):
    im=item_img(); col=rgb(col); acc=rgb(acc)
    for y in range(16):
        for x in range(16):
            d=math.hypot(x-7.5,y-7.5)
            if d<=7.2: px(im,x,y,dark(col,0.35) if d>6 else dark(col,0.18))
            if 5.6<d<=6.4: px(im,x,y,col)
    cv=Cv(16,8); glyph(cv,name,0,0,0.5,col,acc); g=cv.done()
    im.alpha_composite(g); return im
def make_effect_icon(name,col):
    cv=Cv(18,6); c=rgb(col); disc_bg(cv,c,(255,255,255)); L=Cv(18,6)
    for i in range(8):
        a=2*math.pi*i/8; L.line((0,0),(math.cos(a)*.8,math.sin(a)*.8),(255,255,255,230),0.08)
    L.circle(0,0,.3,fill=c+(255,)); compose_glow(L,2,1)
    cv.im.alpha_composite(L.im); cv.done().save(out(f"mob_effect/{name}.png"))

# ---------- peles de chefes (64x64) ----------
FACES={ # (u,v,w,h) por parte: top, bottom, right, front, left, back
 "head":{"top":(8,0,8,8),"bottom":(16,0,8,8),"right":(0,8,8,8),"front":(8,8,8,8),"left":(16,8,8,8),"back":(24,8,8,8)},
 "body":{"top":(20,16,8,4),"bottom":(28,16,8,4),"right":(16,20,4,12),"front":(20,20,8,12),"left":(28,20,4,12),"back":(32,20,8,12)},
 "arm":{"top":(44,16,4,4),"bottom":(48,16,4,4),"right":(40,20,4,12),"front":(44,20,4,12),"left":(48,20,4,12),"back":(52,20,4,12)},
 "leg":{"top":(4,16,4,4),"bottom":(8,16,4,4),"right":(0,20,4,12),"front":(4,20,4,12),"left":(8,20,4,12),"back":(12,20,4,12)},
 "hat":{"top":(40,0,8,8),"bottom":(48,0,8,8),"right":(32,8,8,8),"front":(40,8,8,8),"left":(48,8,8,8),"back":(56,8,8,8)}}
BOSSES={
 "guardian_flame":dict(base=(26,22,28),alt=(52,40,44),acc=(255,120,20),glow=(255,170,40),eye=(255,240,160),motif="magma"),
 "frozen_king":dict(base=(150,196,230),alt=(210,236,252),acc=(110,220,255),glow=(140,235,255),eye=(255,255,255),motif="ice"),
 "abyss_dragon":dict(base=(28,14,52),alt=(52,26,92),acc=(150,70,255),glow=(190,110,255),eye=(255,90,255),motif="scales"),
 "cosmic_titan":dict(base=(18,14,54),alt=(40,30,110),acc=(255,80,220),glow=(255,120,235),eye=(255,230,255),motif="stars"),
 "arcane_devourer":dict(base=(14,4,22),alt=(36,10,52),acc=(224,60,255),glow=(255,90,255),eye=(255,255,120),motif="maw")}
def boss_skin(name,cfg):
    rnd=random.Random(name); base,alt,acc,gl,eye=cfg["base"],cfg["alt"],cfg["acc"],cfg["glow"],cfg["eye"]
    skin=Image.new("RGBA",(64,64),(0,0,0,0)); glow=Image.new("RGBA",(64,64),(0,0,0,0)); S=skin.load(); G=glow.load()
    def fill(part,face,fn):
        u,v,w,h=FACES[part][face]
        for y in range(h):
            for x in range(w): 
                r=fn(x,y,w,h)
                if r is None: continue
                c,g=r
                S[u+x,v+y]=c+(255,) if c else (0,0,0,0)
                if g: G[u+x,v+y]=g+(255,)
    def shade(x,y,w,h,k=1.0):
        t=y/max(1,h-1); n=rnd.uniform(-10,10)
        c=mix(alt,base,0.35+0.65*t)
        return tuple(max(0,min(255,int(v*k+n))) for v in c)
    motif=cfg["motif"]
    def body(x,y,w,h,part,face):
        c=shade(x,y,w,h,1.0 if face in("front","top") else 0.8); g=None
        if motif=="magma":
            if rnd.random()<0.06: c,g=acc,gl
            if (x*3+y*5+len(face))%11==0 and y%2==0: c,g=mix(acc,(0,0,0),0.3),acc
        elif motif=="ice":
            if rnd.random()<0.15: c=mix(c,(255,255,255),0.5)
            if (x+y*2)%13==0: c,g=acc,None
        elif motif=="scales":
            if (x+(y%2)*2)%4==0 or y%4==0: c=mix(c,acc,0.28)
            if rnd.random()<0.02: g=gl
        elif motif=="stars":
            if rnd.random()<0.09: c=(255,255,255); g=gl if rnd.random()<.3 else None
            elif rnd.random()<0.25: c=mix(c,acc,0.25)
        elif motif=="maw":
            if rnd.random()<0.05: c,g=mix(acc,(0,0,0),0.5),acc
        return c,g
    def mk(part,face):
        return lambda x,y,w,h: body(x,y,w,h,part,face)
    for part in ("head","body","arm","leg"):
        for face in ("top","bottom","right","front","left","back"): fill(part,face,mk(part,face))
    # --- armadura: tiras e placas ---
    def stripe(part,face,y0,y1,col,glowc=None,k=1.0):
        u,v,w,h=FACES[part][face]
        for y in range(y0,min(h,y1)):
            for x in range(w):
                c=tuple(int(a*k) for a in col); S[u+x,v+y]=c+(255,)
                if glowc: G[u+x,v+y]=glowc+(255,)
    for face in("front","back","left","right"):
        stripe("body",face,0,2,mix(acc,(0,0,0),0.55)); stripe("body",face,9,11,mix(acc,(0,0,0),0.6))  # ombreira/cinto
        stripe("arm",face,0,3,mix(alt,acc,0.3)); stripe("arm",face,10,12,mix(acc,(0,0,0),0.55))
        stripe("leg",face,9,12,mix(base,(0,0,0),0.45)); stripe("leg",face,6,7,mix(acc,(0,0,0),0.55))
    # --- peito ---
    u,v,w,h=FACES["body"]["front"]
    emblem=[(3,3),(4,3),(2,4),(3,4),(4,4),(5,4),(3,5),(4,5),(3,6),(4,6),(2,7),(5,7)]
    for (x,y) in emblem: S[u+x,v+y]=gl+(255,); G[u+x,v+y]=gl+(255,)
    if motif=="maw":
        for x in range(1,7):
            for y in range(3,8): S[u+x,v+y]=(10,0,14,255); G[u+x,v+y]=(0,0,0,0)
        for x in range(1,7):
            if x%2: S[u+x,v+3]=(255,255,255,255); S[u+x,v+7]=(255,255,255,255)
            G[u+x,v+5]=(255,60,60,255); S[u+x,v+5]=(255,60,60,255)
    # --- rosto ---
    u,v,w,h=FACES["head"]["front"]
    for x in range(8):
        for y in range(8): 
            S[u+x,v+y]=mix(base,(0,0,0),0.1 if y<4 else 0.25)+(255,)
    for x in (1,2,5,6):
        for y in (3,4):
            S[u+x,v+y]=eye+(255,); G[u+x,v+y]=eye+(255,)
    for x in (1,2,5,6): 
        S[u+x,v+2]=dark(acc,.5)+(255,)
    if motif in("maw","scales"):
        for x in (3,4): S[u+x,v+5]=dark(acc,0.4)+(255,)
        for x in range(1,7): S[u+x,v+6]=(255,255,255,255) if x%2 else (30,0,30,255)
    if motif=="stars":
        for (x,y) in [(3,1),(4,1),(3,2)]: G[u+x,v+y]=gl+(255,); S[u+x,v+y]=gl+(255,)
    if motif=="maw":
        for (x,y) in [(3,1),(4,1),(0,2),(7,2)]: S[u+x,v+y]=eye+(255,); G[u+x,v+y]=eye+(255,)
    # --- capacete/coroa (overlay hat) ---
    for face in ("top","bottom","right","front","left","back"):
        u,v,w,h=FACES["hat"][face]
        for y in range(h):
            for x in range(w):
                if face in("top",): S[u+x,v+y]=mix(base,acc,0.15)+(255,)
                elif face=="bottom": pass
                else:
                    if y==0:
                        # espinhos alternados
                        if x%2==0: S[u+x,v+y]=mix(acc,(255,255,255),0.25)+(255,); G[u+x,v+y]=gl+(255,)
                    elif y==1: S[u+x,v+y]=mix(base,acc,0.35)+(255,)
                    elif y==2: S[u+x,v+y]=acc+(255,); G[u+x,v+y]=gl+(255,)
    if motif in ("magma","scales","maw"):  # chifres
        for face in("left","right"):
            u,v,w,h=FACES["hat"][face]
            for (x,y) in [(0,3),(0,4),(1,3),(7,3),(7,4),(6,3)]:
                S[u+x,v+y]=mix(alt,(255,255,255),0.3)+(255,)
    return skin,glow
def make_bosses():
    for name,cfg in BOSSES.items():
        s,g=boss_skin(name,cfg); s.save(out(f"entity/boss_{name}.png")); g.save(out(f"entity/boss_{name}_glow.png"))

def make_icon_png(emb):
    cv=Image.new("RGBA",(128,128),(10,5,22,255)); cv.alpha_composite(emb.resize((128,128),Image.LANCZOS))
    cv.save(os.path.join(ROOT,"..","icon.png"))

def main():
    embs={}
    for c in ORDER:
        embs[c]=make_emblem(c); make_sigil(c)
        for s in range(5): make_icon(c,s)
    make_halo(); make_swirl(); make_spark()
    for rar in RAR:
        make_blade(rar).save(out(f"item/blade_{rar}.png")); make_spear(rar).save(out(f"item/spear_{rar}.png")); make_staff(rar).save(out(f"item/staff_{rar}.png"))
    make_core().save(out("item/arcane_core.png")); make_essence().save(out("item/arcane_essence.png")); make_heart().save(out("item/boss_heart.png"))
    for sid,cls,(c1,c2) in (("guardian_flame","infernal",CLASSES["infernal"]),("frozen_king","glacial",CLASSES["glacial"]),("abyss_dragon","abismo",CLASSES["abismo"]),("cosmic_titan","cosmico",CLASSES["cosmico"]),("arcane_devourer","sanguineo",(0xE03CFF,0xFFFFFF))):
        make_seal(cls,c1,c2).save(out(f"item/seal_{sid}.png"))
    make_effect_icon("mark",0x8A2BE2); make_effect_icon("transform",0xFFD27A)
    make_bosses(); make_icon_png(embs["divino"] if False else embs["abismo"])
    print("texturas ok")
if __name__=="__main__": main()
