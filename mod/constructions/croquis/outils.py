"""Outils, épées, lingots, minerais bruts et machines de tous les jours. Un métal, une silhouette : écorce et ambre, glace et argent, basalte et lave, étoile et or."""
from materiaux import *
AMBC=M('#ffe0a0','#ffd080'); ROUGE=M('#b8342a','#d2463a','#942a24')
# --- manches : bas à -13, tête vers 16
def m_ambre(m,h=27):
    m.b(-1.4,-13,-1.4,2.8,h,2.8,BOI); [m.b(-1.9,-10.4+i*5,-1.9,3.8,1.6,3.8,RES) for i in range(3)]; m.b(-2.2,-15.6,-2.2,4.4,3.8,4.4,AMBL,(0,45,0)); pic(m,.8,3,0,1.6,5,BOI,(0,0,-58),2); m.b(4,4.4,-.6,3.6,2.2,1.2,FEU,(0,0,28))
def m_givre(m,h=27):
    m.b(-1.3,-11,-1.3,2.6,h-2,2.6,AZ); [m.b(-1.9,-9+i*6,-1.9,3.8,1.7,3.8,ARG) for i in range(3)]; pic(m,0,-10,0,3.8,6,GIL,(180,0,0),3)
def m_braise(m,h=27):
    m.b(-1.6,-13,-1.6,3.2,h,3.2,CUIRF); [m.b(-2.1,-11+i*6,-2.1,4.2,2,4.2,BRC) for i in range(3)]; m.b(-2.6,-15.8,-2.6,5.2,4,5.2,BR); m.b(-1.2,-14.8,2.2,2.4,2,.8,LAV)
def m_astre(m,h=27):
    m.b(-1.2,-12,-1.2,2.4,h,2.4,AS); [m.b(-1.8,-9.6+i*6,-1.8,3.6,1.5,3.6,ORR) for i in range(4)]; m.b(-1.9,-15.8,-1.9,3.8,3.8,3.8,ASL,(35,45,0))
# --- pioches
def pioche_ambrine(m):   # deux branches d'ambre qui retombent
    m_ambre(m)
    for s in (-1,1):
        for i in range(8): x=s*(2.4+i*1.75); y=18.4-i*i*.17; h=5.4-i*.5; m.b(x-1.1,y-h/2,-1.5+i*.1,2.2,h,3-i*.2,AMB,(0,0,-s*i*5)); (m.b(x-1.1,y+h/2-.9,-1.8,2.3,1.7,3.6,BOI,(0,0,-s*i*5)) if i<5 else None); (m.b(x-.8,y-h/2-.4,-1,1.6,1.1,2,AMBC,(0,0,-s*i*5)) if i>2 else None)
    m.b(-3,14.4,-2.6,6,7.4,5.2,BOI); m.b(-1.6,16.6,2.2,3.2,3.2,1,AMBL,(0,0,45)); m.b(-1,21,-.8,4,1.8,1.6,FEU,(0,0,24))
def pioche_givrine(m):   # deux grands glaçons
    m_givre(m)
    for s in (-1,1):
        for i in range(7): w=5.6-i*.66; m.b(s*(2.6+i*2)-1.1,18.2-i*i*.13-w/2,-1.6+i*.14,2.2,w,3.2-i*.28,GI if i%3 else GLF,(0,0,-s*i*4)); m.b(s*(2.6+i*2)-1.1,18.2-i*i*.13-w*.16,-1.9+i*.14,2.2,w*.34,3.8-i*.28,GIL,(0,0,-s*i*4))
        pic(m,s*15.4,13,0,2,5,GIL,(0,0,-s*122),3); pic(m,s*5,20,0,2.6,6.4,GI,(0,0,-s*34),3); pic(m,s*9.4,18.6,0,2.2,5,GLF,(0,0,-s*48),3)
    m.b(-2.8,14.4,-2.8,5.6,7,5.6,ARG); m.b(-1.6,16.4,2.4,3.2,3.2,1,GIL,(0,0,45)); pic(m,0,21,0,2.8,6,GI,n=3)
