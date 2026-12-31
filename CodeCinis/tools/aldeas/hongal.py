"""El hongal: casas dentro de setas, en anillo, siguiendo el micelio. El agua sale del pantano y se cuela por musgo y arena."""
from kit import *
import modelos_comunes as MC
def sombrero(col,abajo=False): return f'{col}_mushroom_block[down={"false" if abajo else "true"},east=true,north=true,south=true,up=true,west=true]'
TALLO='mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]'
P=Pal(base=['mossy_cobblestone','cobblestone','mossy_stone_bricks'],muro=['stripped_spruce_wood[axis=y]'],poste='dark_oak_log',viga='dark_oak_log',piso='spruce_planks',techo='dark_oak',borde='spruce',cumbre='dark_oak',vidrio='orange_stained_glass_pane',puerta='spruce',valla='spruce_fence',tapa='spruce',cama='brown',flor=['potted_red_mushroom','potted_brown_mushroom','potted_fern'],hum=['mossy_cobblestone','cobblestone'])
class Seta(Casa):
    def disco(s,cx,y,cz,r,b,r0=-1):
        for x in range(math.floor(cx-r),math.ceil(cx+r)+1):
            for z in range(math.floor(cz-r),math.ceil(cz+r)+1):
                d=math.hypot(x-cx,z-cz)
                if r0<d<=r: s.p(x,y,z,b)
    def tallo(s,cx,cz,r,y0,y1,pisos=(0,),ensancha=.8):
        """tallo hueco, un poco mas ancho al pie"""
        for y in range(y0,y1+1):
            q=r+(ensancha if y<=y0+1 else 0); s.disco(cx,y,cz,q,TALLO)
            if y not in pisos: s.disco(cx,y,cz,r-1.15,AIRE)
            else: s.disco(cx,y,cz,r-1.15,s.P.piso)
        for x in range(math.floor(cx-r-1),math.ceil(cx+r)+2):
            for z in range(math.floor(cz-r-1),math.ceil(cz+r)+2):
                if s.g(x,y0,z)==TALLO and math.hypot(x-cx,z-cz)>r-1.15: s.p(x,y0,z,s.P.base)
    def cap(s,cx,cz,y,r,forma,col,tallo=2,hueco=True,sem=1,cae=True):
        """el sombrero. y: la primera capa. Por dentro queda un altillo de aire"""
        q=random.Random(sem)
        if forma=='domo': H=round(r*.8); R=[r*math.sqrt(max(0,1-(i/(H+.7))**2)) for i in range(H+1)]
        elif forma=='plana': H=3; R=[r,r-.6,r-2.2,r-4.6]
        elif forma=='cono': H=round(r*1.5); R=[max(.6,r*(1-(i/(H+.5)))**.85) for i in range(H+1)]
        elif forma=='campana': H=round(r*1.15); R=[r,r-1.1]+[(r-1.4)*math.sqrt(max(0,1-((i-1)/(H-.5))**2)) for i in range(2,H+1)]
        R=[max(v,0) for v in R]; lx=lz=0
        for i,rr in enumerate(R):
            sig=R[i+1] if i+1<len(R) else 0; dx,dz=(0,0)
            if forma=='cono' and i>H*.6: dx=round((i-H*.6)*.55)
            for x in range(math.floor(cx-rr)-1,math.ceil(cx+rr)+2):
                for z in range(math.floor(cz-rr)-1,math.ceil(cz+rr)+2):
                    d=math.hypot(x-cx,z-cz)
                    if d>rr+.35: continue
                    if d>min(sig,rr-1.05)-.35 or not hueco: s.p(x+dx,y+i,z+dz,sombrero(col,False))
                    elif i==0 and d>tallo-1.15: s.p(x,y,z,sombrero(col,True))
                    elif i==0: s.p(x,y,z,s.P.piso) if s.g(x,y,z)!=AIRE else 0
                    else: s.p(x+dx,y+i,z+dz,AIRE)
        # el borde cae un poco, disparejo
        if forma!='plana' and cae:
            for x in range(math.floor(cx-r)-1,math.ceil(cx+r)+2):
                for z in range(math.floor(cz-r)-1,math.ceil(cz+r)+2):
                    d=math.hypot(x-cx,z-cz)
                    if r-.75<d<=r+.35 and s.g(x,y-1,z) is None and q.random()<(.95 if forma=='campana' else .8): s.p(x,y-1,z,sombrero(col))
        return y+len(R)
    def lucecitas(s,cx,cz,y,r,n=4,sem=2):
        """luz bajo el sombrero, colgando"""
        q=random.Random(sem); a0=q.random()*6
        for i in range(n):
            a=a0+i*6.283/n; x,z=round(cx+math.cos(a)*(r-1.2)),round(cz+math.sin(a)*(r-1.2))
            if s.g(x,y,z) not in(None,AIRE) and s.g(x,y-1,z) is None: s.p(x,y-1,z,cadena()); s.p(x,y-2,z,farol(True)) 
    def puertar(s,cx,cz,r,y=0,cara='south',**k):
        """abre la puerta en el tallo, hacia el sur"""
        z=max(z for (x,yy,z),b in s.v.items() if x==cx and yy==y+2 and b==TALLO); 
        for zz in range(z,z+3): 
            for q in(1,2): s.p(cx,y+q,zz,None) if zz>z else 0
            if zz>z and s.g(cx,y,zz) is not None: s.p(cx,y,zz,s.P.base)
        s.puerta(cx,y+1,z,s.P.puerta); f=z+1
        while s.g(cx,y,f) is not None: f+=1
        s.meta.setdefault('frente',(cx,y,f)); 
        for a in(-1,1):
            if s.g(cx+a,y+1,z+1) is not None: s.p(cx+a,y+1,z+1,None)
        if s.g(cx+1,y+2,z+1) is None and s.g(cx+1,y+2,z)==TALLO: s.p(cx+1,y+2,z+1,antorcha('south'))
        s.si(cx-1,y+3,z+1,esc('dark_oak','north')); s.si(cx,y+3,z+1,esc('dark_oak','north')); s.si(cx+1,y+3,z+1,esc('dark_oak','north')); return z
    def ojos(s,cx,cz,r,y,lados='wen',alto=2):
        for c in lados:
            d=dict(w='west',e='east',n='north',s='south')[c]; a,b=DX[d]
            k=max((i for i in range(1,12) if s.g(cx+a*i,y,cz+b*i)==TALLO),default=None)
            if k is None: continue
            for q in range(alto): s.p(cx+a*k,y+q,cz+b*k,valla(s.P.vidrio)); 
            for i in range(1,k): 
                for q in range(alto):
                    if s.g(cx+a*i,y+q,cz+b*i)==TALLO: s.p(cx+a*i,y+q,cz+b*i,AIRE)
            if s.g(cx+a*(k+1),y-1,cz+b*(k+1)) is None: s.p(cx+a*(k+1),y-1,cz+b*(k+1),tapa('spruce',d,False,'top')); s.p(cx+a*(k+1),y,cz+b*(k+1),s.P.flor)
    def rastro(s,L):
        """setas chicas al pie"""
        for x,z,h,r,c in L:
            for y in range(1,h+1): s.si(x,y,z,TALLO)
            for a in range(-r,r+1):
                for b in range(-r,r+1):
                    if abs(a)==r and abs(b)==r and r>1: continue
                    s.si(x+a,h+1,z+b,sombrero(c))
            if r>1: s.si(x,h+2,z,sombrero(c)); [s.si(x+a,h+2,z+b,sombrero(c)) for a,b in((1,0),(-1,0),(0,1),(0,-1))]
