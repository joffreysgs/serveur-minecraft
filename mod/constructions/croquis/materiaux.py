"""Matériaux, objets et machines des planches de craft."""
import sys, armes, persos
from batons import *
from modeles import *
T_=math.tau
SEVE=L_('#ffa52e','#ffc65e','#f08a14',l=.4); VERRE=M('#cfe6ea','#b8d6dc','#e6f4f6'); LIEGE=M('#a8794a','#8f6238'); BLEUR=M('#4a78c8','#5f8fdc','#3a62ac'); EAU=M('#a9d8f4','#8cc4ea','#c8eafa')
def lingot(a,l):
    def f(m):
        for s,(x,y,z,r) in enumerate(((0,0,0,0),)): m.b(-9,0,-4.5,18,3,9,a,(0,r,0)); m.b(-8,3,-3.8,16,3,7.6,a); m.b(-7,6,-3,14,1,6,a); m.b(-4.5,6.2,-1.2,9,1.2,2.4,l,(0,0,0))
    return f
def minerai(roche,a,l):
    def f(m):
        m.b(-8,0,-8,16,16,16,roche); r=np.random.RandomState(5)
        for fc in range(3):
            with m.os((0,8,0),((0,0,0),(0,90,0),(-90,0,0))[fc]):
                for x,y,w in ((-5,2,4),(1,4,3.4),(-1,-2,4.4),(4,-4,3.4),(-5,-6,3.2),(0,-7,2.4)): m.b(x-w/2,y-w/2,7.2,w,w,1.8,a,(0,0,45)); m.b(x-w/5,y-w/5,8.4,w/2.4,w/2.4,.9,l,(0,0,45))
    return f
def seve(m):   # fiole remplie d'ambre liquide
    m.b(-6,0,-6,12,2,12,VERRE); m.b(-7,2,-7,14,9,14,SEVE); m.b(-6,11,-6,12,2,12,VERRE); m.b(-3.4,13,-3.4,6.8,5,6.8,VERRE); m.b(-4,17,-4,8,1.6,8,VERRE); m.b(-2.6,18,-2.6,5.2,4,5.2,LIEGE)
    for s,y in ((-1,4),(1,7)): m.b(s*3-1.4,y,6.6,2.8,2.8,.8,AMBL,(0,0,45))
    m.b(-6,3,7,1.4,6,.3,M('#fff4d8')); m.b(7,12,-1,5,3,1,FEU,(0,0,26)); m.b(3,13,0,5,1,1,BOI,(0,0,10))
def os_calcine(m):
    N=M('#2c2628','#3a3234','#221d1f')
    with m.os((0,11,0),(0,0,-42)):
        m.b(-2,-10,-2,4,20,4,N)
        for y in (-13,9): [m.b(s*2.4-2.4,y,-2.4,4.8,4.8,4.8,N) for s in (-1,1)]
        for i in range(5): m.b(-.7+(i%2)*.9-.4,-8+i*3.5,1.3,1.4,3,1.1,LAV)
        m.b(1.2,-4,-1.4,1.2,5,2.6,LAV)
    for x,y in ((9,5),(-9,17),(7,22)): m.b(x,y,0,1.4,1.4,1.4,LAV,(20,30,45))
def poussiere(m):
    for r,y in ((9,0),(7,2),(4.6,4),(2.4,6)): m.b(-r,y,-r*.8,2*r,2.2,1.6*r,AS if y%4 else ASL,(0,y*8,0))
    for i in range(26): q=i*2.4; r=3+i%9; m.b(r*math.cos(q),1.5+(9-r)*.9,r*.8*math.sin(q),1.4,1.4,1.4,ASL if i%3 else ORR,(30*i,20*i,0))
    pic(m,0,12,0,4.4,6,ASC,n=4); pic(m,0,12.4,0,4.4,6,ASC,(180,0,0),4)
    for x,y,q in ((-8,13,1.6),(8,16,1.3),(-4,20,1.1),(6,9,1.1)): m.b(x,y,0,q,q,q,ASL,(0,0,45))
KA=L_('#c08aff','#a565f5','#e0c0ff',l=.4); KB=M('#8a5ad0','#a878e8','#7548b8')
def cristal(m):
    m.b(-7,0,-6,14,3,12,M('#2c2440','#372d50'))
    for x,z,w,h,a,b,k in ((0,0,6,20,-6,4,KA),(-5,1,4.4,13,8,28,KB),(5,0,4.4,14,-8,-26,KB),(2,4,3.6,9,34,-10,KA),(-3,-4,3.6,11,-26,12,KB),(-2,5,3,7,40,18,KA)): m.os((x,2,z),(a,0,b)); m.b(-w/2,0,-w/2,w,h*.7,w,k); pic(m,0,h*.7,0,w,h*.34,k,n=3); m.pile.pop()