def pioche_braisite(m):   # un bloc de basalte à deux crocs
    m_braise(m); m.b(-7.4,14.6,-2.6,14.8,6.4,5.2,BR); m.b(-7.8,19.6,-3,15.6,1.8,6,BRC)
    for s in (-1,1): m.b(s*9-2.4,13.4,-2,4.8,6,4,BR,(0,0,-s*16)); m.b(s*11.8-1.8,10.8,-1.5,3.6,5.4,3,BRC,(0,0,-s*24)); pic(m,s*12.6,11.6,0,2.8,6,OSF,(0,0,180+s*14),3); m.b(s*5.4-2,16.4,2.1,4,1.4,.9,LAV,(0,0,-s*18)); m.b(s*9.4-1.4,14.6,1.7,2.8,1.3,.8,LAV,(0,0,-s*50))
    m.b(-1.8,14.8,2.2,3.6,5,1,LAV); pic(m,0,21,0,3,5,BRC,n=3)
def pioche_astrium(m):   # un croissant blanc dont les pointes flottent
    m_astre(m)
    for a in range(13):
        q=math.radians(28+a*10.3); t=abs(a-6)/6; w=4.6-2.2*t; x,y=14*math.cos(q),5+14*math.sin(q)
        m.b(x-w/2,y-1.3,-1.2,w,2.8,2.4,ASC if a%4 else AS,(0,0,math.degrees(q)-90)); m.b(x*.86-1.1,(y-5)*.86+4.4,-.8,2.2,1.4,1.6,ORR,(0,0,math.degrees(q)-90))
    for s in (-1,1): pic(m,s*14.6,9.4,0,2.6,6,ASL,(0,0,180+s*24),3)
    m.b(-2.4,14.8,-2.2,4.8,4.8,4.4,ORR,(0,0,45)); m.b(-1.5,15.7,1.8,3,3,1.1,ASL,(0,0,45)); pic(m,0,20.4,0,2.2,5,ASC,n=3)
# --- haches : la lame vers +x
def hache_ambrine(m):
    m_ambre(m,33)
    for i in range(8): h=6.4+i*1.35; m.b(1.6+i*1.35,13.4-h/2+i*.2,-1.5+i*.1,1.6,h,3-i*.2,AMB)
    for i in range(6): m.b(12.1-abs(i-2.5)*.7,6.2+i*2.7,-.7,1.6,2.9,1.4,AMBC)
    m.b(1.4,9.8,-1.8,7,1.8,3.6,BOI,(0,0,-8)); m.b(1.4,16.4,-1.8,6.4,1.8,3.6,BOI,(0,0,12)); m.b(5.4,11.9,1.1,3.2,3.2,.9,AMBL,(0,0,45)); m.b(-3,10,-2.2,5,8,4.4,BOI); pic(m,-2,14,0,3,7,BOI,(0,0,72),3); m.b(-8,16.6,-.8,4,2,1.6,FEU,(0,0,-30))
def hache_givrine(m):   # une lame de glace aux dents de givre
    m_givre(m,33)
    for i in range(7): h=7+i*1.5; m.b(1.8+i*1.4,13.6-h/2,-1.6+i*.12,1.5,h,3.2-i*.24,GI if i%3 else GLF); m.b(1.8+i*1.4,13.2-h*.1,-1.9+i*.12,1.5,1.5+i*.25,3.8-i*.24,GIL)
    for y,b,h in ((6,-122,5),(9.6,-102,5.6),(13.4,-90,6.4),(17.2,-78,5.6),(20.8,-58,5)): pic(m,10.6,y,0,3.2,h,GIL if h>6 else GI,(0,0,b),3)
    m.b(-2.8,9.8,-2.6,5.4,7.8,5.2,ARG); m.b(-1.5,12.2,2.2,3,3,1,GIL,(0,0,45)); [pic(m,-2,13.6+y,0,2.6,7,GI,(0,0,88+y*9),3) for y in (-2,2)]; pic(m,0,20,0,2.6,5,GIL,n=3)