def chica(sem=1,col='brown',forma='domo'):
    o=Seta(P,sem); o.tallo(0,0,3.7,0,6); o.cap(0,0,7,6.0,forma,col,3.7,sem=sem); o.disco(0,7,0,2.4,AIRE); o.puertar(0,0,3.7); o.ojos(0,0,3.7,2); o.lucecitas(0,0,7,6.0,3,sem); o.rastro([(5,3,2,1,'red' if col=='brown' else 'brown'),(-5,2,1,1,col)]); o.camas([(-2,1,0,'north'),(1,1,-1,'north')]); o.luz(0,5,0); o.cuarto(-2,1,-2,2,4,2,'dormir'); return o
def dos(sem=1,col='red',forma='domo'):
    """altillo en el sombrero: se sube por escalera pegada al tallo"""
    o=Seta(P,sem); o.tallo(0,0,4.7,0,5); o.cap(0,0,6,7.4,forma,col,4.7,sem=sem,cae=False); o.disco(0,5,0,3.55,P.piso); o.disco(0,6,0,5.6,AIRE); o.puertar(0,0,4.7); o.ojos(0,0,4.7,2,'wn')
    for x in range(-6,7):
        for z in range(-6,7):
            if 3.55<math.hypot(x,z)<=5.6 and o.g(x,5,z) is None: o.p(x,5,z,sombrero(col,True))
    o.escalera(2,2,0,5,'north',m='dark_oak'); o.p(2,6,3,valla('spruce_fence')) if False else None
    for z in(1,2): o.p(1,6,z,valla('spruce_fence'))
    for x,y,z in((0,8,6),(-6,8,0),(0,8,-6)): 
        L=[k for k in((x-(x>0)+(x<0),y,z-(z>0)+(z<0)),(x,y,z)) if (o.g(*k) or '').startswith(col)]
        for k in L: o.p(*k,'orange_stained_glass')
    o.camas([(-3,6,1,'north'),(-1,6,-2,'north')]); o.lucecitas(0,0,6,7.2,4,sem); o.rastro([(-6,3,2,1,'brown'),(6,-4,3,2,'brown' if col=='red' else 'red')]); o.luz(-1,3,0); o.luz(0,9,0); o.cuarto(-3,1,-3,3,4,3,'estar'); o.cuarto(-4,6,-4,4,9,4,'dormir'); return o
def gemela(sem=1,c1='red',c2='brown'):
    """dos setas unidas por un pasillo: dos piezas"""
    o=Seta(P,sem); o.tallo(0,0,3.7,0,5); o.tallo(8,-2,3.7,0,3); o.cap(0,0,6,5.8,'domo',c1,3.7,sem=sem); o.disco(0,6,0,2.4,AIRE); o.cap(8,-2,4,5.4,'plana',c2,3.7,sem=sem+1); o.disco(8,4,-2,2.4,AIRE)
    for x in range(2,7):
        for z in(-2,-1): o.f(x,0,z,x,0,z,P.piso); o.f(x,1,z,x,3,z,AIRE)
        for z in(-3,0): 
            for y in(1,2,3): 
                if o.g(x,y,z) in(None,): o.p(x,y,z,TALLO)
            if o.g(x,0,z) is None: o.p(x,0,z,'mossy_cobblestone')
        for z in range(-3,1): 
            if o.g(x,4,z) is None: o.p(x,4,z,sombrero(c2))
    o.puertar(0,0,3.7); o.ojos(0,0,3.7,2,'wn'); o.ojos(8,-2,3.7,2,'esn'); o.lucecitas(0,0,6,5.6,3,sem); o.lucecitas(8,-2,4,5.2,2,sem); o.camas([(8,1,-3,'north'),(9,1,-1,'south')]); o.luz(0,4,0); o.luz(8,3,-2); o.cuarto(-2,1,-2,2,5,2,'estar'); o.cuarto(6,1,-4,10,3,0,'dormir'); return o
