"""La taiga: todo corre a lo largo del arroyo. La rueda mueve el aserradero; la lena se apila contra el invierno."""
from comun import *
T='taiga'; SEM_B=3
P=Pal(base=['cobblestone','mossy_cobblestone','cobblestone','andesite'],muro=['spruce_planks'],poste='spruce_log',viga='spruce_log',techo='dark_oak',techo2='spruce',borde='spruce',cumbre='dark_oak',puerta='spruce',valla='spruce_fence',tapa='dark_oak',cama='red',tejado='empinado',flor=['potted_fern','potted_spruce_sapling','potted_red_mushroom'],hum=['cobblestone','andesite'])
P2=P.con(muro=['stripped_spruce_wood[axis=y]'],poste='dark_oak_log',viga='dark_oak_log',techo='spruce',techo2='spruce',borde='dark_oak',cumbre='spruce',cama='green')
P3=P.con(muro=['spruce_wood[axis=x]','spruce_wood[axis=x]','stripped_spruce_wood[axis=x]'],techo='cobbled_deepslate',techo2='cobblestone',borde='dark_oak',cumbre='cobbled_deepslate',cama='brown')
P4=P.con(muro=['white_terracotta','white_terracotta','calcite'],techo='dark_oak',cama='orange')
def aserradero(s=1):
    """galpon abierto sobre el arroyo: rueda al costado, sierra al medio y troncos esperando"""
    o=Casa(P,s); o.f(0,0,0,15,0,9,['spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]'])
    for x in(0,5,10,15):
        for z in(0,9): [o.p(x,y,z,'spruce_log[axis=y]') for y in range(1,6)]
    for z in(0,9): o.f(0,5,z,15,5,z,'spruce_log[axis=x]')
    o.f(1,1,0,14,2,0,'spruce_planks'); o.f(0,1,1,0,3,8,'spruce_planks'); [o.p(0,y,z,valla('glass_pane')) for y in(2,3) for z in(3,6)]
    o.dosaguas(0,0,15,9,6,'x',P.con(tejado='llano'),alto=1)
    # banco de sierra con el tronco a medio cortar
    o.f(5,1,4,10,1,5,losa('spruce','top')); o.f(5,2,4,7,2,4,'spruce_log[axis=x]'); o.f(8,2,4,10,2,4,'stripped_spruce_log[axis=x]'); o.p(8,1,5,'stonecutter[facing=south]'); o.p(8,2,3,'iron_bars[east=false,north=false,south=false,waterlogged=false,west=false]') if False else None
    for i in range(3): o.f(1+i,1,2,1+i,1+(i%2),7,'spruce_log[axis=z]')
    o.f(12,1,1,14,1,1,'spruce_planks'); o.f(12,2,1,13,2,1,'spruce_planks'); o.p(14,2,1,losa('spruce')); o.p(12,1,8,'crafting_table'); o.p(13,1,8,'fletching_table'); o.p(1,1,1,tonel())
    # rueda, al este, sobre el agua
    cy,cz,r=2,4,4.4
    for y in range(-3,8):
        for z in range(-1,10):
            d=math.hypot(y-cy,z-cz)
            if r-1<d<=r+.2: o.p(17,y,z,'stripped_dark_oak_wood[axis=y]'); (y+z)%2 and o.p(18,y,z,'spruce_planks')
            elif d<r-1 and (y==cy or z==cz): o.p(17,y,z,valla('dark_oak_fence'))
    o.p(16,2,4,'spruce_log[axis=x]'); o.p(17,2,4,'spruce_log[axis=x]'); o.p(18,2,4,'spruce_log[axis=x]'); o.p(15,2,4,'spruce_log[axis=x]')
    for x in(4,11): o.luz(x,4,4)
    o.leña(2,10,5); o.meta.update(es='taller',frente=(7,0,10),punto=(7,1,6)); o.cuarto(1,1,1,14,5,8,'trabajar'); return o