def hache_braisite(m):   # un fer carré fendu, bordé de lave
    m_braise(m,33); m.b(1,8.4,-2,8.4,11,4,BR); m.b(8.6,6,-1.6,3,15.4,3.2,BR); m.b(11.4,5.4,-1,1.4,16.4,2,LAV); m.b(12.6,6.4,-.5,1,14,1,BRC)
    for x,y,w,r in ((3,15,5,-26),(5.4,11.4,4.4,30),(8.4,16.4,3.4,10)): m.b(x-1,y,1.7,w,1.2,.8,LAV,(0,0,r))
    m.b(-3,8.8,-2.6,5,10,5.2,BRC); [pic(m,-2.4,y,0,3,6,OSF,(0,0,90+r),3) for y,r in ((11,16),(16,-12))]; pic(m,0,19,0,3.4,6,BR,n=3)
def hache_astrium(m):   # deux croissants, le grand détaché du manche
    m_astre(m,33)
    for a in range(11): q=math.radians(-62+a*12.4); t=abs(a-5)/5; w=5-2.8*t; m.b(2.4+9.4*math.cos(q)-w/2,13.6+10*math.sin(q)-1.3,-1.2,w,2.8,2.4,ASC,(0,0,math.degrees(q))); m.b(2.4+(9.4-w*.6)*math.cos(q)-.7,13.6+(10-w*.6)*math.sin(q)-1.2,-1.5,1.3,2.5,3,ORR,(0,0,math.degrees(q)))
    m.b(-2.4,11.2,-2.2,4.8,4.8,4.4,ORR,(0,0,45)); m.b(-1.5,12.1,1.8,3,3,1.1,ASL,(0,0,45)); m.b(4.4,12.4,-1,2.4,2.4,2,ASL,(0,0,45)); [pic(m,-2,13.6,0,2.4,7,ASC,(0,0,a),3) for a in (64,116)]
# --- pelles
def lame(m,l,y,pas,mat,ep=1.8): [m.b(-w/2,y+i*pas,-ep/2,w,pas+.1,ep,mat) for i,w in enumerate(l)]
def pelle_ambrine(m):   # une grande feuille d'ambre et sa nervure
    m_ambre(m,23); lame(m,(3.4,6.4,8.6,9.6,9.8,9,7.4,5,2.6),9,2,AMB); [m.b(s*(w/2)-.5,9+i*2,-1.1,1,2.1,2.2,AMBC) for i,w in enumerate((3.4,6.4,8.6,9.6,9.8,9,7.4,5)) for s in (-1,1)]
    m.b(-.9,7,-1.5,1.8,15,3,BOI); [pic(m,0,y,0,1.3,4.6,BOI,(0,0,-s*48),2) for y in (11,15,18.4) for s in (-1,1)]; m.b(-2.4,6,-2.2,4.8,3.4,4.4,RES)
def pelle_givrine(m):   # un cristal taillé en pointe
    m_givre(m,23); lame(m,(6,8,9,8.4,7.2,5.6,3.8,1.8),10.4,2.2,GI); lame(m,(3.4,4.4,4.4,3.6,2.6,1.6),11.6,2.2,GIL,2.5); [pic(m,s*3.6,12,0,2.4,8,GLF,(0,0,-s*28),3) for s in (-1,1)]; m.b(-4.4,8,-2,8.8,2.8,4,ARG); m.b(-1.3,7.8,1.7,2.6,2.6,.9,GIL,(0,0,45))
def pelle_braisite(m):   # une plaque carrée qui sort du feu
    m_braise(m,23); m.b(-5.4,10,-1.4,10.8,13,2.8,BR); [m.b(s*5.6-.8,9.4,-1.8,1.6,12,3.6,BRC) for s in (-1,1)]; m.b(-4.8,22.6,-1,9.6,2,2,LAV); [m.b(x,24.2,-.6,1.8,2.2,1.2,BRC) for x in (-4,-.9,2.2)]
    for x,y,w,r in ((-3.4,12,6,38),(-1,16.4,5,-34),(-3.6,19.4,4,12)): m.b(x,y,1.2,w,1.2,.7,LAV,(0,0,r))
    m.b(-3.4,7.6,-2.4,6.8,3.4,4.8,BRC)