def capullo(sem=1,col='brown'):
    """alta y angosta: tres pisos chicos"""
    o=Seta(P,sem); o.tallo(0,0,3.7,0,11,(0,5)); o.cap(0,0,12,5.6,'campana',col,3.7,sem=sem); o.disco(0,12,0,2.4,AIRE); o.puertar(0,0,3.7); o.ojos(0,0,3.7,2,'w'); o.ojos(0,0,3.7,7,'wsn'); o.ojos(0,0,3.7,10,'en',1)
    o.escalera(1,2,0,5,'north',m='dark_oak'); o.p(0,6,1,valla('spruce_fence')) if False else None
    o.camas([(-2,6,1,'north'),(0,6,2,'west')]); o.luz(-1,3,0); o.luz(0,9,0); o.cuarto(-2,1,-2,1,4,2,'estar'); o.cuarto(-2,6,-2,2,10,2,'dormir'); o.lucecitas(0,0,11,5.6,3,sem); o.rastro([(4,3,1,1,'brown'),(-4,4,2,1,'red')]); return o
def alcaldia(sem=3):
    """la mas alta: tallo ancho, balcon y dos sombreros"""
    o=Seta(P,sem); o.tallo(0,0,5.7,0,10,(0,5)); 
    # balcon
    o.disco(0,5,0,8.2,'dark_oak_planks',5.6)
    for x in range(-9,10):
        for z in range(-9,10):
            d=math.hypot(x,z)
            if 7.3<d<=8.2: o.p(x,6,z,valla('spruce_fence'))
    o.cap(0,0,11,9.4,'domo','red',5.7,sem=sem); o.disco(0,11,0,4.4,AIRE)
    for a in range(0,360,45):
        x,z=round(7.6*math.cos(math.radians(a+22))),round(7.6*math.sin(math.radians(a+22)))
        for y in range(1,5): o.si(x,y,z,'dark_oak_log[axis=y]') if a%90==0 else None
    o.puertar(0,0,5.7); o.ojos(0,0,5.7,2,'wen'); z=max(z for (x,y,z),b in o.v.items() if x==0 and y==7 and b==TALLO); o.puerta(0,6,z,'spruce','north'); o.ojos(0,0,5.7,7,'wen')
    for i in range(5):
        X=-4+0; Z=2-i; [o.p(X,h,Z,AIRE) for h in range(i+2,i+5)]; o.p(X,i+1,Z,esc('dark_oak','north')); i and o.p(X,i,Z,esc('dark_oak','south','top'))
    o.p(-4,5,-2,esc('dark_oak','north')); o.p(-3,5,-2,P.piso); o.p(-3,5,-3,P.piso); o.v[(-4,5,-3)]=P.piso if (-4,5,-3) in o.v and o.v[-4,5,-3]!=TALLO else o.v.get((-4,5,-3),TALLO)
    o.camas([(2,6,-2,'north'),(4,6,0,'north')]); o.p(3,1,-3,'lectern[facing=south,has_book=false,powered=false]'); o.p(-2,1,-4,'cartography_table')
    for a in((-2,3,2),(2,3,-1),(1,8,1)): o.luz(*a)
    o.lucecitas(0,0,11,9.2,7,sem); o.cuarto(-4,1,-4,4,4,4,'trabajar'); o.cuarto(-3,6,-4,4,10,3,'dormir'); o.meta['es']='alcaldia'; return o
def taberna(sem=5):
    """parasol enorme y bajo: adentro la cocina, afuera las mesas bajo el sombrero"""
    o=Seta(P,sem); o.disco(0,0,1,10.4,['spruce_planks','spruce_planks','podzol','coarse_dirt']); o.tallo(0,-2,5.7,0,6); o.cap(0,0,7,11.6,'plana','brown',6,sem=sem); o.disco(0,7,-2,4.4,AIRE); o.disco(0,8,-2,4,AIRE)
    z=o.puertar(0,-2,5.7); o.meta['frente']=(0,0,12)
    for a in(20,65,115,160,200,340):
        x,zz=round(9.4*math.cos(math.radians(a))),round(1+9.4*math.sin(math.radians(a)))
        for y in range(0,7): o.p(x,y,zz,TALLO)
        o.p(x,5,zz-1 if zz>1 else zz+1,farol(True)) if False else None
    o.ojos(0,-2,5.7,2,'wen',2)
    for x,zz in((-5,6),(5,6),(-7,1),(7,1)):
        o.p(x,1,zz,TALLO); o.p(x,2,zz,'spruce_pressure_plate[powered=false]'); o.p(x-1,1,zz,esc('spruce','west')); o.p(x+1,1,zz,esc('spruce','east'))
    o.lucecitas(0,0,7,10,8,sem); o.p(3,1,-5,'smoker[facing=south,lit=true]'); o.p(-3,1,-5,tonel('south')); o.p(-2,1,-6,tonel()); o.p(2,1,-6,'cauldron') if False else o.p(2,1,-6,'water_cauldron[level=3]')
    o.chimenea(4,-4,11); o.camas([(-4,1,-3,'south')]); o.luz(0,5,-2); o.cuarto(-4,1,-6,4,6,2,'cocinar'); o.meta['es']='taberna'; o.meta['punto']=(1,1,-4); return o
