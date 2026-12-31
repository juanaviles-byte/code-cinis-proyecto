"""Bloques sueltos que se vuelven una plantilla de Minecraft. Une solo las vallas, muros, vidrios y esquinas de escalera."""
import os,re,random,math
import nbt
OPU={'north':'south','south':'north','east':'west','west':'east'}; DX={'north':(0,-1),'south':(0,1),'east':(1,0),'west':(-1,0)}; GIRA={'north':'east','east':'south','south':'west','west':'north'}
AIRE='air'
SOL=re.compile('stairs|slab|fence|_wall$|door|lantern|chain|torch|carpet|_bed$|^bell$|lectern|chest|pane|rail|campfire|anvil|candle|water|lava|leaves|flower|sapling|mushroom$|roots|ladder|vine|bars|button|sign|pot|rod$|grindstone|stonecutter|fern|^grass$|tall_grass|dripleaf|azalea$|cake|hopper|cauldron|composter|enchanting|brewing|banner|^snow$|lily|kelp|seagrass|coral$|coral_fan|pickle|jigsaw|void|air$|wheat|carrots|potatoes|beetroots|path|farmland|petals|frame|berry|crop|conduit|cluster|_bud|poppy|dandelion|allium|bluet|tulip|daisy|cornflower|scaffolding|head$|skull|cobweb|dead_bush|bamboo$|sugar_cane|cocoa|lichen|egg|propagule|cactus|tripwire|plate|spore_blossom|web|blossom')
def nom(b): return b.partition('[')[0].replace('minecraft:','')
def pr(b):
    n,_,q=b.partition('['); return n.replace('minecraft:',''),dict(x.split('=') for x in q[:-1].split(',')) if q else {}
