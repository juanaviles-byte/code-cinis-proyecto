"""Los herreros: un salon en la roca con la gran fragua al fondo. El agua es deshielo que baja por el muro; comen setas de cueva y lo que compran."""
from cueva import *
import modelos_comunes as MC
T='herreros'
ROCA=['stone','stone','andesite','stone','tuff','andesite','stone']; MENAS=['iron_ore','copper_ore','coal_ore','coal_ore','iron_ore','gold_ore']
P=Pal(base=['polished_deepslate','cobbled_deepslate','polished_deepslate'],muro=['stone_bricks','stone_bricks','stone_bricks','cracked_stone_bricks'],poste='polished_basalt',viga='polished_basalt',piso='spruce_planks',techo='deepslate_tile',techo2='deepslate_brick',cumbre='deepslate_tile',borde='polished_blackstone',vidrio='orange_stained_glass_pane',puerta='dark_oak',valla='iron_bars',tapa='dark_oak',cama='gray',tejado='cuatro',flor=['potted_fern','potted_brown_mushroom','potted_dead_bush'],hum=['bricks'])
P2=P.con(muro=['bricks','bricks','bricks','polished_granite'],techo='waxed_weathered_cut_copper',techo2='waxed_exposed_cut_copper',cumbre='waxed_weathered_cut_copper',borde='waxed_exposed_cut_copper',tejado='tendido',cama='orange')
P3=P.con(muro=['tuff','tuff','andesite'],poste='stripped_dark_oak_log',viga='stripped_dark_oak_log',techo='polished_blackstone_brick',techo2='polished_blackstone',cumbre='polished_blackstone_brick',borde='polished_blackstone',tejado='llano',cama='red')
SUELO=['polished_andesite','polished_andesite','polished_andesite','stone_bricks','cracked_stone_bricks']
W_,D_=96,82
def salon(sem=1):
    o=Cueva(P,sem); L=5
    o.hueco(36,6,60,56,0,19,boveda=8); o.hueco(6,52,90,68,0,13,boveda=5)     # nave y crucero
    o.hueco(8,12,35,50,L,11,boveda=4); o.hueco(61,12,88,50,L,11,boveda=4)       # las dos terrazas
    o.hueco(16,64,80,80,0,10,boveda=3,tosco=1.2)
    o.corta(46,1,78,49,4,86); o.corta(33,L+1,13,38,L+8,53); o.corta(58,L+1,13,63,L+8,53); o.corta(20,1,50,76,7,54)
    o.corta(30,1,18,36,3,24); o.corta(60,1,18,66,3,24); o.corta(30,1,30,36,3,36); o.corta(60,1,30,66,3,36)   # nichos de taller bajo las terrazas
    for x in range(-1,2):
        for z in range(-1,2): o.h.update({(48+x,y,9+z):0 for y in range(18,24)})
    o.roca(ROCA,2,MENAS,SUELO)
    for z in range(9,51):
        for x in list(range(20,36))+list(range(61,77)):
            if o.g(x,L,z)==AIRE and o.g(x,L-1,z)!=AIRE and False: pass
    o.repisa(8,10,33,50,L,SUELO); o.repisa(63,10,90,50,L,SUELO)
    # borde de las terrazas: muro con pilastras y baranda
    for z in range(9,54):
        for x,ax in((36,33),(60,63)):
            for y in range(0,L+1): 
                if o.g(x,y,z) is not None and not(18<=z<=24 and 1<=y<=3) and not(30<=z<=36 and 1<=y<=3): o.p(x,y,z,'polished_deepslate' if z%6==0 or y in(0,L) else ['stone_bricks','stone_bricks','deepslate_bricks'])
            if o.g(x,L+1,z)==AIRE and not 48<=z<=51: o.p(x,L+1,z,muro('polished_blackstone_wall')); z%6==0 and o.p(x,L+2,z,farol())
    # escaleras a las terrazas, anchas, desde el crucero
    for x0 in(28,64):
        for i in range(L):
            for x in range(x0,x0+5):
                for y in range(1,L+3-i+3): o.p(x,y,56-i-0+0,AIRE) if y>i+1 else 0
                z=56-i; [o.p(x,y,z,'stone_bricks') for y in range(0,i+1)]; o.p(x,i+1,z,esc('stone_brick','north')); [o.p(x,y,z,AIRE) for y in range(i+2,i+6)]
        for x in range(x0,x0+5):
            for z in range(46,52): 
                for y in range(L+1,L+5): o.p(x,y,z,AIRE)
                o.p(x,L,z,'polished_andesite'); [o.p(x,y,z,'stone') for y in range(L-3,L)]
        for x in(x0-1,x0+5):
            for i in range(-1,L+1):
                z=56-i
                if 51<=z<=57: [o.p(x,y,z,'polished_deepslate') for y in range(0,max(1,i+2))]; o.g(x,i+2,z) in(None,AIRE) and o.p(x,max(1,i+2),z,muro('polished_blackstone_wall'))
    # columnas de la nave
    for z in(16,26,36,46):
        for x in(40,56):
            y=1
            o.f(x-1,1,z-1,x+1,1,z+1,'polished_deepslate')
            while o.g(x,y,z)==AIRE or y==1: o.f(x,y,z,x,y,z,'polished_deepslate' if y%6==1 else 'polished_basalt[axis=y]'); y+=1
            for a,b,f in((1,0,'west'),(-1,0,'east'),(0,1,'north'),(0,-1,'south')):
                o.si(x+a,y-1,z+b,esc('deepslate_tile',f,'top')); o.p(x+a,5,z+b,None) if False else 0
            o.p(x-1,6,z,'polished_basalt[axis=x]') if o.g(x-1,6,z)==AIRE else 0; o.p(x+1,6,z,'polished_basalt[axis=x]') if o.g(x+1,6,z)==AIRE else 0; o.p(x-1,5,z,farol(True)); o.p(x+1,5,z,farol(True))
    # la gran fragua: boca con lava detras de una reja, campana de ladrillo y tiro
    o.f(40,1,6,56,11,8,'deepslate_bricks'); o.f(42,12,6,54,13,8,'deepslate_tiles'); o.f(44,14,7,52,16,8,'bricks'); o.f(40,0,6,56,0,9,'polished_deepslate')
    for x in range(42,55):
        h=8 if 45<=x<=51 else 6 if 43<=x<=53 else 4; o.f(x,1,7,x,h,10,AIRE); o.f(x,1,6,x,1,7,'lava[level=0]'); o.f(x,2,5,x,h+1,6,'magma_block'); o.p(x,1,8,'polished_blackstone'); o.p(x,2,8,valla('iron_bars')); o.p(x,3,8,valla('iron_bars')) if x in(42,48,54) else 0
        o.p(x,h+1,8,'deepslate_tiles')
    for x in(41,55): o.f(x,1,8,x,12,9,'polished_deepslate'); o.p(x,13,9,'gold_block'); o.p(x,6,10,farol(True)); o.p(x,7,10,'polished_deepslate')
    o.f(47,1,8,49,16,8,None); o.f(47,10,8,49,16,8,'bricks'); o.f(47,2,8,49,3,8,valla('iron_bars')); o.p(47,1,8,'polished_blackstone'); o.p(48,1,8,'polished_blackstone'); o.p(49,1,8,'polished_blackstone'); o.f(47,4,8,49,8,8,AIRE); o.f(47,9,8,49,9,8,'deepslate_tiles')
    o.f(46,17,7,50,24,11,'bricks'); o.f(47,14,7,49,24,10,AIRE); o.f(47,14,11,49,16,11,'bricks')
    # dos regueras de metal que bajan de la fragua a las piletas de colada
    for x in(44,52):
        for z in range(9,26): o.p(x,0,z,'lava[level=0]'); o.p(x,-1,z,'polished_deepslate'); [o.p(x+a,1,z,muro('polished_blackstone_wall')) for a in(-1,1)]
        o.p(x,1,26,muro('polished_blackstone_wall')); 
        for z in(14,15,21,22): [o.p(x+a,1,z,losa('polished_blackstone','top')) if a==0 else o.p(x+a,1,z,losa('polished_blackstone')) for a in(-1,0,1)]; [o.p(x+a,1,z,esc('polished_blackstone_brick','east' if a==-1 else 'west')) for a in(-1,1)]
    # el Fogon armado y los puestos
    for x,f in((42,'west'),(54,'east')): o.p(x,1,12,'anvil[facing=north]'); o.p(x,1,18,'anvil[facing=north]')
    o.p(47,1,13,'smithing_table'); o.p(49,1,13,'blast_furnace[facing=south,lit=true]'); o.p(48,1,13,'anvil[facing=west]'); o.p(48,1,17,'water_cauldron[level=3]'); o.p(47,1,17,'stripped_dark_oak_log[axis=y]')
    for z0 in(18,30):   # nichos: cuatro talleres
        for lado,x0,x1,f in((0,30,34,'east'),(1,62,66,'west')):
            k=(z0==30)*2+lado; o.f(min(x0,x1),0,z0,max(x0,x1)+(2 if not lado else 0),0,z0+6,['deepslate_tiles','polished_deepslate']); xb=x0 if not lado else x1; dx=1 if not lado else -1
            A=[('blast_furnace[facing=%s,lit=true]'%f,'furnace[facing=%s,lit=false]'%f,tonel()),('stonecutter[facing=%s]'%f,'polished_andesite',tonel()),('smithing_table','raw_iron_block','raw_copper_block'),('grindstone[face=floor,facing=%s]'%f,'coal_block',tonel())][k]
            for i,b in enumerate(A): o.p(xb,1,z0+1+i*2,b)
            o.p(xb,2,z0+3,'coal_block' if k==3 else AIRE); o.p(xb+dx*2,3,z0+3,farol(True)); o.p(xb+dx*3,1,z0+5,'anvil[facing=north]') if k in(0,2) else 0
    # el deshielo: cae del techo por el muro oeste, llena la poza y cruza el crucero hasta el huerto
    for y in range(1,12):
        for z in(59,60,61): o.p(4 if False else 5,y,z,AIRE); 
    for z in range(57,64):
        for x in range(4,13):
            if (x-6)**2/30+(z-60)**2/11<=1: o.p(x,0,z,AGUA); o.p(x,-1,z,'clay' if (x+z)%3 else 'gravel'); [o.p(x,y,z,AIRE) for y in(1,2,3)]
    o.f(3,1,58,4,13,62,ROCA); o.f(5,1,59,5,12,61,AIRE); [o.p(5,12,z,AGUA) for z in(59,60,61)]; [o.p(5,y,z,'water[level=8]') for y in range(1,12) for z in(59,60,61)]; [o.p(4,y,z,ROCA) for y in range(0,14) for z in range(57,64)]; [o.p(5,13,z,'packed_ice') for z in(59,60,61)]; [o.p(5,y,z,ROCA) for y in range(1,14) for z in(58,62)]
    for x in range(12,84): o.p(x,0,60,AGUA); o.p(x,-1,60,'gravel'); [o.p(x,0,z,'polished_deepslate') for z in(59,61)]
    for x in range(20,80,8 if False else 7): [o.p(x+a,1,60,losa('polished_blackstone_brick')) for a in(0,1,2)]
    for x in range(44,53): o.p(x,1,60,losa('polished_blackstone_brick'))
    for x,z in((14,58),(14,62)): o.p(x,1,z,'water_cauldron[level=3]')
    # el huerto de setas, al otro extremo, con el agua que llega
    for x in range(76,90):
        for z in range(55,66):
            if o.g(x,1,z)==AIRE and o.g(x,0,z) not in(None,AIRE) and z not in(59,60,61): o.p(x,0,z,'mycelium[snowy=false]' if (x+z)%5 else 'podzol[snowy=false]'); x>77 and o.R.random()<.6 and x%4 and o.p(x,1,z,o.R.choice(['brown_mushroom','red_mushroom','brown_mushroom']))
    for x,z,h,c in((86,57,6,'brown'),(87,64,5,'red'),(80,56,4,'red')):
        [o.p(x,y,z,'mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]') for y in range(1,h)]
        for a in range(-2,3):
            for b in range(-2,3):
                if abs(a)+abs(b)<4: o.si(x+a,h,z+b,f'{c}_mushroom_block[down=false,east=true,north=true,south=true,up=true,west=true]')
    # plaza: la campana y un yunque grande de piedra
    for x in range(43,54):
        for z in range(35,46):
            d=math.hypot(x-48,z-40)
            if d<5.4 and o.g(x,1,z)==AIRE: o.p(x,0,z,'polished_deepslate' if 4.2<d or int(d)%2 else 'smooth_stone')
    o.f(47,1,39,49,1,41,'polished_deepslate'); o.f(46,2,40,50,2,40,'iron_block') if False else o.f(47,2,40,49,2,40,'polished_blackstone'); o.f(46,3,40,51,3,40,'polished_deepslate'); o.p(45,3,40,esc('deepslate_tile','east','top')); o.p(48,1,42,'polished_deepslate'); o.p(48,2,42,CAMPANA)
    for x,z in((44,37),(52,37),(44,43),(52,43)): o.p(x,1,z,muro('polished_blackstone_wall')); o.p(x,2,z,farol())
    # faroles del crucero, vigas y cadenas
    for x in(20,32,64,76):
        y=1
        while o.g(x,y+1,57)==AIRE: y+=1
        if y>7: [o.p(x,q,57,cadena()) for q in range(7,y+1)]; o.p(x,6,57,farol(True))
    for x,z in((18,14),(18,30),(18,46),(32,14),(32,30),(76,14),(76,30),(76,46),(64,14),(64,30)):
        y=L+1
        while o.g(x,y+1,z)==AIRE: y+=1
        if y>L+7 and o.g(x,L+1,z)==AIRE: [o.p(x,q,z,cadena()) for q in range(L+7,y+1)]; o.p(x,L+6,z,farol(True))
    # rieles con mineral entre las dos canteras del crucero
    for x in range(12,84): 
        if o.g(x,1,55)==AIRE and lleno(o.g(x,0,55)) and not(27<=x<=33 or 63<=x<=69): o.p(x,1,55,'rail[shape=east_west,waterlogged=false]')
    for x in(24,72): o.vive(x,1.1,55,'chest_minecart') if False else 0
    from cueva import antorchas; antorchas(o,'herreros')
    return o