def copias(sem=2):
    o=gemela(sem,'brown','red'); o.v={k:b for k,b in o.v.items() if '_bed' not in b}; [o.p(x,1,z,AIRE) for x,z in((8,-3),(8,-4),(9,-1),(9,0))]; o.p(8,1,-4,'lectern[facing=south,has_book=false,powered=false]'); o.p(-2,1,0,'lectern[facing=east,has_book=false,powered=false]'); o.cofre(9,1,-4,'south','codecinis:cofres/aldea/copias'); o.camas([(1,1,-1,'north')],'white'); o.meta['cuartos']=[]; o.cuarto(-2,1,-2,2,5,2,'dormir'); o.cuarto(6,1,-4,10,3,0,'trabajar'); o.meta['es']='copias'; return o
def bodega(sem=4):
    """medio enterrada: loma con pasto, puerta de tronco y setas encima"""
    o=Seta(P,sem); 
    for y in range(0,7):
        r=6.6*math.sqrt(max(0,1-(y/7.2)**2))
        for x in range(-7,8):
            for z in range(-7,7):
                if math.hypot(x*.86,z)<=r: o.p(x,y,z,'mycelium[snowy=false]' if math.hypot(x*.86,z)>6.6*math.sqrt(max(0,1-((y+1)/7.2)**2)) else 'rooted_dirt')
    o.f(-3,1,-4,3,3,3,AIRE); o.f(-3,0,-4,3,0,3,['mud_bricks','packed_mud']); o.f(-2,4,-4,2,4,3,AIRE)
    for z in(-4,-1,2): 
        for x in(-3,3): o.f(x,1,z,x,3,z,'dark_oak_log[axis=y]')
        o.f(-3,4,z,3,4,z,'dark_oak_log[axis=x]')
    for x in range(-4,5):
        for y in range(1,5):
            for z in range(4,8): 
                if (x,y,z) in o.v or z==4: o.p(x,y,z,None if z>4 else ('stripped_dark_oak_log[axis=y]' if abs(x) in(1,4) else 'mossy_cobblestone'))
    o.f(-1,0,4,1,0,7,'mud_bricks'); o.puerta(0,1,4,'spruce'); o.f(-4,5,4,4,5,4,'stripped_dark_oak_log[axis=x]'); o.p(1,3,5,antorcha('south')); o.p(-1,3,5,antorcha('south')); o.meta['frente']=(0,0,8)
    for x,y,z in((-3,1,-3),(-3,2,-3),(3,1,-3),(3,1,-2),(3,2,-3),(-3,1,0),(-3,1,1),(3,1,1)): o.p(x,y,z,tonel('up' if y>1 else 'south'))
    o.p(3,1,0,'composter[level=6]'); o.luz(0,3,0); o.luz(0,3,-3); q=random.Random(3)
    for (x,y,z),b in list(o.v.items()):
        if b.startswith('mycelium') and o.g(x,y+1,z) is None and q.random()<.3: o.p(x,y+1,z,q.choice(['red_mushroom','brown_mushroom','fern','moss_carpet']))
    for x,z,h,c in((-3,-2,3,'red'),(3,-3,2,'brown')):
        y0=max(y for (a,y,b),t in o.v.items() if a==x and b==z and t.startswith(('myc','root'))); 
        for y in range(y0+1,y0+h+1): o.p(x,y,z,TALLO)
        for a in range(-2,3):
            for b in range(-2,3):
                if abs(a)+abs(b)<4: o.p(x+a,y0+h+1,z+b,sombrero(c)); (abs(a)+abs(b)<2) and o.p(x+a,y0+h+2,z+b,sombrero(c))
    o.cuarto(-2,1,-3,2,3,3,'guardar'); o.meta['es']='bodega'; return o
def curandera(sem=6):
    o=Seta(P,sem); o.tallo(0,0,4.7,0,6); o.cap(0,0,7,6.6,'cono','brown',4.7,sem=sem); o.disco(0,7,0,3.4,AIRE); o.puertar(0,0,4.7); o.ojos(0,0,4.7,2,'wen'); o.p(3,1,-2,'brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]'); o.p(2,1,-3,'water_cauldron[level=3]'); o.camas([(-2,1,-1,'north'),(-1,1,2,'south') if False else (-3,1,1,'south')],'white'); o.luz(0,5,0); o.lucecitas(0,0,7,6.4,4,sem); o.cuarto(-3,1,-3,3,6,3,'trabajar'); o.meta['es']='curar'
    # canteros de remedios al costado
    for x in(6,7,8):
        for z in range(-3,4): o.p(x,0,z,'podzol[snowy=false]' if x!=7 else 'moss_block'); o.p(x,1,z,random.Random(x*z+z).choice(['red_mushroom','brown_mushroom','lily_of_the_valley','fern','allium']) )
    for z in(-4,4): [o.p(x,1,z,losa('dark_oak')) for x in range(5,10)]
    return o
