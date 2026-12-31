import os,socket,struct,sys
class R:
    def __init__(s,p=25599,pw=None): s.s=socket.create_connection(('127.0.0.1',p),timeout=600); s.i=0; s._(3,pw or os.environ['CODECINIS_RCON'])
    def _(s,t,b):
        s.i+=1; d=struct.pack('<ii',s.i,t)+b.encode()+b'\0\0'; s.s.sendall(struct.pack('<i',len(d))+d)
        n=struct.unpack('<i',s._r(4))[0]; r=s._r(n); return r[8:-2].decode('utf8','replace')
    def _r(s,n):
        b=b''
        while len(b)<n:
            c=s.s.recv(n-len(b)); assert c; b+=c
        return b
    def __call__(s,c): return s._(2,c)
if __name__=='__main__':
    r=R()
    for c in sys.argv[1:]: print('>',c,'\n',r(c))
