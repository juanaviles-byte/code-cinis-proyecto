"""Las partes de una casa: muros con entramado, techos con volumen, ventanas con postigo, chimeneas, escaleras que se suben caminando.
Frente al sur (z mayor). y=0 es el piso, a ras de la calle."""
from obra import *
class Pal:
    """una manera de construir: de que es cada parte"""
    def __init__(s,**k):
        d=dict(base=['cobblestone','cobblestone','mossy_cobblestone','stone_bricks'],muro=['white_terracotta'],poste='stripped_spruce_log',viga='stripped_spruce_log',piso='spruce_planks',techo='spruce',techo2=None,cumbre='spruce',borde='dark_oak',vidrio='glass_pane',puerta='spruce',valla='spruce_fence',tapa='spruce',cama='white',farol='lantern',relleno=None,hum='bricks',flor=['potted_poppy','potted_azalea_bush','potted_oxeye_daisy'],fronton=None,tejado='llano'); d.update(k); s.__dict__.update(d); s.fronton=s.fronton or s.muro; s.techo2=s.techo2 or s.techo
    def con(s,**k): r=Pal(); r.__dict__.update(s.__dict__); r.__dict__.update(k); return r
def bloque(m):  # el bloque entero del que sale una escalera o losa
    F={'stone_brick':'stone_bricks','deepslate_tile':'deepslate_tiles','deepslate_brick':'deepslate_bricks','brick':'bricks','mud_brick':'mud_bricks','prismarine_brick':'prismarine_bricks','nether_brick':'nether_bricks','red_nether_brick':'red_nether_bricks','quartz':'quartz_block','polished_blackstone_brick':'polished_blackstone_bricks','mossy_stone_brick':'mossy_stone_bricks','purpur':'purpur_block'}
    if m in F: return F[m]
    if m in('oak','spruce','birch','jungle','acacia','dark_oak','mangrove','cherry','bamboo','crimson','warped'): return m+'_planks'
    return m
