"""Los palafitos: una aldea parada sobre el agua. La lluvia de los techos se guarda en barricas; el huerto flota y todo da al muelle del mercado."""
from comun import *
from caleta import bote
T='palafitos'
P=Pal(base=['mangrove_planks','stripped_mangrove_wood[axis=y]'],muro=['stripped_mangrove_wood[axis=y]','mangrove_planks'],poste='mangrove_log',viga='mangrove_log',piso='spruce_planks',techo='spruce',techo2='dark_oak',borde='dark_oak',cumbre='spruce',puerta='mangrove',valla='mangrove_fence',tapa='mangrove',cama='green',tejado='empinado',flor=['potted_blue_orchid','potted_fern','potted_mangrove_propagule'],hum=['mud_bricks'])
P2=P.con(muro=['packed_mud','mud_bricks','packed_mud'],poste='stripped_dark_oak_log',viga='stripped_dark_oak_log',techo='dark_oak',techo2='mangrove',cumbre='dark_oak',cama='lime',tejado='tendido')
P3=P.con(muro=['spruce_planks','stripped_spruce_wood[axis=y]'],poste='dark_oak_log',viga='dark_oak_log',techo='mangrove',techo2='mangrove',cumbre='mangrove',cama='brown',tejado='llano')
TAB=['spruce_planks','spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]','dark_oak_planks']
def barricas(o):
    """en dos esquinas, la barrica que junta lo que baja del techo"""
    f=o.meta['frente']; X=[k[0] for k in o.v if k[1]==1]; Z=[k[2] for k in o.v if k[1]==1]
    for x in(min(X)-1,max(X)+1):
        z=f[2]-3
        if o.g(x,1,z) is None and o.g(x-(1 if x>0 else -1),1,z) not in(None,AIRE): o.p(x,1,z,tonel() if x<3 else 'water_cauldron[level=3]'); o.p(x,2,z,tapa('mangrove','north',False)) if x<3 else 0
    return o
def mercado(s=1):
    """el muelle del mercado: puestos con toldo, botes atracados por los tres lados y escalones hasta el agua"""
    o=Casa(P,s)
    for x in range(-13,14):
        for z in range(0,17):
            o.p(x,0,z,TAB); [o.p(x,y,z,AIRE) for y in range(1,5)]
            if x%4==1 and z%4==0: [o.p(x,-y,z,'mangrove_log[axis=y]') for y in range(1,5)]
    for x in range(-13,14):
        if abs(x)>2: o.p(x,1,16,valla('mangrove_fence')) if x%5 else (o.p(x,1,16,'mangrove_log[axis=y]'),o.p(x,2,16,farol()))
    for z in range(1,16):
        for x in(-13,13): 
            if not 6<z<11: o.p(x,1,z,valla('mangrove_fence'))
    # bajadas al agua
    for i in range(3):
        for x in(-2,-1,0,1,2): o.p(x,-i,17+i,esc('spruce','north')); o.p(x,-i-1,17+i,'spruce_planks')
    for lado in(-1,1):
        for i in range(3):
            for z in(7,8,9,10): x=lado*(14+i); o.p(x,-i,z,esc('spruce','east' if lado<0 else 'west')); o.p(x,-i-1,z,'spruce_planks')
    C=(('red','white'),('green','white'),('yellow','white'),('light_blue','white'))
    for i,(x,z) in enumerate(((-10,3),(-4,3),(4,3),(10,3))):
        for a in(-2,2): 
            for b in(-1,1): [o.p(x+a,y,z+b,valla('mangrove_fence')) for y in(1,2,3)]
        for a in range(-2,3):
            for b in range(-2,3): o.p(x+a,4 if abs(b)<2 else 4,z+b,C[i][(a+2)%2]+'_wool') if abs(b)<2 else 0
        for a in(-1,0,1): o.p(x+a,1,z+1,[tonel(),'composter[level=6]',tonel()][a+1]); 
        o.p(x,1,z-1,tonel('south')); o.p(x+1,2,z+1,['potted_red_mushroom','potted_blue_orchid','melon','potted_fern'][i] if i!=2 else 'potted_bamboo'); o.p(x-1,3,z,farol(True))
    bote(o,-19,-4,4,9,'spruce','green'); bote(o,19,-4,3,8,'oak'); bote(o,-6,-4,19,9,'mangrove','red'); bote(o,8,-4,20,8,'spruce')
    [o.p(x,1,12,tonel()) for x in(-11,-10,11)]; o.p(-11,2,12,tonel('south')); o.meta.update(es='comida',frente=(0,0,-1),punto=(0,1,6)); return o
