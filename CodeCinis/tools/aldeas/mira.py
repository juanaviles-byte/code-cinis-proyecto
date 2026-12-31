"""python3 mira.py SALIDA.png modulo:funcion ...   dibuja casas sueltas en una hoja"""
import sys,importlib
from ver import dibuja
from PIL import Image,ImageDraw
def hoja(L,sale,ancho=1500,col=(150,180,205),alto=380,corta=None,noche=0):
    I=[]
    for n,o in L:
        o.une(); v={k:b for k,b in o.v.items() if b!='air' and not(corta and corta(o,k))}; i=dibuja(v,noche=noche); i=i.crop(i.getbbox()); e=min(1,alto/i.height); I.append((n,i.resize((int(i.width*e),int(i.height*e)),Image.LANCZOS)))
    F=[[]];x=0
    for n,i in I:
        if x+i.width+14>ancho and F[-1]: F.append([]); x=0
        F[-1].append((n,i)); x+=i.width+14
    H=sum(max(i.height for _,i in f)+24 for f in F); C=Image.new('RGB',(ancho,H),col); d=ImageDraw.Draw(C); y=0
    for f in F:
        h=max(i.height for _,i in f); x=6
        for n,i in f: C.paste(i,(x,y+18+h-i.height),i); d.text((x,y+3),n,fill=(0,0,0)); x+=i.width+14
        y+=h+24
    C.save(sale); return C.size
