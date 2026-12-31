"""La nieve: todo pegado a la sala del fuego. Se llega por pasillos techados; el hielo se derrite junto a la brasa y esa agua riega el invernadero."""
from comun import *
T='nieve'; SEM_B=3
P=Pal(base=['cobblestone','andesite','polished_diorite','cobblestone'],muro=['spruce_planks'],poste='stripped_spruce_log',viga='spruce_log',piso='spruce_planks',techo='polished_diorite',techo2='diorite',borde='spruce',cumbre='polished_diorite',puerta='spruce',valla='spruce_fence',tapa='spruce',cama='light_blue',tejado='empinado',flor=['potted_spruce_sapling','potted_fern'],hum=['cobblestone','andesite'],vidrio='light_blue_stained_glass_pane')
P2=P.con(muro=['white_wool','white_terracotta','white_terracotta'],poste='spruce_log',techo='spruce',techo2='polished_diorite',cumbre='polished_diorite',cama='white')
P3=P.con(muro=['stone_bricks','stone_bricks','cracked_stone_bricks'],poste='spruce_log',techo='dark_oak',techo2='polished_diorite',cumbre='diorite',borde='spruce',cama='blue')
def sala(s=1):
    """la sala del fuego: ocho lados, brasero hondo al medio y un tiro abierto por donde sale el humo"""
    o=Casa(P,s); R=9.6; H=6
    dent=lambda x,z,r:max(abs(x),abs(z))<=r and abs(x)+abs(z)<=r*1.42
    for x in range(-11,12):
        for z in range(-11,12):
            if not dent(x,z,10): continue
            bo=not all(dent(x+a,z+b,10) for a,b in((1,0),(-1,0),(0,1),(0,-1))); d=math.hypot(x,z)
            o.p(x,0,z,'cobblestone' if bo else 'polished_andesite' if d<4.6 else ['spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]'])
            for y in range(1,H+1): o.p(x,y,z,(P.base if y==1 else 'spruce_log[axis=y]' if (abs(x)==10 and abs(z)==4) or (abs(z)==10 and abs(x)==4) or (abs(x)==7 and abs(z)==7) else 'spruce_planks' if y<H else 'stripped_spruce_wood[axis=y]') if bo else AIRE)
    # techo en gradas de nieve y madera, con boca al medio
    for i in range(9):
        r=11.4-i*1.1
        for x in range(-12,13):
            for z in range(-12,13):
                if dent(x,z,r) and not dent(x,z,r-1.6): o.p(x,H+1+i,z,['polished_diorite','diorite','snow_block','polished_diorite'] if i%3 else 'spruce_planks')
                elif dent(x,z,r-1.6) and i<8 and o.g(x,H+1+i,z) is None: o.p(x,H+1+i,z,AIRE)
    for x in range(-2,3):
        for z in range(-2,3): 
            if max(abs(x),abs(z))==2: [o.p(x,y,z,'cobblestone') for y in(H+9,H+10)]
            else: [o.p(x,y,z,AIRE) for y in range(H+7,H+11)]
    # brasero
    for x in range(-3,4):
        for z in range(-3,4):
            d=math.hypot(x,z)
            if d<3.3: o.p(x,0,z,'cobblestone' if d>2.3 else 'netherrack' if False else 'stone_bricks'); d<2.3 and o.p(x,1,z,fogata(d<1)); 2.3<=d and o.p(x,1,z,losa('cobblestone'))
    for x,z in((-6,-6),(6,-6),(-6,6),(6,6)): [o.p(x,y,z,'stripped_spruce_log[axis=y]') for y in range(1,H+5)]; o.p(x,3,z-1 if z>0 else z+1,None)
    for a in range(0,360,45):
        x,z=round(5.6*math.cos(math.radians(a))),round(5.6*math.sin(math.radians(a))); f='east' if x>3 else 'west' if x<-3 else 'south' if z>0 else 'north'; (a%90) or [o.si(x+(b if x==0 else 0),1,z+(b if z==0 else 0),esc('spruce',f)) for b in(-1,0,1)]
    # cuatro puertas
    for f,x,z in(('south',0,10),('north',0,-10),('east',10,0),('west',-10,0)): 
        o.puerta(x,1,z,'spruce',OPU[f]); 
    for x,z in((-3,10),(3,10),(-3,-10),(3,-10),(10,-3),(10,3),(-10,-3),(-10,3)): [o.p(x,y,z,valla(P.vidrio)) for y in(2,3)]
    o.p(7,1,-3,'smoker[facing=west,lit=true]'); o.p(7,1,-4,tonel()); o.p(-7,1,-3,'water_cauldron[level=3]'); o.p(7,1,3,tonel()); 
    o.p(0,5,-8,'bell[attachment=ceiling,facing=south,powered=false]'); o.p(0,6,-8,'spruce_log[axis=x]'); o.p(0,1,-8,None) if False else None
    [o.luz(x,4,z) for x,z in((-6,0),(6,0))]; o.meta.update(es='plaza',frente=(0,0,11),punto=(0,1,5)); o.cuarto(-6,1,-6,6,5,6,'cocinar'); return o
