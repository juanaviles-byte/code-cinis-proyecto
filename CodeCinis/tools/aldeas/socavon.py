"""El socavon: galerias con vigas alrededor de un gran hueco. Vive del mineral; el agua gotea de la roca y se junta en estanques; el ascensor de carga sube hasta afuera."""
from cueva import *
import modelos_comunes as MC
T='socavon'
ROCA=['stone','andesite','stone','tuff','stone','deepslate','stone']; MENAS=['coal_ore','iron_ore','copper_ore','coal_ore','redstone_ore[lit=false]','gold_ore','lapis_ore']
P=Pal(base=['cobblestone','cobbled_deepslate','andesite'],muro=['oak_planks','oak_planks','stripped_oak_wood[axis=x]'],poste='stripped_oak_log',viga='oak_log',piso='oak_planks',techo='cobblestone',techo2='andesite',cumbre='cobblestone',borde='spruce',vidrio='glass_pane',puerta='oak',valla='oak_fence',tapa='spruce',cama='orange',tejado='tendido',flor=['potted_brown_mushroom','potted_fern','potted_dead_bush'],hum=['cobblestone'])
P2=P.con(muro=['spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]'],poste='spruce_log',viga='stripped_spruce_log',techo='cobbled_deepslate',techo2='cobblestone',cumbre='cobbled_deepslate',cama='brown')
P3=P.con(muro=['mud_bricks','packed_mud','mud_bricks'],poste='dark_oak_log',viga='stripped_dark_oak_log',techo='spruce',techo2='dark_oak',cumbre='spruce',borde='dark_oak',cama='yellow')
SU=['stone','andesite','gravel','cobblestone','stone','coarse_dirt']; L=7; W_,D_=92,78
def marco(o,x0,z0,x1,z1,y0,alto,eje='x'):
    """un marco de mina: dos pies derechos, viga y codales"""
    for x,z in((x0,z0),(x1,z1)): [o.p(x,y,z,'stripped_oak_log[axis=y]') for y in range(y0+1,y0+alto)]
    for x in range(min(x0,x1),max(x0,x1)+1):
        for z in range(min(z0,z1),max(z0,z1)+1): o.p(x,y0+alto,z,f'oak_log[axis={eje}]')
    if eje=='x': o.p(x0+1,y0+alto-1,z0,esc('spruce','west','top')); o.p(x1-1,y0+alto-1,z0,esc('spruce','east','top'))
    else: o.p(x0,y0+alto-1,z0+1,esc('spruce','north','top')); o.p(x0,y0+alto-1,z1-1,esc('spruce','south','top'))
