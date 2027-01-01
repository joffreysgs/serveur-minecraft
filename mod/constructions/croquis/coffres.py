"""Les coffres à runes, et la rune."""
from materiaux import *
AMBC=M('#ffe0a0','#ffd080'); PIERRE=M('#6a6482','#787292','#5b5572'); PIERREF=M('#47425c','#524c69'); CREUX=M('#2b2738','#332e43'); BL=M('#ffffff',lueur=.7)
GLYPHE=['...#...','..###..','.#.#.#.','...#...','.#####.','...#...','.#...#.','.#...#.','..###..']
def rune(charge=1.):   # une tablette de pierre ; le signe s'allume de bas en haut
    def f(m):
        for x,w,h in ((-7,14,15),(-5.6,11.2,18),(-4,8,20.4)): m.b(x,11-h/2,-1.7,w,h,3.4,PIERRE if w>12 else PIERREF)
        m.b(-5.6,3.6,1.4,11.2,14.8,.7,PIERREF); m.b(-4.9,4.3,1.8,9.8,13.4,.5,CREUX)
        for j,l in enumerate(GLYPHE):
            for i,k in enumerate(l):
                if k=='#': m.b(-4.4+i*1.26,15.2-j*1.3,2.1,1.26,1.3,.9,KA if (8.5-j)/9<charge else PIERRE)
        if charge>=1: [m.b(x,y,0,q,q,q,KA,(20,30,45)) for x,y,q in ((-10,19,1.6),(10,16,1.9),(9,4,1.2),(-9.6,5,1.3))]
    return f
def logettes(m,n,runes,z,y):   # les cases à runes, sur le devant du couvercle
    for i in range(n):
        x=(i-(n-1)/2)*3.3; m.b(x-1.4,y,z,2.8,2.8,.7,NOIR); m.b(x-.95,y+.45,z+.5,1.9,1.9,.6,PIERREF); m.b(x-.4,y+.9,z+1,.8,1,.3,PIERRE)
        if runes[i]: allumee(m,n,i,z,y)
def allumee(m,n,i,z,y): x=(i-(n-1)/2)*3.3; m.b(x-1,y+.4,z+.55,2,2,.7,KA); m.b(x-.45,y+.85,z+1.15,.9,1.1,.3,BL)
def couvercle(m,angle): return m.os((0,9.4,-7),(-angle,0,0))
def corps(m,a,coins,lueur_):
    m.b(-8,0,-7,16,9.4,14,a); [m.b(sx*7.4-1.2,-.6,sz*6.4-1.2,2.4,10.2,2.4,coins) for sx in (-1,1) for sz in (-1,1)]
    m.b(-6.8,8.9,-5.8,13.6,.8,11.6,lueur_)   # caché par le couvercle fermé : toutes les positions ont ainsi les mêmes boîtes
def co_ambrine(ouvert=0,runes=(1,)*5):   # un vieux tronc et ses fenêtres d'ambre
    def f(m):
        corps(m,BOI,RES,AMBL); m.b(-5.8,1.2,6.5,11.6,6.4,1.1,AMB); [m.b(x-.6,.8,6.8,1.2,7.2,1.1,BOI) for x in (-3,3)]; [m.b(s*7.6-.5,1.4,-4.6,1.1,6,9.2,AMB) for s in (-1,1)]
        m.b(-1.8,4.2,7.2,3.6,4,1.3,RES); m.b(-1,5,8.1,2,2,.8,AMBL,(0,0,45))
        with couvercle(m,ouvert):
            m.b(-8.5,0,-.5,17,3.8,15,BOI); m.b(-7.4,3.8,.7,14.8,2.2,12.6,BOI); m.b(-5.4,5.4,2.4,10.8,1.2,9.2,AMB); [m.b(x-1,-.3,-.9,2,4.6,15.8,RES) for x in (-7.2,7.2)]; logettes(m,4,runes,14.3,.5)
            pic(m,-6,5,3,2.2,7,BOI,(0,0,34),3); pic(m,-4.6,5.4,3,1.5,4.4,BOI,(0,0,-22),2); m.b(-11,10,2.4,3.2,2,1.4,FEU,(0,0,24)); m.b(3.4,6,8,4.4,1.3,3,FEU,(0,20,0)); m.b(5,6.6,4,3,1.2,3.6,FEU,(0,-18,8))
    return f
