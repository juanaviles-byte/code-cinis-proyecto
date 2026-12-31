"""Los edificios que toda aldea tiene. Misma idea, distinto material, techo y remate segun la paleta; cada aldea les suma lo suyo."""
from kit import *
ATRIL=lambda f='south':f'lectern[facing={f},has_book=false,powered=false]'
def letrero(o,x,y,z,cara='south',m=None):
    """palo con un letrero colgando sobre la puerta"""
    dx,dz=DX[cara]; m=m or o.P.puerta; o.si(x+dx,y+1,z+dz,valla(o.P.valla)); o.si(x+dx,y,z+dz,f'{m}_hanging_sign[attached=false,rotation=0,waterlogged=false]' if False else farol(True,o.P.farol))
def alcaldia(P,s=1,torre=True):
    """dos pisos con portico de tres arcos y un torreon con campana chica: se ve desde cualquier calle"""
    o=Casa(P,s); y=o.cuerpo(0,0,12,8,alto=5,cada=4); y2=o.cuerpo(0,0,12,8,y0=5,alto=4,cada=4); o.f(1,5,1,11,5,7,P.piso); o.techar(0,0,12,8,y2+1 if P.tejado!='plano' else y2,'x')
    # portico
    o.f(2,0,9,10,0,11,P.base); o.f(2,5,9,10,5,11,P.piso)
    for x in(2,5,7,10): 
        for q in range(1,5): o.p(x,q,11,o.eje(P.poste,'y'))
    for x in range(2,11): o.p(x,4,11,o.eje(P.viga,'x')) if x not in(2,5,7,10) else 0; o.p(x,6,11,valla(P.valla))
    for z in(9,10): o.p(2,6,z,valla(P.valla)); o.p(10,6,z,valla(P.valla))
    o.entrada(6,8,alero=False,luz=False); o.meta['frente']=(6,0,12); o.puerta(6,6,8,P.puerta,'north'); [o.si(x,4,10,farol(True,P.farol)) for x in(4,8)]
    for x in(2,9): o.ventana(x,2,8,'south',ancho=2,postigo=False); o.ventana(x,7,8,'south',ancho=2)
    for z in(2,5): o.ventana(0,2,z,'west',ancho=2); o.ventana(12,2,z,'east',ancho=2); o.ventana(0,7,z,'west',ancho=2); o.ventana(12,7,z,'east',ancho=2)
    o.ventana(3,2,0,'north',ancho=2); o.ventana(8,7,0,'north',ancho=2)
    o.escalera(11,1,0,5,'south'); [o.p(11,5,z,AIRE) for z in(1,2,3,4)]; o.p(10,6,2,valla(P.valla)); o.p(10,6,3,valla(P.valla)); o.p(10,6,4,valla(P.valla))
    o.tabique(5,1,5,7,5,4,(5,6)); o.camas([(1,6,2,'north'),(3,6,2,'north')]); o.p(4,1,2,ATRIL()); o.p(2,1,1,'cartography_table')
    o.cuarto(1,1,1,10,5,7,'trabajar'); o.cuarto(1,6,1,4,9,7,'dormir'); o.cuarto(6,6,1,9,9,7,'estar'); o.luz(4,4,5); o.luz(8,4,5); o.luz(3,8,4); o.luz(8,8,4); o.meta['es']='alcaldia'
    if torre:
        t=max(k[1] for k in o.v if k[0]==6 and k[2]==4)+0
        for q in range(y2+1,t+4):
            for x in(4,8) if False else (5,7):
                for z in(3,5): o.p(x,q,z,o.eje(P.poste,'y'))
        for x in range(5,8):
            for z in range(3,6):
                if (x,t,z) in o.v: o.p(x,t+1,z,P.piso)
        o.cuatroaguas(5,3,7,5,t+4,vuelo=1); o.p(6,t+3,4,'bell[attachment=ceiling,facing=south,powered=false]' if False else farol(True,P.farol)); o.p(6,t+4,4,bloque(P.techo))
    return o