def pasillo(L=7):
    """un tramo de pasillo techado, de norte a sur"""
    o=Casa(P,L)
    for z in range(L):
        for x in range(-2,3):
            o.p(x,0,z,P.piso if abs(x)<2 else 'cobblestone')
            for y in(1,2,3): o.p(x,y,z,AIRE if abs(x)<2 else ('spruce_log[axis=y]' if z%3==0 else ('spruce_planks' if y!=2 or z%3!=1 else valla(P.vidrio))))
        o.p(-2,4,z,esc('polished_diorite','east')); o.p(2,4,z,esc('polished_diorite','west')); o.p(-1,4,z,AIRE); o.p(1,4,z,AIRE); o.p(0,4,z,AIRE); o.p(-1,5,z,esc('polished_diorite','east')); o.p(1,5,z,esc('polished_diorite','west')); o.p(0,5,z,'spruce_planks'); o.p(0,6,z,losa('polished_diorite')); 
        o.p(-1,4,z,esc('spruce','west','top')); o.p(1,4,z,esc('spruce','east','top')); z%6==3 and o.p(0,4,z,farol(True))
    o.meta.update(es='plaza',frente=(0,0,0)); return o
def derretidero(s=1):
    """bloques de hielo apilados al lado de la brasa: gotean a una pila, y de la pila sale el agua"""
    o=Casa(P3,s); o.f(0,0,0,8,0,6,['cobblestone','andesite','stone_bricks'])
    for x,z in((0,0),(8,0),(0,6),(8,6)): [o.p(x,y,z,'spruce_log[axis=y]') for y in(1,2,3,4)]
    o.cuatroaguas(0,0,8,6,5); o.f(1,1,0,7,3,0,'spruce_planks'); o.p(4,5,3,AIRE)
    for x in(1,2,3): 
        for y in(1,2,3): (x+y<6) and [o.p(x,y,z,'packed_ice' if (x+y)%2 else 'blue_ice') for z in(1,2)]
    for x in(5,6,7): o.p(x,1,1,fogata()); o.p(x,1,2,'cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]') if x!=6 else 0
    o.f(1,0,3,6,0,5,AGUA); o.f(1,-1,3,6,-1,5,'stone_bricks'); o.f(1,-2,3,6,-2,5,'stone'); [o.p(x,1,3,None) for x in range(1,7)]
    for z in(6,): o.p(3,0,z,AGUA)
    o.p(7,1,5,'water_cauldron[level=3]'); o.p(7,1,4,tonel()); o.p(4,4,3,farol(True)); o.p(4,5,3,'spruce_planks'); o.meta.update(es='agua',frente=(6,0,7),punto=(7,1,6) if False else (7,1,3)); return o
def invernadero(s=1):
    """papas y zanahorias bajo vidrio, con brasas que lo mantienen tibio"""
    o=Casa(P,s); w,d=14,9; q=random.Random(s)
    for x in range(w+1):
        for z in range(d+1):
            b=x in(0,w) or z in(0,d)
            if b: o.p(x,0,z,'cobblestone'); o.p(x,1,z,'cobblestone'); [o.p(x,y,z,'stripped_spruce_log[axis=y]' if x%7==0 and (z in(0,d)) or x in(0,w) and z in(0,d) else 'glass') for y in(2,3)]
            elif x in(3,11): o.p(x,0,z,AGUA)
            elif x==7: o.p(x,0,z,'gravel')
            else: o.p(x,0,z,'farmland[moisture=7]'); o.p(x,1,z,f'{"potatoes" if x<7 else "carrots"}[age={q.randint(3,7)}]')
            if not b: [o.p(x,y,z,AIRE) for y in(2,3)]; x in(3,7,11) and o.p(x,1,z,AIRE)
    for i in range(5):
        for x in range(w+1):
            for z in((i,d-i)): o.p(x,4+i,z,'stripped_spruce_wood[axis=z]' if x%7==0 else 'glass')
            [o.p(x,4+i,z,('glass' if x in(0,w) else AIRE)) for z in range(i+1,d-i)]
    for x in(3,11): o.p(x,0,-1,AGUA); o.p(x,0,0,AGUA); o.p(x,1,0,'cobblestone')
    o.puerta(7,1,d,'spruce'); o.p(7,3,d,'stripped_spruce_log[axis=x]'); o.p(7,1,1,fogata()); o.p(7,0,1,'cobblestone'); [o.luz(x,5,4) for x in(4,10)]; o.p(8,1,8,'composter[level=4]'); o.p(8,0,8,'coarse_dirt'); o.meta.update(es='huerto',frente=(7,0,d+1),punto=(7,1,5)); return o
