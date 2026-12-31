"""El desierto: el agua viene por una galeria bajo tierra, con ojos para sacarla, y llega a una pileta con techo. Calles angostas, sombra y un oasis."""
from comun import *
T='desierto'; SEM_B=3
S1=['smooth_sandstone','smooth_sandstone','sandstone','smooth_sandstone','cut_sandstone']
P=Pal(base=['sandstone','cut_sandstone','sandstone'],muro=S1,poste='cut_sandstone',viga='stripped_acacia_log',piso='smooth_sandstone',techo='smooth_sandstone',techo2='smooth_sandstone',cumbre='sandstone',borde='sandstone',vidrio='orange_stained_glass_pane',puerta='acacia',valla='acacia_fence',tapa='acacia',cama='orange',tejado='plano',flor=['potted_cactus','potted_dead_bush','potted_orange_tulip'],hum=['cut_sandstone','bricks'])
P2=P.con(muro=['white_terracotta','white_terracotta','smooth_sandstone'],poste='stripped_acacia_log',cama='white',vidrio='light_blue_stained_glass_pane')
P3=P.con(muro=['terracotta','terracotta','orange_terracotta'],poste='smooth_red_sandstone',viga='stripped_oak_log',techo='smooth_red_sandstone',cumbre='red_sandstone',borde='red_sandstone',cama='red',vidrio='yellow_stained_glass_pane')
P4=P.con(muro=['yellow_terracotta','smooth_sandstone','yellow_terracotta'],viga='stripped_spruce_log',cama='cyan')
def pileta(s=1):
    """la pileta cubierta: gradas que bajan al agua, columnas y un techo ancho con lucarnas de vidrio"""
    o=Casa(P,s); a,b=9,7
    for x in range(-a-1,a+2):
        for z in range(-b-1,b+2):
            o.p(x,0,z,['smooth_sandstone','cut_sandstone','smooth_red_sandstone'])
            d=min(a-abs(x),b-abs(z))
            if d>=3: o.p(x,0,z,AIRE); o.p(x,-1,z,AGUA); o.p(x,-2,z,AGUA if d>4 else 'cyan_terracotta'); o.p(x,-3,z,'cyan_terracotta' if (x+z)%2 else 'light_blue_terracotta'); o.p(x,-4,z,'sandstone')
            if d==2: o.p(x,0,z,esc('smooth_sandstone','west' if x==-(a-2) else 'east' if x==a-2 else 'north' if z==-(b-2) else 'south')); o.p(x,-1,z,'smooth_sandstone'); o.p(x,-2,z,'sandstone')
    for x in(-a,-3,3,a):
        for z in(-b,b): [o.p(x,y,z,'cut_sandstone' if y in(1,5) else 'smooth_sandstone') for y in range(1,6)]
    for x in(-a,a): [o.p(x,y,0,'cut_sandstone' if y in(1,5) else 'smooth_sandstone') for y in range(1,6)]
    for x in range(-a-1,a+2):
        for z in range(-b-1,b+2):
            bo=abs(x)==a+1 or abs(z)==b+1; o.p(x,6,z,losa('smooth_sandstone','top') if bo else 'glass' if (abs(x)%4==2 and abs(z)%4==2) else 'stripped_acacia_wood[axis=x]' if z%3==0 else 'acacia_planks')
            if abs(x)==a and abs(z)<=b or abs(z)==b and abs(x)<=a: o.p(x,7,z,losa('sandstone'))
    for x in(-6,0,6): o.p(x,5,-b,farol(True)); o.p(x,5,b,farol(True))
    for x in(-4,4): o.p(x,5,0,farol(True))
    o.p(0,1,b,None); o.p(-a+1,1,-b,'water_cauldron[level=3]'); o.p(-a+2,1,-b,tonel()); o.p(a-1,1,-b,'decorated_pot[cracked=false,facing=south,waterlogged=false]') 
    # entrada y salida del agua, por debajo del borde
    for z in(-b+3,-b+2,-b+1,-b,-b-1): o.p(0,-1,z,AGUA) ; 
    for x in range(a-2,a+2): o.p(x,-1,3,AGUA) if x<a+1 else o.p(x,0,3,AIRE) if False else None
    o.meta.update(es='agua',frente=(0,0,b+2),punto=(0,1,b+1)); return o
