"""Las islas del viento: islotes unidos por puentes, sobre el mar. La niebla se atrapa en redes y gotea a las canaletas; se pesca con linea larga y se teje lana."""
from cueva import *
import modelos_comunes as MC
from llanura import tendedero,arbol
T='islas'
B=['calcite','polished_andesite','stone_bricks','andesite']
P=Pal(base=B,muro=['calcite','calcite','white_terracotta'],poste='stripped_birch_log',viga='stripped_birch_log',piso='birch_planks',techo='birch',techo2='birch',borde='quartz',cumbre='smooth_quartz',vidrio='light_blue_stained_glass_pane',puerta='birch',valla='birch_fence',tapa='birch',cama='light_blue',tejado='empinado',flor=['potted_azure_bluet','potted_white_tulip','potted_oxeye_daisy'],hum=['stone_bricks','andesite'])
P2=P.con(muro=['light_blue_terracotta','light_gray_wool','light_blue_terracotta'],techo='quartz',techo2='quartz',cumbre='quartz',borde='birch',cama='white',tejado='cuatro')
P3=P.con(muro=['white_wool','white_wool','calcite'],poste='birch_log',viga='birch_log',techo='prismarine_brick',techo2='prismarine',cumbre='prismarine_brick',borde='birch',cama='cyan',tejado='tendido')
def molino(s=1):
    """el molino de redes: torre blanca con ocho velas y, alrededor, los bastidores donde se queda la niebla"""
    o=Casa(P,s); H=13
    for y in range(0,H+1):
        r=4.8-(y/H)*1.5
        for x in range(-5,6):
            for z in range(-5,6):
                d=math.hypot(x,z)
                if d<=r: o.p(x,y,z,(B if y<2 else 'light_blue_terracotta' if y%5==0 else ['calcite','calcite','white_terracotta']) if d>r-1.2 else (P.piso if y in(0,5) else AIRE))
    o.escalera(-2,2,0,5,'north'); [o.p(-2,5,z,AIRE) for z in(-1,0,1,2)]; o.p(-2,5,-2,esc('birch','north'))
    o.cono(0,0,4.6,H+1,6,mat=['birch_planks','birch_planks','smooth_quartz'],tapa_=valla('birch_fence'))
    cy,Z=H-1,5
    for z in range(-1,Z+1): o.p(0,cy,z,'stripped_birch_log[axis=z]')
    for k in range(8):
        a=k*math.pi/4
        for t in range(1,9):
            x,y=round(math.cos(a)*t),cy+round(math.sin(a)*t); o.p(x,y,Z+1,valla('birch_fence')) if (x,y,Z+1) not in o.v else 0
            if t>3: 
                x2,y2=round(math.cos(a)*t-math.sin(a)*1.2),cy+round(math.sin(a)*t+math.cos(a)*1.2)
                if o.g(x2,y2,Z+1) is None: o.p(x2,y2,Z+1,'white_wool' if k%2 else 'light_blue_wool')
    o.p(0,cy,Z+1,'stripped_birch_log[axis=z]'); z=max(k[2] for k in o.v if k[0]==0 and k[1]==2 and k[2]<6); o.entrada(0,z); o.p(2,1,-2,'loom[facing=south]'); o.p(-1,1,-3,'loom[facing=south]'); o.p(1,1,-3,tonel()); [o.p(a,y,b,valla('light_blue_stained_glass_pane')) for a,b in((4,0),(-4,0),(0,-4)) for y in(2,3) if o.g(a,y,b)]; o.luz(1,4,1); o.luz(0,9,0); o.cuarto(-1,1,-3,2,4,2,'trabajar')
    # bastidores con red y canaleta al pie
    for sx in(-1,1):
        x0=sx*9
        for z in range(-6,7): 
            for y in range(1,8):
                if z in(-6,0,6): o.p(x0,y,z,'stripped_birch_log[axis=y]')
                elif y==7: o.p(x0,y,z,'stripped_birch_log[axis=z]')
                elif y>=3: o.p(x0,y,z,'cobweb' if (y+z)%2 else valla('white_stained_glass_pane'))
            o.p(x0,0,z,AGUA); o.p(x0,-1,z,'stone'); [o.p(x0+a,0,z,'polished_andesite') for a in(-1,1)]
        for z in(-7,7): o.p(x0,0,z,'polished_andesite')
        o.p(x0-sx,1,3,'water_cauldron[level=3]'); o.p(x0-sx,1,-3,tonel())
    o.meta.update(es='agua',frente=(0,0,7),punto=(7,1,0)); o.p(0,0,6,'polished_andesite') if o.g(0,0,6) is None else 0; return o
