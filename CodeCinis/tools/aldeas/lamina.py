"""python3 lamina.py n [r]  dibuja la aldea n-esima de la ultima prueba tal como quedo en el mundo"""
import sys,json,os,time
from region import lee_caja
from ver import dibuja
def trae(i,r=66,y0=40,y1=170):
    H=json.load(open('/tmp/obra/hechas.json')); h=H[i]; W=open('/tmp/obra/mundo').read(); x,z=h['x']+8,h['z']+8; return h,lee_caja(W,x-r,y0,z-r,x+r,y1,z+r),(x,z)
def superficie(V,hondo=14):
    """solo lo que se ve desde arriba y un poco mas, para dibujar rapido"""
    T={}
    for (x,y,z) in V: T[x,z]=max(T.get((x,z),-99),y)
    ys=sorted(T.values()); lim=ys[len(ys)//20]-hondo; return {k:b for k,b in V.items() if k[1]>=lim}
if __name__=='__main__':
    i=int(sys.argv[1]); r=int(sys.argv[2]) if len(sys.argv)>2 else 66; t=time.time(); h,V,c=trae(i,r); V=superficie(V,int(os.environ.get("HONDO","5")))
    if os.environ.get('SINARBOL'): V={k:b for k,b in V.items() if not('leaves' in b and 'persistent=false' in b)}
    im=dibuja(V,noche=float(os.environ.get('NOCHE','0'))); im.save(f'/tmp/obra/l{i}.png'); e=min(1,1900/im.width); im.resize((int(im.width*e),int(im.height*e))).save(f'/tmp/obra/v{i}.png'); print(h,len(V),im.size,round(time.time()-t))
