"""La llanura: calles en cruz y campos alrededor. El agua sale de la noria del pozo grande y riega por acequia; el molino se ve de lejos."""
from kit import *
import modelos_comunes as MC
T='llanura'; SEM_B=3
P=Pal(muro=['white_terracotta','white_terracotta','white_terracotta','birch_planks'],poste='stripped_oak_log',viga='stripped_oak_log',piso='oak_planks',techo='spruce',techo2='dark_oak',borde='dark_oak',cumbre='spruce',puerta='oak',valla='oak_fence',tapa='spruce',cama='white',flor=['potted_poppy','potted_dandelion','potted_oxeye_daisy','potted_cornflower'])
P2=P.con(muro=['mud_bricks','packed_mud','mud_bricks'],poste='oak_log',viga='stripped_spruce_log',techo='dark_oak',techo2='spruce',borde='oak',cumbre='dark_oak',cama='yellow')
P3=P.con(muro=['oak_planks'],poste='spruce_log',viga='spruce_log',techo='brick',techo2='granite',borde='spruce',cumbre='brick',cama='red',tejado='tendido')
P4=P.con(muro=['calcite','calcite','white_terracotta'],base=['stone_bricks','cobblestone','mossy_stone_bricks'],techo='spruce',techo2='spruce',borde='dark_oak',tejado='empinado',cama='light_blue')
def molino(s=1):
    """torre redonda que se angosta, casquete de madera y cuatro aspas de tela; adentro la tolva y los sacos"""
    o=Casa(P,s); H=15
    for y in range(0,H+1):
        r=5.6-(y/H)*1.9
        for x in range(-6,7):
            for z in range(-6,7):
                d=math.hypot(x,z)
                if d<=r:
                    m=(P.base if y<3 else ['calcite','calcite','calcite','white_terracotta']) if d>r-1.25 else (P.piso if y in(0,5,10) else AIRE); o.p(x,y,z,m)
        if y in(5,10):
            for x in range(-6,7):
                for z in range(-6,7):
                    if r-1.25<math.hypot(x,z)<=r: o.p(x,y,z,'stripped_spruce_log[axis=y]' if (x+z)%3==0 else 'spruce_planks')
    for i in range(3):   # escalon por piso
        pass
    o.escalera(-3,2,0,5,'north'); o.escalera(2,-2,5,5,'south') 
    for z in(0,1,2): o.p(-3,5,z,AIRE)
    for z in(-2,-1,0): o.p(2,10,z,AIRE)
    # casquete
    for i in range(6):
        r=4.9*math.sqrt(max(0,1-(i/5.6)**2))
        for x in range(-5,6):
            for z in range(-5,6):
                d=math.hypot(x,z); r2=4.9*math.sqrt(max(0,1-((i+1)/5.6)**2))
                if d<=r: o.p(x,H+1+i,z,'dark_oak_planks' if (d>r2-.6 or i==5) and (x+z+i)%4 else 'spruce_planks' if d>r2-.6 or i==5 else AIRE)
    # eje y aspas, mirando al sur
    for z in range(-2,7): o.p(0,H+2,z,'stripped_oak_log[axis=z]')
    Z=6; cx,cy=0,H+2; o.p(0,cy,Z+0,'stripped_dark_oak_log[axis=z]')
    for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
        for k in range(1,10):
            x,y=dx*k,cy+dy*k; o.p(x,y,Z,valla('spruce_fence'))
            if k>2:
                for w in(1,2): a,b=x+(-dy)*w,y+dx*w; o.p(a,b,Z,'white_wool' if (k+w)%4 else 'light_gray_wool')
    o.entrada(0,max(z for (x,y,z),b in o.v.items() if x==0 and y==2 and z<6)); 
    for x,y,z,c in((5,3,0,'east'),(-5,3,0,'west'),(4,8,0,'east'),(-4,8,0,'west'),(0,8,-4,'north'),(0,12,-3,'north')): o.p(x,y,z,valla('glass_pane')) if o.g(x,y,z) not in(None,AIRE) else 0; 
    o.p(0,1,0,'smooth_stone'); o.p(0,2,0,'grindstone[face=floor,facing=south]'); o.p(1,1,0,'smooth_stone_slab[type=bottom,waterlogged=false]'); o.p(-1,1,0,'smooth_stone_slab[type=bottom,waterlogged=false]')
    for h in range(3,17): o.p(0,h,0,'stripped_oak_log[axis=y]')
    for x,z,n in((3,-2,2),(3,-1,1),(2,-3,1)): [o.p(x,q,z,tonel()) for q in range(1,n+1)]
    for x,z in((-1,6),(-2,-3)): o.si(x,6 if x==-2 else 1,z,'hay_block[axis=y]') if x==-2 else 0
    for x,z in((6,2),(6,1),(5,3)): o.p(x,1,z,'hay_block[axis=x]')
    o.p(6,2,1,'hay_block[axis=x]'); o.p(-6,1,2,tonel()); o.p(-6,1,1,tonel()); o.luz(2,3,2); o.luz(-2,8,1); o.cuarto(-3,1,-3,3,4,3,'trabajar'); o.cuarto(-3,6,-3,3,9,3,'guardar'); o.meta.update(es='taller',punto=(1,1,2)); return o