def flotante(s=1):
    """huerto flotante: bateas de tierra amarradas a estacas, el agua les entra por los lados"""
    o=Casa(P,s); q=random.Random(s)
    for i in range(4):   # peldanos desde la pasarela: baja tres
        for x in(-1,0,1): (i<3) and (o.p(x,-i,-i,esc('spruce','south')),o.p(x,-i-1,-i,'spruce_planks'))
    for z in range(-15,-2):
        for x in(-1,0,1): o.p(x,-3,z,TAB); [o.p(x,y,z,AIRE) for y in(-2,-1,0)] if z<-3 else 0
    for k,(cx,c) in enumerate(((-5,'potatoes'),(5,'carrots'))):
        for z0 in(-14,-9):
            for x in range(cx-3,cx+4):
                for z in range(z0,z0+5):
                    b=x in(cx-3,cx+3) or z in(z0,z0+4)
                    if b: o.p(x,-3,z,'stripped_mangrove_wood[axis=x]' if z in(z0,z0+4) else 'stripped_mangrove_wood[axis=z]')
                    elif x==cx: o.p(x,-3,z,AGUA); o.p(x,-4,z,'mangrove_planks')
                    else: o.p(x,-3,z,'farmland[moisture=7]'); o.p(x,-4,z,'dirt'); o.p(x,-2,z,f'{c if z0==-9 else ("beetroots" if k else "wheat")}[age={q.randint(1,3) if (z0!=-9 and k) else q.randint(3,7)}]')
            for x in(cx-3,cx+3): [o.p(x,y,z0,'mangrove_log[axis=y]') for y in(-4,-3,-2)]
        o.p(cx-(2 if cx>0 else -2) - (1 if cx>0 else -1)*0,-3,-12,o.g(cx-(2 if cx>0 else -2),-3,-12) or TAB)
    for x in(-2,2): o.p(x,-3,-7,TAB); o.p(x,-3,-12,TAB)
    o.p(1,-2,-15,valla('mangrove_fence')); o.p(1,-1,-15,farol()); o.p(-1,-2,-15,'composter[level=4]'); o.meta.update(es='huerto',frente=(0,0,1),punto=(0,-2,-8),huella=1); return o
