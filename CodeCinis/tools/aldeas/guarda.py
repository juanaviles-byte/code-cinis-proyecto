"""Guarda plantillas y arma piezas.json con lo que cada una sabe de si misma."""
import os,json
from obra import *
import analiza as A
from plano import DATOS
PIEZAS={}
def pieza(tipo,nombre,o,es=None):
    lug=f'codecinis:aldea/{tipo}/{nombre}'; o.une().norma(); m=o.meta; v=o.v; cam=A.camas(v); pu=A.puertas(v); es=es or m.get('es','casa')
    if 'frente' in m: fr=m['frente']
    elif pu: fr=(pu[0][0],pu[0][1]-1,pu[0][2]+1)
    else: fr=(max(k[0] for k in v)//2,0,max(k[2] for k in v))
    cu=m.get('cuartos') or [c[:6]+['estar'] for c in A.cuartos(v)]
    if cu:   # puertas dobles, pasos y escaleras de dos: lo mismo que se hizo con las que ya estaban
        import ensancha; c=ensancha.Casa(v,cu); c.todo(); v.clear(); v.update({k:b for k,b in c.v.items() if b is not None}); o.une(); pu=A.puertas(v); cam=A.camas(v)
    if 'punto' in m: pt=m['punto']
    elif cu:
        c=max(cu,key=lambda c:((c[6]!='dormir'),-c[1],(c[3]-c[0])*(c[5]-c[2]))); L=[(x,c[1],z) for x in range(c[0],c[3]+1) for z in range(c[2],c[5]+1) if v.get((x,c[1],z)) in(None,'air') and v.get((x,c[1]-1,z)) not in(None,'air')]; pt=min(L,key=lambda k:abs(k[0]-(c[0]+c[3])/2)+abs(k[2]-(c[2]+c[5])/2)) if L else (c[0],c[1],c[2])
    else: pt=(fr[0],fr[1]+1,fr[2])
    if len(v)>1 and es!='plaza': camina(nombre,o,fr)
    PIEZAS[lug]=dict(es=es,punto=list(pt),camas=len(cam),cuartos=[list(c) for c in cu],puertas=[list(k) for k in sorted(pu)],ventanas=[list(k) for k in A.ventanas(v)],frente=list(fr),aldea=tipo)
    pie=(None if m.get('huella') else [k for k in v if fr[1]<=k[1]<=fr[1]+2 and v[k]!='air']) or list(v); hu=(min(k[0] for k in pie),min(k[2] for k in pie),max(k[0] for k in pie),max(k[2] for k in pie)); tam=o.guarda(DATOS+f'structures/aldea/{tipo}/{nombre}.nbt'); CAJAS[f'aldea/{tipo}/{nombre}']=(tam,fr,hu); return f'aldea/{tipo}/{nombre}'
CAJAS={}
def camina(nombre,o,fr):
    """entra caminando desde afuera y busca cada cama, puesto y puerta"""
    from camina import recorre,PUESTO
    v=dict(o.v); X=[k[0] for k in v]; Z=[k[2] for k in v]
    for x in range(min(X)-3,max(X)+4):
        for z in range(min(Z)-3,max(Z)+4): v.setdefault((x,fr[1],z),'dirt')
    ya=recorre(v,(fr[0],fr[2],fr[1]+1)); cel={(x,int(t),z) for x,z,t in ya}; c=lambda k,r:any((k[0]+a,k[1]+d,k[2]+b) in cel for a in range(-r,r+1) for b in range(-r,r+1) for d in(-1,0,1))
    m=[('cama',k) for k in A.camas(v) if not c(k,1)]+[('puerta',k) for k in A.puertas(v) if k not in cel]+[(nom(b),k) for k,b in v.items() if nom(b) in PUESTO and not c(k,2) and v.get((k[0],k[1]-1,k[2]))!=b and nom(v.get((k[0],k[1]-1,k[2]),''))!='barrel']
    if m: print('  NO SE LLEGA',nombre,'desde',fr,m[:6])
def escribe(tipos):
    """cambia solo lo de esos tipos; lo demas queda como estaba"""
    import viejas
    p=DATOS+'aldeas/piezas.json'; r=json.load(open(p)); 
    for k in list(r):
        if r[k].get('aldea') in tipos and not r[k].get('vieja'): del r[k]
    r.update(PIEZAS); viejas.escribe(r,p); return len(r)
def marca(tipo,nombre,es,bloque,punto=(0,1,1)):
    """una pieza de un solo bloque, igual al que ya hay ahi: solo dice para que sirve ese lugar"""
    o=O(); o.p(0,0,0,bloque); n=pieza(tipo,nombre,o,es); PIEZAS['codecinis:'+n].update(punto=list(punto),frente=[0,0,0],cuartos=[],marca=True); return n
def gente(tipo,clase):
    """la gente que nace: adultos y ninos, sin oficio; lo toman solos"""
    for n,edad in((tipo,0),('nino_'+tipo,-24000)):
        o=O(); o.vive(0,0,0,'villager',VillagerData=dict(profession='minecraft:none',level=1,type='minecraft:'+clase),Age=edad,PersistenceRequired=nbt.B(1)); nbt.guarda(DATOS+f'structures/aldea/gente/{n}.nbt',{'DataVersion':3465,'size':[1,1,1],'palette':[{'Name':'minecraft:air'}],'blocks':[],'entities':[{'pos':[a,float(b),c],'blockPos':[0,0,0],'nbt':d} for a,b,c,d in o.e]})
def bicho(n,tipo,**q): 
    nbt.guarda(DATOS+f'structures/aldea/gente/{n}.nbt',{'DataVersion':3465,'size':[1,1,1],'palette':[{'Name':'minecraft:air'}],'blocks':[],'entities':[{'pos':[.5,0.,.5],'blockPos':[0,0,0],'nbt':dict(id='minecraft:'+tipo,**q)}]}); return 'gente/'+n
