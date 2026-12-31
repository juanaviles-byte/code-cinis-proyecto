"""Las copas: plataformas a distinta altura, unidas por puentes. Hojas grandes juntan el rocio, las canaletas lo llevan; se vive de la miel, la fruta y el cacao."""
from cueva import *
import modelos_comunes as MC
T='copas'
MUR=['stripped_spruce_log[axis=y]','spruce_log[axis=y]','stripped_spruce_log[axis=y]']; TEC=['dark_oak_planks','dark_oak_planks','dark_oak_planks','spruce_planks','dark_oak_wood[axis=y]','dark_oak_planks','spruce_planks','moss_block']
P=Pal(base=['spruce_log[axis=y]'],muro=MUR,poste='dark_oak_log',viga='dark_oak_log',piso='spruce_planks',techo='dark_oak',borde='spruce',cumbre='dark_oak',puerta='spruce',valla='spruce_fence',tapa='spruce',cama='green',flor=['potted_fern','potted_jungle_sapling','potted_azalea_bush'],vidrio='lime_stained_glass_pane')
P2=P.con(muro=['stripped_jungle_log[axis=y]','jungle_log[axis=y]','stripped_jungle_log[axis=y]'],vidrio='yellow_stained_glass_pane',puerta='jungle',tapa='jungle',cama='yellow')
P3=P.con(muro=['stripped_dark_oak_log[axis=y]','stripped_bamboo_block[axis=y]','stripped_dark_oak_log[axis=y]'],vidrio='glass_pane',puerta='dark_oak',cama='lime')
HJ=['jungle','oak','jungle','azalea']
class Choza(Casa):
    def redonda(s,cx,cz,r,y0,alto,piso=True):
        for y in range(y0,y0+alto+1):
            for x in range(math.floor(cx-r),math.ceil(cx+r)+1):
                for z in range(math.floor(cz-r),math.ceil(cz+r)+1):
                    d=math.hypot(x-cx,z-cz)
                    if d>r: continue
                    b=d>r-1.15
                    if y==y0: s.p(x,y,z,'dark_oak_log[axis=y]' if b else s.P.piso)
                    else: s.p(x,y,z,s.P.muro[(x+z)%2] if b else AIRE)
                    if b and y==y0+alto: s.p(x,y,z,s.P.poste+'[axis=y]')
    def punta(s,cx,cz,r,y,H,curva=.9,hojas=.35):
        t=s.cono(cx,cz,r+1.4,y,H,mat=TEC,curva=curva,tapa_=valla('spruce_fence'))
        for x in range(math.floor(cx-r-3),math.ceil(cx+r)+4):
            for z in range(math.floor(cz-r-3),math.ceil(cz+r)+4):
                if (s.g(x,y,z) in TEC) and s.g(x,y-1,z) is None and s.R.random()<hojas and not(abs(x-cx)<2 and z>cz): s.p(x,y-1,z,hoja(s.R.choice(['jungle','oak'])))
        return t
    def abre(s,cx,cz,y,cara='south'):
        a,b=DX[cara]; k=max(i for i in range(1,14) if s.g(cx+a*i,y+2,cz+b*i) not in(None,AIRE)); x,z=cx+a*k,cz+b*k; s.puerta(x,y+1,z,s.P.puerta,OPU[cara])
        for q in(1,2): 
            if s.g(x+a,y+q,z+b) is not None: s.p(x+a,y+q,z+b,None)
        lx,lz=(1,0) if b else (0,1)
        if s.g(x+lx,y+2,z+lz) and s.g(x+a+lx,y+2,z+b+lz) is None and s.g(x+lx,y+2,z+lz)!=AIRE: s.p(x+a+lx,y+2,z+b+lz,antorcha(cara))
        s.meta.setdefault('frente',(x+a,y,z+b)); return x,z
    def mira(s,cx,cz,y,lados='wen',alto=2):
        for c in lados:
            d=dict(w='west',e='east',n='north',s='south')[c]; a,b=DX[d]; k=max((i for i in range(1,14) if s.g(cx+a*i,y,cz+b*i) not in(None,AIRE)),default=None)
            if k is None: continue
            for q in range(alto): s.p(cx+a*k,y+q,cz+b*k,valla(s.P.vidrio))
            s.si(cx+a*(k+1),y-1,cz+b*(k+1),tapa(s.P.tapa,d,False,'top')); s.g(cx+a*(k+1),y,cz+b*(k+1)) is None and s.p(cx+a*(k+1),y,cz+b*(k+1),s.P.flor)