def taberna(P,s=1):
    """larga, con cocina, sala grande, terraza con mesas y piezas arriba"""
    o=Casa(P,s); y=o.cuerpo(0,0,14,8,alto=4,cada=7); y2=o.cuerpo(0,0,8,8,y0=4,alto=4); o.f(1,4,1,7,4,7,P.piso); o.techar(8,0,14,8,y+1 if P.tejado!='plano' else y,'x',punta=1); 
    for k in [k for k in o.v if k[0] in(7,8) and k[1]>4 and k[1]<=y2 and 0<k[2]<8 and k[0]==8]: o.v[k]=P.muro if isinstance(P.muro,str) else o.R.choice(P.muro)
    o.f(1,5,1,7,y2,7,AIRE); o.techar(0,0,8,8,y2+1 if P.tejado!='plano' else y2,'z')
    o.entrada(10,8); o.escalera(1,2,0,4,'south'); [o.p(1,4,z,AIRE) for z in(2,3,4)]; o.p(2,5,2,valla(P.valla)); o.p(2,5,3,valla(P.valla)); o.p(2,5,4,valla(P.valla))
    o.tabique(8,1,8,3,0,4); o.f(8,1,4,8,3,7,AIRE); o.p(8,4,4,o.eje(P.viga,'z')); 
    for z in range(4,8): o.p(8,4,z,o.eje(P.viga,'z'))
    o.ventana(3,2,8,'south',ancho=3,jardinera=True); o.ventana(12,2,8,'south'); o.ventana(3,6,8,'south',ancho=3,jardinera=True); o.ventana(14,2,3,'east',ancho=2); o.ventana(0,2,6,'west'); o.ventana(0,6,3,'west',ancho=2); o.ventana(4,2,0,'north',ancho=2); o.ventana(3,6,0,'north',ancho=2); o.ventana(11,2,0,'north',ancho=2)
    o.chimenea(6,-1,y2+5); o.p(6,1,0,fogata()); o.p(6,2,0,AIRE); [o.p(c,q,-1,P.hum) for q in(1,2,3) for c in(5,7)]
    o.p(9,1,1,'smoker[facing=south,lit=true]'); o.p(10,1,1,tonel('south')); o.p(10,2,1,tonel('south')); o.p(13,1,1,tonel()); o.p(13,2,1,tonel()) ; o.p(12,1,1,'water_cauldron[level=3]')
    o.camas([(4,5,2,'north'),(6,5,2,'north')]); o.cuarto(9,1,1,13,4,7,'cocinar'); o.cuarto(2,1,1,7,4,7,'estar'); o.cuarto(3,5,1,7,8,7,'dormir'); o.luz(11,3,4); o.luz(4,3,4); o.luz(5,7,5)
    # terraza
    o.f(0,0,9,7,0,13,P.piso); 
    for x in range(0,8): o.p(x,1,13,valla(P.valla)) if x not in(3,4) else 0
    for z in range(9,13): o.p(0,1,z,valla(P.valla))
    for x,z in((2,11),(6,11)): o.p(x,1,z,valla(P.valla)); o.p(x,2,z,f'{P.puerta}_pressure_plate[powered=false]'); o.p(x-1,1,z,esc(P.techo,'west')); o.p(x+1,1,z,esc(P.techo,'east'))
    for x in(0,7): o.p(x,1,13,valla(P.valla)); o.p(x,2,13,farol(False,P.farol))
    o.p(12,1,9,tonel()); o.p(13,1,9,tonel()); o.p(13,2,9,tonel('south')); letrero(o,9,3,8); o.meta.update(es='taberna',punto=(11,1,3)); return o
def copias(P,s=1):
    """alta, con ventanal al norte para la luz pareja y una vuelta de escalera"""
    o=Casa(P,s); y=o.cuerpo(0,0,8,8,alto=5); o.techar(0,0,8,8,y+1 if P.tejado!='plano' else y,'z'); 
    o.entrada(4,8); 
    for x in range(2,7): [o.p(x,q,0,valla(P.vidrio)) for q in(2,3,4,5)]
    o.p(4,2,0,o.eje(P.poste,'y')); [o.p(4,q,0,o.eje(P.poste,'y')) for q in(3,4,5)]
    o.ventana(2,2,8,'south',alto=3,postigo=False); o.ventana(6,2,8,'south',alto=3,postigo=False); o.ventana(8,2,3,'east',ancho=2,alto=3); o.ventana(0,2,5,'west',alto=2)
    if P.tejado in('llano','empinado'): 
        o.f(1,5,1,3,5,7,P.piso); o.f(4,5,1,7,5,7,AIRE); [o.p(3,6,z,valla(P.valla)) for z in(3,4,5,6,7)]; o.escalera(1,7,0,5,'north'); [o.p(1,5,z,AIRE) for z in(4,5,6,7)]; o.p(2,6,4,valla(P.valla)); o.p(2,6,5,valla(P.valla)); o.p(1,5,3,esc(P.techo,'north')); o.camas([(2,6,2,'north')]); o.cuarto(1,6,1,3,8,3,'dormir')
        [o.p(a,5,b,AIRE) for a,b in()] 
    else: o.camas([(1,1,2,'north')])
    for x,z in((3,2),(5,2),(6,5)): o.p(x,1,z,ATRIL('south'))
    o.cofre(7,1,1,'west','codecinis:cofres/aldea/copias'); o.cuarto(3 if P.tejado in('llano','empinado') else 2,1,1,7,4,7,'trabajar'); o.luz(5,4,4); o.meta.update(es='copias',punto=(4,1,4)); return o
