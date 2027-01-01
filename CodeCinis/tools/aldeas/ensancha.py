"""Que dos personas quepan a la vez: puertas dobles, pasos de adentro mas anchos y escaleras de dos.
python3 ensancha.py [mira]   ensancha las plantillas que ya existen y anota que cambio en cada una (aldeas/ensanches.json), para las casas
que ya estan en un mundo. Correrlo de nuevo no cambia nada. Con «mira» solo cuenta."""
import sys,json,glob,os,collections
from obra import nom,pr,st,lleno
from camina import alto,recorre
D={'north':(0,-1),'south':(0,1),'east':(1,0),'west':(-1,0)}; IZQ={'north':'west','west':'south','south':'east','east':'north'}; LADO={v:k for k,v in D.items()}
PELDANOS={w+'_stairs' for w in 'oak spruce birch jungle acacia dark_oak mangrove cherry bamboo crimson warped stone_brick mossy_stone_brick cobblestone mossy_cobblestone sandstone smooth_sandstone red_sandstone brick mud_brick deepslate_brick deepslate_tile cobbled_deepslate polished_deepslate polished_blackstone polished_blackstone_brick blackstone nether_brick andesite polished_andesite diorite polished_diorite granite polished_granite quartz purpur prismarine'.split()}
DECORA=('leaves','flower','pot','fern','fence','lantern','candle','trapdoor','vine','carpet','torch','button','banner','potatoes','carrots','wheat','beetroots','farmland_','petals','mushroom','grass','tulip','poppy','dandelion','azalea','roots')
VALE=('chest','barrel','_bed','door','jigsaw','bell','lectern','table','furnace','smoker','anvil','cauldron','grindstone','loom','stonecutter','composter','stand','command','spawner','bookshelf','hopper')
PEGA=('wall_torch','ladder','button','wall_sign','wall_banner','lever','wall_fan')
def mas(k,*ds):
    x,y,z=k
    for d in ds: x+=d[0]; z+=d[-1]; y+=d[1] if len(d)==3 else 0
    return x,y,z
