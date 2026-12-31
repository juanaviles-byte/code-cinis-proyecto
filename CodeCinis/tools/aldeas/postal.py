"""python3 postal.py n [r]   la lamina para mostrar: la aldea como maqueta redonda, con lo que explica su lugar"""
import sys,json,os,math
from PIL import Image,ImageDraw,ImageFont
from lamina import trae
from ver import dibuja,bioma
from obra import nom
DE={'llanura':('Pozo con noria y acequia','Trigo, papas, vacas','Grano y paja','Metal','Lo abierto'),'desierto':('Galería bajo tierra y pileta con sombra','Huerto del oasis','Vidrio y arenisca','Madera','Que baje la pileta'),'sabana':('Aljibe con la lluvia de los techos','Ganado y huerto','Cuero y greda','Agua en la seca','El fuego del pasto'),'nieve':('Hielo que se derrite junto al fuego','Pesca y papas de invernadero','Hielo y pieles','Leña','Que se apague el fuego'),'taiga':('Arroyo con rueda','Bayas, calabazas, papas','Madera','Trigo','Los lobos en invierno'),'copas':('Hojas grandes que juntan rocío','Miel, fruta, cacao','Miel, cuerda, plumas','Piedra','Las arañas que suben'),'islas':('Niebla atrapada en redes','Pesca con línea larga','Lana y viento','Tierra para sembrar','La tormenta'),'hongal':('Pantano filtrado con musgo y arena','Setas y estofado','Esporas, luz, remedios','Sol','Que el suelo se canse'),'herreros':('Deshielo que baja por la roca','Setas de cueva y lo que compran','Metal','Comida','Que falte aire'),'palafitos':('Lluvia de los techos en barricas','Pesca y huerto flotante','Greda y mimbre','Piedra','La crecida'),'caleta':('Pozo dulce detrás de la duna','Pesca, algas, papas','Sal y pescado seco','Madera buena','La marejada'),'cerro':('Vertiente que baja por canaletas','Papas en terrazas, cabras','Piedra y lana','Leña','La pendiente'),'socavon':('Goteo de la roca en estanques','Setas y papas bajo farol','Mineral y carbón','Luz y aire','El derrumbe'),'cascada':('La caída, y una rueda que la reparte','Berros, trucha','Agua limpia y greda','Sol','Que baje el caudal')}
NOM={'socavon':'El socavón','cascada':'La cascada','cerro':'El cerro','llanura':'La llanura','desierto':'El desierto','sabana':'La sabana','nieve':'La nieve','taiga':'La taiga','copas':'Las copas','islas':'Las islas del viento','hongal':'El hongal','herreros':'Los herreros','palafitos':'Los palafitos','caleta':'La caleta'}
F=lambda n,b=False:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans'+('-Bold' if b else '')+'.ttf',n)
def maqueta(i,r,sem=None):
    h,V,(X,Z)=trae(i,r+18,-62 if json.load(open('/tmp/obra/hechas.json'))[i]['tipo'] in('herreros','socavon') else 40,200); t=h['tipo']; P=sorted(k for k,b in V.items() if nom(b).endswith('_door') and 'half=lower' in b); X,Z=(sorted(k[0] for k in P)[len(P)//2]+X)//2,(sorted(k[2] for k in P)[len(P)//2]+Z)//2; B=[k for k,b in V.items() if nom(b)=='bell']; b=min(B,key=lambda k:abs(k[0]-X)+abs(k[2]-Z)) if B else (X,64,Z)
    bioma(t)
    if t in('herreros','socavon','cascada'):
        import collections
        y=b[1]; a=17 if t=='socavon' else 15; from camina import nuestras; BB=[c for c in nuestras(h) or [] if c[3]-c[0]>3]; dentro=lambda k:any(c[0]-1<=k[0]<=c[3]+1 and c[1]-1<=k[1]<=c[4]+1 and c[2]-1<=k[2]<=c[5]+1 for c in BB); ve={(b[0],y+3,b[2])}; q=collections.deque(ve); R=62
        while q:
            x,yy,z=q.popleft()
            for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                k=(x+d[0],yy+d[1],z+d[2])
                if k in ve or not(y-10<=k[1]<=y+a) or abs(k[0]-b[0])>R or abs(k[2]-b[2])>R or not dentro(k): continue
                n=nom(V[k]) if k in V else ''
                if n in('stone','andesite','tuff','deepslate','diorite','granite','dirt','gravel'): continue
                ve.add(k); q.append(k)
        W={k:q_ for k,q_ in V.items() if y-10<=k[1]<=y+a and (k in ve or any((k[0]+c,k[1]+d,k[2]+e) in ve for c,d,e in((1,0,0),(0,0,1),(0,1,0),(-1,0,0),(0,0,-1))))}
        # se abre: afuera lo de adelante y el techo
        W={k:q_ for k,q_ in W.items() if k in ve or not((k[0],k[1]-1,k[2]) in ve and (k[0],k[1]+1,k[2]) not in ve and k[1]>y+7)}
        # fuera las piedras sueltas del techo que quedaron en el aire
        import collections as co
        visto=set(); quita=[]
        for k0 in W:
            if k0 in visto: continue
            g=[k0]; visto.add(k0)
            for k in g:
                for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                    n_=(k[0]+d[0],k[1]+d[1],k[2]+d[2])
                    if n_ in W and n_ not in visto: visto.add(n_); g.append(n_)
            if len(g)<60: quita+=g
        for k in quita: del W[k]
        return h,dibuja(frente(W,giro(i)),noche=.12)
    T={}
    for (x,y,z),q in V.items():
        if 'leaves' not in q and 'log' not in q: T[x,z]=max(T.get((x,z),-99),y)
    ys=sorted(T.values()); base=ys[len(ys)//25]
    # el suelo, sin contar techos: lo mas bajo que hay cerca
    import numpy as np,cv2
    n=2*(r+8)+1; M=np.full((n,n),float(base),np.float32)
    for (x,z),y in T.items():
        if abs(x-X)<=r+7 and abs(z-Z)<=r+7: M[x-X+r+8,z-Z+r+8]=y
    M=cv2.erode(M,np.ones((5,5),np.uint8)); T={k:M[k[0]-X+r+8,k[1]-Z+r+8] for k in T if abs(k[0]-X)<=r+7 and abs(k[1]-Z)<=r+7}
    W={k:q for k,q in V.items() if (k[0]-X)**2+(k[2]-Z)**2<=r*r and (k[1]>=min(T.get((k[0],k[2]),base),base+40)-(5 if (k[0]-X)**2+(k[2]-Z)**2<(r-3)**2 else 13+((k[0]*7+k[2]*3)%3)))}
    TR={(k[0]+a,k[2]+c) for k,q in W.items() if '_log' in q or 'stem' in q for a in range(-5,6) for c in range(-5,6)}; W={k:q for k,q in W.items() if 'leaves' not in q or (k[0],k[2]) in TR}
    if t in('copas','islas','palafitos'): W={k:q for k,q in V.items() if (k[0]-X)**2+(k[2]-Z)**2<=r*r and k[1]>=(56 if t!='copas' else base-5)}
    return h,dibuja(frente(W,giro(i)),noche=float(os.environ.get('NOCHE','0')))
def giro(i):
    """cuanto giro el plano al nacer: se dibuja siempre mirando su frente"""
    from region import chunk
    h=json.load(open('/tmp/obra/hechas.json'))[i]; c=chunk(open('/tmp/obra/mundo').read(),h['x']>>4,h['z']>>4)
    for k,v in c['structures']['starts'].items():
        for q in v.get('Children',[]):
            if q['id'].endswith('suelo_de_aldea'): return q['giro']
    return 0
def frente(W,g):
    from obra import O
    if not g%4: return W
    o=O(); o.v=W; o.gira(4-g); return o.v
def postal(i,r,sale):
    h,im=maqueta(i,r); im=im.crop(im.getbbox()); t=h['tipo']; A=1600; e=min((A-60)/im.width,1080/im.height); im=im.resize((int(im.width*e),int(im.height*e)),Image.LANCZOS); H=im.height+330; C=Image.new('RGB',(A,H)); d=ImageDraw.Draw(C)
    a,b=((38,34,40),(20,18,24)) if t in('herreros','socavon') else ((168,196,216),(226,228,218))
    for y in range(H): f=y/H; d.line([(0,y),(A,y)],fill=tuple(int(a[c]+(b[c]-a[c])*f) for c in range(3)))
    C.paste(im,((A-im.width)//2,120),im); osc=t in('herreros','socavon'); tx=(240,232,218) if osc else (34,34,40); d.text((50,34),NOM[t],font=F(52,True),fill=tx)
    for k,(q,v) in enumerate(zip(('De dónde sale el agua','De qué comen','Qué les da el lugar','Qué les falta','Qué les preocupa'),DE[t])):
        x=50+k*306; y=im.height+150; d.text((x,y),q,font=F(19,True),fill=(200,120,50) if osc else (150,78,28)); L=[];l=''
        for w in v.split():
            if d.textlength(l+' '+w,font=F(20))>280: L.append(l); l=w
            else: l=(l+' '+w).strip()
        for j,m in enumerate(L+[l]): d.text((x,y+32+j*28),m,font=F(20),fill=tx)
    C.save(sale,quality=92); return C.size
if __name__=='__main__':
    i=int(sys.argv[1]); r=int(sys.argv[2]) if len(sys.argv)>2 else 66; t=json.load(open('/tmp/obra/hechas.json'))[i]['tipo']; S=os.environ.get('SALE','/tmp/obra'); print(t,postal(i,r,f'{S}/{t}.jpg'))
