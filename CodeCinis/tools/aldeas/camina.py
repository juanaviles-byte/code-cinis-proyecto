"""Camina de verdad la aldea que nacio: desde la campana hasta cada puerta, cama y puesto, sin saltar (escalones de medio bloque)."""
import sys,collections,json
from obra import nom,pr,lleno,DX
from lamina import trae
PASA=('torch','ladder','carpet','_button','pressure_plate','wheat','carrots','potatoes','beetroots','sapling','tulip','_sign','banner','flower','fern','vine','roots','sugar_cane','rail','petals','lichen','cobweb')
def alto(b):
    """altura de lo que se pisa"""
    if b is None: return 0
    n=nom(b)
    if n in('air','structure_void','cave_air','grass','tall_grass','red_mushroom','brown_mushroom','poppy','dandelion','allium','azure_bluet','oxeye_daisy','cornflower','lily_of_the_valley','blue_orchid','seagrass','tall_seagrass','kelp','kelp_plant','dead_bush','moss_carpet','spore_blossom','sweet_berry_bush','fire','tripwire','redstone_wire','snow') or any(q in n for q in PASA) and 'pot' not in n.split('_')[0]: return 0
    p=pr(b)[1]
    if n in('water','lava'): return 0
    if n.endswith('_door'): return 0
    if n.endswith('_trapdoor'): return (.1875 if p['half']=='bottom' else 1) if p['open']=='false' else 0
    if n.endswith('_slab'): return .5 if p['type']=='bottom' else 1
    if n.endswith('_stairs'): return 1
    if n.endswith('_fence_gate'): return 0
    if n.endswith('_fence') or n.endswith('_wall') : return 1.5
    if n.endswith('_bed'): return 1.5   # se podria pisar, pero nadie pasa por encima de una cama
    if n in('dirt_path','farmland'): return .9375
    if n=='lily_pad': return .1
    if 'lantern' in n or n=='chain': return 0 if p.get('hanging')=='true' or n=='chain' else .56
    return 1
def recorre(v,ini,tope=400000):
    ver=collections.deque([ini]); ya={ini}; A={}
    def al(k):
        if k not in A: A[k]=alto(v.get(k))
        return A[k]
    def suelos(x,z,h):
        for y in range(int(h)-2,int(h)+2):
            a=al((x,y,z))
            if a==0 or a>1: continue
            t=y+a; b=v.get((x,y+1,z))
            if al((x,y+1,z))>0: continue
            if al((x,y+2,z))>0: 
                if t+1.8>y+2+(.5 if 'type=top' in v[x,y+2,z] or 'half=top' in v[x,y+2,z] else 0): continue
            if nom(v.get((x,y+1,z),'air')) in('water','lava') and nom(v.get((x,y+2,z),'air'))=='water': continue
            yield t
    while ver and len(ya)<tope:
        x,z,h=ver.popleft()
        for a,c in((1,0),(-1,0),(0,1),(0,-1)):
            for t in suelos(x+a,z+c,h):
                b=v.get((x+a,int(t)-1,z+c),''); sube=.6
                if t==int(t) and '_stairs' in b and 'half=bottom' in b and DX[pr(b)[1]['facing']]!=(-a,-c): sube=1.1   # la escalera se sube de a medio
                if t-h<=sube and h-t<=1.01 and (x+a,z+c,t) not in ya: ya.add((x+a,z+c,t)); ver.append((x+a,z+c,t))
    return ya
PUESTO=('barrel','composter','lectern','smoker','blast_furnace','smithing_table','grindstone','stonecutter','loom','cartography_table','fletching_table','brewing_stand','water_cauldron','cauldron')
def nuestras(h):
    """cajas de las piezas de esta aldea; None si salio la de Minecraft"""
    from region import chunk
    c=chunk(open('/tmp/obra/mundo').read(),h['x']>>4,h['z']>>4); L=[]
    for v in c['structures']['starts'].values():
        ch=v.get('Children',[])
        if any(q['id'].endswith('suelo_de_aldea') for q in ch): L+=[list(q['BB']) for q in ch if not q['id'].endswith('suelo_de_aldea')]
    return L or None