def pesca(s=1):
    """muelle al vacio: cabrias con linea larga que llega hasta el mar"""
    o=Casa(P,s); o.f(-4,0,-8,4,0,0,['birch_planks','birch_planks','stripped_birch_wood[axis=x]'])
    for x in range(-4,5):
        for z in range(-8,1): (abs(x)==4 or z==-8) and x not in(-2,2) and o.p(x,1,z,valla('birch_fence'))
    for x in(-2,2): 
        o.p(x,1,-7,'stripped_birch_log[axis=y]'); o.p(x,2,-7,'stripped_birch_log[axis=y]'); o.p(x,3,-7,'stripped_birch_log[axis=z]'); [o.p(x,3,z,valla('birch_fence')) for z in(-8,-9,-10,-11)]; [o.p(x,y,-11,cadena()) for y in range(-22,3)]; o.p(x,1,-8,valla('birch_fence')); o.p(x,-23,-11,farol(True))
    for x in(-3,3): 
        for z in(-1,-4): [o.p(x,y,z,'birch_log[axis=y]') for y in(1,2,3)]
    for x in range(-4,5):
        for z in range(-5,1): o.p(x,4,z,losa('birch') if abs(x)<4 else losa('quartz'))
    [o.p(x,y,z,AIRE) for x in(-1,0,1) for y in(1,2,3) for z in(-1,0,1)]
    o.p(-3,1,-2,tonel()); o.p(-3,1,-3,tonel()); o.p(-3,2,-2,tonel('south')); o.p(3,1,-2,'smoker[facing=west,lit=true]'); o.p(3,1,-3,'dried_kelp_block'); o.p(0,3,-2,farol(True)); o.meta.update(es='comida',frente=(0,0,1),punto=(0,1,-6),huella=1); return o
def telar(s=1):
    o=MC.bodega(P2,s)
    for k in list(o.v):
        if nom(o.v[k]) in('hay_block','spruce_log','composter') or nom(o.v[k])=='barrel' and k[0]<4: o.p(*k,AIRE if 0<k[0]<10 and 0<k[2]<7 else None)
    [o.p(x,1,1,'loom[facing=south]') for x in(2,4)]; [o.p(1,y,z,('white_wool','light_blue_wool','light_gray_wool')[(y+z)%3]) for y in(1,2) for z in(1,2)]; o.p(6,1,1,'cartography_table'); o.meta.update(es='taller',punto=(5,1,3)); return o
def ovejas(s=1): return MC.corral(P,s,('sheep','sheep','sheep','chicken'),10,8)
def plaza(s=1):
    o=Casa(P,s); o.f(-2,0,-2,2,0,2,['polished_andesite','smooth_quartz','calcite'])
    for x in(-2,2): [o.p(x,y,0,'quartz_pillar[axis=y]') for y in(1,2,3,4)]
    o.f(-3,5,0,3,5,0,'smooth_quartz'); o.p(0,4,0,'bell[attachment=ceiling,facing=south,powered=false]'); [o.p(x,6,0,losa('smooth_quartz')) for x in(-1,0,1)]; o.p(0,7,0,'lightning_rod[facing=up,powered=false,waterlogged=false]'); o.p(0,6,0,'smooth_quartz'); [o.p(x,4,0,farol(True)) for x in(-3,3)]; [o.p(x,1,-2,esc('birch','north')) for x in(-1,0,1)]; o.meta.update(es='plaza',frente=(0,0,3),punto=(0,1,1)); return o
