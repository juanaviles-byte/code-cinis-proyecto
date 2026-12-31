"""El Canciller juega al ajedrez: la barra y el inventario son un tablero, y las torres del borde, un rey y una torre. Parte de base-n03.png."""
import os
from PIL import Image
AQUI=os.path.dirname(os.path.abspath(__file__)); im=Image.open(AQUI+'/base-n03.png').convert('RGBA')
rgb=lambda s:tuple(int(s[i:i+2],16) for i in(0,2,4))
O,A,B,C,K=(rgb(x)+(255,) for x in('17140f','fff0cc','eed197','b98f4c','c9372e')); T1,T2,T3=(rgb(x)+(255,) for x in('4f9490','1f5f61','123c3e'))
REY=["....o....","...oKo...","..oKKKo..","...oKo...",".ooobooo.","oabbbbbco","oabbbbbco",".oabbbco.","..obbco..","..oabco..","..oabco..",".oabbbco.",".oabbbco.","oaabbbcco","occcccccc"]
TORRE=["oo.ooo.oo","oaoobooco".replace("oob","obb"),"oaabbbcco","oabbbbbco",".oabbbco.","..oabco..","..oabco..",".oabbbco.","oaabbbcco","occcccccc"]
ALFIL=["...oo....","..oabo...","..obbco..",".oabKbco.",".oabbbco.","..obbco..","...obo...","..oabco..",".oabbbco.","occcccccc"]
def pon(P,x0,y1,osc=False):
    m={'o':O,'a':T1 if osc else A,'b':T2 if osc else B,'c':T3 if osc else C,'K':K}
    for j,l in enumerate(P):
        for i,c in enumerate(l):
            if c!='.': im.putpixel((x0+i,y1-len(P)+1+j),m[c])
def limpia(x0,y0,x1,y1):
    for y in range(y0,y1):
        for x in range(x0,x1): im.putpixel((x,y),(0,0,0,0))
def casilla(x,y,n,clara):
    """Un tinte dentro de la casilla: se nota el tablero y el objeto se sigue leyendo."""
    for j in range(n):
        for i in range(n):
            p=im.getpixel((x+i,y+j)); q=rgb('4a5c56') if clara else rgb('1b2324'); im.putpixel((x+i,y+j),tuple(round(a+(b-a)*.8) for a,b in zip(p[:3],q))+(p[3],))
def damero(x0,y0,n,lado):
    for j in range(n):
        for i in range(n):
            for b in range(lado):
                for a in range(lado): im.putpixel((x0+i*lado+a,y0+j*lado+b),B if (i+j)%2==0 else T2)
# la barra: BX 16, BY 24
for i in range(9): casilla(16+3+20*i,24+3,16,i%2==0)
limpia(196,3,222,24); damero(200,26,5,3)
for x in range(199,216): im.putpixel((x,25),O); im.putpixel((x,41),O)
for y in range(25,42): im.putpixel((199,y),O); im.putpixel((215,y),O)
pon(REY,207,23); pon(TORRE,196,23,True)
# el inventario: INV_Y 82, IX 16, IY 26
ox,oy=16,82+26
for j in range(3):
    for i in range(9): casilla(ox+8+18*i,oy+84+18*j,16,(i+j)%2==0)
for i in range(9): casilla(ox+8+18*i,oy+142,16,(i+3)%2==0)
limpia(178,86,202,106); damero(182,111,5,3); pon(REY,190,105); pon(TORRE,179,105,True)
for y in range(110,127): im.putpixel((181,y),O); im.putpixel((197,y),O)
for x in range(181,198): im.putpixel((x,110),O); im.putpixel((x,126),O)
im.save(AQUI+'/../../src/main/resources/assets/codecinis/textures/gui/interfaz/n03.png')