FL=L_('#6ff0e0','#aafff4','#4ad8c8',l=.7)
def flamme(m):
    m.b(-6,0,-6,12,2,12,FER); m.b(-5,2,-5,10,1.4,10,FERC); [m.b(sx*5-.8,3,sz*5-.8,1.6,12,1.6,FER) for sx in (-1,1) for sz in (-1,1)]; m.b(-6,15,-6,12,2,12,FER); m.b(-4,17,-4,8,2,8,FERC); [m.b(s*2-.6,19,-.6,1.2,3,1.2,FER) for s in (-1,1)]; m.b(-2.6,21.6,-.6,5.2,1.2,1.2,FER)
    pic(m,0,3.4,0,7,11,FL,(0,30,0),6); pic(m,1,3.4,1,4,6.5,L_('#ffffff','#d8fffa',l=.8),(0,10,0),3)
def plaque(m):
    ROU=L_('#ff5a4a','#ff8a6a',l=.5)
    with m.os((0,0,0),(-8,0,8)):
        m.b(-8,8,-1.6,16,13,3.2,FER); m.b(-7,4,-1.6,14,4,3.2,FER); m.b(-5,1,-1.6,10,3,3.2,FER); m.b(-2.5,-1.4,-1.6,5,2.6,3.2,FER); m.b(-8.8,20,-2.2,17.6,2.2,4.4,FERC); m.b(-8.8,8,-2,1.6,13,4,FERC); m.b(7.2,8,-2,1.6,13,4,FERC)
        m.b(-4,9,1.4,8,6.6,1.2,OS); m.b(-2.6,6.6,1.4,5.2,2.6,1.2,OS); [m.b(s*2-1.1,11,2,2.2,2.2,1,ROU) for s in (-1,1)]; [m.b(x,6.4,2.2,.8,1.6,.7,NOIR) for x in (-1.6,-.2,1.2)]; [m.b(x,17.6,1.4,1.8,1.8,.8,FERC) for x in (-6,4.4)]
def eclat_gele(m):
    for x,w,h,a,b,k in ((0,7,16,0,0,GI),(-5,4.6,11,0,30,GLF),(5,4.6,12,6,-28,GI),(1,4,8,30,-6,GLF)):
        m.os((x*.6,8,0),(a,0,b)); m.b(-w/2,-3,-w/2,w,h*.62+3,w,k); pic(m,0,h*.62,0,w,h*.45,k,n=4); m.pile.pop()
    pic(m,0,6,0,7,7,GLF,(180,0,0),4); m.b(-1.4,8,3,2.8,9,1.2,GIL); m.b(-2.2,18,-2.2,4.4,2,4.4,NEIGE)
    for x,y in ((-10,20),(9,24),(10,8)): m.b(x,y,0,1.6,1.6,1.6,GIL,(20,30,45))
def coeur_bete(m):   # coeur de bois tenu par des racines
    V=L_('#a8f03a','#d6ff7a','#7fc82a',l=.6)
    for x,y,w,h,d in ((-7,9,14,7,8),(-8,13,7,6,8),(1,13,7,6,8),(-5,5,10,4,7),(-3,2,6,3,6)): m.b(x,y,-d/2,w,h,d,ECORCE)
    m.b(-1,3,3.2,2,12,1.4,V); m.b(-5,11,3.4,4,1.6,1.4,V,(0,0,-28)); m.b(1,9,3.4,4.6,1.6,1.4,V,(0,0,30)); m.b(-6,15,3.4,3,2,1.2,V); m.b(3.4,14.6,3.4,3,2,1.2,V)
    for x,b in ((-5,24),(4,-20),(0,4)): pic(m,x,18,0,2.4,7,ECORCE,(0,0,b),3)
    m.b(-9,17,-3,5,1.4,5,MOUSSE); m.b(4,18,-3,5,1.4,5,MOUSSE); pic(m,-7,8,0,2,6,ECORCE,(0,0,118),3); pic(m,7,7,0,2,6,ECORCE,(0,0,-122),3); [m.b(x,19.4,2,1.8,1.8,1.8,M('#c8323a')) for x in (-7,6)]
def plume(m):
    with m.os((0,0,0),(0,0,-30)):
        m.b(-.7,-4,-.7,1.4,30,1.4,ASC)
        for i in range(13):
            L=(3+i*1.1 if i<6 else 9.8-(i-6)*.95)
            for s in (-1,1): m.b(0 if s>0 else -L,3+i*1.75,-.5,L,1.6,1,(NEIGE,GL,NEIGE,GLU)[i%4],(0,0,s*38),pivot=(0,3+i*1.75,0))
        m.b(-1.8,1,-1.4,3.6,3.6,2.8,ARG); m.b(-1.1,1.8,1.2,2.2,2.2,.7,GIL,(0,0,45)); pic(m,0,25,0,2,5,GLU,n=3)
    for x,y in ((-6,20),(13,6),(4,-2)): m.b(x,y,0,1.5,1.5,1.5,GLU,(0,0,45))
def coeur_magma(m):
    m.b(-6,2,-6,12,12,12,L_('#ff7a1e','#ffb04a','#ff5212',l=.6)); 
    for x,y,z,w,h,d in ((-8,0,-8,7,6,7),(1,0,-8,7,7,7),(-8,0,1,6,7,7),(2,0,2,6,5,6),(-8,9,-8,6,7,7),(2,10,-8,6,6,6),(-8,10,2,7,6,6),(3,8,2,5,8,6)): m.b(x,y,z,w,h,d,BR)
    for x,z,b in ((-5,-3,16),(5,-4,-14),(-4,5,20)): pic(m,x,15,z,3,6,BRC,(0,0,b),3)
    for x,y in ((-10,18),(10,20),(0,24)): m.b(x,y,0,1.8,1.8,1.8,LAV,(20,30,45))