def hueco(sem=1):
    o=Cueva(P,sem)
    o.hueco(8,6,84,72,L,10,boveda=5); o.hueco(27,21,65,57,0,28,boveda=10,tosco=1.4)
    o.corta(27,1,21,65,L+6,57)
    # galerias que se van a la mina: oeste, sur y norte
    o.corta(-6,L+1,38,10,L+4,41); o.corta(44,L+1,70,47,L+4,84); o.corta(82,L+1,46,91,L+4,49)
    o.roca(ROCA,2,MENAS,SU)
    [o.repisa(*k,L,SU) for k in((6,5,86,20),(6,58,86,74),(6,21,26,57),(66,21,86,57))]
    # el piso de tablas de la orilla, con baranda y pilares hasta abajo
    for x in range(26,67):
        for z in range(20,59):
            fu=not(28<=x<=64 and 22<=z<=56); 
            if fu and (o.g(x,L+1,z)==AIRE):
                o.p(x,L,z,['oak_planks','oak_planks','spruce_planks']); o.p(x,L-1,z,'oak_log[axis=x]' if z%4==0 else (o.g(x,L-1,z) if o.g(x,L-1,z) not in(None,AIRE) else AIRE))
                if x in(27,65) and 21<=z<=57 or z in(21,57) and 27<=x<=65: o.p(x,L+1,z,valla('oak_fence')); 
    for x,z in [(x,z) for x in(27,40,52,65) for z in(21,57)]+[(x,z) for z in(33,45) for x in(27,65)]:
        [o.p(x,y,z,'stripped_oak_log[axis=y]') for y in range(1,L+6)]; o.p(x,L+6,z,'oak_log[axis=y]'); o.p(x,L+3,z+(1 if z<40 else -1),None) if False else None
        y=L+7
        while o.g(x,y,z)==AIRE: o.p(x,y,z,'stripped_oak_log[axis=y]'); y+=1
        for a,b,f in((1,0,'west'),(-1,0,'east'),(0,1,'north'),(0,-1,'south')): o.si(x+a,L+6,z+b,esc('spruce',f,'top')); 
        o.g(x,L+5,z+(1 if z<40 else -1))==AIRE and (o.p(x,L+4,z+(1 if z<40 else -1),farol(True)),o.p(x,L+5,z+(1 if z<40 else -1),'spruce_planks'))
    # dos escaleras de tabla que bajan al hueco, pegadas al borde
    for x0,s_,z in((30,1,23),(62,-1,55)):
        for i in range(L):
            x=x0+s_*i
            for b in(0,1): 
                zz=z+b*(1 if z<40 else -1); o.p(x,L-i,zz,esc('oak','west' if s_>0 else 'east')); [o.p(x,y,zz,AIRE) for y in range(L-i+1,L+5)]; i<L-1 and o.p(x,L-i-1,zz,esc('oak','east' if s_>0 else 'west','top'))
            zz=z+2*(1 if z<40 else -1); o.p(x,L-i+1,zz,valla('oak_fence')); o.p(x,L-i,zz,'stripped_oak_wood[axis=x]')
        for b in(0,1): zz=z+b*(1 if z<40 else -1); [o.p(x0-s_*a,L,zz,'oak_planks') for a in(1,2)]; [o.p(x0-s_*a,y,zz,AIRE) for a in(1,2,3) for y in range(L+1,L+4)]
        o.p(x0-s_*1,L,z+2*(1 if z<40 else -1),'oak_planks'); o.p(x0-s_,L+1,z+2*(1 if z<40 else -1),valla('oak_fence')); o.p(x0-s_*2,L,z+2*(1 if z<40 else -1),'oak_planks'); o.p(x0-s_*2,L+1,z+2*(1 if z<40 else -1),valla('oak_fence'))
        [o.p(x0-s_*a,L,z-(1 if z<40 else -1),'oak_planks') for a in(1,2)]; [o.p(x0-s_*a,L+1,z-(1 if z<40 else -1),AIRE) for a in(1,2)]; o.p(x0-s_*3,L+1,z,valla('oak_fence')) if o.g(x0-s_*3,L+1,z)==AIRE and False else None
    # el ascensor de carga: castillo de vigas, jaula y contrapeso, hasta el techo
    X,Z=46,39; top=max(y for (x,y,z) in o.h if x==X and z==Z)
    for a in(-3,3):
        for b in(-3,3): [o.p(X+a,y,Z+b,'stripped_oak_log[axis=y]') for y in range(1,top+1)]
    for y in range(6,top,6):
        for a in range(-3,4): 
            for b in(-3,3): o.p(X+a,y,Z+b,'oak_log[axis=x]') if abs(a)<3 else 0; o.p(X+b,y,Z+a,'oak_log[axis=z]') if abs(a)<3 else 0
        for k in range(1,5): o.si(X-3+k,y-k if False else y+k,Z+3,None) if False else 0
    for a in range(-2,3):
        for b in range(-2,3): o.p(X+a,0,Z+b,'smooth_stone' if max(abs(a),abs(b))==2 else 'spruce_planks'); (max(abs(a),abs(b))<2) and o.p(X+a,1,Z+b,losa('spruce')) 
    for a,b in((-1,-1),(1,-1),(-1,1),(1,1)): [o.p(X+a,y,Z+b,cadena()) for y in range(2,top+1)]
    o.p(X-1,2,Z-1,cadena()); o.p(X,2,Z-1,tonel()); o.p(X,2,Z,'raw_iron_block'); o.p(X+1,2,Z,'coal_block') if False else None
    [o.p(X+3,y,Z,cadena()) for y in range(12,top+1)]; o.p(X+3,11,Z,'iron_block'); o.p(X+3,10,Z,'iron_block')
    o.p(X-3,3,Z,farol(True)) if False else None
    for y in(5,11,17,23): y<top and (o.si(X-2,y,Z-3,farol(True)),o.si(X+2,y,Z+3,farol(True)))
    # goteras: hilos de agua por la roca que caen a dos estanques
    for x0,z0,rx,rz in((34,50,5,4),(58,27,5,4)):
        for x in range(x0-7,x0+8):
            for z in range(z0-6,z0+7):
                d=math.hypot((x-x0)/rx,(z-z0)/rz)
                if o.g(x,1,z)!=AIRE and d<1.4: continue
                if d<=1: o.p(x,0,z,AGUA); o.p(x,-1,z,['clay','gravel','stone'])
                elif d<1.4: o.p(x,0,z,['mossy_cobblestone','cobblestone','stone'])
        y=1
        while o.g(x0,y,z0)==AIRE: y+=1
        o.p(x0,y,z0,AGUA); [o.p(x0,k,z0,'water[level=8]') for k in range(1,y)]; [o.p(x0+a,y,z0+b,'mossy_cobblestone') for a,b in((1,0),(-1,0),(0,1),(0,-1))]; o.p(x0,y+1,z0,'mossy_cobblestone')
        [o.p(x0+a,y-1,z0+b,'pointed_dripstone[thickness=tip,vertical_direction=down,waterlogged=false]') for a,b in((2,1),(-2,0),(1,-2)) if o.g(x0+a,y,z0+b) not in(None,AIRE) and o.g(x0+a,y-1,z0+b)==AIRE]
        o.p(x0-6,1,z0,'water_cauldron[level=3]') if o.g(x0-6,1,z0)==AIRE else 0; o.p(x0+6,1,z0,'water_cauldron[level=3]') if o.g(x0+6,1,z0)==AIRE else 0
    # huerto bajo farol: papas y setas, con surco desde el estanque
    for x in range(52,64):
        for z in range(43,53):
            b=x in(52,63) or z in(43,52); 
            if z==47 or z==48 and False: o.p(x,0,z,AGUA if x not in(52,63) else 'cobblestone'); continue
            o.p(x,0,z,'cobblestone' if b else 'farmland[moisture=7]' if z<47 else 'mycelium[snowy=false]')
            if not b: o.p(x,1,z,f'potatoes[age={o.R.randint(3,7)}]' if z<47 else o.R.choice(['brown_mushroom','red_mushroom','brown_mushroom',AIRE]))
    for x in(53,58,62): o.p(x,1,43,valla('oak_fence')); o.p(x,2,43,valla('oak_fence')); o.p(x,3,43,'shroomlight') if False else o.p(x,3,43,farol())
    o.p(57,1,47,valla('oak_fence')); o.p(57,2,47,valla('oak_fence')); o.p(57,3,47,'glowstone' if False else 'shroomlight')
    o.p(53,1,52,'composter[level=4]')
    # plaza de la campana, bancos de mineral, talleres contra la pared norte del hueco
    for x in range(41,52):
        for z in range(46,56): math.hypot(x-46,z-50)<4.8 and o.p(x,0,z,['cobblestone','stone_bricks','andesite'])
    o.p(46,1,50,'stone_bricks'); o.p(46,2,50,CAMPANA); [o.p(x,1,z,esc('oak',f)) for x,z,f in((43,50,'west'),(49,50,'east'),(46,53,'south'))]
    for i,b in enumerate(('blast_furnace[facing=south,lit=true]','furnace[facing=south,lit=false]','stonecutter[facing=south]','smithing_table','grindstone[face=floor,facing=south]','anvil[facing=west]')): o.p(40+i*2,1,23,b) if o.g(40+i*2,1,23)==AIRE else 0
    for x,z,b in((36,30,'raw_iron_block'),(37,30,'raw_iron_block'),(36,31,'coal_block'),(37,31,'raw_copper_block'),(36,29,'coal_block')): o.p(x,1,z,b)
    o.p(36,2,30,'raw_iron_block'); o.p(36,2,31,'coal_block'); o.p(30,1,38,tonel()); o.p(30,1,39,tonel()); o.p(30,2,38,tonel('south'))
    # rieles: del hueco al pie del ascensor, y por la orilla hasta las galerias
    for z in range(26,36): o.p(42,1,z,'rail[shape=north_south,waterlogged=false]') if o.g(42,1,z)==AIRE and lleno(o.g(42,0,z)) else 0
    for x in range(-6,24): o.g(x,L+1,40)==AIRE and lleno(o.g(x,L,40)) and o.p(x,L+1,40,'rail[shape=east_west,waterlogged=false]')
    for z in range(62,85): o.g(45,L+1,z)==AIRE and lleno(o.g(45,L,z)) and o.p(45,L+1,z,'rail[shape=north_south,waterlogged=false]')
    # marcos en las galerias y en la orilla ancha
    for x in(-4,1,6): marco(o,x,38,x,41,L,4,'z'); o.p(x,L+3,39,farol(True)) if False else None
    for z in(74,79,83): marco(o,44,z,47,z,L,4,'x')
    for x in(-2,4): o.p(x,L+4,40,farol(True)) if o.g(x,L+5,40) not in(None,AIRE) else 0
    for z in(72,81): o.p(46,L+4,z,farol(True)) if o.g(46,L+5,z) not in(None,AIRE) else 0
    for x in(14,20,74,80):
        for z in(12,24,54,66):
            y=L+1
            while o.g(x,y+1,z)==AIRE: y+=1
            if y>L+6 and o.g(x,L+1,z)==AIRE: [o.p(x,q,z,cadena()) for q in range(L+6,y+1)]; o.p(x,L+5,z,farol(True))
    for x in(34,46,58):
        for z in(17,61):
            y=L+1
            while o.g(x,y+1,z)==AIRE: y+=1
            if y>L+5: [o.p(x,q,z,cadena()) for q in range(L+5,y+1)]; o.p(x,L+4,z,farol(True))
    from cueva import antorchas; antorchas(o,'socavon')
    return o