def puerta(sem=1):
    """lo que se ve afuera: una casa de piedra sobre la bajada, con yunque al frente y dos fogones. Se entra por el oeste"""
    o=Casa(P,sem); M=['stone_bricks','stone_bricks','cobblestone','mossy_stone_bricks']
    o.f(-1,-3,-1,10,0,10,M); o.f(1,-3,1,8,0,8,AIRE)
    for x in range(-1,11):
        for z in range(-1,11):
            for y in range(1,7):
                b=x in(-1,0,9,10) or z in(-1,0,9,10); o.p(x,y,z,M if b else AIRE)
    b=bajada(P,M); 
    for (x,y,z),q in b.v.items():
        if y==0 and 1<=x<=8 and 1<=z<=8: o.p(x,0,z,q)
        if y>=13 and 1<=x<=8 and 1<=z<=8: o.p(x,y-16,z,q)
    for z in range(3,9): 
        for x in range(1,3): o.p(x,0,z,AIRE) if z>2 and z<7 else 0
    o.f(1,0,1,2,0,2,P.piso); o.p(3,0,1,esc(P.techo,'west')); o.p(3,0,2,esc(P.techo,'west'))
    for z in range(3,7): o.p(3,1,z,valla('iron_bars')) if o.g(3,0,z) and 'bars' in o.g(3,0,z) else 0
    [o.p(x,1,3,valla('iron_bars')) for x in(3,4,5,6)]
    # vano de entrada, contrafuertes y techo
    o.f(-1,1,1,0,3,2,AIRE); o.f(-3,0,-1,-2,0,4,'polished_andesite'); 
    for z in(0,3): o.f(-2,1,z,-1,4,z,'polished_deepslate'); o.p(-3,3,z,None); o.p(-2,5,z,farol(False))
    o.f(-2,4,1,-1,4,2,'polished_deepslate'); o.p(-2,3,1,farol(True)); 
    for x,z in((-1,-1),(10,-1),(-1,10),(10,10)): o.f(x,0,z,x,8,z,'polished_basalt[axis=y]')
    for z in(5,7): 
        for y in(3,4): o.p(-1,y,z,valla('iron_bars')); o.p(0,y,z,valla('iron_bars'))
    o.cuatroaguas(-1,-1,10,10,7,vuelo=1,hasta=4); o.f(3,11,3,6,12,6,'deepslate_tiles'); o.f(4,12,4,5,12,5,'polished_deepslate')
    o.f(3,13,4,6,13,5,'polished_blackstone'); o.f(4,14,4,5,14,5,'polished_deepslate'); o.f(2,15,4,7,15,5,'polished_blackstone'); o.p(1,15,4,esc('polished_blackstone_brick','east','top')); o.p(1,15,5,esc('polished_blackstone_brick','east','top'))
    o.p(4,6,4,'polished_deepslate'); o.p(5,5,5,farol(True)); o.p(5,6,5,'polished_deepslate'); [o.p(x,6,z,o.g(x,6,z) if o.g(x,6,z)!=AIRE else 'deepslate_tiles') for x in range(1,9) for z in range(1,9)]
    for z in(-3,6): o.p(-4,0,z,'polished_deepslate'); o.p(-4,1,z,fogata())
    o.p(-3,1,5,'raw_iron_block'); o.p(-3,1,6,'coal_block'); o.p(-2,1,5,tonel()); o.meta.update(frente=(0,0,0),es='guardia',punto=(-3,1,1)); return o
