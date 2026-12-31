"""La caleta: media luna de casas alrededor de los botes. El pozo dulce queda detras de la duna; el pescado se seca al viento."""
from comun import *
T='caleta'; SEM_B=3
P=Pal(base=['stone_bricks','cobblestone','andesite'],muro=['white_concrete','white_concrete','calcite'],poste='stripped_dark_oak_log',viga='stripped_dark_oak_log',piso='birch_planks',techo='dark_oak',techo2='spruce',borde='spruce',cumbre='dark_oak',puerta='birch',valla='birch_fence',tapa='dark_oak',cama='white',flor=['potted_white_tulip','potted_cornflower','potted_azure_bluet'],hum=['bricks'])
P2=P.con(muro=['birch_planks'],poste='stripped_spruce_log',viga='stripped_spruce_log',techo='stone_brick',techo2='cobblestone',cumbre='stone_brick',borde='dark_oak',cama='light_blue',tejado='tendido')
P3=P.con(muro=['cyan_terracotta','light_blue_terracotta','cyan_terracotta'],poste='stripped_birch_log',viga='stripped_birch_log',techo='spruce',borde='birch',cumbre='spruce',cama='cyan')
P4=P.con(muro=['stripped_birch_wood[axis=y]','stripped_birch_wood[axis=y]','birch_planks'],poste='dark_oak_log',viga='dark_oak_log',techo='waxed_oxidized_cut_copper',techo2='waxed_weathered_cut_copper',cumbre='waxed_oxidized_cut_copper',borde='dark_oak',cama='blue',tejado='tendido')
def bote(o,x0,y0,z0,L=9,m='spruce',vela=None):
    """bote de tablas, proa al sur"""
    for i in range(L):
        t=i/(L-1); w=1.9*math.sin(math.pi*min(1,(t*.9+.12)))**.55 if i<L-1 else 0
        for x in range(-2,3):
            if abs(x)<=w: o.p(x0+x,y0,z0+i,m+'_planks'); 
            if abs(x)<=w+.9 and abs(x)>w-.35 or (i in(0,) and abs(x)<=1): o.p(x0+x,y0+1,z0+i,esc(m,'south' if i==0 else 'west' if x<0 else 'east' if x>0 else 'north') if False else m+'_planks' if False else losa('dark_oak','top') if (i+x)%2 or True else 0)
            elif abs(x)<=w: o.p(x0+x,y0+1,z0+i,AIRE)
    o.p(x0,y0+1,z0+L-1,losa('dark_oak','top')); o.p(x0,y0+1,z0+2,losa(m)); o.p(x0,y0+1,z0+6 if L>8 else z0+4,tonel())
    if vela: 
        [o.p(x0,y,z0+4,valla(m+'_fence')) for y in range(y0+1,y0+9)]; [o.p(x0+x,y,z0+4,vela+'_wool') for y in range(y0+4,y0+8) for x in((1,2) if y<y0+7 else (1,))]
def muelle(s=1):
    """muelle de tablas con botes amarrados; el piso va a un bloque del agua"""
    o=Casa(P,s); L=34
    for z in range(0,L):
        for x in range(-2,3):
            o.p(x,0,z,['spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]']); [o.p(x,y,z,AIRE) for y in(1,2,3)]
        if z%5==2: 
            for x in(-3,3): [o.p(x,y,z,'spruce_log[axis=y]') for y in range(-4,2)]; z%10==2 and o.p(x,2,z,farol())
    for x in range(-7,8):
        for z in range(24,29): 
            if abs(x)>2: o.p(x,0,z,'spruce_planks'); [o.p(x,y,z,AIRE) for y in(1,2,3)]
    for x in(-7,7):
        for z in(24,28): [o.p(x,y,z,'spruce_log[axis=y]') for y in range(-4,2)]; o.p(x,2,z,farol())
    bote(o,-6,-1,12,9,'spruce','white'); bote(o,6,-1,9,8,'oak'); bote(o,0,-1,35,9,'spruce','orange') if False else None
    for x,z in((-1,30),(1,30),(-5,26),(5,26),(6,26)): o.p(x,1,z,tonel()); 
    o.p(-5,2,26,tonel('south')); o.p(5,1,25,'composter[level=5]'); o.p(1,1,L-1,valla('spruce_fence')); o.p(1,2,L-1,farol()); o.meta.update(es='comida',frente=(0,0,0),punto=(0,1,27)); return o