def ame(m):   # l'âme du Seigneur, sous sa couronne
    m.b(-4.5,3,-4.5,9,9,9,L_('#b26bff','#d9a8ff','#8f45e0',l=.75),(35,45,0)); m.b(-2.4,5.2,-2.4,4.8,4.8,4.8,L_('#ffffff','#f0dcff',l=.8),(20,20,0))
    for i in range(8):
        q=i*T_/8; m.b(6*math.cos(q)-2.3,14,6*math.sin(q)-2.3,4.6,2.6,4.6,OR,(0,-math.degrees(q),0)); pic(m,6*math.cos(q),16.4,6*math.sin(q),2.4,(7,4.4)[i%2],OR,(12*math.sin(q),0,-12*math.cos(q)),3)
    for i in range(20): q=i*.7; r=8.6-i*.28; m.b(r*math.cos(q)-.6,13-i*.75,r*math.sin(q)-.6,1.3,1.3,1.3,VIO,(i*20,30,0))
# --- objets du jeu de base
def baton_bois(m):
    with m.os((0,11,0),(0,0,-42)): m.b(-1.7,-12,-1.7,3.4,24,3.4,BOIS)
def ficelle(m):
    B=M('#e8e8e8','#d2d2d6'); m.b(-3.5,3,-3.5,7,13,7,B); [m.b(-4.4,4+i*2.6,-4.4,8.8,1.4,8.8,B,(0,i*18,5 if i%2 else -5)) for i in range(5)]; m.b(3,1,0,7,1.2,1.2,B,(0,0,-14)); m.b(-5,0,-5,10,2.6,10,BOIS); m.b(-5,16,-5,10,2.6,10,BOIS)
def lingot_or(m): lingot(OR,M('#ffe9a0','#fff4c8'))(m)
def lingot_fer(m): lingot(M('#d8d8de','#c4c4cc','#e8e8ee'),M('#ffffff','#f2f2f6'))(m)
def sucre(m):
    B=M('#ffffff','#eef0f6','#dfe3ee',bruit=.05); [m.b(-r,y,-r*.8,2*r,2.4,1.6*r,B,(0,y*9,0)) for r,y in ((9,0),(7,2.2),(5,4.4),(2.6,6.6))]; [m.b(x,y,z,1.7,1.7,1.7,B,(20,30,0)) for x,y,z in ((-9,0,7),(8,0,8),(3,0,9))]
def blaze(m):
    O=L_('#ffb52e','#ffd76a','#ff8f1a',l=.45); [m.b(-r,y,-r*.8,2*r,2.4,1.6*r,O,(0,y*9,0)) for r,y in ((9,0),(7,2.2),(5,4.4),(2.6,6.6))]; [m.b(x,y,0,1.6,1.6,1.6,O,(20,30,45)) for x,y in ((-7,12),(6,14),(0,17))]
def slime(m):
    m.b(-6,1,-6,12,12,12,M('#7fd64a','#93e65e','#6cc03a')); m.b(-8,3,-4.6,16,8,9.2,M('#7fd64a','#6cc03a')); m.b(-4.6,3,-8,9.2,8,16,M('#7fd64a','#6cc03a')); m.b(-3.6,9,6,3,3,1.4,M('#d6ffb8'))
def melon(m):
    V=M('#4f9a34','#6ab84a'); R=M('#f04a4a','#ff6a5e'); 
    for i,w in enumerate((8,13,16,18)): m.b(-w/2-1,i*2.6,-3,w+2,2.8,6,V); m.b(-w/2,i*2.6+1.6,-3.3,w,2.8,6.6,OR if i==0 else R)
    m.b(-9,10.6,-3.3,18,3,6.6,R); [m.b(x,y,3,1.4,2,.8,OR) for x,y in ((-6,10),(-2,7.4),(1.6,10.4),(4.6,8),(-3.6,11.6))]; [m.b(x,y,0,1.7,1.7,1.7,L_('#ffe48a',l=.5),(0,0,45)) for x,y in ((-10,18),(3,18),(11,15))]
def blocmagma(m):
    m.b(-8,0,-8,16,16,16,BR)
    for fc in range(3):
        with m.os((0,8,0),((0,0,0),(0,90,0),(-90,0,0))[fc]): [m.b(x,y,7.4,w,h,1,LAV) for x,y,w,h in ((-7,3,5,2),(-3,1,2,4),(1,4,5,2),(-6,-5,2,4),(-4,-5,6,2),(4,-3,2,5),(1,-1,3,2))]
def obsidienne(m): m.b(-8,0,-8,16,16,16,M('#1d1530','#2b1f47','#120d20','#3a2a5e'))
def membrane(m):
    B=M('#9a93b0','#b0a9c6','#857e9c'); [m.b(-9+i*2.6,2+abs(3-i)*.9,-1+(i%2)*.7,2.8,15-abs(3-i)*2.2,1.6,B,(0,0,(3-i)*5)) for i in range(7)]; m.b(-9,14,-1.4,18,2,3,M('#d9d0b4','#c9bf9f'),(0,0,6))