def co_givrine(ouvert=0,runes=(1,)*5):   # un bloc de glace cerclé d'argent
    def f(m):
        corps(m,GI,ARG,GIL); m.b(-8.4,3.6,-7.4,16.8,1.6,14.8,ARG); m.b(-5.4,1,6.6,10.8,2.2,.8,GIL); m.b(-2,4,7.2,4,4.2,1.3,ARG); m.b(-1.1,5,8.1,2.2,2.2,.9,GIL,(0,0,45))
        with couvercle(m,ouvert):
            m.b(-8.5,0,-.5,17,3.8,15,ARG); m.b(-7.4,3.8,.7,14.8,2.4,12.6,GI); m.b(-7.8,5.8,1,9,1.1,12,NEIGE); logettes(m,4,runes,14.3,.5)
            [pic(m,x,.2,14.6,1.7,h,GI,(180,0,0),3) for x,h in ((-7.6,5),(7.6,4.4))]; [pic(m,x,0,6+z,1.6,h,GI,(180,0,0),3) for x,z,h in ((-8.6,-3,4),(-8.6,1,5.6),(8.6,-2,5),(8.6,3,3.6))]
            for x,z,w,h,a,b in ((3,4,3.4,10,-10,-8),(5.6,5,2.6,7,-4,-30),(1,5.4,2.4,6.4,0,20),(4.4,8,2.2,5,24,-12)): pic(m,x,5.6,z,w,h,GIL if h>9 else GI,(a,0,b),4)
    return f
def co_braisite(ouvert=0,runes=(1,)*5):   # un coffre de basalte qui garde sa lave
    def f(m):
        corps(m,BR,BRC,LAV)
        for x,y,w,r in ((-6.6,2,5.4,28),(-2.6,4.2,4,-34),(1.8,1.6,5.2,30),(4,5.6,3.4,-18)): m.b(x,y,6.7,w,1.1,.9,LAV,(0,0,r))
        for s in (-1,1): m.b(s*7.7-.5,2.4,-4,1,1.1,7.6,LAV,(20,0,0)); m.b(s*8.6-.8,4.6,-2,1.6,1.6,4,OSF); 
        m.b(-2.3,3.6,7.2,4.6,4.8,1.4,BRC); m.b(-1.2,4.8,8.3,2.4,2.4,.7,LAV)
        with couvercle(m,ouvert):
            m.b(-8.7,0,-.7,17.4,4,15.4,BR); m.b(-7.2,4,.9,14.4,2.2,12.2,BRC); m.b(-4.6,5.7,3,9.2,.9,1.2,LAV,(0,16,0)); m.b(-3,5.7,8,7.4,.9,1.2,LAV,(0,-22,0)); logettes(m,5,runes,14.5,.6)
            for s in (-1,1):
                with m.os((s*7.6,3.6,7),(0,0,-s*62)): m.b(-1.7,0,-1.7,3.4,4,3.4,OSF); m.os((0,3.6,0),(0,0,s*50)); m.b(-1.3,0,-1.3,2.6,4,2.6,OSF); pic(m,0,3.6,0,2.2,5,BRC,(0,0,s*16),3); m.pile.pop()
    return f
def co_astrium(ouvert=0,runes=(1,)*5):   # une nuit étoilée sous un anneau d'or
    def f(m):
        corps(m,AS,ORR,ASL); m.b(-8.4,0,-7.4,16.8,1.5,14.8,ORR); [m.b(s*4.6-2,2.2,6.6,4,5.8,.8,ASC) for s in (-1,1)]; [m.b(x,y,6.8,.9,.9,.7,ASL) for x,y in ((-1.9,2.6),(1.2,3.4),(-.6,1.9))]; [m.b(s*7.7-.5,2.4,-4,1.1,5.4,8,ASC) for s in (-1,1)]
        m.b(-2,4.4,7.2,4,4,1.3,ORR); m.b(-1.1,5.4,8.1,2.2,2.2,.9,ASL,(0,0,45))
        with couvercle(m,ouvert):
            m.b(-8.5,0,-.5,17,3.8,15,ASC); m.b(-7.2,3.8,.9,14.4,2.2,12.2,AS); [m.b(x-.9,-.2,-.8,1.8,6.5,15.5,ORR) for x in (-7.4,7.4)]; logettes(m,5,runes,14.3,.5)
            for s in (-1,1): [pic(m,s*8.2,2,5+q*2.6,2,8-q*1.6,ASC if q%2==0 else AS,(-16-q*10,0,-s*(38+q*13)),4) for q in range(3)]
            m.b(-1.8,8.8,5.2,3.6,3.6,3.6,ASL,(35,45,0)); [m.b(5.2*math.cos(a*T_/18)-.6,10.6+1.6*math.sin(a*T_/18),7+5.2*math.sin(a*T_/18)-.6,1.3,.9,1.3,ORR,(0,-a*20,0)) for a in range(18)]
    return f
# dessin, nombre de runes, place des cases à runes sur le couvercle (z, y)
COFFRES={'ambrine':(co_ambrine,4,14.3,.5),'givrine':(co_givrine,4,14.3,.5),'braisite':(co_braisite,5,14.5,.6),'astrium':(co_astrium,5,14.3,.5)}
