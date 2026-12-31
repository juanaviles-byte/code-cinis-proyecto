"""Las piezas que ya estan en los mundos hechos: se describen mirandolas, no se tocan."""
import glob,os,json,sys
from nbt import lee
import analiza as A
RAIZ=[os.path.join(os.path.dirname(os.path.abspath(__file__)),'../',p) for p in('fuentes/arbol/src/main/resources/data/codecinis/structures/','src/main/resources/data/codecinis/structures/')]
ES=dict(base='plaza',base_firme='plaza',salon='plaza',edificio='casa',puerta='guardia',pozo='agua',chica='casa',alta='casa',grande='casa',taller='taller',copias='copias',escuela='estar',taberna='taberna',lavadero='agua',mirador='guardia',cerrada='bodega')
def trae(p):
    d=lee(p); pal=[x['Name'].replace('minecraft:','')+('['+','.join(f'{k}={v}' for k,v in x['Properties'].items())+']' if 'Properties' in x else '') for x in d['palette']]; v={};n={}
    for b in d['blocks']:
        k=tuple(b['pos']); v[k]=pal[b['state']]
        if 'nbt' in b: n[k]=b['nbt']
    return v,n,d['size']
def describe(v,n,es):
    v0={k:(n[k]['final_state'].replace('minecraft:','') if b.startswith('jigsaw') and k in n else b) for k,b in v.items()}
    gente=[k for k,q in n.items() if 'gente' in q.get('pool','')]; cu=A.cuartos(v0); cam=A.camas(v0); pu=A.puertas(v0)
    if gente: p=[gente[0][0],gente[0][1]+1,gente[0][2]]
    elif cu: c=cu[0]; p=[(c[0]+c[3])//2,c[1],(c[2]+c[5])//2]
    elif pu: p=[pu[0][0],pu[0][1],pu[0][2]+1]
    else:
        t=[k for k,q in n.items() if 'entrance' in q.get('name','')]; p=list(t[0]) if t else [max(k[0] for k in v)//2,1,max(k[2] for k in v)//2]
    C=[]
    for c in cu:
        d=any(c[0]<=k[0]<=c[3] and c[2]<=k[2]<=c[5] and c[1]<=k[1]<=c[4] for k in cam); C.append(c[:6]+['dormir' if d else {'taller':'trabajar','copias':'trabajar','bodega':'guardar','taberna':'cocinar'}.get(es,'estar')])
    return {'es':es,'punto':p,'camas':len(cam),'cuartos':C if es not in('plaza',) else [],'puertas':[list(k) for k in sorted(pu)],'ventanas':[list(k) for k in A.ventanas(v0)] if es!='plaza' else []}
def limpia():
    """la pizarra de hormigon negro parecia un televisor: en su lugar van estantes con libros"""
    import nbt; L=[]
    for R in RAIZ:
        for p in sorted(glob.glob(R+'**/*.nbt',recursive=True)):
            d=lee(p); m=[e for e in d.get('palette',[]) if 'black_concrete' in e['Name']]
            if not m: continue
            for e in m: e['Name']='minecraft:bookshelf'; e.pop('Properties',None)
            q=RAIZ[1]+os.path.relpath(p,R); os.path.exists(q) and R==RAIZ[0] and 0; (R==RAIZ[1] or not os.path.exists(q)) and nbt.guarda(q,d); L.append(os.path.relpath(p,R))
    return L
def todas():
    r={}
    for R in RAIZ:
        for p in sorted(glob.glob(R+'aldea/*/*.nbt')):
            t=p.split('/')[-2]; f=os.path.basename(p)[:-4]; b=f[:-2] if f.endswith('_2') else f
            if b in ES: v,n,_=trae(p); r[f'codecinis:aldea/{t}/{f}']=dict(describe(v,n,ES[b]),aldea=t,vieja=True)
    return r
def escribe(r,p):
    os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w').write('{\n'+',\n'.join(f' {json.dumps(k)}: {json.dumps(x,separators=(",",":"))}' for k,x in sorted(r.items()))+'\n}\n')
if __name__=='__main__':
    r=todas(); escribe(r,os.path.join(os.path.dirname(os.path.abspath(__file__)),'../src/main/resources/data/codecinis/aldeas/piezas.json')); print(len(r)); [print(k,x['es'],x['punto'],x['camas'],x['cuartos'],x['puertas'],len(x['ventanas'])) for k,x in r.items() if '_2' in k or 'base' in k]
