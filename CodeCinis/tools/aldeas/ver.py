"""Dibuja piezas hechas con bloques de Minecraft, con sus texturas."""
import json,os,re,math
import numpy as np
from PIL import Image,ImageFilter
from functools import lru_cache
A=os.path.join(os.path.dirname(os.path.abspath(__file__)),'ref/assets/minecraft/')
TINTE={'grass_block_top':(121,180,80),'oak_leaves':(90,150,50),'spruce_leaves':(85,130,85),'jungle_leaves':(70,160,40),'dark_oak_leaves':(80,140,45),'birch_leaves':(115,150,75),'vine':(80,140,50),'water_still':(63,118,228),'fern':(121,180,80),'grass':(121,180,80),'tall_grass_bottom':(121,180,80),'tall_grass_top':(121,180,80),'large_fern_bottom':(121,180,80),'large_fern_top':(121,180,80),'sugar_cane':(121,180,80),'lily_pad':(32,128,48),'acacia_leaves':(100,150,40),'mangrove_leaves':(100,160,40)}
PASTO={'sabana':(191,183,85),'taiga':(134,183,131),'nieve':(128,180,151),'palafitos':(112,120,62),'llanura':(145,189,89),'cerro':(138,182,137),'hongal':(85,201,63),'desierto':(191,183,85)}
def bioma(t):
    for k in TINTE:
        if t in PASTO and('grass' in k or 'fern' in k or k=='sugar_cane'): TINTE[k]=PASTO[t]
    img.cache_clear(); cara_.cache_clear()
@lru_cache(None)
def modelo(n):
    p=A+'models/block/'+n+'.json'
    if not os.path.exists(p): return {}
    d=json.load(open(p)); t={}
    if 'parent' in d: t.update(modelo(d['parent'].split('/')[-1]))
    t.update({k:v.split('/')[-1] if not v.startswith('#') else v for k,v in d.get('textures',{}).items()}); return t
@lru_cache(None)
def variante(b):
    p=A+'blockstates/'+b+'.json'
    if not os.path.exists(p): raise KeyError('no existe '+b)
    d=json.load(open(p))
    if 'variants' in d: v=list(d['variants'].values())[0]; v=v[0] if isinstance(v,list) else v; return v['model'].split('/')[-1]
    v=d['multipart'][0]['apply']; v=v[0] if isinstance(v,list) else v; return v['model'].split('/')[-1]
def tex(b,cara,pr=None):
    m=modelo(variante(b))
    if not m and os.path.exists(A+'textures/block/'+b+'.png'): return b
    K={'arriba':('top','end','up','all','side','texture'),'lado':('side','north','south','wall','all','front','texture','cross','top'),'frente':('front','north','side','all')}[cara]
    for k in K:
        v=m.get(k)
        while v and v.startswith('#'): v=m.get(v[1:])
        if v: return v
    v=m.get('particle') or next(iter(m.values()),None)
    return v if v and not v.startswith('#') else b
@lru_cache(None)
def img(t):
    p=A+'textures/block/'+t+'.png'
    if not os.path.exists(p): p=A+'textures/block/stone.png'
    i=Image.open(p).convert('RGBA'); i=i.crop((0,0,16,16)) if i.width>=16 else i.resize((16,16))
    if t in TINTE: a=np.asarray(i).astype(float); a[...,:3]*=np.array(TINTE[t])/255; i=Image.fromarray(a.astype(np.uint8))
    return i
U=16; AX,BY,CY=U,U/2,U*1.12
def P(x,y,z): return (x-z)*AX,(x+z)*BY-y*CY
LUZ={'top':1.,'sur':.80,'este':.60}
@lru_cache(60000)
def cara_(t,f,u0,v0,u1,v1,w,h,al,osc):
    """w,h en bloques"""
    w+=.05; h+=.05
    s=img(t).crop((int(u0),int(v0),max(int(u0)+1,int(round(u1))),max(int(v0)+1,int(round(v1))))); a=np.asarray(s).astype(float).copy(); a[...,:3]*=LUZ[f]*osc
    if al: a[...,3]*=al
    s=Image.fromarray(np.clip(a,0,255).astype(np.uint8)); sw,sh=s.size
    if f=='top': o=[(0,0),(w*AX,w*BY),(-h*AX,h*BY)]     # u→x, v→z
    if f=='sur': o=[(0,0),(w*AX,w*BY),(0,h*CY)]         # u→x, v→abajo
    if f=='este': o=[(0,0),(w*AX,-w*BY),(0,h*CY)]       # u→-z
    ax,ay=o[1]; bx,by=o[2]; xs=[0,ax,bx,ax+bx]; ys=[0,ay,by,ay+by]; ox,oy=min(xs),min(ys); W=int(math.ceil(max(xs)-ox))+1; H=int(math.ceil(max(ys)-oy))+1
    M=np.linalg.inv(np.array([[ax/sw,bx/sh],[ay/sw,by/sh]])); 
    g=s.transform((W,H),Image.AFFINE,(M[0,0],M[0,1],M[0,0]*(ox+.5)+M[0,1]*(oy+.5),M[1,0],M[1,1],M[1,0]*(ox+.5)+M[1,1]*(oy+.5)),0); return g,ox,oy
