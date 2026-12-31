"""Hornea la vida, la comida, el puntero y la carta de captura de cada clase. python3 tools/vida/vida.py"""
import os
from PIL import Image
from piezas import C,F
AQUI=os.path.dirname(os.path.abspath(__file__)); G=AQUI+'/../../src/main/resources/assets/codecinis/textures/gui/'
N=['Heraldo de los Dioses','Monarca del Abismo','Gran Alquimista','Canciller del Velo','Señor de los Elementos','Campeón del Códice','Vigía del Horizonte','Invocador de Materia','Sombra del Umbral','Baluarte del Temple','Juez Crepuscular','Botánico de Ceniza','Inquisidor del Umbral','Filo Tempestuoso','Cazador de Sombras','Caballero del Alba','Caballero de la Deuda','Alquimista Errante','Guardia del Sello Vivo','Maestro del Crisol','Nigromante de Escoria','Artillero de Forja','Boticario del Alba','Segador del Pacto','Destilador Sombrío']
Q={i:n for i,n in enumerate(N)}; Q.update({'sin':'Sin clase',41:41,42:42,43:'Ingeniero',45:45})
def rgb(h): return tuple(int(h[i:i+2],16) for i in(0,2,4))
mez=lambda a,b,k:tuple(round(x+(y-x)*k) for x,y in zip(a,b)); por=lambda a,k:tuple(min(255,round(x*k)) for x in a)
GR={(3,2),(4,3),(4,4),(5,5),(3,5),(2,4),(6,3)}
def color(q,e,x,y):
    m=sum(q)/3
    if e==1: return (round(m*.62),round(min(255,m*1.05)),round(m*.2))                 # veneno
    if e==2: return por((m,m,m),.42)                                                   # marchito
    if e==3: return mez((round(m*.75),round(min(255,m*1.1)),min(255,round(m*1.35))),(150,214,240),.25) # frio
    if e==4: return (min(255,round(m*1.35+30)),round(min(255,m*1.12+14)),round(m*.34)) # de mas
    if e==5: return mez(q,(255,255,255),.62)                                           # el destello del golpe
    if e==6: return por(mez(q,(m,m,m),.45),.72 if (x*5+y*3)%7 else .34)                # gastado
    if e==7: return por(mez(q,(m,m,m),.2),.82)                                         # recien nacido
    if e==8: return por(q,.30) if (x,y) in GR else por(mez(q,(m,m,m),.35),.78)         # mala senda
    return q
def celda(im,g,cx,cy,e,modo):
    for y,r in enumerate(g):
        assert len(r)==9,r
        for x,c in enumerate(r):
            if not c: continue
            q=color(rgb(c),e,x,y); apaga=modo==2 or modo==1 and x>4 or modo==3 and x<4
            if apaga: q=tuple(int(v*.22+w) for v,w in zip(rgb(c) if e!=5 else (255,255,255),(34,30,32) if e!=5 else (150,140,140)))
            im.putpixel((cx+x,cy+y),q+(255,))
