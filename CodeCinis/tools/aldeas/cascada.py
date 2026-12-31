"""La cascada: se entra por detras del agua a una gran cueva. La caida es la puerta; la rueda grande reparte."""
from cueva import *
import modelos_comunes as MC
T='cascada'
ROCA=['stone','mossy_cobblestone','stone','andesite','stone','tuff','stone']
P=Pal(base=['mossy_stone_bricks','mossy_cobblestone','stone_bricks'],muro=['mud_bricks','mud_bricks','packed_mud'],poste='stripped_mangrove_log',viga='stripped_mangrove_log',piso='spruce_planks',techo='dark_prismarine',techo2='prismarine_brick',cumbre='dark_prismarine',borde='prismarine_brick',vidrio='light_blue_stained_glass_pane',puerta='mangrove',valla='mangrove_fence',tapa='mangrove',cama='cyan',tejado='tendido',flor=['potted_fern','potted_blue_orchid','potted_azalea_bush'],hum=['mossy_cobblestone','cobblestone'])
P2=P.con(muro=['white_terracotta','white_terracotta','calcite'],poste='dark_oak_log',viga='dark_oak_log',techo='prismarine_brick',techo2='prismarine',borde='dark_prismarine',cumbre='prismarine_brick',puerta='dark_oak',valla='dark_oak_fence',tapa='dark_oak',cama='light_blue',tejado='cuatro')
P3=P.con(muro=['stripped_mangrove_wood[axis=y]','mangrove_planks'],techo='dark_prismarine',tejado='llano',cama='green')
W,D=112,124; OX,OZ=6,4; H=24
HOJA='azalea_leaves[distance=1,persistent=true,waterlogged=false]'
def cueva(sem=1):
    o=Cueva(P,sem); L=4
    o.hueco(8,26,92,56,0,17,boveda=8); o.hueco(10,8,90,30,L,14,boveda=7)
    o.hueco(8,50,30,72,0,12,boveda=5); o.hueco(70,50,92,72,0,12,boveda=5); o.corta(42,1,54,58,12,64)
    for x in(41,59): o.corta(x,1,54,x,9,63)
    for x in(40,60): o.corta(x,1,55,x,5,63)
    o.roca(ROCA,2,(),['stone','andesite','mossy_cobblestone','stone','gravel','moss_block'])
    o.repisa(9,8,91,25,L,['stone','andesite','mossy_cobblestone'])
    # la repisa de atras: muro bajo, baranda y dos escaleras
    for x in range(9,92):
        if o.g(x,1,27) is None: continue
        for y in range(0,L+1): 
            for z in(26,27): o.p(x,y,z,['mossy_stone_bricks','stone_bricks','mossy_cobblestone'])
        [o.p(x,y,27,AIRE) for y in range(L+1,L+6)]; [o.p(x,y,26,AIRE) for y in range(L+1,L+6)]
        o.p(x,L+1,27,muro('mossy_cobblestone_wall')); x%9==4 and o.p(x,L+2,27,farol())
        for z in(28,29,30): [o.p(x,y,z,AIRE) for y in range(1,8)]
        o.p(x,0,28,'stone_bricks')
    for x0 in(26,70):
        for i in range(L):
            for x in range(x0,x0+4):
                z=27+L-i; [o.p(x,y,z,AIRE) for y in range(i+2,i+8)]; [o.p(x,y,z,'mossy_stone_bricks') for y in range(0,i+1)]; o.p(x,i+1,z,esc('mossy_stone_brick' if (x+i)%3 else 'stone_brick','north'))
        for x in range(x0,x0+4): o.p(x,L,27,'stone_bricks'); o.p(x,L+1,27,AIRE)
        for x in(x0-1,x0+4):
            for i in range(L): z=27+L-i; [o.p(x,y,z,'mossy_stone_bricks') for y in range(0,i+2)]; o.p(x,i+2,z,muro('mossy_cobblestone_wall'))
    # el chorro de adentro, la rueda y la poza de reparto
    X=50
    for x in range(X-1,X+2):
        for y in range(L+1,17): o.p(x,y,10,AIRE); o.p(x,y,9,ROCA); 
        for z in range(8,10): [o.p(x,y,z,ROCA) for y in range(0,18)]
        o.p(x,16,10,AGUA); [o.p(x,y,10,'water[level=8]') for y in range(L+1,16)]; o.p(x,17,10,ROCA)
    for z in range(9,26):
        for x in range(X-2,X+3): o.p(x,L,z,AGUA if abs(x-X)<2 else 'mossy_stone_bricks'); o.p(x,L-1,z,'gravel' if (x+z)%3 else 'clay'); [o.p(x,y,z,AIRE) for y in range(L+1,L+4) if not(z<11 and abs(x-X)<2)]
    for x in range(X-1,X+2): 
        o.p(x,L,26,AGUA); o.p(x,L+1,26,AIRE); o.p(x,L+1,27,AIRE); o.p(x,L,27,'water[level=8]'); [o.p(x,y,27,'water[level=8]') for y in range(1,L)]; o.p(x,0,27,AGUA); o.p(x,-1,27,'gravel'); o.p(x,L-1,26,'stone_bricks')
        [o.p(x,y,26,'stone_bricks') for y in range(0,L)]
    for a in(-2,2): o.p(X+a,L+1,27,'mossy_stone_bricks'); o.p(X+a,L+2,27,farol()); [o.p(X+a,y,27,'mossy_stone_bricks') for y in range(0,L+1)]
    for z in(13,14,23,24): [o.p(X+a,L+1,z,losa('mangrove')) for a in(-1,0,1)]
    # arroyo: de la repisa a la boca
    for z in range(28,64):
        for x in range(X-1,X+2): o.p(x,0,z,AGUA); o.p(x,-1,z,'gravel' if (x*z)%4 else 'clay'); o.p(x,-2,z,'stone')
        for x in(X-2,X+2): o.p(x,0,z,['mossy_cobblestone','stone_bricks','moss_block'])
    for z in(33,34,44,45,54,55): 
        [o.p(X+a,1,z,losa('mangrove')) for a in(-1,0,1)]
    # la rueda grande: gira con el chorro de la repisa que cae al arroyo
    cy,cz,r=7,34,6.2
    for lado in(X+3,X+5):
        for y in range(1,15):
            for z in range(cz-7,cz+8):
                d=math.hypot(y-cy,z-cz)
                if r-1<d<=r+.2: o.p(lado,y,z,'stripped_mangrove_wood[axis=y]')
                elif d<=r-1 and (y==cy or z==cz or abs(abs(y-cy)-abs(z-cz))<.5): o.p(lado,y,z,valla('mangrove_fence') if d>1 else 'stripped_mangrove_log[axis=x]')
    for a in range(0,360,20):
        y,z=round(cy+(r-.3)*math.sin(math.radians(a))),round(cz+(r-.3)*math.cos(math.radians(a))); y>0 and o.p(X+4,y,z,'mangrove_planks' if a%40 else tonel('up'))
    for x in(X+2,X+6): 
        [o.p(x,y,cz,'mangrove_log[axis=y]') for y in range(1,cy+1)]; 
    [o.p(x,cy,cz,'stripped_mangrove_log[axis=x]') for x in range(X+2,X+7)]
    for z in range(cz-7,cz+8): [o.p(x,0,z,AGUA if abs(z-cz)<7 else 'mossy_stone_bricks') for x in(X+3,X+4,X+5)]; o.p(X+6,0,z,'mossy_stone_bricks'); [o.p(x,-1,z,'gravel') for x in(X+3,X+4,X+5)]; o.p(X+2,0,z,AGUA if abs(z-cz)<2 else 'mossy_stone_bricks')
    # canaleta alta que sale de la rueda hacia los berros
    for x in range(X+6,80): 
        o.p(x,3,41,'stripped_mangrove_wood[axis=x]'); o.p(x,4,40,losa('mangrove')) ; o.p(x,4,42,losa('mangrove')); o.p(x,4,41,AGUA); (x%6==0) and [o.p(x,y,41,valla('mangrove_fence')) for y in(1,2)]
    for a in(40,42): [o.p(x,3,a,'mangrove_planks') for x in range(X+6,80)]; [o.p(x,4,a,'mangrove_planks') for x in range(X+6,80)]
    o.p(X+5,4,41,'mangrove_planks'); o.p(X+5,3,41,'mangrove_planks'); o.p(80,4,41,'water[level=8]') if False else None; o.p(80,3,41,'mangrove_planks'); o.p(80,4,40,'mangrove_planks'); o.p(80,4,42,'mangrove_planks')
    o.p(81,4,41,'water[level=8]') if False else o.p(80,4,41,AGUA); [o.p(81,y,41,'water[level=8]') for y in(1,2,3,4)]
    # canteros de berro: agua baja con plantas y orilla de musgo
    for x in range(76,90):
        for z in range(36,48):
            if o.g(x,1,z) in(None,) or o.g(x,0,z) is None: continue
            b=x in(76,) or z in(36,47) or x==83
            if o.g(x,1,z)!=AIRE and not (x==81 and z==41): continue
            o.p(x,0,z,'moss_block' if b else AGUA); o.p(x,-1,z,'clay'); 
            if b and (x,z)!=(81,41): o.R.random()<.5 and o.p(x,1,z,['moss_carpet','fern','moss_carpet'])
            elif not b and o.R.random()<.5 and (x,z)!=(81,41): o.p(x,1,z,'lily_pad') if o.R.random()<.5 else o.p(x,0,z,'seagrass')
    # musgo, helechos, hojas y bayas que alumbran
    for (x,y,z),b in list(o.v.items()):
        if b!=AIRE: continue
        ar,ab=o.g(x,y+1,z),o.g(x,y-1,z)
        if ar and lleno(ar) and y>7 and o.R.random()<.05:
            n=o.R.randint(1,5)
            for i in range(n):
                if o.g(x,y-i,z)==AIRE: o.p(x,y-i,z,f'cave_vines_plant[berries={"true" if o.R.random()<.45 else "false"}]' if i<n-1 else 'cave_vines[age=1,berries=true]')
                else: break
        elif ab in('moss_block',) and y<8 and o.R.random()<.22: o.p(x,y,z,o.R.choice(['moss_carpet','fern','azalea','moss_carpet']))
    for x,z in((14,44),(28,52),(72,52),(86,54),(36,40),(64,46),(16,32)):
        y=1
        while o.g(x,y+1,z)==AIRE: y+=1
        if y>8: [o.p(x,q,z,cadena()) for q in range(8,y+1)]; o.p(x,7,z,farol(True))
    for x in(16,32,42,58,68,84):
        y=L+1
        while o.g(x,y+1,20)==AIRE: y+=1
        if y>L+8 and o.g(x,L+1,20)==AIRE: [o.p(x,q,20,cadena()) for q in range(L+8,y+1)]; o.p(x,L+7,20,farol(True))
    # plaza: piedras planas junto al arroyo
    for x in range(32,48):
        for z in range(36,50):
            if math.hypot(x-40,z-43)<6.4: o.p(x,0,z,['stone_bricks','mossy_stone_bricks','smooth_stone','polished_andesite'])
    o.p(40,1,43,'mossy_stone_bricks'); o.p(40,2,43,CAMPANA)
    for x,z,f in((36,43,'west'),(44,43,'east'),(40,39,'north'),(40,47,'south')): o.p(x,1,z,esc('mangrove',f))
    for x,z in((36,39),(44,39),(36,47),(44,47)): o.p(x,1,z,muro('mossy_cobblestone_wall')); o.p(x,2,z,farol())
    # boca: marco de roca y senda que entra por detras del agua, desde los dos lados
    for z in range(56,64):
        for x in range(42,59):
            if abs(x-X)>2: o.p(x,0,z,['stone','mossy_cobblestone','andesite','gravel'])
    from cueva import antorchas; antorchas(o,'cascada')
    return o
