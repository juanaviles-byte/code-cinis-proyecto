import struct,gzip,io,os
class B(int): pass
class Sh(int): pass
class L(int): pass
class F(float): pass
class IA(list): pass
class LA(list): pass
class BA(list): pass
def _r(f,t):
    u=lambda s:struct.unpack('>'+s,f.read(struct.calcsize(s)))[0]
    if t==1: return B(u('b'))
    if t==2: return Sh(u('h'))
    if t==3: return u('i')
    if t==4: return L(u('q'))
    if t==5: return F(u('f'))
    if t==6: return u('d')
    if t==7: return BA(f.read(u('i')))
    if t==8: return f.read(u('H')).decode('utf8')
    if t==9: k=u('b'); n=u('i'); return [_r(f,k) for _ in range(n)]
    if t==10:
        d={}
        while (k:=u('b')): n=f.read(u('H')).decode(); d[n]=_r(f,k)
        return d
    if t==11: return IA([u('i') for _ in range(u('i'))])
    if t==12: return LA([u('q') for _ in range(u('i'))])
def lee(p):
    f=io.BytesIO(gzip.open(p).read()); f.read(1); n=struct.unpack('>H',f.read(2))[0]; f.read(n); return _r(f,10)
def _t(v): return 1 if isinstance(v,(B,bool)) else 2 if isinstance(v,Sh) else 4 if isinstance(v,L) else 3 if isinstance(v,int) else 5 if isinstance(v,F) else 6 if isinstance(v,float) else 8 if isinstance(v,str) else 11 if isinstance(v,IA) else 12 if isinstance(v,LA) else 7 if isinstance(v,BA) else 9 if isinstance(v,list) else 10
def _w(o,v):
    t=_t(v); p=lambda s,x:o.write(struct.pack('>'+s,x))
    if t in(1,2,3,4,5,6): p('_bhiqfd'[t],v)
    elif t==8: b=v.encode(); p('H',len(b)); o.write(b)
    elif t==9: p('b',_t(v[0]) if v else 0); p('i',len(v)); [_w(o,x) for x in v]
    elif t==10:
        for k,x in v.items(): p('b',_t(x)); b=k.encode(); p('H',len(b)); o.write(b); _w(o,x)
        p('b',0)
    elif t==11: p('i',len(v)); [p('i',x) for x in v]
def guarda(p,d):
    os.makedirs(os.path.dirname(os.path.abspath(p)),exist_ok=True); o=io.BytesIO(); o.write(b'\x0a\0\0'); _w(o,d); open(p,'wb').write(gzip.compress(o.getvalue(),9,mtime=0))