def bodega(P,s=1):
    """galpon con porton ancho, toneles y sacos; todo lo que sobra esta aqui"""
    o=Casa(P,s); y=o.cuerpo(0,0,10,7,alto=5,cada=5); o.techar(0,0,10,7,y+1 if P.tejado!='plano' else y,'x')
    o.f(4,1,7,6,3,7,AIRE); 
    for x in(3,7): [o.p(x,q,7,o.eje(P.poste,'y')) for q in(1,2,3,4)]
    for x in(4,5,6): o.p(x,4,7,o.eje(P.viga,'x'))
    o.puerta(5,1,7,P.puerta); [o.p(x,q,7,P.puerta+'_planks' if P.puerta not in('iron',) else 'iron_bars') for x in(4,6) for q in(1,2,3)]; o.p(5,3,7,P.puerta+'_planks'); o.meta['frente']=(5,0,8); o.p(4,3,8,antorcha('south')); o.p(6,3,8,antorcha('south'))
    for x in(2,8): o.ventana(x,4,0,'north',alto=1,postigo=False); o.ventana(x,4,7,'south',alto=1,postigo=False)
    for x,z,n in((1,1,3),(2,1,2),(1,2,1),(9,1,3),(9,2,2),(8,1,1),(1,6,1),(9,6,2)): [o.p(x,q,z,tonel('up' if q==n else 'south')) for q in range(1,n+1)]
    o.p(4,1,1,'hay_block[axis=y]'); o.p(5,1,1,'hay_block[axis=x]'); o.p(4,2,1,'hay_block[axis=y]'); o.p(6,1,1,'composter[level=6]'); o.p(1,1,4,'chest[facing=east,type=single,waterlogged=false]',{'id':'minecraft:chest','LootTable':'codecinis:cofres/aldea/taller'}); o.luz(5,4,4); o.cuarto(2,1,2,8,5,6,'guardar')
    o.leña(11,1,5,'z'); o.p(-1,1,2,tonel()); o.p(-1,1,3,tonel()); o.p(-1,1,4,'hay_block[axis=y]'); o.meta.update(es='bodega',punto=(5,1,4)); return o
def curandera(P,s=1):
    """casa baja con galeria de vidrio donde crecen los remedios"""
    o=Casa(P,s); y=o.cuerpo(0,0,6,6,alto=4); o.techar(0,0,6,6,y+1 if P.tejado!='plano' else y,'z'); o.entrada(3,6); o.ventana(1,2,6,'south',postigo=False); o.ventana(5,2,6,'south',postigo=False); o.ventana(0,2,2,'west',ancho=2,jardinera=True); o.ventana(3,2,0,'north')
    for x in range(7,12):
        for z in range(1,7):
            b=x==11 or z in(1,6); o.p(x,0,z,P.base if b else 'grass_block[snowy=false]')
            for q in(1,2,3): o.p(x,q,z,(P.base if q==1 else 'glass') if b and not(x==11 and z in(1,6)) else o.eje(P.poste,'y') if b else AIRE)
            o.p(x,4,z,'glass' if not b else losa(P.techo))
    q_=random.Random(s)
    for x in(8,10):
        for z in range(2,6): o.p(x,1,z,q_.choice(['allium','oxeye_daisy','lily_of_the_valley','red_tulip','azure_bluet','fern','sweet_berry_bush[age=2]']))
    o.p(9,0,2,AGUA); o.p(6,1,4,AIRE); o.p(6,2,4,AIRE); o.p(7,1,4,AIRE)
    o.p(1,1,1,'brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]'); o.p(2,1,1,'water_cauldron[level=3]'); o.camas([(5,1,2,'north'),(1,1,5,'north')]); o.cuarto(1,1,1,5,4,5,'trabajar'); o.luz(3,3,3); o.chimenea(-1,1,y+4); o.p(9,3,4,farol(True)); o.meta.update(es='curar',punto=(3,1,3)); return o
