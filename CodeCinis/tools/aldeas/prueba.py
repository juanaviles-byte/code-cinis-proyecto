"""python3 prueba.py tipo:cuantas ...  en un mundo nuevo busca aldeas, las hace nacer y guarda lo que salio en /tmp/obra"""
import sys,os,time,json,re,socket
from rcon import R
from region import lee_caja
W=os.environ['MUNDO']; OUT='/tmp/obra'; os.makedirs(OUT,exist_ok=True)
def espera():
    for i in range(400):
        try: return R(25799)
        except OSError: time.sleep(1)
        if i==20 and not os.path.exists(W): pass
    raise SystemExit('no abrio')
t=time.time(); r=espera(); print('abrio en',round(time.time()-t)); r('gamerule doDaylightCycle false'); r('time set 1000'); r('gamerule randomTickSpeed 0')
hechas=[]; V={'llanura':'minecraft:village_plains','desierto':'minecraft:village_desert','sabana':'minecraft:village_savanna','nieve':'minecraft:village_snowy','taiga':'minecraft:village_taiga'}
for a in sys.argv[1:]:
    tipo,_,n=a.partition(':'); ya=[]; origen=[(0,0),(3000,0),(0,3000),(-3000,0),(0,-3000),(5000,5000),(-5000,-5000),(6000,-6000),(-9000,2000)]
    for ox,oz in origen:
        if len(ya)>=int(n or 1): break
        t=time.time(); s=r(f'execute positioned {ox} 64 {oz} run locate structure {V.get(tipo,"codecinis:aldea_"+tipo)}'); m=re.search(r'\[(-?\d+), ~, (-?\d+)\]',s); print(tipo,(ox,oz),s[:140],round(time.time()-t,1),'s')
        if not m: continue
        x,z=int(m[1]),int(m[2])
        if (x,z) in ya: continue
        ya.append((x,z)); q=96; t=time.time(); r(f'forceload add {x-q} {z-q} {x+q} {z+q}'); k=0
        while time.time()-t<240:
            s=r(f'execute if loaded {x-q} 0 {z-q} if loaded {x+q} 0 {z+q} if loaded {x-q} 0 {z+q} if loaded {x+q} 0 {z-q} if loaded {x} 0 {z}'); 
            if 'passed' in s: break
            time.sleep(1)
        time.sleep(float(os.environ.get('PAUSA','6'))); g=round(time.time()-t,1); c={e:r(f'execute positioned {x} 64 {z} if entity @e[type={e},distance=..110]') for e in('villager','villagersreborn:villager','iron_golem','cat')}; c={k:(re.search(r'(\d+)$',v.strip()) or [0,'0'])[1] for k,v in c.items()}
        if tipo in os.environ.get('VIVE','').split(','):
            cu=lambda m:(re.search(r'(\d+)$',r(f'execute positioned {x} 64 {z} if entity @e[type=villager,distance=..130,nbt={{Brain:{{memories:{{"minecraft:{m}":{{}}}}}}}}]').strip()) or [0,'0'])[1]
            r('time set 2500'); c['camas_por_minuto']=[]
            for _ in range(4): time.sleep(60); c['camas_por_minuto'].append(int(cu('home')))
            c['oficio']=cu('job_site'); c['cama']=cu('home'); c['campana']=cu('meeting_point'); r('time set 13500'); time.sleep(120); c['duermen']=(re.search(r'(\d+)$',r(f'execute positioned {x} 64 {z} if entity @e[type=villager,distance=..130,nbt={{Brain:{{memories:{{"minecraft:last_slept":{{}}}}}}}}]').strip()) or [0,'0'])[1]; c['quedan']=(re.search(r'(\d+)$',r(f'execute positioned {x} 64 {z} if entity @e[type=villager,distance=..130]').strip()) or [0,'0'])[1]; r('time set 1000')
            t0=time.time()
        hechas.append(dict(tipo=tipo,x=x,z=z,segundos=g,**c)); print('  nacio',hechas[-1]); 
        if os.environ.get('NOCHE'): print(r(os.environ['NOCHE']))
        r('save-all flush'); json.dump(hechas,open(OUT+'/hechas.json','w')); open(OUT+'/mundo','w').write(W); r(f'forceload remove {x-q} {z-q} {x+q} {z+q}')
r('save-all flush'); r('stop'); time.sleep(4)