def secadero(s=1):
    """largas ramadas con el pescado abierto al sol, y la mesa donde se sala"""
    o=Casa(P,s); q=random.Random(s)
    for x in range(-8,9):
        for z in range(-5,6): 
            if (abs(x)-8)+(abs(z)-5)<-1 or True: o.p(x,0,z,['sandstone','smooth_sandstone','gravel','sandstone'])
    for z in(-4,-1,2):
        for x in(-7,-2,3,7): [o.p(x,y,z,'stripped_birch_log[axis=y]' if y<4 else valla('birch_fence')) for y in(1,2,3,4)]
        for x in range(-7,8):
            for y in(2,4):
                if o.g(x,y,z) is None or (y==4 and o.g(x,y,z)): o.p(x,y,z,valla('birch_fence'))
            for y in(1,3):
                if o.g(x,y,z) is None and q.random()<.78: o.p(x,y,z,tapa(q.choice(['birch','birch','acacia','jungle','mangrove']),q.choice(['north','south']),True,'top'))
    for x in range(-7,-1): o.p(x,1,5,losa('spruce','top')) if x%3 else o.p(x,1,5,tonel())
    o.p(3,1,5,'smoker[facing=south,lit=true]'); o.p(4,1,5,tonel()); o.p(5,1,5,tonel()); o.p(4,2,5,tonel('south')); o.p(6,1,5,'dried_kelp_block'); o.p(6,2,5,'dried_kelp_block'); o.p(7,1,5,'dried_kelp_block')
    for x in(-8,8): o.p(x,1,5,valla('birch_fence')); o.p(x,2,5,farol())
    o.meta.update(es='taller',frente=(0,0,6),punto=(0,1,4)); return o
def salina(s=1):
    """pozas bajas donde el sol deja la sal"""
    o=Casa(P,s)
    for x in range(0,15):
        for z in range(0,11):
            b=x%7==0 or z%5==0; o.p(x,0,z,['smooth_sandstone','sandstone'] if b else AGUA); 
            if not b: o.p(x,-1,z,'white_concrete' if (x+z)%3 else 'smooth_quartz')
    for x,z,h in((3,3,2),(4,3,1),(3,2,1),(10,8,2),(10,7,1),(11,8,1),(10,2,1)): [o.p(x,y,z,'white_concrete_powder' if y else 'smooth_quartz') for y in range(0,h+1)]
    o.p(14,1,10,valla('birch_fence')); o.p(14,2,10,farol()); o.p(0,1,10,tonel()); o.p(0,1,9,tonel()); o.meta.update(es='taller',frente=(7,0,11),punto=(7,1,5)); return o
def faro(s=1):
    """el faro: escalera por dentro, corredor y la luz arriba"""
    o=MC.guardia(P.con(muro=['white_concrete']),s,15); 
    for (x,y,z),b in list(o.v.items()):
        if b=='white_concrete' and (y//3)%2==1: o.v[x,y,z]='red_concrete'
    o.f(2,18,2,4,18,4,'glowstone' if False else 'sea_lantern'); return o
def plaza(s=1):
    """un mastil con banderas y la campana del puerto"""
    o=Casa(P,s); o.f(-3,0,-3,3,0,3,['stone_bricks','smooth_sandstone','andesite','smooth_sandstone']); [o.p(0,y,0,'stripped_dark_oak_log[axis=y]') for y in range(1,11)]
    for y,L in((9,3),(6,4)): 
        for x in range(-L,L+1): x and o.p(x,y,0,valla('dark_oak_fence'))
    for x,c in((-3,'white'),(-2,'light_blue'),(2,'white'),(3,'orange')): o.p(x,5,0,c+'_wool')
    o.p(0,3,1,'dark_oak_log[axis=z]'); o.p(0,2,1,'bell[attachment=ceiling,facing=south,powered=false]'); [o.p(x,1,z,tonel()) for x,z in((-3,-3),(-2,-3),(3,3))]; [o.p(x,1,-2,esc('birch','north')) for x in(1,2)]; o.p(4,5,0,farol(True)); o.p(-4,5,0,farol(True)); o.meta.update(es='plaza',frente=(0,0,4),punto=(1,1,2)); return o
def red():
    o=O(); [o.p(x,y,0,valla('birch_fence')) for x in(0,4) for y in(0,1,2)]; [o.p(x,y,0,'cobweb') for x in(1,2,3) for y in(1,2) if (x+y)%3]; [o.p(x,2,0,valla('birch_fence')) for x in(1,2,3)]; return o
def varado():
    o=O(); c=Casa(P,1); bote(c,0,0,0,8,'oak'); o.v=c.v; return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),larga(P2,2),torreon(P3,3),familia(P4,4),cabana(P2,5),alta(P,6),angosta(P3,7),cabana(P4,8).espejo(),alta(P4,9).espejo()]
    L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=MC.alcaldia(P,2),taberna=MC.taberna(P3,3),copias=MC.copias(P2,4),bodega=MC.bodega(P4,5),curandera=MC.curandera(P,6),faro=faro(),muelle=muelle(),secadero=secadero(),salina=salina(),plaza=plaza(),descanso=MC.descanso(P,3,'birch'),pozo=MC.pozo(P,1),huerto=MC.huerto(P,1,13,8,('potatoes','potatoes'),False),corral=MC.corral(P2,3,('chicken','chicken','goat','cat' if False else 'chicken'),9,8,'sandstone')).items(): G[n]=[pieza(T,n+'_a',o)]
    nacen(T,'plains'); return G