def guardia(P,s=1,alto=9):
    """torre de vigia con escalera por dentro y corredor arriba"""
    o=Casa(P,s); 
    for y0 in range(0,alto,3): pass
    o.cuerpo(0,0,6,6,alto=alto,cada=0); 
    for q in(4,8): 
        for x in range(1,6): o.p(x,q,0,o.eje(P.viga,'x')); o.p(x,q,6,o.eje(P.viga,'x'))
        for z in range(1,6): o.p(0,q,z,o.eje(P.viga,'z')); o.p(6,q,z,o.eje(P.viga,'z'))
    # escalera en vuelta: tres por lado, descanso en cada esquina
    V=[(1,4,'north'),(1,3,'north'),(1,2,'north'),None,(2,1,'east'),(3,1,'east'),(4,1,'east'),None,(5,2,'south'),(5,3,'south'),(5,4,'south'),None,(4,5,'west'),(3,5,'west'),(2,5,'west'),None]; E={3:(1,1),7:(5,1),11:(5,5),15:(1,5)}; q=0; i=0
    while q<alto:
        k=i%16
        if V[k] is None: x,z=E[k]; o.p(x,q,z,bloque(P.techo))
        else:
            x,z,f=V[k]; q+=1; o.p(x,q,z,esc(P.techo,f)); q>1 and o.p(x,q-1,z,esc(P.techo,OPU[f],'top'))
        i+=1
    # arriba
    Y=alto; fin=(x,z); 
    for a in range(-1,8):
        for b in range(-1,8):
            if a in(-1,7) or b in(-1,7): o.p(a,Y,b,losa(P.techo,'top')); o.p(a,Y+1,b,valla(P.valla))
            elif a in(0,6) or b in(0,6): o.p(a,Y,b,P.piso)
            elif o.g(a,Y,b) in(None,AIRE) : 
                # se abre solo sobre los ultimos peldanos
                if not any(o.g(a,Y-d,b) not in(None,AIRE) and '_stairs' in o.g(a,Y-d,b) and 'bottom' in o.g(a,Y-d,b) for d in(1,2)): o.p(a,Y,b,P.piso)
    for a in(0,6):
        for b in(0,6): [o.p(a,Y+h,b,o.eje(P.poste,'y')) for h in(1,2,3)]
    o.cuatroaguas(0,0,6,6,Y+4); o.p(3,Y+4,3,bloque(P.techo)) ; o.p(3,Y+3,3,farol(True,P.farol)); o.entrada(3,6); [o.ventana(0,h,3,'west',postigo=False) for h in(5,)]; o.ventana(6,2,3,'east',postigo=False) if False else None; o.ventana(3,6,0,'north',postigo=False); o.p(3,2,0,valla(P.vidrio)); o.luz(3,4,3); o.cuarto(2,1,2,4,4,4,'guardar'); o.meta.update(es='guardia',punto=(3,Y+1,5)); return o