def chica(P_=P,sem=1):
    o=Choza(P_,sem); o.redonda(0,0,4.3,0,4); o.punta(0,0,4.3,5,6); o.abre(0,0,0); o.mira(0,0,2); o.camas([(-2,1,0,'north'),(2,1,0,'north')]); o.luz(0,4,0); o.cuarto(-3,1,-3,3,4,3,'dormir'); return o
def altillo(P_=P,sem=1):
    o=Choza(P_,sem); o.redonda(0,0,5.3,0,4); o.redonda(0,0,5.3,4,3) ; o.disco_ if False else None; o.punta(0,0,5.3,8,7.5); o.escalera(3,2,0,4,'north'); [o.p(3,4,z,AIRE) for z in(0,1,2)]; o.p(2,5,1,valla('spruce_fence')); o.p(2,5,2,valla('spruce_fence')); o.p(2,5,0,valla('spruce_fence')); o.abre(0,0,0); o.mira(0,0,2,'wn'); o.mira(0,0,6,'wns',1); o.camas([(-3,5,1,'north'),(-1,5,-2,'north')]); o.luz(-1,3,0); o.luz(0,8,0); o.cuarto(-3,1,-3,3,3,3,'estar'); o.cuarto(-4,5,-3,2,8,3,'dormir'); return o
def gemela(P_=P,sem=1):
    o=Choza(P_,sem); o.redonda(8,-1,3.6,0,3); o.redonda(0,0,4.3,0,4); 
    for x in range(3,6):
        for z in(-2,-1,0,1): 
            b=z in(-2,1); o.p(x,0,z,P_.piso); [o.p(x,y,z,(MUR if b else AIRE)) for y in(1,2,3)]; o.p(x,4,z,'dark_oak_planks')
    o.punta(8,-1,3.6,4,4.5); o.punta(0,0,4.3,5,6.4); [o.p(x,y,z,AIRE) for x in(3,4,5) for z in(-1,0) for y in(1,2,3)]; o.abre(0,0,0); o.mira(0,0,2,'wn'); o.mira(8,-1,2,'ens',1); o.camas([(8,1,-1,'north'),(9,1,0,'north') if False else (-2,1,0,'north')]); o.luz(0,4,0); o.luz(8,3,-1); o.cuarto(-3,1,-3,2,4,3,'estar'); o.cuarto(6,1,-3,10,3,1,'dormir'); return o
def alcaldia(sem=2):
    o=Choza(P3,sem); o.redonda(0,0,6.3,0,5)
    for x in range(-9,10):
        for z in range(-9,10):
            d=math.hypot(x,z)
            if 6.3<d<=8.3 and z>-5: o.p(x,5,z,'spruce_planks'); d>7.4 and o.p(x,6,z,valla('spruce_fence'))
    o.redonda(0,0,6.3,5,4); o.punta(0,0,6.3,10,8.5); o.escalera(4,2,0,5,'north'); [o.p(4,5,z,AIRE) for z in(-1,0,1,2)]; [o.p(3,6,z,valla('spruce_fence')) for z in(-1,0,1,2)]; o.p(4,5,-2,esc('dark_oak','north')); o.abre(0,0,0); 
    z=max(i for i in range(1,9) if o.g(0,7,i) not in(None,AIRE)); o.puerta(0,6,z,'dark_oak','north'); o.mira(0,0,2,'wn'); o.mira(0,0,7,'wn'); o.camas([(-4,6,1,'north'),(-2,6,-3,'north')]); o.p(-3,1,-3,'cartography_table'); o.p(0,1,-3,MC.ATRIL()); [o.si(round(8*math.cos(a)),y,round(8*math.sin(a)),'dark_oak_log[axis=y]') for a in(.4,1.1,2.04,2.74) for y in(1,2,3,4)]; o.luz(-1,4,0); o.luz(0,9,0); o.cuarto(-4,1,-4,3,4,4,'trabajar'); o.cuarto(-5,6,-4,2,9,4,'dormir'); o.meta['es']='alcaldia'; return o
