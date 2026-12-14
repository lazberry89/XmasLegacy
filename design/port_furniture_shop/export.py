import struct,gzip,sys,glob,numpy as np
from build import grid,lo,dim,SIGN,solidB
from nbt import load,chunks
from render import js,parse
A,names=grid()
DVER=next(chunks(glob.glob('../port/r.0.0.mca')[0]))['DataVersion']
# every block state must exist in the 1.21.11 client
for n in names[1:]:
    b,p=parse(n);bs=js('blockstates/'+b);assert bs,n
def s(t): b=t.encode();return struct.pack('>H',len(b))+b
def tag(v):
    k,x=v
    if k==2:return struct.pack('>h',x)
    if k==3:return struct.pack('>i',x)
    if k==1:return struct.pack('>b',x)
    if k==7:return struct.pack('>i',len(x))+bytes(x)
    if k==8:return s(x)
    if k==11:return struct.pack('>i',len(x))+struct.pack(f'>{len(x)}i',*x)
    if k==9:
        t,l=x;return struct.pack('>bi',t if l else 0,len(l))+b''.join(tag((t,i)) for i in l)
    if k==10:return b''.join(bytes([c[0]])+s(n)+tag(c) for n,c in x.items())+b'\0'
data=bytearray()
for v in A.transpose(1,2,0).ravel():
    v=int(v)
    while v>127: data.append(v&127|128);v>>=7
    data.append(v)
origin=(8,0,29)   # standing in front of the entrance, feet level
def side(l): return (10,{'messages':(9,(8,l)),'color':(8,'white'),'has_glowing_text':(1,1 if any(l) else 0)})
BE=[{'Pos':(11,[p[i]-lo[i] for i in range(3)]),'Id':(8,'minecraft:sign'),
     'Data':(10,{'front_text':side(l),'back_text':side(['']*4),'is_waxed':(1,1)})} for p,l in SIGN.items()]
root={'Schematic':(10,{'Version':(3,3),'DataVersion':(3,DVER),'Width':(2,dim[0]),'Height':(2,dim[1]),'Length':(2,dim[2]),
  'Offset':(11,[lo[i]-origin[i] for i in range(3)]),
  'Metadata':(10,{'WorldEdit':(10,{'Origin':(11,[0,0,0])})}),
  'Blocks':(10,{'Palette':(10,{'minecraft:'+n:(3,i) for i,n in enumerate(names)}),'Data':(7,data),'BlockEntities':(9,(10,BE))})})}
out=sys.argv[1]
open(out,'wb').write(gzip.compress(b'\x0a'+s('')+tag((10,root))))
# read back and compare with the model
q=load(open(out,'rb').read())['Schematic'];inv={v:k[10:] for k,v in q['Blocks']['Palette'].items()}
W,HH,Ln=q['Width'],q['Height'],q['Length'];i=k=0;d=q['Blocks']['Data'];cnt=0
while i<len(d):
    v=sh=0
    while True:
        c=d[i];i+=1;v|=(c&127)<<sh;sh+=7
        if c<128:break
    y,z,x=k//(W*Ln),k%(W*Ln)//W,k%W;k+=1
    assert solidB.get((x+lo[0],y+lo[1],z+lo[2]),'air')==inv[v];cnt+=v>0
assert k==W*HH*Ln
print('OK',out,(W,HH,Ln),'blocks',cnt,'DataVersion',DVER,'offset',q['Offset'])