def huerto(P,s=1,w=13,d=9,cultivos=('wheat','carrots'),espanta=True):
    """campo cercado con surcos de agua que entran por atras (z=-1), desde el canal"""
    o=Casa(P,s); q=random.Random(s); S=[x for x in range(3,w,6)]
    for x in range(0,w+1):
        for z in range(0,d+1):
            if x in S and z<d: o.p(x,0,z,AGUA)
            elif x in(0,w) or z in(0,d) or x==w//2+(1 if w//2 in S else 0): o.p(x,0,z,'coarse_dirt' if q.random()<.4 else 'dirt_path')
            else: c=cultivos[(x//4)%len(cultivos)]; o.p(x,0,z,'farmland[moisture=7]'); o.p(x,1,z,f'{c}[age={q.randint(1,3) if c=="beetroots" else q.randint(3,7)}]')
            if x in(0,w) or z in(0,d): o.p(x,1,z,valla(P.valla))
    for x in S: o.p(x,0,-1,AGUA)
    m=w//2+(1 if w//2 in S else 0); o.p(m,1,d,porton(P.valla.replace('_fence',''),'south',True) if P.valla.endswith('_fence') else None); o.p(1,1,d-1,'composter[level=4]'); o.p(0,2,d,farol(False,P.farol)); o.p(w,2,d,farol(False,P.farol))
    if espanta: o.p(m,1,1,valla(P.valla)); o.p(m,2,1,'hay_block[axis=y]'); o.p(m,3,1,'carved_pumpkin[facing=south]')
    o.meta.update(es='huerto',frente=(m,0,d+1),punto=(m,1,d//2)); return o
def corral(P,s=1,bichos=('cow','cow','sheep','chicken'),w=12,d=10,suelo='grass_block[snowy=false]'):
    """corral con cobertizo, abrevadero y pasto guardado"""
    o=Casa(P,s); q=random.Random(s)
    for x in range(0,w+1):
        for z in range(0,d+1):
            o.p(x,0,z,suelo if q.random()<.75 else 'coarse_dirt')
            if x in(0,w) or z in(0,d): o.p(x,1,z,valla(P.valla))
    o.p(w//2,1,d,porton(P.valla.replace('_fence','') if P.valla.endswith('_fence') else 'spruce','south',False)); 
    for x in(1,w//2): 
        for z in(1,4): [o.p(x,h,z,o.eje(P.poste,'y')) for h in(1,2,3 if z==1 else 2)]
    for x in range(0,w//2+2):
        for z in range(0,6): o.p(x,4-(z//2) if z<6 else 2,z,losa(P.techo,'top' if z%2==0 else 'bottom')) if P.tejado!='plano' else o.p(x,3,z,losa(P.techo))
    for x in range(2,w//2): o.p(x,1,1,'hay_block[axis=x]')
    for x in range(w-4,w-1): o.p(x,0,2,AGUA)
    o.p(w,2,d,farol(False,P.farol)); o.p(0,2,d,farol(False,P.farol)); o.p(1,1,5,'composter[level=2]')
    for i,b in enumerate(bichos): o.vive(3+(i*2)%(w-5),1,6+i%3,b)
    o.meta.update(es='corral',frente=(w//2,0,d+1),punto=(w//2,1,d-1)); return o
def pozo(P,s=1):
    """pozo con brocal, techito, balde y bebedero"""
    o=Casa(P,s); o.f(-2,0,-2,2,0,2,P.base); o.f(-1,1,-1,1,1,1,P.base); o.p(0,1,0,None)
    for h in range(-6,1): 
        for a in(-1,0,1):
            for b in(-1,0,1): o.p(a,h,b,P.base) if (a or b) else o.p(0,h,0,AGUA)
    o.p(0,1,0,AIRE); 
    for x in(-2,2): [o.p(x,h,0,o.eje(P.poste,'y') if h<4 else o.eje(P.poste,'y')) for h in(1,2,3)]; 
    o.f(-2,4,0,2,4,0,o.eje(P.viga,'x')); o.p(0,3,0,cadena()); o.p(0,2,0,cadena()); 
    for x in range(-3,4): o.p(x,4,-1,esc(P.techo,'south')); o.p(x,4,1,esc(P.techo,'north')); o.p(x,5,0,losa(P.techo))
    o.p(3,1,1,'water_cauldron[level=3]'); o.p(3,1,0,tonel()); o.meta.update(es='agua',frente=(0,0,3),punto=(0,1,2)); return o
def descanso(P,s=1,arbol='oak'):
    """una sombra con bancas: lugar solo para estar"""
    o=Casa(P,s); q=random.Random(s)
    for x in range(-3,4):
        for z in range(-3,4):
            if abs(x)+abs(z)<6: o.p(x,0,z,'grass_block[snowy=false]' if max(abs(x),abs(z))<2 else 'dirt_path' if q.random()<.7 else 'coarse_dirt')
    for h in range(1,6): o.p(0,h,0,f'{arbol}_log[axis=y]')
    for h,r in((4,2.6),(5,3.2),(6,2.8),(7,1.8)):
        for x in range(-4,5):
            for z in range(-4,5):
                if math.hypot(x,z)<=r+q.random()*.5: o.si(x,h,z,hoja(arbol))
    for x,z,f in((-2,0,'west'),(2,0,'east'),(0,-2,'north'),(-1,-2,'north'),(1,-2,'north')): o.p(x,1,z,esc(P.techo,f))
    o.p(-2,1,2,valla(P.valla)); o.p(-2,2,2,farol(False,P.farol)); o.meta.update(es='estar',frente=(0,0,4),punto=(0,1,2)); return o
COMUNES=dict(alcaldia=alcaldia,taberna=taberna,copias=copias,bodega=bodega,curandera=curandera,guardia=guardia,huerto=huerto,corral=corral,pozo=pozo,descanso=descanso)
