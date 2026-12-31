"""python3 adentro.py n alto_desde_la_campana [r]  la aldea bajo techo, abierta por arriba"""
import sys
from lamina import trae
from ver import dibuja
from obra import nom
from PIL import Image
i=int(sys.argv[1]); a=int(sys.argv[2]); r=int(sys.argv[3]) if len(sys.argv)>3 else 60
h,V,(X,Z)=trae(i,r+20,-62,200); B=[k for k,b in V.items() if nom(b)=='bell']; b=min(B,key=lambda k:abs(k[0]-X)+abs(k[2]-Z)); y=b[1]; print(h,'campana',b)
W={k:q for k,q in V.items() if y-12<=k[1]<=y+a and abs(k[0]-X)<=r and abs(k[2]-Z)<=r}
def aire(x,y,z): return (x,y,z) not in W or nom(W[x,y,z]) in('water','lava')
import collections
# lo que se alcanza por el aire desde la campana
ve={(b[0],b[1]+3,b[2])}; q=collections.deque(ve)
while q:
    x,yy,z=q.popleft()
    for dx,dy,dz in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
        k=(x+dx,yy+dy,z+dz)
        if k in ve or not(y-10<=k[1]<=y+a) or abs(k[0]-X)>r or abs(k[2]-Z)>r: continue
        if k in V and nom(V[k]) not in('water','lava') and nom(V[k]) in('stone','andesite','tuff','deepslate','diorite','granite','dirt'): continue
        if (k in V) and nom(V[k]) not in('water',): 
            if len(ve)>900000: break
        ve.add(k); q.append(k)
S={k:b for k,b in W.items() if k in ve or any((k[0]+a_,k[1]+d,k[2]+c) in ve for a_,d,c in((1,0,0),(0,0,1),(0,1,0),(-1,0,0),(0,0,-1)))}
im=dibuja(S,noche=.15); e=min(1,1900/im.width); im.resize((int(im.width*e),int(im.height*e))).convert('RGB').save(f'/tmp/obra/v{i}.png'); print(len(S),im.size)