def glace(m): m.b(-8,0,-8,16,16,16,M('#6f9ef0','#86b2fa','#5a88de')); m.b(-5,4,7.6,6,1.4,.8,M('#c8dcff')); m.b(1,9,7.6,5,1.4,.8,M('#c8dcff'))
def vent(m):
    W=L_('#c8dcf4','#eef6ff','#a8c0e0',l=.18); m.b(-4,5,-4,8,8,8,W,(20,30,0))
    for i in range(24): q=i*T_/24; m.b(9*math.cos(q)-1.3,9+3.4*math.sin(q)-1,9*math.sin(q)*.6-1.3,2.6,2,2.6,W); (m.b(6.6*math.cos(q)-.8,9+7*math.sin(q)-.8,0,1.6,1.6,1.6,W) if i%2 else None)
def tige_breeze(m):
    with m.os((0,11,0),(0,0,-42)): m.b(-1.7,-12,-1.7,3.4,24,3.4,BLEUR); [m.b(-2.4,-9+i*6,-2.4,4.8,2,4.8,M('#a9c8f8','#d6e6ff')) for i in range(4)]
def manche_runique(m):
    with m.os((0,11,0),(0,0,-42)):
        m.b(-1.7,-13,-1.7,3.4,25,3.4,M('#4a2f1e','#5a3a26')); [m.b(-2.3,-10+i*7,-2.3,4.6,2,4.6,OR) for i in range(3)]; pic(m,0,-12,0,3.4,5,OR,(180,0,0),3); m.b(-2.6,11,-2.6,5.2,2.4,5.2,OR); [m.b(-.7,-6.4+i*7,1.2,1.4,3.6,.9,KA) for i in range(2)]; pic(m,0,13,0,3.4,4.4,KA,n=3)
def broyeur(m):
    m.b(-9,0,-9,18,4,18,FER); m.b(-8,4,-8,16,7,16,ROCHE); m.b(-9,11,-9,18,2,18,FERC); m.b(-9,13,-9,18,4,3,FER); m.b(-9,13,6,18,4,3,FER); m.b(-9,13,-6,3,4,12,FER); m.b(6,13,-6,3,4,12,FER)
    for s in (-1,1): [m.b(s*2.6-2.2,12.4,-6+i*2.4,4.4,4.4,2,FERC if i%2 else ROCHEF,(0,0,i*24)) for i in range(5)]
    m.b(-4,4.6,7.6,8,4.4,1.2,NOIR); [m.b(x,4.8,8,2,2,2,AMB) for x in (-3,0,1.6)]; [m.b(x,15.4,z,4,4,4,AMB if q else ROCHE,(20,30*q+15,10)) for q,(x,z) in enumerate(((-3.4,-2),(1,1)))]
def four(m):
    m.b(-8,0,-8,16,16,16,ROCHE); m.b(-8.6,14,-8.6,17.2,2.4,17.2,ROCHEF); m.b(-5,2,7.4,10,5,1.2,NOIR); m.b(-4,2,7.9,8,3,1.2,LAV); m.b(-5,9,7.4,10,3,1.2,NOIR); [pic(m,x,2.4,8.6,2,4,LAV,n=3) for x in (-2.6,0,2.6)]
def etabli(m):
    m.b(-8,0,-8,16,13,16,M('#9a6b3e','#8a5d34','#a97a4a')); m.b(-8.6,13,-8.6,17.2,3,17.2,M('#7a5030','#6b4428')); [m.b(-6.6+i*4.6,15.8,-6.6+j*4.6,4,.6,4,M('#c8995e','#d8aa70')) for i in range(3) for j in range(3)]; m.b(-5,4,7.6,2,7,1,FERC); m.b(1,5,7.6,5,2,1,FERC); m.b(3,7,7.6,1.4,4,1,BOIS)
def forge_r(m):
    m.b(-9,0,-9,18,5,18,ROCHEF); m.b(-7,5,-7,14,4,14,ROCHE); m.b(-6,8,-6,12,1.4,12,LAV); m.b(-10,9,-4,20,4,8,FER); m.b(-7,13,-4.6,14,2.4,9.2,FERC); pic(m,-10,11,0,4,6,FERC,(0,0,90),3); [m.b(s*8-1.6,5,-8.6,3.2,13,3.2,ROCHE) for s in (-1,1)]; [m.b(s*8-.7,8,-5.2,1.4,5,.8,KA) for s in (-1,1)]; m.b(-2,15,-2,4,1.4,4,LAV)
