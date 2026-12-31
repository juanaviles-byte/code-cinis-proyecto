"""El cerro: casas de colores en niveles, una escalera larga y la vertiente que baja por canaletas de casa en casa."""
from kit import *
import modelos_comunes as MC
from llanura import poste,arbol,tendedero
T='cerro'
B=['cobblestone','stone_bricks','andesite','mossy_cobblestone']
def color(c,techo='brick',borde='granite',cama='white',tejado='tendido',**k): return Pal(base=B,muro=c,poste='stripped_spruce_log',viga='stripped_spruce_log',piso='spruce_planks',techo=techo,cumbre=techo,borde=borde,puerta='spruce',valla='spruce_fence',tapa='spruce',cama=cama,tejado=tejado,flor=['potted_red_tulip','potted_orange_tulip','potted_cornflower','potted_cactus'],**k)
A_=color(['yellow_terracotta','yellow_terracotta','yellow_concrete_powder' if False else 'yellow_terracotta'],cama='yellow'); R_=color(['red_terracotta'],'spruce','dark_oak',cama='red'); C_=color(['light_blue_terracotta','light_blue_terracotta','cyan_terracotta'],'brick','granite',cama='light_blue'); V_=color(['green_terracotta','lime_terracotta','green_terracotta'],'spruce','dark_oak',cama='green'); N_=color(['orange_terracotta'],'waxed_oxidized_cut_copper','waxed_weathered_cut_copper',cama='orange'); W_=color(['white_terracotta','white_terracotta','calcite'],'brick','granite'); M_=color(['magenta_terracotta','pink_terracotta','pink_terracotta'],'deepslate_tile','cobbled_deepslate',cama='pink')
P=W_
def vertiente(s=1):
    """la roca donde nace el agua: un ojo entre piedras con musgo y una pila para llenar baldes"""
    o=Casa(P,s); M=['stone','andesite','mossy_cobblestone','cobblestone','moss_block']
    from cueva import ruido
    n=ruido(s)
    for x in range(-6,7):
        for z in range(-5,4):
            h=7.5*math.sqrt(max(0,1-(x/6.4)**2-((z+1)/4.6)**2))+(n(x,0,z,3)-.5)*2.4
            if z>0 and abs(x)<3: h=0
            for y in range(0,max(1,round(h)+1)): o.p(x,y,z,M if y else 'stone')
            if h>1 and o.R.random()<.35: o.p(x,round(h)+1,z,['moss_carpet','fern','moss_carpet'])
    for y in(1,2,3,4): o.p(0,y,0,None if y>4 else AIRE)
    o.p(0,4,-1,AGUA); o.p(0,5,-1,'stone'); [o.p(a,y,0,M) for a in(-1,1) for y in range(1,5)]; o.p(0,4,0,'water[level=8]'); [o.p(0,y,0,'water[level=8]') for y in(1,2,3)]
    o.f(-3,0,0,3,0,4,B); o.f(-2,0,1,2,0,3,AGUA); o.p(0,0,0,AGUA); o.f(-2,-1,0,2,-1,3,'gravel'); o.p(0,0,4,AGUA); [o.p(x,1,4,losa('stone_brick')) for x in(-3,3)]
    for x in(-3,3): [o.p(x,1,z,muro('cobblestone_wall')) for z in(1,2,3)]
    o.p(3,2,3,farol()); o.p(4,1,2,'water_cauldron[level=3]'); o.p(4,0,2,'cobblestone'); o.meta.update(es='agua',frente=(2,0,5),punto=(2,1,5)); return o