def plaza(s=1):
    """la campana en un tronco parado y una fogata larga con bancas"""
    o=Casa(P,s); o.f(-4,0,-3,4,0,3,['coarse_dirt','podzol','dirt_path','gravel'])
    for x in(-1,1): [o.p(x,y,-3,'spruce_log[axis=y]') for y in range(1,5)]
    o.f(-2,5,-3,2,5,-3,'stripped_spruce_log[axis=x]'); o.p(0,4,-3,'bell[attachment=ceiling,facing=south,powered=false]')
    for x in(-1,0,1): o.p(x,0,1,'cobblestone'); 
    o.p(0,1,1,fogata()); 
    for z,f in((-1,'north'),(3,'south')): [o.p(x,1,z,esc('spruce',f)) for x in(-2,-1,0,1,2)]
    o.meta.update(es='plaza',frente=(0,0,4),punto=(3,1,1)); return o
def aguada(s=1):
    """donde se baja a llenar los baldes: tablas a la orilla del arroyo"""
    o=Casa(P,s); o.f(-2,0,-2,2,0,2,['spruce_planks','spruce_planks','cobblestone']); o.p(-2,1,-1,'water_cauldron[level=3]'); o.p(2,1,-1,'water_cauldron[level=3]'); o.p(-2,1,0,tonel()); o.p(2,1,2,valla(P.valla)); o.p(2,2,2,farol()); o.p(-2,1,2,valla(P.valla)); o.p(0,1,-2,losa('spruce')) ; o.meta.update(es='agua',frente=(0,0,3),punto=(0,1,0)); return o
def pila():
    o=O(3); 
    for y in(0,1,2):
        for x in range(y,5-y): [o.p(x,y,z,tronco('spruce_log','z')) for z in(0,1,2)]
    return o
def bayas(s=1):
    """cerco de bayas y calabazas, regado por el arroyo"""
    o=MC.huerto(P,s,13,10,('potatoes','carrots')); q=random.Random(s)
    for (x,y,z),b in list(o.v.items()):
        if y==1 and x<6 and nom(b) in('potatoes','carrots'): o.p(x,0,z,'podzol[snowy=false]'); o.p(x,1,z,f'sweet_berry_bush[age={q.randint(1,3)}]' if (x+z)%3 else AIRE)
        elif y==1 and x>8 and nom(b)=='carrots' and q.random()<.3: o.p(x,0,z,'coarse_dirt'); o.p(x,1,z,'pumpkin')
    return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),larga(P3,2),torreon(P4,3),familia(P2,4),cabana(P3,5),alta(P4,6),angosta(P,7),cabana(P2,8).espejo(),alta(P2,9).espejo()]
    L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=MC.alcaldia(P2.con(tejado='llano'),2),taberna=MC.taberna(P,3),copias=MC.copias(P4,4),bodega=MC.bodega(P3,5),curandera=MC.curandera(P2,6),guardia=MC.guardia(P.con(tejado='llano'),7,10),corral=MC.corral(P,8,('sheep','sheep','goat','chicken'),11,9,'podzol[snowy=false]'),aserradero=aserradero(),plaza=plaza(),huerto=bayas(1),huerto2=bayas(2),descanso=MC.descanso(P,3,'spruce'),aguada=aguada()).items(): G[n]=[pieza(T,n+'_a',o)]
    nacen(T,'taiga'); return G
