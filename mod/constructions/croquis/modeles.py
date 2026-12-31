"""Rendu de modèles à la Blockbench : des boîtes tournées, texturées au pixel, éclairées, avec lueur."""
import numpy as np, math
from PIL import Image, ImageFilter
def rot(ax=0,ay=0,az=0):
    a,b,c=[math.radians(v) for v in (ax,ay,az)]
    X=np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]]);Y=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]]);Z=np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])
    return Z@Y@X
H=lambda s:np.array([int(s[i:i+2],16) for i in(1,3,5)],float)
class Mat:
    def __init__(s,*coul,lueur=0,bruit=.10,bord=.16,motif=None): s.c=[H(x) for x in coul]; s.l=lueur; s.n=bruit; s.b=bord; s.m=motif
class Modele:
    def __init__(s): s.f=[]; s.pile=[(np.eye(3),np.zeros(3))]; s.g=0
    def os(s,p=(0,0,0),r=(0,0,0)):
        R,T=s.pile[-1]; s.pile.append((R@rot(*r),T+R@np.array(p,float))); return s
    def __enter__(s): return s
    def __exit__(s,*a): s.pile.pop()
    def b(s,x,y,z,w,h,d,m,r=(0,0,0),px=1.0,pivot=None,face=None):
        """Boîte de coin bas (x,y,z), taille (w,h,d) ; r : rotation autour du pivot (centre par défaut)."""
        R,T=s.pile[-1]; piv=np.array(pivot if pivot is not None else (x+w/2,y+h/2,z+d/2),float); Q=rot(*r); s.g+=1
        F=lambda p:R@(Q@(np.array(p,float)-piv)+piv)+T
        A=[('N',(x,y,z+d),(w,0,0),(0,h,0)),('S',(x+w,y,z),(-w,0,0),(0,h,0)),('E',(x+w,y,z+d),(0,0,-d),(0,h,0)),('O',(x,y,z),(0,0,d),(0,h,0)),('H',(x,y+h,z+d),(w,0,0),(0,0,-d)),('B',(x,y,z),(w,0,0),(0,0,d))]
        for nom,o,u,v in A:
            lu,lv=np.linalg.norm(u),np.linalg.norm(v)
            if lu<1e-6 or lv<1e-6: continue
            O=F(o); s.f.append((O,F(np.array(o)+np.array(u))-O,F(np.array(o)+np.array(v))-O,lu/px,lv/px,(face or {}).get(nom,m),s.g*17+ord(nom)))
