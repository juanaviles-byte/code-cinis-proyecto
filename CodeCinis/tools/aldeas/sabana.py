"""La sabana: un circulo de casas alrededor del corral grande. El agua es la lluvia de los techos, que baja por canales al aljibe."""
from comun import *
T='sabana'; SEM_B=3
P=Pal(base=['mud_bricks','packed_mud','mud_bricks'],muro=['orange_terracotta','orange_terracotta','terracotta'],poste='acacia_log',viga='stripped_acacia_log',piso='acacia_planks',techo='acacia',techo2='acacia',borde='dark_oak',cumbre='acacia',vidrio='glass_pane',puerta='acacia',valla='acacia_fence',tapa='acacia',cama='orange',tejado='tendido',flor=['potted_acacia_sapling','potted_dead_bush','potted_dandelion'],hum=['mud_bricks'])
P2=P.con(muro=['packed_mud','packed_mud','mud_bricks'],techo='mud_brick',techo2='mud_brick',cumbre='mud_brick',borde='acacia',cama='yellow')
P3=P.con(muro=['red_terracotta','red_terracotta','terracotta'],poste='stripped_dark_oak_log',viga='stripped_dark_oak_log',techo='dark_oak',techo2='acacia',cumbre='dark_oak',borde='acacia',cama='red')
P4=P.con(muro=['yellow_terracotta','yellow_terracotta','white_terracotta'],cama='brown')
def aljibe(s=1):
    """la casa del agua: techo ancho que junta la lluvia y la baja por las cuatro esquinas a una cisterna abierta"""
    o=Casa(P,s); a=6
    for x in range(-a,a+1):
        for z in range(-a,a+1):
            d=max(abs(x),abs(z)); o.p(x,0,z,['mud_bricks','packed_mud'])
            if d<=4: o.p(x,1,z,'mud_bricks' if d==4 else AIRE); 
            if d<=3: o.p(x,0,z,AGUA); [o.p(x,-k,z,AGUA) for k in(1,2,3)]; o.p(x,-4,z,'mud_bricks')
            elif d==4: [o.p(x,-k,z,'mud_bricks') for k in range(0,5)]
    for x in(-5,5):
        for z in(-5,5): [o.p(x,y,z,'acacia_log[axis=y]') for y in range(1,7)]
        [o.p(x,y,0,'acacia_log[axis=y]') for y in range(1,7)]
    for z in(-5,5): [o.p(0,y,z,'acacia_log[axis=y]') for y in range(1,7)] if z<0 else 0
    # techo hundido al centro: la lluvia cae para adentro
    for x in range(-7,8):
        for z in range(-7,8):
            d=max(abs(x),abs(z)); 
            if d<2: continue
            y=6+d//2-1; o.p(x,y,z,losa('acacia','bottom' if d%2==0 else 'top') if d<7 else losa('dark_oak','bottom'))
    for x in(-1,0,1):
        for z in(-1,0,1): (abs(x)+abs(z)==2) and o.p(x,6,z,valla('acacia_fence')); 
    for x,z in((-5,5),(5,5),(-5,-5),(5,-5)): o.p(x,2,z+(1 if z>0 else -1),None); 
    [o.p(x,1,4,losa('mud_brick')) for x in(-1,0,1)]; o.p(5,1,2,'water_cauldron[level=3]'); o.p(5,1,-2,tonel()); o.p(-5,1,3,tonel()); o.p(-5,1,-2,'decorated_pot[cracked=false,facing=east,waterlogged=false]')
    for x,z in((-3,-5),(3,-5)): o.p(x,5,z,None)
    for x in(-5,5): o.p(x,5,2 if x>0 else -2,None)
    o.p(0,1,5,None); o.p(4,5,0,farol(True)) if False else None
    for z in(-5,): o.p(1,4,z,farol(True)) if o.g(1,5,z) else 0
    for x in(-5,5): o.p(x,3,1,antorcha('south')); 
    o.meta.update(es='agua',frente=(0,0,7),punto=(0,1,5)); return o
