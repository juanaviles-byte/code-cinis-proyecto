"""La interfaz de la 45: un cielo de noche con su luna. Parte de n24 y le cambia los colores, el adorno y el libro."""
import os,colorsys,math
from PIL import Image
R=os.path.dirname(os.path.abspath(__file__))+'/../../src/main/resources/assets/codecinis/textures/gui/interfaz/'
im=Image.open(R+'n24.png').convert('RGBA'); W,H=im.size; h=lambda s,a=255:(int(s[:2],16),int(s[2:4],16),int(s[4:],16),a)
NOCHE=[h(x) for x in('0c1024','141b3c','1d2850','2a3a6e','3f5696')]; ORO=[h(x) for x in('6b4a1c','a87a2c','c89a3c','ecc964','fff6cc')]; AZUL=h('8ab4f0'); O=h('0a0c18')
def noche(l): k=max(0,min(3.999,l*9)); i=int(k); f=k-i; a,b=NOCHE[i],NOCHE[min(4,i+1)]; return tuple(round(a[j]+(b[j]-a[j])*f) for j in range(3))
for y in range(H):
    for x in range(W):
        r,g,b,a=im.getpixel((x,y))
        if a==0: continue
        q,l,s=colorsys.rgb_to_hls(r/255,g/255,b/255)
        if .18<q<.42 and s>.2: im.putpixel((x,y),noche(l*1.05 if l<.22 else .26+(l-.22)*.35)+(a,))           # lo verde es noche
        elif s<.13 and l<.32: im.putpixel((x,y),noche(l*.8)+(a,))                                             # lo negro, noche cerrada
def pon(P,x0,y0,m):
    for j,f in enumerate(P):
        for i,c in enumerate(f):
            if c!='.': im.putpixel((x0+i,y0+j),m[c])
def limpia(x0,y0,x1,y1):
    for y in range(y0,y1):
        for x in range(x0,x1): im.putpixel((x,y),(0,0,0,0))
M={'o':O,'a':ORO[4],'b':ORO[3],'c':ORO[2],'d':ORO[1],'n':NOCHE[1],'m':NOCHE[2],'z':AZUL,'k':NOCHE[0]}
LUNA=["......ooooo.....","....ooabbbo.....","...oabbboo......","..oabbco........","..oabco....o....",".oabbco...oao...",".oabbco..oabbo..",".oabbco...obo...",".oabbcco...o....","..oabbcco.....o.","..obbbbcccooooo.","...obbbbccccco..","....oobbccdoo...","......oooooo...."]
CAJA=["oooooooooooooooooo","oddddddddddddddddo","odkkkkkkkkkkkkkkdo","odknnnnnnnnnnnnkdo","odknnznnnnnannnkdo","odknnnnnnnnnnnnkdo","odknnnnannnnnnnkdo","odknnnnnnnnnnnnkdo","odknnnnnnnnannnkdo","odkmmmmmmmmmmmmkdo","odkmmammmmmmmmmkdo","odkmmmmmmmmmzmmkdo","odkmmmmmmmmmmmmkdo","odkmmmmmammmmmmkdo","odkmmmmmmmmmmmmkdo","odkkkkkkkkkkkkkkdo","oddddddddddddddddo","oooooooooooooooooo"]
def raya(x0,y0,x1,y1,c):
    n=max(abs(x1-x0),abs(y1-y0))
    for i in range(1,n):
        if i%2==0: im.putpixel((round(x0+(x1-x0)*i/n),round(y0+(y1-y0)*i/n)),c)
def estrella(x,y,g=1,c=ORO[4]):
    im.putpixel((x,y),c)
    if g>1:
        for a,b in((1,0),(-1,0),(0,1),(0,-1)): im.putpixel((x+a,y+b),ORO[2])
# la barra: el tubo se va y queda la luna sobre una ventana de cielo
limpia(196,0,222,24); 
for y in range(24,46):
    for x in range(198,218): im.putpixel((x,y),(0,0,0,0))
for y in range(24,46):
    im.putpixel((198,y),im.getpixel((197,y)))
pon(CAJA,199,28,M); pon(LUNA,200,14,M)
P=[(22,24),(39,25),(58,24),(80,25),(99,24),(120,25),(139,24),(161,25),(180,24)]
for a,b in zip(P,P[1:]): raya(*a,*b,ORO[1])
for i,p in enumerate(P): im.putpixel(p,ORO[4] if i%2 else ORO[3])
P=[(30,44),(59,45),(88,44),(119,45),(150,44),(179,45)]
for p in P: im.putpixel((p[0],44),AZUL if p[0]%2 else ORO[2])
# el inventario
limpia(178,86,202,108); 
for y in range(108,131):
    for x in range(179,200): im.putpixel((x,y),(0,0,0,0))
