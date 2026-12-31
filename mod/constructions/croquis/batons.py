import armes
from armes import *
exec(open('scenes.py').read().split("import os; os.makedirs")[0].split('\n',1)[1])
L_=lambda *c,l=.6:M(*c,lueur=l)
def manche(m,a,b,h=30,anneau=None):
    m.b(-1.1,-h/2-6,-1.1,2.2,h,2.2,a)
    for i in range(4): m.b(-1.5,-h/2-4+i*(h-8)/3.4,-1.5,3,1.5,3,b)
    pic(m,0,-h/2-5.5,0,2.4,5,b,(180,0,0),3)
def vitesse(m):
    C=L_('#7fe3ff','#c8f5ff'); B=M('#e8f4fa','#cfe3ee'); manche(m,B,M('#3f9cc8','#5ab4dc'))
    m.b(-1.8,9,-1.8,3.6,7,3.6,C,(0,45,0)); pic(m,0,16,0,3,6,C,n=4)
    for s in (-1,1):
        for i in range(4): m.b(s*(1.5+0)-(0 if s>0 else 10-i*1.8),13-i*2.1,-.5-i*.15,10-i*1.8,1.8,1,B if i%2 else M('#9fd8f0'),(0,0,s*(34-i*13)),pivot=(s*1.5,13-i*2.1,0))
    for i in range(22): q=i*.62; m.b(4.6*math.cos(q)-.6,-16+i*1.15,4.6*math.sin(q)-.6,1.2,1,1.2,C)
def force(m):
    R=L_('#ff4a3a','#ff8a5a'); F=M('#3a3540','#4a4450'); manche(m,M('#4a2a24','#5a342c'),F)
    m.b(-4,9,-4,8,8,8,R,(0,45,0)); m.b(-3,7.4,-3,6,2,6,F); m.b(-3,16.6,-3,6,2,6,F)
    for a in range(4):
        with m.os((0,8,0),(0,a*90,0)): m.b(4.6,-1,-1.2,2,11,2.4,F); pic(m,5.6,9,0,2.6,6,F,(0,0,34),3); pic(m,6.4,4,0,2.4,6,OSF,(0,0,-90),3)
    pic(m,0,18,0,3.4,6,F,n=3)
def saut(m):
    S=L_('#8cf03a','#b8ff7a',l=.45); G=M('#b8c4cc','#d6e0e6','#9aa8b2'); manche(m,M('#5a7a34','#688c3e'),M('#3d5a24'))
    for i in range(44): q=i*.42; m.b(3.6*math.cos(q)-.8,6+i*.27,3.6*math.sin(q)-.8,1.6,1.1,1.6,G)
    m.b(-4.4,18.4,-4.4,8.8,1.4,8.8,M('#3d5a24','#4a6c2c')); m.b(-4,20,-4,8,7,8,S); [m.b(x,23,3.8,1.6,1.8,.6,M('#24401a')) for x in (-2.6,1)]
def soin(m):
    P=L_('#ff6fae','#ffa8cf'); manche(m,M('#f2e6d6','#e2d2bc'),M('#d9a637','#f0c558'))
    for y,l in enumerate(['..##.....##..','.####...####.','#############','#############','.###########.','..#########..','...#######...','....#####....','.....###.....','......#......']):
        for x,k in enumerate(l):
            if k=='#': m.b(-6.5+x,20-y,-1.4,1,1,2.8,P if y>1 or x%3 else M('#ffd8ea',lueur=.7))
    for s in (-1,1): pic(m,s*2,8,0,2,8,M('#d9a637','#f0c558'),(0,0,-s*52),3); m.b(s*7-1.4,11,-.6,2.8,1.6,1.2,M('#6fae4a'),(0,0,s*36))