def taberna(sem=3):
    o=Choza(P2,sem); o.redonda(0,-2,5.4,0,5); o.punta(0,-2,5.4,6,7); o.abre(0,-2,0); f=o.meta['frente'][2]
    for x,z in((-6,3),(6,3),(-4,6),(4,6)): o.p(x,1,z,valla('jungle_fence')); o.p(x,2,z,'jungle_pressure_plate[powered=false]'); o.p(x-1,1,z,esc('jungle','west')); o.p(x+1,1,z,esc('jungle','east'))
    for x in range(-7,8):
        for z in range(3,9): 
            if math.hypot(x,z)<8.6 and o.g(x,0,z) is None: o.p(x,0,z,'spruce_planks')
    for x,z in((-7,4),(7,4),(-3,8),(3,8)): o.p(x,1,z,valla('spruce_fence')); o.p(x,2,z,farol()); o.p(x,0,z,'spruce_planks')
    o.meta['frente']=(0,0,9); o.p(3,1,-5,'smoker[facing=south,lit=true]'); o.p(-3,1,-5,tonel('south')); o.p(-2,1,-6,tonel()); o.p(2,1,-6,'water_cauldron[level=3]'); o.camas([(-3,1,-2,'north'),(3,1,-1,'north')]); o.mira(0,-2,2,'wen'); o.luz(0,5,-2); o.cuarto(-4,1,-6,4,5,2,'cocinar'); o.meta.update(es='taberna',punto=(1,1,-4)); return o
def copias(sem=4):
    o=Choza(P,sem); o.redonda(0,0,5.3,0,6); o.punta(0,0,5.3,7,7); o.abre(0,0,0); o.mira(0,0,2,'wen',4)
    for x,z in((-2,-3),(2,-3),(3,1)): o.p(x,1,z,MC.ATRIL('south' if z<0 else 'west'))
    o.cofre(-3,1,2,'east','codecinis:cofres/aldea/copias'); o.camas([(-3,1,0,'north')],'white'); o.luz(0,6,0); o.cuarto(-3,1,-3,3,6,3,'trabajar'); o.meta.update(es='copias',punto=(0,1,-1)); return o
def bodega(sem=5):
    o=Choza(P2,sem); o.redonda(0,0,4.8,0,4); o.punta(0,0,4.8,5,5,1.1); o.abre(0,0,0)
    for x,z,n in((-3,-1,2),(-3,-2,1),(-2,-3,3),(-1,-3,2),(1,-3,1),(3,-1,2),(3,-2,2),(3,0,1)): [o.p(x,y,z,tonel('up' if y==n else 'south')) for y in range(1,n+1)]
    o.p(2,1,-3,'hay_block[axis=y]'); o.p(3,1,1,'composter[level=6]'); o.luz(0,4,0); 
    for a,b in((-7,0),(6,-3)): [o.p(a,y,b,cadena()) for y in(3,)]; 
    o.cuarto(-3,1,-3,3,4,3,'guardar'); o.meta['es']='bodega'; return o
def curandera(sem=6):
    o=gemela(P3,sem); [o.p(x,y,z,AIRE) for (x,y,z),b in list(o.v.items()) if '_bed' in b]; o.p(8,1,-3,'brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]'); o.p(9,1,-3,'water_cauldron[level=3]'); o.camas([(-2,1,0,'north'),(-1,1,-2,'north') if False else (2,1,0,'north')],'white'); o.meta['es']='curar'; o.meta['punto']=(8,1,-1); return o
def miel(sem=7):
    """la casa de la miel: una colmena grande de panal, colmenas alrededor y brasas que calman a las abejas"""
    o=Choza(P2,sem); R=[5.9,5.9,5.9,5.9,5.8,5.5,5.0,4.2,3.2,1.8]
    for y,r in enumerate(R,1):
        for x in range(-7,8):
            for z in range(-7,8):
                d=math.hypot(x,z); q=R[y] if y<len(R) else 0
                if d<=r: o.p(x,y,z,(['honeycomb_block','honeycomb_block','yellow_terracotta'] if y%3 else 'stripped_jungle_wood[axis=y]') if d>min(q,r-1.05) or y==len(R) else AIRE)
    for x in range(-7,8):
        for z in range(-7,8):
            if math.hypot(x,z)<=5.9: o.p(x,0,z,P2.piso)
    o.p(0,11,0,'honeycomb_block'); o.p(0,12,0,valla('jungle_fence')); o.abre(0,0,0); 
    for z in range(4,9): 
        for x in(-1,0,1): 
            if o.g(x,3,z) not in(None,AIRE) and z>6: o.p(x,3,z,None)
    o.mira(0,0,3,'wen',2); [o.p(x,1,z,'honey_block') for x,z in((-3,-3),(3,-3))]; o.p(-3,2,-3,'beehive[facing=south,honey_level=5]'); o.p(3,2,-3,'beehive[facing=south,honey_level=3]'); o.p(0,1,-4,'cauldron'); o.p(-1,1,-4,tonel()); o.p(1,1,-4,'crafting_table')
    for x,z in((-5,6),(5,6),(-6,-6),(6,-6)): 
        o.p(x,0,z,'spruce_planks'); o.p(x,1,z,fogata()); o.p(x,2,z,None); o.p(x,3,z,'beehive[facing=south,honey_level=4]'); a=1 if x>0 else -1; o.p(x+a,0,z,'spruce_planks'); [o.p(x+a,y,z,valla('jungle_fence')) for y in(1,2,3)]
    for i in range(3): o.vive(-6+i*6,4,7,'bee')
    o.luz(0,6,0); o.cuarto(-4,1,-4,4,6,4,'trabajar'); o.meta.update(es='taller',punto=(0,1,-2)); return o