def pesca(s=1):
    """caseta sobre el hielo, con el hoyo adentro y la pesca colgada"""
    o=Casa(P2,s)
    for x in range(-7,8):
        for z in range(-7,6):
            d=math.hypot(x/7,(z+1)/6)
            if d<1.02: o.p(x,0,z,'packed_ice' if d<.55 else 'ice' if d<.88 else 'snow_block'); [o.p(x,-k,z,AGUA) for k in(1,2,3) if d<.95-k*.12]; 
            if d<1.02: o.p(x,-4,z,'gravel') if d<.6 else o.p(x,-1 if d>.83 else -2 if d>.71 else -3,z,'gravel')
    for x in(-2,-1,0,1,2):
        for z in(-3,-2,-1,0,1):
            b=abs(x)==2 or z in(-3,1); o.p(x,0,z,'spruce_planks'); [o.p(x,y,z,(('spruce_log[axis=y]' if abs(x)==2 and z in(-3,1) else 'spruce_planks')) if b else AIRE) for y in(1,2,3)]
    o.p(0,0,-1,AGUA); o.p(1,0,-1,AGUA); o.p(0,-1,-1,AGUA); o.p(1,-1,-1,AGUA); o.puerta(0,1,1,'spruce'); o.dosaguas(-2,-3,2,1,4,'z',P.con(tejado='llano')); o.p(-1,1,-2,tonel()); o.p(-2,2,-1,valla(P.vidrio)); o.p(2,2,-1,valla(P.vidrio)); o.p(-1,3,-1,farol(True)) if o.g(-1,4,-1) not in(None,AIRE) else o.luz(-1,3,-1)
    for x in(-5,5): [o.p(x,y,3,valla('spruce_fence')) for y in(1,2)]; 
    for z in range(2,6): o.p(0,0,z,'spruce_planks') ; o.p(1,0,z,'spruce_planks'); o.p(-1,0,z,'spruce_planks')
    o.p(4,1,-3,tonel()); o.p(4,0,-3,'packed_ice'); o.p(-5,2,3,farol()); o.meta.update(es='comida',frente=(0,0,6),punto=(1,1,0)); return o
def curtiembre(s=1):
    """pieles estiradas y lana: lo que abriga"""
    o=MC.bodega(P3,s)
    for k in list(o.v):
        if nom(o.v[k]) in('hay_block','composter'): o.p(*k,AIRE if 0<k[0]<10 and 0<k[2]<7 else None)
    o.p(4,1,1,'water_cauldron[level=3]'); o.p(6,1,1,'loom[facing=south]'); [o.p(x,1,9,valla('spruce_fence')) for x in(0,3,7,10)]; [o.p(x,2,9,valla('spruce_fence')) for x in(0,3,7,10)]
    for a in(0,7): [o.p(a+i,2,9,('white','brown','light_gray')[i-1]+'_wool') for i in(1,2)]
    o.meta.update(es='taller',punto=(5,1,3)); return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),larga(P3,2),torreon(P2,3),familia(P2,4),cabana(P3,5),alta(P,6),angosta(P2,7),cabana(P,8).espejo(),alta(P3,9).espejo()]
    L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=MC.alcaldia(P2,2),taberna=MC.taberna(P3,3),copias=MC.copias(P,4),bodega=MC.bodega(P2,5),curandera=MC.curandera(P3,6),guardia=MC.guardia(P.con(tejado='llano',techo='spruce',cumbre='spruce'),7,9),corral=MC.corral(P,8,('sheep','sheep','goat','rabbit'),10,8,'snow_block'),sala=sala(),derretidero=derretidero(),invernadero=invernadero(),pesca=pesca(),curtiembre=curtiembre(),descanso=MC.descanso(P,3,'spruce')).items(): G[n]=[pieza(T,n+'_a',o)]
    for L_ in(6,9): G[f'pasillo{L_}']=[pieza(T,f'pasillo_{L_}',pasillo(L_),'plaza')]
    nacen(T,'snow'); return G
