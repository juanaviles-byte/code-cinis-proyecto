"""Los sonidos de la 45, hechos desde cero: papel que corta el aire y cristal que contesta. Tres de cada uno, para que no se repitan iguales."""
import os,json,collections,subprocess,tempfile
import numpy as np
from scipy.signal import butter,lfilter
from scipy.io import wavfile
R=os.path.dirname(os.path.abspath(__file__))+'/../../src/main/resources/'; F=44100; N='tarotista'; O=R+'assets/codecinis/sounds/clase/tarotista/'; os.makedirs(O,exist_ok=True); g=np.random.default_rng(45)
def t(d): return np.arange(int(F*d))/F
def filtro(x,a,b): B,A=butter(2,[a/(F/2),min(.98,b/(F/2))],'band'); return lfilter(B,A,x)
def papel(d,a,b,sube=.02,cae=14): x=t(d); return filtro(g.standard_normal(len(x)),a,b)*np.minimum(1,x/sube)*np.exp(-x*cae)
def cristal(d,f,cae=7,golpe=.4): x=t(d); return sum(p*np.sin(2*np.pi*f*r*x+g.random()*6)*np.exp(-x*cae*q) for r,p,q in((1,1,1),(2.756,.45,1.8),(5.404,.22,3),(8.93,.1,5)))*np.minimum(1,x/.002)+golpe*np.r_[papel(.03,3000,9000,.001,120),np.zeros(max(0,len(x)-int(F*.03)))][:len(x)]
def junta(d,*p):
    y=np.zeros(int(F*d))
    for en,v,s in p: i=int(F*en); m=min(len(s),len(y)-i); y[i:i+m]+=v*s[:m]
    return y
E={'golpe':lambda k:junta(.45,(0,1.5,papel(.16,1800*k,9000,.012,26)),(.05,.7,papel(.1,900*k,4000,.004,40)),(.14,.22,cristal(.3,1660*k,14))),
'especial':lambda k:junta(1.5,*[(i*.13,.45,cristal(.9,f*k,5)) for i,f in enumerate((784,988,1175,1568))],(.55,.35,cristal(.9,392*k,3.5,0)),(.5,.5,papel(.5,2500,10000,.2,6))),
'l2':lambda k:junta(.7,(0,1.2,papel(.22,1200*k,7000,.09,12)),(.12,.4,cristal(.55,1320*k,8)),(.2,.35,cristal(.5,990*k,8,0))),
'oficio':lambda k:junta(.6,(0,1.3,papel(.3,700*k,5200,.05,9)),(.28,.9,papel(.12,300,1800,.003,45))),
'termina':lambda k:junta(1.3,(0,1,papel(.14,1500,8000,.01,28)),*[(.1+i*.09,.42,cristal(1,f*k,4.5)) for i,f in enumerate((988,1480,1976))]),
'brasa':lambda k:junta(.45,(0,1.1,papel(.3,300*k,1700,.02,13)),(.03,.18,cristal(.3,330*k,16,0))),
'espera':lambda k:junta(.35,(0,1,papel(.09,900*k,4200,.004,45)),(.11,.8,papel(.09,700*k,3600,.004,45))),
'objeto':lambda k:junta(.4,(0,1.1,papel(.12,500*k,2600,.003,38)),(.09,.22,cristal(.28,520*k,16)))}
DICE={'golpe':('Vuela una carta','A card flies'),'especial':('Se unen las estrellas','The stars join'),'l2':('Da vuelta una carta','A card turns over'),'oficio':('Pinta una carta','Paints a card'),'termina':('La carta queda lista','The card is ready'),'brasa':('Falta Brasa','Not enough Ember'),'espera':('Todavía no','Not yet'),'objeto':('Falta algo','Something is missing')}
FUERZA={'golpe':.7,'especial':.8,'l2':.8,'oficio':.7,'termina':.9,'brasa':.6,'espera':.6,'objeto':.6}; AZAR={'golpe':.07,'especial':.05,'l2':.05,'oficio':.07,'termina':.02}
lee=lambda p:json.load(open(p,encoding='utf-8'),object_pairs_hook=collections.OrderedDict)
s=lee(R+'assets/codecinis/sounds.json')
for k,h in E.items():
    for i,tono in enumerate((1,1.06,.94)):
        y=h(tono); y=y/np.abs(y).max()*.72; y[-int(F*.03):]*=np.linspace(1,0,int(F*.03)); w=tempfile.mktemp('.wav'); wavfile.write(w,F,(y*32767).astype(np.int16)); subprocess.run(['ffmpeg','-v','error','-y','-i',w,'-ac','1','-c:a','libvorbis','-q:a','3','-map_metadata','-1',O+f'{k}_{i+1}.ogg'],check=True); os.remove(w)
    s['clase.tarotista.'+k]={'subtitle':'codecinis.subtitulo.clase.tarotista.'+k,'sounds':[f'codecinis:clase/tarotista/{k}_{i}' for i in(1,2,3)]}
open(R+'assets/codecinis/sounds.json','w',encoding='utf-8').write(json.dumps(s,ensure_ascii=False,indent=1)+'\n')
for L,c in(('es_es',0),('en_us',1)):
    p=R+f'assets/codecinis_sonidos/lang/{L}.json'; raw=[x for x in open(p,encoding='utf-8').read().rstrip().split('\n') if '.tarotista.' not in x]; i=next(k for k,x in enumerate(raw) if 'clase.destilador_sombrio.brasa' in x); raw[i:i]=[f'"codecinis.subtitulo.clase.tarotista.{k}": {json.dumps(v[c],ensure_ascii=False)},' for k,v in DICE.items()]; x='\n'.join(raw)+'\n'; json.loads(x); open(p,'w',encoding='utf-8').write(x)
p=R+'data/codecinis/sonidos.json'; raw=open(p,encoding='utf-8').read().rstrip().split('\n')
for i,l in enumerate(raw):
    for k in E:
        if l.startswith(f'"clase.tarotista.{k}"'): raw[i]=f'"clase.tarotista.{k}": [{AZAR.get(k,.03)}, ["codecinis:clase.tarotista.{k}", {FUERZA[k]}, 1, 0]],'
x='\n'.join(raw)+'\n'; json.loads(x); open(p,'w',encoding='utf-8').write(x)