def plano(id='taiga_a',sem=1):
    from plano import Plano
    W,D=130,126; p=Plano(id,T,W,D,sem,tope=10,agua=18); p.grupos=piezas(); p.temblor=0 if sem==1 else 5; M={'cobblestone':3,'mossy_cobblestone':3,'andesite':1}
    letras(p,M,{'coarse_dirt':3,'gravel':2,'dirt_path':3},{'spruce_slab':2,'cobblestone_slab':1},{'dirt_path':3,'gravel':2,'coarse_dirt':2},{'podzol':3,'grass_block':3,'coarse_dirt':1},{'fern':6,'large_fern[half=lower]':2,'grass':3,'sweet_berry_bush[age=2]':1,'brown_mushroom':1},.22,'spruce_fence')
    p.pinta('.',[(x,z) for z in range(2,D-2) for x in range(6,W-6) if ((x-65)/58)**4+((z-63)/61)**4<1])
    # el arroyo cruza la aldea entera, de norte a sur, en cinco escalones
    eje=lambda z:70+7*math.sin(z/19)+3*math.sin(z/8.3); T_=[(3,24),(25,50),(51,74),(75,98),(99,123)]
    pz=p.zona('plaza',p.blob(48,62,10,4,.12),'p',pisa=True); p.pieza('plaza',48,66)
    ar=p.canal('arroyo',[[(eje(z),z) for z in range(a,b+1,3)]+[(eje(b),b)] for a,b in T_],ancho=3)
    # a la orilla: el aserradero con la rueda en el agua
    zz=38; X=round(eje(zz)); a=p.solar('aserradero',X-17-1+7,zz+4,0,lados=0); p.iguala(ar[1],a) if False else p.bajo(a,ar[1],0,1)
    h1=[p.solar('huerto',round(eje(88))+17,88,3,atras=0,busca=0),p.solar('huerto2',round(eje(110))+19,110,3,atras=0,busca=0)]
    for h,z,k in((h1[0],88,3),(h1[1],110,4)):
        p.iguala(ar[k],h); q=p.solares[-2 if k==3 else -1]
        for lx in(4 if False else 3-7,9-7):   # del surco al arroyo
            x,y=p.loc(q['x'],q['z'],3,lx,-12)
            while p.en(x,y) and p.s[y][x]!='~' and x>q['x']-34:
                if p.n[y][x]==-1 or p.s[y][x]==',': p.s[y][x]='~'; p.n[y][x]=('z',ar[k])
                x-=1
    p.calle([(54,70),(52,86),(54,100),(58,122)],3); p.calle([(46,53),(45,40),(47,24),(44,4)],3); p.calle([(57,60),(66,59),(80,58),(92,62),(110,60),(126,63)],3); p.calle([(39,62),(26,64),(6,60)],3); p.calle([(92,62),(95,76),(94,92),(97,112)],3); p.calle([(92,60),(94,44),(90,26),(95,10)],3)
    for q in p.solares[-3:]: p.enlaza(q['x'],q['z'],q['g'])
    p.bajo(p.solar('aguada',round(eje(78))-8,78,1,une=True),ar[2],0,1)
    S=casero(p,20); S('alcaldia',34,54,3); S('taberna',46,84,0); S('copias',86,50,3) ; S('bodega',104,54,0); S('curandera',36,40,3); S('guardia',52,12,1); S('corral',26,76,2); S('descanso',80,74,0)
    S('anchas',22,58,0); S('chicas',36,24,3); S('chicas',100,34,1); S('chicas',102,18,1); S('anchas',112,68,2); S('chicas',42,104,3); S('chicas',14,66,2); S('chicas',118,56,0)
    for i in range(3): p.motivo(f'pino{i}',conifera(9+i*2,2.6+i*.3,i))
    p.motivo('pila',pila()); p.motivo('poste',poste('spruce_fence',4)); p.motivo('ropa',tendedero()); p.junto(['poste'],'=p',11,sem,letras='.,'); p.reparte(['pino0','pino1','pino2'],44,lejos=6,libre=2,sem=sem); p.reparte(['pila'],8,lejos=9,libre=3,sem=7)
    gente(p,48,62,15); p.ronda(((10,61),(122,62),(46,10),(60,118)),'coarse_dirt'); return p
def conifera(h=10,r=2.8,sem=1):
    o=O(sem); q=random.Random(sem); [o.p(0,y,0,'spruce_log[axis=y]') for y in range(h)]
    for y in range(2,h+2):
        t=(h+1.5-y)/(h); rr=r*t+(.7 if (h-y)%3==0 else 0)
        for x in range(-4,5):
            for z in range(-4,5):
                if math.hypot(x,z)<=rr: o.si(x,y,z,hoja('spruce'))
    return o
def todo():
    r=[plano(),plano('taiga_b',SEM_B)]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