def sub(k,n): return k[0],k[1]+n,k[2]
def por(d,n): return d[0]*n,d[1]*n
class Casa:
    def __init__(s,v,cuartos): s.v=dict(v); s.antes=dict(v); s.cu=[tuple(c[:6]) for c in cuartos]; s.g=[]; X=[k[0] for k in v]; Y=[k[1] for k in v]; Z=[k[2] for k in v]; s.b=(min(X),min(Y),min(Z),max(X),max(Y),max(Z)); s.fr=s.frente()
    def frente(s):
        """afuera de la puerta de calle: la mas baja con un lado que no es cuarto"""
        for k in sorted((k for k,b in s.v.items() if b and nom(b).endswith('_door') and pr(b)[1]['half']=='lower'),key=lambda k:(k[1],-k[2])):
            d=D[pr(s.v[k])[1]['facing']]
            for q in(-1,1):
                j=mas(k,por(d,q))
                if not s.adentro(j) and s.libre(j): return j[0],j[1]-1,j[2]
        c=s.cu[0]; return c[0],c[1]-1,c[2]
    def a(s,k): return alto(s.v.get(k))
    def libre(s,k): return s.a(k)==0
    def n(s,k): b=s.v.get(k); return nom(b) if b else 'air'
    def pisa(s,k): return s.libre(k) and s.libre(sub(k,1)) and s.a(sub(k,-1))>=.5
    def muro(s,k): n=s.n(k); return s.a(k)>0 and not any(q in n for q in VALE) and not n.endswith('_stairs')
    def cabe(s,k): return all(s.b[i]<=k[i]<=s.b[i+3] for i in range(3))
    def adentro(s,k): return any(c[0]<=k[0]<=c[3] and c[1]<=k[1]<=c[4] and c[2]<=k[2]<=c[5] for c in s.cu)
    def se_abre(s,v=None):
        """si desde los cuartos, con las puertas cerradas, se sale al aire libre"""
        v=v or s.v; q=collections.deque(); ya=set()
        for c in s.cu:
            for x in range(c[0],c[3]+1):
                for z in range(c[2],c[5]+1): k=(x,c[1],z); (alto(v.get(k))==0 and k not in ya) and (ya.add(k),q.append(k))
        while q:
            k=q.popleft()
            for d in((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)):
                j=mas(k,d)
                if j in ya or nom(v.get(j,'air')).endswith('_door') or nom(v.get(j,'air')).endswith('_trapdoor'): continue
                if not s.cabe(j): return True
                if v.get(j) is None and not s.adentro(j) and j[1]>=s.cu[0][1]: return True
                if alto(v.get(j))==0: ya.add(j); q.append(j)
        return False
    def anda(s,v=None):
        v=dict(v or s.v); f=s.fr; X=range(s.b[0]-3,s.b[3]+4); Z=range(s.b[2]-3,s.b[5]+4)
        for x in X:
            for z in Z: v.setdefault((x,f[1],z),'dirt')
        return {(x,int(t),z) for x,z,t in recorre(v,(f[0],f[2],f[1]+1))}
    def metas(s,cel,v):
        c=lambda k:any((k[0]+a,k[1]+d,k[2]+b) in cel for a in(-1,0,1) for b in(-1,0,1) for d in(-1,0,1)); return {k for k,b in v.items() if b and (nom(b).endswith('_bed') or nom(b).endswith('_door') or 'chest' in nom(b) or 'barrel' in nom(b)) and c(k)}
    def hace(s,que,ch):
        """prueba un cambio entero; si algo deja de alcanzarse o la casa se abre, no va"""
        ch={k:b for k,b in ch.items() if s.v.get(k)!=b}
        if not ch or not all(s.cabe(k) for k in ch): return False
        v=dict(s.v)
        for k,b in ch.items(): v[k]=b
        if not s.abierta and s.se_abre(v): s.no['se abre']+=1; return False
        m=s.metas(s.anda(v),v)
        if not {k for k in s.meta if k not in ch}<=m: s.no['deja algo aislado']+=1; return False
        s.g.append((que,[(k,s.v.get(k),b) for k,b in sorted(ch.items())])); s.v=v; s.meta=m; return True
    def suelta(s,w,l,ch,otro=None):
        """lo que cuelga de un bloque que se va a sacar se corre al de al lado"""
        for g,d in D.items():
            j=mas(w,d); b=s.v.get(j)
            if not b or not any(nom(b).endswith(p) for p in PEGA) or pr(b)[1].get('facing')!=g: continue
            ch[j]='air'
            for q in [mas(w,l),mas(w,por(l,2))]+([otro,mas(otro,por(l,-1))] if otro else []):
                i=mas(q,d)
                if s.a(q)==1 and lleno(s.v.get(q)) and 'glass' not in s.n(q) and q not in ch and i not in ch and s.cabe(i) and s.v.get(i) in(None,'air') : ch[i]=b; break
    def puerta(s,k):
        n,p=s.n(k),pr(s.v[k])[1]; f=p['facing']; d=D[f]; mejor=None
        for L in(IZQ[f],IZQ[IZQ[IZQ[f]]]):
            l=D[L]; w=mas(k,l); ch={}; c=0; mal=''
            if s.n(w).endswith('_door'): return 'ya'
            for h in(0,1):
                if s.a(sub(w,h))>0 and not s.muro(sub(w,h)): mal='ocupado '+s.n(sub(w,h))
            for q in(1,-1):
                e=por(d,q); i=mas(w,e)
                for h in(0,1):
                    j=sub(i,h)
                    if s.libre(j): continue
                    if any(t in s.n(j) for t in DECORA): ch[j]='air'; c+=2; s.a(sub(j,1))==0 and any(t in s.n(sub(j,1)) for t in DECORA) and ch.__setitem__(sub(j,1),'air')
                    elif s.muro(j) and s.pisa(mas(j,e) if h==0 else sub(mas(j,e),-1)) and q==(1 if s.adentro(mas(k,d)) else -1): ch[j]='air'; c+=3
                    else: mal='tapado '+s.n(j)
                # el peldano o la tabla de la entrada tambien se hace de dos
                for t in range(1,6):
                    o=mas(k,por(d,q*t)); u=mas(w,por(d,q*t)); puso=False
                    for h in range(-1,-6,-1):
                        b=s.v.get(sub(o,h)); y=sub(u,h)
                        if b is None or b=='air': continue
                        if 'jigsaw' in b or s.a(sub(o,h))<=0 or any(x in nom(b) for x in VALE): continue
                        if s.v.get(y) in(None,'air') and s.cabe(y) and y not in ch: ch[y]=b; puso=True; c+=1
                    if not puso: break
            if s.a(sub(w,-1))<1: b=s.v.get(sub(k,-1)); b and ch.__setitem__(sub(w,-1),b)
            if s.v.get(sub(w,2)) in(None,'air') and s.a(sub(k,2))>=1: ch[sub(w,2)]=s.v[sub(k,2)]
            if mal: s.no['puerta '+mal]+=1; continue
            for h,t in((0,'lower'),(1,'upper')):
                s.suelta(sub(w,h),l,ch,sub(mas(k,por(l,-1)),h)); q=dict(p,half=t,open='false',powered='false'); ch[sub(w,h)]=st(n,dict(q,hinge='left' if L==IZQ[f] else 'right')); ch[sub(k,h)]=st(n,dict(q,hinge='right' if L==IZQ[f] else 'left'))
            c+=0 if all(s.a(mas(w,por(d,q),l))==0 for q in(1,-1)) else 1
            if mejor is None or c<mejor[0]: mejor=(c,ch)
        return 'si' if mejor and s.hace('puerta',mejor[1]) else 'no'
    def vano(s,k):
        """un hueco de uno entre dos lugares: se abre hacia los lados donde solo hay muro de adentro"""
        r=0
        for f in('north','east'):
            d=D[f]; l=D[IZQ[f]]; a,b=mas(k,l),mas(k,por(l,-1))
            if not(s.pisa(mas(k,d)) and s.pisa(mas(k,por(d,-1)))) or not all(s.muro(x) or s.muro(sub(x,1)) for x in(a,b)): continue
            if not(s.adentro(mas(k,d)) and s.adentro(mas(k,por(d,-1)))): continue
            hay=1
            while hay<4 and s.libre(sub(k,hay)): hay+=1
            for w,e in((a,l),(b,por(l,-1))):
                if not(s.pisa(mas(w,d)) and s.pisa(mas(w,por(d,-1)))): continue
                ch={}; bien=s.a(sub(w,-1))>=1
                for h in range(hay):
                    j=sub(w,h)
                    if s.libre(j): continue
                    if not s.muro(j): bien=False; break
                    s.suelta(j,e,ch); ch[j]='air'
                if bien and s.hace('paso',ch): r+=1
        return r
    def escalera(s,t):
        """una corrida de peldanos, en orden: se le suma otra al lado, con el mismo lugar para la cabeza"""
        f=pr(s.v[t[0]])[1]['facing']; d=D[f]; mejor=None
        for L in(IZQ[f],IZQ[IZQ[IZQ[f]]]):
            l=D[L]; ch={}; c=0; mal=''
            if any(s.n(mas(k,l)).endswith('_stairs') and pr(s.v[mas(k,l)])[1]['facing']==f for k in t): return 'ya'
            for k in t:
                q=mas(k,l)
                if not s.libre(q):
                    if s.muro(q): c+=1; s.suelta(q,l,ch)
                    else: mal='ocupa '+s.n(q); break
                ch[q]=s.v[k]; b=s.v.get(sub(k,-1)); u=sub(q,-1)
                if s.libre(u) and b and alto(b)>=1 and u not in ch and not nom(b).endswith('_stairs'): ch[u]=b
                for h in(1,2,3):
                    j=sub(q,h)
                    if not s.libre(sub(k,h)): break
                    if s.libre(j) or j in ch: continue
                    if nom(s.v[j]).endswith('_fence'):
                        i=mas(j,l)
                        if s.libre(i) and s.a(sub(i,-1))>=1: ch[i]=s.v[j]
                        ch[j]='air'; c+=1
                    elif s.muro(j) or s.n(j).endswith('_slab'): s.suelta(j,l,ch); ch[j]='air'; c+=1
                    else: mal='cabeza '+s.n(j); break
                if mal: break
            if not mal:
                u=mas(t[-1],d,l); u=sub(u,1)
                if not(s.libre(u) and s.libre(sub(u,1))) and not s.libre(mas(t[-1],l,(0,1,0))): mal='sin llegada'
                i,e=mas(t[0],por(d,-1),l),mas(t[0],por(l,2))
                if not any(s.libre(z) and s.libre(sub(z,1)) for z in(i,e)): mal='sin partida '+s.n(i)
                for j in [j for j in ch if ch[j]=='air']:   # una baranda no queda colgando sobre el hueco nuevo
                    z=sub(j,1)
                    if s.v.get(z) and nom(s.v[z]).endswith('_fence') and z not in ch:
                        y=mas(z,l); ch[z]='air'
                        if s.libre(y) and s.a(sub(y,-1))>=1 and y not in ch and sub(y,-1) not in ch: ch[y]=s.v[z]
            if mal: s.no['escalera '+mal]+=1; continue
            if mejor is None or c<mejor[0]: mejor=(c,ch)
        return 'si' if mejor and s.hace('escalera',mejor[1]) else 'no'
    def material(s,piso):
        """una escalera de lo mismo que el piso de arriba, o de las que ya tiene la casa"""
        n=nom(piso).replace('stripped_','').replace('_planks','').replace('_log','').replace('_wood','').replace('bricks','brick').replace('tiles','tile')
        if n+'_stairs' in PELDANOS: return n+'_stairs'
        m=collections.Counter(nom(b) for b in s.v.values() if b and nom(b).endswith('_stairs')); return m.most_common(1)[0][0] if m else 'spruce_stairs'
    def lejos(s): return [k for k,b in s.v.items() if b and nom(b).endswith('_bed') and pr(b)[1]['part']=='head' and k not in s.meta and mas(k,por(D[pr(b)[1]['facing']],-1)) not in s.meta]
    def aprieta(s):
        """una torre chica: las camas de arriba se corren para que quepa la escalera"""
        ca=[(k,s.v[k]) for k in s.lejos()]; guarda=(dict(s.v),list(s.g),set(s.meta)); v0=dict(s.v)
        for k,b in ca: s.v[k]='air'; s.v[mas(k,por(D[pr(b)[1]['facing']],-1))]='air'
        vacia=dict(s.v); r=s.sube(min(k[1] for k,_ in ca))
        if r=='si':
            ch=dict(s.g.pop()[1] and {k:b for k,b in s.v.items() if vacia.get(k)!=b}); ar=min(k[1] for k,_ in ca); base=dict(s.v)
            def pon(i):
                if i==len(ca):
                    m=s.metas(s.anda(),s.v); return m if all(any(k[1]==ar and nom(s.v[k]).endswith('_bed') and k in m and mas(k,por(D[pr(s.v[k])[1]['facing']],q)) for q in(0,)) for k in s.v if s.v[k] and nom(s.v[k]).endswith('_bed') and 'part=foot' in s.v[k]) and all(k in m for k in s.meta) else None
                n=nom(ca[i][1])
                for c in s.cu:
                    if c[1]!=ar: continue
                    for x in range(c[0],c[3]+1):
                        for z in range(c[2],c[5]+1):
                            for f,d in D.items():
                                k=(x,ar,z); j=mas(k,por(d,-1))
                                if not(s.pisa(k) and s.pisa(j) and s.a(sub(k,-1))>=1 and s.a(sub(j,-1))>=1): continue
                                for q,t in((k,'head'),(j,'foot')): s.v[q]=f'{n}[facing={f},occupied=false,part={t}]'
                                m=pon(i+1)
                                if m: return m
                                s.v[k]=s.v[j]='air'
                return None
            m=pon(0)
            if m: s.meta=m; s.g=guarda[1]+[('escalera',[(k,v0.get(k),s.v[k]) for k in sorted(s.v) if s.v[k]!=v0.get(k)])]; return 'si, corriendo camas'
        s.v,s.g,s.meta=guarda; return 'no cabe'
    def sube(s,ar=None):
        """donde a una cama solo se llega por escala de mano, pone una escalera: nadie de la aldea sube escalas"""
        lejos=s.lejos()
        if not lejos and ar is None: return ''
        vacia=ar is not None; ar=ar or min(k[1] for k in lejos); H=[k for k in s.v if s.n(k)=='ladder']; cu=[q for q in s.cu if q[1]<ar and q[4]<ar+1 and any(r[1]==ar and r[0]<=q[3] and q[0]<=r[3] and r[2]<=q[5] and q[2]<=r[5] for r in s.cu)]
        if not cu: return 'sin piso de abajo'
        q=max(cu,key=lambda q:(q[3]-q[0])*(q[5]-q[2])); y0=q[1]; n=ar-y0
        if not 2<=n<=7: return f'alto {n}'
        prohibe=set()
        for k,b in s.v.items():
            if b and nom(b).endswith('_door'):
                d=D[pr(b)[1]['facing']]
                for t in(1,2,-1,-2): prohibe.add(mas(k,por(d,t))[::2])
        mano=set(H); pasa=lambda k:s.libre(k) or k in mano; suelto=lambda k:pasa(k) or (k[1]==ar-1 and s.a(k)>=1 and s.libre(sub(k,1)) and s.libre(sub(k,2)) and not any(t in s.n(k) for t in VALE)); mejor=[None]; lim=[0]
        def sirve(x,z,i):
            y=y0+i; return (x,z) not in prohibe and pasa((x,y,z)) and all(suelto((x,y+h,z)) for h in(1,2,3)) and all(pasa((x,h,z)) for h in range(y0,y))
        def sigue(t,giros):
            lim[0]+=1
            if lim[0]>60000: return
            i=len(t); x,z=t[-1]
            if i==n:
                d=(x-t[-2][0],z-t[-2][1]); f=(x+d[0],ar,z+d[1]); quita={a for a,_ in zip(t,range(n)) if y0+_+3>=ar-1}
                for e in [d]+[w for w in D.values() if w!=d and w!=(-d[0],-d[1])]:
                    f=(x+e[0],ar,z+e[1])
                    if (f[0],f[2]) in quita or not s.pisa(f): continue
                    pared=sum(s.a((a+u,y0+1,b+w))>=1 for a,b in t for u,w in D.values()); p=(giros*3+(e!=d)*2-pared,list(t),e); 
                    if mejor[0] is None or p[0]<mejor[0][0]: mejor[0]=p
                    break
                return
            for d in D.values():
                a=(x+d[0],z+d[1])
                if a in t or not sirve(*a,i): continue
                g=giros+(i>1 and d!=(x-t[-2][0],z-t[-2][1])); sigue(t+[a],g)
        for x in range(q[0],q[3]+1):
            for z in range(q[2],q[5]+1):
                if sirve(x,z,0): 
                    sigue([(x,z)],0)
        L=[]
        # del mejor al peor no hace falta: si el mejor deja algo aislado se prueba con otro arranque
        if mejor[0] is None: return 'sin recorrido' if vacia else s.aprieta()
        _,t,e=mejor[0]; piso=s.v.get((t[-1][0],ar-1,t[-1][1])) or s.v.get((q[0],ar-1,q[2])); piso=next((s.v[k] for k in s.v if k[1]==ar-1 and s.a(k)==1 and s.adentro(sub(k,1)) and 'planks' in s.n(k)),piso); m=s.material(piso); ch={k:'air' for k in H if y0<=k[1]<=ar}
        for k in H:
            if k[1]==ar-1: ch[k]=piso
        for i,(x,z) in enumerate(t):
            d=(t[i+1][0]-x,t[i+1][1]-z) if i+1<n else e
            if i and i+1<n and d!=(x-t[i-1][0],z-t[i-1][1]): d=(x-t[i-1][0],z-t[i-1][1])
            for h in(1,2,3):
                if y0+i+h<=ar-1: ch[x,y0+i+h,z]='air'
            for h in range(y0,y0+(i if i==1 else 0)): ch[x,h,z]=piso if s.a((q[0],ar-1,q[2]))==1 else 'spruce_planks'
            ch[x,y0+i,z]=f'{m}[facing={LADO[d]},half=bottom,shape=straight,waterlogged=false]'
        return 'si' if s.hace('escalera',ch) and all(k in s.meta for k in lejos) else 'mal'
    def corridas(s):
        E={k:pr(b)[1]['facing'] for k,b in s.v.items() if b and nom(b).endswith('_stairs') and pr(b)[1]['half']=='bottom' and s.cabe(k) and s.libre(sub(k,1)) and s.libre(sub(k,2)) and any(c[0]-1<=k[0]<=c[3]+1 and c[1]-1<=k[1]<=c[4]+1 and c[2]-1<=k[2]<=c[5]+1 for c in s.cu)}; r=[]
        for k,f in sorted(E.items()):
            a=sub(mas(k,por(D[f],-1)),-1)
            if E.get(a)==f: continue
            t=[k]
            while E.get(sub(mas(t[-1],D[f]),1))==f: t.append(sub(mas(t[-1],D[f]),1))
            if len(t)>1: r.append(t)
        return r
    def todo(s):
        s.no=collections.Counter(); s.abierta=s.se_abre(); s.meta=s.metas(s.anda(),s.v); R=collections.Counter()
        for k in [k for k,b in s.v.items() if b and nom(b).endswith('_door') and pr(b)[1]['half']=='lower']:
            if k in s.v and not s.n(mas(k,D[IZQ[pr(s.v[k])[1]['facing']]])).endswith('_door'): R['puerta '+s.puerta(k)]+=1
        r=s.sube(); r and R.update(['sube '+r])
        for t in s.corridas(): R['escalera '+s.escalera(t)]+=1
        for c in s.cu:
            for x in range(c[0]-1,c[3]+2):
                for z in range(c[2]-1,c[5]+2):
                    k=(x,c[1],z)
                    if s.pisa(k) and not s.n(k).endswith('_door'): R['paso']+=s.vano(k)
        return R

