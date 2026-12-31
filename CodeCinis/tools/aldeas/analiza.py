"""Mira una plantilla ya hecha y dice para que sirve: cuartos, puertas, ventanas, camas y donde se para quien trabaja ahi."""
import collections
LIBRE=('air','cave_air')
def nom(b): return b.split('[')[0]
def pasa(b):
    if b is None: return False
    n=nom(b)
    if n in LIBRE or n=='structure_void' or n.startswith('jigsaw'): return True
    return any(q in n for q in('carpet','pressure','lantern','torch','ladder','chain','button','cobweb','candle','bed','table','barrel','chest','furnace','smoker','lectern','loom','composter','cauldron','fence','stand','stonecutter','grindstone','campfire','pot','sign','bookshelf')) and 'trap' not in n
def puertas(v): return [k for k,b in v.items() if nom(b).endswith('_door') and 'half=lower' in b]
def ventanas(v): return sorted(k for k,b in v.items() if ('pane' in nom(b) or 'glass' in nom(b)))
def camas(v): return [k for k,b in v.items() if nom(b).endswith('_bed') and 'part=head' in b]
def cuartos(v):
    """parte de adentro: aire con techo encima, unido desde las puertas; una caja por piso y por cuerpo"""
    if not v: return []
    X=[k[0] for k in v]; Y=[k[1] for k in v]; Z=[k[2] for k in v]; X0,X1,Y0,Y1,Z0,Z1=min(X),max(X),min(Y),max(Y),min(Z),max(Z)
    techo=collections.defaultdict(list)
    for (x,y,z),b in v.items():
        if not pasa(b): techo[x,z].append(y)
    def dentro(k):
        x,y,z=k
        if not(X0<x<X1 and Z0<z<Z1 and Y0<=y<Y1) or not pasa(v.get(k)): return False
        if not any(t>y for t in techo[x,z]) or not any(t<y for t in techo[x,z]): return False
        # con pared a los cuatro lados en su fila
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            a,c=x+dx,z+dz; hay=False
            while X0<=a<=X1 and Z0<=c<=Z1:
                b=v.get((a,y,c))
                if b is not None and not pasa(b): hay=True; break
                a+=dx; c+=dz
            if not hay: return False
        return True
    pie=[k for k in v if dentro(k) and v.get((k[0],k[1]-1,k[2])) is not None and not pasa(v[k[0],k[1]-1,k[2]]) and dentro((k[0],k[1]+1,k[2]))]
    S=set(pie); r=[]
    while S:
        a=S.pop(); q=[a]; c={a}
        while q:
            x,y,z=q.pop()
            for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
                k=(x+dx,y,z+dz)
                if k in S: S.discard(k); c.add(k); q.append(k)
        if len(c)<4: continue
        y=a[1]; alto=1
        while alto<8 and sum(dentro((x,y+alto,z)) for x,_,z in c)>len(c)*.5: alto+=1
        xs=[k[0] for k in c]; zs=[k[2] for k in c]; r.append([min(xs),y,min(zs),max(xs),y+alto-1,max(zs),len(c)])
    return sorted(r,key=lambda c:(c[1],-c[6]))