def guardia(sem=7):
    """mirador arriba de una seta, con escalera que da la vuelta por fuera"""
    o=Seta(P,sem); o.tallo(0,0,2.9,0,11,(0,),.6); V=[]; y=0
    o.disco(0,12,0,5.4,'spruce_planks')
    for x in range(-6,7):
        for z in range(-6,7):
            d=math.hypot(x,z)
            if not 3.2<d<=5.4: continue
            t=((math.atan2(z,x)-math.pi*.6)%(2*math.pi))/(2*math.pi); m=int(t*25); Y=1+m//2
            if Y>12: Y=12; m=22
            if Y>=9: [o.p(x,h,z,None) for h in range(Y,13)]
            o.p(x,Y,z,losa('dark_oak','bottom' if m%2==0 else 'top')) if m<24 else o.p(x,12,z,'spruce_planks')
            if d>4.6 and 2<=m<24: o.p(x,Y+1,z,valla('spruce_fence'))
    for x in range(-6,7):
        for z in range(-6,7):
            d=math.hypot(x,z)
            if 4.6<d<=5.4 and o.g(x,12,z)=='spruce_planks': o.p(x,13,z,valla('spruce_fence'))
    for x,z in((-3,-3),(3,3),(-3,3),(3,-3)):
        if o.g(x,12,z) is not None: [o.p(x,h,z,TALLO) for h in(13,14,15,16)]
    o.p(0,13,0,TALLO); [o.p(0,h,0,TALLO) for h in(14,15,16)]; o.cap(0,0,17,6.6,'domo','red',0,hueco=True,sem=sem); o.lucecitas(0,0,17,5.4,4,sem); o.puertar(0,0,2.9); o.luz(0,4,0); o.meta['frente']=(-1,0,7); o.cuarto(-1,1,-1,1,5,1,'guardar'); o.meta['es']='guardia'; o.meta['punto']=(1,13,1); return o
def secadero(sem=8):
    """la casa de secado: un sombrero enorme sobre seis tallos, sin paredes; se cuelga la cosecha sobre brasas"""
    o=Seta(P,sem); o.disco(0,0,0,9.4,['mud_bricks','packed_mud','packed_mud','coarse_dirt']); o.cap(0,0,10,12.4,'domo','red',0,sem=sem)
    for a in range(0,360,60):
        x,z=round(8.3*math.cos(math.radians(a+30))),round(8.3*math.sin(math.radians(a+30)))
        for y in range(0,11): 
            for c,d in((0,0),(1,0),(0,1),(1,1)) if y<2 else ((0,0),): o.p(x+c,y,z+d,TALLO)
        o.p(x,11,z,TALLO)
    # varales a dos alturas con la cosecha colgando
    q=random.Random(5)
    for z in(-5,-2,2,5):
        L=6 if abs(z)==2 else 4
        for x in(-L,0,L) if abs(z)==2 else(-L,L): [o.p(x,y,z,'stripped_spruce_log[axis=y]') for y in range(1,7)]
        for x in range(-L,L+1):
            for y in(4,6):
                if o.g(x,y,z) is None: o.p(x,y,z,'stripped_spruce_wood[axis=x]' if False else 'spruce_fence' and valla('spruce_fence'))
            for y in(3,5):
                if o.g(x,y,z) is None and q.random()<.8: o.p(x,y,z,q.choice(['hanging_roots[waterlogged=false]','hanging_roots[waterlogged=false]',tapa('spruce','north',True,'top'),tapa('mangrove','south',True,'top'),'spore_blossom']) if y==5 or True else 0)
    for x in(-3,3): 
        for z in(0,): o.p(x,0,z,'mud_bricks'); o.p(x,1,z,fogata())
    for z in(-7,7): 
        for x in(-2,-1,1,2): o.p(x,1,z,tonel() if x!=1 else 'composter[level=4]')
    o.p(-2,2,-7,tonel('south')); o.p(8,1,0,'composter[level=7]'); o.p(-8,1,0,'smoker[facing=east,lit=true]')
    for a in range(0,360,60):
        x,z=round(6.2*math.cos(math.radians(a))),round(6.2*math.sin(math.radians(a))); 
        if o.g(x,10,z) and o.g(x,9,z) is None: o.p(x,9,z,cadena()); o.p(x,8,z,farol(True)) if o.g(x,8,z) is None else 0
    o.meta.update(es='taller',frente=(0,0,10),punto=(0,1,0)); o.cuarto(-6,1,-6,6,8,6,'trabajar'); return o