SOL=re.compile('stairs|slab|fence|wall$|door|lantern|chain|torch|carpet|bed$|bell|lectern|chest|pane|rail|campfire|anvil|candle|water|lava|leaves|glass|flower|sapling|mushroom$|roots|ladder|vine|bars|button|sign|pot|rod|grindstone|stonecutter|fern|grass$|dead_bush|lilac|rose_bush|peony|orchid|sugar_cane|bamboo$|dripleaf|azalea|cake|hopper|cauldron|composter|enchanting|brewing|banner|snow$|lily|kelp|seagrass|coral|pickle|jigsaw|void|air|wheat|carrots|potatoes|beetroots|path|farmland|petals|frame|berry|crop|conduit|cluster|bud|poppy|dandelion|allium|bluet|tulip|daisy|cornflower|lily|scaffolding|head|skull')
def lleno(s): return s is not None and not SOL.search(s.split('[')[0])
def pr(s):
    b,_,q=s.partition('['); return b,dict(x.split('=') for x in q[:-1].split(',')) if q else {}
G=16
def cajas(s):
    b,p=pr(s); f=p.get('facing')
    if 'stairs' in b:
        a=p.get('half')=='top'; L=[(0,8,0,16,16,16) if a else (0,0,0,16,8,16)]; y0,y1=(0,8) if a else (8,16)
        L.append({'north':(0,y0,0,16,y1,8),'south':(0,y0,8,16,y1,16),'west':(0,y0,0,8,y1,16),'east':(8,y0,0,16,y1,16)}[f or 'north']); return L
    if 'slab' in b: return [(0,8,0,16,16,16)] if p.get('type')=='top' else [(0,0,0,16,16,16)] if p.get('type')=='double' else [(0,0,0,16,8,16)]
    if 'trapdoor' in b:
        if p.get('open')=='true': return [{'north':(0,0,13,16,16,16),'south':(0,0,0,16,16,3),'west':(13,0,0,16,16,16),'east':(0,0,0,3,16,16)}[f]]
        return [(0,13,0,16,16,16)] if p.get('half')=='top' else [(0,0,0,16,3,16)]
    if b.endswith('_door'): return [{'north':(0,0,13,16,16,16),'south':(0,0,0,16,16,3),'west':(13,0,0,16,16,16),'east':(0,0,0,3,16,16)}[f]]
    if 'fence_gate' in b: return [(0,5,7,16,15,9)] if f in('north','south') else [(7,5,0,9,15,16)]
    if 'fence' in b or b.endswith('_wall') and 'torch' not in b or b in('iron_bars',) or 'pane' in b:
        r=2 if 'fence' in b else 4 if b.endswith('_wall') else 1; L=[(8-r,0,8-r,8+r,16,8+r)]; h=(6,15) if 'fence' in b else (0,14) if b.endswith('_wall') else (0,16); q=max(1,r-1)
        for d,c in(('north',(8-q,h[0],0,8+q,h[1],8-r)),('south',(8-q,h[0],8+r,8+q,h[1],16)),('west',(0,h[0],8-q,8-r,h[1],8+q)),('east',(8+r,h[0],8-q,16,h[1],8+q))):
            if p.get(d) in('true','low','tall'): L.append(c)
        return L
    if 'lantern' in b and b!='sea_lantern' and 'jack' not in b: return [(5,1,5,11,8,11),(6,8,6,10,10,10)] if p.get('hanging')=='true' else [(5,0,5,11,7,11),(6,7,6,10,9,10)]
    if b=='chain' or b=='lightning_rod' or b=='end_rod': return [(7,0,7,9,16,9)] if p.get('axis','y')=='y' else [(0,7,7,16,9,9)] if p['axis']=='x' else [(7,7,0,9,9,16)]
    if 'torch' in b: return [(7,0,7,9,10,9)]
    if 'carpet' in b or b in('snow','lily_pad','moss_carpet','pink_petals'): return [(0,0,0,16,1.5,16)]
    if b.endswith('_bed'): return [(0,3,0,16,9,16)]
    if b=='bell': return [(5,4,5,11,12,11),(0,13,7,16,15,9)]
    if b=='lectern': return [(0,0,0,16,2,16),(4,2,4,12,13,12),(1,13,1,15,16,15)]
    if b=='chest' or b=='trapped_chest': return [(1,0,1,15,14,15)]
    if 'rail' in b: return [(0,0,0,16,1,16)]
    if 'campfire' in b: return [(0,0,0,16,7,16)]
    if 'anvil' in b: return [(2,0,2,14,4,14),(5,4,4,11,10,12),(3,10,0,13,16,16)]
    if 'candle' in b: return [(7,0,7,9,7,9)]
    if b in('water','lava'): return [(0,0,0,16,14,16)]
    if b in('dirt_path','farmland'): return [(0,0,0,16,15,16)]
    if b=='ladder' or b=='vine': return [{'north':(0,0,15,16,16,16),'south':(0,0,0,16,16,1),'west':(15,0,0,16,16,16),'east':(0,0,0,1,16,16)}[f or('north' if p.get('south') else 'south' if p.get('north') else 'west' if p.get('east') else 'east')]]
    if b=='flower_pot' or b.startswith('potted'): return [(5,0,5,11,6,11)]
    if b in('cauldron','water_cauldron','lava_cauldron','composter','hopper'): return [(0,0,0,16,16,16)]
    if b=='enchanting_table': return [(0,0,0,16,12,16)]
    if b=='grindstone': return [(4,4,2,12,16,14)]
    if b=='stonecutter': return [(0,0,0,16,9,16)]
    if b=='brewing_stand': return [(7,0,7,9,14,9)]
    if 'button' in b: return [(6,6,14,10,10,16)]
    if b in('wheat','carrots','potatoes','beetroots','grass','fern','tall_grass','large_fern','dead_bush','sunflower','lilac','rose_bush','peony','sugar_cane','blue_orchid','pink_tulip','wither_rose','torchflower','bamboo','small_dripleaf','tall_seagrass','nether_sprouts','red_mushroom','brown_mushroom','hanging_roots','oak_sapling','poppy','dandelion','cornflower','allium','azure_bluet','oxeye_daisy','red_tulip','orange_tulip','white_tulip','lily_of_the_valley','kelp','kelp_plant','seagrass','crimson_roots','warped_roots','spore_blossom','sweet_berry_bush','cobweb','glow_lichen','cave_vines','cave_vines_plant') or 'coral' in b and 'block' not in b: return [('x',)]
    if b=='azalea' or b=='flowering_azalea': return [(0,5,0,16,16,16)]
    if b in('jigsaw','structure_void','air','cave_air','light','barrier'): return []
    return [(0,0,0,16,16,16)]