def pelle_astrium(m):   # un anneau blanc autour d'une étoile
    m_astre(m,23)
    for a in range(18): q=a*T_/18; m.b(6*math.cos(q)-1.5,16.6+7*math.sin(q)-1.3,-.9,3,2.6,1.8,ASC,(0,0,math.degrees(q)))
    for a in range(14): q=a*T_/14; m.b(4.2*math.cos(q)-.8,16.6+5*math.sin(q)-.8,-1.2,1.6,1.6,2.4,ORR,(0,0,math.degrees(q)))
    m.b(-1.8,14.8,-1.3,3.6,3.6,2.6,ASL,(0,0,45)); pic(m,0,22.8,0,4,5.4,ASC,n=4); m.b(-2.6,6.6,-2,5.2,3.2,4,ORR)
# --- marteaux : trois blocs de large, une tête énorme
def marteau_ambrine(m):   # un tonneau d'ambre cerclé d'écorce
    m_ambre(m,25); m.b(-9,11,-5,18,10,10,AMB); [m.b(x-1.2,10.2,-5.8,2.4,11.6,11.6,BOI) for x in (-5.4,5.4)]; [m.b(s*9.6-.9,12.4,-3.6,1.8,7.2,7.2,AMBC) for s in (-1,1)]; m.b(-2.2,13.8,4.4,4.4,4.4,1.2,AMBL,(0,0,45)); m.b(-4,20.6,-3,8,1.6,6,BOI); m.b(-3,21.8,-1,4,1.6,3,FEU,(0,0,14)); m.b(1,21.8,-2,3.4,1.5,3,FEU,(0,0,-12))
def marteau_givrine(m):   # un bloc de glace hérissé
    m_givre(m,25); m.b(-8,11.4,-4.6,16,9.2,9.2,GI); [m.b(s*8.8-1.4,10.4,-5.4,2.8,11.2,10.8,ARG) for s in (-1,1)]; m.b(-2,10.6,-5.2,4,10.8,10.4,ARG); m.b(-1.6,14.4,4.8,3.2,3.2,1,GIL,(0,0,45)); [m.b(x-1.2,13.4,4.3,2.4,5.2,.8,GIL,(0,0,20)) for x in (-5,5)]
    for x,h in ((-6,6),(-3.6,4),(3.6,4.4),(6,6.4)): pic(m,x,11.6,0,2.6,h,GI,(180,0,0),3)
    for x,h,b in ((-5,5,16),(0,8,0),(5,5,-16)): pic(m,x,20.4,0,3,h,GI,(0,0,b),3)
def marteau_braisite(m):   # un roc fendu par la lave
    m_braise(m,25); m.b(-9.4,10.4,-5.4,18.8,11.2,10.8,BR); [m.b(s*9.6-1.2,11.6,-4.2,2.4,8.8,8.4,BRC) for s in (-1,1)]; [pic(m,s*10.4,16+y,z,2.6,4.4,OSF,(0,0,-s*90),3) for s in (-1,1) for y,z in ((-2.4,-2),(2.4,2))]
    for x,y,w,r in ((-8,13,6,34),(-3.6,16.6,6,-28),(1.4,13.6,6,36),(5.4,17.6,4.4,-20)): m.b(x,y,4.9,w,1.5,1,LAV,(0,0,r))
    for x,z in ((-5,1),(1,-2),(5,2)): m.b(x-1.4,21.2,z-1.4,2.8,1,2.8,LAV); m.b(-10,21.4,-2,3,1.6,4,BRC); m.b(7,21.4,-4,3,2.2,4,BRC)