def fuera(sem=1):
    """la caida: ojo de agua arriba, cortina ancha, poza y las dos sendas de piedra"""
    o=Cueva(P,sem); X=50; n=ruido(9)
    # poza
    for x in range(34,67):
        for z in range(62,90):
            d=math.hypot((x-X)/13,(z-74)/11)+(n(x,0,z,5)-.5)*.22
            if z<=65 and abs(x-X)>7: continue
            if d<1: 
                h=1+int(3.2*(1-d)); [o.p(x,-k,z,AGUA) for k in range(0,h)]; o.p(x,-h,z,['gravel','clay','sand','stone']); [o.p(x,-h-k,z,'stone') for k in(1,2)]; [o.p(x,y,z,AIRE) for y in range(1,26)]
                if d>.6 and o.R.random()<.12: o.p(x,1,z,'lily_pad')
            elif d<1.16: o.p(x,0,z,['mossy_cobblestone','stone','moss_block','gravel']); [o.p(x,y,z,AIRE) for y in range(1,9)]
    for x in range(X-5,X+6): [o.p(x,0,z,AGUA) for z in(64,65,66)]; [o.p(x,-1,z,'stone') for z in(64,)]; 
    for x in range(42,59):   # cornisa sobre la boca
        for y in range(13,H+1): 
            for z in(61,62,63): 
                if not(y<15 and abs(x-X)<7 and z==63 and False): o.p(x,y,z,ROCA)
    for x in list(range(38,42))+list(range(59,63)):
        for y in range(0 if True else 6,H+1): 
            for z in(61,62): 
                if y>5 or x in(38,39,61,62): o.p(x,y,z,ROCA) if y>0 else 0
    # senda por fuera hasta la boca
    for x in range(35,66):
        for z in range(63,66):
            if abs(x-X)<6 and z>63: continue
            if abs(x-X)<=5 : continue
            o.p(x,0,z,['stone','mossy_cobblestone','andesite','cobblestone']); [o.p(x,y,z,AIRE) for y in range(1,8)]
    for x in range(X-5,X+6): o.p(x,0,63,['stone','mossy_cobblestone','andesite']); [o.p(x,y,63,AIRE) for y in range(1,13)]; 
    # ojo de agua arriba y la cortina
    for x in range(X-7,X+8):
        for z in range(54,65):
            d=math.hypot((x-X)/6.6,(z-59)/5.2)
            if d<1.25 or (abs(x-X)<=5 and z>=59): 
                [o.p(x,y,z,ROCA) for y in(H-2,H-1)]; o.p(x,H,z,AGUA if d<.92 or (abs(x-X)<=4 and 58<=z<=63) else ['mossy_cobblestone','stone','moss_block']); [o.p(x,y,z,AIRE) for y in(H+1,H+2,H+3,H+4)]
    for x in range(X-5,X+6): o.p(x,H,63,AGUA if abs(x-X)<=4 else 'stone'); [o.p(x,y,63,ROCA) for y in(H-1,H-2)]; [o.p(x,y,64,AIRE) for y in range(1,H+5)]; [o.p(x,y,65,AIRE) for y in range(1,H+5)]
    for x in range(X-4,X+5): 
        for y in range(1,H+1): o.p(x,y,64,'water[level=8]')
    for x in(X-6,X-5,X+5,X+6):
        for y in range(12,H+1): 
            if n(x,y,1,4)>.3: o.p(x,y,64,['stone','mossy_cobblestone','moss_block'])
        for x in(36,64): o.p(x,1,67,muro('mossy_cobblestone_wall')); o.p(x,2,67,farol()); o.p(x,0,67,'stone')
    return o