BRILLA={'lantern':(255,190,90),'soul_lantern':(90,220,230),'glowstone':(255,210,120),'shroomlight':(255,170,80),'sea_lantern':(170,230,230),'lava':(255,120,30),'campfire':(255,160,60),'torch':(255,190,90),'wall_torch':(255,190,90),'redstone_lamp':(255,190,110),'furnace':(255,140,50),'blast_furnace':(255,140,50),'candle':(255,200,110),'jack_o_lantern':(255,180,80),'ochre_froglight':(255,220,140),'verdant_froglight':(170,240,170),'magma_block':(255,110,40),'cave_vines':(255,170,60),'enchanting_table':(110,200,255)}
def dibuja(V,osc=1.,noche=0.,corta=None,fondo=None,margen=8):
    """V: dict (x,y,z)→estado"""
    if corta: V={k:v for k,v in V.items() if corta(*k)}
    xs=[k[0] for k in V]; ys=[k[1] for k in V]; zs=[k[2] for k in V]; x0,x1,y0,y1,z0,z1=min(xs),max(xs)+1,min(ys),max(ys)+1,min(zs),max(zs)+1
    q=[P(x,y,z) for x in(x0,x1) for y in(y0,y1) for z in(z0,z1)]; ox=min(a for a,_ in q)-margen; oy=min(b for _,b in q)-margen; W=int(max(a for a,_ in q)-ox+margen); H=int(max(b for _,b in q)-oy+margen)
    im=Image.new('RGBA',(W,H),fondo or (0,0,0,0)); L=[]
    def pon(t,f,x,y,z,u0,v0,u1,v1,w,h,al=0,o=1.):
        g,gx,gy=cara_(t,f,u0,v0,u1,v1,w,h,al,round(o*osc,2)); px,py=P(x,y,z); im.alpha_composite(g,(max(0,int(round(px+gx-ox))),max(0,int(round(py+gy-oy)))))
    for (x,y,z) in sorted(V,key=lambda k:(k[1]*1.0+k[0]+k[2],k[1])):
        s=V[x,y,z]; b,p=pr(s); full=lleno(s)
        if full and lleno(V.get((x,y+1,z))) and lleno(V.get((x+1,y,z))) and lleno(V.get((x,y,z+1))): continue
        so=1.
        if lleno(V.get((x,y+2,z))) or lleno(V.get((x,y+3,z))): so=.8
        al=.55 if 'glass' in b else .72 if b=='water' else 0
        for c in cajas(s):
            if c[0]=='x':
                t=b if os.path.exists(A+f'textures/block/{b}.png') else tex(b,'lado'); 
                if b in('wheat','carrots','potatoes','beetroots'): t={'wheat':'wheat_stage7','carrots':'carrots_stage3','potatoes':'potatoes_stage3','beetroots':'beetroots_stage3'}[b]
                i=img(t); g=i.resize((int(U*1.4),int(U*1.4)),0); px,py=P(x+.5,y,z+.5); im.alpha_composite(g,(max(0,int(px-ox-g.width/2)),max(0,int(py-oy-g.height+3)))); continue
            a0,b0,c0,a1,b1,c1=[v/16 for v in c]; tl=tex(b,'lado'); ta=tex(b,'arriba')
            if b=='water': tl=ta='water_still'
            if b=='lava': tl=ta='lava_still'
            if b.endswith('_door') and 'trap' not in b: tl=ta=b+('_top' if p.get('half')=='upper' else '_bottom')
            if b=='dirt_path': ta,tl='dirt_path_top','dirt_path_side'
            if b=='farmland': ta,tl='farmland_moist','dirt'
            if b=='grass_block': ta,tl='grass_block_top','grass_block_side'
            if b in('chest','trapped_chest'): ta=tl='oak_planks'
            if b.endswith('_bed'): ta=tl=b[:-4]+'_wool'
            if b=='bell': ta=tl='gold_block'
            if b in('campfire','soul_campfire'): ta=tl='campfire_log_lit'
            if 'log' in b or 'stem' in b and 'mushroom' not in b or 'pillar' in b or b=='basalt' or b=='polished_basalt' or b=='bone_block' or b=='hay_block':
                if p.get('axis')=='x': ta_,ts,te=tl,tl,ta
                elif p.get('axis')=='z': ta_,ts,te=tl,ta,tl
                else: ta_,ts,te=ta,tl,tl
            else: ta_,ts,te=ta,tl,tl
            f=p.get('facing')
            if f in('south','east') and b in('furnace','blast_furnace','smoker','loom','chiseled_bookshelf','carved_pumpkin','jack_o_lantern','observer','dispenser','dropper','beehive','bee_nest','lectern','piston','barrel'):
                fr=tex(b,'frente') if b not in('barrel',) else 'barrel_top'
                if p.get('lit')=='true' and 'furnace' in b or b=='smoker' and p.get('lit')=='true': fr=b+'_front_on'
                if f=='south': ts=fr
                else: te=fr
            if b=='redstone_lamp' and p.get('lit')=='true': ta_=ts=te='redstone_lamp_on'
            if 'mushroom_block' in b or b=='mushroom_stem': ta_=ts=te=b
            topo=not(b1==1 and full and lleno(V.get((x,y+1,z)))) and not(al and V.get((x,y+1,z),'').startswith(b) and b1>.8)
            if topo: pon(ta_,'top',x+a0,y+b1,z+c0,a0*16,c0*16,a1*16,c1*16,a1-a0,c1-c0,al,so)
            if not(c1==1 and full and lleno(V.get((x,y,z+1)))) and not(al and pr(V.get((x,y,z+1),'x'))[0]==b): pon(ts,'sur',x+a0,y+b1,z+c1,a0*16,16-b1*16,a1*16,16-b0*16,a1-a0,b1-b0,al,so)
            if not(a1==1 and full and lleno(V.get((x+1,y,z)))) and not(al and pr(V.get((x+1,y,z),'x'))[0]==b): pon(te,'este',x+a1,y+b1,z+c1,16-c1*16,16-b1*16,16-c0*16,16-b0*16,c1-c0,b1-b0,al,so)
        if b in BRILLA and (p.get('lit','true')=='true'): L.append((x,y,z,BRILLA[b]))
    if L:
        k=4; gl=np.zeros((H//k+1,W//k+1,3),np.float32)
        import cv2
        for x,y,z,c in L:
            px,py=P(x+.5,y+.5,z+.5); cv2.circle(gl,(int((px-ox)/k),int((py-oy)/k)),3,[float(v) for v in c],-1)
        gl=cv2.GaussianBlur(gl,(0,0),9)*3.2+cv2.GaussianBlur(gl,(0,0),3)*1.0; gl=cv2.resize(gl,(W,H),interpolation=cv2.INTER_LINEAR)
        a=np.asarray(im).astype(np.float32); base=a[...,:3]*(1-noche); a[...,:3]=np.clip(base+a[...,:3]*gl/255*(.55+noche)+gl*.10*(a[...,3:]>0),0,255); im=Image.fromarray(a.astype(np.uint8))
    return im