def filtro(sem=1):
    """tres pilas en escalera: musgo, arena y grava; abajo sale limpia. Se saca agua en la ultima"""
    o=Seta(P,sem); M=['mossy_stone_bricks','mossy_cobblestone','stone_bricks']
    for i,(z0,y,lecho) in enumerate(((-9,3,'moss_block'),(-5,2,'sand'),(-1,1,'gravel'))):
        o.f(-3,0,z0,3,y,z0+3,M); o.f(-2,y,z0,2,y,z0+2,AGUA); o.f(-2,y-1,z0,2,y-1,z0+2,lecho if lecho!='sand' else 'sandstone' if False else 'sand'); o.p(0,y,z0+3,AGUA)
        if i<2: pass
        for x in(-3,3): o.p(x,y+1,z0,losa('mossy_stone_brick')) 
    for z0,y in((-9,3),(-5,2)): o.p(0,y,z0+3,AGUA)
    o.f(-3,0,3,3,1,7,M); o.f(-2,1,3,2,1,6,AGUA); o.f(-2,0,3,2,0,6,'clay'); o.f(-3,1,7,3,1,7,losa('mossy_stone_brick')); o.f(-1,1,2,1,1,2,AGUA)
    o.p(-3,1,5,AGUA); [o.p(-4,0,z,AGUA) for z in(5,6,7,8)]
    for x in(-3,3):
        for z in(3,7): 
            o.p(x,2,z,valla('spruce_fence')); o.p(x,3,z,valla('spruce_fence')); o.p(x,4,z,'spruce_planks')
    o.f(-3,5,3,3,5,7,sombrero('brown')); o.f(-4,4,2,4,4,8,None); 
    for x in range(-4,5):
        for z in range(2,9):
            if (abs(x)==4 or z in(2,8)) and not(abs(x)==4 and z in(2,8)): o.p(x,4,z,sombrero('brown'))
    for x in range(-2,3): o.p(x,6,5,sombrero('brown')); o.p(x,6,4,sombrero('brown')); o.p(x,6,6,sombrero('brown'))
    o.p(0,4,5,farol(True)); o.p(4,1,5,'water_cauldron[level=3]'); o.p(4,1,6,tonel()); o.meta.update(es='agua',frente=(0,0,9),punto=(0,1,8)); return o
def huerto(sem=1):
    """camas de cultivo a la sombra: troncos con setas y dos surcos de agua que riegan betarragas y papas"""
    o=Casa(P,sem); q=random.Random(sem)
    for x in range(0,15):
        for z in range(0,11):
            b=x in(0,14) or z in(0,10)
            if b and not(z==0 and x in(4,10)): o.p(x,0,z,'coarse_dirt'); o.p(x,1,z,valla('spruce_fence')) if not(z==10 and x in(6,7,8)) else 0
            elif x in(4,10): o.p(x,0,z,AGUA if z<9 else 'coarse_dirt'); z==0 and (o.p(x,1,z,valla('spruce_fence')),o.p(x,0,-1,AGUA))
            elif x==7: o.p(x,0,z,'coarse_dirt')
            elif x<4: o.p(x,0,z,'farmland[moisture=7]'); o.p(x,1,z,f'beetroots[age={q.randint(1,3)}]')
            elif x<7: o.p(x,0,z,'farmland[moisture=7]'); o.p(x,1,z,f'potatoes[age={q.randint(3,7)}]')
            else:
                if x in(8,9,12): o.p(x,0,z,'podzol[snowy=false]' if z%3 else 'mycelium[snowy=false]'); o.p(x,1,z,q.choice(['brown_mushroom','red_mushroom','brown_mushroom','air']))
                else: o.p(x,0,z,'podzol[snowy=false]'); (z%4!=0) and o.p(x,1,z,'dark_oak_log[axis=z]'); (z%4!=0) and q.random()<.6 and o.p(x,2,z,q.choice(['brown_mushroom','red_mushroom']))
    # toldo de sombrero sobre las setas
    for x,z in((8,2),(13,2),(8,8),(13,8)): [o.p(x,y,z,TALLO) for y in(1,2,3,4)]
    for x in range(7,15):
        for z in range(1,10):
            if not(x in(7,14) and z in(1,9)): o.p(x,5,z,sombrero('red') if x in(7,14) or z in(1,9) else sombrero('red'))
    o.p(10,4,5,farol(True)); o.p(1,1,9,'composter[level=5]') ; o.p(0,2,10,farol()); o.p(14,2,10,farol()); o.p(7,1,1,valla('spruce_fence')); o.p(7,2,1,'carved_pumpkin[facing=south]'); o.meta.update(es='huerto',frente=(7,0,11),punto=(7,1,5)); return o
def corral(sem=1):
    o=Casa(P,sem); q=random.Random(sem)
    for x in range(0,13):
        for z in range(0,11):
            o.p(x,0,z,'mycelium[snowy=false]' if q.random()<.7 else 'podzol[snowy=false]')
            if x in(0,12) or z in(0,10): o.p(x,1,z,valla('dark_oak_fence'))
            elif q.random()<.08: o.p(x,1,z,q.choice(['red_mushroom','brown_mushroom']))
    o.p(6,1,10,porton('dark_oak','south',False)); o.f(1,1,1,4,3,3,None); 
    for x,z in((1,1),(5,1),(1,4),(5,4)): [o.p(x,y,z,TALLO) for y in(1,2)]
    for x in range(0,7):
        for z in range(0,6): 
            if not(x in(0,6) and z in(0,5)): o.p(x,3,z,sombrero('brown'))
    o.f(2,1,1,4,1,1,'hay_block[axis=y]'); o.p(3,2,1,None); o.f(9,0,2,10,0,3,AGUA); o.p(3,2,3,farol(True)); o.p(12,2,10,farol())
    for i in range(3): o.vive(5+i*2,1,6+i%2,'mooshroom',Type='red' if i else 'brown')
    o.meta.update(es='corral',frente=(6,0,11),punto=(6,1,8)); return o