def resistance(m):
    O=M('#8a8f9c','#a2a8b4','#767b88'); D=M('#d9a637','#f0c558'); manche(m,M('#4c4438','#5a5144'),D)
    m.b(-2.4,8,-2.4,4.8,10,4.8,L_('#ffd35a','#ffe89a',l=.55))
    for a in range(3):
        with m.os((0,8,0),(0,a*120+10,0)):
            m.b(-4,-1,5,8,10,1.6,O); m.b(-4.5,8.4,4.8,9,1.5,2.1,D); m.b(-3,-3,5,6,2.2,1.6,O); m.b(-1.6,-5,5,3.2,2.2,1.6,O); m.b(-.8,-2,6.4,1.6,10,.6,D); m.b(-2.6,3,6.4,5.2,1.6,.6,D)
    m.b(-3,18,-3,6,2,6,O); pic(m,0,20,0,3.2,4,D,n=2)
def invisible(m):
    V=L_('#a98cff','#d2c2ff',l=.5); N=M('#2a2440','#352d50'); manche(m,N,M('#5a4a8c','#6a58a0'))
    for i,(x,y,z,w,h) in enumerate([(0,8,0,5,5),(-1,14,1,4.2,4),(1.6,19,-1,3.4,3.4),(-1.4,23.4,.6,2.4,2.6),(.8,27,0,1.6,1.8)]): m.b(x-w/2,y,z-w/2,w,h,w,V if i%2 else M('#6a54b0','#7d66c6'),(0,i*24,i*9))
    for i in range(12): q=i*2.4; r=5+i%3*1.4; m.b(r*math.cos(q),8+i*1.7,r*math.sin(q),1.1-i*.05,1.1-i*.05,1.1,V,(i*20,i*31,0))
    m.b(-3.4,6,-3.4,6.8,1.6,6.8,N); m.b(-1.7,9.4,2.6,3.4,2,.6,N); m.b(-.6,9.6,3,1.2,1.6,.5,M('#ffffff',lueur=.8))
def gel(m):
    manche(m,M('#2a4a78','#345a90'),M('#b9c8d8','#d3deea')); m.b(-1.6,13,-1.6,3.2,3.2,3.2,GLU,(0,0,45))
    for a in range(6):
        with m.os((0,14.6,0),(0,0,a*60)): m.b(-.9,1.4,-.9,1.8,10.4,1.8,GL); [m.b(s*.4-(0 if s>0 else 4),y,-.6,4,1.3,1.2,GLU if y>6 else GL,(0,0,s*42),pivot=(s*.4,y,0)) for y in (4,7.4) for s in (-1,1)]; pic(m,0,11.4,0,1.8,3,GLU,n=2)
def elan(m):
    J=L_('#ffc82e','#ffe98a',l=.75); manche(m,M('#5a3a1c','#6a4826'),M('#e07c34','#f09a4a')); m.b(-2.6,6.4,-2.6,5.2,2.4,5.2,M('#e07c34','#f09a4a'))
    for x,y,w,h in [(-1.6,8.6,3,3),(-.6,11,3.4,3),(.6,13.6,3.6,3),(-5,16,9.4,2.6),(-3.6,18.4,3.8,3),(-2.4,21,3.8,3),(-1,23.6,3.6,3),(.6,26.2,3,2.6)]: m.b(x,y,-1.3,w,h,2.6,J)
    for i in range(7): q=i*.9+.4; m.b(7*math.cos(q),10+i*2.4,5*math.sin(q),1.4,1.4,1.4,J,(30,30,30))