def castillete(sem=1):
    """arriba: la caseta de la bajada con la torre del ascensor, su rueda y un monton de escoria"""
    from herreros import puerta
    o=puerta(sem); 
    for k in list(o.v):
        if k[1]>6: o.p(*k,None)
        elif nom(o.v[k]) in('stone_bricks','mossy_stone_bricks') and k[1]>0: o.v[k]='oak_planks' if (k[0]+k[2])%5 else 'stripped_oak_log[axis=y]'
        elif nom(o.v[k])=='raw_iron_block': o.v[k]='coal_block'
    o.dosaguas(-1,-1,10,10,7,'x',P.con(tejado='llano'),frontones=True)
    for x in(2,7):
        for z in(2,7): [o.p(x,y,z,'stripped_oak_log[axis=y]') for y in range(8,19)]
    for y in(12,18): [o.p(x,y,z,'oak_log[axis=x]') for x in range(2,8) for z in(2,7)]; [o.p(x,y,z,'oak_log[axis=z]') for z in range(3,7) for x in(2,7)]
    for a in range(0,360,20): o.p(round(4.5+3*math.cos(math.radians(a))),20+round(3*math.sin(math.radians(a))),4,'spruce_planks')
    [o.p(4,y,4,'iron_block') for y in(20,)]; [o.p(x,20,4,valla('oak_fence')) for x in(2,3,5,6,7)]; [o.p(4,y,4,valla('oak_fence')) for y in(18,19,21,22)]; o.p(5,12,4,None)
    for x,z,h in((12,3,3),(13,4,2),(12,5,2),(13,6,1),(14,4,1),(12,7,1),(13,2,1)): [o.p(x,y,z,['gravel','cobblestone','coal_block','gravel']) for y in range(0,h+1)]
    o.meta.update(frente=(0,0,0),es='guardia',punto=(-3,1,1)); return o