def ojo(s=1):
    """un ojo de la galeria: brocal, y abajo se ve correr el agua"""
    o=Casa(P,s)
    for y in range(-6,2):
        for x in range(-1,2):
            for z in range(-1,2):
                if x or z: o.p(x,y,z,'cut_sandstone' if y==1 else 'sandstone')
                else: o.p(x,y,z,AGUA if y<-3 else AIRE)
    for z in(-3,-2,2,3): 
        for x in(-1,0,1): [o.p(x,y,z,'sandstone') for y in(-7,-2)]; [o.p(x,y,z,AGUA if y==-5 and x==0 else 'sandstone') for y in(-6,-5,-4,-3)]
    for z in(-1,1): o.p(0,-5,z,AGUA)
    for x in(-1,1): o.p(x,2,0,valla('acacia_fence')); o.p(x,3,0,valla('acacia_fence'))
    [o.p(x,4,0,losa('acacia')) for x in(-1,0,1)]; o.p(0,3,0,cadena()); o.p(0,2,0,farol(True)); o.meta.update(es='agua',frente=(0,0,2),punto=(0,1,2)); return o
def vidrieria(s=1):
    """la casa del vidrio: tres hornos con tiro alto y piezas de color al sol"""
    o=MC.bodega(P3,s)
    for k in list(o.v):
        if nom(o.v[k]) in('barrel','hay_block','composter','spruce_log'): o.p(*k,AIRE if 0<k[0]<10 and 0<k[2]<7 else None)
    for x in(3,5,7): o.p(x,1,1,'blast_furnace[facing=south,lit=true]'); o.p(x,2,1,'furnace[facing=south,lit=true]'); [o.p(x,y,1,'bricks') for y in range(3,9)]; o.p(x,9,1,fogata()); 
    o.p(1,1,1,'sand'); o.p(1,1,2,'red_sand'); o.p(1,2,1,'sand'); o.p(9,1,2,'smithing_table'); o.p(9,1,4,'stonecutter[facing=west]')
    for i,(x,z) in enumerate(((11,2),(11,3),(11,5),(-1,3),(-1,5))): o.p(x,1,z,('orange','light_blue','yellow','red','cyan')[i]+'_stained_glass'); i%2 and o.p(x,2,z,('white','lime','magenta','blue','white')[i]+'_stained_glass')
    o.meta.update(es='taller',punto=(5,1,4)); return o
def palmera(h=7,sem=1):
    o=O(sem); x=0
    for y in range(h): 
        if y==h//2: o.p(1,y,0,'jungle_log[axis=y]'); x=1
        o.p(x,y,0,'jungle_log[axis=y]')
    H_=hoja('jungle'); o.p(x,h,0,H_)
    for a,b in((1,0),(-1,0),(0,1),(0,-1)):
        for k in(1,2,3): o.si(x+a*k,h-(k==3),b*k,H_)
        o.si(x+a*4,h-2,b*4,H_)
    for a,b in((1,1),(1,-1),(-1,1),(-1,-1)): o.si(x+a,h,b,H_); o.si(x+2*a,h-1,2*b,H_)
    o.p(x-1,h-1,0,'cocoa[age=2,facing=east]') ; return o
def toldo(c1,c2,L=6):
    """sombra de tela sobre la calle angosta, de este a oeste"""
    o=O()
    for x in range(-2,3):
        for z in range(L): o.p(x,3 if abs(x)<2 else 3,z,(c1 if z%4<2 else c2)+'_wool')
    for x in(-2,2): 
        for z in(0,L-1): [o.p(x,y,z,valla('acacia_fence')) for y in(0,1,2)]
    return o