# --- petites scènes pour la récolte
def souche(m):
    m.b(-13,-2,-13,26,3,26,M('#5f8a34','#4f7a2c','#74a23f')); m.b(-8,1,-8,16,13,16,ECORCE); m.b(-7,13.4,-7,14,1.2,14,M('#a8793e','#bd8d50')); m.b(-4,13.8,-4,8,1.2,8,M('#c79a5c','#a8793e')); [pic(m,x,1,z,5,9,ECORCE,(a,0,b),3) for x,z,a,b in ((-9,5,20,60),(9,4,20,-60),(0,9,64,0),(-6,8,54,30))]
    m.b(-2,3,7.4,3.4,10,1.4,SEVE); m.b(-2.6,1,7.8,4.6,3,2.4,SEVE); m.b(3,6,7.4,2.4,7,1.2,SEVE); m.b(8,3,-4,1.4,8,2.6,SEVE); m.b(-1.4,13.8,2,2.8,1.4,6,SEVE)
    with m.os((9,1,9),(0,20,0),): R,T=m.pile[-1]; m.pile.append((R*.42,T)); seve(m); m.pile.pop()
    for x,z in ((-10,10),(-11,-4),(11,-9)): pic(m,x,1,z,2,5,M('#7fae3f'),(0,0,14),2)
def cratere(m):
    m.b(-14,-2,-14,28,3,28,M('#4f7a3c','#426a34','#5c8a48')); 
    for i in range(14): q=i*T_/14; m.b(9*math.cos(q)-2.6,.4,9*math.sin(q)-2.6,5.2,2.6+(i%3)*.8,5.2,M('#5a4636','#6b5443'),(0,-math.degrees(q),0))
    m.b(-6.4,.8,-6.4,12.8,.6,12.8,M('#2c2440','#241d36')); m.b(-4,2,-4,8,8,8,ASC,(30,40,10)); m.b(-2.4,3.6,-2.4,4.8,7.6,4.8,ASL,(30,40,10)); 
    for i in range(18): t=i/18; q=3.4*(1-t)+.8; m.b(6+t*20-q/2,11+t*22-q/2,-6-t*6,q,q,q,ASL if i%2 else ASC,(i*20,30,45))
    for i in range(9): q=i*T_/9; m.b(6.4*math.cos(q),1.8,6.4*math.sin(q),1.6,1.6,1.6,ASL,(20*i,30,0))
def tas(*c,l=0):
    B=M(*c,lueur=l)
    def f(m): [m.b(-r,y,-r*.8,2*r,2.4,1.6*r,B,(0,y*9,0)) for r,y in ((9,0),(7,2.2),(5,4.4),(2.6,6.6))]; [m.b(x,y,z,1.7,1.7,1.7,B,(20,30,0)) for x,y,z in ((-9,0,7),(8,0,8),(3,0,9))]
    return f
def neige(m): m.b(-8,0,-8,16,16,16,NEIGE)
def encre(m):
    N=M('#23262e','#2f333d','#191b21'); m.b(-6,0,-5,12,8,10,N); m.b(-4.4,7,-3.6,8.8,3,7.2,N); m.b(-2,9.6,-2,4,2.4,4,BOIS); m.b(-3,11.6,-2.6,6,2.4,5.2,N); m.b(-4,4,5,3,1.4,.6,M('#6a7286')); m.b(6,-.6,3,4,1,4,N); m.b(-9,-.6,4,4,1,3,N)
def tige_blaze(m):
    with m.os((0,11,0),(0,0,-42)): m.b(-1.9,-12,-1.9,3.8,24,3.8,L_('#ffb52e','#ffd76a','#ff8f1a',l=.4)); [m.b(-2.4,-9+i*6,-2.4,4.8,1.6,4.8,M('#c8741a','#a85c12')) for i in range(4)]
def os_(m):
    with m.os((0,11,0),(0,0,-42)): m.b(-1.6,-9,-1.6,3.2,18,3.2,OS); [m.b(s*2.2-2,y,-2,4,4,4,OS) for s in (-1,1) for y in (-12,8)]
def perle(m):
    C=M('#1f6b5e','#2a8a78','#17544a'); m.b(-5,1,-5,10,12,10,C); m.b(-6.4,3,-4,12.8,8,8,C); m.b(-4,3,-6.4,8,8,12.8,C); m.b(-2.4,5,6,4.8,4.8,.8,L_('#8ff0c8',l=.4)); m.b(-1,6,6.6,2,2.6,.6,NOIR)
def chair(m): 
    C=M('#8a4a3a','#a05a44','#6f7a3a'); m.b(-8,0,-5,14,3.4,10,C,(0,12,0)); m.b(-6,3.2,-4,11,3,8,C,(0,-14,0)); m.b(-3,6,-3,7,2.4,6,C,(0,20,0)); m.b(5,1,-2,5,2,2,OS)
def cuir(m):
    C=M('#a5613a','#b56f45','#8f5230'); m.b(-7,0,-6,14,1.8,12,C); [m.b(x,0,z,4,1.8,4,C,(0,a,0)) for x,z,a in ((-10,-8,30),(6,-8,-30),(-10,4,-30),(6,4,30))]; m.b(-5,1.8,-4,10,1.2,8,C)
def mousse(m): m.b(-8,0,-8,16,16,16,M('#5f8a34','#4f7a2c','#74a23f','#6a9638'))
def diamant(m):
    D=M('#5fe6de','#8ff5ee','#37c4c0','#c8fffb'); pic(m,0,9,0,14,-1,D) if False else None
    [m.b(-w/2,y,-w/2,w,2.2,w,D) for w,y in ((3,0),(6,2.2),(9,4.4),(12,6.6),(14,8.8),(11,11),(8,13.2))]; m.b(-3,9,7,3,3,.8,M('#ffffff'))