def revisa(i,r=92):
    h,V,(X,Z)=trae(i,r,-60 if len(sys.argv)>2 and sys.argv[2]=='hondo' else 40,200); B=[k for k,b in V.items() if nom(b)=='bell']
    if not B: print(h['tipo'],'SIN CAMPANA'); return
    b=min(B,key=lambda k:abs(k[0]-X)+abs(k[2]-Z)); L=[]
    # se parte de varios puntos junto a la campana y vale el que llega mas lejos: el mas cercano puede ser un techo
    for d in range(1,9):
        for a in range(-d,d+1):
            for c in range(-d,d+1):
                if max(abs(a),abs(c))!=d: continue
                for y in range(b[1]+1,b[1]-9,-1):
                    if alto(V.get((b[0]+a,y,b[2]+c)))==1 and alto(V.get((b[0]+a,y+1,b[2]+c)))==0 and alto(V.get((b[0]+a,y+2,b[2]+c)))==0 and lleno(V[b[0]+a,y,b[2]+c]): L.append((b[0]+a,b[2]+c,y+1))
    ini=next((q for q in L if len(recorre(V,q,1500))>=1500),L[0] if L else (b[0],b[2],b[1]))
    ya=recorre(V,ini); cel={(x,int(t),z) for x,z,t in ya}; C=collections.Counter()
    cerca=lambda k,r=1:any((k[0]+a,k[1]+d,k[2]+c) in cel for a in range(-r,r+1) for c in range(-r,r+1) for d in(-1,0,1))
    P=[k for k,q in V.items() if nom(q).endswith('_door') and 'half=lower' in q]; K=[k for k,q in V.items() if nom(q).endswith('_bed') and 'part=head' in q]; W=[k for k,q in V.items() if nom(q) in PUESTO]
    BB=nuestras(h); propia=lambda k:BB is None or any(b[0]<=k[0]<=b[3] and b[1]<=k[1]<=b[4] and b[2]<=k[2]<=b[5] for b in BB)
    P=[k for k in P if propia(k)]; K=[k for k in K if propia(k)]; W=[k for k in W if propia(k)]
    mp=[k for k in P if not cerca(k)]; mk=[k for k in K if not cerca(k,2)]; mw=[k for k in W if not cerca(k,2)]
    corre=[k for k,q in V.items() if nom(q)=='water' and pr(q)[1].get('level') not in('0','8') and (k[0],k[1],k[2]) in cel]
    print(('' if BB else 'DE MINECRAFT ')+f"{h['tipo']} {i}: gente {h['villager']}, puertas {len(P)} sin llegar {len(mp)} {mp[:12]}, camas {len(K)} sin llegar {len(mk)} {mk[:12]}, puestos {len(W)} sin llegar {len(mw)} {[(k,nom(V[k])) for k in mw[:12]]}, agua suelta en lo que se pisa {len(corre)} {corre[:3]}, piso {len(ya)}, sale afuera {sum(1 for x,z,t in ya if (x+z)%5==0 and all(V.get((x,int(t)+d,z)) is None for d in range(2,40)))}, desnivel {min(t for *_,t in ya):.0f}..{max(t for *_,t in ya):.0f}, partio {ini}"); salud(h,V,ya); return V,ya
LUZ={'lantern':15,'torch':14,'wall_torch':14,'campfire':15,'shroomlight':15,'sea_lantern':15,'glowstone':15,'lava':15,'magma_block':3,'soul_lantern':10,'blast_furnace':13,'furnace':13,'smoker':13,'cave_vines':14,'cave_vines_plant':14,'fire':15,'jack_o_lantern':15,'end_rod':14,'brown_mushroom':1,'enchanting_table':7,'brewing_stand':1}
def alumbra(V,caja):
    """luz de bloques; el cielo no cuenta: es la noche"""
    x0,y0,z0,x1,y1,z1=caja; L={}; Q=[[] for _ in range(16)]
    for k,b in V.items():
        n=nom(b)
        if n in LUZ and x0<=k[0]<=x1 and z0<=k[2]<=z1 and y0<=k[1]<=y1:
            p=pr(b)[1]
            if p.get('lit')=='false' or p.get('berries')=='false': continue
            L[k]=LUZ[n]; Q[LUZ[n]].append(k)
    for l in range(15,1,-1):
        for k in Q[l]:
            if L[k]!=l: continue
            for a,b,c in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                q=(k[0]+a,k[1]+b,k[2]+c)
                if L.get(q,0)>=l-1 or lleno(V.get(q)) and nom(V[q]) not in LUZ and 'glass' not in V[q]: continue
                L[q]=l-1; Q[l-1].append(q)
    return L
def salud(h,V,ya):
    """que nada flote ni quede a oscuras, contando solo lo que se pisa cerca de las casas"""
    K=[k for k,q in V.items() if nom(q).endswith('_door') and 'half=lower' in q]
    if not K: return
    X=[k[0] for k in K]; Z=[k[2] for k in K]; Y=[k[1] for k in K]; caja=(min(X)-6,min(Y)-9,min(Z)-6,max(X)+6,max(Y)+14,max(Z)+6); L=alumbra(V,caja); C=[(x,z,t) for x,z,t in ya if caja[0]<=x<=caja[3] and caja[2]<=z<=caja[5] and any(abs(x-a)+abs(z-c)<16 and abs(t-b)<9 for a,b,c in K)]
    osc=[c for c in C if L.get((c[0],int(c[2]),c[1]),0)==0]; CAL=('dirt_path','coarse_dirt','gravel','packed_mud','cobblestone','stone_bricks','andesite','smooth_sandstone','sandstone','spruce_planks','mud_bricks','polished_andesite'); 
    def suelo(c): return nom(V.get((c[0],int(c[2]-.01),c[1]),'air'))
    ca=[c for c in C if suelo(c) in CAL]; co=[c for c in ca if L.get((c[0],int(c[2]),c[1]),0)==0]
    fl=[c for c in C if suelo(c) not in('spruce_planks','oak_planks','air') and 'slab' not in suelo(c) and 'stairs' not in suelo(c) and all(V.get((c[0],int(c[2]-.01)-k,c[1])) is None for k in(1,2,3))]
    print(f"   luz: {100*len(osc)//max(1,len(C))}% a oscuras de {len(C)}, calles {100*len(co)//max(1,len(ca))}% {co[:3]}; con aire debajo {len(fl)} {fl[:3]}")
if __name__=='__main__':
    n=len(json.load(open('/tmp/obra/hechas.json')))
    for i in ([int(sys.argv[1])] if len(sys.argv)>1 and sys.argv[1]!='-' else range(n)): revisa(i)