def noria(s=1):
    """el pozo grande: brocal ancho, rueda con cangilones y canaleta que suelta el agua en la acequia"""
    o=Casa(P,s); B=['cobblestone','stone_bricks','mossy_cobblestone','cobblestone']
    for x in range(-4,5):
        for z in range(-4,5):
            if abs(x)+abs(z)<7: o.p(x,0,z,B)
    for y in range(-6,2):
        for x in range(-2,3):
            for z in range(-2,3): o.p(x,y,z,B if max(abs(x),abs(z))==2 and not(y==1 and False) else AGUA if y<1 else AIRE)
    for x in(-2,2): 
        for y in range(2,6): o.p(x,y,0,'stripped_oak_log[axis=y]')
    for x in range(-3,4): o.p(x,4,0,'stripped_spruce_log[axis=x]')
    # rueda parada sobre el agua, en el plano x=0
    for a in range(0,360,15):
        z,y=round(3.4*math.cos(math.radians(a))),4+round(3.4*math.sin(math.radians(a))); 
        if o.g(0,y,z) in(None,AIRE) or y>1: o.p(0,y,z,'spruce_planks' if a%45 else 'barrel[facing=up,open=false]')
    for k in(1,2): [o.p(0,4+a*k,b*k,valla('spruce_fence')) for a,b in((1,0),(-1,0),(0,1),(0,-1))]
    # canaleta de madera hacia el sur
    o.p(1,1,2,AGUA); o.p(1,0,3,AGUA); o.p(1,0,4,AGUA); o.p(1,1,3,None); o.p(0,1,3,losa('spruce')); o.p(2,1,3,losa('spruce'))
    o.p(1,0,2,B); o.p(3,1,-3,'water_cauldron[level=3]'); o.p(-3,1,-3,tonel()); o.p(-3,1,3,valla('oak_fence')); o.p(-3,2,3,farol()); o.p(3,1,3,valla('oak_fence')); o.p(3,2,3,farol())
    o.meta.update(es='agua',frente=(-1,0,5),punto=(-1,1,4)); return o
def plaza(s=1):
    """la campana bajo un techo de cuatro postes, y un roble viejo con bancas"""
    o=Casa(P,s)
    for x in range(-4,5):
        for z in range(-3,4):
            if abs(x)+abs(z)<7: o.p(x,0,z,['stone_bricks','cobblestone','mossy_stone_bricks','andesite'])
    o.f(-1,1,-1,1,1,1,P.base) if False else None
    for x in(-2,2):
        for z in(-2,2): [o.p(x,h,z,'stripped_oak_log[axis=y]') for h in(1,2,3,4)]; o.p(x,1,z,'cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]')
    for x in range(-2,3): o.p(x,4,-2,'stripped_oak_log[axis=x]'); o.p(x,4,2,'stripped_oak_log[axis=x]'); o.p(x,4,0,'stripped_oak_log[axis=x]')
    o.p(0,3,0,'bell[attachment=ceiling,facing=south,powered=false]'); o.cuatroaguas(-2,-2,2,2,5,vuelo=1); [o.p(x,3,z,farol(True)) for x,z in((-1,-2),(1,2))]
    for x,f in((-4,'west'),(4,'east')): [o.p(x,1,z,esc('spruce',f)) for z in(-1,0,1)]
    o.meta.update(es='plaza',frente=(0,0,4),punto=(0,1,2)); return o