def perfil(p):
    """la roca que cubre la cueva: alta y pareja al medio, quebrada en la orilla, cortada a pique adelante"""
    n=ruido(5); 
    for x in range(0,W):
        for z in range(0,D):
            a,b=x-OX,z-OZ
            t=min(1,max(0,(abs(a-50)-15-(n(x,3,z,6)-.5)*3)/4)); zf=62+16*t
            if b>zf: continue
            dx=max(6-a,a-94,0); dz=max(6-b,0); d=math.hypot(dx,dz); fr=zf-b
            h=H+3+(n(x,1,z,14)-.5)*9-(d**1.25)*1.25
            if 0<=fr<9: h=min(h,H-3+fr*1.0+(n(x,2,z,5)-.5)*5) if abs(a-50)>9 else min(h,H)
            if abs(a-50)<8 and 52<=b<=62: h=min(h,H)
            # un poco comida por los lados de la boca, para que no sea un muro
            if h>1: p.cerro[x,z]=max(1,round(h))
def piezas():
    from guarda import pieza,gente,bicho,marca
    q=[cabana(P,1),alta(P2,2),angosta(P3,3),torreon(P,4),cabana(P3,5).espejo(),alta(P,6).espejo()]
    G=dict(casa=[pieza(T,'casa_'+'abcdef'[i],o) for i,o in enumerate(q)])
    for n,o in dict(alcaldia=MC.alcaldia(P2.con(tejado='tendido'),2),taberna=MC.taberna(P,3),copias=MC.copias(P2.con(tejado='tendido'),4),bodega=MC.bodega(P3.con(tejado='tendido'),5),curandera=MC.curandera(P2.con(tejado='tendido'),6),corral=MC.corral(P,4,('sheep','chicken','chicken','chicken'),8,7,'moss_block')).items(): G[n]=[pieza(T,n+'_a',o)]
    G.update(rueda=[marca(T,'rueda_a','taller','mossy_stone_bricks',(1,1,0))],agua=[marca(T,'agua_a','agua','mossy_stone_bricks',(-1,1,0))],berros=[marca(T,'berros_a','huerto','moss_block',(-1,1,0))],plaza=[marca(T,'plaza_a','plaza','stone_bricks',(0,1,0))],banca=[marca(T,'banca_a','estar','stone',(0,1,0))],vigia=[marca(T,'vigia_a','guardia','stone',(0,1,0))])
    gente(T,'jungle'); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat'); return G