def ruedo(s=1):
    """el corral grande, redondo, al centro de todo: ganado, sombra y abrevadero"""
    o=Casa(P,s); q=random.Random(s); R=13
    for x in range(-R-1,R+2):
        for z in range(-R-1,R+2):
            d=math.hypot(x,z)
            if d<=R+.4: o.p(x,0,z,'grass_block[snowy=false]' if q.random()<.6 else 'coarse_dirt'); 
            if R-.95<d<=R+.4: o.p(x,1,z,valla('acacia_fence')); o.p(x,0,z,'packed_mud')
    for x,f in((0,'south'),): o.p(0,1,R,porton('acacia','south',False)); 
    for x in(-3,3):
        for z in(-3,3): [o.p(x,y,z,'acacia_log[axis=y]') for y in range(1,5)]
    for x in range(-5,6):
        for z in range(-5,6): 
            d=max(abs(x),abs(z)); o.p(x,5-(d>3),z,losa('acacia','bottom' if d!=4 else 'top')) if d!=9 else 0
    for x in(-2,-1,1,2): o.p(x,1,-1,'hay_block[axis=x]'); 
    o.p(-1,2,-1,'hay_block[axis=x]'); o.p(0,3,0,farol(True)); o.p(0,4,0,cadena())
    for x in range(-9,-5): 
        for z in(4,5): o.p(x,0,z,AGUA); 
        o.p(x,0,3,'mud_bricks'); o.p(x,0,6,'mud_bricks')
    o.p(-10,0,4,'mud_bricks'); o.p(-10,0,5,'mud_bricks'); o.p(-5,0,4,'mud_bricks'); o.p(-5,0,5,'mud_bricks')
    for a in range(0,360,45):
        x,z=round(R*math.cos(math.radians(a+22))),round(R*math.sin(math.radians(a+22))); nom(o.g(x,1,z) or '')=='acacia_fence' and o.p(x,2,z,farol())
    for i,b in enumerate(('cow','cow','cow','sheep','sheep','horse')): o.vive(round(8*math.cos(i*1.05)),1,round(8*math.sin(i*1.05))-1,b)
    o.meta.update(es='corral',frente=(0,0,R+1),punto=(0,1,R-1)); return o
def alfareria(s=1):
    """la casa de la greda y el cuero: horno redondo, tinajas y cueros estirados"""
    o=MC.bodega(P3,s)
    for k in list(o.v):
        if nom(o.v[k]) in('barrel','hay_block','composter','spruce_log'): o.p(*k,AIRE if 0<k[0]<10 and 0<k[2]<7 else None)
    o.p(2,1,1,'water_cauldron[level=3]'); o.p(3,1,1,'cauldron'); o.p(8,1,1,'loom[facing=south]'); o.p(9,1,1,'clay'); o.p(9,1,2,'clay'); o.p(9,2,1,'terracotta')
    for x in range(11,16):
        for z in range(1,6):
            d=math.hypot(x-13,z-3)
            for y in range(0,5):
                if d<=2.6-(y>2)*.9-(y>3)*.9: o.p(x,y,z,'mud_bricks' if d>1.3-(y>3)*2 or y in(0,) else AIRE)
    o.p(13,1,3,fogata()); o.p(13,1,5,AIRE); o.p(13,2,5,AIRE); o.p(13,0,3,'bricks'); o.p(13,5,3,'mud_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]')
    for i,(x,z) in enumerate(((-1,1),(-1,2),(-1,4),(0,8),(1,8),(9,8))): o.p(x,1,z,'decorated_pot[cracked=false,facing=south,waterlogged=false]')
    o.meta.update(es='taller',punto=(5,1,4)); return o
def plaza(s=1):
    o=Casa(P,s); o.f(-2,0,-2,2,0,2,['mud_bricks','packed_mud']); 
    for x in(-2,2): [o.p(x,y,0,'acacia_log[axis=y]') for y in(1,2,3)]
    for x in range(-3,4): o.p(x,4,0,'stripped_acacia_log[axis=x]'); o.p(x,5,0,losa('acacia'))
    o.p(0,3,0,'bell[attachment=ceiling,facing=south,powered=false]'); [o.p(x,1,-2,esc('acacia','north')) for x in(-1,0,1)]; o.p(-2,3,1,antorcha('south')); o.p(2,3,1,antorcha('south')); o.meta.update(es='plaza',frente=(0,0,3),punto=(0,1,1)); return o
def acacia(sem=1):
    o=O(sem); q=random.Random(sem); x=z=0; h=5+sem%3
    for y in range(h):
        if y in(2,4): x+=1
        o.p(x,y,z,'acacia_log[axis=y]')
    for dx,yy,r in((0,h,3.4),(0,h+1,1.8),(-3,h-1,2.2)):
        for a in range(-4,5):
            for b in range(-4,5):
                if math.hypot(a,b)<=r+q.random()*.4: o.si(x+dx+a,yy,z+b,hoja('acacia'))
    [o.p(x-k,h-1-(k<2),0,'acacia_log[axis=x]') for k in(1,2,3)]; return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),larga(P2,2),torreon(P4,3),familia(P,4),cabana(P3,5),alta(P2,6),angosta(P4,7),cabana(P2,8).espejo(),alta(P3,9).espejo()]
    L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=MC.alcaldia(P,2),taberna=MC.taberna(P3,3),copias=MC.copias(P4,4),bodega=MC.bodega(P2,5),curandera=MC.curandera(P4,6),guardia=MC.guardia(P,7,10),aljibe=aljibe(),ruedo=ruedo(),alfareria=alfareria(),plaza=plaza(),huerto=MC.huerto(P,1,13,10,('melon' if False else 'wheat','beetroots')),huerto2=MC.huerto(P,2,13,10,('carrots','wheat')),descanso=MC.descanso(P,4,'acacia')).items(): G[n]=[pieza(T,n+'_a',o)]
    nacen(T,'savanna'); return G
