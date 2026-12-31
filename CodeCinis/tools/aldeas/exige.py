"""que cada plano traiga lo que la direccion pide en toda aldea"""
import json,glob,os,collections
from plano import DATOS
P=json.load(open(DATOS+'aldeas/piezas.json')); PIDE={'plaza','alcaldia','agua','comida','bodega','taller','taberna','copias','casa','estar','guardia','curar'}
for f in sorted(glob.glob(DATOS+'aldeas/planos/*.json')):
    p=json.load(open(f)); c=collections.Counter(); ed=0
    for a in p['solares']:
        n=(a['de'] if isinstance(a['de'],list) else p['grupos'][a['de']])[0]; q=P.get('codecinis:'+n)
        if q: c[q['es']]+=1; ed+=not q.get('marca')
    m=PIDE-set(c)-({'comida'} if c['huerto'] or c['corral'] else set()); m|=set() if c['huerto'] or c['corral'] else {'huerto o corral'}
    print(os.path.basename(f)[:-5].ljust(12),'edificios',ed,'gente',sum(g[0]=='aldeano' for g in p['gente']),'casas',c['casa'],'guardia',c['guardia'],'FALTA' if m else '',sorted(m) or '')