class Casa(O):
    def __init__(s,P,semilla=1): super().__init__(semilla); s.P=P; s.zonas=[]; s.meta={'cuartos':[],'es':'casa'}
    # ---- cuerpo
    def cuerpo(s,x0,z0,x1,z1,y0=0,alto=4,P=None,cada=0,piso=True,base=1,sin=(),viga=True):
        """caja con zocalo de piedra, postes y viga de remate. sin: lados que no llevan muro. Devuelve la altura del remate"""
        P=P or s.P; Y=y0+alto
        if piso:
            s.f(x0,y0,z0,x1,y0,z1,P.piso)
            for x in range(x0,x1+1):
                for z in range(z0,z1+1):
                    if x in(x0,x1) or z in(z0,z1): s.p(x,y0,z,P.base if y0==0 else tronco(P.viga,'x' if z in(z0,z1) else 'z') if 'log' in P.viga or 'wood' in P.viga or 'stem' in P.viga or 'pillar' in P.viga or 'basalt' in P.viga else P.viga)
        for y in range(y0+1,Y+1):
            for x in range(x0,x1+1):
                for z in range(z0,z1+1):
                    b=(x==x0 and 'w') or (x==x1 and 'e') or '' ; c=(z==z0 and 'n') or (z==z1 and 's') or ''
                    if not b and not c: s.p(x,y,z,AIRE); continue
                    if (b in sin or not b) and (c in sin or not c): s.p(x,y,z,AIRE); continue
                    esq=b and c; po=esq or cada and ((c and (x-x0)%cada==0) or (b and (z-z0)%cada==0))
                    if po: s.p(x,y,z,s.eje(P.poste,'y'))
                    elif y==Y and viga: s.p(x,y,z,s.eje(P.viga,'x' if c else 'z'))
                    elif y-y0<=base and y0==0: s.p(x,y,z,P.base)
                    else: s.p(x,y,z,P.muro)
        return Y
    @staticmethod
    def eje(m,a): return tronco(m,a) if any(q in m for q in('log','wood','stem','hyphae','pillar','basalt','deepslate[','bamboo_block')) and '[' not in m and not m.endswith('planks') and m not in('smooth_basalt','mushroom_stem') else m
    # ---- techos
    def dosaguas(s,x0,z0,x1,z1,y,eje='x',P=None,vuelo=1,punta=1,alto=1,hueco=True,frontones=True,media=False):
        """eje: hacia donde corre la cumbrera. vuelo: cuanto sale el alero; punta: cuanto sale en los frontones; alto 1 normal, 2 empinado; media=True: tendido, con losas"""
        P=P or s.P; X0,X1,Z0,Z1=(x0,x1,z0,z1) if eje=='x' else (z0,z1,x0,x1)   # en ejes propios: u a lo largo, w a lo ancho
        ancho=Z1-Z0+1+2*vuelo; n=(ancho+1)//2
        def pon(u,yy,w,b): s.p(*((u,yy,w) if eje=='x' else (w,yy,u)),b)
        def hay(u,yy,w): return s.g(*((u,yy,w) if eje=='x' else (w,yy,u)))
        a1,a2=('south','north') if eje=='x' else ('east','west'); T=P.techo; T2=P.techo2; B=P.borde
        def tej(u,i): return (B if u in(X0-punta,X1+punta) else (T2 if s.R.random()<.08 else T))
        cima=y
        for i in range(n):
            wa,wb=Z0-vuelo+i,Z1+vuelo-i
            if media: yy=y+i//2; tipo='bottom' if i%2==0 else 'top'
            else: yy=y+i*alto
            cima=yy
            for u in range(X0-punta,X1+punta+1):
                m=tej(u,i)
                if wa==wb: pon(u,yy,wa,losa(m,tipo) if media else losa(P.cumbre) if u not in(X0-punta,X1+punta) or True else 0); continue
                if media: pon(u,yy,wa,losa(m,tipo)); pon(u,yy,wb,losa(m,tipo)); continue
                pon(u,yy,wa,esc(m,a1)); pon(u,yy,wb,esc(m,a2))
                for q in range(1,alto): pon(u,yy+q,wa,bloque(m)); pon(u,yy+q,wb,bloque(m)) if False else pon(u,yy+q,wb,bloque(m))
                # lo de abajo del alero, para que tenga cuerpo
                if u in(X0-punta,X1+punta) and i>0: pon(u,yy-1,wa,esc(m,a2,'top')) if hay(u,yy-1,wa) is None else 0; pon(u,yy-1,wb,esc(m,a1,'top')) if hay(u,yy-1,wb) is None else 0
            if wb-wa==1 and not media:
                for u in range(X0-punta,X1+punta+1): pon(u,yy+alto,wa,losa(P.cumbre)); pon(u,yy+alto,wb,losa(P.cumbre))
            # fronton y hueco
            for q in range(alto if not media else 1):
                for w in range(max(wa+1,Z0),min(wb,Z1+1)):
                    if Z0<=w<=Z1:
                        for u in(X0,X1):
                            if frontones and hay(u,yy+q,w) in(None,AIRE): pon(u,yy+q,w,s.eje(P.poste,'y') if w==(Z0+Z1)//2 and i<n-2 and P.poste else P.fronton)
                        if hueco:
                            for u in range(X0+1,X1):
                                if hay(u,yy+q,w) is None: pon(u,yy+q,w,AIRE)
            if media and i%2==0:
                for w in range(max(wa+1,Z0),min(wb,Z1+1)):
                    for u in range(X0+1,X1):
                        if hay(u,yy,w) is None: pon(u,yy,w,AIRE)
        return cima
    def cuatroaguas(s,x0,z0,x1,z1,y,P=None,vuelo=1,hasta=99,linterna=False):
        P=P or s.P; i=0
        while True:
            a,b,c,d=x0-vuelo+i,z0-vuelo+i,x1+vuelo-i,z1+vuelo-i
            if a>c or b>d or i>=hasta: break
            for x in range(a,c+1):
                for z in range(b,d+1):
                    if x in(a,c) or z in(b,d):
                        m=P.techo2 if s.R.random()<.08 else P.techo
                        if a==c or b==d: s.p(x,y+i,z,losa(P.cumbre)); continue
                        f='south' if z==b else 'north' if z==d else 'east' if x==a else 'west'; s.p(x,y+i,z,esc(m,f))
                    elif s.g(x,y+i,z) is None: s.p(x,y+i,z,AIRE)
            i+=1
        if hasta<99:
            for x in range(x0-vuelo+i,x1+vuelo-i+1):
                for z in range(z0-vuelo+i,z1+vuelo-i+1): s.p(x,y+i,z,losa(P.cumbre))
        return y+i
    def terraza(s,x0,z0,x1,z1,y,P=None,pretil=True):
        """techo plano con pretil"""
        P=P or s.P; s.f(x0,y,z0,x1,y,z1,P.muro)
        if pretil:
            for x in range(x0,x1+1):
                for z in range(z0,z1+1):
                    if x in(x0,x1) or z in(z0,z1): s.p(x,y+1,z,losa(P.cumbre) if (x+z)%2 or not(x in(x0,x1) and z in(z0,z1)) else bloque(P.cumbre))
        return y+1
    def cono(s,cx,cz,r,y,H,P=None,curva=1.0,mat=None,hueco=True,tapa_=None):
        P=P or s.P; mat=mat or [bloque(P.techo)]
        def den(x,z,i): q=max(0,1-i/H)**curva; return q>0 and (x-cx)**2+(z-cz)**2<=(r*q)**2+.2
        for i in range(math.ceil(H)):
            for x in range(math.floor(cx-r)-1,math.ceil(cx+r)+2):
                for z in range(math.floor(cz-r)-1,math.ceil(cz+r)+2):
                    if not den(x,z,i): continue
                    borde=not all(den(x+a,z+b,i) for a,b in((1,0),(-1,0),(0,1),(0,-1)))
                    if borde or not den(x,z,i+1): s.p(x,y+i,z,mat)
                    elif hueco and s.g(x,y+i,z) is None: s.p(x,y+i,z,AIRE)
        t=max((k[1] for k in s.v if k[0]==round(cx) and k[2]==round(cz)),default=y)
        if tapa_: s.p(round(cx),t+1,round(cz),tapa_)
        return t
    # ---- detalles
    def ventana(s,x,y,z,cara,alto=2,ancho=1,postigo=True,jardinera=False,vidrio=None):
        """cara: hacia donde mira. x,z el primer vidrio (crece hacia el este o el sur)"""
        P=s.P; dx,dz=DX[cara]; lx,lz=(1,0) if dz else (0,1); vi=vidrio or P.vidrio; vi=valla(vi) if vi.endswith(('pane','bars')) else vi
        for i in range(ancho):
            for q in range(alto): s.p(x+lx*i,y+q,z+lz*i,vi)
            if jardinera and s.g(x+lx*i+dx,y-1,z+lz*i+dz) is None: s.p(x+lx*i+dx,y-1,z+lz*i+dz,tapa(P.tapa,cara,False,'top')); s.p(x+lx*i+dx,y,z+lz*i+dz,P.flor)
        if postigo:
            for i,l in((-1,-1),(ancho,1)):
                a,c=x+lx*i+dx,z+lz*i+dz
                for q in range(alto):
                    if s.g(a,y+q,c) is None and s.g(a-dx,y+q,c-dz) not in(None,AIRE): s.p(a,y+q,c,tapa(P.tapa,cara,True))
    def entrada(s,x,z,cara='south',y=0,alero=True,luz=True,puerta=None,bis='left'):
        """puerta con su alero y su farol; deja libre el paso y anota el frente"""
        P=s.P; dx,dz=DX[cara]; s.puerta(x,y+1,z,puerta or P.puerta,OPU[cara],bis); lx,lz=(1,0) if dz else (0,1)
        for q in(1,2): 
            if s.g(x+dx,y+q,z+dz) not in(None,): s.p(x+dx,y+q,z+dz,None)
        if alero:
            for i in(-1,0,1): s.si(x+dx+lx*i,y+3,z+dz+lz*i,esc(P.techo,OPU[cara])) if s.g(x+dx+lx*i,y+3,z+dz+lz*i) is None else 0
        if luz and s.g(x+dx+lx,y+2,z+dz+lz) is None and s.g(x+lx,y+2,z+lz) not in(None,AIRE) and lleno(s.g(x+lx,y+2,z+lz)): s.p(x+dx+lx,y+2,z+dz+lz,antorcha(cara))
        if 'frente' not in s.meta: s.meta['frente']=(x+dx,y,z+dz)
    def chimenea(s,x,z,y1,y0=0,hogar=None,m=None,ancha=True):
        """tiro de ladrillo con brasas abajo; hogar: hacia donde se abre adentro"""
        m=m or s.P.hum
        for y in range(y0+1,y1+1): s.p(x,y,z,m)
        if hogar: s.p(x,y0+1,z,fogata()); s.p(x,y0,z,m)
        s.p(x,y1+1,z,fogata())
        for f,(a,c) in DX.items():
            if s.g(x+a,y1+1,z+c) in(None,AIRE): s.p(x+a,y1+1,z+c,tapa(s.P.tapa,f))
    def escalera(s,x,z,y0,n,sube,m=None,ancho=1,baranda=True):
        """n peldanos que se suben caminando, desde (x,z) hacia 'sube'; abre el piso de arriba"""
        m=m or s.P.techo; dx,dz=DX[sube]; lx,lz=(1,0) if dz else (0,1)
        for i in range(n):
            for w in range(ancho):
                X,Z=x+dx*i+lx*w,z+dz*i+lz*w; s.p(X,y0+1+i,Z,esc(m,sube))
                if i: s.p(X,y0+i,Z,esc(m,OPU[sube],'top'))
                for h in range(1,4): 
                    if y0+1+i+h<=y0+n+3 and s.g(X,y0+1+i+h,Z) not in(None,AIRE): s.p(X,y0+1+i+h,Z,AIRE)
    def piso(s,x0,z0,x1,z1,y,m=None): s.f(x0,y,z0,x1,y,z1,m or s.P.piso)
    def tabique(s,x0,z0,x1,z1,y0,alto,paso=None,m=None):
        m=m or s.P.muro
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                for y in range(y0+1,y0+alto+1): s.p(x,y,z,m)
        if paso:
            for y in(1,2): s.p(paso[0],y0+y,paso[1],AIRE)
    def cuarto(s,x0,y0,z0,x1,y1,z1,que): s.meta['cuartos'].append([x0,y0,z0,x1,y1,z1,que])
    def camas(s,L,c=None):
        for x,y,z,f in L: s.cama(x,y,z,f,c or s.P.cama)
    def luz(s,x,y,z):
        """farol que cuelga de lo que haya arriba; si queda alto, con cadena"""
        t=y
        while t<y+12 and s.g(x,t+1,z) in(None,AIRE): t+=1
        if t>=y+12: return
        for q in range(y+1,t+1): s.p(x,q,z,cadena())
        s.p(x,y,z,farol(True,s.P.farol))
    def leña(s,x,z,n,eje='x',m='spruce_log',y=1):
        for i in range(n):
            X,Z=(x+i,z) if eje=='x' else (x,z+i)
            for q in range(2 if i%3!=2 else 1): s.si(X,y+q,Z,tronco(m,'z' if eje=='x' else 'x'))
    def porche(s,x0,z0,x1,z1,y,P=None,piso=True,cara='south',techo=True):
        """corredor delante: postes, piso y techo de media agua. z1 es el borde de afuera"""
        P=P or s.P
        if piso: s.f(x0,0,z0,x1,0,z1,P.piso)
        for x in(x0,x1): 
            for q in range(1,y): s.p(x,q,z1,valla(P.valla))
        if techo:
            for x in range(x0-1,x1+2):
                for z in range(z0,z1+2): 
                    d=z1+1-z; s.p(x,y+d//2,z,losa(P.techo,'bottom' if d%2==0 else 'top'))
    def techar(s,x0,z0,x1,z1,y,eje='x',P=None,**k):
        """el techo segun la manera de cada aldea"""
        P=P or s.P; t=P.tejado
        if t=='llano': return s.dosaguas(x0,z0,x1,z1,y,eje,P,**k)
        if t=='empinado': return s.dosaguas(x0,z0,x1,z1,y,eje,P,alto=2,**k)
        if t=='tendido': return s.dosaguas(x0,z0,x1,z1,y,eje,P,media=True,**k)
        if t=='cuatro': return s.cuatroaguas(x0,z0,x1,z1,y,P)
        if t=='mixto': return s.cuatroaguas(x0,z0,x1,z1,y,P) if (x1-x0+z1-z0)%2 else s.dosaguas(x0,z0,x1,z1,y,eje,P,**k)
        if t=='plano': return s.terraza(x0,z0,x1,z1,y,P)
        raise KeyError(t)
CAMAS=('white','light_gray','brown','red','green','blue','yellow','orange','cyan')
# ------------------------------------------------------------------ viviendas: siete plantas distintas
def cabana(P,s=1):
    """un cuarto, chimenea al costado y un alero para la lena"""
    o=Casa(P,s); y=o.cuerpo(0,0,7,5,alto=4); o.techar(0,0,7,5,y+1 if P.tejado!='plano' else y,'x')
    o.entrada(4,5); o.ventana(2,2,5,'south',jardinera=True); o.ventana(6,2,5,'south',postigo=False); o.ventana(3,2,0,'north',ancho=2); o.ventana(7,2,2,'east',ancho=2)
    o.chimenea(-1,3,y+3); o.p(0,1,3,fogata()); o.p(0,2,3,AIRE); o.p(0,3,3,P.hum); [o.p(-1,q,c,P.hum) for q in(1,2) for c in(2,4)]
    o.camas([(1,1,2,'north')]); o.cuarto(1,1,1,6,4,4,'dormir'); o.luz(3,3,3)
    o.leña(-2,0,2,'z'); o.p(8,1,0,tonel()); o.p(8,1,1,'composter[level=3]') if s%2 else None; return o
def ele(P,s=1):
    """dos cuerpos en ele: el dormitorio sale hacia la calle"""
    o=Casa(P,s); y=o.cuerpo(0,0,9,5,alto=4); o.cuerpo(0,5,4,9,alto=4)
    o.techar(0,0,9,5,y+1 if P.tejado!='plano' else y,'x'); q=O(s)
    v=dict(o.v); o2=Casa(P,s); o2.v=dict(v); o2.techar(0,4,4,9,y+1 if P.tejado!='plano' else y,'z')
    for k,b in o2.v.items():
        if v.get(k)!=b and not(b==AIRE and v.get(k) not in(None,)): 
            if v.get(k) is None or k[2]>5 or (b!=AIRE and v[k]==AIRE and False): o.v[k]=b
    o.f(1,1,5,3,y-1,5,P.muro); [o.p(2,h,5,AIRE) for h in(1,2)]; o.f(1,1,6,3,y,8,AIRE)
    o.entrada(6,5); o.ventana(8,2,5,'south',postigo=False); o.ventana(2,2,9,'south',jardinera=True); o.ventana(0,2,7,'west'); o.ventana(3,2,0,'north'); o.ventana(6,2,0,'north'); o.ventana(9,2,2,'east')
    o.camas([(1,1,8,'north'),(3,1,8,'north')]); o.cuarto(1,1,1,8,4,4,'estar'); o.cuarto(1,1,6,3,4,8,'dormir'); o.chimenea(9,0,y+4,ancha=False); o.luz(5,3,2); o.luz(2,3,7)
    o.p(5,1,7,valla(P.valla)); o.p(5,2,7,farol()); return o
def alta(P,s=1):
    """dos pisos; el de arriba vuela sobre la calle"""
    o=Casa(P,s); y=o.cuerpo(0,1,7,7,alto=4); y2=o.cuerpo(0,0,7,8,y0=4,alto=4) if P.tejado!='plano' else o.cuerpo(0,1,7,7,y0=4,alto=4)
    z1=8 if P.tejado!='plano' else 7; z0=0 if P.tejado!='plano' else 1
    o.f(1,4,2,6,4,6,P.piso)
    if z1==8: 
        for x in range(0,8): 
            for z,f in((0,'south'),(8,'north')): o.p(x,4,z,o.eje(P.viga,'x')); 
        for x in(0,7): o.p(x,3,8,esc(P.borde,'north','top')); o.p(x,3,0,esc(P.borde,'south','top'))
    o.techar(0,z0,7,z1,y2+1 if P.tejado!='plano' else y2,'z')
    o.escalera(2,2,0,4,'east') if False else o.escalera(1,2,0,4,'south')
    [o.p(1,4,z,AIRE) for z in(2,3,4)]; o.p(1,4,6,P.piso)
    o.entrada(4,7); o.ventana(2,2,7,'south',postigo=False); o.ventana(7,2,3,'east',ancho=2); o.ventana(4,2,1,'north',ancho=2); o.ventana(3,6,z1,'south',ancho=2,jardinera=True); o.ventana(3,6,z0,'north',ancho=2); o.ventana(7,6,4,'east'); o.ventana(0,6,5,'west')
    o.camas([(6,5,3,'north'),(4,5,3,'north')]); o.cuarto(1,1,2,6,3,6,'estar'); o.cuarto(2,5,2 if z0 else 1,6,8,7 if z0==0 else 6,'dormir'); o.chimenea(8,5,y2+4); o.p(7,1,5,fogata()); o.p(7,2,5,AIRE); [o.p(8,q,c,P.hum) for q in(1,2,3) for c in(4,6)]
    o.luz(4,3,4); o.luz(4,7,5); return o
def larga(P,s=1):
    """cuerpo largo con corredor adelante: dos piezas y la cocina al medio"""
    o=Casa(P,s); y=o.cuerpo(0,0,12,5,alto=4,cada=4); o.techar(0,0,12,5,y+1 if P.tejado!='plano' else y,'x')
    o.tabique(4,1,4,4,0,4,(4,3)); o.tabique(8,1,8,4,0,4,(8,3)); o.f(5,1,1,7,4,4,AIRE)
    o.entrada(6,5,alero=False); o.porche(1,6,11,8,4); o.meta['frente']=(6,0,9)
    for x in(4,8): [o.p(x,q,8,valla(P.valla)) for q in(1,2,3)]
    for x in(2,3,9,10): o.p(x,1,8,valla(P.valla))
    o.ventana(2,2,5,'south'); o.ventana(10,2,5,'south'); o.ventana(2,2,0,'north'); o.ventana(10,2,0,'north'); o.ventana(0,2,2,'west',ancho=2); o.ventana(12,2,2,'east',ancho=2)
    o.camas([(1,1,2,'north'),(3,1,2,'north'),(11,1,2,'north')]); o.cuarto(1,1,1,3,4,4,'dormir'); o.cuarto(5,1,1,7,4,4,'cocinar'); o.cuarto(9,1,1,11,4,4,'dormir'); o.chimenea(6,0,y+5); o.p(6,1,0,fogata()); o.p(6,2,0,AIRE); [o.p(6,q,-1,P.hum) for q in(1,2,3)]
    o.luz(2,3,3); o.luz(6,3,3); o.luz(10,3,3); o.p(1,1,6,tonel()) ; o.p(11,1,6,tonel()); return o
def angosta(P,s=1):
    """fachada angosta con fronton a la calle, honda, con patio atras"""
    o=Casa(P,s); y=o.cuerpo(0,0,6,9,alto=4); y2=o.cuerpo(0,0,6,9,y0=4,alto=3); o.f(1,4,1,5,4,8,P.piso); o.techar(0,0,6,9,y2+1 if P.tejado!='plano' else y2,'z')
    o.escalera(5,2,0,4,'south'); [o.p(5,4,z,AIRE) for z in(2,3,4)]; o.p(5,4,6,P.piso)
    o.tabique(1,5,3,5,0,3,(2,5)); o.entrada(2,9); o.ventana(4,2,9,'south',postigo=False); o.ventana(2,6,9,'south',ancho=3,jardinera=True); o.ventana(0,2,2,'west'); o.ventana(0,2,7,'west'); o.ventana(0,6,3,'west'); o.ventana(6,6,7,'east'); o.ventana(3,2,0,'north'); o.ventana(3,6,0,'north')
    o.tabique(1,5,3,5,4,3,(3,5)); o.camas([(1,5,2,'north'),(1,5,8,'north')]); o.cuarto(1,1,1,4,3,4,'cocinar'); o.cuarto(1,1,6,5,3,8,'estar'); o.cuarto(1,5,1,4,7,4,'dormir'); o.cuarto(1,5,6,5,7,8,'dormir'); o.chimenea(1,0,y2+4,ancha=False)
    o.luz(2,3,7); o.luz(3,3,3); o.luz(3,7,7); o.luz(3,7,3)
    for x in range(0,7): o.p(x,1,-4,valla(P.valla))
    for z in range(-4,0): o.p(0,1,z,valla(P.valla)); o.p(6,1,z,valla(P.valla))
    return o
def familia(P,s=1):
    """la grande: dos pisos, balcon a la calle y buhardilla"""
    o=Casa(P,s); y=o.cuerpo(0,0,10,8,alto=4,cada=5); y2=o.cuerpo(0,0,10,8,y0=4,alto=4,cada=5); o.f(1,4,1,9,4,7,P.piso); o.techar(0,0,10,8,y2+1 if P.tejado!='plano' else y2,'x')
    o.escalera(9,2,0,4,'south'); [o.p(9,4,z,AIRE) for z in(2,3,4)]
    o.entrada(5,8,alero=False); o.f(2,4,9,8,4,10,losa(P.techo,'top')); 
    for x in(2,8): [o.p(x,q,10,valla(P.valla)) for q in(1,2,3)]
    for x in range(2,9): o.p(x,5,10,valla(P.valla))
    for x in(2,8): o.p(x,5,9,valla(P.valla))
    o.puerta(5,5,8,P.puerta,'north'); o.meta['frente']=(5,0,11)
    for x in(2,7): o.ventana(x,2,8,'south',ancho=2,postigo=False); o.ventana(x,6,8,'south',ancho=2,postigo=False)
    for z in(2,5): o.ventana(0,2,z,'west',ancho=2); o.ventana(0,6,z,'west',ancho=2); o.ventana(10,6,z,'east',ancho=2)
    o.ventana(4,2,0,'north',ancho=3); o.ventana(2,6,0,'north'); o.ventana(8,6,0,'north')
    o.tabique(4,1,4,3,0,4,(4,2)); o.tabique(5,1,5,3,4,4); o.tabique(1,4,4,4,4,4,(3,4)); o.tabique(5,4,5,4,4,4)
    o.camas([(1,5,2,'north'),(4,5,2,'north'),(6,5,2,'north'),(1,5,7,'north')]); o.cuarto(1,1,1,3,4,7,'cocinar'); o.cuarto(5,1,1,8,4,7,'estar'); o.cuarto(1,5,1,4,8,3,'dormir'); o.cuarto(6,5,1,8,8,3,'dormir'); o.cuarto(1,5,5,8,8,7,'dormir'); o.chimenea(-1,4,y2+4); o.p(0,1,4,fogata()); o.p(0,2,4,AIRE); [o.p(-1,q,c,P.hum) for q in(1,2,3) for c in(3,5)]
    for a in((2,3,6),(6,3,5),(3,7,2),(7,7,2),(5,7,6)): o.luz(*a)
    return o
def torreon(P,s=1):
    """un cuerpo bajo pegado a otro alto y angosto"""
    o=Casa(P,s); y=o.cuerpo(0,1,6,7,alto=3); o.techar(0,1,6,7,y+1 if P.tejado!='plano' else y,'x',punta=0); 
    o.f(6,1,0,11,14,6,AIRE); [o.p(x,q,z,None) for x in range(6,13) for z in range(-1,8) for q in range(4,14)]
    a=o.cuerpo(6,0,11,5,alto=4); b=o.cuerpo(6,0,11,5,y0=4,alto=4); o.f(7,4,1,10,4,4,P.piso); (o.cuatroaguas if P.tejado not in('plano',) else o.terraza)(6,0,11,5,b+1 if P.tejado!='plano' else b)
    for q in(1,2): o.p(6,q,3,AIRE)
    o.escalera(10,1,0,4,'south') if False else o.escalera(7,1,0,4,'east'); [o.p(x,4,1,AIRE) for x in(7,8,9,10)]
    o.p(10,4,1,AIRE); o.p(10,4,2,P.piso); o.v.pop((10,4,1),None); o.p(10,4,1,esc(P.techo,'east')); o.p(10,3,1,esc(P.techo,'west','top')); 
    o.entrada(3,7); o.ventana(1,2,7,'south',postigo=False); o.ventana(5,2,7,'south',postigo=False); o.ventana(0,2,4,'west',ancho=2); o.ventana(2,2,1,'north',ancho=2); o.ventana(8,2,5,'south',ancho=2); o.ventana(8,6,5,'south',ancho=2,jardinera=True); o.ventana(11,6,2,'east',ancho=2); o.ventana(6,6,3,'west'); o.ventana(9,6,0,'north')
    o.camas([(7,5,3,'south'),(9,5,3,'south')]); o.cuarto(1,1,2,5,3,6,'estar'); o.cuarto(7,1,2,10,3,4,'cocinar'); o.cuarto(7,5,2,10,8,4,'dormir'); o.luz(3,3,4); o.luz(8,3,3); o.luz(9,7,3); o.leña(1,0,4); return o
VIVIENDAS=dict(cabana=cabana,ele=ele,alta=alta,larga=larga,angosta=angosta,familia=familia,torreon=torreon)