def plaza(s=1):
    o=Casa(P,s); o.f(-2,0,-2,2,0,2,'cut_sandstone'); o.f(-1,1,-1,1,1,1,'smooth_sandstone'); [o.p(x,y,0,'cut_sandstone') for x in(-1,1) for y in(2,3)]; o.f(-1,4,0,1,4,0,'cut_sandstone'); [o.p(x,5,0,losa('smooth_sandstone')) for x in(-1,0,1)]; o.p(0,3,0,'bell[attachment=ceiling,facing=south,powered=false]')
    for x,z,f in((-2,0,'west'),(2,0,'east')): o.p(x,1,z,esc('smooth_sandstone','east' if x<0 else 'west'))
    for x,z in((-2,-2),(2,-2),(-2,2),(2,2)): o.p(x,1,z,muro('sandstone_wall')); o.p(x,2,z,farol())
    o.p(0,1,1,esc('smooth_sandstone','north')); o.p(0,1,-1,esc('smooth_sandstone','south')); o.meta.update(es='plaza',frente=(0,0,3),punto=(0,1,3) if False else (1,1,3)); o.p(1,0,3,'cut_sandstone'); return o
def oasis(s=1):
    o=MC.huerto(P,s,13,10,('wheat','carrots')); q=random.Random(s)
    for (x,y,z),b in list(o.v.items()):
        if y==1 and nom(b)=='carrots' and q.random()<.35: o.p(x,0,z,'grass_block[snowy=false]'); o.p(x,1,z,'melon')
    return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),torreon(P2,3),familia(P4,4),larga(P3,5),alta(P2,6),angosta(P4,7),cabana(P,8),alta(P3,9).espejo(),angosta(P,10).espejo()]
    L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=MC.alcaldia(P2,2),taberna=MC.taberna(P4,3),copias=MC.copias(P2,4),bodega=MC.bodega(P,5),curandera=MC.curandera(P2,6),guardia=MC.guardia(P,7,9),corral=MC.corral(P,8,('camel','goat','rabbit','rabbit'),12,9,'sand' if False else 'sandstone'),pileta=pileta(),ojo=ojo(),vidrieria=vidrieria(),plaza=plaza(),descanso=MC.descanso(P,3,'jungle'),huerto=oasis(1),huerto2=oasis(4)).items(): G[n]=[pieza(T,n+'_a',o)]
    nacen(T,'desert'); return G