def estado(t):
    n,p=pr(t) if '[' in t else (t,{}); n=n.replace('minecraft:',''); d={'Name':n if ':' in n else 'minecraft:'+n}
    if p: d['Properties']=dict(p)
    return d
def texto(x): return x['Name'].replace('minecraft:','')+('['+','.join(f'{k}={v}' for k,v in x['Properties'].items())+']' if 'Properties' in x else '')
def guarda(ruta,c):
    """cambia solo esas celdas; cofres, carteles y gente quedan como estaban"""
    import nbt; from obra import O
    o=O(); o.v={k:b for k,b in c.v.items() if b is not None}; cambio={k for k in c.v if c.v[k]!=c.antes.get(k)}; o.une()
    for k in cambio|{mas(k,d) for k in cambio for d in D.values()}:
        b=o.v.get(k)
        if b and c.v.get(k) and nom(b)==nom(c.v[k]) and any(t in nom(b) for t in('pane','bars','fence','_wall')) and 'gate' not in nom(b) and 'torch' not in nom(b): c.v[k]=b
    cambio={k for k in c.v if c.v[k]!=c.antes.get(k)}; d=nbt.lee(ruta); P=d['palette']; I={texto(x):i for i,x in enumerate(P)}; B={tuple(b['pos']):b for b in d['blocks']}
    for k in sorted(cambio):
        t=c.v[k]
        if t not in I: I[t]=len(P); P.append(estado(t))
        if k in B: B[k]['state']=I[t]; B[k].pop('nbt',None)
        else: d['blocks'].append({'pos':list(k),'state':I[t]})
    nbt.guarda(ruta,d); return cambio