GEMMES=['#7fe3ff','#ff4a3a','#8cf03a','#ff6fae','#ffd35a','#a98cff','#8fe8ff','#ffb42e']
def god(m):
    O=M('#e8b93a','#ffdc78','#c99524'); BL=M('#fff6e2','#ffeec6'); E=L_('#ffd75e','#ffe89a','#ffca3a',l=.32); CO=L_('#fffbe8',l=.8); manche(m,BL,O,h=34)
    m.b(-2.6,5,-2.6,5.2,3,5.2,O)
    for a in range(5): m.b(-1.7,9,-1.7,3.4,9.4,3.4,E,(0,0,a*72),pivot=(0,17,0)); 
    for a in range(5):
        with m.os((0,17,0),(0,0,a*72)): pic(m,0,2,0,5,10,E,n=5)
    m.b(-2.2,14.8,1.2,4.4,4.4,1.8,CO,(0,0,45))
    for s in (-1,1):
        for i in range(5): m.b(s*2.4-(0 if s>0 else 15-i*2),9-i*2,-.6-i*.2,15-i*2,2,1.2,BL if i%2==0 else O,(0,0,s*(46-i*15)),pivot=(s*2.4,9-i*2,0))
    for a in range(32): q=a*math.tau/32; m.b(13.4*math.cos(q)-1,17+13.4*math.sin(q)-1,-1,2,2,2,O,(0,0,math.degrees(q)))
    for a,c in enumerate(GEMMES): q=a*math.tau/8+.39; m.b(13.4*math.cos(q)-2,17+13.4*math.sin(q)-2,-2,4,4,4,L_(c,l=.4),(0,0,math.degrees(q)+45))
def porteur_god():
    vrai=armes.bras
    def leve(m,s,r,mat,main=PEAU,gant=None):
        vrai(m,s,(-10,0,128) if s>0 else (-20,0,-22),mat,main,gant)
        if s>0:
            R,T=m.pile[-1]; m.pile.append((R*.62,T+R@np.array([0,-9.4,0]))); m.os((0,0,0),(0,0,-128)); god(m); m.pile.pop(); m.pile.pop()
        return m
    armes.bras=leve; m=ar_braise(); armes.bras=vrai
    for k in range(2):
        for i in range(34): q=i*.24+k*math.pi; r=14+i*.1; t=1.7-i*.025; m.b(r*math.cos(q)-t/2,1+i*.95,r*math.sin(q)-t/2,t,t,t,L_(GEMMES[(i//5+k*4)%8],l=.45),(i*20,i*30,0))
    return m
if __name__=='__main__':
    for n,fn,l in [('vitesse',vitesse,'#2f86b0'),('force',force,'#b8301e'),('saut',saut,'#4f9a24'),('soin',soin,'#c04a80'),('resistance',resistance,'#a8842a'),('invisible',invisible,'#5a44a8'),('gel',gel,'#3a86b8'),('elan',elan,'#c07a1a')]:
        w,h=380,314; f=fond(w,h,'#1a1620','#241d2c','#241d2c',lum=l); m=Modele()
        with m.os((0,0,0),(0,0,-24)): fn(m)
        P=np.array([p for O,U,V,*_ in m.f for p in (O,O+U,O+V)]); c=(P.max(0)+P.min(0))/2; c2=rot(10,0,0)@rot(0,-24,0)@c
        im,g=rendre(m,w,h,5.7,int(w/2-c2[0]*5.7),int(h/2+c2[1]*5.7),ay=-24,ax=10,lueur=.8); poser(f,im,g); Image.fromarray(f.astype('uint8')).save(f'out/st-{n}.webp',quality=90)
    w,h=1100,720; f=fond(w,h,'#1c1224','#4a2f14','#5a4020',lum='#ffc850'); ombre(f,760,640,200,34,.6)
    m=Modele()
    with m.os((0,0,0),(0,0,16)): god(m)
    P=np.array([p for O,U,V,*_ in m.f for p in (O,O+U,O+V)]); c=(P.max(0)+P.min(0))/2; V_=rot(8,0,0)@rot(0,20,0); c2=V_@c; e=11.2
    im,g=rendre(m,w,h,e,int(300-c2[0]*e),int(h/2+c2[1]*e),ay=20,ax=8,lueur=.75); poser(f,im,g)
    im,g=rendre(porteur_god(),w,h,9.6,760,640,ay=-16,ax=10,lueur=.7); poser(f,im,g); Image.fromarray(f.astype('uint8')).save('out/st-god.webp',quality=90)
    o=Image.new('RGB',(4*385+1100,820)); [o.paste(Image.open(f'out/st-{n}.webp'),(i%4*385,i//4*405)) for i,n in enumerate(['vitesse','force','saut','soin','resistance','invisible','gel','elan'])]; o.paste(Image.open('out/st-god.webp'),(1540,0)); o.save('t.png')
