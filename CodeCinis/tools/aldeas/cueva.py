"""Huecos en la roca: salones, galerias, bajadas y chimeneas. Todo trae su propia cascara de piedra, para que no entre agua ni cuevas."""
from kit import *
def ruido(sem):
    q=random.Random(sem); T={}
    def h(i,j,k):
        if (i,j,k) not in T: T[i,j,k]=random.Random((i*73856093)^(j*19349663)^(k*83492791)^sem).random()
        return T[i,j,k]
    def n(x,y,z,c=6.):
        x,y,z=x/c,y/c,z/c; i,j,k=math.floor(x),math.floor(y),math.floor(z); a,b,d=x-i,y-j,z-k; a,b,d=[t*t*(3-2*t) for t in(a,b,d)]; L=lambda p,q_,t:p+(q_-p)*t
        return L(L(L(h(i,j,k),h(i+1,j,k),a),L(h(i,j+1,k),h(i+1,j+1,k),a),b),L(L(h(i,j,k+1),h(i+1,j,k+1),a),L(h(i,j+1,k+1),h(i+1,j+1,k+1),a),b),d)
    return n
class Cueva(Casa):
    """se dibuja el hueco con cajas y bovedas; roca() pone la cascara"""
    def __init__(s,P,sem=1): super().__init__(P,sem); s.h={}; s.N=ruido(sem)
    def hueco(s,x0,z0,x1,z1,y0,alto,tosco=2.2,boveda=4):
        """sala con techo abovedado y muros disparejos. y0: el piso (solido)"""
        for x in range(x0-3,x1+4):
            for z in range(z0-3,z1+4):
                e=min(x-x0,x1-x,z-z0,z1-z)   # hacia adentro
                for y in range(y0+1,y0+alto+3):
                    r=(s.N(x,y,z,5.)-.45)*tosco*2*(min(1,(y-y0)/3)); 
                    if e+r<0: continue
                    d=min(e+r,boveda); t=y0+alto-boveda*(1-math.sqrt(max(0,1-((boveda-d)/boveda)**2)))+(s.N(x,9,z,7.)-.5)*tosco
                    if y<=t: s.h[x,y,z]=y0
    def corta(s,x0,y0,z0,x1,y1,z1):
        for x in range(x0,x1+1):
            for y in range(y0,y1+1):
                for z in range(z0,z1+1): s.h[x,y,z]=y0-1
    def roca(s,mat,grueso=2,menas=(),piso=None):
        C=set()
        for (x,y,z) in s.h:
            s.p(x,y,z,AIRE)
            for a,b,c in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                for k in range(1,grueso+1):
                    q=(x+a*k,y+b*k,z+c*k)
                    if q not in s.h: C.add(q)
                    else: break
        for (x,y,z) in C:
            n=s.N(x,y,z,7.); s.p(x,y,z,mat[min(len(mat)-1,int(n*len(mat)))] if s.R.random()>.12 else s.R.choice(mat))
            if menas and s.R.random()<.018 : s.p(x,y,z,s.R.choice(menas))
        if piso:
            for (x,y,z) in list(s.h):
                q=(x,y-1,z)
                if q not in s.h and q in C and s.h[x,y,z]==y-1: s.p(*q,piso)
    def repisa(s,x0,z0,x1,z1,L,mat):
        """rellena lo que el muro disparejo le comio por abajo a un piso alto"""
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if s.g(x,L,z) in(None,AIRE) and s.g(x,L+1,z)==AIRE:
                    for y in range(L,max(0,L-4),-1):
                        if s.g(x,y,z) in(None,AIRE): s.p(x,y,z,mat)
    def tajadas(s,tipo,nombre,lado=24):
        """en trozos, para que cada pedazo de mundo lea solo lo suyo. Devuelve (pieza,x,y,z) de cada trozo"""
        from guarda import CAJAS,DATOS
        s.une(); T={}
        for k,b in s.v.items(): T.setdefault((k[0]//lado,k[2]//lado),O()).v[k]=b
        for k,n in s.n.items(): T[k[0]//lado,k[2]//lado].n[k]=n
        for e in s.e: T[int(e[0])//lado,int(e[2])//lado].e.append(e)
        r=[]
        for (i,j),o in sorted(T.items()):
            a=o.esquina(); o.une=lambda o=o:o; n=f'{nombre}_{i}_{j}'; o.guarda(DATOS+f'structures/aldea/{tipo}/{n}.nbt'); r.append((f'aldea/{tipo}/{n}',*a))
        return r
LUCES={'socavon': [(8, 10, 7, 'south'), (9, 10, 18, 'north'), (9, 10, 60, 'east'), (27, 2, 47, 'east'), (27, 3, 40, 'east'), (28, 3, 33, 'east'), (29, 3, 21, 'south'), (37, 10, 7, 'south'), (38, 2, 57, 'north'), (43, 3, 43, 'south'), (49, 3, 57, 'north'), (52, 3, 22, 'south'), (56, 1, 32, 'poste'), (59, 3, 53, 'east'), (62, 10, 6, 'south'), (65, 2, 27, 'west'), (68, 10, 72, 'north'), (85, 10, 43, 'west'), (91, 10, 49, 'west')], 'herreros': [(6, 2, 62, 'east'), (9, 8, 27, 'east'), (9, 8, 40, 'east'), (10, 8, 19, 'east'), (13, 3, 68, 'west'), (18, 3, 52, 'west'), (18, 3, 79, 'north'), (21, 6, 25, 'poste'), (49, 3, 83, 'west'), (54, 1, 57, 'poste'), (56, 3, 80, 'north'), (70, 3, 79, 'north'), (82, 8, 12, 'west'), (87, 3, 57, 'east'), (87, 8, 20, 'west'), (89, 3, 67, 'west'), (89, 8, 39, 'west'), (89, 8, 49, 'west')], 'cascada': [(8, 3, 38, 'north'), (10, 3, 55, 'east'), (10, 3, 73, 'north'), (40, 3, 62, 'east'), (53, 7, 8, 'south'), (54, 2, 36, 'west'), (58, 3, 43, 'south'), (63, 3, 39, 'north'), (71, 7, 8, 'south'), (80, 3, 42, 'south'), (92, 3, 43, 'west')]}
def antorchas(o,t):
    """la lista sale de alumbra.py: donde quedaba a oscuras, una antorcha en la roca o un farol de pie"""
    for x,y,z,f in LUCES.get(t,[]):
        if o.g(x,y,z)!=AIRE: continue
        if f=='poste': o.p(x,y,z,'cobblestone_wall[up=true,north=none,south=none,east=none,west=none,waterlogged=false]'); o.p(x,y+1,z,farol())
        else: o.p(x,y,z,f'wall_torch[facing={f}]')
def bajada(P,mat):
    """una vuelta entera de escalera ancha: sube dieciseis. Parte y llega en la esquina noroeste; al medio, la jaula con faroles"""
    o=Casa(P,3)
    for x in range(-1,11):
        for z in range(-1,11):
            for y in range(0,16): o.p(x,y,z,AIRE if 1<=x<=8 and 1<=z<=8 else (mat if y%8 or not(0<=x<=9 and 0<=z<=9) else 'polished_deepslate'))
    def losa_(x0,z0,y): o.f(x0,y,z0,x0+1,y,z0+1,P.piso)
    L=[('z',(1,2),(3,4,5,6),'south',(1,7)),('x',(7,8),(3,4,5,6),'east',(7,7)),('z',(7,8),(6,5,4,3),'north',(7,1)),('x',(1,2),(6,5,4,3),'west',(1,1))]; y=0; losa_(1,1,0)
    for e,w,p,f,(a,b) in L:
        for t in p:
            y+=1
            for k in w:
                X,Z=(k,t) if e=='z' else (t,k); o.p(X,y%16,Z,esc(P.techo,f)); 
                if y>1: o.p(X,y-1,Z,esc(P.techo,OPU[f],'top'))
        if y<16: losa_(a,b,y)
    for x in range(3,7):
        for z in range(3,7):
            if x in(3,6) or z in(3,6): o.f(x,0,z,x,15,z,valla('iron_bars'))
    for y in range(16): o.p(4,y,4,cadena()); o.p(5,y,5,cadena())
    for y in(3,11): o.p(4,y,4,farol(True)); o.p(4,y-1,4,None); 
    for y in(7,15): o.p(5,y,5,farol(True))
    for x,z,y in((0,5,7),(5,9,11),(9,5,15),(5,0,3)): o.p(x,y,z,'shroomlight')
    o.meta['frente']=(0,0,0); return o
def fondo(P,mat,boca='n'):
    """el piso bajo la bajada, con el vano hacia la sala"""
    o=Casa(P,4); o.f(-1,-2,-1,10,-1,10,mat); o.f(0,0,0,9,0,9,P.piso)
    if boca=='n': o.f(0,-1,-4,3,4,-1,mat); o.f(1,1,-4,2,3,0,AIRE); o.f(1,0,-4,2,0,0,P.piso)
    else: o.f(-4,-1,0,-1,4,3,mat); o.f(-4,1,1,0,3,2,AIRE); o.f(-4,0,1,0,0,2,P.piso)
    o.meta['frente']=(0,0,0); return o
def tiro(mat,alto=4,luz=False):
    """un tramo de chimenea"""
    o=O(5); o.f(-2,0,-2,2,alto-1,2,mat); o.f(-1,0,-1,1,alto-1,1,AIRE); o.meta['frente']=(0,0,0); return o