def plano(id='nieve_a',sem=1):
    from plano import Plano
    W,D=118,118; p=Plano(id,T,W,D,sem,tope=10,agua=14); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; M={'cobblestone':3,'andesite':2,'stone_bricks':1}; c=59
    letras(p,M,{'gravel':3,'coarse_dirt':2,'cobblestone':1},{'cobblestone_slab':2,'spruce_slab':1},{'snow_block':5,'packed_ice':0,'gravel':3,'coarse_dirt':1},{'snow_block':6,'coarse_dirt':1},{'fern':2,'grass':2},.1,'spruce_fence',fondo={'gravel':2,'stone':1})
    p.pinta('.',p.blob(c,c,51,3,.05))
    # un solo piso para todo lo que va unido por pasillos
    pz=p.zona('plaza',[(x,z) for x,z in p.rect(c-20,c-20,c+20,c+20) if abs(x-c)+abs(z-c)<34],'p',pisa=True); p.pieza('sala',c,c+11)
    for x,z,g in((c,c+12,0),(c,c-12,2),(c+12,c,3),(c-12,c,1)): p.pieza('pasillo9',x,z,g)
    p.calle([(c,c+21),(c+1,c+36),(c-2,115)],3); p.calle([(c,c-21),(c-2,c-36),(c+3,3)],3); p.calle([(c+21,c),(c+36,c+2),(115,c-2)],3); p.calle([(c-21,c),(c-36,c-2),(3,c+3)],3)
    de=p.solar('derretidero',c+12,c+26,0,busca=8,une=True); q=p.solares[-1]; x0,z0=p.loc(q['x'],q['z'],0,-3,0); xc=x0; ca=p.canal('acequia',[[(x0,z0),(x0,z0+3)],[(x0,z0+4),(x0,z0+20)],[(x0,z0+21),(x0,z0+24)]]); p.iguala(ca[0],de); 
    iv=p.solar('invernadero',xc+12,z0+12,3,atras=0); p.iguala(ca[1],iv); q=p.solares[-1]; p.enlaza(q['x'],q['z'],3)
    S=casero(p,30); S('alcaldia',c+24,c-6,0); S('taberna',c-24,c+8,2); S('copias',c-14,c-24,1); S('curtiembre',c+12,c-26,3); S('bodega',c-26,c-6,0); S('curandera',c-6,c+30,1); S('pesca',28,96,0); S('guardia',c+5,14,3); S('corral',96,c+10,2)
    S('descanso',c+14,c-34,0); S('anchas',84,40,3) if False else S('anchas',c+30,c-28,1); S('chicas',26,40,3); S('chicas',c-8,c+42,1); S('chicas',20,c+8,2); S('anchas',40,26,3); S('chicas',100,c-8,0); S('chicas',18,c-6,0); S('chicas',c+8,28,3)
    from taiga import conifera,pila
    [p.motivo(f'pino{i}',conifera(8+2*i,2.5+.2*i,i+4)) for i in range(3)]; p.motivo('pila',pila()); p.motivo('poste',poste('spruce_fence',4)); q=O(); [q.p(x,0,z,'snow_block') for x,z in((0,0),(1,0),(0,1))]; q.p(0,1,0,'snow_block'); p.motivo('monton',q)
    p.junto(['poste'],'=p',10,sem); p.reparte(['pino0','pino1','pino2'],26,lejos=8,libre=2,sem=sem); p.reparte(['pila','pila','monton'],13,lejos=8,libre=2,sem=7)
    p.gente=[['aldeano',c+a,c+b] for a,b in((-5,3),(5,3),(-5,-3),(5,-3),(-3,6),(3,6),(-3,-6),(3,-6),(0,7),(-7,2),(7,2),(-15,-9),(15,9),(15,-9),(-15,9))]+[['gente/golem',c-14,c+12],['gente/gato',c+4,c+5],['gente/gato',c-4,c+5]]; p.ronda(((8,60),(110,58),(60,8),(57,110)),'gravel'); return p
def todo():
    r=[plano(),plano('nieve_b',SEM_B)]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