BARR=M('#5c6070','#6d7284','#4c505e')
def barreaux(m): m.b(-8,1,-1,16,2,2,BARR); m.b(-8,14,-1,16,2,2,BARR); [m.b(x-.9,0,-.9,1.8,17,1.8,BARR) for x in (-7,-2.4,2.4,7)]
def lanterne(*c):
    F=L_(*c,l=.7) if c else None
    def f(m):
        m.b(-6,0,-6,12,2,12,FER); m.b(-5,2,-5,10,1.4,10,FERC); [m.b(sx*5-.8,3,sz*5-.8,1.6,12,1.6,FER) for sx in (-1,1) for sz in (-1,1)]; m.b(-6,15,-6,12,2,12,FER); m.b(-4,17,-4,8,2,8,OR); [m.b(s*2-.6,19,-.6,1.2,3,1.2,OR) for s in (-1,1)]; m.b(-2.6,21.6,-.6,5.2,1.2,1.2,OR)
        if F: pic(m,0,3.4,0,7.6,11,F,(0,30,0),6); pic(m,1,3.4,1,4,6,L_('#ffffff',l=.6),(0,10,0),3)
    return f
def cage(ar,coin,ame_=None):
    def f(m):
        for a in (-1,1):
            for b in (-1,1): m.b(a*7-1,0,b*7-1,2,16,2,ar); [m.b(-8,y,b*7-1,16,2,2,ar) or m.b(b*7-1,y,-8,2,2,16,ar) for y in (0,14)] if a>0 else None
            [m.b(x-.6,1,a*7-.6,1.2,14,1.2,ar) or m.b(a*7-.6,1,x-.6,1.2,14,1.2,ar) for x in (-3.6,0,3.6)]; m.b(-7,7.4,a*7-.6,14,1.2,1.2,ar); m.b(a*7-.6,7.4,-7,1.2,1.2,14,ar)
        if coin: [m.b(x*7-1.7,y,z*7-1.7,3.4,3.4,3.4,coin) for x in (-1,1) for z in (-1,1) for y in (-.7,13.3)]
        if ame_: k=L_(*ame_,l=.8); m.b(-3,4,-3,6,6,6,k,(35,45,0)); [m.b(4.6*math.cos(q)-.7,3+q,4.6*math.sin(q)-.7,1.4,1.4,1.4,k) for q in (0,1.6,3.2,4.8,6.4,8)]
    return f
RO=('#ff6a3a','#ffb04a'); CY=('#6ff0e0','#aafff4','#4ad8c8'); PV=M('#5b6470','#4d5560','#6a7482','#5f8a4a'); SOLP=M('#565c66','#4b515b','#626974')
def scale(m,k,p,fn):
    R,T=m.pile[-1]; m.pile.append((R*k,T+R@np.array(p,float))); fn(m); m.pile.pop()
def sc1(m):
    m.b(-17,-3,-13,34,3,26,PV); m.b(-17,0,-13,34,21,3,PV); m.b(-17,0,-10,3,15,12,PV); m.b(12,0,-10,3,7,7,PV); cage(BARR,None,RO)(m)
    for x,z,h in ((-10,8,3),(9,9,2.4),(12,3,3)): m.b(x,0,z,3,h,3,PV,(0,20,0))
def sc2(m):
    m.b(-22,-3,-11,44,3,22,PV)
    with m.os((-11,0,-1)): cage(BARR,None)(m)
    scale(m,.86,(13,0,2),lanterne(*CY))
    K=L_(*CY,l=.8)
    for i in range(20): t=i/19; q=2.6-1.6*abs(t-.4); m.b(-11+24*t-q/2,8+17*math.sin(t*math.pi)*.9+t*3-q/2,-1+3*t-q/2,q,q,q,K,(i*23,i*31,0))
def coffre(m): m.b(-7,0,-6,14,8,12,M('#9a6b3e','#8a5d34','#a97a4a')); m.b(-7.6,8,-6.6,15.2,2,13.2,CUIRF); m.b(-7,10,-6,14,4,12,M('#a97a4a','#9a6b3e')); m.b(-1.4,6.4,5.6,2.8,4,1.6,OR)
def sc3(m):
    m.b(-22,-3,-13,44,3,26,M('#5f8a34','#4f7a2c','#74a23f')); m.b(-20,0,-11,24,2,22,SOLP); [m.b(x,2,-11,24 if x<-15 else 3,7,3,SOLP) for x in (-20,)]; m.b(-20,2,-8,3,7,18,SOLP)
    with m.os((-7,2,1)): cage(BARR,AMB,CY)(m)
    with m.os((13,0,3),(0,-10,0)): coffre(m)
    for x,y,k,fn in ((5,16,.3,os_),(12,20,.34,ficelle),(18,16,.3,os_)): scale(m,k,(x,y,4),fn)
