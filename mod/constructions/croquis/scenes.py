from armes import *
def fond(w,h,c1,c2,sol,cx=None,lum=None):
    g=np.linspace(0,1,h)[:,None,None]; f=np.repeat(H(c1)*(1-g)+H(c2)*g,w,1); Y,X=np.mgrid[0:h,0:w]
    q=np.exp(-(((X-w/2)/(w*.34))**2+((Y-h*.48)/(h*.34))**2)); f+=q[...,None]*H(lum)*.42
    u=8; r=np.random.RandomState(4); n=r.rand(h//u+2,w//u+2); n=np.kron(n,np.ones((u,u)))[:h,:w]; f*=(1+(n-.5)*.07)[...,None]
    yy=int(h*.8); k=np.clip((Y-yy)/(h*.2),0,1)[...,None]*(Y>=yy)[...,None]; f=np.where((Y>=yy)[...,None],f*(.45)+H(sol)*(.62-.25*k)*(1+(n-.5)*.22)[...,None],f); return f
def scene(nom,w,h,fn,ech,pied,c1,c2,sol,lum,ay=-32,ax=14,l=1,arme=False,om=1):
    f=fond(w,h,c1,c2,sol,lum=lum); m=Modele(); m=(fn(m) or m) if arme else fn()
    y=int(h*pied); ombre(f,w/2,y,w*.30*om,h*.055,.65); im,g=rendre(m,w,h,ech,w//2,y,ay=ay,ax=ax,lueur=l); poser(f,im,g); Image.fromarray(f.astype('uint8')).save(f'out/{nom}.webp',quality=90)
import os; os.makedirs('out',exist_ok=True)
B=dict(l=1)
scene('seigneur',760,900,seigneur,10.6,.87,'#120d1c','#2c1a40','#3a2f4a','#6a35a0')
scene('gardien',760,900,gardien,9.4,.86,'#0c1622','#1d3a55','#5a7f9a','#2f78a8')
scene('reine',760,900,reine,10,.84,'#16233f','#4a78ac','#9cc4e0','#5a8ec4',om=.7)
scene('bete',760,900,bete,9.6,.84,'#0d160e','#24391d','#3f5a2a','#4f7a2a',ay=-38,om=1.2)
for n,fn,e in (('garde',garde,10.4),('araignee',araignee,9),('spectre',spectre,9.2)): scene(n,500,500,fn,e,.86,'#15101e','#2b2038','#3b3148','#5a3a86',ax=12)
for n,fn,e in (('marchande',marchande,10.4),('forgeron',forgeron,9.4),('capitaine',capitaine,7.3),('mage',mage,8.2)): scene(n,380,500,fn,e,.87,'#3b5a7c','#d9a878','#8a6a48','#ffd9a0',ax=12,om=.8,l=.7)
for n,fn,a in (('ambre',ar_ambre,('#1c140c','#4a3216','#5a4020','#c07a1a')),('givre',ar_givre,('#0c1626','#24486c','#6a9ab8','#3a86b8')),('braise',ar_braise,('#160b0a','#3f1810','#4a2018','#c04a14')),('astre',ar_astre,('#120e26','#33296a','#4a4080','#7a5ad0'))): scene('ar-'+n,760,900,fn,{'ambre':15.5,'givre':15,'braise':15.5,'astre':12.6}[n],.88,*a,ax=10,om=.75,l=.8)
AR=[('ep-ambre',ep_ambre,'#c07a1a',9),('ep-givre',ep_givre,'#3a86b8',8.4),('ep-braise',ep_braise,'#c04a14',7.6),('ep-astre',ep_astre,'#7a5ad0',6.7),('hache',hache_braise,'#c04a14',7.4),('arc',arc_givre,'#3a86b8',7.4),('marteau',marteau_ambre,'#c07a1a',8),('baton',baton_astre,'#7a5ad0',6.6)]
for n,fn,l,e in AR:
    w,h=380,400; e*=.83; f=fond(w,h,'#1a1620','#241d2c','#241d2c',lum=l); m=Modele()
    with m.os((0,0,0),(0,0,-34 if n!='arc' else -20)): m.b(0,0,0,.01,.01,.01,FER); R=len(m.f); fn(m)
    P=np.array([p for O,U,V,*_ in m.f[R:] for p in (O,O+U,O+V)]); c=(P.max(0)+P.min(0))/2; V=rot(8,0,0)@rot(0,-20,0); c2=V@c
    im,g=rendre(m,w,h,e,int(w/2-c2[0]*e),int(h/2+c2[1]*e),ay=-20,ax=8,lueur=.8); poser(f,im,g); Image.fromarray(f.astype('uint8')).save(f'out/{n}.webp',quality=90)
# visages pour le launcher et vignettes
L=[Image.open(f'out/{n}.webp').resize((230,int(230*Image.open(f"out/{n}.webp").height/Image.open(f"out/{n}.webp").width))) for n in ('seigneur','gardien','reine','bete','garde','araignee','spectre','marchande','forgeron','capitaine','mage','ar-ambre','ar-givre','ar-braise','ar-astre','ep-ambre','ep-givre','ep-braise','ep-astre','hache','arc','marteau','baton')]
o=Image.new('RGB',(8*235,3*310)); [o.paste(x,(i%8*235,i//8*310)) for i,x in enumerate(L)]; o.save('t.png')