def carreta():
    o=O(); [o.p(x,1,z,losa('spruce','top')) for x in(0,1,2) for z in(0,1)]; o.p(0,2,0,'hay_block[axis=x]'); o.p(1,2,0,'hay_block[axis=x]'); o.p(1,2,1,'hay_block[axis=z]'); o.p(2,2,1,tonel()); 
    for x,z in((0,-1),(2,-1),(0,2),(2,2)): o.p(x,0,z,tapa('dark_oak','north' if z<0 else 'south')); 
    o.p(3,1,0,valla('oak_fence')); o.p(4,1,0,valla('oak_fence')); o.p(0,0,0,valla('spruce_fence')); o.p(2,0,1,valla('spruce_fence')); return o
def fardos():
    o=O(); [o.p(x,0,z,'hay_block[axis=x]') for x in(0,1) for z in(0,1)]; o.p(0,1,0,'hay_block[axis=y]'); return o
def poste(m='oak_fence',h=4):
    o=O(); [o.p(0,y,0,valla(m)) for y in range(h)]; o.p(1,h-1,0,valla(m)); o.p(1,h-2,0,farol(True)); return o
def arbol(t='oak',h=5,r=2.6,sem=1):
    o=O(sem); q=random.Random(sem); [o.p(0,y,0,f'{t}_log[axis=y]') for y in range(h)]
    for y in range(h-2,h+3):
        rr=r*(1-abs(y-h+.2)/4.2)+.3
        for x in range(-4,5):
            for z in range(-4,5):
                if math.hypot(x,z)<=rr+q.random()*.45: o.si(x,y,z,hoja(t))
    return o
def tendedero():
    """ropa al sol"""
    o=O(); [o.p(x,y,0,valla('oak_fence')) for x in(0,5) for y in(0,1,2)]; [o.p(x,2,0,'tripwire[attached=false,disarmed=false,east=true,north=false,powered=false,south=false,west=true]') for x in(1,2,3,4)]
    for x,c in((1,'white'),(2,'light_blue'),(4,'yellow')): o.p(x,1,0,f'{c}_wall_banner[facing=south]')
    return o
def piezas():
    from guarda import pieza,gente,bicho
    q=[ele(P,1),larga(P2,3),torreon(P4,5),familia(P4,7),ele(P3,8).espejo(),alta(P4,2),angosta(P3,4),cabana(P2,6),alta(P2,9).espejo(),angosta(P,10).espejo()]
    G=dict(casa=[pieza(T,'casa_'+'abcdefghij'[i],o) for i,o in enumerate(q)])
    H=[MC.huerto(P,1,13,10,('wheat','potatoes')),MC.huerto(P,2,13,10,('carrots','wheat')),MC.huerto(P,3,13,10,('beetroots','potatoes'))]; G['casa_a']=G['casa'][:5]; G['casa_b']=G['casa'][5:]; G['huerto']=[pieza(T,'huerto_'+'abc'[i],o) for i,o in enumerate(H)]
    for n,o in dict(alcaldia=MC.alcaldia(P3.con(muro=['white_terracotta'],poste='stripped_oak_log',viga='stripped_oak_log',tejado='llano'),2),taberna=MC.taberna(P,3),copias=MC.copias(P4,4),bodega=MC.bodega(P2,5),curandera=MC.curandera(P,6),guardia=MC.guardia(P4.con(tejado='llano'),7),corral=MC.corral(P,8,('cow','cow','cow','chicken')),gallinero=MC.corral(P,9,('sheep','sheep','chicken','pig'),10,9),noria=noria(),molino=molino(),plaza=plaza(),descanso=MC.descanso(P,10,'oak')).items(): G[n]=[pieza(T,n+'_a',o)]
    gente(T,'plains'); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat'); return G