def pousse(m):
    m.b(-10,-3,-10,20,3,20,M('#5f8a34','#4f7a2c','#74a23f')); m.b(-2.6,0,-2.6,5.2,11,5.2,ECORCE); [pic(m,x,0,z,3,5,ECORCE,(a,0,b),3) for x,z,a,b in ((-3,1,0,60),(3,1,0,-60),(0,3,60,0))]; m.b(-.8,2,2.3,1.8,8,.9,SEVE); m.b(2.2,4,-.6,.9,5,1.6,SEVE)
    F=M('#7fa63a','#8fb84a','#6c9430'); m.b(-7,11,-7,14,5,14,F); m.b(-5,16,-5,10,4,10,F); m.b(-3,20,-3,6,2,6,F); [m.b(x,9.4,z,1.8,2.6,1.8,SEVE) for x,z in ((-5,5),(4,5),(5,-3))]; scale(m,.34,(8,0,8),seve)
def attrape(m):
    m.b(-7,0,-7,14,3,14,AS); m.b(-5,3,-5,10,2,10,ORR); m.b(-2,5,-2,4,8,4,AS); m.b(-4,12.6,-4,8,1.6,8,ORR)
    for a in range(24): q=a*T_/24; m.b(9*math.cos(q)-1,24+9*math.sin(q)-1,-1,2,2,2,ORR,(0,0,math.degrees(q)))
    m.b(-3,21,-3,6,6,6,ASL,(35,45,0)); [pic(m,0,24,0,2.4,6,ASC,(0,0,b),3) for b in (0,90,180,270)]; [m.b(13*math.cos(q)-.7,24+11*math.sin(q),3*math.sin(q*3),1.5,1.5,1.5,ASL,(30,30,0)) for q in (.4,1.3,2.4,3.6,5.3)]
def foreuse(m):
    m.b(-11,-6,-11,22,6,22,ROCHE); [m.b(x,-1.6,z,4,2,4,AMB,(0,20,0)) for x,z in ((-9,5),(5,6),(6,-8),(-8,-7))]; [m.b(x,-4,10.4,3,3,1.4,AMB,(0,0,45)) for x in (-7,0,6)]
    [m.b(sx*7-1.2,0,sz*7-1.2,2.4,14,2.4,FER) for sx in (-1,1) for sz in (-1,1)]; m.b(-9,13,-9,18,7,18,FER); m.b(-9.6,20,-9.6,19.2,2,19.2,AMB); m.b(-6,15,8.6,8,4.4,1.2,NOIR); m.b(-5,15,9,6,2.6,1.2,LAV); m.b(4,22,-6,4,7,4,FERC); [m.b(4.6+i,30+i*2.4,-5.4,3-i*.4,2.4,3,M('#8a8f9c','#a0a5b2'),(0,20*i,0)) for i in range(3)]
    [m.b(-w/2,y,-w/2,w,2.2,w,FERC if i%2 else M('#8f94a6','#a6abbd'),(0,i*22,0)) for i,(w,y) in enumerate(((8,11),(7,9),(6,7),(5,5),(3.6,3),(2.2,1),(1.2,-1)))]
def autel(m):
    m.b(-12,-2,-12,24,2,24,SOLP); m.b(-8,0,-8,16,4,16,ROCHEF); m.b(-6,4,-6,12,5,12,ROCHE); m.b(-8,9,-8,16,2.4,16,ROCHEF); m.b(-5,11,-5,10,.7,10,KA)
    for x in (-1,1):
        for z in (-1,1): scale(m,.36,(x*9.6,0,z*9.6),cristal)
    scale(m,.62,(0,14,0),ame)
LG={'ambrine':(AMB,AMBL),'givrine':(GI,GIL),'braisite':(BR,LAV),'astrium':(AS,ASL)}
ROCHES={'ambrine':ROCHE,'givrine':ROCHEF,'braisite':M('#6b2a2a','#7a3434','#5a2222'),'astrium':M('#dcdca6','#cfcf98','#e8e8b8')}
OBJETS={**{'li-'+n:lingot(*v) for n,v in LG.items()},**{'mi-'+n:minerai(ROCHES[n],*v) for n,v in LG.items()},'seve':seve,'poussiere':poussiere,'cristal':cristal,'coeurbete':coeur_bete,'plume':plume,'ame':ame,'blocmagma':blocmagma,'bois':baton_bois,'ficelle':ficelle,'fer':lingot_fer,'sucre':sucre,'blaze':blaze,'slime':slime,'melon':melon,'obsidienne':obsidienne,
 'cuir':cuir,'mousse':mousse,'diamant':diamant,'os':os_calcine,'flamme':flamme,'plaque':plaque,'eclat':eclat_gele,'magma':coeur_magma,'or':lingot_or,'membrane':membrane,'glace':glace,'vent':vent,'breeze':tige_breeze,'manche':manche_runique,'barreaux':barreaux,'broyeur':broyeur,'four':four,'etabli':etabli,'forge':forge_r,'lanterne':lanterne(),'spawner':cage(BARR,AMB),
 **{'a-'+n:lanterne(*c) for n,c in {'araignee':('#ff4a4a','#ff8a7a'),'blaze':('#ffb42e','#ffe08a'),'noir':('#8a90a0','#b4bac8'),'slime':('#8cf03a','#c8ff8a'),'phantom':('#7f96ff','#c0ccff'),'cristal':('#c08aff','#e6ccff'),'spectre':('#6ff0e0','#aafff4'),'garde':('#f0e6c8','#ffffff')}.items()}}