for y in range(108,131):
    for x in range(179,193): im.putpixel((x,y),im.getpixel((x,134)) if x>184 else im.getpixel((x-12,y)))
for y in range(107,111):
    for x in range(179,185): im.putpixel((x,y),im.getpixel((x-10,y)))
pon(CAJA,181,111,M); pon(LUNA,182,97,M)
for i,(x,y) in enumerate(((40,109),(66,110),(95,109),(124,110),(150,109),(170,110))): im.putpixel((x,y),ORO[4] if i%2 else AZUL)
for i,y in enumerate(range(138,268,16)): im.putpixel((189+i%2,y),ORO[3] if i%3 else AZUL)
for i,x in enumerate(range(30,186,18)): im.putpixel((x,271+i%2),ORO[3] if i%3 else AZUL)
# el papel del fondo: el cielo abierto (de y 282 a 378)
import random
r=random.Random(45)
for _ in range(95): x,y=r.randrange(2,136),r.randrange(284,376); im.putpixel((x,y),[ORO[4],ORO[2],AZUL,NOCHE[4]][r.randrange(4)])
C=[(30,306),(48,296),(66,310),(60,332),(84,342),(104,322)]
for a,b in zip(C,C[1:]): raya(*a,*b,ORO[1])
for c in C: estrella(*c,2)
# el libro (desde y 376): el tubo se va, los fierros son dorados y en la tapa hay una luna
B=376
for y in range(B,H):
    for x in range(0,160):
        p=im.getpixel((x,y)); 
        if p[3]==0: continue
        q,l,s=colorsys.rgb_to_hls(*[v/255 for v in p[:3]])
        if .72<q<.93 and s<.35 and not(105<=x<=122 and y>B+160): im.putpixel((x,y),tuple(round(a+(b-a)*min(1,l*1.55)) for a,b in zip(ORO[0][:3],ORO[3][:3]))+(p[3],))
for y in range(B,B+55):
    for x in range(0,60):
        fx,fy=x*5,(y-B)*5
        if fy<272-(fx-100)*.19 and not(fx<68 and fy>200) and fx<290: im.putpixel((x,y),(0,0,0,0))
for y in range(B+38,B+58):                                                                                 # lo que tapaba el tubo
    for x in range(13,36):
        fx,fy=x*5,(y-B)*5
        if im.getpixel((x,y))[3]==0 and fy>268-(fx-100)*.17 and fx>102+(fy-268)*.36: im.putpixel((x,y),noche(.16)+(255,))
        elif im.getpixel((x,y))[3]==0 and fx>68 and fy>282 and fx<=102+(fy-268)*.36: im.putpixel((x,y),h('57301d'))
for y in range(B+50,B+145):                                                                                # la moldura de la tapa
    for x in range(38,130):
        fx,fy=x*5,(y-B)*5; d=(fy-255)*.375
        if im.getpixel((x,y))[3]==0 and 190+max(0,fy-310)*.36<fx<475+(fy-255)*.44 and fy>310-(fx-190)*.2 and fy<722-(fx-355)*.18: im.putpixel((x,y),NOCHE[3] if (x+y)%7 else ORO[1])
V=[(247,352),(447,318),(588,632),(382,676)]                                                                 # la ventana de la tapa, en pantalla
def lugar(u,v): a=[V[0][i]+(V[1][i]-V[0][i])*u for i in(0,1)]; b=[V[3][i]+(V[2][i]-V[3][i])*u for i in(0,1)]; return a[0]+(b[0]-a[0])*v,a[1]+(b[1]-a[1])*v
def tapa(u0,v0,u1,v1,c):
    for i in range(60):
        for j in range(60): x,y=lugar(u0+(u1-u0)*i/59,v0+(v1-v0)*j/59); im.putpixel((int(x/5),int(y/5)+B),c)
tapa(0,0,1,1,NOCHE[1]); tapa(0,.55,1,1,NOCHE[2])
G=[".....bb...","...bbb....","..bbb.....","..bb...a..",".abb.....","..bbb.....","..bbbb..bb","...bbbbbb.","....bbbb.."]
for j,f in enumerate(G):
    for i,c in enumerate(f):
        if c!='.': tapa(.08+i*.085,.1+j*.055,.08+(i+1)*.085,.1+(j+1)*.055,ORO[4] if c=='a' else ORO[3])
E=[(.18,.7),(.4,.78),(.62,.68),(.84,.8),(.55,.92)]
for a,b in zip(E,E[1:]):
    for k in range(1,14): tapa(a[0]+(b[0]-a[0])*k/14,a[1]+(b[1]-a[1])*k/14,a[0]+(b[0]-a[0])*k/14+.02,a[1]+(b[1]-a[1])*k/14+.012,ORO[1])
for u,v in E: tapa(u-.045,v-.025,u+.045,v+.025,ORO[4])
im.save(R+'n45.png')
