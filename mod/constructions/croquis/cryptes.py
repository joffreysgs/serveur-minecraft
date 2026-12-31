"""Les Cryptes : cinq salles qui descendent, chacune avec son piège."""
import math, random
from archipel import Chantier, bruit, cristal, melange
random_g=random.Random
MUR=melange(('stone_bricks',7),('mossy_stone_bricks',2),('cobblestone',1)); PROF=melange(('deepslate_bricks',7),('deepslate_tiles',2),('deepslate',1)); BLACK=melange(('polished_blackstone_bricks',8),('polished_blackstone',2)); GEL=melange(('packed_ice',5),('blue_ice',2),('snow_block',2))
def cryptes(coupe=False):
    c=Chantier(); r=random_g(6)
    def salle(X,Y,Z,rx,rz,h,sol,mur,voute=True):
        c.boite(X-rx-2,Y-2,Z-rz-2,X+rx+2,Y+h+2,Z+rz+2,mur)
        for x in range(-rx,rx+1):
            H=h-round(h*.42*(abs(x)/rx)**2.4) if voute else h
            for z in range(-rz,rz+1):
                for y in range(1,H+1): c.pop((X+x,Y+y,Z+z),None)
                c.b(X+x,Y,Z+z,sol(X+x,Y,Z+z) if callable(sol) else sol)
    def passage(x1,y1,z1,x2,y2,z2,mur,larg=2,h=5):
        n=max(abs(x2-x1),abs(z2-z1)); lat=(0,1) if abs(x2-x1)>abs(z2-z1) else (1,0); P=[]
        for i in range(n+1):
            t=i/n; P.append((round(x1+(x2-x1)*t),round(y1+(y2-y1)*t),round(z1+(z2-z1)*t)))
        for x,y,z in P:
            for w in range(-larg-1,larg+2):
                for k in range(-1,h+2): c.setdefault((x+lat[0]*w,y+k,z+lat[1]*w),mur(x+w,y+k,z))
        for x,y,z in P:
            for w in range(-larg,larg+1):
                for k in range(1,h+1): c.pop((x+lat[0]*w,y+k,z+lat[1]*w),None)
                c.b(x+lat[0]*w,y,z+lat[1]*w,'polished_andesite' if abs(w)<larg else 'stone_bricks')
    def lustre(x,y,z,n,b='lantern'): [c.b(x,y-k,z,'iron_bars') for k in range(n)]; c.b(x,y-n,z,b)
    # 1. hall des gardes
    X,Y,Z=0,0,0; salle(X,Y,Z,8,14,10,MUR,MUR)
    for z in range(-10,13,5):
        for s in (-1,1): c.boite(s*6,1,z,s*6,8,z,'polished_andesite'); c.b(s*6,1,z,'chiseled'); c.b(s*6,8,z,'chiseled'); c.b(s*5,5,z,'lantern'); c.boite(s*8,4,z+2,s*8,7,z+3,'red_wool')
        c.boite(-6,9,z,6,9,z,'stripped_spruce_log')
    c.boite(-1,0,-14,1,0,14,'red_wool'); lustre(0,9,2,3); lustre(0,9,-8,3)
    # 2. nid de cristal : une grotte
    X,Y,Z=0,-7,-36; c.boite(X-15,Y-3,Z-15,X+15,Y+14,Z+15,PROF)
    for x in range(-15,16):
        for y in range(1,15):
            for z in range(-15,16):
                if (x/12.6)**2+((y-3)/9.2)**2+(z/12.6)**2+.13*math.sin(x*1.3+y)*math.cos(z*1.1+y*.7)<1: c.pop((X+x,Y+y,Z+z),None)
    for x in range(-13,14):
        for z in range(-13,14):
            if (X+x,Y+1,Z+z) not in c: c.b(X+x,Y,Z+z,'moss_block' if bruit(x,z,2)>.2 else 'mossy_cobblestone' if (x*z)%3 else 'deepslate')
    for x,z,h,a,b in ((-9,-5,7,.22,.1),(8,-7,8,-.2,.12),(-7,-10,5,.1,.2),(10,2,5,-.25,0),(-10,4,4,.25,-.05),(3,-11,6,0,.2)): cristal(c,X+x,Y+1,Z+z,h,a,b,'amethyst_block')
    for x,z,h in ((-5,-4,5),(5,-6,6),(0,-9,4),(7,4,4),(-7,2,4)):
        y=min([k[1] for k in c if k[0]==X+x and k[2]==Z+z and k[1]>Y+4],default=Y+11); [c.b(X+x,y-k,Z+z,'amethyst_block' if k<h-1 else 'amethyst_block') for k in range(1,h)]
    for x,y,z in ((-4,1,-3),(5,1,-2),(-8,1,1)): c.boite(X+x,Y+y,Z+z,X+x,Y+y+2,Z+z,'cobweb'); c.b(X+x+1,Y+y,Z+z,'cobweb'); c.b(X+x,Y+y+1,Z+z+1,'cobweb')
    for x,z in ((-2,6),(3,3),(-6,-7)): c.b(X+x,Y+1,Z+z,'soul_lantern')
    # 3. pont de lave
    X,Y,Z=33,-7,-36; salle(X,Y,Z,13,10,14,PROF,PROF); 
    for x in range(-13,14):
        for z in range(-10,11):
            for y in range(-4,1): c.pop((X+x,Y+y,Z+z),None)
            c.b(X+x,Y-3,Z+z,'lava'); c.b(X+x,Y-4,Z+z,'deepslate')
    c.boite(X-15,Y-8,Z-12,X+15,Y-6,Z+12,PROF); [c.boite(a,Y-6,b1,a2,Y,b2,PROF) for a,b1,a2,b2 in ((X-15,Z-12,X-14,Z+12),(X+14,Z-12,X+15,Z+12))]; [c.boite(X-15,Y-6,b,X+15,Y,b+1,PROF) for b in (Z-12,Z+11)]
    for x in range(-13,14):
        for w in range(-2,3):
            if (x in(-6,-5,-4,3,4) and w!=(x%3)-1) or (x>-11 and r.random()<.07): continue
            c.b(X+x,Y,Z+w,'stone_bricks' if abs(w)<2 else 'polished_andesite')
            if abs(w)==2 and x%4==0 and x>-11: c.b(X+x,Y+1,Z+w,'stone_bricks'); (c.b(X+x,Y+2,Z+w,'lantern') if x%8==0 else None)
    for x in (-9,1,10):
        for s in (-1,1): c.boite(X+x,Y-5,Z+s*7,X+x+1,Y+11,Z+s*7+1,'nether_bricks'); c.b(X+x,Y+4,Z+s*7-s,'shroomlight')
    for x,z in ((-6,-8),(6,9),(12,-6)): [c.b(X+x+e,Y+12-k,Z+z,'lava') for k in range(15) for e in (0,1)]
    # 4. crypte gelée
    X,Y,Z=42,-13,-72; salle(X,Y,Z,13,13,13,GEL,melange(('packed_ice',3),('stone_bricks',4),('snow_block',1)))
    for x in (-10,10):
        for z in (-9,-1,7): c.boite(X+x,Y+1,Z+z,X+x,Y+8,Z+z,'packed_ice'); c.b(X+x,Y+9,Z+z,'blue_ice'); c.b(X+x-(x//10),Y+4,Z+z,'soul_lantern')
    for x,z in ((-12,-5),(-12,3),(12,-5),(12,3)): c.boite(X+x-(1 if x>0 else 0),Y+1,Z+z,X+x+(1 if x<0 else 0),Y+2,Z+z+3,'polished_andesite'); c.boite(X+x-(1 if x>0 else 0),Y+3,Z+z,X+x+(1 if x<0 else 0),Y+3,Z+z+3,'snow_block')
    for _ in range(46):
        x,z=r.randint(-11,11),r.randint(-12,12); y=min([k[1] for k in c if k[0]==X+x and k[2]==Z+z and k[1]>Y+5],default=None)
        if y: [c.b(X+x,y-k,Z+z,'packed_ice' if k<3 else 'blue_ice') for k in range(1,r.randint(2,5))]
    for x,z,h in ((-6,-10,5),(6,-11,6),(8,8,3),(-8,9,3)): cristal(c,X+x,Y+1,Z+z,h,.1,.12,'blue_ice')
    # 5. salle du trône
    X,Y,Z=0,-19,-74; salle(X,Y,Z,18,15,18,BLACK,BLACK)
    c.boite(X-18,Y,Z-1,X+18,Y,Z+1,'red_wool'); [c.boite(X-10,Y,Z+s*11-1,X+16,Y,Z+s*11+1,'lava') for s in (-1,1)]
    for x in (-8,0,8,15):
        for s in (-1,1): c.boite(X+x,Y+1,Z+s*7,X+x+1,Y+12,Z+s*7+1,'nether_bricks'); c.boite(X+x,Y+1,Z+s*7,X+x+1,Y+1,Z+s*7+1,'gold_block'); c.boite(X+x,Y+12,Z+s*7,X+x+1,Y+12,Z+s*7+1,'gold_block'); c.b(X+x,Y+5,Z+s*6 if s>0 else Z-5,'shroomlight')
    for k in range(4): c.boite(X-18,Y+1+k,Z-6+k,X-11-k*2,Y+1+k,Z+6-k,'polished_blackstone'); c.boite(X-11-k*2,Y+1+k,Z-1,X-11-k*2,Y+1+k,Z+1,'red_wool')
    c.boite(X-18,Y+5,Z-2,X-16,Y+6,Z+2,'gold_block'); c.boite(X-18,Y+7,Z-2,X-18,Y+12,Z+2,'gold_block'); [c.boite(X-18,Y+7,Z+s*2,X-16,Y+8,Z+s*2,'gold_block') for s in (-1,1)]; [c.boite(X-18,Y+13,Z+w,X-18,Y+15-abs(w),Z+w,'gold_block') for w in (-2,0,2)]
    for z in range(-12,13):
        H=13-abs(abs(z)-9)*2 if abs(z)>5 else 0
        if H>5: c.boite(X-19,Y+4,Z+z,X-19,Y+4+H//2,Z+z,'purple_stained_glass'); c.boite(X-20,Y+4,Z+z,X-20,Y+4+H//2,Z+z,'crying_obsidian')
    for x,z in ((-4,0),(6,0)): lustre(X+x,Y+17,Z+z,4,'shroomlight')
    # couloirs qui descendent
    passage(0,0,-14,0,-7,-24,MUR); passage(12,-7,-36,20,-7,-36,PROF); passage(42,-7,-45,42,-13,-60,PROF); passage(30,-13,-74,17,-19,-74,BLACK)
    if coupe:
        lim=[(-10,10,-16,16,1),(-15,15,-52,-21,-6),(18,48,-49,-24,-6),(27,57,-88,-57,-12),(-20,20,-92,-57,-18)]
        for k in [k for k in c]:
            x,y,z=k
            for a,b,d,e,s in lim:
                if a<=x<=b and d<=z<=e and (y>s+4 or (y>s+1 and (z>=e-3 or x>=b-3))): del c[k]; break
            else:
                if y>-1 and z>-24 and z<-14: del c[k]
                elif 11<=x<=21 and -41<=z<=-31 and y>-3 or 37<=x<=47 and -61<=z<=-44 and y>-6+(z+45)*.4 or 16<=x<=31 and -79<=z<=-69 and y>-10+(x-30)*.45: del c[k]
    return c