_p=lambda R,a:(round(66+R*math.cos(math.radians(a))),round(66+R*math.sin(math.radians(a))))
C=(66,66,0,21)
# islotes: x,z,alto,radio,lo que lleva: (pieza, dx, dz de la puerta, giro)
I=[(*_p(46,a),h,r,L) for a,h,r,L in((-90,5,14,[('molino',0,6,0)]),(-38,3,13,[('casa',-7,-3,3) if False else ('casa',-1,9,0),('casa',9,3,3) if False else ('ropa',8,2,0)]),(14,6,14,[('taberna',-8,3,1)]),(66,-3,13,[('huerto',-3,-8,2)]),(118,2,13,[('ovejas',4,-8,2),('bodega',-1,11,0)]),(166,-2,13,[('casa',8,2,3),('pesca',-10,4,3)]),(218,6,13,[('copias',7,2,3)]))]
def isla(o,cx,cz,y,r,sem,fondo=None):
    n=ruido(sem); q=random.Random(sem); fondo=fondo or r*1.05; S={}
    for x in range(cx-r-2,cx+r+3):
        for z in range(cz-r-2,cz+r+3):
            d=math.hypot(x-cx,z-cz)/(r*(1+(n(x,0,z,6)-.5)*.22))
            if d>1: continue
            S[x,z]=d; o.p(x,y,z,'grass_block[snowy=false]'); pr_=int(fondo*(1-d**1.5)*(1+(n(x,5,z,4)-.5)*.5)+1.5)
            for k in range(1,pr_+1): o.p(x,y-k,z,'dirt' if k<3 else q.choice(['stone','stone','andesite','calcite','tuff'] if n(x,k,z,5)>.45 else ['calcite','stone','diorite']))
            if pr_<4 and q.random()<.25: o.p(x,y-pr_-1,z,'hanging_roots[waterlogged=false]')
    for x,z in S:
        if any((x+a,z+b) not in S for a,b in((1,0),(-1,0),(0,1),(0,-1))): o.p(x,y+1,z,valla('birch_fence'))
    return S
def puente(o,a,b,w=1.6,m='birch',tierra=lambda x,z:False):
    (x0,z0,h0,r0),(x1,z1,h1,r1)=a[:4],b[:4]; L=math.hypot(x1-x0,z1-z0); ux,uz=(x1-x0)/L,(z1-z0)/L; s0,s1=r0-3,L-r1+3; assert abs(h1-h0)<=(s1-s0-4)*.5,(a[:4],b[:4],s1-s0)
    for x in range(int(min(x0,x1))-3,int(max(x0,x1))+4):
        for z in range(int(min(z0,z1))-3,int(max(z0,z1))+4):
            t=(x-x0)*ux+(z-z0)*uz; d=abs(-(x-x0)*uz+(z-z0)*ux)
            if not(s0<=t<=s1) or d>w+1: continue
            f=min(1,max(0,(t-s0-3)/(s1-s0-6))); h2=round(2*(h0+1+(h1-h0)*f)); S=h2//2; T_=tierra(x,z)
            if d<=w: 
                for y in range(S+(h2%2),S+4):
                    if (o.g(x,y,z) or '').endswith(('fence[east=false,north=false,south=false,waterlogged=false,west=false]',)) : o.p(x,y,z,AIRE)
                if not T_: o.p(x,S if h2%2 else S-1,z,losa(m,'bottom' if h2%2 else 'top'))
                else: o.p(x,S-1,z,'dirt_path') if o.g(x,S-1,z) else 0
            elif not T_: y=S if h2%2 else S-1; o.p(x,y,z,tronco('stripped_birch_wood','x' if abs(ux)>abs(uz) else 'z')); o.p(x,y+1,z,valla('birch_fence')); int(t)%8==4 and o.p(x,y+2,z,farol())