LONGS={'ep-ambre':ep_ambre,'ep-givre':ep_givre,'ep-braise':ep_braise,'ep-astre':ep_astre,'hache':hache_braise,'arc':arc_givre,'marteau':marteau_ambre,'baton':baton_astre,'st-vitesse':vitesse,'st-force':force,'st-saut':saut,'st-soin':soin,'st-resistance':resistance,'st-invisible':invisible,'st-gel':gel,'st-elan':elan,'st-god':god}
def cadre(m,w,h,ay,ax,marge,emax=99):
    V=rot(ax,0,0)@rot(0,ay,0); P=np.array([V@p for O,U,Ve,*_ in m.f for p in (O,O+U,O+Ve,O+U+Ve)]); a,b=P.min(0),P.max(0); e=min(emax,(w-2*marge)/(b[0]-a[0]),(h-2*marge)/(b[1]-a[1])); c=(a+b)/2; e=float(e)
    return e,int(w/2-c[0]*e),int(h/2+c[1]*e)
def icone(nom,fn,t=112,tourne=0,ay=-32,ax=22):
    m=Modele()
    with m.os((0,0,0),(0,0,tourne)): fn(m)
    e,x,y=cadre(m,t*2,t*2,ay,ax,12); im,g=rendre(m,t*2,t*2,e,x,y,ay=ay,ax=ax,lueur=.45); a=im[:,:,3:]/255; k=np.maximum(a,np.clip(g.max(2,keepdims=True)/255*.8,0,1)); rgb=np.where(k>0,np.clip(im[:,:,:3]*a+g*.6,0,255)/np.maximum(k,.01),0)
    Image.fromarray(np.dstack([np.clip(rgb,0,255),k*255]).astype('uint8'),'RGBA').resize((t,t),Image.LANCZOS).save(f'out/i-{nom}.webp',quality=92)
def vue(nom,fn,w,h,cs,ay=-32,ax=18,marge=24,l=.75,emax=99):
    f=fond(w,h,cs[0],cs[1],cs[1],lum=cs[2]); m=Modele(); fn(m); e,x,y=cadre(m,w,h,ay,ax,marge,emax); im,g=rendre(m,w,h,e,x,y,ay=ay,ax=ax,lueur=l); poser(f,im,g); Image.fromarray(f.astype('uint8')).save(f'out/{nom}.webp',quality=90)
if __name__=='__main__':
    for n,fn in OBJETS.items(): icone(n,fn)
    for n,fn in LONGS.items(): icone(n,fn,tourne=-38,ay=-20,ax=8)
    icone('st-god',god,t=300,tourne=-38,ay=-20,ax=8)
    C={'a':'#c07a1a','g':'#3a86b8','b':'#c04a14','s':'#7a5ad0','v':'#6a35a0','f':'#5a8a24','t':'#2a8a80'}; NU=('#1a1620','#241d2c')
    for n,k in (('mi-ambrine','a'),('mi-givrine','g'),('mi-braisite','b'),('mi-astrium','s'),('eclat','g'),('coeurbete','f'),('plume','g'),('ame','v')): vue('m-'+n,OBJETS[n],380,238,(*NU,C[k]))
    for n,k in (('os','b'),('cristal','v'),('flamme','t'),('plaque','b')): vue('m-'+n,OBJETS[n],508,237,(*NU,C[k]))
    vue('m-seve',souche,508,237,('#141a10','#2a3a1c','#8a7a24'),ay=-28,ax=26,marge=16); vue('m-poussiere',cratere,508,237,('#0e1026','#241d4a','#5a4ac0'),ay=-28,ax=26,marge=14)
    for i,(fn,k) in enumerate(((sc1,'b'),(sc2,'t'),(sc3,'f'))): vue(f'f-{i+1}',fn,732,480,(*NU,C[k]),ay=-26,ax=22,marge=34,l=.6)
    for n,fn,k in (('pousse',pousse,'f'),('attrape',attrape,'s'),('foreuse',foreuse,'a'),('autel',autel,'v')): vue('f-'+n,fn,546,400,(*NU,C[k]),ay=-28,ax=20,marge=26,l=.6)
    N=[n for n in OBJETS if n[:2]=='a-' or n in('lanterne','spawner','barreaux','fer')]; o=Image.new('RGB',(12*116,4*116+1000),'#4a3826'); [o.paste(q:=Image.open(f'out/i-{n}.webp').convert('RGBA'),(i%12*116,i//12*116),q) for i,n in enumerate(N)]
    [o.paste(Image.open(f'out/f-{n}.webp').resize((460,int(460*Image.open(f"out/f-{n}.webp").height/Image.open(f"out/f-{n}.webp").width))),(i%3*464,464+i//3*340)) for i,n in enumerate(['1','2','3','pousse','attrape','foreuse','autel'])]; o.save('t.png')