def marteau_astrium(m):   # deux masses qui flottent autour d'une étoile
    m_astre(m,23)
    for s in (-1,1): m.b(s*7.6-3.4,11.2,-5,6.8,10.4,10,ASC); m.b(s*4.6-.8,10.6,-5.5,1.6,11.6,11,ORR); m.b(s*11.2-.7,13.2,-3,1.4,6.4,6,AS); m.b(s*7.6-1.5,14.9,4.7,3,3,.9,ASL,(0,0,45)); pic(m,s*8,21.2,0,2.6,4.6,ORR,(0,0,-s*18),3)
    m.b(-2.4,14,-2.4,4.8,4.8,4.8,ASL,(35,45,0)); m.b(-2,10,-2,4,2.2,4,ORR); pic(m,0,20.4,0,2.4,5,ASC,n=3)
# --- épées simples : plus courtes que les grandes armes
def epee_ambrine(m):   # lame en feuille, garde en branche
    m.b(-1.2,-12,-1.2,2.4,13,2.4,BOI); [m.b(-1.6,-10.6+i*3.6,-1.6,3.2,1.4,3.2,RES) for i in range(3)]; m.b(-1.9,-14.6,-1.9,3.8,3.6,3.8,AMBL,(0,45,0))
    for s in (-1,1): pic(m,s*1.4,1.6,0,3,9,BOI,(0,0,-s*58),3); m.b(s*7.6-1.5,6.4,-.7,3,2.1,1.4,FEU,(0,0,s*40))
    m.b(-2.8,.4,-1.9,5.6,3.6,3.8,BOI); lame(m,(4.6,5.8,6.8,7.4,7.4,7,6.4,5.6,4.6,3.2,1.6),4,2.3,AMB); [m.b(s*w/2-.5,4+i*2.3,-.5,1,2.4,1,AMBC) for i,w in enumerate((4.6,5.8,6.8,7.4,7.4,7,6.4,5.6,4.6,3.2)) for s in (-1,1)]; m.b(-.8,4,-1.2,1.6,15,2.4,BOI); m.b(-1.4,11,-1.3,2.8,2.8,2.6,AMBL,(0,0,45))
def epee_givrine(m):   # un glaçon droit, garde en ailes d'argent
    m.b(-1.1,-11,-1.1,2.2,12,2.2,AZ); [m.b(-1.5,-9.6+i*3.6,-1.5,3,1.2,3,ARG) for i in range(3)]; pic(m,0,-10.6,0,3.2,5,GIL,(180,0,0),3); m.b(-2.4,.6,-1.9,4.8,4,3.8,ARG); m.b(-1.3,1.3,1.5,2.6,2.6,.9,GIL,(0,0,45))
    for s in (-1,1): pic(m,s*2,3,0,3,8,ARG,(0,0,-s*70),3); pic(m,s*2,5,0,2.4,7,GI,(0,0,-s*32),3)
    lame(m,(5.4,5.4,5,5,4.6,4.6,4.2,3.8,3.2,2.4,1.4),4.6,2.4,GI); m.b(-.7,4.6,-1.2,1.4,19,2.4,GIL)
def epee_braisite(m):   # un couperet de basalte, tranchant de lave
    m.b(-1.3,-13,-1.3,2.6,14,2.6,CUIRF); [m.b(-1.7,-11.6+i*4,-1.7,3.4,1.5,3.4,BRC) for i in range(3)]; m.b(-2.2,-15.6,-2.2,4.4,3.6,4.4,BR); m.b(-5.4,.4,-2.2,10.8,3.8,4.4,BR); [pic(m,s*4.8,2,0,2.8,6,OSF,(0,0,-s*64),3) for s in (-1,1)]; m.b(-1.7,1.2,1.9,3.4,2.4,.8,LAV)
    for i in range(9): w=7.6 if i<7 else 7.6-(i-6)*2.4; m.b(-3.8,4.2+i*2.6,-1.1,w,2.7,2.2,BR); m.b(-3.8+w-.3,4.2+i*2.6,-.6,1.3,2.7,1.2,LAV)
    for y,r in ((7,34),(13,-30),(18,30)): m.b(-2.8,y,1,4.6,1.1,.6,LAV,(0,0,r)); m.b(-4.4,y+2,-.8,1.4,2.4,1.6,BRC)
