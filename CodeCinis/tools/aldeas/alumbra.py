"""python3 alumbra.py plano...   donde faltan antorchas de muro en una aldea bajo tierra (coordenadas del plano)"""
import sys,json
import arma as A,camina as K
from obra import nom,lleno
SALA=dict(socavon=('hueco',10,4),herreros=('salon',4,2),cascada=('cueva',None,None))
def busca(id,sems=(1,2,3)):
    import importlib
    t=id[:-2]; mo=importlib.import_module(t); f,ox,oz=SALA[t]
    if ox is None: ox,oz=mo.OX,mo.OZ
    sala=getattr(mo,f)(1).v; de=lambda k:sala.get((k[0]-ox,k[1],k[2]-oz))
    R=[]; pon={}
    for s in sems:
        p,v=A.arma(id,s); import contextlib,io
        with contextlib.redirect_stdout(io.StringIO()): p,v,ya=A.revisa(id,s)
        v=dict(v); [v.__setitem__(k,b) for k,b in pon.items() if (v.get(k) is None or nom(v[k])=='air') and b!='poste']
        X=[k[0] for k in v]; Y=[t for *_,t in ya]; Z=[k[2] for k in v]; piso=max(y for y in Y); caja=(min(X),int(min(Y))-2,min(Z),max(X),int(max(Y))+4,max(Z))
        for _ in range(60):
            L=K.alumbra(v,caja); D=[c for c in ya if L.get((c[0],int(c[2]),c[1]),0)==0]
            if s==sems[0] and not _: print(id,'a oscuras',len(D),'de',len(ya),D[:5])
            if not D: break
            m=None
            for x,z,t in D:
                y=int(t)+2
                for f,(a,c) in dict(south=(0,-1),north=(0,1),east=(-1,0),west=(1,0)).items():
                    for e in range(0,7):
                        k=(x+a*e,y,z+c*e); w=(x+a*(e+1),y,z+c*(e+1))
                        if v.get(k) is not None and nom(v[k])!='air': break
                        if lleno(v.get(w)) and nom(v[w])!='air' and de(w) and lleno(de(w)) and nom(de(w))!='air' and nom(de(k) or 'x')=='air':
                            n=sum(1 for q in D if abs(q[0]-k[0])+abs(q[1]-k[2])+abs(q[2]-y)<12); m=max(m or (0,),(n,k,f)); break
            if m: v[m[1]]=pon[m[1]]=f'wall_torch[facing={m[2]}]'; continue
            piso={(c[0],c[1]) for c in ya if c[2]==int(c[2])}
            for x,z,t in D:
                k=(x,int(t),z)
                if t==int(t) and nom(de(k) or 'x')=='air' and de((x,int(t)-1,z)) and lleno(de((x,int(t)-1,z))) and all((x+a,z+c) in piso for a in(-2,-1,0,1,2) for c in(-2,-1,0,1,2)): n=sum(1 for q in D if abs(q[0]-x)+abs(q[1]-z)<12); m=max(m or (0,),(n,k))
            if not m: print('  quedan',len(D),D[:4]); break
            v[m[1]]=pon[m[1]]='poste'; v[m[1][0],m[1][1]+1,m[1][2]]='lantern[hanging=false,waterlogged=false]'; v[m[1]]='cobblestone_wall[up=true]'
    print(id,len(pon),[(k[0]-ox,k[1],k[2]-oz,b[18:-1] or 'poste') for k,b in sorted(pon.items())])
for i in sys.argv[1:]: busca(i)