def piezas():
    from guarda import pieza,marca
    from comun import nacen
    q=[cabana(P,1),alta(P2,2),ele(P3,3),torreon(P,4),alta(P3,5).espejo(),cabana(P2,6).espejo()]
    G=dict(casa=[pieza(T,'casa_'+'abcdef'[i],o) for i,o in enumerate(q)])
    for n,o in dict(alcaldia=MC.alcaldia(P2,2,False),taberna=MC.taberna(P,3),copias=MC.copias(P3,4),bodega=MC.bodega(P2,5),curandera=MC.curandera(P,6)).items(): G[n]=[pieza(T,n+'_a',o)]
    M=['cobblestone','stone','andesite','oak_planks']; G['bajada']=[pieza(T,'bajada_a',bajada(P,M),'plaza')]; G['fondo']=[pieza(T,'fondo_a',fondo(P,M,'w'),'plaza')]; G['castillete']=[pieza(T,'castillete_a',castillete())]
    for n,es,b in(('plaza','plaza','cobblestone'),('agua','agua','cobblestone'),('huerto','huerto','cobblestone'),('ascensor','taller','smooth_stone'),('corro','estar','oak_planks'),('ronda','guardia','oak_planks')): G[n]=[marca(T,n+'_a',es,b,(0,1,0))]
    nacen(T,'taiga'); return G