def st(n,p): return n+('['+','.join(f'{k}={v}' for k,v in sorted(p.items()))+']' if p else '')
def lleno(b): return b is not None and not SOL.search(nom(b)) and 'glass_pane' not in b
# formas cortas
def esc(m,f,h='bottom'): return f'{m}_stairs[facing={f},half={h},shape=straight,waterlogged=false]'
def losa(m,t='bottom'): return f'{m}_slab[type={t},waterlogged=false]'
def tronco(m,a='y'): return f'{m}[axis={a}]'
def tapa(m,f,op=True,h='bottom'): return f'{m}_trapdoor[facing={f},half={h},open={"true" if op else "false"},powered=false,waterlogged=false]'
def farol(col=False,m='lantern'): return f'{m}[hanging={"true" if col else "false"},waterlogged=false]'
def valla(m): return f'{m}[east=false,north=false,south=false,waterlogged=false,west=false]'
def muro(m): return f'{m}[east=none,north=none,south=none,up=true,waterlogged=false,west=none]'
def hoja(m): return f'{m}_leaves[distance=1,persistent=true,waterlogged=false]'
def porton(m,f,op=True): return f'{m}_fence_gate[facing={f},in_wall=false,open={"true" if op else "false"},powered=false]'
def cadena(a='y'): return f'chain[axis={a},waterlogged=false]'
def fogata(hum=False,on=True): return f'campfire[facing=north,lit={"true" if on else "false"},signal_fire={"true" if hum else "false"},waterlogged=false]'
def tonel(f='up'): return f'barrel[facing={f},open=false]'
def antorcha(f): return f'wall_torch[facing={f}]'
AGUA='water[level=0]'; ESCALON=lambda f:f'ladder[facing={f},waterlogged=false]'
CAMPANA='bell[attachment=floor,facing=south,powered=false]'
class O:
    def __init__(s,semilla=1): s.v={}; s.n={}; s.e=[]; s.meta={}; s.R=random.Random(semilla)
    def p(s,x,y,z,b,n=None):
        k=(int(x),int(y),int(z))
        if b is None: s.v.pop(k,None); s.n.pop(k,None); return
        if callable(b): b=b(*k)
        if isinstance(b,(list,tuple)): b=s.R.choice(b)
        s.v[k]=b; s.n.pop(k,None)
        if n: s.n[k]=n
    def g(s,x,y,z): return s.v.get((x,y,z))
    def si(s,x,y,z,b):
        """solo si esta libre"""
        if s.v.get((x,y,z)) in(None,AIRE): s.p(x,y,z,b)
    def f(s,x0,y0,z0,x1,y1,z1,b):
        for x in range(min(x0,x1),max(x0,x1)+1):
            for y in range(min(y0,y1),max(y0,y1)+1):
                for z in range(min(z0,z1),max(z0,z1)+1): s.p(x,y,z,b)
    def cofre(s,x,y,z,f,loot): s.p(x,y,z,f'chest[facing={f},type=single,waterlogged=false]',{'id':'minecraft:chest','LootTable':loot})
    def cama(s,x,y,z,f,c):
        """x,z: los pies; la cabeza queda hacia f"""
        dx,dz=DX[f]; s.p(x,y,z,f'{c}_bed[facing={f},occupied=false,part=foot]'); s.p(x+dx,y,z+dz,f'{c}_bed[facing={f},occupied=false,part=head]')
    def puerta(s,x,y,z,m,f='north',bis='left'):
        for h,q in(('lower',0),('upper',1)): s.p(x,y+q,z,f'{m}_door[facing={f},half={h},hinge={bis},open=false,powered=false]')
    def vive(s,x,y,z,tipo,**q): s.e.append((x+.5,y,z+.5,dict(id='minecraft:'+tipo,**q)))
    def pega(s,o,dx=0,dy=0,dz=0):
        for (x,y,z),b in o.v.items(): s.p(x+dx,y+dy,z+dz,b,o.n.get((x,y,z)))
        s.e+=[(a+dx,b+dy,c+dz,d) for a,b,c,d in o.e]; return s
    def _giro(s,k,f):
        r=O(); r.meta=dict(s.meta); r.R=s.R
        for (x,y,z),b in s.v.items(): r.v[f(x,z)[0],y,f(x,z)[1]]=b; 
        return r
    def gira(s,k=1):
        """giros de 90 grados a la derecha, alrededor del origen"""
        for _ in range(k%4):
            v={};n={}
            for (x,y,z),b in s.v.items():
                q=(-z,y,x)
                if '[' in b:
                    b=re.sub(r'facing=(north|south|east|west)',lambda m:'facing='+GIRA[m[1]],b); b=re.sub(r'axis=(x|z)',lambda m:'axis='+('z' if m[1]=='x' else 'x'),b); b=re.sub(r'shape=(north_south|east_west)',lambda m:'shape='+('east_west' if m[1]=='north_south' else 'north_south'),b); b=re.sub(r'\b(north|south|east|west)=',lambda m:GIRA[m[1]]+'=',b)
                    if 'sign[' in b or 'banner[' in b or 'head[' in b: b=re.sub(r'rotation=(\d+)',lambda m:f'rotation={(int(m[1])+4)%16}',b)
                v[q]=b
                if (x,y,z) in s.n: n[q]=s.n[x,y,z]
            s.v,s.n=v,n; s.e=[(1-c if False else -c+1,b,a,d) for a,b,c,d in s.e]
            for m in('frente','punto'):
                if m in s.meta: a,b,c=s.meta[m]; s.meta[m]=(-c,b,a)
        return s
    def espejo(s):
        """izquierda por derecha"""
        E={'east':'west','west':'east','north':'north','south':'south'}; v={};n={}
        for (x,y,z),b in s.v.items():
            if '[' in b:
                b=re.sub(r'facing=(east|west)',lambda m:'facing='+E[m[1]],b); b=re.sub(r'\b(east|west)=',lambda m:E[m[1]]+'=',b); b=b.replace('hinge=left','hinge=X').replace('hinge=right','hinge=left').replace('hinge=X','hinge=right') if 'hinge' in b else b
            v[-x,y,z]=b
            if (x,y,z) in s.n: n[-x,y,z]=s.n[x,y,z]
        s.v,s.n=v,n; s.e=[(1-a,b,c,d) for a,b,c,d in s.e]
        for m in('frente','punto'):
            if m in s.meta: a,b,c=s.meta[m]; s.meta[m]=(-a,b,c)
        if 'cuartos' in s.meta: s.meta['cuartos']=[[-c[3],c[1],c[2],-c[0],c[4],c[5],c[6]] for c in s.meta['cuartos']]
        return s
    # ---- al guardar
    def une(s):
        v=s.v; r={}
        def junta(n,k,q,lado):
            b=v.get(q)
            if b is None: return False
            m=nom(b)
            if lleno(b) and 'mushroom_block' not in m or m.endswith('glass') and not n.endswith('fence'): return True
            if m.endswith('fence_gate'): a=pr(b)[1]['facing']; return (a in('north','south'))==(lado in('east','west')) and not n.endswith(('pane','bars'))
            if n.endswith('fence'): return m.endswith('fence') and (m=='nether_brick_fence')==(n=='nether_brick_fence')
            if n.endswith('_wall'): return m.endswith('_wall') and 'torch' not in m or m.endswith('pane') or m=='iron_bars'
            return m.endswith('pane') or m=='iron_bars' or m.endswith('_wall') and 'torch' not in m
        for k,b in v.items():
            n=nom(b)
            if n.endswith('_fence') or n.endswith('pane') or n=='iron_bars' or n.endswith('_wall') and 'torch' not in n:
                p=pr(b)[1]; J={d:junta(n,k,(k[0]+a,k[1],k[2]+c),d) for d,(a,c) in DX.items()}
                if n.endswith('_wall'):
                    ar=v.get((k[0],k[1]+1,k[2])); alto=ar is not None and (lleno(ar) or nom(ar).endswith('_wall'))
                    for d in DX: p[d]=('tall' if alto and lleno(ar) else 'low') if J[d] else 'none'
                    recto=(J['north'] and J['south'] and not J['east'] and not J['west']) or (J['east'] and J['west'] and not J['north'] and not J['south']); p['up']='false' if recto and not (ar and nom(ar)!='air') else 'true'
                else:
                    for d in DX: p[d]='true' if J[d] else 'false'
                r[k]=st(n,p)
            elif n.endswith('_stairs'):
                p=pr(b)[1]; f=p['facing']; h=p['half']; ES=lambda q:(lambda b:pr(b)[1] if b and nom(b).endswith('_stairs') else None)(v.get(q)); L={'north':'west','west':'south','south':'east','east':'north'}
                def libre(d): a=ES((k[0]+DX[d][0],k[1],k[2]+DX[d][1])); return not a or a['facing']!=f or a['half']!=h
                a=ES((k[0]+DX[f][0],k[1],k[2]+DX[f][1])); g='straight'
                if a and a['half']==h and (a['facing'] in('north','south'))!=(f in('north','south')) and libre(OPU[a['facing']]): g='outer_left' if a['facing']==L[f] else 'outer_right'
                else:
                    a=ES((k[0]-DX[f][0],k[1],k[2]-DX[f][1]))
                    if a and a['half']==h and (a['facing'] in('north','south'))!=(f in('north','south')) and libre(a['facing']): g='inner_left' if a['facing']==L[f] else 'inner_right'
                p['shape']=g; r[k]=st(n,p)
        v.update(r); return s
    def esquina(s): return [min(k[i] for k in s.v) for i in range(3)]
    def norma(s):
        a=s.esquina(); m=lambda k:(k[0]-a[0],k[1]-a[1],k[2]-a[2]); s.v={m(k):b for k,b in s.v.items()}; s.n={m(k):b for k,b in s.n.items()}; s.e=[(x-a[0],y-a[1],z-a[2],d) for x,y,z,d in s.e]
        for q in('frente','punto'):
            if q in s.meta: s.meta[q]=m(s.meta[q])
        if 'cuartos' in s.meta: s.meta['cuartos']=[[c[0]-a[0],c[1]-a[1],c[2]-a[2],c[3]-a[0],c[4]-a[1],c[5]-a[2],c[6]] for c in s.meta['cuartos']]
        return s
    def guarda(s,p):
        s.une().norma(); pal=[];ix={};bl=[]
        for (x,y,z),b in sorted(s.v.items(),key=lambda k:(not lleno(k[1]) and k[1]!='air',k[0][1],k[0][2],k[0][0])):
            if b not in ix:
                ix[b]=len(pal); n,q=pr(b); e={'Name':'minecraft:'+n if ':' not in n else n}
                if q: e['Properties']=q
                pal.append(e)
            r={'pos':[x,y,z],'state':ix[b]}
            if (x,y,z) in s.n: r['nbt']=s.n[x,y,z]
            bl.append(r)
        sz=[max(k[i] for k in s.v)+1 for i in range(3)] if s.v else [1,1,1]; os.makedirs(os.path.dirname(p),exist_ok=True)
        en=[{'pos':[float(a),float(b),float(c)],'blockPos':[int(a),int(b),int(c)],'nbt':d} for a,b,c,d in s.e]
        nbt.guarda(p,{'DataVersion':3465,'size':sz,'palette':pal,'blocks':bl,'entities':en}); return sz