def remate_tiro():
    """la chimenea asoma arriba: se ve el humo desde lejos"""
    o=O(4); o.f(-2,0,-2,2,5,2,['bricks','bricks','cobblestone']); o.f(-1,0,-1,1,5,1,AIRE); o.f(-2,6,-2,2,6,2,'deepslate_tiles'); o.f(-1,5,-1,1,5,1,'netherrack' if False else 'bricks'); o.f(-1,6,-1,1,6,1,fogata(True)); o.meta['frente']=(0,0,0); return o
def piezas():
    from guarda import pieza,gente,bicho
    G=dict(casa=[pieza(T,'casa_a',ele(P,1)),pieza(T,'casa_b',alta(P2,2)),pieza(T,'casa_c',torreon(P3,3)),pieza(T,'casa_d',cabana(P2,4)),pieza(T,'casa_e',alta(P,5).espejo())])
    for n,o in dict(alcaldia=MC.alcaldia(P.con(tejado='llano'),2),taberna=MC.taberna(P2,3),copias=MC.copias(P3.con(tejado='tendido'),4),bodega=MC.bodega(P.con(tejado='tendido'),5),curandera=MC.curandera(P3.con(tejado='tendido'),6)).items(): G[n]=[pieza(T,n+'_a',o)]
    M=['stone_bricks','stone','cobblestone','stone_bricks']; G['bajada']=[pieza(T,'bajada_a',bajada(P,M),'plaza')]; G['fondo']=[pieza(T,'fondo_a',fondo(P,M),'plaza')]; G['puerta']=[pieza(T,'puerta_a',puerta())]; G['tiro']=[pieza(T,'tiro_a',tiro(['bricks','stone','stone']),'plaza')]; G['humo']=[pieza(T,'humo_a',remate_tiro(),'plaza')]
    from guarda import marca
    G.update(fragua=[marca(T,'fragua_a','taller','polished_deepslate')],agua=[marca(T,'agua_a','agua','polished_deepslate',(0,1,0))],huerto=[marca(T,'huerto_a','huerto','polished_deepslate',(0,1,0))],plaza=[marca(T,'plaza_a','plaza','polished_deepslate',(0,1,2))],corro=[marca(T,'corro_a','estar','polished_deepslate')],ronda=[marca(T,'ronda_a','guardia','polished_andesite',(0,1,0))])
    gente(T,'snow'); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat'); return G