def mirador(s=1):
    """la terraza que sale sobre el vacio, con glorieta: desde aqui se ve todo"""
    o=Casa(W_.con(techo='waxed_oxidized_cut_copper',cumbre='waxed_oxidized_cut_copper',borde='waxed_weathered_cut_copper'),s); q=o.P
    for x in range(-6,7):
        for z in range(-8,1):
            d=math.hypot(x,z+4)
            if d<=5.6: o.p(x,0,z,'stone_bricks' if d>4.4 else ['smooth_stone','polished_andesite','smooth_stone']); 
            if 4.6<d<=5.6 and not(z>=-1 and abs(x)<2): o.p(x,1,z,muro('stone_brick_wall')); 
    for a in range(0,360,60):
        x,z=round(3.7*math.cos(math.radians(a+30))),-4+round(3.7*math.sin(math.radians(a+30))); [o.p(x,y,z,'stripped_spruce_log[axis=y]') for y in(1,2,3,4)]; o.p(x,4,z,'stripped_spruce_wood[axis=y]')
    o.cono(0,-4,5.2,5,4.5,mat=['waxed_oxidized_cut_copper','waxed_oxidized_cut_copper','waxed_weathered_cut_copper'],tapa_='lightning_rod[facing=up,powered=false,waterlogged=false]'); o.p(0,4,-4,farol(True)) if o.g(0,5,-4) not in(None,AIRE) else o.luz(0,4,-4)
    for x,f in((-2,'west'),(2,'east')): [o.p(x,1,z,esc('spruce',f)) for z in(-5,-4,-3)]
    o.p(0,1,-8,muro('stone_brick_wall')); o.p(1,1,-5,'cartography_table'); o.meta.update(es='estar',frente=(0,0,1),punto=(0,1,-2)); return o
def plaza(s=1):
    """explanada chica con campana colgada de un arco de piedra y una palmera... de cerro: un algarrobo"""
    o=Casa(P,s); o.f(-3,0,-3,3,0,3,['polished_andesite','smooth_stone','andesite','stone_bricks'])
    for x in(-2,2): [o.p(x,y,0,'stone_bricks' if y<4 else 'chiseled_stone_bricks') for y in(1,2,3,4)]
    o.f(-2,5,0,2,5,0,'stone_bricks'); o.p(-1,4,0,esc('stone_brick','west','top')); o.p(1,4,0,esc('stone_brick','east','top')); [o.p(x,6,0,losa('stone_brick')) for x in range(-2,3)]; o.p(0,4,0,'bell[attachment=ceiling,facing=south,powered=false]'); 
    for x in(-3,3): o.p(x,1,-3,muro('stone_brick_wall')); o.p(x,2,-3,farol()); [o.p(x,1,z,esc('spruce','west' if x<0 else 'east')) for z in(1,2)]
    o.meta.update(es='plaza',frente=(0,0,4),punto=(0,1,2)); return o
def telar(s=1):
    """la casa de la lana: secan los vellones colgados afuera"""
    o=MC.bodega(M_,s); [o.p(k[0],k[1],k[2],AIRE) for k in list(o.v) if nom(o.v[k]) in('hay_block','barrel') and 0<k[0]<10 and 0<k[2]<7]; o.p(2,1,1,'loom[facing=south]'); o.p(3,1,1,'loom[facing=south]'); o.p(8,1,1,'cartography_table'); o.p(1,1,1,'white_wool'); o.p(1,2,1,'light_gray_wool'); o.p(9,1,1,'brown_wool'); o.p(9,1,2,'white_wool'); o.p(9,2,1,'white_wool')
    for x in(1,9): [o.p(x,y,9,valla('spruce_fence')) for y in(1,2,3)]
    for i,x in enumerate((1,2,8,9)): 
        if x in(2,8): o.p(x,3,9,valla('spruce_fence')); o.p(x,2,9,('white','orange','light_blue','red')[i]+'_wool')
    o.meta.update(es='taller',punto=(4,1,3)); return o
def cabras(s=1): 
    o=MC.corral(R_,s,('goat','goat','goat','sheep'),12,8,'grass_block[snowy=false]'); 
    for x,z,h in((9,2,1),(10,2,2),(9,3,1)): [o.p(x,y,z,['stone','andesite']) for y in range(1,h+1)]
    return o
def piezas():
    from guarda import pieza,gente,bicho
    q=[alta(A_,1),angosta(R_,2),cabana(C_,3),torreon(V_,4),ele(N_,5),alta(M_,6).espejo(),angosta(C_,7).espejo(),cabana(A_,8).espejo(),familia(W_.con(muro=['cyan_terracotta','light_blue_terracotta']),9)]
    G=dict(casa=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)])
    for n,o in dict(alcaldia=MC.alcaldia(W_,2),taberna=MC.taberna(R_.con(tejado='tendido'),3),copias=MC.copias(C_,4),bodega=MC.bodega(V_,5),curandera=MC.curandera(A_,6),guardia=MC.guardia(W_,7,7),telar=telar(),cabras=cabras(),vertiente=vertiente(),mirador=mirador(),plaza=plaza(),huerto=MC.huerto(W_,3,13,8,('potatoes','potatoes','beetroots'))).items(): G[n]=[pieza(T,n+'_a',o)]
    G['chicas']=G['casa'][:3]+G['casa'][5:8]; G['anchas']=[G['casa'][3],G['casa'][4],G['casa'][8]]; gente(T,'taiga'); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat'); return G