def corro(sem=1):
    """un lugar solo para estar: bancos de tronco alrededor de la brasa, bajo tres setas"""
    o=Seta(P,sem); o.disco(0,0,0,5.3,['podzol[snowy=false]','moss_block','coarse_dirt']); o.p(0,0,0,'cobblestone'); o.p(0,1,0,fogata())
    for a in range(0,360,60):
        x,z=round(3.4*math.cos(math.radians(a))),round(3.4*math.sin(math.radians(a))); f='west' if x<-1 else 'east' if x>1 else 'north' if z<0 else 'south'; o.p(x,1,z,esc('spruce',f))
    for x,z,h,r,c in((-6,-3,6,3,'red'),(5,-5,8,4,'brown'),(6,4,4,2,'red')):
        for y in range(0,h): o.p(x,y,z,TALLO)
        o.cap(x,z,h,r,'domo' if c=='red' else 'plana',c,0,hueco=False); o.p(x-1 if x>0 else x+1,h-1,z,farol(True))
    o.meta.update(es='estar',frente=(0,0,6),punto=(2,1,2)); return o
def plaza(sem=1):
    """la seta de la plaza: vieja, enorme, con la campana colgada bajo el sombrero y una vuelta de bancos"""
    o=Seta(P,sem); o.disco(0,0,0,7.4,['mud_bricks','packed_mud','mossy_cobblestone','packed_mud'])
    for y in range(0,13): o.disco(0,y,0,2.3 if y<2 else 1.5,TALLO)
    o.cap(0,0,13,9.4,'domo','brown',0,hueco=True,sem=sem)
    for a in range(0,360,45):
        x,z=round(3.6*math.cos(math.radians(a))),round(3.6*math.sin(math.radians(a))); f='west' if x<-2 else 'east' if x>2 else 'north' if z<0 else 'south'; o.si(x,1,z,esc('dark_oak',OPU[f])) if a%90 else None
    o.p(0,3,2,'dark_oak_log[axis=z]') ; o.p(0,3,3,'dark_oak_log[axis=z]'); o.p(0,3,4,'dark_oak_log[axis=z]'); o.p(0,3,5,'dark_oak_log[axis=z]'); o.p(0,2,5,'bell[attachment=ceiling,facing=south,powered=false]'); o.lucecitas(0,0,13,8.6,8,sem); 
    for i,(x,z) in enumerate(((2,0),(-2,0),(0,-2),(1,1),(-1,-1))): 
        for a in range(-1,2):
            for b in range(-1,2):
                k=(x+a,6+i,z+b); 
                if o.g(*k) is None and abs(a)+abs(b)<2: o.p(*k,sombrero('red' if i%2 else 'brown'))
    o.meta.update(es='plaza',frente=(0,0,8),punto=(2,1,5)); return o
def farola(alto=3,col='red'):
    """un farol que es una seta"""
    o=O(); [o.p(0,y,0,TALLO) for y in range(alto)]; [o.p(a,alto,b,sombrero(col)) for a in(-1,0,1) for b in(-1,0,1)]; o.p(0,alto+1,0,sombrero(col)); o.p(1,alto-1,0,farol(True)); return o

def grande(h,r,col,forma,sem):
    o=Seta(P,sem); [o.p(0,y,0,TALLO) for y in range(h)]
    if r>3: [o.p(a,y,b,TALLO) for y in range(2) for a,b in((1,0),(-1,0),(0,1),(0,-1))]
    o.cap(0,0,h,r,forma,col,0,hueco=False,sem=sem); r>2 and o.p(1,h-1,0,farol(True)); return o
T='hongal'
def piezas():
    from guarda import pieza,gente,bicho
    G=dict(casa=[pieza(T,'casa_a',chica(1,'brown','domo')),pieza(T,'casa_b',chica(2,'red','cono')),pieza(T,'casa_c',dos(3,'red','domo')),pieza(T,'casa_d',dos(4,'brown','campana')),pieza(T,'casa_e',gemela(5)),pieza(T,'casa_f',capullo(6)),pieza(T,'casa_g',gemela(7,'brown','brown').espejo()),pieza(T,'casa_h',capullo(8,'red').espejo())])
    for n,f in dict(alcaldia=alcaldia,taberna=taberna,copias=copias,bodega=bodega,curandera=curandera,guardia=guardia,secadero=secadero,filtro=filtro,huerto=huerto,corral=corral,corro=corro,plaza=plaza).items(): G[n]=[pieza(T,n+'_a',f())]
    gente(T,'swamp'); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat'); return G