def plano(id='sabana_a',sem=1):
    from plano import Plano
    W,D=124,124; p=Plano(id,T,W,D,sem,tope=10,agua=14); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; M={'mud_bricks':3,'packed_mud':2,'terracotta':1}; c=62
    letras(p,M,{'coarse_dirt':3,'packed_mud':2,'dirt_path':3},{'mud_brick_slab':2,'acacia_slab':1},{'packed_mud':3,'coarse_dirt':2,'mud_bricks':1},{'grass_block':3,'coarse_dirt':2},{'grass':7,'tall_grass[half=lower]':3,'dandelion':1},.3,'acacia_fence',puente='acacia_slab')
    p.pinta('.',p.blob(c,c,54,3,.05)); r=p.zona('ruedo',p.disco(c,c-2,15.4),'s'); p.pieza('ruedo',c,c+12,0); pz=p.zona('plaza',[(x,z) for x,z in p.disco(c,c+26,9,8)],'p'); p.pieza('plaza',c+4,c+24)
    aro=lambda a,R=21:(c+R*math.cos(math.radians(a)),c-2+R*math.sin(math.radians(a))); p.calle([aro(a) for a in range(-90,271,15)],3); p.calle([(c,c+34),(c+2,122)],3); p.calle([aro(180),(24,61),(3,58)],3); p.calle([aro(0),(100,62),(121,66)],3); p.calle([aro(-90),(60,24),(63,3)],3); p.enlaza(c,c+12,0)
    al=p.solar('aljibe',82,96,1,busca=8,une=True); q=p.solares[-1]
    # lo que rebalsa del aljibe riega los dos huertos
    x0,z0=q['x']+16,q['z']; xc=max(x0+3,q['x']+18); ca=p.canal('acequia',[[(q['x']+14,z0),(xc-1,z0),(xc,z0-4)],[(xc,z0-5),(xc,z0-24)],[(xc,z0-25),(xc,z0-27)]]); H=p.riego('huerto',xc,(z0-14,),ambos=False)+[p.solar('huerto2',xc+13,z0-14,3,atras=0)] ; p.iguala(ca[0],al); [p.iguala(ca[1],h) for h in H]; [p.enlaza(k['x'],k['z'],k['g']) for k in p.solares[-2:]]
    S=casero(p,30); S('alcaldia',62,34,0); S('taberna',36,74,3) ; S('copias',88,52,1); S('bodega',40,88,3); S('alfareria',86,38,1); S('curandera',36,50,3); S('guardia',70,14,1); S('descanso',44,100,3)
    S('anchas',30,54,0); S('chicas',84,28,1); S('chicas',40,38,3); S('anchas',100,56,0); S('chicas',108,70,2); S('chicas',18,64,2); S('anchas',52,20,3); S('chicas',56,108,3); S('chicas',14,52,0)
    [p.motivo(f'acacia{i}',acacia(i+1)) for i in range(3)]; p.motivo('fardos',fardos()); p.motivo('ropa',tendedero()); p.motivo('poste',poste('acacia_fence',4)); p.junto(['poste'],'=p',11,sem,letras='.,'); p.reparte(['acacia0','acacia1','acacia2'],16,lejos=11,libre=2,sem=sem); p.reparte(['fardos','ropa'],9,lejos=9,libre=2,sem=4)
    gente(p,c,c+26,15); 
    if len(p.gente)<18: p.gente=[['aldeano',c+a,c+26+b] for a,b in((-6,0),(-5,3),(-3,5),(0,6),(3,5),(6,2),(7,0),(-6,-3),(-3,-3),(0,-4),(-1,2),(-4,-1),(1,3),(7,-3),(-7,2))]+[['gente/golem',c-2,c+22],['gente/gato',c+1,c+30],['gente/gato',c-3,c+30]]
    p.ronda(((8,58),(116,66),(62,8),(64,118)),'coarse_dirt'); return p
def todo():
    r=[plano(),plano('sabana_b',SEM_B)]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
