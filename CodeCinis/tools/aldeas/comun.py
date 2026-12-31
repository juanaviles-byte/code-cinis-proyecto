"""Lo que comparten los planos de las aldeas de superficie: letras, muebles de calle y gente en la plaza."""
from kit import *
import modelos_comunes as MC
from llanura import poste,arbol,tendedero,carreta,fardos
def letras(p,muros,calle,media,plaza,lote,pasto,brota,baranda,fondo={'gravel':2,'clay':1},puente='spruce_slab',lleno=None,flores=None):
    k={} if lleno is None else dict(lleno=lleno)
    p.letra('.','libre',planta=pasto,brota=brota,muro=muros,**k); p.letra('=','piso',lleno=calle,media=media,muro=muros,baranda=baranda); p.letra('p','piso',lleno=plaza,muro=muros,baranda=baranda); p.letra('s','piso',lleno=lote,planta=flores or pasto,brota=brota*.6,muro=muros); p.letra(',','piso',lleno=lote,planta=flores or pasto,brota=brota,muro=muros)
    p.letra('~','agua',bajo=fondo); p.letra('#','puente',media=puente,bajo='gravel')
def gente(p,c,z=None,n=14,r=8,gatos=2):
    z=c if z is None else z; C=[(x,y) for y in range(p.D) for x in range(p.W) if p.n[y][x]!=-1 and p.n[y][x][0]=='z' and p.zonas[p.n[y][x][1]]['n']=='plaza' and math.hypot(x-c,y-z)>4.5]; q=random.Random(5); q.shuffle(C); E=[]
    for k in C:
        if len(E)>=n+1+gatos: break
        if all(abs(k[0]-a)+abs(k[1]-b)>2 for a,b in E): E.append(k)
    p.gente=[['aldeano',*k] for k in E[:n]]+[['gente/golem',*E[n]]]+[['gente/gato',*k] for k in E[n+1:]]
def casero(p,busca=12):
    return lambda de,x,z,g,**k:p.solar(de,x,z,g,busca=busca,une=True,**k)
def nacen(T,clase):
    from guarda import gente as g,bicho
    g(T,clase); bicho('golem','iron_golem',PlayerCreated=0); bicho('gato','cat')
def orilla(p,zona,letra=','):
    for x,z in {(x+a,z+b) for x,z in p.zonas[zona]['c'] for a in(-1,0,1) for b in(-1,0,1)}:
        if p.en(x,z) and p.n[z][x]==-1: p.s[z][x]=letra; p.n[z][x]=('z',zona)