def plano(id='hongal_a',sem=1):
    from plano import Plano
    p=Plano(id,T,124,124,sem,tope=10,agua=25); p.grupos=piezas()
    p.letra('.','libre',lleno={'mycelium':6,'podzol':2,'moss_block':2,'grass_block':1},planta={'fern':3,'grass':2,'red_mushroom':3,'brown_mushroom':4,'moss_carpet':3},brota=.22,muro={'mossy_cobblestone':2,'mossy_stone_bricks':1,'cobblestone':1})
    p.letra('v','libre',lleno={'mycelium':1},planta={'red_mushroom':3,'brown_mushroom':4,'moss_carpet':1},brota=.55)
    M={'mossy_cobblestone':2,'mossy_stone_bricks':2,'mud_bricks':1}
    p.letra('=','piso',lleno={'coarse_dirt':4,'packed_mud':3,'dirt_path':3},media={'mud_brick_slab':2,'spruce_slab':1},muro=M,baranda='spruce_fence')
    p.letra('p','piso',lleno={'mud_bricks':3,'packed_mud':5,'coarse_dirt':1},muro=M); p.letra('s','piso',lleno={'mycelium':5,'podzol':2,'coarse_dirt':2},planta={'red_mushroom':1,'brown_mushroom':2,'fern':1},brota=.12,muro=M)
    p.letra(',','piso',lleno={'moss_block':4,'mossy_cobblestone':1,'podzol':2},planta={'fern':2,'moss_carpet':3,'grass':1,'blue_orchid':1},brota=.35,muro=M)
    p.letra('~','agua',bajo={'clay':1,'gravel':2,'sand':1}); p.letra('#','puente',media='spruce_slab',bajo='gravel')
    c=62; p.pinta('.',p.blob(c,c,54,3,.07)); pz=p.zona('plaza',p.disco(c,c,10.5),'p',pisa=True); p.pieza('plaza',c,c+8)
    # arriba el pantano; el filtro, justo abajo
    f=p.solar('filtro',c,38,0,atras=0); A=set(p.blob(c,11,8,5,.2))|set(p.rect(c-2,14,c+2,19)); L=[k for k in A if p.n[k[1]][k[0]]==-1]; pa=p.zona('pantano',L,'~',pesa=80)
    for x,z in {(x+a,z+b) for x,z in L for a in(-1,0,1) for b in(-1,0,1)}:
        if p.en(x,z) and p.n[z][x]==-1: p.s[z][x]=','; p.n[z][x]=('z',pa)
    p.bajo(pa,f,3,3)
    al=p.solar('alcaldia',48,48,3); p.solar('copias',75,49,1); p.solar('curandera',75,74,1); p.solar('bodega',47,75,3); p.solar('taberna',98,62,1); p.solar('secadero',26,62,3)
    h1=p.solar('huerto',44,104,1,atras=0); h2=p.solar('huerto',71,104,3,atras=0); p.solar('corral',86,99,2); p.solar('corro',82,26,0); p.solar('guardia',103,108,2)
    CA=[(98,36,1),(98,89,1),(26,36,3),(26,88,3),(41,28,0),(27,104,2)]
    for q in CA: p.solar('casa',*q)
    # el agua limpia sale del filtro, rodea la plaza, pasa entre los dos huertos y termina en una poza
    x0,z0=p.loc(c,38,0,-4,0); ca=p.canal('acequia',[[(x0,z0),(x0-3,z0+4),(51,47),(50,54)],[(50,55),(49.6,62),(50,69),(53,75)],[(53,76),(56,84),(57,92),(57,95)],[(57,96),(57,112)],[(57,113),(57,115)]])
    p.iguala(ca[0],f); p.iguala(ca[0],al); p.iguala(ca[3],h1); p.iguala(ca[3],h2); po=p.zona('poza',p.blob(58,118,4,9),'~'); p.iguala(ca[4],po)
    for x,z in {(x+a,z+b) for x,z in p.zonas[po]['c'] for a in(-1,0,1) for b in(-1,0,1)}:
        if p.en(x,z) and p.n[z][x]==-1: p.s[z][x]=','; p.n[z][x]=('z',po)
    p.iguala(ca[0],2+0) if False else None
    R=33; aro=lambda a:(c+R*math.cos(math.radians(a)),c+R*math.sin(math.radians(a)))
    p.calle([aro(a) for a in range(-58,239,14)],3); p.calle([(c+10,c),(97,c)],3); p.calle([(c-10,c),(27,c)],3); p.calle([(c,c-10),(c,39)],3); p.calle([(c+4,c+10),(67,80),(65,95)],3); p.calle([(65,95),(66,112),(72,123)],3)
    for k in list(p.solares):
        if k['de'] not in('plaza','filtro'): p.enlaza(k['x'],k['z'],k['g'])
    p.venas('v',(c,c),[q[:2] for q in CA]+[(c,20),(98,62),(26,62),(82,20),(57,110)],sem)
    for i,(h,r,co,fo) in enumerate(((7,3,'red','domo'),(8,4,'brown','plana'),(10,5,'red','domo'),(7,3,'brown','campana'),(12,6,'brown','domo'),(8,4,'red','cono'))): p.motivo(f'seta{i}',grande(h,r,co,fo,i))
    p.motivo('farol_r',farola(4,'red')); p.motivo('farol_c',farola(3,'brown')); q=O(); q.p(0,0,0,'shroomlight'); q.p(1,0,0,'moss_carpet'); p.motivo('nudo',q)
    p.junto(['farol_r','farol_c'],'=',9,sem); p.reparte([f'seta{i}' for i in range(6)],22,lejos=9,libre=2,sem=sem); p.reparte(['nudo'],16,'v',lejos=7,libre=0,sem=sem+1)
    p.gente=[['aldeano',c+a,c+b] for a,b in((-6,-5),(6,-5),(-7,2),(7,3),(-4,7),(5,7),(0,-8),(8,-1),(-8,-2),(3,-7),(-3,-7),(7,6),(-6,5),(2,9))]+[['gente/golem',c+5,c+1],['gente/gato',c-5,c-1],['gente/gato',c+1,c+9]]
    p.ronda(((30,40),(94,40),(94,86),(30,86)),'coarse_dirt')
    return p
def todo():
    r=[plano('hongal_a',1)]; [print(p.id,p.escribe(),'sin calle:',p.sueltos()) for p in r]; return r