def cisterna(s=1):
    """la casa de las barricas: techo grande, canales y toneles llenos; de aqui se toma el agua dulce"""
    o=Casa(P3,s); o.f(-5,0,-4,5,0,4,TAB)
    for x in(-5,0,5):
        for z in(-4,4): [o.p(x,y,z,'dark_oak_log[axis=y]') for y in(1,2,3,4)]
    for i in range(6):
        for x in range(-6,7): 
            for z in(-5+i,5-i): o.p(x,8-i if False else 5+i//1 if i<5 else 9,z,esc('mangrove','south' if z<0 else 'north')) if i<5 else 0
    for x in range(-6,7): o.p(x,10,0,losa('mangrove')); o.p(x,9,0,'mangrove_planks')
    for x in(-5,5):
        for z in range(-3,4):
            for y in range(5,9): 
                if abs(z)<=8-y+1 and o.g(x,y,z) is None: o.p(x,y,z,'spruce_planks')
    for z in(-6,6): [o.p(x,4,z,tapa('mangrove','north' if z<0 else 'south',False,'top')) for x in range(-6,7)]
    for x in(-6,6): [o.p(x,y,-6,cadena()) for y in(2,3)]; o.p(x,1,-6,'water_cauldron[level=3]'); o.p(x,0,-6,TAB); o.p(x,0,-5,TAB)
    for x in range(-4,5):
        for y in((1,2) if x%2==0 else (1,)): o.p(x,y,-3,tonel('south' if y==1 else 'up'))
    for x in(-3,-2,2,3): o.p(x,1,0,'water_cauldron[level=3]')
    o.p(-1,0,0,AGUA); o.p(0,0,0,AGUA); o.p(1,0,0,AGUA); [o.p(x,-1,0,'mangrove_planks') for x in(-1,0,1)]; [o.p(x,0,z,'stripped_mangrove_wood[axis=x]') for x in(-2,-1,0,1,2) for z in(-1,1)]
    o.luz(-3,3,2) if False else o.p(-3,4,4,farol(True)); o.p(-3,5,4,'mangrove_planks'); o.p(3,4,4,farol(True)); o.p(3,5,4,'mangrove_planks'); o.meta.update(es='agua',frente=(0,0,5),punto=(0,1,2)); return o
def mimbre(s=1):
    """el taller de greda y mimbre"""
    o=MC.bodega(P2,s)
    for k in list(o.v):
        if nom(o.v[k]) in('hay_block','spruce_log','composter'): o.p(*k,AIRE if 0<k[0]<10 and 0<k[2]<7 else None)
    o.p(4,1,1,'loom[facing=south]'); o.p(6,1,1,'loom[facing=south]'); o.p(5,1,1,'clay'); o.p(8,1,4,'cauldron'); [o.p(x,1,8,'decorated_pot[cracked=false,facing=south,waterlogged=false]') for x in(1,2,9)]; o.p(9,1,1,'bamboo_block[axis=y]'); o.p(9,2,1,'bamboo_block[axis=y]'); o.meta.update(es='taller',punto=(5,1,3)); return o
def plaza(s=1):
    o=Casa(P,s); o.f(-3,0,-3,3,0,3,TAB); 
    for x in(-2,2):
        for z in(-2,2): [o.p(x,y,z,'mangrove_log[axis=y]') for y in(1,2,3)]
    o.cuatroaguas(-2,-2,2,2,4,vuelo=1); o.p(0,4,0,'mangrove_planks'); o.p(0,3,0,'bell[attachment=ceiling,facing=south,powered=false]'); [o.p(x,1,z,esc('mangrove','west' if x<0 else 'east')) for x in(-2,2) for z in(-1,0,1)]; o.p(-1,3,-2,farol(True)); o.p(1,3,2,farol(True)); o.p(-1,4,-2,'mangrove_planks'); o.p(1,4,2,'mangrove_planks'); o.meta.update(es='plaza',frente=(0,0,4),punto=(0,1,2)); return o
def corro(s=1):
    """una tarima baja con sombra de ramas, bancas y vista al agua"""
    o=Casa(P,s); o.f(-3,0,-3,3,0,3,TAB)
    for x in(-3,3):
        for z in(-3,3): [o.p(x,y,z,'mangrove_log[axis=y]') for y in(1,2,3)]
    for x in range(-3,4):
        for z in range(-3,4): (x+z)%2==0 and o.p(x,4,z,hoja('mangrove')) or o.p(x,4,z,losa('spruce','top'))
    [o.p(x,1,-2,esc('mangrove','north')) for x in(-1,0,1)]; [o.p(-2,1,z,esc('mangrove','west')) for z in(0,1)]; [o.p(2,1,z,esc('mangrove','east')) for z in(0,1)]; o.p(0,3,0,farol(True)); o.p(0,4,0,'spruce_planks'); o.p(0,1,0,'spruce_carpet' if False else 'moss_carpet')
    o.meta.update(es='estar',frente=(0,0,4),punto=(0,1,2)); return o
def bajada(s=1):
    """de la pasarela al agua o a la orilla"""
    o=Casa(P,s)
    for i in range(5):
        for x in(-1,0,1): o.p(x,-i,i,esc('spruce','north')); o.p(x,-i-1,i,'spruce_planks'); [o.p(x,y,i,AIRE) for y in range(1-i,4-i)]
    for x in(-2,2): [o.p(x,-i+1,i,valla('mangrove_fence')) for i in(0,2,4)]; [o.p(x,y,i,'mangrove_log[axis=y]') for i in(0,4) for y in range(-6,-i+1)]
    o.meta.update(es='plaza',frente=(0,0,-1)); return o
def corral(s=1):
    o=MC.corral(P,s,('chicken','chicken','chicken','pig'),9,8,'packed_mud'); return o
def tarima(p,tab,bajo=5,sin='m'):
    """lo pintado en el plano se vuelve tablas sobre estacas, con baranda donde se acaba"""
    from cueva import Cueva
    o=Cueva(P,1); C={(x,z):p.s[z][x] for z in range(p.D) for x in range(p.W) if p.n[z][x]!=-1 and p.s[z][x]!='x'}
    for (x,z),c in C.items(): o.p(x,0,z,tab)
    X={(x,z) for z in range(p.D) for x in range(p.W) if p.s[z][x]=='x'}
    # la baranda va por fuera, para no angostar el paso
    for x,z in {(x+a,z+e) for x,z in C for a in(-1,0,1) for e in(-1,0,1)}-set(C):
        if (x,z) in X or any((x+a,z+e) in C and C[x+a,z+e]=='m' for a in(-1,0,1) for e in(-1,0,1)): continue
        o.p(x,0,z,'stripped_mangrove_wood[axis=x]' if (x+1,z) not in C and (x-1,z) not in C else 'stripped_mangrove_wood[axis=z]'); o.p(x,1,z,valla('mangrove_fence')); (x*7+z*3)%9==0 and o.p(x,2,z,farol())
    for x,y,z in [k for k in o.v if k[1]==0 and k[0]%4==0 and k[2]%4==0]: [o.p(x,-y2,z,'mangrove_log[axis=y]') for y2 in range(1,bajo)]
    return o
def piezas():
    from guarda import pieza
    q=[ele(P,1),larga(P2,2),torreon(P3,3),familia(P3,4),cabana(P2,5),alta(P,6),angosta(P3,7),cabana(P,8).espejo(),alta(P3,9).espejo()]
    q=[barricas(o) for o in q]; L=[pieza(T,'casa_'+'abcdefghi'[i],o) for i,o in enumerate(q)]; G=dict(casa=L,anchas=L[:4],chicas=L[4:])
    for n,o in dict(alcaldia=barricas(MC.alcaldia(P,2)),taberna=MC.taberna(P3,3),copias=barricas(MC.copias(P,4)),bodega=MC.bodega(P3,5),curandera=MC.curandera(P2,6),guardia=MC.guardia(P.con(tejado='llano'),7,9),corral=corral(),mercado=mercado(),flotante=flotante(1),flotante2=flotante(2),cisterna=cisterna(),mimbre=mimbre(),plaza=plaza(),bajada=bajada(),corro=corro()).items(): G[n]=[pieza(T,n+'_a',o,'plaza' if n=='bajada' else None)]
    nacen(T,'swamp'); return G
def plano(id='palafitos_a',sem=1):
    from plano import Plano
    W,D=116,116; p=Plano(id,T,W,D,sem,fijo=1,tope=3,agua=100,orienta='mar',bajo_mar=3,margen=14); p.grupos=piezas(); c=58; p.letra('.','libre'); p.letra('=','piso'); p.letra('s','piso'); p.letra('p','piso'); p.letra('m','piso'); p.letra('x','piso')
    p.pinta('.',p.disco(c,c,56)); pz=p.zona('plaza',p.disco(c,52,9.5),'p',pisa=True); p.pieza('plaza',c,50)
    p.zona('muelle',p.rect(c-22,68,c+22,96),'x'); p.pieza('mercado',c,67,0,n=pz) if p.n[67][c]!=-1 else p.solares.append(dict(de='mercado',x=c,z=67,g=0,n=0))
    p.calle([(c,60),(c,68)],5); p.calle([(c-9,52),(34,56),(14,54)],4); p.calle([(c+9,52),(82,56),(102,53)],4); p.calle([(c,43),(56,28),(59,10)],4); p.calle([(34,56),(31,74),(33,98)],3); p.calle([(82,56),(85,74),(83,98)],3)
    for x,z,g in((12,54,1),(104,53,3),(59,8,2)): 
        p.pinta('m',[(x+a,z+e) for a in(-2,-1,0,1,2) for e in(-1,0,1)],'='); p.solares.append(dict(de='bajada',x=x,z=z,g=g,n=0)) 
    S=casero(p,26); S('cisterna',c-16,38,0); S('alcaldia',c+17,38,0); S('taberna',36,46,0); S('copias',c+14,24,1); S('bodega',c-10,26,3); S('mimbre',96,46,0); S('curandera',28,64,3) if False else S('curandera',20,60,2); S('guardia',62,14,1); S('corral',30,102,3) if False else S('corral',94,60,2); S('flotante',28,84,3,c='x'); S('flotante2',92,82,1,c='x')
    S('corro',44,60,1); S('chicas',22,34,3); S('anchas',44,16,3); S('chicas',92,66,1); S('chicas',36,86,1); S('anchas',94,32,2) if False else S('anchas',86,34,0); S('chicas',14,66,2); S('chicas',74,100,3) if False else S('chicas',84,102,2); S('chicas',74,12,1)
    sol=p.solares; o=tarima(p,TAB); t=o.tajadas(T,'tarima_a'); from plano import Plano as _
    q=Plano(id,T,W,D,sem,**p.extra); q.grupos=p.grupos; b=q.zona('base',[],' ',quiere=0,pesa=0); 
    muestras=[(x,z) for x,z in p.disco(c,c,50) if x%14==0 and z%14==0]
    for k in muestras: q.zonas.append(dict(n='bajo',c=[k],quiere=-2,pesa=1,suelta=True))
    for n,x,y,z in t: q.solares.append(dict(de=[n],x=x,z=z,g=0,n=b,**({'dy':y} if y else {})))
    q.solares+=[dict(a,n=b) for a in sol]; p.dibuja('/tmp/plano_palafitos_t.png')
    q.gente=[['aldeano',c+a,52+e] for a,e in((-6,-2),(6,-2),(-6,2),(6,2),(-4,-5),(4,-5),(-4,5),(4,5),(0,-7),(0,7),(7,0),(-7,0))]+[['aldeano',c+a,80] for a in(-8,0,8)]+[['gente/golem',c,62],['gente/gato',c+3,72],['gente/gato',c-3,74]]
    q.agua_=[(True,x,z) for x,z in p.disco(c,c,44) if x%22==8 and z%22==8]; q.cubre=[]; 
    from guarda import marca
    r=marca(T,'ronda_a','guardia','spruce_planks',(0,1,0)); [q.solares.append(dict(de=[r],x=x,z=z,g=0,n=b)) for x,z in((20,54),(96,54),(59,16),(32,84),(84,86))]
    return q
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe(mar=p.agua_))
    return r