def base(sem=1):
    o=Cueva(P,sem); cx,cz,y0,r0=C; q=random.Random(sem); S={}
    for i,(x,z,h,r,L) in enumerate(I): S.update({k:h for k in isla(o,x,z,h,r,20+i)})
    S0=isla(o,cx,cz,0,r0,7,26); S.update({k:0 for k in S0}); t=lambda x,z:(x,z) in S
    for k in I: puente(o,(cx,cz,0,r0),k,1.6,tierra=t)
    for i in(1,2,3,4,5): puente(o,I[i],I[i+1],1.1,tierra=t) if abs(I[i][2]-I[i+1][2])<4.5 else 0
    # caminos y plaza
    for x,z in S0:
        d=math.hypot(x-cx,z-cz)
        if d<7: o.p(x,0,z,['polished_andesite','smooth_stone','calcite','dirt_path'])
    # la columna que sube desde el mar, dentro de un tubo de vidrio, y el muelle abajo
    tx,tz=cx,cz+r0+4; Y0=-44
    for y in range(Y0-3,1):
        for a in(-1,0,1):
            for b in(-1,0,1): o.p(tx+a,y,tz+b,('glass' if (a and b)==0 or True else 0) if a or b else ('soul_sand' if y==Y0-3 else 'bubble_column[drag=false]'))
        if y%8==0: [o.p(tx+a,y,tz+b,'stripped_birch_wood[axis=y]') for a in(-1,1) for b in(-1,1)]
    o.puerta(tx,Y0+1,tz+1,'birch')
    o.p(tx,1,tz,None); o.p(tx,0,tz,AGUA)
    for x in range(tx-3,tx+4):
        for z in range(tz-6,tz+3): 
            if (x,z) not in S0 and not(abs(x-tx)<2 and abs(z-tz)<2): o.p(x,0,z,'birch_planks'); (abs(x-tx)==3 or z==tz+2) and o.p(x,1,z,valla('birch_fence'))
    for x in range(tx-1,tx+2):
        for z in range(tz-9,tz-1): (o.g(x,1,z) or '').startswith('birch_fence') and o.p(x,1,z,None)
    for x in range(tx-5,tx+6):
        for z in range(tz+2,tz+12): 
            o.p(x,Y0,z,['birch_planks','spruce_planks','birch_planks']); [o.p(x,y,z,AIRE) for y in(Y0+1,Y0+2,Y0+3)]
            (abs(x-tx)==5 or z==tz+11) and abs(x-tx)>1 and o.p(x,Y0+1,z,valla('birch_fence')); (x-tx) in(-5,0,5) and (z-tz) in(2,6,11) and [o.p(x,Y0-k,z,'birch_log[axis=y]') for k in range(1,5)]
    for i in range(3): [o.p(x,Y0-i,tz+12+i,esc('birch','north')) for x in range(tx-1,tx+2)]
    for x in(-5,5): o.p(tx+x,Y0+2,tz+11,farol()); o.p(tx+x,Y0+2,tz+2,farol())
    # la bajada: una hebra de agua que cae al mar desde la isla grande
    wx,wz=max((k for k in S0 if k[1]==cz+6),key=lambda k:k[0]); 
    for x in range(wx-5,wx+2): o.p(x,0,wz,AGUA); [o.p(x,-1,wz,'stone')]; [o.p(x,0,wz+a,o.g(x,0,wz+a) or 'grass_block[snowy=false]') for a in(-1,1)]; [o.p(x,-1,wz+a,o.g(x,-1,wz+a) or 'dirt') for a in(-1,1)]; o.p(x,1,wz,None)
    [o.p(wx+2,y,wz,'water[level=8]') for y in range(Y0-1,1)]; o.p(wx+1,1,wz,None); [o.p(wx+1,1,wz+a,valla('birch_fence')) for a in(-1,1)]
    for x,z,h in((cx-12,cz+8,0),(cx+11,cz-9,0),(I[1][0]+7,I[1][1]-6,I[1][2]),(I[5][0]-6,I[5][1]-6,I[5][2]),(I[3][0]+8,I[3][1]+5,I[3][2])):
        if o.g(x,h,z) and o.g(x,h+1,z) is None: a=arbol('birch',5,2.4,x); [o.si(x+i,h+1+j,z+k,b) for (i,j,k),b in a.v.items()]
    # restos de islas chicas que flotan alrededor: solo piedra y pasto, para mirar
    for x,z,h,r in((20,20,10,4),(110,24,-6,4),(118,104,9,5),(18,112,4,4)): 
        S1=isla(o,x,z,h,r,x,r*1.6); [o.p(a,h+1,b,None) for a,b in S1]
    for (x,z),h in S.items():
        if o.g(x,h,z)=='grass_block[snowy=false]' and o.g(x,h+1,z) is None and q.random()<.28: o.p(x,h+1,z,q.choice(['grass','grass','grass','azure_bluet','oxeye_daisy','white_tulip','cornflower']))
    for a in range(0,360,60):
        x,z=round(cx+8.4*math.cos(math.radians(a+30))),round(cz+8.4*math.sin(math.radians(a+30))); o.p(x,1,z,valla('birch_fence')); o.p(x,2,z,farol())
    return o