def epee_astrium(m):   # lame blanche au cœur de nuit, garde en croissant d'or
    m.b(-1,-11,-1,2,12,2,AS); [m.b(-1.4,-9.6+i*3.6,-1.4,2.8,1.1,2.8,ORR) for i in range(3)]; m.b(-1.7,-14.4,-1.7,3.4,3.4,3.4,ASL,(35,45,0))
    for a in range(11): q=math.radians(200+a*14); m.b(7*math.cos(q)-1.2,8.4+7*math.sin(q)-1,-1.1,2.4,2,2.2,ORR,(0,0,math.degrees(q)-90))
    m.b(-1.7,2.6,-1.6,3.4,3.4,3.2,ASL,(0,0,45)); lame(m,(3.4,4.6,5,5,4.8,4.4,4,3.4,2.6,1.4),6.6,2.5,ASC); m.b(-.8,6.6,-1.2,1.6,17,2.4,AS); m.b(-1,19,-1.3,2,2,2.6,ASL,(0,0,45))
# --- lingots : même moule, chacun sa marque
def barre(m,a): m.b(-9,0,-5,18,2.6,10,a); m.b(-8.2,2.6,-4.3,16.4,2.4,8.6,a); m.b(-7.2,5,-3.5,14.4,1.4,7,a)
def lingot_ambrine(m): barre(m,AMB); [m.b(x-1.1,-.4,-5.5,2.2,7.4,11,BOI) for x in (-5.4,5.4)]; m.b(-2,6,-2,4,1.4,4,AMBL,(0,45,0)); m.b(5,7,-3,4,1.3,2.4,FEU,(0,24,10)); m.b(-6.4,6.4,-2.6,12.8,.5,1.2,AMBC)
def lingot_givrine(m): barre(m,GI); [m.b(s*8.4-1.4,-.4,-5.4,2.8,5.4,10.8,ARG) for s in (-1,1)]; [pic(m,x,6,z,w,h,GIL if i==1 else GI,(a,0,b),3) for i,(x,z,w,h,a,b) in enumerate(((-3.4,0,2.8,6,0,24),(0,0,3.4,9,0,0),(3.2,1,2.6,5,10,-24)))]; m.b(-6.6,5.9,1.6,13,.8,1.6,NEIGE)
def lingot_braisite(m):
    barre(m,BR); [m.b(x,y,z,w,1.3,.9,LAV,(0,0,r)) for x,y,z,w,r in ((-7.4,1,4.6,6,18),(-1.6,2,4.6,5,-22),(3,1.2,4.6,5,20))]; [m.b(x,6,z,w,.9,d,LAV) for x,z,w,d in ((-6,-1,5,1.5),(-1.6,-2.6,1.6,5),(0,1,5.6,1.5))]; [m.b(x,-.5,-5.5,3,3.4,11,BRC) for x in (-9.6,6.6)]; pic(m,4,6,-1.4,2.4,4.4,OSF,(0,0,-16),3)
def lingot_astrium(m): barre(m,AS); [m.b(x-.9,-.3,-5.4,1.8,7,10.8,ORR) for x in (-6.2,6.2)]; m.b(-2.2,5.6,-2.2,4.4,1.6,4.4,ASC,(0,45,0)); m.b(-1.3,6.6,-1.3,2.6,2,2.6,ASL,(0,45,0)); [m.b(x,y,0,q,q,q,ASL,(30,20,45)) for x,y,q in ((-8,11,1.7),(5,13,2),(9.6,9,1.3))]; m.b(-4.8,2.8,4.1,9.6,1.1,.6,ASC)
# --- minerais bruts
def brut_ambrine(m):   # une goutte d'ambre prise dans la roche
    for x,y,z,w,h,d in ((-7,0,-5,14,5,11),(-5,4.4,-4.4,11,5,9),(-3,9,-3,7,3.4,6)): m.b(x,y,z,w,h,d,AMB)
    for x,y,z,w,h,d in ((-9,-1,-6,7,5,7),(3,-1,-2,7,4.4,7),(-8,4,-5,4.4,4,5),(-1,11,-4,5,2.6,4)): m.b(x,y,z,w,h,d,ROCHE)
    m.b(-2.6,3.4,5,4.6,4.6,1.2,AMBL,(0,0,45)); m.b(-3,9.4,2.6,2,2,.8,AMBC); m.b(-.9,4.6,6,1.4,2.4,.6,BOI)
