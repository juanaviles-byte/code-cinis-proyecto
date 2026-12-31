import zlib,struct,io,os
from nbt import _r
def chunk(w,cx,cz):
    p=f'{w}/region/r.{cx>>5}.{cz>>5}.mca'
    if not os.path.exists(p): return None
    f=open(p,'rb'); f.seek(4*((cx&31)+(cz&31)*32)); q=struct.unpack('>I',f.read(4))[0]
    if not q: return None
    f.seek((q>>8)*4096); n,t=struct.unpack('>IB',f.read(5)); d=io.BytesIO(zlib.decompress(f.read(n-1))); d.read(3); return _r(d,10)
def lee_caja(w,x0,y0,z0,x1,y1,z1):
    V={}
    for cx in range(x0>>4,(x1>>4)+1):
        for cz in range(z0>>4,(z1>>4)+1):
            c=chunk(w,cx,cz)
            if not c: continue
            for s in c['sections']:
                Y=s['Y']; b=s.get('block_states')
                if not b or Y*16+15<y0 or Y*16>y1: continue
                pal=[(q['Name'].split(':')[1]+('['+','.join(f'{k}={v}' for k,v in q['Properties'].items())+']' if 'Properties' in q else '')) for q in b['palette']]
                if len(pal)==1:
                    if pal[0] in('air','cave_air','void_air'): continue
                    idx=[0]*4096
                else:
                    bits=max(4,(len(pal)-1).bit_length()); per=64//bits; m=(1<<bits)-1; idx=[]
                    for L in b['data']:
                        L&=(1<<64)-1
                        for i in range(per): idx.append(L>>(i*bits)&m)
                for i in range(4096):
                    q=pal[idx[i]]
                    if q in('air','cave_air','void_air'): continue
                    x,y,z=cx*16+(i&15),Y*16+(i>>8),cz*16+(i>>4&15)
                    if x0<=x<=x1 and y0<=y<=y1 and z0<=z<=z1: V[x,y,z]=q
    return V