def rocio(sem=8):
    """las hojas grandes: tres copas de hoja juntan rocio y lluvia; una canaleta baja a la tina de donde se saca"""
    o=Choza(P,sem)
    for x in range(-6,7):
        for z in range(-6,7):
            if math.hypot(x,z)<=6: o.p(x,0,z,'spruce_planks')
    for i,(cx,cz,h,r) in enumerate(((-3,-3,8,3.4),(3,-2,6,3),(0,2,11,3.6))):
        [o.p(cx,y,cz,'jungle_log[axis=y]') for y in range(1,h)]
        for x in range(cx-4,cx+5):
            for z in range(cz-4,cz+5):
                d=math.hypot(x-cx,z-cz)
                if d<=r: 
                    y=h+int((d/r)**2*2.2); o.p(x,y,z,hoja('jungle' if i%2 else 'oak')); d<1.6 and o.p(x,h+1,z,AGUA); 1.6<=d<2.4 and o.p(x,h+1,z,hoja('jungle' if i%2 else 'oak'))
    # la tina
    for x in range(-1,3):
        for z in range(3,6): b=x in(-1,2) or z in(3,5); o.p(x,1,z,'stripped_spruce_wood[axis=x]' if b else AGUA)
    o.p(0,1,4,AGUA); o.p(1,1,4,AGUA); o.p(4,1,3,'water_cauldron[level=3]'); o.p(-3,1,3,'water_cauldron[level=3]'); o.p(4,1,4,tonel()); o.p(-1,2,3,valla('spruce_fence')); o.p(-1,3,3,farol()); o.meta.update(es='agua',frente=(0,0,7),punto=(3,1,4) if False else (0,1,6)); o.p(0,0,6,'spruce_planks'); return o
def frutal(sem=9):
    """bateas con tierra: cacao en troncos, bayas y melones; el agua corre al medio por una canaleta"""
    o=Choza(P,sem); q=random.Random(sem)
    for x in range(-7,8):
        for z in range(-5,6):
            o.p(x,0,z,'spruce_planks'); b=abs(x)==7 or abs(z)==5
            if b: continue
            if z==0: o.p(x,0,z,AGUA); o.p(x,-1,z,'spruce_planks'); 
            elif abs(z) in(1,2): o.p(x,0,z,'farmland[moisture=7]'); o.p(x,-1,z,'spruce_planks'); o.p(x,1,z,f'{"carrots" if x<0 else "beetroots"}[age={q.randint(2,7) if x<0 else q.randint(1,3)}]') if x%4 else o.p(x,1,z,'melon' if q.random()<.4 else AIRE)
            elif abs(z)==4 and x%3==0: 
                [o.p(x,y,z,'jungle_log[axis=y]') for y in(1,2,3)]; [o.p(x+a,y,z,f'cocoa[age={q.randint(0,2)},facing={"west" if a>0 else "east"}]') for a in(-1,1) for y in(2,3) if q.random()<.75 and abs(x+a)<7]
            elif abs(z)==4: o.p(x,0,z,'moss_block'); 
    for x in(-7,7): o.p(x,0,0,'stripped_spruce_wood[axis=x]'); [o.p(x,1,z,valla('spruce_fence')) for z in(-5,5)]; [o.p(x,2,z,farol()) for z in(-5,5)]
    [o.p(x,1,0,losa('spruce')) for x in(0,)]; o.p(6,1,-3,'composter[level=5]'); o.meta.update(es='huerto',frente=(0,0,6),punto=(0,1,3)); return o