def plano(id='caleta_a',sem=1):
    from plano import Plano
    W,D=128,124; p=Plano(id,T,W,D,sem,tope=9,agua=30,orienta='agua',margen=12); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; M={'cobblestone':2,'stone_bricks':1,'sandstone':2}; c=64
    letras(p,M,{'gravel':3,'smooth_sandstone':2,'dirt_path':1},{'sandstone_slab':1,'birch_slab':1},{'smooth_sandstone':2,'sandstone':3,'gravel':1},{'sand':3,'sandstone':1,'coarse_dirt':1},{'grass':1,'dead_bush':1},.05,'birch_fence',fondo={'sand':1,'clay':1})
    p.letra('d','libre',planta={'grass':6,'tall_grass[half=lower]':3,'azure_bluet':1},brota=.4,muro=M); p.letra('m','piso',lleno='spruce_planks',muro=M)
    p.pinta('d',[(x,z) for z in range(4,40) for x in range(12,116) if ((x-c)/52)**2+((z-44)/40)**2<1]); p.pinta('.',[(x,z) for z in range(30,82) for x in range(8,120) if ((x-c)/56)**2+((z-60)/40)**2<1 and not math.hypot((x-c)/1.15,z-92)<27],' d')
    pz=p.zona('plaza',[k for k in p.disco(c,54,9.5)],'p',pisa=True); p.pieza('plaza',c-2,57)
    aro=lambda a,R=34:(c+R*1.25*math.cos(math.radians(a)),90+R*math.sin(math.radians(a))); p.calle([aro(a) for a in range(-168,-11,12)],4)
    mu=p.zona('muelle',p.rect(c-2,68,c+2,72),'m',quiere=901,suelta=False); p.pieza('muelle',c,72); p.calle([(c,63),(c,68)],4); p.calle([(c,45),(c+2,30),(c-1,16),(c+2,2)],3)
    S=casero(p,30); S('secadero',42,82,0) if False else S('secadero',40,74,0,quiere=902); S('salina',90,72,0,quiere=901)
    # detras de la duna, el pozo dulce y las papas
    w=p.solar('pozo',c+10,24,3,busca=6,une=True); q=p.solares[-1]; x0,z0=p.loc(q['x'],q['z'],3,0,-6); xc=x0+6; ca=p.canal('acequia',[[(x0,z0),(xc,z0)],[(xc+1,z0),(xc+2,z0-1),(xc+2,z0+16)]]); p.iguala(ca[0],w); h=p.solar('huerto',xc+13,z0+8,3,atras=0); p.iguala(ca[1],h); q=p.solares[-1]; p.enlaza(q['x'],q['z'],3)
    p.solares[-2] if False else None
    S('alcaldia',c-18,44,0); S('taberna',c+24,50,0); S('copias',c-34,50,0); S('bodega',c+40,56,1); S('curandera',30,60,3); S('faro',112,84,1,quiere=903); S('corral',34,24,3)
    S('descanso',78,34,0); S('chicas',18,70,3); S('anchas',44,24,3); S('chicas',c+16,42,1); S('chicas',106,66,1); S('chicas',52,34,3); S('anchas',22,48,3); S('chicas',12,84,3); S('chicas',98,48,0)
    p.motivo('red',red()); p.motivo('bote',varado()); p.motivo('poste',poste('birch_fence',4)); p.motivo('ropa',tendedero()); p.junto(['poste'],'=p',10,sem,letras='.d'); p.reparte(['red','ropa'],7,'.',lejos=9,libre=3,sem=2); p.reparte(['bote'],4,'.',lejos=12,libre=4,sem=5)
    p.gente=[['aldeano',c+a,54+b] for a,b in((-6,-3),(6,-3),(-7,1),(7,1),(-4,-6),(4,-6),(0,-7),(-5,5),(5,5),(3,7),(-3,7),(7,-1),(-7,-2),(1,-5))]+[['gente/golem',c+5,57],['gente/gato',c+2,60],['gente/gato',c-2,48]]; p.ronda(((16,84),(110,82),(64,6),(64,66)),'gravel')
    mar=[(True,x,z) for x in(34,50,64,78,94) for z in(100,110,120)]+[(False,x,z) for x in(20,44,64,84,108) for z in(20,34,46)]; p.agua_=mar; return p
def todo():
    r=[plano(),plano('caleta_b',SEM_B)]
    for p in r: print(p.id,p.escribe(mar=p.agua_),'sin calle:',p.sueltos())
    return r
