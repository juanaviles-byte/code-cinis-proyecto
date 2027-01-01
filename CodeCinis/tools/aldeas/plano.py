"""El mapa de una aldea visto desde arriba. Aqui se dibujan calles, plazas, solares, canales y campos; Java lo lleva al terreno.
Una ZONA tiene una sola altura (plaza, solar, campo, tramo de canal). Una CALLE va por pasos: cada paso sube o baja medio bloque, o uno si es escalera."""
import json,os,math,random,heapq,itertools
AQUI=os.path.dirname(os.path.abspath(__file__)); DATOS=os.path.join(AQUI,'../../src/main/resources/data/codecinis/')
class Plano:
    def __init__(s,id,tipo,W,D,semilla=1,**k):
        s.id,s.tipo,s.W,s.D=id,tipo,W,D; from guarda import CAJAS; s.cajas=CAJAS; s.s=[[' ']*W for _ in range(D)]; s.n=[[-1]*W for _ in range(D)]; s.letras={' ':dict(tipo='nada')}; s.zonas=[]; s.pasos=[]; s.solares=[]; s.cosas=[]; s.motivos={}; s.gente=[]; s.grupos={}; s.extra=k; s.R=random.Random(semilla); s.temblor=0; s.fijo_='fijo' in k; s.red=None; s.sueltas=set(); s.orden=[]; s.cerro={}; s.ocupa={}; s.duras=[]
    def letra(s,c,tipo,**k): s.letras[c]=dict(tipo=tipo,**k)
    def en(s,x,z): return 0<=x<s.W and 0<=z<s.D
    def pinta(s,c,celdas,sobre=' .'):
        for x,z in celdas:
            if s.en(x,z) and s.s[z][x] in sobre: s.s[z][x]=c
    # ---- zonas
    def zona(s,nombre,celdas,c,quiere=None,pesa=None,suelta=False,pisa=False):
        """celdas a una misma altura. suelta: no obliga a las calles que pasan al lado"""
        i=len(s.zonas); L=[]
        for x,z in celdas:
            if s.en(x,z) and (pisa or s.n[z][x]==-1): s.s[z][x]=c(x,z) if callable(c) else c; s.n[z][x]=('z',i); L.append((x,z))
        s.zonas.append(dict(n=nombre,c=L,quiere=quiere,pesa=len(L) if pesa is None else pesa,suelta=suelta)); return i
    def rect(s,x0,z0,x1,z1): return [(x,z) for z in range(int(z0),int(z1)+1) for x in range(int(x0),int(x1)+1)]
    def disco(s,cx,cz,r,r2=None): return [(x,z) for z in range(int(cz-r)-1,int(cz+r)+2) for x in range(int(cx-r)-1,int(cx+r)+2) if (x-cx)**2+((z-cz)*(r/(r2 or r)))**2<=r*r]
    def blob(s,cx,cz,r,sem=1,m=.22):
        q=random.Random(sem); f=[q.uniform(0,6.28) for _ in range(3)]
        return [(x,z) for z in range(int(cz-r*1.5),int(cz+r*1.5)+1) for x in range(int(cx-r*1.5),int(cx+r*1.5)+1) if (lambda a,d:d<=r*(1+m*(math.sin(2*a+f[0])*.6+math.sin(3*a+f[1])*.4)))(math.atan2(z-cz,x-cx),math.hypot(x-cx,z-cz))]
    # ---- calles
    def curva(s,P,paso=.25):
        """linea suave que pasa por los puntos"""
        P=[tuple(map(float,p)) for p in P]
        if len(P)==2: Q=P
        else:
            Q=[];E=[P[0]]+P+[P[-1]]
            for i in range(1,len(E)-2):
                a,b,c,d=E[i-1:i+3]
                for j in range(12):
                    t=j/12; Q.append(tuple(.5*(2*b[k]+(c[k]-a[k])*t+(2*a[k]-5*b[k]+4*c[k]-d[k])*t*t+(3*b[k]-a[k]-3*c[k]+d[k])*t**3) for k in(0,1)))
            Q.append(P[-1])
        r=[Q[0]]
        for a,b in zip(Q,Q[1:]):
            L=math.dist(a,b); n=max(1,int(L/paso)); r+=[(a[0]+(b[0]-a[0])*i/n,a[1]+(b[1]-a[1])*i/n) for i in range(1,n+1)]
        return r
    def calle(s,P,ancho=3,c='=',escala=None,recta=False,cada=1.0):
        """una calle por esos puntos. Cada bloque recorrido es un paso. Pasa por encima de lo libre y respeta las zonas"""
        if s.temblor and not recta and len(P)>2: P=[P[0]]+[(x+s.R.uniform(-1,1)*s.temblor,z+s.R.uniform(-1,1)*s.temblor) for x,z in P[1:-1]]+[P[-1]]
        L=s.curva(P) if not recta else s.curva(P[:2]) if len(P)==2 else sum((s.curva([a,b]) for a,b in zip(P,P[1:])),[]); r=ancho/2; ac=0; pasos=[]; ult=None; paso=0; d={}
        for i,(x,z) in enumerate(L):
            if ult: ac+=math.dist(ult,(x,z))
            ult=(x,z); k=int(ac/cada)
            for zz in range(int(z-r-1),int(z+r+2)):
                for xx in range(int(x-r-1),int(x+r+2)):
                    q=math.hypot(xx+.5-(x+.5),zz+.5-(z+.5))
                    if q<=r-.05+(.2 if ancho%2 else 0) and s.en(xx,zz) and (q<d.get((xx,zz),(99,0))[0]): d[xx,zz]=(q,k)
        base=len(s.pasos); n=max((k for _,k in d.values()),default=-1)+1; s.pasos+=[[] for _ in range(n)]
        for (x,z),(q,k) in d.items():
            if s.n[z][x]!=-1: 
                if s.s[z][x]=='~': s.s[z][x]='#'
                continue
            s.s[z][x]=escala or c; s.n[z][x]=('p',base+k); s.pasos[base+k].append((x,z))
        return base,n
    # ---- agua
    def canal(s,nombre,tramos,ancho=1,c='~',orilla=',',quiere=None):
        """tramos: lista de listas de puntos; cada tramo es una zona de agua con sus orillas a la misma altura; el agua baja de uno al otro"""
        ids=[]
        for t,P in enumerate(tramos):
            L=s.curva(P) if len(P)>2 else s.curva(P); r=ancho/2; A=set()
            for x,z in L:
                for zz in range(int(z-r),int(z+r)+2):
                    for xx in range(int(x-r),int(x+r)+2):
                        if abs(xx-x)<=r and abs(zz-z)<=r: A.add((xx,zz))
            # que se toque por los lados y no solo por las puntas
            for x,z in list(A):
                for a,b in((1,1),(1,-1)):
                    if (x+a,z+b) in A and (x+a,z) not in A and (x,z+b) not in A: A.add((x+a,z))
            i=s.zona(f'{nombre}{t}',A,c,quiere=quiere,pesa=len(A)//3+1,pisa=False)
            B={(x+a,z+b) for x,z in A for a in(-1,0,1) for b in(-1,0,1)}-A
            for x,z in B:
                if s.en(x,z) and s.n[z][x]==-1: s.s[z][x]=orilla; s.n[z][x]=('z',i)
            ids.append(i)
        for a,b in zip(ids,ids[1:]): s.duras.append((a,b,0,None))   # el siguiente no puede quedar mas arriba
        return ids
    def bajo(s,a,b,menos=0,mas=None): 
        """b queda al menos 'menos' por debajo de a, y a lo mas 'mas'"""
        s.duras.append((a,b,-menos,mas))
    # ---- edificios
    def medida(s,de):
        """lo que ocupan las piezas de esa lista contando desde la puerta: izquierda, derecha, fondo y adelante"""
        L=s.grupos[de] if isinstance(de,str) else de; r=[0,0,0,0]
        for n in L:
            _,f,h=s.cajas[n]; r=[max(r[0],f[0]-h[0]),max(r[1],h[2]-f[0]),max(r[2],f[2]-h[1]),max(r[3],h[3]-f[2])]
        return r
    def solar(s,de,x,z,giro,c='s',quiere=None,dy=0,lados=0,atras=0,frente=0,quiza=False,suelta=True,busca=0,aire=1,une=False):
        """x,z: el lugar justo afuera de la puerta. giro: 0 mira al sur, 1 al oeste, 2 al norte, 3 al este. La zona sale del porte de las piezas"""
        if isinstance(de,str) and de not in s.grupos: raise KeyError(de)
        if busca:
            if s.temblor: x,z=x+s.R.randint(-2,2)*s.temblor//2,z+s.R.randint(-2,2)*s.temblor//2
            M=[(a*a+b*b,a,b) for a in range(-busca,busca+1) for b in range(-busca,busca+1)]; M.sort()
            for _,a,b in M:
                L=s._pisa(de,x+a,z+b,giro,lados+aire,atras+aire,frente)
                if all(s.en(*k) and s.n[k[1]][k[0]]==-1 for k in L): x,z=x+a,z+b; break
            else: print('  NO CABE',de,(x,z),giro); return None
        i=s._solar(de,x,z,giro,c,quiere,dy,lados,atras,frente,quiza,suelta)
        if une: s.enlaza(x,z,giro,une if isinstance(une,int) and une>1 else 2)
        return i
    def _pisa(s,de,x,z,giro,lados,atras,frente=0):
        i0,d0,f0,a0=s.medida(de); dx,dz={0:(0,-1),1:(1,0),2:(0,1),3:(-1,0)}[giro]; lx,lz={0:(1,0),1:(0,1),2:(-1,0),3:(0,-1)}[giro]; return [(x+lx*a+dx*b,z+lz*a+dz*b) for a in range(-i0-lados,d0+lados+1) for b in range(-a0-frente-1,f0+atras+1)]
    def enlaza(s,x,z,giro,ancho=2,c='='):
        """busca solo el camino mas corto desde la puerta hasta la calle o la plaza, sin pasar por encima de nada"""
        dx,dz={0:(0,1),1:(-1,0),2:(0,-1),3:(1,0)}[giro]; mio=s.n[z][x]; k0=[(x,z)]; s.red=s._tela()
        while s.en(k0[-1][0]+dx,k0[-1][1]+dz) and s.n[k0[-1][1]+dz][k0[-1][0]+dx]==mio: k0.append((k0[-1][0]+dx,k0[-1][1]+dz))   # sale primero de su propio lote
        for u,w in k0: s.s[w][u]=c
        s.zonas[mio[1]].setdefault('abre',[]).append(k0[-1]); a=(k0[-1][0]+dx,k0[-1][1]+dz)
        if not s.en(*a): return
        if s.en(*a) and s.n[a[1]][a[0]]!=-1 and s._calza(a): return
        h=[(0,a)]; de={a:None}; co={a:0}
        while h:
            q,k=heapq.heappop(h)
            if q>co[k]: continue
            if k!=a and s._calza(k): break
            for i,j in((1,0),(-1,0),(0,1),(0,-1)):
                m=(k[0]+i,k[1]+j)
                if not s.en(*m) or (s.n[m[1]][m[0]]!=-1 and not s._pisable(m) and s.s[m[1]][m[0]] not in '~,') or s.n[m[1]][m[0]]==mio: continue
                e=1+(.6 if any(s.en(m[0]+u,m[1]+w) and s.n[m[1]+w][m[0]+u] not in(-1,mio) and s.n[m[1]+w][m[0]+u][0]=='z' for u in(-1,0,1) for w in(-1,0,1)) else 0)+(3 if s.s[m[1]][m[0]] in '~,' else 0)
                if q+e<co.get(m,1e9): co[m]=q+e; de[m]=k; heapq.heappush(h,(q+e,m))
        else: print('  SIN CAMINO',(x,z)); return
        P=[]
        while k: P.append(k); k=de[k]
        P=P[::-1]; Q=[P[0]]+[b for a,b,d in zip(P,P[1:],P[2:]) if (b[0]-a[0],b[1]-a[1])!=(d[0]-b[0],d[1]-b[1])]+[P[-1]]; te,s.temblor=s.temblor,0; s.calle([k0[-1]]+Q,ancho,c,recta=True) if len(P)>1 else s.calle([k0[-1],P[0]],ancho,c,recta=True); s.temblor=te
    def _pisable(s,k): n=s.n[k[1]][k[0]]; return n!=-1 and (n[0]=='p' or s.zonas[n[1]]['n'] in('plaza','patio') or s.s[k[1]][k[0]]=='#')
    def _tela(s):
        """todo lo que ya se alcanza a pie desde la plaza"""
        i=next((i for i,z in enumerate(s.zonas) if z['n'] in('plaza','patio')),None)
        if i is None: return None
        q=list(s.zonas[i]['c']); ya=set(q)
        while q:
            x,z=q.pop()
            for a,b in((1,0),(-1,0),(0,1),(0,-1)):
                k=(x+a,z+b)
                if s.en(*k) and k not in ya and s._pisable(k): ya.add(k); q.append(k)
        return ya
    def _calza(s,k): return s._pisable(k) and (s.red is None or k in s.red)
    def _solar(s,de,x,z,giro,c,quiere,dy,lados,atras,frente,quiza,suelta):
        i0,d0,f0,a0=s.medida(de); dx,dz={0:(0,-1),1:(1,0),2:(0,1),3:(-1,0)}[giro]; lx,lz={0:(1,0),1:(0,1),2:(-1,0),3:(0,-1)}[giro]; L=[(x+lx*a+dx*b,z+lz*a+dz*b) for a in range(-i0-lados,d0+lados+1) for b in range(-a0-frente,f0+atras+1)]
        mal=[k for k in L if not s.en(*k) or s.n[k[1]][k[0]]!=-1 and s.n[k[1]][k[0]][0]=='z' and k!=(x,z)]
        if mal: print('  OJO se pisa',de if isinstance(de,str) else de[0],(x,z),giro,len(mal),mal[:2])
        i=s.zona('solar '+(de if isinstance(de,str) else de[0].split('/')[-1]),L,c,quiere=quiere,suelta=suelta); s.solares.append(dict(de=de,x=x,z=z,g=giro,n=i,**({'dy':dy} if dy else {}),**({'quiza':1} if quiza else {}))); return i
    def pieza(s,de,x,z,giro=0,n=None,dy=0):
        q=s.n[z][x] if n is None else ('z',n); assert q!=-1 and q[0]=='z',(de,x,z,q); s.solares.append(dict(de=de,x=x,z=z,g=giro,n=q[1],**({'dy':dy} if dy else {})))
    def loc(s,x,z,g,lx,lz):
        """punto del mapa que toca a (lx,lz) contando desde la puerta de una pieza puesta en x,z con ese giro"""
        for _ in range(g): lx,lz=-lz,lx
        return x+lx,z+lz
    def campo(s,x0,z0,x1,z1,c,cada=8,eje='z',agua='~',orilla=None,quiere=None):
        """campo abierto, plano, con surcos de agua cada tantos bloques: todo queda a cuatro o menos del agua"""
        def l(x,z):
            k=(x-x0) if eje=='z' else (z-z0); fin=(z in(z0,z1)) if eje=='z' else (x in(x0,x1)); cab=(z==z0+2) if eje=='z' else (x==x0+2)
            if cab and not(x in(x0,x1) or z in(z0,z1)) and cada//2<=k<=((x1-x0 if eje=='z' else z1-z0)//cada-(1 if (x1-x0 if eje=='z' else z1-z0)%cada<=cada//2 else 0))*cada+cada//2: return agua
            if orilla and (x in(x0,x1) or z in(z0,z1)): return orilla
            return agua if k%cada==cada//2 and not fin else c
        return s.zona('campo',s.rect(x0,z0,x1,z1),l,quiere=quiere)
    def riego(s,de,x,zs,ambos=True,hondo=13):
        """huertos a los dos lados de un canal que corre por x: dan la espalda al canal y de ahi toman el agua"""
        r=[]
        for z in zs:
            r.append(s.solar(de,x-hondo,z,1,atras=0))
            if ambos: r.append(s.solar(de,x+hondo,z,3,atras=0))
        return r
    def iguala(s,a,b): s.duras.append((a,b,0,0))
    def venas(s,c,A,L,sem=1,ancho=1.3):
        q=random.Random(sem)
        for b in L:
            n=4; P=[A]+[(A[0]+(b[0]-A[0])*i/n+q.uniform(-4,4),A[1]+(b[1]-A[1])*i/n+q.uniform(-4,4)) for i in range(1,n)]+[b]
            for x,z in s.curva(P):
                s.pinta(c,[(int(x+a),int(z+e)) for a in(0,1) for e in(0,1)],'.')
    def ronda(s,L,bloque):
        """puntos por donde pasa la guardia de noche: un bloque igual al de la calle, con nombre"""
        from guarda import marca
        n=marca(s.tipo,'ronda_a','guardia',bloque,(0,1,0)); C=[(x,z) for z in range(s.D) for x in range(s.W) if s.n[z][x]!=-1 and (s.n[z][x][0]=='p' or s.zonas[s.n[z][x][1]]['n'] in('patio','plaza')) and s.s[z][x] not in '~#E']
        for a,b in L: x,z=min(C,key=lambda k:(k[0]-a)**2+(k[1]-b)**2); s.solares.append(dict(de=[n],x=x,z=z,g=0,n=-1 if s.n[z][x][0]=='p' else s.n[z][x][1]))
    def motivo(s,n,o): 
        """o: O con el origen en el pie"""
        o.une(); s.motivos[n]=[[x,y,z,b] for (x,y,z),b in sorted(o.v.items(),key=lambda k:k[0][1])]
    def cosa(s,n,x,z,giro=0,dy=0): s.cosas.append([n,int(x),int(z),giro]+([dy] if dy else []))
    def reparte(s,L,n,letras='.',lejos=3,libre=1,sem=5):
        """cosas al azar sobre esas letras, separadas entre si y de lo demas"""
        q=random.Random(sem); C=[(x,z) for z in range(2,s.D-2) for x in range(2,s.W-2) if s.s[z][x] in letras]; q.shuffle(C); p=[(c[1],c[2]) for c in s.cosas]; k=0
        for x,z in C:
            if k>=n: break
            if any(abs(x-a)<lejos and abs(z-b)<lejos for a,b in p): continue
            if any(s.s[z+b][x+a] not in letras for a in range(-libre,libre+1) for b in range(-libre,libre+1)): continue
            s.cosa(q.choice(L),x,z,q.randrange(4)); p.append((x,z)); k+=1
    def junto(s,L,calles,cada,sem=1,letras='.v,'):
        """cosas a la orilla de la calle, cada tantos bloques"""
        q=random.Random(sem); p=[(c[1],c[2]) for c in s.cosas]
        for z in range(1,s.D-1):
            for x in range(1,s.W-1):
                if s.s[z][x] not in letras or s.n[z][x]!=-1: continue
                if not any(s.s[z+b][x+a] in calles for a,b in((1,0),(-1,0),(0,1),(0,-1))): continue
                if any(abs(x-a)+abs(z-b)<cada for a,b in p): continue
                s.cosa(q.choice(L),x,z,q.randrange(4)); p.append((x,z))
    # ---- al final
    def _nodo(s,q): return -1 if q==-1 else s.num[q]
    def cierra(s):
        vivos=sorted({q for f in s.n for q in f if q!=-1 and q[0]=='p'}); Z=len(s.zonas); s.num={('z',i):i for i in range(Z)}; s.num.update({q:Z+i for i,q in enumerate(vivos)}); N=Z+len(vivos); E={}
        esc={c for c,l in s.letras.items() if 'escala' in l}; piso=lambda x,z:s.n[z][x]!=-1
        for z in range(s.D):
            for x in range(s.W):
                if not piso(x,z): continue
                for a,b in((1,0),(0,1)):
                    X,Y=x+a,z+b
                    if not s.en(X,Y) or not piso(X,Y): continue
                    p,q=s.n[z][x],s.n[Y][X]
                    if p==q: continue
                    if p[0]=='z' and q[0]=='z':
                        for u,w in((p,q),(q,p)):
                            if s.zonas[u[1]].get('abre') and s.zonas[w[1]]['n'] in('plaza','patio') and s._abre(u[1],x,z,X,Y): i,j=sorted((s.num[p],s.num[q])); E[i,j]=1
                        continue
                    zo=p if p[0]=='z' else q if q[0]=='z' else None
                    if zo and s.zonas[zo[1]]['suelta'] and not s._abre(zo[1],x,z,X,Y) and (s.s[z][x] if zo==p else s.s[Y][X])!='#': continue
                    k=2 if (s.s[z][x] in esc or s.s[Y][X] in esc) else 1; i,j=sorted((s.num[p],s.num[q])); E[i,j]=max(E.get((i,j),0),k)
        s.E=E; V=[[] for _ in range(N)]
        for (i,j),k in E.items(): V[i].append((j,k)); V[j].append((i,k))
        INF=10**6; C=[[INF]*Z for _ in range(Z)]
        for a in range(Z):
            d={a:0}; h=[(0,a)]
            while h:
                q,i=heapq.heappop(h)
                if q>d[i]: continue
                if i<Z and i!=a: C[a][i]=min(C[a][i],q//2); continue
                for j,k in V[i]:
                    if q+k<d.get(j,INF): d[j]=q+k; heapq.heappush(h,(q+k,j))
            C[a][a]=0
        for a,b,mas,menos in s.duras:   # h_b - h_a <= mas ; h_b - h_a >= -menos
            C[a][b]=min(C[a][b],mas)
            if menos is not None: C[b][a]=min(C[b][a],menos)
        for k in range(Z):
            for i in range(Z):
                if C[i][k]<INF:
                    for j in range(Z):
                        if C[i][k]+C[k][j]<C[i][j]: C[i][j]=C[i][k]+C[k][j]
        assert all(C[i][i]==0 for i in range(Z)),('alturas imposibles',[(s.zonas[i]['n'],C[i][i]) for i in range(Z) if C[i][i]])
        s.C=[[min(v,99) for v in f] for f in C]; s.N=N; return s
    def _abre(s,i,x,z,X,Y):
        for q in s.zonas[i].get('abre',()):
            if (abs(q[0]-x)<=1 and abs(q[1]-z)<=1) or (abs(q[0]-X)<=1 and abs(q[1]-Y)<=1): return True
        if s.zonas[i].get('abre'): return False
        for q in s.solares:
            if q['n']==i and ((abs(q['x']-x)<=1 and abs(q['z']-z)<=1) or (abs(q['x']-X)<=1 and abs(q['z']-Y)<=1)): return True
        return False
    def sueltos(s):
        """zonas a las que no llega ninguna calle"""
        g={i for e in s.E for i in e}; return [s.zonas[i]['n'] for i in range(len(s.zonas)) if i not in g and s.zonas[i]['c'] and s.zonas[i]['pesa']]
    def camas(s):
        """las camas que hay aunque salgan las casas mas chicas"""
        from guarda import PIEZAS; import collections
        c=collections.defaultdict(int); t=0
        for a in s.solares: c[a['de'] if isinstance(a['de'],str) else tuple(a['de'])]+=1
        for de,n in c.items():
            L=sorted(PIEZAS.get('codecinis:'+k,{}).get('camas',0) for k in(s.grupos[de] if isinstance(de,str) else de)); t+=sum(L)*(n//len(L))+sum(L[:n%len(L)])
        return t
    def islas_(s):
        """lo que no esta unido a la plaza por ningun camino"""
        V={}; 
        for i,j in s.E: V.setdefault(i,[]).append(j); V.setdefault(j,[]).append(i)
        for a,b,mas,menos in s.duras:
            if mas==0 and menos==0: V.setdefault(a,[]).append(b); V.setdefault(b,[]).append(a)
        r=next((i for i,z in enumerate(s.zonas) if z['n'] in('plaza','patio')),0); ya={r}; q=[r]
        while q:
            for j in V.get(q.pop(),()): j not in ya and (ya.add(j),q.append(j))
        fuera=[s.zonas[i]['n'] for i in range(len(s.zonas)) if i not in ya and s.zonas[i]['c'] and s.zonas[i]['n'].startswith('solar')]; pasos=sum(1 for i in range(len(s.zonas),s.N) if i not in ya)
        if fuera or pasos: print('   SUELTO en',s.id,fuera,'pasos',pasos)
    def escribe(s,mar=()):
        n=s.camas(); G=[g for g in s.gente if g[0]=='aldeano']; 
        if len(G)>n: print('  faltan camas:',len(G),'personas,',n,'camas'); s.gente=G[:n]+[g for g in s.gente if g[0]!='aldeano']
        print('  ',s.id,'gente',min(n,len(G)),'camas al menos',n,'edificios',sum(1 for a in s.solares if not str(a['de']).count('_a_') and not 'ronda' in str(a['de'])))
        s.cierra(); s.fijo_ or s.islas_(); Z=len(s.zonas); q=random.Random(3); mira=[]
        for i,z in enumerate(s.zonas):
            L=z['c']; 
            if not L or not z['pesa']: continue
            xs=[c[0] for c in L]; zs=[c[1] for c in L]; m=min(L,key=lambda c:abs(c[0]-sum(xs)/len(xs))+abs(c[1]-sum(zs)/len(zs))); mira+=[(i,)+m]
            if len(L)>50: mira+=[(i,)+q.choice(L) for _ in range(4 if len(L)>150 else 2)]
        mira+=[(-2 if a else -1,x,z) for a,x,z in mar]+getattr(s,'cubre',[])
        def tramos(L):
            r=[]
            for v,g in itertools.groupby(L): r+=[len(list(g)),v]
            return r
        d=dict(tipo=s.tipo,ancho=s.W,largo=s.D,zonas=Z,nodos=s.N,suelo=[''.join(f) for f in s.s],letras=s.letras,nodo=tramos([s._nodo(q) for f in s.n for q in f]),cota=[v for f in s.C for v in f],quiere=[999 if z['quiere'] is None else z['quiere'] for z in s.zonas],pesa=[z['pesa'] for z in s.zonas],une=[v for (i,j),k in s.E.items() for v in(i,j,k)],mira=[v for m in mira for v in m],grupos=s.grupos,solares=s.solares,motivos=s.motivos,cosas=s.cosas,gente=s.gente,**s.extra)
        if s.cerro: d['cerro']=tramos([s.cerro.get((x,z),0) for z in range(s.D) for x in range(s.W)])
        p=DATOS+f'aldeas/planos/{s.id}.json'; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(d,open(p,'w'),ensure_ascii=False,separators=(',',':')); return os.path.getsize(p)
    def dibuja(s,sale,e=7):
        cajas=s.cajas
        from PIL import Image,ImageDraw
        COL={'nada':(120,150,90),'libre':(140,175,105),'agua':(70,120,220),'puente':(150,100,60)}; im=Image.new('RGB',(s.W*e,s.D*e)); d=ImageDraw.Draw(im); q=random.Random(1); cz={}
        for z in range(s.D):
            for x in range(s.W):
                c=s.s[z][x]; t=s.letras[c]['tipo']; k=COL.get(t)
                if k is None:
                    n=s.n[z][x]; k=(214,190,140) if n!=-1 and n[0]=='p' and 'escala' not in s.letras[c] else (190,150,120) if n!=-1 and n[0]=='p' else cz.setdefault(n,tuple(q.randrange(150,235) for _ in range(3)))
                if c==' ': k=(100,130,80)
                d.rectangle([x*e,z*e,x*e+e-1,z*e+e-1],fill=k)
        for a in s.solares:
            x,z=a['x'],a['z']; de=a['de'] if isinstance(a['de'],str) else a['de'][0].split('/')[-1]; b=(cajas or {}).get(a['de'][0] if not isinstance(a['de'],str) else s.grupos[a['de']][0])
            if b:
                (w,_,l),(fx,_,fz),_=b; P=[(-fx,-fz),(w-fx,l-fz)]; g=a['g']
                for _ in range(g): P=[(-j,i) for i,j in P]
                X=sorted(p[0] for p in P); Y=sorted(p[1] for p in P); o=1 if g in(1,2) else 0; o2=1 if g in(2,3) else 0; d.rectangle([(x+X[0]+o)*e,(z+Y[0]+o2)*e,(x+X[1]+o)*e,(z+Y[1]+o2)*e],outline=(120,20,20),width=2)
            d.ellipse([x*e,z*e,x*e+e,z*e+e],fill=(200,0,0)); d.text((x*e+8,z*e),de,fill=(0,0,0))
        for c in s.cosas: d.rectangle([c[1]*e+2,c[2]*e+2,c[1]*e+5,c[2]*e+5],fill=(255,240,60))
        for g in s.gente: d.ellipse([g[1]*e+1,g[2]*e+1,g[1]*e+6,g[2]*e+6],fill=(255,0,255))
        im.save(sale); return im.size
def lamparas(): pass
