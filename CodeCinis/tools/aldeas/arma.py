"""python3 arma.py plano...   arma en memoria una aldea de alturas fijas y la camina entera, sin servidor"""
import sys,json,random,os
from plano import DATOS
from nbt import lee
from obra import O,nom,lleno,pr
import camina as K
def trae(n):
    d=lee(DATOS+'structures/'+n.replace('codecinis:','')+'.nbt'); pal=[x['Name'].replace('minecraft:','')+('['+','.join(f'{k}={v}' for k,v in x['Properties'].items())+']' if 'Properties' in x else '') for x in d['palette']]; o=O()
    for b in d['blocks']: o.v[tuple(b['pos'])]=pal[b['state']]
    return o
PZ=json.load(open(DATOS+'aldeas/piezas.json'))
def arma(id,sem=1,sube=2):
    p=json.load(open(DATOS+f'aldeas/planos/{id}.json')); q=random.Random(sem); T=O(); mazo={}; H=lambda n:0 if p['quiere'][n] in(999,) else p['quiere'][n] if p['quiere'][n]<850 else 0
    def pon(n,x,y,z,g):
        o=trae(n); f=PZ.get('codecinis:'+n,{}).get('frente',[0,0,0]); r=O(); r.v={(a-f[0],b-f[1],c-f[2]):t for (a,b,c),t in o.v.items()}; r.gira(g); T.pega(r,x,y,z)
    for a in p.get('pilas',[]):
        y=H(a['n']); 
        for i in range(sube if a.get('hasta',-1)>=0 else 5): pon(a['pieza'][0],a['x'],y,a['z'],a.get('g',0)); y+=a['alto']
        a.get('tapa') and pon(a['tapa'],a['x'],y,a['z'],a.get('g',0))
    for a in p['solares']:
        de=a['de'] if isinstance(a['de'],list) else p['grupos'][a['de']]; k=tuple(de)
        if not mazo.get(k): mazo[k]=list(de); q.shuffle(mazo[k])
        pon(mazo[k].pop(),a['x'],H(a.get('n',0))+a.get('dy',0),a['z'],a.get('g',0))
    return p,T.v
def revisa(id,sem=1):
    p,v=arma(id,sem); B=[k for k,b in v.items() if nom(b)=='bell']; b=B[0]; ini=None
    for g in p['gente']:
        for y in range(b[1]+3,b[1]-8,-1):
            if ini is None and K.alto(v.get((g[1],y,g[2])))==1 and K.alto(v.get((g[1],y+1,g[2])))==0 and K.alto(v.get((g[1],y+2,g[2])))==0: ini=(g[1],g[2],y+1)
    ya=K.recorre(v,ini or (b[0],b[2],b[1])); cel={(x,int(t),z) for x,z,t in ya}; c=lambda k,r=1:any((k[0]+a,k[1]+d,k[2]+e) in cel for a in range(-r,r+1) for e in range(-r,r+1) for d in(-1,0,1))
    P=[k for k,q in v.items() if nom(q).endswith('_door') and 'half=lower' in q]; C=[k for k,q in v.items() if nom(q).endswith('_bed') and 'part=head' in q]; W=[k for k,q in v.items() if nom(q) in K.PUESTO]
    gl=[(a[0],a[1],a[2]) for a in p['gente'] if a[0]!='x' and not c((a[1],(a[3] if len(a)>3 else (p['quiere'][0] if p['quiere'][0]<850 else 0))+1,a[2]))]
    
    if p.get('pilas'): a=p['pilas'][0]; y=(0 if p['quiere'][a['n']]==999 else p['quiere'][a['n']])+2*a['alto']; print('  sube hasta afuera:',any(t>=y for x,z,t in ya))
    print(id,'desde',ini,'piso',len(ya),'alto',min(t for *_,t in ya),max(t for *_,t in ya),'puertas',len(P),'mal',[k for k in P if not c(k)][:6],'camas',len(C),'mal',[k for k in C if not c(k,2)][:6],'puestos',len(W),'mal',len([k for k in W if not c(k,2)]),'gente fuera de lugar',gl[:4]); return p,v,ya
if __name__=='__main__':
    for i in sys.argv[1:]: revisa(i)