def plano(id='cascada_a',sem=1):
    from plano import Plano
    p=Plano(id,T,W,D,sem,fijo=1,seca=1,agua=15,tope=14,margen=14,orienta='ladera'); p.grupos=piezas(); M={'stone':3,'mossy_cobblestone':3,'andesite':2,'cobblestone':1}
    p.letra('.','libre',muro=M,planta={'fern':3,'grass':4,'moss_carpet':2},brota=.2); p.letra('=','piso',lleno={'mossy_cobblestone':2,'gravel':3,'stone':1,'dirt_path':3},media={'mossy_cobblestone_slab':1,'stone_slab':1},muro=M,baranda='mossy_cobblestone_wall'); p.letra('s','piso',lleno={'stone':2,'moss_block':1,'mossy_cobblestone':2},muro=M); p.letra(' ','nada')
    b=p.zona('patio',[(x+OX,z+OZ) for x in range(34,67) for z in range(63,90) if abs(x-50)<15 or z>66],'s',quiere=0,pesa=40)
    for n,(x0,z0,x1,z1,h,w) in enumerate(((20,20,80,40,20,6),(4,30,12,50,12,2),(90,30,98,50,12,2),(40,96,60,110,0,6))): 
        i=len(p.zonas); c=p.rect(x0+OX,z0+OZ,x1+OX,z1+OZ); p.zonas.append(dict(n='monte',c=c,quiere=h,pesa=w,suelta=True))
    perfil(p)
    for pref,o in(('cueva_a',cueva(sem)),('caida_a',fuera(sem))):
        for n,x,y,z in o.tajadas(T,pref): p.solares.append(dict(de=[n],x=x+OX,z=z+OZ,g=0,n=b,**({'dy':y} if y else {})))
    f=lambda n,x,z,g,dy=0:p.solares.append(dict(de=n if n=='casa' else p.grupos[n],x=x+OX,z=z+OZ,g=g,n=b,**({'dy':dy} if dy else {})))
    f('casa',18,24,0,4); f('casa',33,24,0,4); f('alcaldia',64,24,0,4) if False else f('casa',63,24,0,4); f('casa',79,24,0,4)
    f('alcaldia',24,38,3); f('taberna',30,53,3) if False else f('copias',22,50,3); 0
    f('bodega',79,33,1); f('taberna',27,61,3); f('curandera',73,58,1); f('corral',88,63,2)
    f('rueda',56,42,0); f('agua',48,29,0); f('berros',76,42,0); f('plaza',40,45,0); f('banca',36,54,0); f('vigia',60,60,0)
    p.calle([(36+OX,89+OZ),(34+OX,96+OZ),(38+OX,106+OZ),(36+OX,118+OZ)],3); p.calle([(64+OX,89+OZ),(67+OX,96+OZ),(62+OX,106+OZ),(38+OX,107+OZ)],3)
    p.gente=[['aldeano',x+OX,z+OZ] for x,z in((36,41),(38,46),(42,46),(44,41),(33,48),(62,48),(66,44),(60,52),(30,34),(66,32),(46,52),(54,52),(36,36))]+[['gente/golem',44+OX,50+OZ],['gente/gato',34+OX,44+OZ]]
    return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe(),'sin calle:',p.sueltos())
    return r