def piezas():
    from guarda import pieza,marca
    from comun import nacen
    q=[ele(P,1),alta(P2,2),ele(P3,3).espejo(),torreon(P,4),alta(P3,5).espejo(),angosta(P2,6)]
    L=[pieza(T,'casa_'+'abcdef'[i],o) for i,o in enumerate(q)]; G=dict(casa=L)
    for n,o in dict(alcaldia=MC.alcaldia(P2,2),taberna=MC.taberna(P3,3),copias=MC.copias(P,4),bodega=MC.bodega(P3,5),curandera=MC.curandera(P,6),molino=molino(),pesca=pesca(),telar=telar(),ovejas=ovejas(),plaza=plaza(),huerto=MC.huerto(P,2,13,9,('potatoes','wheat')),descanso=MC.descanso(P,3,'birch')).items(): G[n]=[pieza(T,n+'_a',o)]
    G['ronda']=[marca(T,'ronda_a','guardia','polished_andesite',(0,1,0))]; G['estar']=[marca(T,'estar_a','estar','polished_andesite',(0,1,0))]; nacen(T,'plains'); return G
def plano(id='islas_a',sem=1):
    from plano import Plano
    W=D=132; p=Plano(id,T,W,D,sem,fijo=1,tope=30,agua=100,orienta='mar',bajo_mar=46,margen=2); p.grupos=piezas(); b=p.zona('aire',[],' ',quiere=0,pesa=0); cx,cz,_,r=C; Q=list(p.solares)
    f=lambda n,x,z,g,dy=0:p.solares.append(dict(de=n if n=='casa' else p.grupos[n],x=x,z=z,g=g,n=b,**({'dy':dy} if dy else {})))
    L=[('alcaldia',cx-8,cz-7,0),('casa',cx+12,cz-7,0) if False else ('telar',cx+9,cz-7,0),('curandera',cx-9,cz+4,3),('bodega',cx+14,cz+3,1) if False else ('casa',cx+8,cz+9,1)]
    for n,x,z,g in L: f(n,x,z,g)
    f('plaza',cx,cz+2,0); f('descanso',cx-13,cz-1,0) if False else None; f('estar',cx+3,cz-3,0); [f('ronda',*k) for k in((cx+4,cz+4,0),(cx-6,cz+1,0),(cx+1,cz-6,0),(cx+5,cz-1,0))]
    for x,z,h,r_,ls in I:
        for n,a,c,g in ls:
            if n!='ropa': f(n,x+a,z+c,g,h)
    o=base(sem); 
    sol=p.solares; p.solares=[dict(de=[n],x=x,z=z,g=0,n=b,**({'dy':y} if y else {})) for n,x,y,z in o.tajadas(T,'isla_a')]+sol
    p.agua_=[(True,x,z) for x in range(16,130,24) for z in range(16,130,24)]
    p.gente=[['aldeano',cx+a,cz+c] for a,c in((5,0),(-5,0),(4,4),(-4,4),(3,-5),(-3,-5),(6,3),(-6,3),(0,6),(1,-4),(-2,6),(2,7))]+[['gente/golem',cx-6,cz-2],['gente/gato',cx+3,cz+6]]
    return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe(mar=p.agua_))
    return r