# ---- el puntero: 15x15. a: claro, b: medio, c: hondo, p: el punto justo. Lo demas se deriva.
P={
11:("d8f7a0 7cc850 3f7a2c",["...............","..aa.......aa..",".abb.......bba.",".abbb.....bbba.","...bbc...cbb...","....c.....c....","...............",".......p.......","...............","....c.....c....","...bbc...cbb...",".abbb.....bbba.",".abb.......bba.","..aa.......aa..","..............."]),
22:("ffe0ea f58ab0 a84c6c",["...............",".......a.......","......aba......","......bbb......",".......b.......","..aa.......aa..",".abb.......bba.","..bb...p...bb..",".abb.......bba.","..aa.......aa..",".......b.......","......bbb......","......aba......",".......a.......","..............."]),
14:("f2e4c4 c8b48c 8a3628",["...............",".....abbb......","...abb..cc.....","..ab...........","..b............",".ab............",".b.............",".b.....p.....b.",".............b.","............ba.","............b..","...........ba..",".....cc..bba...","......bbba.....","..............."]),
18:("ffffff bfeee8 3c8c94",["...............",".......a.......",".....aab.aa....".replace("aab.aa","aabaa."),"...aa.....aa...","..ab.......ba..","..b.........b..","..b.........b..","..c....p....c..","..c.........c..","..b.........b..","...b.......b...","....bb...bb....","......bab......",".......c.......","..............."]),
19:("fff0a8 ff9a2e 5a5258",["...............","...c.......c...","...cc.....cc...","....cc...cc....",".....c...c.....","....cc...cc....","...bc.....cb...","...b...p...b...","...bc.....cb...","....cc...cc....",".....c...c.....","......b.b......",".......a.......",".......b.......","..............."]),
16:("e6e6ee a0a0b0 c0281c",["...............","...............","...............","...............","...............",".aab.......baa.",".a.bab...bab.a.",".aabb..p..bbaa.",".a.bab...bab.a.",".aab.......baa.","...............","......bbb......","......bcb......",".....bbbbb.....","..............."]),
3:("f7e3b9 d8b46c 2f8a88",["......aba......",".acac..b..caca.",".cac.......cac.",".ac.........ca.",".c...........c.","...............","...............",".......p.......","...............","...............",".c...........c.",".ac.........ca.",".cac.......cac.",".acac.....caca.","..............."]),
41:("a8fff0 48c8b8 e1d7b8",["...............",".....aaaaa.....","...aabbabbaa...","..abbabbbbabb..","..bbbbbbbbbbb..",".....c...c.....","...............",".......p.......","...............",".....c...c.....",".....c...c.....","....cc...cc....","...c.......c...","...............","..............."]),
42:("f2c8ff a874e0 615b82",["...............","..c....c....c..","..cc...c...cc..","...cb..b..bc...","....b..b..b....",".....a.a.a.....","...............",".......p.......","...............",".....a...a.....","....b.....b....","...cb.....bc...","..cc.......cc..","..c.........c..","..............."]),
45:("fff6cc 9cc0ff c89a3c",["...............",".......a.......",".......a.......","......aba......","...c...b...c...","....c.....c....","...a.......a...",".aabb..p..bbaa.","...a.......a...","....c.....c....","...c...b...c...","......aba......",".......a.......",".......a.......","..............."])}
def puntero(n):
    col,L=P[n]; a,b,c=map(rgb,col.split()); im=Image.new('RGBA',(64,16)); assert len(L)==15 and all(len(l)==15 for l in L),(n,[len(l) for l in L])
    def pon(k,pts):
        for (x,y),q in pts.items():
            for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
                X,Y=x+dx,y+dy
                if (X,Y) not in pts and 0<=X<15 and 0<=Y<15 and im.getpixel((k*16+X,Y))[3]==0: im.putpixel((k*16+X,Y),(12,10,14,150))
        for (x,y),q in pts.items(): im.putpixel((k*16+x,y),q+(255,))
    base={(x,y):l for y,r in enumerate(L) for x,l in enumerate(r) if l!='.'}
    T={'a':a,'b':b,'c':c,'p':(255,255,255)}; sg=lambda v:(v>7)-(v<7)
    # 0 quieto, 1 un enemigo: se cierra y se enciende, 2 se puede usar: verde, 3 se puede atrapar: la carta la enmarca
    pon(0,{p:T[l] for p,l in base.items()})
    ce={}
    for (x,y),l in base.items(): ce[(x-sg(x)*(1 if abs(x-7)>2 else 0),y-sg(y)*(1 if abs(y-7)>2 else 0))]={'a':(255,214,190),'b':(255,96,70),'c':(170,30,30),'p':(255,240,220)}[l]
    pon(1,ce)
    pon(2,{p:mez(T[l],(150,255,140),.55) if l!='p' else (220,255,210) for p,l in base.items()})
    m={p:T[l] for p,l in base.items() if max(abs(p[0]-7),abs(p[1]-7))<=3}; o=(255,206,92)
    for x in range(2,13):
        if x<5 or x>9: m[(x,0)]=m[(x,14)]=o
    for y in range(0,15):
        if y<4 or y>10: m[(2,y)]=m[(12,y)]=o
    m[(7,7)]=(255,255,255); pon(3,m); return im
def carta(n):
    """La carta que se forma al atrapar: 10x14, con el signo de la clase."""
    col,L=P[n]; a,b,c=map(rgb,col.split()); im=Image.new('RGBA',(16,16)); ox,oy=3,1
    for y in range(14):
        for x in range(10):
            bo=x in(0,9) or y in(0,13); q=por(c,.55) if bo else mez(b,a,.4) if x in(1,8) or y in(1,12) else por(c,.32)
            if (x,y) in((0,0),(9,0),(0,13),(9,13)): continue
            im.putpixel((ox+x,oy+y),q+(255,))
    if n==3: # el rey
        for y,r in enumerate(["...pp...","..pppp..","...pp...",".aaaabb.",".aaabbb.","..aabb..","...ab...","...ab...","..aabb..",".aaabbb."]):
            for x,l in enumerate(r):
                if l!='.': im.putpixel((ox+1+x,oy+2+y),{'a':a,'b':b,'p':(201,55,46)}[l]+(255,))
        return im
    for y,r in enumerate(L):
        for x,l in enumerate(r):
            if l=='.': continue
            X=2+(x*6)//15; Y=3+(y*8)//15; im.putpixel((ox+X,oy+Y),{'a':a,'b':b,'c':mez(b,c,.3),'p':(255,255,255)}[l]+(255,))
    return im
if __name__=='__main__':
    for d in('vida','mira','atrapa'): os.makedirs(G+d,exist_ok=True)
    for k,n in Q.items():
        im=Image.new('RGBA',(64,96)); nm='sin' if k=='sin' else 'n%02d'%k
        for e in range(9):
            for m in range(3):
                celda(im,C[n],m*9,e*9,e,m)
                if e in(0,1,6,7,8): celda(im,F[n],27+m*9,e*9,e,(0,3,2)[m])
        im.save(G+f'vida/{nm}.png')
    for n in P: puntero(n).save(G+'mira/n%02d.png'%n); carta(n).save(G+'atrapa/n%02d.png'%n)