def plano(id='socavon_a',sem=1):
    from plano import Plano
    p=Plano(id,T,W_+32,D_+26,sem,fijo=1,seca=1,agua=40,tope=99,margen=14); p.grupos=piezas(); ox,oz=10,4; M={'cobblestone':3,'andesite':1,'stone_bricks':1}
    p.letra('.','libre',muro=M); p.letra('=','piso',lleno={'gravel':3,'coarse_dirt':2,'cobblestone':1},media='cobblestone_slab',muro=M); p.letra('s','piso',lleno={'gravel':2,'coarse_dirt':2,'cobblestone':1},muro=M)
    b=p.zona('salon',[],'s',quiere=0,pesa=0); an=p.zona('anillo',[],'s',quiere=L,pesa=0); o=hueco(sem)
    for n,x,y,z in o.tajadas(T,'hueco_a'): p.solares.append(dict(de=[n],x=x+ox,z=z+oz,g=0,n=b,dy=y))
    px,pz=94+ox,45+oz; pu=p.zona('puerta',p.rect(px-5,pz-3,px+11,pz+11),'s'); p.pinta('.',p.blob(px+2,pz+4,15,3)); p.calle([(px-5,pz+2),(px-14,pz+1),(px-24,pz-4)],3)
    f=lambda n,x,z,g,dy=0:p.solares.append(dict(de=n if n=='casa' else p.grupos[n],x=x+ox,z=z+oz,g=g,n=b,**({'dy':dy} if dy else {})))
    f('casa',17,19,0,L) if False else f('casa',22,16,0,L); f('alcaldia',46,19,0,L); f('casa',70,17,0,L); f('casa',22,48,3,L) if False else f('casa',20,31,3,L); f('taberna',30,60,2,L); f('copias',58,60,2,L); f('bodega',73,59,2,L); f('casa',72,31,1,L); f('curandera',20,50,3,L)
    f('plaza',46,48,0); f('agua',40,51,0); f('huerto',52,46,0); f('ascensor',46,41,0); f('corro',50,59,0,L); [f('ronda',x,z,0,L) for x,z in((25,40),(67,40),(46,20),(46,59))]
    p.solares.append(dict(de=p.grupos['fondo'],x=px,z=pz,g=0,n=an))
    p.extra.update(hondo=dict(zona=pu,paso=16,techo=34,tope=6,resta=L),pilas=[dict(pieza=p.grupos['bajada'],alto=16,tapa=p.grupos['castillete'][0],x=px,z=pz,n=an,hasta=pu)],ramal=[[-6+ox,L,39+oz,-1,0],[45+ox,L,84+oz,0,1]])
    p.gente=[['aldeano',x+ox,z+oz] for x,z in((42,46),(50,46),(42,54),(50,54),(38,38),(54,38),(46,32),(38,26),(50,28),(36,44),(46,56),(33,34),(56,34))]+[['gente/golem',40+ox,44+oz],['gente/gato',52+ox,40+oz]]
    p.cubre=[(-3,x+ox,z+oz) for x in range(4,90,11) for z in range(4,78,12)]; return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe())
    return r