def plano(id='cerro_a',sem=1):
    from plano import Plano
    W,D=112,146; p=Plano(id,T,W,D,sem,tope=16,agua=8,margen=14); p.grupos=piezas(); q=random.Random(sem)
    M={'cobblestone':4,'stone_bricks':2,'andesite':3,'mossy_cobblestone':2}
    p.letra('.','libre',planta={'grass':6,'fern':1,'poppy':1,'cornflower':1,'azure_bluet':1},brota=.18,muro=M)
    p.letra('=','piso',lleno={'cobblestone':3,'andesite':2,'gravel':2,'stone_bricks':1},media={'cobblestone_slab':2,'andesite_slab':1},muro=M,baranda='stone_brick_wall'); p.letra('p','piso',lleno={'stone_bricks':2,'andesite':3,'cobblestone':3,'polished_andesite':1},muro=M,baranda='stone_brick_wall'); p.letra('E','piso',lleno={'stone_bricks':1},media='stone_brick_slab',escala={'stone_brick_stairs':3,'cobblestone_stairs':2,'andesite_stairs':1},muro=M,baranda='stone_brick_wall')
    p.letra('s','piso',lleno={'grass_block':5,'gravel':2,'coarse_dirt':1},planta={'grass':3,'red_tulip':1,'orange_tulip':1},brota=.12,muro=M); p.letra(',','piso',lleno={'cobblestone':2,'mossy_cobblestone':2,'andesite':1},muro=M); p.letra('~','agua',bajo={'gravel':2,'stone':1}); p.letra('#','puente',media='spruce_slab',bajo='gravel')
    p.pinta('.',[(x,z) for z in range(2,D-4) for x in range(4,W-4) if ((x-W/2)/(W/2-2))**6+((z-D/2)/(D/2-2))**6<1])
    # seis niveles: cada uno con su calle al sur y las casas atras. zs: donde va la calle
    N=6; zs=[130-22*k for k in range(N)]; on=[lambda x,k=k:round(1.6*math.sin(x/11+k*1.7)) for k in range(N)]; L=[]; x0,x1=[10,8,6,8,12,22],[96,102,104,102,98,88]
    for k in range(N):
        cel=[(x,zs[k]+on[k](x)+d) for x in range(x0[k],x1[k]+1) for d in(-1,0,1,2)]; L.append(p.zona('patio',cel,'=' if k!=2 else 'p',quiere=5*k,pesa=len(cel)))
    for k in range(N-1): p.bajo(L[k+1],L[k],4,6)
    # la escalera larga, que cambia de lado en cada nivel
    XE=[50,66,44,64,48]
    for k in range(N-1): x=XE[k]; p.calle([(x,zs[k]+on[k](x)-1),(x,zs[k+1]+on[k+1](x)+2)],4,escala='E',recta=True)
    p.calle([(52,zs[0]+2),(54,144)],4,escala='E',recta=True)
    # el agua: nace arriba y baja de nivel en nivel, por detras de cada calle
    v=p.solar('vertiente',58,zs[5]-4,0,atras=0); p.iguala(v,L[5]); vx=p.solares[-1]['x']-2
    XC=[None]*N; lado=[94,18,92,20,84]; cx=vx; za=zs[5]-3; ant=None; C=[]
    for k in range(N-1,-1,-1):
        z=zs[k]+on[k](cx)-3; xf=lado[k] if k<5 else 80
        if k==0: xf=20
        fila=[(x,zs[k]+on[k](x)-3) for x in (range(cx,xf+1) if xf>cx else range(cx,xf-1,-1))]
        tr=[(cx,y) for y in range(za,z+1)]+fila+[(xf,y) for y in range(zs[k]+on[k](xf)-2,zs[k]+on[k](xf)+3)] if k else [(cx,y) for y in range(za,z+1)]+fila
        A=set(tr); 
        for (a,b),(c_,d) in zip(tr,tr[1:]):
            if a!=c_ and b!=d: A.add((a,d))
        i=len(p.zonas); cel=[]
        for x,y in A:
            n=p.n[y][x]
            if n==-1: p.s[y][x]='~'; cel.append((x,y))
            else: p.s[y][x]='#'
            p.n[y][x]=('z',i)
        p.zonas.append(dict(n='canaleta',c=cel,quiere=None,pesa=1,suelta=True))
        for x,y in A:
            for a in(-1,0,1):
                for b in(-1,0,1):
                    X,Y=x+a,y+b
                    if p.en(X,Y) and p.n[Y][X]==-1: p.s[Y][X]=','; p.n[Y][X]=('z',i)
        p.iguala(i,L[k]); C.append(i); cx=xf; za=zs[k]+on[k](xf)+4
    po=p.zona('poza',p.blob(16,zs[0]-3,3,2),'~',pesa=4); p.iguala(po,L[0])
    for x,z in {(x+a,z+b) for x,z in p.zonas[po]['c'] for a in(-1,0,1) for b in(-1,0,1)}:
        if p.en(x,z) and p.n[z][x]==-1: p.s[z][x]=','; p.n[z][x]=('z',po)
    pm=p.zona('patio',[(x,z) for x,z in p.disco(84,zs[4]+on[4](84)+6,6)],'p',quiere=20); p.iguala(pm,L[4]); p.pieza('mirador',84,zs[4]+on[4](84)+2,2,n=pm)
    pz=p.zona('plaza',p.rect(44,zs[2]+on[2](50)+2,64,zs[2]+on[2](50)+9),'p',quiere=10); p.iguala(pz,L[2]); p.pieza('plaza',54,zs[2]+on[2](50)+8,0,n=pz)
    # las casas, nivel por nivel
    def S(de,k,x):
        for d in sorted(range(-22,23),key=abs):
            X=x+d; 
            for dz in range(4+p.medida(de)[3],8+p.medida(de)[3]):
                z=zs[k]+on[k](X)-dz; c=p._pisa(de,X,z,0,1,1)
                if X in range(x0[k],x1[k]) and all(p.en(*q_) and p.n[q_[1]][q_[0]]==-1 for q_ in c if q_[1]<z+1) and all(p.en(*q_) for q_ in c):
                    i=p.solar(de,X,z,0,atras=0,frente=0); p.iguala(i,L[k]); puente(X,z,k); return i
        print('  no cabe',de,k,x)
    def puente(x,z,k):
        for zz in range(z+1,zs[k]+on[k](x)-1):
            for a in(0,1):
                n=p.n[zz][x+a]; p.s[zz][x+a]='#' if p.s[zz][x+a] in '~#' else '='; 
                if n==-1: p.n[zz][x+a]=('z',L[k])
    S('taberna',0,74); S('chicas',0,34); S('guardia',0,92)
    S('chicas',1,26); S('chicas',1,84)
    S('alcaldia',2,60); S('copias',2,82); S('bodega',2,30)
    S('chicas',3,30); S('curandera',3,48); S('chicas',3,82); S('huerto',3,18) 
    S('telar',4,66); S('anchas',4,30); S('chicas',4,84); 
    S('cabras',5,34); S('huerto',5,82) 
    p.motivo('poste',poste('spruce_fence',4)); p.motivo('ropa',tendedero()); p.motivo('pino',arbol('spruce',6,2.3,3)); p.motivo('mata',arbol('oak',3,1.9,4))
    from kit import O
    o=O(); o.p(0,0,0,'cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]'); o.p(0,1,0,farol()); p.motivo('farol',o)
    p.junto(['farol','poste'],'=pE',10,sem); p.reparte(['pino','mata','mata'],22,lejos=7,libre=2,sem=sem); p.reparte(['ropa'],5,lejos=9,libre=3,sem=sem+2)
    zc=zs[2]+on[2](50)+4; p.gente=[['aldeano',x,zc] for x in(45,47,49,59,61,63)]+[['aldeano',x,zs[k]+on[k](x)] for x,k in((30,0),(70,0),(40,1),(80,1),(40,3),(70,3),(40,4),(70,4),(40,5))]+[['gente/golem',52,zc-1],['gente/gato',62,zc+2]]
    p.ronda(((14,130),(94,130),(14,86),(98,86),(24,42),(86,20)),'cobblestone')
    return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