def brut_givrine(m):
    m.b(-8,0,-6,16,4,12,ROCHEF); m.b(-6,3.4,-5,7,3,8,ROCHEF); m.b(2,3.4,-4,5,2.6,7,ROCHE)
    for x,z,w,h,a,b,k in ((0,0,6.4,15,0,6,GI),(-5,1,5,10,0,36,GLF),(5,1,5,11,0,-34,GI),(1,4.4,4,8,34,-8,GIL),(-3,-3,4,11,-18,18,GLF)): m.os((x,3,z),(a,0,b)); m.b(-w/2,0,-w/2,w,h*.55,w,k); pic(m,0,h*.55,0,w,h*.5,k,n=3); m.pile.pop()
    m.b(-7,3.8,2,5,1.4,4,NEIGE); m.b(3,5.6,1,4,1.2,4,NEIGE)
def brut_braisite(m):
    for x,y,z,w,h,d,k in ((-8,0,-6,10,7,12,BR),(0,0,-5,8,5.4,11,BR),(-6,6,-4,8,4.4,8,BR),(3,4.6,-4,5,4,7,BRC)): m.b(x,y,z,w,h,d,k)
    for x,y,z,w,r in ((-7,2,5.6,7,28),(-1,3.4,5.6,6,-30),(3,1.6,5.6,4.4,24),(-5,7.6,3.6,6,-20)): m.b(x,y,z,w,1.5,1,LAV,(0,0,r))
    for x,z,w,h,a,b in ((-2,0,4,9,0,8),(-6,1,3,6,0,34),(4,1,3.4,7,10,-28)): pic(m,x,8 if x<0 else 7,z,w,h,ROUGE,(a,0,b),3); pic(m,x,8,z+.9,w*.45,h*.8,LAV,(a,0,b),3)
def brut_astrium(m):   # un morceau de météore
    for x,y,z,w,h,d,k in ((-8,1,-5,15,7,10,AS),(-6,7,-5,11,4,9,AS),(-5,-1,-4,10,3,8,AS),(4,3,-4,5,5,8,AS)): m.b(x,y,z,w,h,d,k)
    for x,y,w in ((-5,3,3),(2,6,3.6),(-2,8.4,2.4),(5,3,2)): m.b(x-w/2,y-w/2,4.6,w,w,1.4,ORR,(0,0,45)); m.b(x-w/4,y-w/4,5.6,w/2,w/2,.8,ASL,(0,0,45))
    for x,z,w,h,a,b in ((-1,0,4,9,0,10),(-5,0,3,6,0,38),(4,1,3.4,7,0,-30)): pic(m,x,9.6,z,w,h,ASC,(a,0,b),3)
    [m.b(x,y,0,q,q,q,ASL,(30,20,45)) for x,y,q in ((-10,13,1.8),(9,15,2),(11,8,1.4))]
# --- minerais dans la roche : ce qui dépasse d'une face, posée en z = 0, de -8 à 8
def gangue_ambrine(m):
    for x,y,w,r in ((-4,3.4,4.6,0),(3.4,4.4,3.4,20),(1.4,-2.6,5,8),(-4.6,-4.6,3.2,-14),(5.4,-6,2.4,0)):
        m.b(x-w/2-.7,y-w/2-.5,-.4,w+1.4,w+1,.7,BOI,(0,0,r)); m.b(x-w/2,y-w/2,-.4,w,w,1.7,AMB,(0,0,r)); m.b(x-w*.24,y-w*.1,.9,w*.5,w*.42,.8,AMBL,(0,0,r))