def plano(id='herreros_a',sem=1):
    from plano import Plano
    p=Plano(id,T,W_+12,D_+30,sem,fijo=1,seca=1,agua=20,tope=99,margen=14); p.grupos=piezas(); ox,oz=4,2
    M={'cobblestone':2,'stone_bricks':2,'mossy_cobblestone':1}
    p.letra('.','libre',muro=M); p.letra('=','piso',lleno={'gravel':2,'dirt_path':3,'cobblestone':1},media='cobblestone_slab',muro=M); p.letra('s','piso',lleno={'stone_bricks':2,'cobblestone':2,'gravel':1},muro=M)
    b=p.zona('salon',[],'s',quiere=0,pesa=0); o=salon(sem); tr=o.tajadas(T,'salon_a')
    for n,x,y,z in tr: p.solares.append(dict(de=[n],x=x+ox,z=z+oz,g=0,n=b,dy=y))
    px,pz=46+ox,89+oz; pu=p.zona('puerta',p.rect(px-5,pz-3,px+11,pz+11),'s',suelta=False); p.pinta('.',p.blob(px+2,pz+4,17,3))
    p.calle([(px-5,pz+2),(px-14,pz+1),(px-24,pz-4)],3)
    f=lambda n,x,z,g,dy=0:p.solares.append(dict(de=p.grupos[n] if n!='casa' else 'casa',x=x+ox,z=z+oz,g=g,n=b,**({'dy':dy} if dy else {})))
    f('casa',26,17,3,5); f('casa',26,32,3,5); f('casa',26,47,3,5); f('casa',70,17,1,5); f('casa',70,46,1,5); f('alcaldia',69,32,1,5) 
    f('taberna',24,66,2); f('curandera',44,66,2); f('copias',42,68,2) if False else None; f('bodega',64,67,2); f('copias',76,67,2); f('curandera',12,67,2) if False else None
    f('fragua',48,11,0); f('agua',14,61,0); f('huerto',79,61,0); f('plaza',48,43,0); f('corro',36,58,0); [f('ronda',*k) for k in((48,54,0),(16,57,0),(82,57,0),(40,32,0))]; [f('ronda',x,48,0,5) for x in(20,76)]
    p.solares.append(dict(de=p.grupos['fondo'],x=px,z=pz,g=0,n=b))
    p.extra.update(hondo=dict(zona=pu,paso=16,techo=26,tope=4),pilas=[dict(pieza=p.grupos['bajada'],alto=16,tapa=p.grupos['puerta'][0],x=px,z=pz,n=b,hasta=pu),dict(pieza=p.grupos['tiro'],alto=4,tapa=p.grupos['humo'][0],x=48+ox,z=9+oz,n=b)])
    p.gente=[['aldeano',x+ox,z+oz] for x,z in((46,34),(50,34),(48,46),(44,48),(52,48),(24,57),(72,57),(46,28),(50,28),(48,20),(60,57),(36,57),(20,63))]+[['gente/golem',48+ox,48+oz],['gente/gato',40+ox,57+oz]]
    cu=[(-3,x+ox,z+oz) for x in range(4,93,11) for z in range(8,80,12)]; p.cubre=cu; return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe(mar=()),'sin calle:',p.sueltos())
    return r
