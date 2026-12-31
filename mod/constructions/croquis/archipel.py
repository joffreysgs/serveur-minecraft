"""Le spawn en archipel. Même format que blocs.py : (x, y, z) -> bloc."""
import math, random, sys
sys.path.insert(0,'..')
import blocs
from blocs import Chantier, melange
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
C=blocs.COULEURS
C.update({'ecume':'#a9d2f5','cherry_log':'#4a2b36','pink_leaves':'#eea6c8','cherry_leaves':'#f0b3d0','deep_pink':'#d983ae','azalea_leaves':'#6f8f35','flowering_azalea_leaves':'#a88a78','cherry_log':'#6e4650','dark_oak_log':'#3f2f1c','oak_log':'#6b5434','calcite':'#e4e5e0','quartz':'#ece6df','oxidized_copper':'#4fae8f','oxidized_cut_copper':'#4a9f86','dark_prismarine':'#35604f','prismarine':'#6aa596','tuff':'#6d6e67','andesite':'#8a8a8c','polished_andesite':'#96999a','diorite':'#c4c4c5','mud_bricks':'#8a6a50','packed_mud':'#8f6b50','stripped_oak_log':'#b7935a','white_terracotta':'#d8b8a5','cyan_wool':'#1a8e95','black_wool':'#1c1c22','light_blue_wool':'#3fb2dc','red_sand':'#c0672a','poppy':'#e03a2a','dandelion':'#f7d43a','allium':'#b47ae0','cornflower':'#4a78e8','tall':'#7fb04a','blackstone':'#2b262e','end_rod':'#fff2dc','cyan_glass':'#58d6e0','pink_glass':'#f39ac8','moss_block':'#66882f','redstone_block':'#b01f10','podzol':'#6b4a24'})
LUM={'lantern','sea_lantern','glowstone','shroomlight','lava','magma_block','soul_lantern','end_rod','amethyst_block','cyan_glass','pink_glass'}
rnd=random.Random(11)
def bruit(x,z,g=0):
    return math.sin(x*.31+g)*math.cos(z*.27-g*2)+.6*math.sin(x*.13-z*.17+g*3)+.4*math.sin(x*.71+z*.53+g)
ROCHE=melange(('stone',5),('andesite',2),('cobblestone',1),('mossy_cobblestone',1),('tuff',2))
PAVE=melange(('stone_bricks',6),('mossy_stone_bricks',2),('polished_andesite',2),('cobblestone',1))
CHEMIN=melange(('dirt_path',6),('gravel',2),('packed_mud',1))
def ile(c,cx,cy,cz,R,prof,g,relief=1.0,herbe='grass_block'):
    haut={}
    for x in range(-R-5,R+6):
        for z in range(-R-5,R+6):
            d=math.hypot(x,z); a=math.atan2(z,x)
            r=R+1.8*math.sin(a*3+g)+1.3*math.sin(a*5+g*2)+.8*math.sin(a*11+g)
            if d>r: continue
            t=d/r
            h=round(relief*max(0,bruit(x,z,g))*min(1,max(0,(t-.45)*3))*(1-t**8))
            # dessous en stalactites : des pointes plutôt qu'un cône lisse
            pic=max(0,bruit(x*1.7,z*1.7,g+4))
            p=int((1-t**1.5)*prof*(.62+.38*pic)+2+((x*13+z*7)%3)*(1-t))
            for y in range(-p,h+1):
                b=herbe if y==h else 'dirt' if y>h-3 else ROCHE(cx+x,y,cz+z)
                c.b(cx+x,cy+y,cz+z,b)
            haut[(cx+x,cz+z)]=cy+h
            if t>.86 and rnd.random()<.3:   # lianes qui pendent
                for k in range(1,rnd.randint(2,7)): c.setdefault((cx+x,cy-p-k,cz+z),'moss_block')
    return haut
def lisser(c,cx,cy,cz,r,bloc):
    for x in range(-r,r+1):
        for z in range(-r,r+1):
            if math.hypot(x,z)<=r:
                for y in range(1,8): c.pop((cx+x,cy+y,cz+z),None)
                c.b(cx+x,cy,cz+z,bloc(cx+x,cy,cz+z) if callable(bloc) else bloc)