def gangue_givrine(m):
    for x,y,w,h,r in ((-3.6,-.6,2.6,7.4,18),(-5.4,-1.4,1.8,4.6,48),(3,1.4,2.8,6.4,-16),(5,.6,1.8,4.4,-46),(.4,-7,2.4,5.6,4),(-1.8,-6.8,1.6,3.6,38)):
        with m.os((x,y,0),(14,0,r)): m.b(-w/2,-.6,-.8,w,h*.72,2.2,GI); m.b(-w*.3,h*.72-.6,-.6,w*.6,h*.3,1.6,GIL); m.b(-.35,.2,1.1,.7,h*.56,.6,GIL)
def gangue_braisite(m):
    for x,y,w,r in ((-7,3,6,-24),(-2.4,1.2,5,30),(1.6,4,5.6,-14),(-3,-3.4,6.4,22),(2.4,-2.2,4.8,-40),(-6.4,-6.4,4,8)): m.b(x,y,-.3,w,1.3,.8,LAV,(0,0,r)); m.b(x-.5,y-1,-.4,w+1,1.1,.9,BR,(0,0,r))
    for x,y,w,h,a in ((-3,2.6,2.6,3.4,64),(3.4,-1.4,3,3.8,52),(-1,-5.4,2.2,2.8,70)): pic(m,x,y,0,w,h,ROUGE,(a,0,0),3); m.b(x-.45,y-.45,h*.5,.9,.9,1.2,LAV)
def gangue_astrium(m):
    for x,y,w in ((-3.8,3.6,3.8),(3.6,1.4,4.6),(-2.6,-3.8,4.2),(4.4,-5.4,2.6),(4.8,6,2)): m.b(x-w/2,y-w/2,-.4,w,w,1.2,AS,(0,0,45)); m.b(x-w*.34,y-w*.34,.5,w*.68,w*.68,.8,ASC,(0,0,45)); m.b(x-w*.17,y-w*.17,1,w*.34,w*.34,1,ASL,(0,0,45)); [m.b(x+c*w*.72-.4,y+d*w*.72-.4,-.3,.8,.8,.7,ORR) for c,d in ((1,0),(-1,0),(0,1),(0,-1))]
GANGUES={g:globals()['gangue_'+g] for g in LG}
OUTILS={f'{p}_{g}':globals()[f'{p}_{g}'] for p in ('epee','pioche','hache','pelle','marteau') for g in LG}
PETITS={f'{p}_{g}':globals()[f'{p}_{g}'] for p in ('lingot','brut') for g in LG}
def icone32(fn,tourne=0,ay=-32,ax=22,t=112,cote=32):
    """Rend un dessin en icône du jeu, sans halo et aux bords nets."""
    m=fn if isinstance(fn,Modele) else Modele()
    if m is not fn:
        with m.os((0,0,0),(0,0,tourne)): fn(m)
    e,x,y=cadre(m,t*2,t*2,ay,ax,4); im,_=rendre(m,t*2,t*2,e,x,y,ay=ay,ax=ax,lueur=0)
    # moyenne en couleur prémultipliée, pour ne pas noircir les bords
    a=np.array(im,float); a[:,:,:3]*=a[:,:,3:]/255; n=np.asarray([np.asarray(Image.fromarray(a[:,:,i].astype('float32'),'F').resize((cote,cote),Image.BOX)) for i in range(4)]).transpose(1,2,0); k=n[:,:,3:]
    return Image.fromarray(np.dstack([np.clip(n[:,:,:3]*255/np.maximum(k,1),0,255),np.where(k>105,255,0)]).astype('uint8'),'RGBA')
if __name__=='__main__':
    L=[(n,icone32(f,-42,-20,8),f,1) for n,f in OUTILS.items()]+[(n,icone32(f),f,0) for n,f in PETITS.items()]
    o=Image.new('RGB',(8*136,(len(L)+7)//8*136),(139,139,139))
    for i,(n,q,*_) in enumerate(L): q=q.resize((128,128),0); o.paste(q,(i%8*136+4,i//8*136+4),q)
    o.save('/tmp/outils.png')