def principal(mira=False):
    import analiza as A, viejas; from plano import DATOS; from arma import trae
    p=DATOS+'aldeas/piezas.json'; q=DATOS+'aldeas/ensanches.json'; PZ=json.load(open(p)); E=json.load(open(q)) if os.path.exists(q) else {'estados':[],'piezas':{}}; I={t:i for i,t in enumerate(E['estados'])}; T=collections.Counter()
    def n(t):
        t=t or ''
        if t not in I: I[t]=len(E['estados']); E['estados'].append(t)
        return I[t]
    for k,f in PZ.items():
        r=DATOS+'structures/'+k.replace('codecinis:','')+'.nbt'
        if not f.get('cuartos') or not k.startswith('codecinis:aldea/') or not os.path.exists(r) or k in E['piezas']: continue
        c=Casa(trae(k).v,f['cuartos']); T.update(c.todo())
        if not c.g: continue
        T['casas']+=1
        if mira: continue
        cambio=guarda(r,c); ya=set(); G=[]
        for que,l in reversed(c.g):   # cada cambio, con lo que habia al principio y lo que queda al final
            x=[]
            for j,a,b in l:
                if j in ya or j not in cambio: continue
                ya.add(j); x+=[*j,n(c.antes.get(j)),n(c.v[j])]
            if x: G.append([que]+x)
        resto=[t for j in sorted(cambio-ya) for t in(*j,n(c.antes.get(j)),n(c.v[j]))]
        if resto: G.append(['une']+resto)
        E['piezas'][k]=G[::-1]; v={j:b for j,b in c.v.items() if b}; f['puertas']=[list(j) for j in sorted(A.puertas(v))]; f['ventanas']=[list(j) for j in A.ventanas(v)]
    print(dict(T))
    if not mira and T['casas']: viejas.escribe(PZ,p); json.dump(E,open(q,'w'),separators=(',',':'))
if __name__=='__main__': principal('mira' in sys.argv)