def plano(id='desierto_a',sem=1):
    from plano import Plano
    W,D=118,118; p=Plano(id,T,W,D,sem,tope=11,agua=12); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; M={'sandstone':3,'cut_sandstone':1,'smooth_sandstone':1}
    letras(p,M,{'smooth_sandstone':3,'sandstone':3,'coarse_dirt':1,'dirt_path':1},{'smooth_sandstone_slab':2,'sandstone_slab':1},{'smooth_sandstone':4,'cut_sandstone':2,'smooth_red_sandstone':1},{'sand':4,'sandstone':2,'coarse_dirt':1},{'dead_bush':1},.05,'sandstone_wall',fondo={'sandstone':2,'clay':1},puente='acacia_slab')
    p.letra(',','piso',lleno={'grass_block':3,'moss_block':1,'coarse_dirt':1},planta={'grass':4,'fern':1,'azure_bluet':1},brota=.45,muro=M); p.letra('o','libre',lleno={'grass_block':4,'coarse_dirt':1,'moss_block':1},planta={'grass':5,'fern':2,'oxeye_daisy':1,'azure_bluet':1},brota=.4,muro=M)
    c=59; p.pinta('.',p.blob(c,c,52,3,.05)); pz=p.zona('plaza',p.rect(44,50,74,68),'p',pisa=True); p.pieza('pileta',c,66); p.pieza('plaza',c,68) if False else p.pieza('plaza',47,57)
    # la galeria llega del norte: los ojos marcan por donde viene
    for i,z in enumerate((40,28,16,4)): i_=p.solar('ojo',c,z+2,0,lados=1); p.bajo(pz,i_,-3,8)
    ca=p.canal('acequia',[[(75,60),(80,62)],[(81,62),(84,70),(86,76)],[(86,77),(86,92)],[(86,93),(86,109)],[(86,110),(84,113)]]); p.iguala(ca[0],pz)
    H=p.riego('huerto',86,(84,)); H+=p.riego('huerto2',86,(101,)); [p.iguala(ca[2],h) for h in H[:2]]; [p.iguala(ca[3],h) for h in H[2:]]; po=p.zona('poza',p.blob(82,114,4,3),'~'); orilla(p,po); p.iguala(ca[4],po)
    p.calle([(43,59),(28,57),(4,60)],3); p.calle([(75,55),(92,54),(114,57)],3); p.calle([(52,49),(50,36),(52,20),(49,3)],3); p.calle([(54,69),(56,86),(53,100),(56,115)],3); p.calle([(28,57),(27,40),(36,30),(50,28)],3); p.calle([(28,57),(30,74),(40,84),(56,86)],3); p.calle([(92,54),(92,38),(82,28),(51,26)],3)
    for q in list(p.solares):
        if str(q['de'])[:3] in('oas','hue','ojo'): p.enlaza(q['x'],q['z'],q['g'])
    S=casero(p,30); S('alcaldia',40,46,3) if False else S('alcaldia',72,46,0); S('taberna',44,74,2); S('copias',40,52,3); S('bodega',62,76,3) if False else S('bodega',62,74,2); S('vidrieria',84,46,1) if False else S('vidrieria',98,50,0); S('curandera',34,36,3); S('guardia',56,10,3); S('corral',38,96,1)
    S('anchas',20,53,0); S('chicas',36,66,2) if False else S('chicas',24,68,1); S('chicas',34,48,1); S('chicas',60,30,0) if False else S('chicas',68,33,2); S('anchas',86,24,0); S('chicas',100,60,2); S('chicas',58,96,3); S('anchas',38,25,0); S('chicas',12,64,2)
    S('descanso',66,92,1)
    p.pinta('o',[(x,z) for x in range(62,112) for z in range(66,118) if math.hypot((x-86)/25,(z-92)/26)<1],'.')
    p.motivo('palma0',palmera(7,1)); p.motivo('palma1',palmera(9,2)); p.motivo('toldo_r',toldo('orange','white')); p.motivo('toldo_a',toldo('light_blue','white',7)); q=O(); q.p(0,0,0,muro('sandstone_wall')); q.p(0,1,0,farol()); p.motivo('farol',q); q=O(); [q.p(0,y,0,'cactus[age=0]') for y in(0,1,2)]; p.motivo('cacto',q); q=O(); q.p(0,0,0,'decorated_pot[cracked=false,facing=south,waterlogged=false]'); q.p(1,0,0,tonel()); p.motivo('tinaja',q)
    for n,x,z,g in(('toldo_r',51,42,0),('toldo_a',51,30,0),('toldo_r',55,76,0),('toldo_a',54,92,0),('toldo_a',36,58,1),('toldo_r',20,58,1),('toldo_r',88,54,1),('toldo_a',104,55,1)): p.cosa(n,x,z,g)
    p.junto(['farol','farol','tinaja'],'=p',9,sem,letras='.o'); p.reparte(['palma0','palma1'],15,'o',lejos=6,libre=1,sem=2); p.reparte(['cacto'],14,'.',lejos=9,libre=2,sem=3)
    p.gente=[['aldeano',x,z] for x,z in((45,51),(47,53),(46,62),(48,64),(45,66),(72,51),(73,58),(72,64),(70,67),(50,67),(66,67),(56,67),(73,67),(45,55))]+[['gente/golem',47,66],['gente/gato',72,54],['gente/gato',45,64]]; p.ronda(((8,60),(110,57),(50,8),(55,112)),'sandstone'); return p
def todo():
    r=[plano(),plano('desierto_b',SEM_B)]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