def pont(c,a,b,larg=2):
    (x1,y1,z1),(x2,y2,z2)=a,b; n=int(math.hypot(x2-x1,z2-z1)*2); L=math.hypot(x2-x1,z2-z1); nx,nz=-(z2-z1)/L,(x2-x1)/L
    for i in range(n+1):
        t=i/n; x,z=x1+(x2-x1)*t,z1+(z2-z1)*t; y=y1+(y2-y1)*(t*t*(3-2*t))+math.sin(t*math.pi)*3
        for w in np.arange(-larg,larg+.1,.5):
            p=(round(x+nx*w),round(y),round(z+nz*w)); bord=abs(w)>larg-.4
            c.b(*p,'stripped_spruce_log' if bord else 'spruce_planks' if (i//2)%5 else 'dark_oak_planks')
            if bord:
                c.b(p[0],p[1]+1,p[2],'spruce_log' if (i//2)%6==0 else 'stripped_oak_log')
                if (i//2)%12==0: c.b(p[0],p[1]+2,p[2],'spruce_log'); c.b(p[0],p[1]+3,p[2],'lantern')
        prof=abs(math.sin(t*math.pi*3))
        for k in range(1,int(2+4*(1-prof))):   # arches sous le tablier
            for w in (-larg+1,0,larg-1): c.setdefault((round(x+nx*w),round(y)-k,round(z+nz*w)),'dark_oak_log')
def boule(c,x,y,z,r,ry,blocs_,creux=.6):
    for a in range(-r-1,r+2):
        for b in range(-ry-1,ry+2):
            for d in range(-r-1,r+2):
                q=math.sqrt((a/r)**2+(b/ry)**2+(d/r)**2)+.11*bruit(x+a*2.2,z+d*2.2,b*.8)
                if creux<q<=1:
                    k=rnd.random(); c.setdefault((x+a,y+b,z+d),blocs_[0] if b>0 and k<.55 else blocs_[1] if k<.85 else blocs_[2])
def geant(c,X,Y,Z):
    """Le cerisier géant : tronc torsadé, racines, sept masses de feuilles éclairées de l'intérieur."""
    def tige(p,q,r1,r2,cb=0):
        n=int(math.dist(p,q)*2)
        for i in range(n+1):
            t=i/n; r=r1+(r2-r1)*t; x,y,z=[p[k]+(q[k]-p[k])*t for k in range(3)]; y+=math.sin(t*math.pi)*cb
            for a in range(-6,7):
                for b in range(-6,7):
                    if math.hypot(a,b)<=r: c.b(round(x+a),round(y),round(z+b),'cherry_log' if (round(x+a)+round(z+b)*2+round(y)//4)%5 else 'dark_oak_log')
    tige((X,Y,Z),(X+2,Y+21,Z-1),5.2,3.6); tige((X+2,Y+21,Z-1),(X-1,Y+37,Z+1),3.4,2.3)
    for a in range(7):
        an=a*math.tau/7+.3; tige((X+3*math.cos(an),Y+4,Z+3*math.sin(an)),(X+(10+a%3*2)*math.cos(an),Y,Z+(10+a%3*2)*math.sin(an)),2,.8,1)
    F=['cherry_leaves','pink_leaves','deep_pink']
    for an,l,h,r in [(.2,15,24,9),(1.3,14,28,8),(2.3,16,23,9),(3.3,15,29,9),(4.4,15,25,9),(5.4,14,30,8)]:
        p=(X+l*math.cos(an),Y+h+8,Z+l*math.sin(an)); tige((X+1,Y+20,Z),p,1.9,.9,2)
        boule(c,round(p[0]),round(p[1])+2,round(p[2]),r,6,F); c.b(round(p[0]),round(p[1])-3,round(p[2]),'shroomlight')
        for k in range(5):
            x,z=round(p[0]+rnd.uniform(-6,6)),round(p[2]+rnd.uniform(-6,6)); y=min([y for y in range(int(p[1])-8,int(p[1])+4) if (x,y,z) in c] or [0])
            if y:
                L=rnd.randint(2,5)
                for j in range(1,L): c.b(x,y-j,z,'cherry_leaves')
                c.b(x,y-L,z,'lantern')
    boule(c,X-1,Y+43,Z+1,12,8,F)
def arbre(c,x,y,z,h,f=('oak_leaves','oak_leaves','azalea_leaves')):
    for i in range(h): c.b(x,y+i,z,'oak_log')
    boule(c,x,y+h,z,3,3,f,-1)
def pin(c,x,y,z,h):
    blocs.arbre(c,x,y,z,h)
def toit(c,x1,z1,x2,z2,y,bloc,rive='dark_oak_planks',axe='x'):
    if axe=='x':
        n=(z2-z1)//2+1
        for i in range(n+1):
            for z in (z1-1+i,z2+1-i): c.boite(x1-1,y+i,z,x2+1,y+i,z,lambda a,b,d:rive if a in(x1-1,x2+1) else bloc)
            for x in (x1,x2): c.boite(x,y+i,z1+i,x,y+i,z2-i,'white_terracotta') if z1+i<=z2-i else None
    else:
        n=(x2-x1)//2+1
        for i in range(n+1):
            for x in (x1-1+i,x2+1-i): c.boite(x,y+i,z1-1,x,y+i,z2+1,lambda a,b,d:rive if d in(z1-1,z2+1) else bloc)
            for z in (z1,z2): c.boite(x1+i,y+i,z,x2-i,y+i,z,'white_terracotta') if x1+i<=x2-i else None
def maison(c,x,y,z,w,p,h,couv,axe='x'):
    x2,z2=x+w,z+p
    c.boite(x,y+1,z,x2,y+1,z2,PAVE); c.boite(x,y+2,z,x2,y+h,z2,'white_terracotta'); c.vider(x+1,y+2,z+1,x2-1,y+h,z2-1)
    for a in (x,x2):
        for b in (z,z2): c.boite(a,y+1,b,a,y+h,b,'dark_oak_log')
    for a in range(x+3,x2,4):
        for b in (z,z2): c.boite(a,y+2,b,a,y+h,b,'dark_oak_log'); c.boite(a-2,y+3,b,a-1,y+4,b,'lantern')
    for b in range(z+3,z2,4):
        for a in (x,x2): c.boite(a,y+2,b,a,y+h,b,'dark_oak_log'); c.boite(a,y+3,b-2,a,y+4,b-1,'lantern')
    for k in ((x,z,x2,z),(x,z2,x2,z2),(x,z,x,z2),(x2,z,x2,z2)): c.boite(k[0],y+h,k[1],k[2],y+h,k[3],'stripped_spruce_log')
    toit(c,x,z,x2,z2,y+h+1,couv,axe=axe)
def tour(c,x,y,z,r,h,toit_,mur=PAVE,fan=None):
    for k in range(1,h+1): c.disque(x,y+k,z,r,mur,r-1.4)
    c.disque(x,y+h,z,r+1.3,'polished_andesite',r-2)
    for a in range(12):
        an=a*math.tau/12; c.b(x+round((r+1)*math.cos(an)),y+h+1,z+round((r+1)*math.sin(an)),'stone_bricks')
    for k in range(5,h-2,6):
        for (a,b) in ((round(r),0),(0,round(r)),(-round(r),0),(0,-round(r))):
            if (x+a,y+k,z+b) in c: c.b(x+a,y+k,z+b,'lantern'); c.b(x+a,y+k+1,z+b,'lantern')
    H=int(r*2.6)
    for k in range(H+1): c.disque(x,y+h+2+k,z,(r+.9)*(1-k/H)**.85+.2,toit_)
    if fan:
        c.boite(x,y+h+3+H,z,x,y+h+8+H,z,'spruce_log')
        for a in range(1,5): c.boite(x+a,y+h+6+H-(a>2),z,x+a,y+h+8+H-(a>2),z,fan)
def cascade(c,x,y,z,n,larg=1,axe='x'):
    for w in range(-larg,larg+1):
        for k in range(n-abs(w)*3+rnd.randint(-2,2)): c.b(x+(w if axe=='x' else 0),y-k,z+(0 if axe=='x' else w),'water' if (k*3+w*5)%7>2 else 'ecume')
def cristal(c,x,y,z,h,dx,dz,b):
    for i in range(h):
        r=max(0,1.7*(1-i/h))
        for a in range(-2,3):
            for d in range(-2,3):
                if math.hypot(a,d)<=r: c.b(round(x+dx*i+a),y+i,round(z+dz*i+d),b)

def archipel():
    c=Chantier(); T={}
    def I(*a,**k): h=ile(c,*a,**k); T.update(h); return h
    I(0,0,0,32,30,1,relief=1.2)
    CH=(-62,14,-62); I(*CH,27,34,2,relief=.8)
    CR=(22,4,-84); I(*CR,19,24,3,herbe='podzol')
    BO=(80,-3,-24); I(*BO,20,26,4,herbe='blackstone')
    AR=(64,-9,56); I(*AR,20,22,5,relief=.5)
    MA=(-14,-4,82); I(*MA,20,22,6,relief=.5)
    PO=(-86,3,20); I(*PO,18,24,7,relief=.8)
    # Centre : place en anneaux, arbre géant, bassin
    lisser(c,0,0,0,21,PAVE)
    c.disque(0,0,0,21,'polished_andesite',19.6); c.disque(0,0,0,12.5,'grass_block'); c.disque(0,0,0,16.5,'mossy_stone_bricks',15.4)
    c.disque(0,0,0,19.4,'water',17.4); c.disque(0,-1,0,19.5,'stone',17)
    for k in range(6):   # passerelles au-dessus du bassin
        an=k*math.tau/6+.35
        for r in range(16,22):
            for w in (-1,0,1): c.b(round(r*math.cos(an)-w*math.sin(an)),0,round(r*math.sin(an)+w*math.cos(an)),'polished_andesite')
    geant(c,0,1,0)
    for k in range(12):
        an=k*math.tau/12+.1; x,z=round(23*math.cos(an)),round(23*math.sin(an)); y=T.get((x,z),0)
        c.boite(x,y+1,z,x,y+3,z,'dark_oak_log'); c.b(x,y+4,z,'lantern')
    # Ponts
    def bord(A,B,r): 
        d=math.hypot(B[0]-A[0],B[2]-A[2]); return (A[0]+(B[0]-A[0])*r/d,A[1],A[2]+(B[2]-A[2])*r/d)
    O=(0,0,0)
    for P,r in ((CH,23),(CR,15),(BO,16),(AR,17),(MA,16),(PO,14)): 
        a,b=bord(O,P,25),bord(P,O,r); pont(c,a,b)
        d=math.hypot(P[0],P[2])
        for s in range(20,27):
            for w in (-1,0,1): x,z=round(P[0]/d*s-w*P[2]/d),round(P[2]/d*s+w*P[0]/d); [c.pop((x,y,z),None) for y in range(1,5)]; c.b(x,0,z,CHEMIN(x,0,z))
    # Château : donjon central, quatre tours, remparts, porte
    X,Y,Z=CH; lisser(c,X,Y,Z,23,PAVE); L=15
    for (x1,z1,x2,z2) in ((-L,-L,L,-L),(-L,L,L,L),(-L,-L,-L,L),(L,-L,L,L)):
        c.boite(X+x1-(x1==x2),Y+1,Z+z1-(z1==z2),X+x2,Y+9,Z+z2,PAVE)
        for i in range(-L,L+1,2):
            p=(X+i,Z+z1) if z1==z2 else (X+x1,Z+i); c.b(p[0],Y+10,p[1],'stone_bricks')
        for i in (-9,-4,4,9):
            p=(X+i,Z+z1) if z1==z2 else (X+x1,Z+i); c.boite(p[0],Y+4,p[1],p[0],Y+6,p[1],'lantern' if abs(i)==4 else 'red_wool')
    for a,b in ((-L,-L),(L,-L),(-L,L),(L,L)): tour(c,X+a,Y,Z+b,4.6,17,'oxidized_cut_copper',fan='red_wool')
    c.boite(X-8,Y+1,Z-9,X+8,Y+17,Z+5,PAVE); c.vider(X-7,Y+1,Z-8,X+7,Y+16,Z+4)
    for i in range(-6,7,3):
        c.boite(X+i,Y+5,Z+5,X+i,Y+11,Z+5,'light_blue_stained_glass'); c.boite(X+8,Y+5,Z-2+i,X+8,Y+11,Z-2+i,'light_blue_stained_glass')
    toit(c,X-8,Z-9,X+8,Z+5,Y+18,'oxidized_copper',rive='polished_andesite')
    tour(c,X-8,Y,Z-9,5,34,'oxidized_cut_copper',fan='yellow_wool'); tour(c,X+9,Y,Z-9,3.6,27,'oxidized_cut_copper',fan='red_wool')
    for (a,b,s) in ((L,0,'z'),(0,L,'x')):   # portes
        for w in (-4,4): tour(c,X+a+(w if s=='x' else 0),Y,Z+b+(w if s=='z' else 0),2.4,12,'oxidized_cut_copper')
        if s=='z': c.vider(X+a-1,Y+1,Z-2,X+a+1,Y+6,Z+2)
        else: c.vider(X-2,Y+1,Z+b-1,X+2,Y+6,Z+b+1)
    # Cathédrale en ruine : entrée des Cryptes
    X,Y,Z=CR; lisser(c,X,Y,Z,14,melange(('deepslate_tiles',4),('mossy_cobblestone',2),('podzol',2)))
    M=melange(('deepslate_bricks',5),('deepslate_tiles',3),('mossy_cobblestone',1),('polished_deepslate',1))
    c.boite(X-6,Y+1,Z-10,X+6,Y+13,Z+7,M); c.vider(X-5,Y+1,Z-9,X+5,Y+13,Z+6)
    for i in range(8): c.boite(X-7+i,Y+13+i,Z-10,X+7-i,Y+13+i,Z-10,M); c.boite(X-7+i,Y+13+i,Z+7,X+7-i,Y+13+i,Z+7,M)
    for i in range(7):
        c.boite(X-7+i,Y+13+i,Z-10,X-7+i,Y+13+i,Z+7,'deepslate_tiles'); c.boite(X+7-i,Y+13+i,Z-10,X+7-i,Y+13+i,Z+7,'deepslate_tiles')
    for k in list(c):
        if X-8<=k[0]<=X+8 and Z-6<=k[2]<=Z+3 and Y+7+2*math.sin(k[2])<k[1]<Y+24 and bruit(k[0]*2,k[2]*2,k[1]*.5)>-.35: del c[k]
    for z in range(-8,7,5):
        for s in (-1,1): c.boite(X+s*8,Y+1,Z+z,X+s*8,Y+9,Z+z,'polished_deepslate'); c.b(X+s*8,Y+10,Z+z,'soul_lantern'); c.boite(X+s*6,Y+4,Z+z+2,X+s*6,Y+8,Z+z+2,'purple_stained_glass')
    for a in range(-4,5):
        for b in range(-4,5):
            d=math.hypot(a,b)
            if d<=4.3: c.b(X+a,Y+13+b,Z+7,'polished_deepslate' if d>3.3 else 'purple_stained_glass' if (a*b)%2 else 'pink_glass')
    c.vider(X-2,Y+1,Z+7,X+2,Y+6,Z+7); c.boite(X-2,Y+1,Z+5,X+2,Y+6,Z+5,'cyan_glass')
    for a,b in ((-11,8),(-9,11),(10,10),(12,7),(12,-4),(-12,-3),(6,13),(-5,13)): c.boite(X+a,Y+1,Z+b,X+a,Y+2,Z+b,'cobblestone'); c.b(X+a,Y+3,Z+b,'mossy_cobblestone') if a%2 else None
    # Boss : crâne de dragon sur roche noire, lave
    X,Y,Z=BO; os_=melange(('bone_block',9),('calcite',2),('diorite',1))
    lisser(c,X,Y,Z,15,melange(('blackstone',5),('magma_block',1),('polished_blackstone_bricks',3)))
    Z-=4
    def prof(z):   # demi-largeur, dessus, dessous de la mâchoire du haut
        if z<=2: return 8.5-.09*(z+4)**2*.6, 17-.05*(z+3)**2, 6
        t=(z-2)/16; return 7.4-3.6*t+(1.2 if z>14 else 0), 14.5-6*t**.8+(1.3 if z>14 else 0), 6
    for z in range(-10,19):
        w,h,b=prof(z)
        for x in range(-9,10):
            for y in range(1,19):
                haut_=b<=y<=h-max(0,abs(x)-w+3.2)**1.35 and abs(x)<=w
                bas=1<=y<=3-(z>12) and abs(x)<=w-1 and z>-7 and (abs(x)>w-3 or y==1 or z>15)
                if haut_ or bas: c.b(X+x,Y+y,Z+z,os_)
        if z>3 and z%2==0:
            for s in (-1,1):
                xx=X+s*round(w-1); [c.b(xx,Y+q,Z+z,'quartz') for q in range(4 if z%4 else 3,6)]
    for s in (-1,1):
        for x in range(-9,10):
            for y in range(8,15):
                for z in range(-1,8):
                    q=((s*x-6.8)/3.2)**2+((y-11)/2.3)**2+((z-3.5)/3)**2
                    if q<1 and (X+x,Y+y,Z+z) in c:
                        if s*x>4.6: del c[(X+x,Y+y,Z+z)]
                        else: c.b(X+x,Y+y,Z+z,'lava')
        for y in (9,10): c.b(X+s*2,Y+y,Z+18,'blackstone'); c.b(X+s*2,Y+y,Z+17,'blackstone')
        for i in range(26):   # cornes
            t=i/25; r=2.5*(1-t)+.35; xx,yy,zz=X+s*(6+9*math.sin(t*1.5)),Y+15+13*t**1.25,Z-6-9*math.sin(t*2.4)
            for a in range(-3,4):
                for b in range(-3,4):
                    for d in range(-2,3):
                        if a*a+b*b+d*d<=r*r+.3: c.b(round(xx+a),round(yy+b),round(zz+d),'calcite' if t<.2 else 'blackstone')
        for i in range(3): c.boite(X+s*(8+i//2),Y+7-i,Z-8,X+s*(8+i//2),Y+9-i,Z-3,os_)
    for z in range(2,13,3): c.boite(X,Y+round(prof(z)[1])+1,Z+z,X,Y+round(prof(z)[1])+1+(z<8),Z+z,'calcite')
    c.boite(X-3,Y+4,Z-6,X+3,Y+5,Z-6,'crying_obsidian'); Z+=4
    for a,b,h in ((-12,9,9),(13,5,12),(12,-6,8),(-12,-6,11),(-13,2,7)): cristal(c,X+a,Y,Z+b,h,a*.03,b*.03,'red_nether_bricks' if h%2 else 'blackstone')
    # Arène : colisée
    X,Y,Z=AR; lisser(c,X,Y,Z,18,PAVE); c.disque(X,Y,Z,10,'sand'); c.disque(X,Y,Z,4,'red_sand',3)
    for h in range(1,12): c.disque(X,Y+h,Z,16.4 if h<11 else 17,PAVE if h not in(5,10) else 'polished_andesite',max(10+h*.8,14.6 if h>5 else 0))
    for a in range(24):
        an=a*math.tau/24
        for h0 in (2,7):
            for r in np.arange(14.4,17,.4):
                for w in (-.09,-.045,0,.045,.09):
                    for h in range(3 if abs(w)<.08 else 2): c.pop((X+round(r*math.cos(an+w)),Y+h0+h,Z+round(r*math.sin(an+w))),None)
    for k in list(c):
        if abs(k[0]-X)<19 and abs(k[2]-Z)<19 and k[1]>Y+7+2*math.sin(math.atan2(k[2]-Z,k[0]-X)*2+3) and k[0]+k[2]>X+Z: del c[k]
    for a in range(8):
        an=a*math.tau/8+.2; x,z=X+round(12*math.cos(an)),Z+round(12*math.sin(an)); y=max([k for k in range(Y,Y+14) if (x,k,z) in c] or [Y]); c.boite(x,y+1,z,x,y+5,z,'spruce_log'); c.boite(x+1,y+3,z,x+2,y+5,z,'red_wool' if a%2 else 'yellow_wool')
    # Marché : maisons à colombages et étals
    X,Y,Z=MA; lisser(c,X,Y,Z,16,PAVE)
    maison(c,X-14,Y,Z-6,8,9,6,'bricks','z'); maison(c,X-4,Y,Z-14,11,7,7,'red_terracotta','x'); maison(c,X+8,Y,Z-7,6,8,5,'bricks','z')
    for i,(a,b,l) in enumerate([(-11,8,'red_wool'),(-3,11,'yellow_wool'),(5,9,'cyan_wool'),(9,4,'lime_wool'),(-4,2,'light_blue_wool')]):
        x,z=X+a,Z+b
        for sx in (0,5):
            for sz in (0,3): c.boite(x+sx,Y+1,z+sz,x+sx,Y+3,z+sz,'spruce_log')
        c.boite(x,Y+1,z+3,x+5,Y+1,z+3,'barrel'); c.b(x+1,Y+2,z+3,'hay_block'); c.b(x+4,Y+2,z+3,'redstone_block')
        for u in range(-1,7): c.boite(x+u,Y+5,z,x+u,Y+5,z+2,l if u%2 else 'white_wool'); c.boite(x+u,Y+4,z+3,x+u,Y+4,z+4,l if u%2 else 'white_wool'); c.boite(x+u,Y+4,z-1,x+u,Y+4,z-1,l if u%2 else 'white_wool')
    # Portails : cercles de pierre monumentaux
    X,Y,Z=PO; lisser(c,X,Y,Z,14,PAVE)
    for i,(a,b,v) in enumerate([(-9,-7,'lime_stained_glass'),(-11,2,'orange_stained_glass'),(-4,-13,'light_blue_stained_glass'),(-6,10,'purple_stained_glass')]):
        for u in range(-5,6):
            for h in range(0,12):
                d=math.hypot(u,h-5)
                if a*1.0<-8 or i==3: p=(X+a,Y+1+h,Z+b+u)
                else: p=(X+a+u,Y+1+h,Z+b)
                if 4<d<=5.5: 
                    for q in (0,1): c.b(p[0]-(q if i!=2 else 0),p[1],p[2]-(q if i==2 else 0),'polished_deepslate' if (u+h)%4 else 'gold_block')
                elif d<=4: c.b(*p,v)
    c.disque(X+2,Y+1,Z+1,3,'polished_andesite'); c.boite(X+2,Y+2,Z+1,X+2,Y+5,Z+1,'polished_deepslate'); cristal(c,X+2,Y+6,Z+1,5,0,0,'cyan_glass')
    # Dirigeable amarré
    X,Y,Z=-78,62,40
    for a in range(-19,20):
        r=6.4*math.sqrt(max(0,1-(a/19.5)**2))
        for y in range(-7,8):
            for z in range(-7,8):
                if r-1.5<math.hypot(y,z)<=r: c.b(X+a,Y+y,Z+z,'red_wool' if (a+20)//4%2 else 'white_wool')
    for a in range(-17,-12): c.boite(X+a,Y-8-(a+12)//2,Z,X+a,Y+8+(a+12)//-2,Z,'yellow_wool'); c.boite(X+a,Y,Z-8,X+a,Y,Z+8,'yellow_wool')
    for a in range(-9,10):
        w=3 if abs(a)<7 else 2 if abs(a)<9 else 1
        c.boite(X+a,Y-13,Z-w+1,X+a,Y-13,Z+w-1,'dark_oak_planks'); c.boite(X+a,Y-12,Z-w,X+a,Y-12,Z+w,'spruce_planks'); 
        for s in (-w,w): c.boite(X+a,Y-11,Z+s,X+a,Y-11,Z+s,'stripped_oak_log')
    for a in (-7,0,7):
        for s in (-3,3): c.boite(X+a,Y-11,Z+s,X+a,Y-5,Z+s,'spruce_log')
        c.b(X+a,Y-10,Z+3,'lantern')
    # Cascades, rochers flottants, végétation
    for (x,y,z,n,ax) in [(14,0,31,26,'x'),(31,0,12,24,'z'),(CH[0]+27,CH[1],CH[2]+8,34,'z'),(CH[0]+6,CH[1],CH[2]+27,30,'x'),(PO[0]+4,PO[1],PO[2]+18,22,'x'),(MA[0]+19,MA[1],MA[2]+4,20,'z')]: cascade(c,x,y,z,n,2,ax)
    for i,(x,y,z,r) in enumerate([(40,12,-40,5),(-30,20,-100,6),(56,14,-70,4),(104,10,14,5),(40,-16,96,5),(-58,-14,60,4),(-112,16,-20,5),(-40,8,40,3),(36,-4,30,3),(-100,24,-60,4),(98,-14,60,4)]):
        ile(c,x,y,z,r,r*2,i+9,relief=0); arbre(c,x,y+1,z,4,('cherry_leaves','pink_leaves','deep_pink') if i%2 else ('oak_leaves','oak_leaves','azalea_leaves')) if r>3 else cristal(c,x,y+1,z,7,.1,.1,'amethyst_block')
    for (P,R,b) in ((O,30,'cyan_glass'),(CR,16,'amethyst_block'),(PO,15,'cyan_glass')):   # cristaux sous les îles
        for a in range(7):
            an=a*.9+1; x,z=P[0]+R*.55*math.cos(an),P[2]+R*.55*math.sin(an); y=min([y for y in range(P[1]-40,P[1]) if (round(x),y,round(z)) in c] or [P[1]])
            for i in range(9): c.disque(round(x+i*.15*math.cos(an)),y-i,round(z+i*.15*math.sin(an)),1.6*(1-i/9),b)
    centres=[(O,24),(CH,24),(CR,15),(AR,19),(MA,17),(PO,15)]
    cand=[k for k in T if (k[0],T[k]+1,k[1]) not in c and c.get((k[0],T[k],k[1])) in('grass_block','podzol')]; rnd.shuffle(cand)
    arb=[]
    for x,z in cand:
        P,r=min(centres,key=lambda q:math.hypot(x-q[0][0],z-q[0][2])-q[1]); d=math.hypot(x-P[0],z-P[2])
        if d<r+1.5 or d>r+6 or any(math.hypot(x-a,z-b)<7 for a,b in arb) or (x,T[(x,z)]+3,z) in c: continue
        arb.append((x,z)); y=T[(x,z)]+1
        if P is CR or P is CH: pin(c,x,y,z,rnd.randint(8,11))
        else: arbre(c,x,y,z,rnd.randint(4,6),('cherry_leaves','pink_leaves','deep_pink') if rnd.random()<.4 else ('oak_leaves','oak_leaves','azalea_leaves'))
    for x,z in cand:
        y=T[(x,z)]+1
        if rnd.random()<.28 and (x,y,z) not in c: c.b(x,y,z,rnd.choice(['tall']*5+['poppy','dandelion','allium','cornflower']))
    return c
PETIT={'tall','poppy','dandelion','allium','cornflower','lantern','soul_lantern'}
def rendre(c,chemin,t=6,W=None,fond=True):
    for k,b in list(c.items()):
        if callable(b): c[k]=b(*k)
    rgb={k:np.array([int(v[i:i+2],16) for i in(1,3,5)],float) for k,v in C.items()}
    P=lambda x,y,z:((x-z)*t,(x+z)*t/2-y*t*1.05)
    pts=[P(*k) for k in c]; xs=[p[0] for p in pts]; ys=[p[1] for p in pts]; m=t*8
    ox,oy=m-min(xs),m-min(ys)+t*4; S=(int(max(xs)-min(xs)+2*m),int(max(ys)-min(ys)+2*m+t*5))
    im=Image.new('RGBA',S); lu=Image.new('RGBA',S); d=ImageDraw.Draw(im); dl=ImageDraw.Draw(lu); al=random.Random(3)
    plein=lambda k:k in c and c[k] not in PETIT
    lampes={}
    for k,b in c.items():
        if b in LUM:
            for a in range(-4,5):
                for e in range(-3,4):
                    for f in range(-4,5):
                        q=math.sqrt(a*a+e*e+f*f)
                        if q<5: kk=(k[0]+a,k[1]+e,k[2]+f); lampes[kk]=max(lampes.get(kk,0),1-q/5)
    y0=min(k[1] for k in c)
    # soleil : rayon vers (-1,+1.3,+.5)
    def soleil(k):
        for i in range(1,34):
            if plein((round(k[0]-i*.8),round(k[1]+i*1.1),round(k[2]+i*.35))): return False
        return True
    for k in sorted(c,key=lambda k:(k[0]+k[2]+k[1],k[1])):
        x,y,z=k; b=c[k]; h,g,r=not plein((x,y+1,z)),not plein((x,y,z+1)),not plein((x+1,y,z))
        if not(h or g or r): continue
        px,py=P(x,y,z); px+=ox; py+=oy
        L=lampes.get(k,0); lum=b in LUM; s=lum or soleil(k); n=al.uniform(.93,1.06)
        brume=min(.42,max(0,(-y-4)/90))
        def col(f,dirs):
            v=rgb[b]*n
            if lum: v=v*1.15+18
            else:
                ao=1-.085*sum(plein((x+a,y+e,z+w)) for a,e,w in dirs)
                v=v*f*ao*(np.array([1.1,1.04,.95]) if s else np.array([.62,.66,.82]))+np.array([70,42,12])*L
                v=v*(1-brume)+np.array([150,176,214])*brume
            return tuple(int(min(255,max(0,q))) for q in v)+(255,)
        if b in PETIT:
            q=t*.42; d.polygon([(px-q,py+t*.1),(px,py-t*.55 if b!='lantern' else py-t*.2),(px+q,py+t*.1),(px+q*.7,py+t*1.05),(px-q*.7,py+t*1.05)],fill=col(1,[]))
            if lum: dl.ellipse([px-t*2,py-t*1.5,px+t*2,py+t*2.5],fill=(255,190,90,255) if b=='lantern' else (110,240,240,255))
            continue
        if h: d.polygon([(px,py-t/2),(px+t,py),(px,py+t/2),(px-t,py)],fill=col(1.08,[(1,1,0),(-1,1,0),(0,1,1),(0,1,-1)]))
        if g: d.polygon([(px-t,py),(px,py+t/2),(px,py+t*1.55),(px-t,py+t*1.05)],fill=col(.86,[(1,0,1),(-1,0,1),(0,1,1),(0,-1,1)]))
        if r: d.polygon([(px+t,py),(px,py+t/2),(px,py+t*1.55),(px+t,py+t*1.05)],fill=col(.68,[(1,0,1),(1,0,-1),(1,1,0),(1,-1,0)]))
        if lum and (h or g): dl.polygon([(px,py-t/2),(px+t,py),(px+t,py+t),(px,py+t*1.5),(px-t,py+t),(px-t,py)],fill=tuple(int(q) for q in rgb[b])+(255,))
    b1=np.asarray(lu.filter(ImageFilter.GaussianBlur(t*2.2)),float); a=np.asarray(im,float)
    if fond:
        H=S[1]; gy=np.linspace(0,1,H)[:,None,None]; haut_,bas=np.array([92,142,204.]),np.array([250,214,180.]); ciel=np.repeat(haut_*(1-gy**1.2)+bas*gy**1.2,S[0],1)
        nu=Image.new('L',S); dn=ImageDraw.Draw(nu); r2=random.Random(5)
        for _ in range(26):
            cx,cy=r2.randint(0,S[0]),r2.randint(int(H*.25),H); w=r2.randint(30,90)*t//4
            for j in range(9): 
                e=r2.randint(-w,w); hh=r2.randint(3,8)*t//2; ww=r2.randint(w//3,w); u=t*2
                x_,y_=(cx+e)//u*u,(cy+r2.randint(-hh,hh))//u*u; dn.rectangle([x_-ww,y_-hh,x_+ww,y_+hh],fill=r2.randint(80,150))
        nm=np.asarray(nu.filter(ImageFilter.GaussianBlur(t*1.4)),float)[:,:,None]/255; ciel=ciel*(1-nm)+np.array([255,248,240.])*nm
        A=a[:,:,3:]/255; out=ciel*(1-A)+a[:,:,:3]*A
    else: out=a[:,:,:3]
    out=np.clip(out+b1[:,:,:3]*(b1[:,:,3:]/255)*.55,0,255).astype('uint8')
    Image.fromarray(out).save(chemin); return (lambda x,y,z:(P(x,y,z)[0]+ox,P(x,y,z)[1]+oy)),S
if __name__=='__main__':
    c=archipel(); print(len(c),[(min(k[i] for k in c),max(k[i] for k in c)) for i in range(3)])
    p,s=rendre(c,'archipel.png',int(sys.argv[1]) if len(sys.argv)>1 else 5); print(s)
    print({n:tuple(map(round,p(*v))) for n,v in {'chateau':(-62,62,-62),'cryptes':(22,28,-84),'boss':(80,20,-24),'arene':(64,4,56),'marche':(-14,12,82),'portails':(-86,18,20),'arbre':(0,48,0),'dirigeable':(-78,70,40)}.items()})