def gallinas(sem=1):
    o=Choza(P,sem)
    for x in range(-5,6):
        for z in range(-4,5):
            o.p(x,0,z,'spruce_planks' if abs(x)==5 or abs(z)==4 else ['moss_block','coarse_dirt','podzol[snowy=false]']); (abs(x)==5 or abs(z)==4) and o.p(x,1,z,valla('spruce_fence'))
    o.p(0,1,4,porton('spruce','south',False)); 
    for x in(-4,-1):
        for z in(-3,-1): [o.p(x,y,z,valla('spruce_fence')) for y in(1,2)]
    for x in range(-5,1):
        for z in range(-4,1): o.p(x,3,z,losa('dark_oak'))
    o.p(-3,1,-3,'hay_block[axis=x]'); o.p(-2,1,-3,'hay_block[axis=x]'); o.p(3,1,-2,'water_cauldron[level=3]'); o.p(5,2,4,farol()); [o.vive(i-1,1,1+i%2,'chicken') for i in range(4)]; o.meta.update(es='corral',frente=(0,0,5),punto=(0,1,3)); return o
def hamacas(sem=1):
    o=Choza(P,sem)
    for x in range(-4,5):
        for z in range(-4,5):
            if math.hypot(x,z)<=4.6: o.p(x,0,z,'spruce_planks')
    for x in(-3,0,3): 
        for z in(-2,2): [o.p(x,y,z,'spruce_log[axis=y]') for y in(1,2)]
        c=('red','yellow','light_blue')[x//3+1]; o.p(x,2,-1,losa('spruce')) if False else [o.p(x,1,z,c+'_carpet') for z in(-1,0,1)]
    o.p(-1,1,4,None); o.p(2,1,3,'jukebox[has_record=false]'); o.p(-3,1,3,esc('spruce','west')); o.p(0,3,-2,farol()); o.meta.update(es='estar',frente=(0,0,5),punto=(1,1,2)); return o
def vigia(sem=1):
    """la cofa: arriba de todo, donde se ven venir las aranas"""
    o=Choza(P,sem); H=9
    [o.p(a,y,b,'dark_oak_log[axis=y]') for y in range(0,H+6) for a in(0,) for b in(0,)]
    for x in range(-5,6):
        for z in range(-5,6):
            d=math.hypot(x,z)
            if d<=5: o.p(x,0,z,'spruce_planks')
            if .5<d<=4.9:
                t=((math.atan2(z,x)-math.pi*.58)%(2*math.pi))/(2*math.pi)
                if 1.2<d<=3.6: m=int(t*18.99); Y=1+m//2; o.p(x,Y,z,losa('dark_oak','bottom' if m%2==0 else 'top')) if Y<=H else 0
    for x in range(-6,7):
        for z in range(-6,7):
            d=math.hypot(x,z); t=((math.atan2(z,x)-math.pi*.58)%(2*math.pi))/(2*math.pi)
            if d<=5.4 and not(1.2<d<=3.6 and t>.45): o.p(x,H,z,'spruce_planks'); d>4.4 and o.p(x,H+1,z,valla('spruce_fence'))
            elif 3.6<d<=5.4: o.p(x,H,z,'spruce_planks'); d>4.4 and o.p(x,H+1,z,valla('spruce_fence'))
            elif 1.2<d<=3.6 and t>.95: pass
    o.cono(0,0,4.6,H+5,4,mat=TEC); [o.p(x,y,z,valla('spruce_fence')) for x,z in((-3,-3),(3,3),(-3,3),(3,-3)) for y in range(H+1,H+5)]; o.p(1,H+4,0,farol(True)) ; o.p(1,H+5,0,'dark_oak_planks'); o.p(-4,1,-1,tonel()); o.p(2,H+4,2,None); o.meta.update(es='guardia',frente=(0,0,6),punto=(4,H+1,0)); o.p(0,0,5,'spruce_planks'); return o
def plaza(sem=1):
    o=Choza(P,sem); [o.p(x,y,0,'dark_oak_log[axis=y]') for x in(-2,2) for y in(1,2,3)]; [o.p(x,4,0,'dark_oak_log[axis=x]') for x in range(-3,4)]; o.p(0,3,0,'bell[attachment=ceiling,facing=south,powered=false]'); [o.p(x,0,z,'spruce_planks') for x in range(-3,4) for z in(-1,0,1,2)]; o.p(-3,3,0,farol(True)); o.p(3,3,0,farol(True)); [o.p(x,1,-1,esc('spruce','north')) for x in(-1,0,1)]; o.meta.update(es='plaza',frente=(0,0,2),punto=(0,1,1)); return o
# ------------------------------------------------------------------ los arboles
CEN=(64,64,18)
_p=lambda R,a:(round(64+R*math.cos(math.radians(a))),round(64+R*math.sin(math.radians(a))))
# (x, z de la plataforma, alto, radio, pieza, giro de la pieza)  las casas miran hacia la plaza
A=[(*_p(34,a),h,r,n,g) for a,h,r,n,g in((-90,20,9,'alcaldia',0),(-45,22,8,'casa',1),(0,19,10,'miel',1),(45,17,9,'taberna',2),(90,20,8,'frutal',2),(135,17,8,'casa',3),(180,20,8,'curandera',3),(225,18,8,'rocio',3))]
EXTRA=[(*_p(R,a),h,7,n,g,k) for R,a,h,n,g,k in((58,-38,24,'casa',1,1),(59,22,17,'bodega',1,2),(59,112,22,'casa',2,4),(58,203,21,'copias',3,6),(58,143,18,'casa',3,5),(58,-112,22,'gallinas',3,0),(58,-68,19,'casa',1,0),(60,68,22,'vigia',2,4),(58,232,16,'hamacas',3,7))]
def base(sem=1):
    o=Cueva(P,sem); q=random.Random(sem); cx,cz,H=CEN; B=['spruce_planks','spruce_planks','spruce_planks','stripped_spruce_wood[axis=x]']
    TR=[(x,z,h,r) for x,z,h,r,n,g in A if n]+[(x,z,h,r) for x,z,h,r,n,g,k in EXTRA]
    def tronco_(x,z,h,arriba,g=1):
        for y in range(-8,arriba):
            for a in range(-g,g+1):
                for b in range(-g,g+1):
                    if g>1 and abs(a)==g and abs(b)==g: continue
                    if y>h+4 and g>1 and max(abs(a),abs(b))==g: continue
                    o.p(x+a,y,z+b,'dark_oak_log[axis=y]' if y<h+6 else 'dark_oak_wood[axis=y]')
        for a,b in((g+1,0),(-g-1,0),(0,g+1),(0,-g-1)):
            for y in range(-8,2+q.randrange(3)): o.p(x+a,y,z+b,'dark_oak_wood[axis=y]')
    def copa_(x,z,y,r,s=0):
        m=q.choice(['jungle','oak','jungle'])
        for a in range(-math.ceil(r),math.ceil(r)+1):
            for b in range(-math.ceil(r),math.ceil(r)+1):
                for c in range(-3,4):
                    d=math.sqrt(a*a+b*b+(c*1.9)**2)
                    if r-2<d<=r+q.random()*.8-.3: o.si(x+a,y+c,z+b,hoja(m))
    def tarima(x,z,h,r):
        for a in range(-r-1,r+2):
            for b in range(-r-1,r+2):
                d=math.hypot(a,b)
                if d<=r+.3: 
                    o.p(x+a,h,z+b,B); [o.p(x+a,y,z+b,AIRE) for y in range(h+1,h+5) if o.g(x+a,y,z+b) is None]
                    if d>r-.75: o.p(x+a,h+1,z+b,valla('spruce_fence'))
                    if d<=r-1 and (a%4==0): o.p(x+a,h-1,z+b,'stripped_spruce_log[axis=z]')
    for x,z,h,r in TR: 
        dx,dz=x-cx,z-cz; L=math.hypot(dx,dz) or 1; tx,tz=round(x+dx/L*(r+.2)),round(z+dz/L*(r+.2)); tarima(x,z,h,r)
        # riostras del tronco a la tarima
        for i in range(1,7):
            for s_ in(-1,1):
                a,b=tx-dx/L*i+(-dz/L)*s_*i*.6,tz-dz/L*i+(dx/L)*s_*i*.6; o.si(round(a),h-7+i,round(b),'dark_oak_wood[axis=y]')
        tronco_(tx,tz,h,h+13); 
        for i in range(4):
            an=i*1.57+q.random(); R_=q.uniform(4.5,7); hy=h+q.randint(10,13)
            for t in range(9): o.si(round(tx+math.cos(an)*R_*t/8),hy+t//4,round(tz+math.sin(an)*R_*t/8),'dark_oak_wood[axis=y]')
            copa_(round(tx+math.cos(an)*R_),round(tz+math.sin(an)*R_),hy+4,q.uniform(3.4,4.8))
        copa_(tx,tz,h+15,5.6)
    tarima(cx,cz,H,12); tronco_(cx,cz,H,H+17,2); copa_(cx,cz,H+20,7.5)
    for i in range(5):
        an=i*1.257; [o.si(round(cx+math.cos(an)*8*t/9),H+14+t//3,round(cz+math.sin(an)*8*t/9),'dark_oak_wood[axis=y]') for t in range(10)]; copa_(round(cx+math.cos(an)*8),round(cz+math.sin(an)*8),H+19,4.6)
    # puentes de tablas con barandas, en suave subida
    def puente(a,b,w=1.6):
        (x0,z0,h0,r0),(x1,z1,h1,r1)=a,b; L=math.hypot(x1-x0,z1-z0); ux,uz=(x1-x0)/L,(z1-z0)/L; s0,s1=r0-1.2,L-r1+1.2; assert abs(h1-h0)<=(L-r0-r1-1.2)*.52,(a,b,L-r0-r1)
        for x in range(int(min(x0,x1))-3,int(max(x0,x1))+4):
            for z in range(int(min(z0,z1))-3,int(max(z0,z1))+4):
                t=(x-x0)*ux+(z-z0)*uz; d=abs(-(x-x0)*uz+(z-z0)*ux)
                if not(s0<=t<=s1) or d>w+1: continue
                f=min(1,max(0,(t-r0-.6)/(L-r0-r1-1.2))); h2=round(2*(h0+1+(h1-h0)*f)); S=h2//2; enA=math.hypot(x-x0,z-z0)<=r0+.3; enB=math.hypot(x-x1,z-z1)<=r1+.3
                if d<=w: 
                    for y in range(S+(h2%2),S+4): 
                        if not(enA or enB) or (o.g(x,y,z) or '').startswith('spruce_fence'): 
                            if (o.g(x,y,z) or '').startswith(('spruce_fence','jungle_leaves','oak_leaves')) or o.g(x,y,z) is None: o.p(x,y,z,AIRE)
                    if not(enA or enB): o.p(x,S if h2%2 else S-1,z,losa('spruce','bottom' if h2%2 else 'top'))
                elif not(enA or enB): 
                    y=S if h2%2 else S-1; o.p(x,y,z,'stripped_spruce_wood[axis=x]' if abs(ux)>abs(uz) else 'stripped_spruce_wood[axis=z]'); o.p(x,y+1,z,valla('spruce_fence')); (int(t)%7==3) and o.p(x,y+2,z,farol())
    C=(cx,cz,H,12); K=[(x,z,h,r) for x,z,h,r,n,g in A if n]
    for k in K: puente(C,k)
    for i in(0,1,2,3,4,5,6): puente(K[i],K[i+1],1.1)
    for x,z,h,r,n,g,k in EXTRA: puente(K[k],(x,z,h,r),1.1)
    # del suelo a la plaza: rampa que da la vuelta al tronco grande
    for x in range(cx-8,cx+9):
        for z in range(cz-8,cz+9):
            d=math.hypot(x-cx,z-cz); 
            if not 2.9<d<=6.2: continue
            t=((math.atan2(z-cz,x-cx)-math.pi*.5)%(2*math.pi))/(2*math.pi); lib=0
            for n in(0,1):
                h2=int((n+t)*26); 
                if h2>2*H+1: continue
                Y=1+h2//2; 
                if Y>H: continue
                if d<=5.2: o.p(x,Y,z,losa('dark_oak','bottom' if h2%2==0 else 'top')); lib=max(lib,Y)
                else: o.p(x,Y,z,'stripped_spruce_wood[axis=y]') if False else (o.p(x,Y,z,losa('dark_oak','top')),o.p(x,Y+1,z,valla('spruce_fence')))
                if Y>H-4 and d<=5.2: [o.p(x,y,z,AIRE) for y in range(Y+1,H+1)]
                h2%6==0 and 2.9<d<3.6 and n==0 and o.si(x,Y+3,z,None)
    for x in range(cx-7,cx+8):
        for z in range(cz-7,cz+8):
            if o.g(x,H,z) in B and any(o.g(x+a,H,z+b) in(None,AIRE) for a,b in((1,0),(-1,0),(0,1),(0,-1))) and math.hypot(x-cx,z-cz)<7.5 and not (o.g(x,H+1,z) not in(None,AIRE)):
                t=((math.atan2(z-cz,x-cx)-math.pi*.5)%(2*math.pi))/(2*math.pi)
                if not(2*(H-1)<=int((1+t)*26)<=2*H+3): o.p(x,H+1,z,valla('spruce_fence'))
    for a in range(0,360,45): 
        x,z=round(cx+10.3*math.cos(math.radians(a+22))),round(cz+10.3*math.sin(math.radians(a+22))); o.g(x,H,z) in B and o.g(x,H+1,z) in(None,AIRE) and (o.p(x,H+1,z,valla('spruce_fence')),o.p(x,H+2,z,farol()))
    for a in(30,150,210,330):
        x,z=round(cx+9*math.cos(math.radians(a))),round(cz+9*math.sin(math.radians(a))); o.g(x,H+1,z) in(None,AIRE) and o.p(x,H+1,z,esc('spruce','west' if x<cx else 'east'))
    # llegada: el claro del tronco
    for y in(2,8,14): o.p(cx+3,y,cz,None) if False else 0
    return o
def piezas():
    from guarda import pieza,marca
    from comun import nacen
    q=[chica(P,1),altillo(P2,2),gemela(P3,3),altillo(P,4).espejo(),chica(P3,5),gemela(P2,6).espejo()]
    L=[pieza(T,'casa_'+'abcdef'[i],o) for i,o in enumerate(q)]; G=dict(casa=L)
    for n,o in dict(alcaldia=alcaldia(),taberna=taberna(),copias=copias(),bodega=bodega(),curandera=curandera(),miel=miel(),rocio=rocio(),frutal=frutal(),gallinas=gallinas(),hamacas=hamacas(),vigia=vigia(),plaza=plaza()).items(): G[n]=[pieza(T,n+'_a',o)]
    G['ronda']=[marca(T,'ronda_a','guardia','spruce_planks',(0,1,0))]; nacen(T,'jungle'); return G
def plano(id='copas_a',sem=1):
    from plano import Plano
    W=D=130; p=Plano(id,T,W,D,sem,fijo=1,tope=11,agua=20,margen=4); p.grupos=piezas(); cx,cz,H=CEN
    b=p.zona('suelo',[(cx,cz)],' ',quiere=0,pesa=1); p.n[cz][cx]=-1; p.s[cz][cx]=' '
    for x,z in [(x,z) for x in range(12,124,18) for z in range(12,124,18)]: p.zonas.append(dict(n='bajo',c=[(x,z)],quiere=0,pesa=1,suelta=True))
    o=base(sem); 
    for n,x,y,z in o.tajadas(T,'arbol_a'): p.solares.append(dict(de=[n],x=x,z=z,g=0,n=b,**({'dy':y} if y else {})))
    def pon(n,x,z,h,r,g):
        i0,d0,f0,a0=p.medida(n); fondo=f0; ad=min(r-2,max(2,round(fondo/2+1))); dx,dz={0:(0,1),1:(-1,0),2:(0,-1),3:(1,0)}[g]; p.solares.append(dict(de=n if n=='casa' else p.grupos[n],x=x+dx*ad,z=z+dz*ad,g=g,n=b,dy=h))
    for x,z,h,r,n,g in A: n and pon(n,x,z,h,r,g)
    for x,z,h,r,n,g,k in EXTRA: pon(n,x,z,h,r,g)
    f=lambda n,x,z:p.solares.append(dict(de=p.grupos[n],x=x,z=z,g=0,n=b,dy=H)); f('plaza',cx,cz+10); [f('ronda',cx+a,cz+c) for a,c in((9,3),(-9,3),(8,-5),(-8,-5))]
    p.gente=[['aldeano',cx+a,cz+c,H] for a,c in((8,2),(-8,2),(8,-2),(-8,-2),(7,5),(-7,5),(6,-7),(-6,-7),(2,-9),(-2,-9),(9,0),(-9,0),(4,8),(-4,8))]+[['gente/golem',cx+9,cz-3,H],['gente/gato',cx-9,cz-3,H]]; return p
def todo():
    r=[plano()]
    for p in r: print(p.id,p.escribe())
    return r