def plano(id='llanura_a',sem=1):
    from plano import Plano
    p=Plano(id,T,136,136,sem,tope=9,agua=16); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; c=68
    M={'cobblestone':4,'mossy_cobblestone':2,'stone_bricks':1}
    p.letra('.','libre',planta={'grass':8,'tall_grass[half=lower]':1,'poppy':1,'oxeye_daisy':1,'cornflower':1,'dandelion':1,'fern':1},brota=.2,muro=M)
    p.letra('=','piso',lleno={'dirt_path':7,'coarse_dirt':2,'gravel':1},media={'cobblestone_slab':2,'oak_slab':1},muro=M,baranda='oak_fence'); p.letra('p','piso',lleno={'dirt_path':3,'cobblestone':3,'andesite':1,'gravel':2,'coarse_dirt':1},muro=M)
    p.letra('s','piso',lleno={'grass_block':7,'coarse_dirt':1},planta={'grass':4,'poppy':1,'dandelion':1},brota=.12,muro=M); p.letra('w','piso',lleno='farmland[moisture=7]',planta={'wheat[age=7]':5,'wheat[age=6]':2,'wheat[age=5]':1},brota=1,muro={'dirt':1}); p.letra(',','piso',lleno={'grass_block':5,'coarse_dirt':1},planta={'grass':3,'oxeye_daisy':1},brota=.25,muro=M)
    p.letra('~','agua',bajo={'gravel':1,'clay':1,'dirt':2}); p.letra('#','puente',media='oak_slab',bajo='gravel')
    p.pinta('.',p.blob(c,c,60,3,.06)); pz=p.zona('plaza',p.blob(c,c,11,5,.12),'p',pisa=True); p.pieza('plaza',c,c+2)
    # primero las calles grandes, despues los lotes que caben a su lado
    p.calle([(c+9,c+2),(90,70),(108,68),(133,71)],4); p.calle([(c-9,c),(46,71),(28,70),(3,71)],4); p.calle([(c-3,c-9),(58,52),(61,36),(60,20),(64,3)],4); p.calle([(c+2,c+10),(71,90),(74,108),(72,133)],4)
    no=p.solar('noria',84,86,0,busca=6); q=p.solares[-1]; x0,z0=p.loc(q['x'],q['z'],0,2,0); cx=max(90,x0+4)
    H=p.riego('huerto',cx,(z0+15,z0+32)); ca=p.canal('acequia',[[(x0,z0),(x0+2,z0+2),(cx,z0+5)],[(cx,z0+6),(cx,z0+23)],[(cx,z0+24),(cx,z0+42)],[(cx,z0+43),(cx,z0+45)]])
    p.iguala(ca[0],no); [p.iguala(ca[1],h) for h in H[:2]]; [p.iguala(ca[2],h) for h in H[2:]]
    [p.enlaza(k['x'],k['z'],k['g']) for k in p.solares[-4:]]
    S=lambda de,x,z,g,**k:p.solar(de,x,z,g,busca=26,une=True,**k)
    S('alcaldia',c+4,54,0); S('taberna',84,64,1); S('copias',52,60,3); S('bodega',54,82,3); p.enlaza(q['x'],q['z'],0)
    p.campo(10,92,34,112,'w',orilla='='); p.campo(100,18,124,38,'w',orilla='='); p.campo(12,20,38,40,'w',orilla='='); [p.enlaza(*k) for k in((34,100,3),(100,28,1),(38,30,3))]
    S('molino',90,34,0); S('casa_a',38,64,0); S('casa_b',20,64,0); S('casa_a',38,77,2); S('casa_b',22,77,2); S('casa_a',102,62,0); S('casa_b',119,64,0); S('casa_a',112,76,2); S('casa_b',72,30,1); S('curandera',50,44,3); S('guardia',50,16,3); S('corral',52,106,0); S('gallinero',128,82,2); S('descanso',74,46,0)
    for i in range(3): p.motivo(f'roble{i}',arbol('oak' if i<2 else 'birch',5+i,2.6+i*.3,i))
    p.motivo('carreta',carreta()); p.motivo('fardos',fardos()); p.motivo('poste',poste()); p.motivo('ropa',tendedero())
    p.junto(['poste'],'=p',11,sem); p.reparte(['roble0','roble1','roble2'],26,lejos=8,libre=2,sem=sem); p.reparte(['fardos'],7,lejos=9,libre=1,sem=sem+3); p.reparte(['carreta','ropa','ropa'],6,lejos=10,libre=3,sem=sem+4)
    p.gente=[['aldeano',c+a,c+b] for a,b in((-6,-5),(6,-5),(-7,2),(7,3),(-4,7),(5,7),(0,-8),(8,-1),(-8,-2),(3,-7),(-3,-7),(7,6),(-6,5),(2,8),(-2,8),(6,0))]+[['gente/golem',c+6,c+1],['gente/gato',c-6,c-1],['gente/gato',c+1,c+9]]
    p.ronda(((10,71),(126,70),(62,12),(72,126)),'coarse_dirt')
    return p
def todo():
    r=[plano(),plano('llanura_b',SEM_B)]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