def rendre(m,W,Hh,ech,cx,cy,ay=-32,ax=18,ss=2,fond=None,soleil=(-.45,.75,.6),lueur=1.0,rim='#ffffff'):
    W2,H2=W*ss,Hh*ss; e=ech*ss; V=rot(ax,0,0)@rot(0,ay,0)
    zb=np.full((H2,W2),-1e9); col=np.zeros((H2,W2,3)); glo=np.zeros((H2,W2,3)); nor=np.zeros((H2,W2,3)); S=np.array(soleil)/np.linalg.norm(soleil)
    for O,U,Ve,nu,nv,mat,gr in m.f:
        o,u,v=V@O,V@U,V@Ve; n=np.cross(u,v); ln=np.linalg.norm(n)
        if ln<1e-9: continue
        n/=ln
        if n[2]<=.001: continue
        p=lambda q:np.array([cx*ss+q[0]*e,cy*ss-q[1]*e]); P0=p(o); pu=np.array([u[0]*e,-u[1]*e]); pv=np.array([v[0]*e,-v[1]*e]); det=pu[0]*pv[1]-pu[1]*pv[0]
        if abs(det)<1e-6: continue
        q=np.array([P0,P0+pu,P0+pv,P0+pu+pv]); x0,y0=np.maximum(np.floor(q.min(0)).astype(int),0); x1,y1=np.ceil(q.max(0)).astype(int)+1; x1,y1=min(x1,W2),min(y1,H2)
        if x0>=x1 or y0>=y1: continue
        X,Y=np.meshgrid(np.arange(x0,x1)+.5-P0[0],np.arange(y0,y1)+.5-P0[1]); a=(X*pv[1]-Y*pv[0])/det; b=(Y*pu[0]-X*pu[1])/det
        z=o[2]+a*u[2]+b*v[2]; k=(a>=0)&(a<1)&(b>=0)&(b<1)&(z>zb[y0:y1,x0:x1])
        if not k.any(): continue
        iu,iv=np.floor(a*nu).astype(int),np.floor(b*nv).astype(int); NU,NV=max(1,math.ceil(nu)),max(1,math.ceil(nv))
        h=np.abs(np.sin((iu*127.1+iv*311.7+gr*74.7))*43758.5453)%1; h2=np.abs(np.sin((iu//2*17.1+iv//2*31.7+gr*4.7))*3758.5453)%1
        idx=np.minimum((h2*len(mat.c)).astype(int),len(mat.c)-1)
        if mat.m: idx=mat.m(iu,iv,NU,NV,idx)
        c=np.array(mat.c)[idx]*(1+(h-.5)*2*mat.n)[...,None]
        bord=((iu==0)|(iv==0)); clair=((iv>=NV-1)|(iu>=NU-1))
        if NU>2 and NV>2: c=c*(1-bord*mat.b)[...,None]*(1+clair*mat.b*.9)[...,None]
        d=max(0,float((V.T@n)@S)); amb=.46+.12*(V.T@n)[1]
        if mat.l: out=c*(1+.1*d)
        else: out=c*(np.array([1.06,1.02,.95])*d*.72+np.array([.9,.96,1.12])*amb)
        zb[y0:y1,x0:x1][k]=z[k]; col[y0:y1,x0:x1][k]=out[k]; glo[y0:y1,x0:x1][k]=(c*mat.l)[k] if mat.l else 0; nor[y0:y1,x0:x1][k]=n
    # occultation : assombrit ce qui est derrière un bord proche
    al=zb>-1e8; occ=np.zeros_like(zb)
    Z=np.where(al,zb,-1e4)
    for r in (2,4,8):
        for dx,dy in ((r,0),(-r,0),(0,r),(0,-r),(r,r),(-r,-r),(r,-r),(-r,r)):
            q=np.roll(np.roll(Z,dy*ss//2,0),dx*ss//2,1)-Z; occ+=((q>.25)&(q<7))*.022
    lum=glo.sum(2)>0
    col=col*(1-np.minimum(occ,.45)*(~lum))[...,None]
    im=np.dstack([np.clip(col,0,255),al*255.]).astype('uint8')
    im=np.asarray(Image.fromarray(im).resize((W,Hh),Image.LANCZOS),float); g=Image.fromarray(np.clip(glo,0,255).astype('uint8')).resize((W,Hh))
    g1=np.asarray(g.filter(ImageFilter.GaussianBlur(ech*1.1)),float)+.8*np.asarray(g.filter(ImageFilter.GaussianBlur(ech*4)),float)
    return im,g1*lueur
def poser(fond,im,g,x=0,y=0):
    h,w=im.shape[:2]; X0,Y0=max(0,x),max(0,y); X1,Y1=min(fond.shape[1],x+w),min(fond.shape[0],y+h); sl=(slice(Y0-y,Y1-y),slice(X0-x,X1-x)); f=fond[Y0:Y1,X0:X1]; a=im[sl][:,:,3:]/255
    fond[Y0:Y1,X0:X1]=np.clip(f*(1-a)+im[sl][:,:,:3]*a+g[sl]*.75,0,255)
def ombre(fond,cx,cy,rx,ry,f=.5):
    Y,X=np.mgrid[0:fond.shape[0],0:fond.shape[1]]; q=((X-cx)/rx)**2+((Y-cy)/ry)**2; fond*=(1-f*np.clip(1-q,0,1)**.7)[...,None]
