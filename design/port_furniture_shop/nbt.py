import struct,gzip,zlib,io
def load(b):
    if b[:2]==b'\x1f\x8b': b=gzip.decompress(b)
    p=[0]
    def rd(f):
        s=struct.calcsize(f); v=struct.unpack_from(f,b,p[0])[0]; p[0]+=s; return v
    def st():
        n=rd('>H'); v=b[p[0]:p[0]+n].decode('utf8','replace'); p[0]+=n; return v
    def arr(c,sz):
        n=rd('>i'); v=struct.unpack_from('>%d%s'%(n,c),b,p[0]); p[0]+=n*sz; return v
    def tag(t):
        if t==1:return rd('>b')
        if t==2:return rd('>h')
        if t==3:return rd('>i')
        if t==4:return rd('>q')
        if t==5:return rd('>f')
        if t==6:return rd('>d')
        if t==7:
            n=rd('>i'); v=b[p[0]:p[0]+n]; p[0]+=n; return v
        if t==8:return st()
        if t==9:
            k=rd('>b'); n=rd('>i'); return [tag(k) for _ in range(n)]
        if t==10:
            d={}
            while True:
                k=rd('>b')
                if k==0:return d
                n=st(); d[n]=tag(k)
        if t==11:return arr('i',4)
        if t==12:return arr('q',8)
    t=rd('>b'); st(); return tag(t)
def chunks(path):
    import os
    b=open(path,'rb').read()
    if len(b)<8192:return
    for i in range(1024):
        o=int.from_bytes(b[i*4:i*4+3],'big')
        if not o: continue
        n=int.from_bytes(b[o*4096:o*4096+4],'big'); c=b[o*4096+4]; d=b[o*4096+5:o*4096+4+n]
        if c==2: yield load(zlib.decompress(d))
        elif c==1: yield load(d)
        elif c==3: yield load(d)
        else: print('comp',c)
def name(e):
    pr=e.get('Properties')
    return e['Name'].replace('minecraft:','')+('['+','.join(f'{k}={v}' for k,v in sorted(pr.items()))+']' if pr else '')
