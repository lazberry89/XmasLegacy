import random,sys,numpy as np
from render import parse,opaque
random.seed(7)
B={}
def S(x,y,z,s): B[(x,y,z)]=s
def G(x,y,z): return B.get((x,y,z),'air')
def F(x0,x1,y0,y1,z0,z1,s):
    for x in range(x0,x1+1):
        for y in range(y0,y1+1):
            for z in range(z0,z1+1): S(x,y,z,s() if callable(s) else s)
def pick(*w): return lambda: random.choices([a for a,_ in w],[b for _,b in w])[0]
stone=pick(('stone_bricks',8),('cracked_stone_bricks',1),('andesite',1),('cobblestone',.6))
base=pick(('cobblestone',4),('mossy_cobblestone',1),('stone_bricks',3),('andesite',2))
tile=pick(('deepslate_tiles',6),('cracked_deepslate_tiles',1),('deepslate_bricks',1.5))
tstair=pick(('deepslate_tile',6),('deepslate_brick',1.5))
PL='smooth_sandstone'
L=lambda a:f'stripped_spruce_log[axis={a}]'
D=lambda a:f'stripped_dark_oak_log[axis={a}]'
st=lambda m,f,h='bottom':f'{m}_stairs[facing={f},half={h},shape=straight,waterlogged=false]'
sl=lambda m,t='bottom':f'{m}_slab[type={t},waterlogged=false]'
td=lambda f,o='true',h='bottom',m='spruce':f'{m}_trapdoor[facing={f},half={h},open={o},powered=false,waterlogged=false]'
fe=lambda m='spruce':f'{m}_fence[]'
LH='lantern[hanging=true,waterlogged=false]';LS='lantern[hanging=false,waterlogged=false]'
CH=lambda a='y':f'iron_chain[axis={a},waterlogged=false]'
PANE='glass_pane[]'
barrel=lambda f='up':f'barrel[facing={f},open=false]'
plate=lambda m:f'{m}_pressure_plate[powered=false]'
candle=lambda n:f'candle[candles={n},lit=true,waterlogged=false]'
CAMP='campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]'
OPP=dict(north='south',south='north',east='west',west='east')
H4_=('north','east','south','west')
DV=dict(north=(0,-1),south=(0,1),east=(1,0),west=(-1,0))

# ---------- foundation & ground floor (front = south = +z) ----------
# Depth rule used everywhere: infill sits on the wall plane, the timber frame stands one block proud of it.
F(-1,27,-2,-1,-1,15,base);F(3,13,-2,-1,15,19,base);F(27,39,-2,-1,0,14,base);F(14,28,-2,-1,15,18,base)
F(0,26,0,0,0,14,'spruce_planks')
for x in range(0,27):
    for z in range(0,15):
        if x in(0,26) or z in(0,14):
            S(x,0,z,base())
            for y in range(1,6): S(x,y,z,stone() if y>2 else base())
for x in range(4,13):
    for z in range(15,18):
        if x in(4,12) or z==17:
            S(x,0,z,base())
            for y in range(1,6): S(x,y,z,stone() if y>2 else base())
for x in range(1,26):
    for z in range(1,14):
        if x in(1,25) or z in(1,13): S(x,0,z,'dark_oak_planks')
F(5,11,0,0,14,16,'spruce_planks');F(5,11,1,5,14,16,'air')
def post(x,z,y0,y1):
    S(x,y0,z,'polished_andesite')
    for y in range(y0+1,y1+1): S(x,y,z,L('y'))
def at(axis,c,p): return (c,p) if axis=='x' else (p,c)
def ground(axis,plane,out,c0,c1,posts,plinth=True):
    """stone storey: proud posts on footings, battered plinth, stone arches and corbels carrying the jetty"""
    dx,dz=DV[out];o=dx+dz;q=plane+o
    lo_,hi_=('west','east') if axis=='x' else('north','south')
    for c in range(c0,c1+1):
        x,z=at(axis,c,q)
        if c in posts:
            S(x,0,z,'polished_andesite');post(x,z,1,5)
            X,Z=at(axis,c,q+o);S(X,5,Z,st('spruce',OPP[out],'top'))
            continue
        if plinth: S(x,0,z,base());S(x,1,z,st(pick(('stone_brick',3),('cobblestone',1),('mossy_cobblestone',.5))(),OPP[out]))
        if c-1 in posts: S(x,5,z,st('stone_brick',lo_,'top'))
        elif c+1 in posts: S(x,5,z,st('stone_brick',hi_,'top'))
        else: S(x,5,z,sl('stone_brick','top'))
def slit(axis,plane,out,c,w=1):
    """recessed stone window with timber hood and sill"""
    dx,dz=DV[out];o=dx+dz
    for k in range(c,c+w):
        x,z=at(axis,k,plane)
        for y in(2,3): S(x,y,z,PANE)
        S(x,4,z,st('stone_brick',OPP[out],'top'))
        X,Z=at(axis,k,plane+o);S(X,4,Z,st('spruce',OPP[out]))
ground('z',0,'west',-1,15,(-1,5,9,15))
ground('x',0,'north',-1,27,(-1,6,13,19,27))
ground('x',14,'south',-1,2,(-1,))
ground('x',14,'south',14,26,(14,18,22,26),False)
ground('x',17,'south',3,13,(3,6,10,13),False)
for z in (3,7,12): slit('z',0,'west',z)
for x in (3,9,16,24): slit('x',0,'north',x)
slit('x',14,'south',1)
for z in(15,16): S(3,0,z,base());S(3,1,z,st('stone_brick','east'));S(13,0,z,base());S(13,5,z,sl('stone_brick','top'))
for x in(4,12):
    for y in(2,3): S(x,y,15,PANE)
# shop windows: glass recessed between the proud posts
for a in (15,19,23):
    F(a,a+2,2,4,14,14,PANE);F(a,a+2,1,1,14,14,'spruce_planks');F(a,a+2,5,5,14,14,L('x'))
    S(a,4,14,st('spruce','west','top'));S(a+2,4,14,st('spruce','east','top'))
    for x in range(a,a+3): S(x,1,15,td('south','true','top'))
for x in(14,18,22,26): S(x,0,14,base());[S(x,y,14,L('y')) for y in range(1,6)]
# entrance: 3-wide archway, door leaves folded open
F(7,9,1,4,17,17,'air')
for y,h in((1,'lower'),(2,'upper')):
    S(7,y,17,f'spruce_door[facing=north,half={h},hinge=left,open=true,powered=false]')
    S(9,y,17,f'spruce_door[facing=north,half={h},hinge=right,open=true,powered=false]')
S(7,3,17,st('dark_oak','west','top'));S(9,3,17,st('dark_oak','east','top'))
F(7,9,4,4,17,17,D('x'));F(5,11,5,5,17,17,L('x'))
for x in (5,11): S(x,2,17,PANE);S(x,3,17,PANE);S(x,1,18,td('south','true','top'));S(x,4,18,st('spruce','north'))
S(7,4,18,st('spruce','west','top'));S(9,4,18,st('spruce','east','top'));F(7,9,5,5,18,18,L('x'));S(8,4,18,LH)
for x in(5,11): S(x,5,18,L('x'));S(x,0,18,base());
F(7,9,0,0,17,18,'polished_andesite');S(4,0,18,base());S(12,0,18,base());S(4,1,18,st('stone_brick','north'));S(12,1,18,st('stone_brick','north'))
S(4,5,18,st('stone_brick','west','top'));S(12,5,18,st('stone_brick','east','top'))
for x in range(6,11): S(x,0,19,st('stone_brick','north'))
for x in(5,11): S(x,0,19,'polished_andesite');S(x,1,19,'stone_brick_wall[]');S(x,2,19,LS)
for x in range(1,26): S(x,5,0,L('x'))
for z in range(1,14): S(0,5,z,L('z'));S(26,5,z,L('z'))

# ---------- upper floor (jettied all round) ----------
F(-2,28,6,6,-2,16,'spruce_planks');F(1,15,6,6,15,19,'spruce_planks')
def infillwall(cells):
    for x,z in cells:
        for y in range(7,12): S(x,y,z,PL)
infillwall([(x,-1) for x in range(-1,28)]+[(x,15) for x in range(-1,28) if not 3<=x<=13]+[(X,z) for X in(-1,27) for z in range(0,15)]
    +[(x,18) for x in range(2,15)]+[(X,z) for X in(2,14) for z in(16,17)])
flower=pick(('fern',3),('red_tulip',2),('white_tulip',2),('azure_bluet',2))
def END(out,dark=True): return (D if dark else L)('z' if out in('north','south') else 'x')
def frame(axis,plane,out,c0,c1,posts,windows=(),braces=()):
    """timber storey: bressummer, posts, top plate, stair braces, casements with sill, shutters and hood"""
    dx,dz=DV[out];o=dx+dz;q=plane+o
    lo_,hi_=('west','east') if axis=='x' else('north','south')
    P=lambda c,y,s,k=0: S(*(lambda a:(a[0],y,a[1]))(at(axis,c,q+k*o)),s)
    for c in range(c0,c1+1): P(c,6,D(axis));P(c,10,L(axis))
    for c in posts:
        for y in range(7,10): P(c,y,L('y'))
        P(c,6,END(out));P(c,10,END(out,False))
        P(c,9,td(out),1)                       # carved bracket plate under the eaves
        for y in range(7,11):
            x,z=at(axis,c,plane)
            if G(x,y,z)==PL: S(x,y,z,L('y'))
    for a,b in windows:
        for c in range(a,b+1):
            for y in(8,9): S(*(lambda t:(t[0],y,t[1]))(at(axis,c,plane)),PANE)
            if b==a: P(c,7,sl('spruce','top'))
            else: P(c,7,'grass_block[snowy=false]');P(c,8,flower());P(c,7,td(out,'true','top','dark_oak'),1)
        for c in(a-1,b+1):
            if c not in posts:
                for y in(8,9): P(c,y,td(out))
                if b>a: P(c,7,td(lo_ if c<a else hi_,'true','top','dark_oak'))
    for c,d,n in braces:                       # (foot, +1/-1, panel width)
        f=hi_ if d>0 else lo_
        for i in range(n):
            P(c+d*i,7+i,st('spruce',f))
            if i<n-1: P(c+d*(i+1),7+i,st('spruce',OPP[f],'top'))
frame('x',15,'south',15,24,(16,20,24),[(18,18),(22,22)])
frame('x',15,'south',-2,1,(-2,),[(0,0)])
frame('x',18,'south',1,15,(1,5,11,15),[(7,9)],[(2,1,3),(14,-1,3)])
frame('x',-1,'north',-2,28,(-2,2,5,8,11,14,18,22,28),[(6,7),(9,10),(24,26)],[(15,1,3),(21,-1,3),(3,1,2),(13,-1,2)])
frame('z',-1,'west',-2,16,(-2,3,7,11,16),[(5,5),(9,9)],[(0,1,3),(14,-1,3)])
frame('z',27,'east',-2,13,(-2,3,7,11),[(1,1),(5,5),(9,9)])
frame('z',2,'west',17,18,(),);frame('z',14,'east',17,18,(),)
for X,o in((1,'west'),(15,'east')):
    for z in(17,18):
        S(X,8,z,td(o));S(X,9,z,td(o));S(X,7,z,sl('spruce','top'))
    for y in range(7,11): S(X,y,16,L('y'))
# big shop-floor window: mullions
for y in(8,9):
    for x in(6,10): S(x,y,19,td('south'))

# ---------- roofs: a height field; the highest roof wins each column ----------
# bell-cast profiles: shallow at the eaves, steep towards the ridge
H={}   # (x,z)->(top y, stair facing, kind, row share 0..1)
def prop(x,z,h,face,kind,t):
    c=H.get((x,z))
    if c is None or h>c[0]: H[(x,z)]=(h,face,kind,t)
def gable(axis,centre,HS,a,b,verges):
    n=len(HS)-1;lo_,hi_=('north','south') if axis=='x' else('west','east')
    for k in range(a,b+1):
        for d,h in enumerate(HS):
            kind='verge' if k in verges else 'ridge' if d==n else 'eave' if d==0 else 'field'
            for c,f in((centre-n+d,OPP[lo_]),(centre+n-d,OPP[hi_])):
                prop(*at(axis,k,c),h,f,kind if d<n or k not in verges else 'vridge',d/n)
gable('x',7,[10,11,12,13,14,15,16,18,19,21,22],-3,29,(-3,29))          # main range
gable('z',8,[10,11,12,14,16,18,20,23,25],-4,21,(-4,21))                 # tall cross wing, gable to the quay
gable('z',20,[11,13,15,17,19],5,17,(17,))                               # front gablet through the eaves
gable('z',17,[12,14,16,18],-3,9,(-3,))                                  # rear gablet
def shingle(t):
    """weathering gradient: rough and pale at the eaves, dark smooth tiles towards the ridge"""
    t+=random.uniform(-.16,.16)
    return 'cobbled_deepslate' if t<.22 else 'deepslate_brick' if t<.5 else 'deepslate_tile'
FULL={'cobbled_deepslate':'cobbled_deepslate','deepslate_brick':'deepslate_bricks','deepslate_tile':'deepslate_tiles'}
def layroof(H,outside):
    def free(x,y,z,s):
        if G(x,y,z)=='air': S(x,y,z,s)
    for (x,z),(h,f,k,t) in H.items():
        soffit=st('dark_oak',OPP[f],'top')
        if k=='ridge':
            S(x,h,z,sl('dark_oak'));S(x,h-1,z,'dark_oak_planks');free(x,h-2,z,'dark_oak_planks');continue
        if k=='vridge':
            S(x,h+1,z,sl('dark_oak'));S(x,h,z,'dark_oak_planks');S(x,h-1,z,D('y'));continue
        if k=='verge':                          # bargeboard: one block above the tiles, soffit stair below
            S(x,h+1,z,st('dark_oak',f));S(x,h,z,'dark_oak_planks');S(x,h-1,z,soffit)
            lo=min([H[c][0] for a,b in((1,0),(-1,0),(0,1),(0,-1)) if (c:=(x+a,z+b)) in H and H[c][2]=='verge' and H[c][0]<h]+[h-1])
            for y in range(lo+1,h): S(x,y,z,'dark_oak_planks' if y>lo+1 or h-lo<3 else soffit)
            continue
        if k=='eave':
            S(x,h,z,st('dark_oak',f))
            if (x if f in('north','south') else z)%2==0: S(x,h-1,z,st('spruce',f,'top'))   # rafter tails
            continue
        rim=(z==16 and 16<=x<=24) or (z==-2 and 14<=x<=20)
        m='dark_oak' if rim else shingle(t);S(x,h,z,st(m,f))
        lo=min([H[c][0] for a,b in((1,0),(-1,0),(0,1),(0,-1)) if (c:=(x+a,z+b)) in H and H[c][0]<h and H[c][2] in('field','ridge')]+[h-1])
        for y in range(max(lo,h-4),h): free(x,y,z,'dark_oak_planks' if rim or outside(x,z) and y==lo else st(shingle(t),f) if y>lo else FULL[shingle(t)])
layroof(H,lambda x,z: (z in(19,20) and 1<=x<=15) or z==-3 or x in(-2,28) and z not in(16,-2))

def gablewall(axis,plane,out,cells,posts,beams,y0=11):
    """recessed plaster with proud king/queen posts, collar beams and beam ends"""
    dx,dz=DV[out];o=dx+dz
    for c in cells:
        x,z=at(axis,c,plane);X,Z=at(axis,c,plane+o)
        for y in range(y0,H[(x,z)][0]):
            if G(x,y,z)=='air': S(x,y,z,PL)
        for y in range(y0,H[(X,Z)][0]):
            if G(X,y,Z)!='air': continue
            if c in posts and y in beams: S(X,y,Z,END(out,False))
            elif y in beams: S(X,y,Z,L(axis))
            elif c in posts: S(X,y,Z,L('y'))
def diag(axis,q,c,y,d,n,m='spruce'):
    f=(('east','west') if axis=='x' else('south','north'))[d<0]
    for i in range(n):
        for cc,yy,s in((c+d*i,y+i,st(m,f)),(c+d*(i+1),y+i,st(m,OPP[f],'top'))):
            x,z=at(axis,cc,q)
            if G(x,yy,z)=='air' and not(i==n-1 and cc==c+d*n): S(x,yy,z,s)
def light(axis,plane,out,cs,ys,sill=True):
    o=sum(DV[out])
    for c in cs:
        for y in ys: S(*(lambda a:(a[0],y,a[1]))(at(axis,c,plane)),PANE)
        if sill:
            x,z=at(axis,c,plane+o)
            if len(cs)<3: S(x,ys[0]-1,z,sl('spruce','top')) if G(x,ys[0]-1,z)=='air' else None;continue
            S(x,ys[0]-1,z,'grass_block[snowy=false]');S(x,ys[0],z,flower())
            x,z=at(axis,c,plane+2*o);S(x,ys[0]-1,z,td(out,'true','top','dark_oak'))
# quay gable (cross wing, front) with cargo door
gablewall('x',18,'south',range(3,14),(5,11),(16,))
diag('x',19,3,11,1,2);diag('x',19,13,11,-1,2)
for x in(6,10):
    for y in(12,13,14): S(x,y,19,td('south',m='dark_oak'))
F(7,9,12,15,18,18,'dark_oak_planks');F(8,8,12,15,18,18,'spruce_planks')
for x in(7,9): S(x,14,18,PANE)
S(7,15,19,st('spruce','west','top'));S(9,15,19,st('spruce','east','top'))
for x in(7,8,9): S(x,12,20,td('south','false','bottom'));S(x,11,20,st('spruce','north','top'))
light('x',18,'south',(8,),(18,19),False);S(8,17,19,sl('spruce'))
# hoist: beam through the gable apex, braced, with chain and load
for z in range(18,25): S(8,21,z,D('z'))
S(8,20,20,st('spruce','north','top'));S(8,20,19,L('y'));S(8,22,24,sl('dark_oak'))
for y in range(16,21): S(8,y,24,CH())
S(8,15,24,barrel());S(7,15,24,td('west'));S(9,15,24,td('east'))
# rear gable of the cross wing
gablewall('x',-1,'north',range(3,14),(5,8,11),(16,))
light('x',-1,'north',(6,7,9,10),(13,14));diag('x',-2,3,11,1,2);diag('x',-2,13,11,-1,2)
# end gables of the range
gablewall('z',-1,'west',range(0,15),(3,7,11),(15,));light('z',-1,'west',(5,9),(13,14));light('z',-1,'west',(6,8),(17,18),False)
gablewall('z',27,'east',range(0,15),(3,7,11),(15,));light('z',27,'east',(5,9),(13,14));light('z',27,'east',(6,8),(17,18),False)
diag('z',-2,0,11,1,3);diag('z',-2,14,11,-1,3)
# gablets
gablewall('x',15,'south',range(17,24),(18,22),(15,));light('x',15,'south',(19,20,21),(12,13,14));S(20,16,16,L('y'));S(20,17,16,L('y'))
for x in(19,21): S(x,14,16,st('spruce','west' if x==19 else 'east','top'))
gablewall('x',-1,'north',range(15,20),(15,19),(15,));light('x',-1,'north',(16,17,18),(12,13,14))
# lanterns in the gable apexes
for x,y,z in((20,17,17),(17,16,-3)): S(x,y-1,z,LH) if G(x,y,z)!='air' else None
# ridge crests and finials
def finial(x,y,z,tall=1):
    S(x,y,z,'dark_oak_planks')
    for k in range(tall): S(x,y+1+k,z,'deepslate_tile_wall[]')
    S(x,y+1+tall,z,fe('dark_oak'));S(x,y+2+tall,z,LS)
def crest(cells,h):
    for i,(x,z) in enumerate(cells):
        if i%2==0: S(x,h,z,'dark_oak_planks');S(x,h+1,z,'deepslate_tile_wall[]');S(x,h+2,z,fe('dark_oak'))
        else: S(x,h,z,'dark_oak_planks')
crest([(x,7) for x in range(14,28)],22);crest([(x,7) for x in(-2,-1,0,1,2)],22)
crest([(8,z) for z in range(-2,20)],25)
finial(-3,23,7);finial(29,23,7);finial(8,26,21,2);finial(8,26,-4,2);finial(20,20,17);finial(17,19,-3)

# attic floor
F(0,26,11,11,0,14,'spruce_planks');F(3,13,11,11,15,17,'spruce_planks')
for x in range(0,27):
    for z in (4,10): S(x,11,z,L('x'))

# ---------- corner turret on a dragon post ----------
TX,TZ=27,16
S(TX,0,TZ,'polished_andesite');S(TX,1,TZ,'polished_andesite');F(TX,TX,2,5,TZ,TZ,D('y'))
ring=lambda r:[(TX+a,TZ+b) for a in range(-r,r+1) for b in range(-r,r+1) if max(abs(a),abs(b))==r]
def inward(x,z,r): return 'north' if z-TZ==r else 'south' if z-TZ==-r else 'west' if x-TX==r else 'east'
for x,z in ring(1):
    if z>=TZ: S(x,5,z,st('spruce',inward(x,z,1),'top'))
F(TX-2,TX+2,6,6,TZ-2,TZ+2,'spruce_planks')
for x,z in ring(2):
    if z>=16 or x>=28: S(x,6,z,D('x' if abs(z-TZ)==2 else 'z'))
F(TX-1,TX+1,7,14,TZ-1,TZ+1,'air')
for x,z in ring(2):
    corner=abs(x-TX)==2 and abs(z-TZ)==2
    for y in range(7,15):
        if (x,z)==(26,14) and y<10: S(x,y,z,'air');continue
        S(x,y,z,L('y') if corner else L('x' if abs(z-TZ)==2 else 'z') if y in(7,11,14) else PANE if z>=16 and (y<11 or x==TX or z==TZ) else PL)
    if corner and z==18: S(x,6,z,D('z'))
for x,z in ring(3):
    if abs(x-TX)==3 and abs(z-TZ)==3: continue
    o=OPP[inward(x,z,3)]
    if (o=='south' and abs(x-TX)<2) or (o=='east' and z>=16 and z<18): S(x,7,z,td(o,'true','top','dark_oak'));S(x,11,z,td(o,'true','top'))
# spire of lapped spruce shingles under a dark eave
for x,z in ring(3):
    S(x,14,z,st('dark_oak',inward(x,z,3)))
    if (x+z)%2 and z>=16 and not(abs(x-TX)==3 and abs(z-TZ)==3): S(x,13,z,st('spruce',inward(x,z,3),'top'))
F(TX-1,TX+1,15,16,TZ-1,TZ+1,'spruce_planks')
for r,ys in((2,(15,16)),(1,(17,18))):
    for x,z in ring(r):
        for y in ys: S(x,y,z,st('spruce',inward(x,z,r)))
F(TX,TX,15,20,TZ,TZ,'dark_oak_planks');S(TX,21,TZ,'deepslate_tile_wall[]')
for d,f in DV.items(): S(TX+f[0],19,TZ+f[1],st('dark_oak',OPP[d]))
for y in(22,23): S(TX,y,TZ,'deepslate_tile_wall[]')
S(TX,24,TZ,fe('dark_oak'));S(TX,25,TZ,LS)
S(TX,15,TZ,'dark_oak_planks')
for y in range(11,15): S(TX,y,TZ,CH())
S(TX,10,TZ,LH)

# ---------- workshop wing (open timber shed, east side) ----------
keep=dict(B);main=H;H={}
gable('x',7,[5,6,7,8,9,10,11,12,13],29,41,(41,));layroof(H,lambda x,z:z in(0,14) or x==40)
for x in range(32,37):
    edge=x in(32,36);m='dark_oak' if edge else 'deepslate_tile'
    for z,y,t in((13,10,'bottom'),(12,10,'top'),(11,11,'bottom'),(10,11,'top'),(9,12,'bottom')): S(x,y,z,sl(m,t))
    if edge:
        for z in(10,11,12):
            for y in range(H[(x,z)][0]-1,11 if z>10 else 12):
                if G(x,y,z)=='air' or y>=H[(x,z)][0]: S(x,y,z,'spruce_planks' if z<12 else L('y')) if G(x,y,z)=='air' or 'stairs' in G(x,y,z) else None
    else:
        S(x,8,12,L('x'));S(x,9,12,PANE)
        for y in(8,9): S(x,y,11,'air')
for x in(32,36): S(x,9,13,td('south','true','top','dark_oak'))
crest([(x,7) for x in range(31,41)],13);finial(41,14,7)
for k,v in keep.items():
    if v!='air': B[k]=v
F(27,38,0,0,1,14,pick(('cobblestone',3),('andesite',3),('gravel',2),('stone_bricks',2)))
for z in range(1,14):
    for y in range(1,H[(38,z)][0]):
        if G(38,y,z)=='air': S(38,y,z,base() if y<=2 else 'spruce_planks')
    S(39,0,z,base());S(39,1,z,st('cobblestone','west'))
    top=H[(39,z)][0]
    for y in(5,9):
        if y<top: S(39,y,z,L('z'))
for z in(1,5,9,13):
    S(39,0,z,'polished_andesite');post(39,z,1,min(H[(39,z)][0]-1,9));S(39,5,z,END('east'))
S(39,10,7,L('y'));S(39,11,7,L('y'))
diag('z',39,2,6,1,2);diag('z',39,12,6,-1,2)
for z in(6,7,8):
    S(38,3,z,PANE);S(38,4,z,PANE);S(39,2,z,'grass_block[snowy=false]');S(39,3,z,flower());S(40,2,z,td('east','true','top','dark_oak'))
for z in(6,8): S(38,7,z,PANE);S(38,8,z,PANE)
for x in range(28,39):
    for y in range(1,6): S(x,y,1,base() if y<=2 else 'spruce_planks')
    S(x,5,0,L('x'));S(x,5,14,L('x'));S(x,0,0,base());S(x,1,0,st('cobblestone','south'))
for x in(29,33,38):
    S(x,0,0,'polished_andesite');post(x,0,1,4);S(x,5,0,END('north'))
    post(x,14,1,4);S(x,5,14,END('south'))
for x in(31,35,36): S(x,3,1,PANE);S(x,4,1,PANE);S(x,2,0,st('spruce','south','top'))
for x,f in((30,'west'),(32,'east'),(34,'west'),(37,'east')): S(x,4,14,st('spruce',f,'top'))
for x in(30,32,34,37): S(x,3,14,td('west' if x in(32,37) else 'east')) if False else None
for x in range(34,38): S(x,1,14,fe())
for z in range(2,14): S(33,6,z,L('z')) if G(33,6,z)=='air' else None
for x in(31,36):
    S(x,11,7,'dark_oak_planks')
    for y in(9,10): S(x,y,7,CH())
    S(x,8,7,LH)
H=main
F(26,27,1,3,6,8,'air');F(26,27,0,0,6,8,'spruce_planks')
for y in range(1,5): S(26,y,5,L('y'));S(26,y,9,L('y'))
F(26,26,4,4,6,8,L('z'))
S(26,3,6,st('spruce','north','top'));S(26,3,8,st('spruce','south','top'))
F(34,37,1,1,2,4,'spruce_log[axis=x]');F(34,37,2,2,2,3,'spruce_log[axis=x]');F(34,37,3,3,2,2,'stripped_spruce_log[axis=x]')
S(29,1,2,'crafting_table');S(30,1,2,'fletching_table');S(31,1,2,'smithing_table');S(32,1,2,barrel('south'))
S(29,2,2,LS);S(32,2,2,'potted_fern')
S(31,1,7,'stonecutter[facing=north]');S(32,1,7,L('x'));S(33,1,7,L('x'));S(30,1,7,sl('spruce','top'))
S(36,1,7,'grindstone[face=floor,facing=east]')
for x in(35,36,37): S(x,1,11,sl('spruce','top'))
S(36,2,11,st('spruce','north'));S(35,2,11,LS)
S(28,1,10,'spruce_log[axis=y]');S(28,2,10,'spruce_planks');S(28,1,11,barrel());S(28,1,3,barrel());S(28,1,4,'spruce_planks')

# ---------- chimney & hearth ----------
brick=pick(('stone_bricks',6),('cracked_stone_bricks',1),('andesite',1),('cobblestone',1))
F(21,23,0,25,1,3,brick)
F(22,22,1,3,2,3,'air');S(22,1,2,CAMP);S(22,3,3,st('stone_brick','north','top'))
for x in(21,22,23): S(x,4,4,sl('spruce','top'))
S(21,5,4,LS);S(23,5,4,'potted_spruce_sapling')
def collar(y,half):
    for x in range(20,25):
        for z in range(0,5):
            if x in(20,24) or z in(0,4): S(x,y,z,st('stone_brick',{20:'east',24:'west'}.get(x,'south' if z==0 else 'north'),half))
collar(24,'top');collar(17,'bottom');collar(16,'top')
for x in(21,23):
    for z in(1,3):
        for y in range(18,24): S(x,y,z,'stone_brick_wall[]')      # fluted corners
        S(x,26,z,'stone_brick_wall[]');S(x,27,z,sl('stone_brick'))
S(22,25,2,CAMP)

# ---------- staircases ----------
F(5,9,6,6,1,2,'air')
for i in range(6):
    for z in(1,2):
        S(5+i,1+i,z,st('spruce','east'))
        if i: S(5+i,i,z,st('spruce','west','top'))
for x in range(4,10): S(x,7,3,fe())
S(4,7,1,fe());S(4,7,2,fe())
F(16,19,11,11,7,7,'air')
for i in range(5):
    S(16+i,7+i,7,st('spruce','east'))
    if i: S(16+i,6+i,7,st('spruce','west','top'))
for x in range(16,21): S(x,12,6,fe());S(x,12,8,fe())
for z in(6,7,8): S(15,12,z,fe())

# ---------- structure & light ----------
for x in(13,19):
    for z in range(3,14): S(x,5,z,L('z'))
    for z in(5,10): post(x,z,1,4)
for x,z in((4,7),(8,10),(16,7),(16,12),(23,6),(22,10),(8,15),(3,12)): S(x,5,z,CH());S(x,4,z,LH)
for x in(13,22):
    for z in range(0 if x==13 else 4,15): S(x,10,z,L('z'))
    for z in(5,11): S(x,9,z,LH)
for x,z in((4,10),(8,5),(8,16),(18,4),(18,11),(25,4),(2,4)): S(x,10,z,LH)
for x,z in((4,7),(12,7),(23,7),(8,14)):
    y=H[(x,z)][0]+1
    while G(x,y,z)=='air': y-=1
    while G(x,y,z)!='air': y-=1
    for k in range(15,y+1): S(x,k,z,CH())
    S(x,14,z,LH)

# ---------- showroom ----------
CASES=[]
PED=D('y')
def case(x,y,z,f): S(x,y,z,PED);CASES.append((x,y,z,f))
def row(axis,fixed,cs,y,f,fill='spruce'):
    """display counter: a case on every other block, joined by shelves"""
    for c in cs: case(*(lambda a:(a[0],y,a[1]))(at(axis,c,fixed)),f)
    for c in range(min(cs),max(cs)):
        x,z=at(axis,c,fixed)
        if c not in cs and G(x,y,z)=='air': S(x,y,z,sl(fill,'top'))
def island(cs,z0,y):
    """two counters back to back; the spine keeps their glass apart and carries plants and lamps"""
    row('x',z0,cs,y,'north');row('x',z0+2,cs,y,'south')
    for i,x in enumerate(range(min(cs),max(cs)+1)):
        S(x,y,z0+1,'dark_oak_planks')
        if x not in cs: S(x,y+1,z0+1,('potted_fern','potted_spruce_sapling')[i//2%2])
def feature(x,y,z,f):
    """centre piece: two blocks high on a stepped dais"""
    for a in(-1,0,1):
        for b in(-1,0,1): S(x+a,y,z+b,sl('dark_oak'))
    S(x,y,z,'polished_andesite');case(x,y+1,z,f)
def runner(cells,y,c):
    for x,z in cells:
        if G(x,y,z)=='air': S(x,y,z,c+'_carpet')
# counter: clerk / NPC stands at x=2..4, z=6..9
for z in(7,8,9): S(5,1,z,barrel('east'))
for x in(2,3,4): S(x,1,10,'spruce_planks')
S(5,1,10,L('y'));S(5,1,6,L('y'));S(5,2,10,LS);S(5,2,6,'potted_poppy');S(3,2,10,candle(3))
for z in(5,9): S(1,1,z,'bookshelf');S(1,2,z,'bookshelf')
S(1,3,5,'potted_fern');S(1,3,9,LS)
for z in(6,8): S(1,1,z,barrel('east'))
# 1F
feature(11,1,8,'west')
row('x',13,(15,17,19,21,23,25),1,'north')                  # behind the street windows
for x in(18,22): S(x,1,13,'dark_oak_planks');S(x,2,13,'potted_spruce_sapling')
island((14,16,18,20,22),7,1)
row('x',1,(13,15,17,19),1,'south')                          # back wall
row('x',13,(1,3),1,'north')
S(25,1,2,'bookshelf');S(25,2,2,'bookshelf');S(25,3,2,LS)
runner([(8,z) for z in range(4,17)],1,'red');runner([(x,5) for x in range(20,25)]+[(24,z) for z in range(5,11)],1,'red')
runner([(x,11) for x in range(9,26)],1,'red');runner([(x,4) for x in range(9,20)],1,'red')
for x in(5,11): S(x,1,16,'potted_spruce_sapling');S(x,1,15,st('spruce','west' if x==5 else 'east'))
# 2F
feature(8,7,13,'north')
row('x',17,(4,6,8,10,12),7,'north')                         # bay window
row('x',14,(15,17,19,21,23),7,'north')
row('z',0,(5,7,9,11,13),7,'east')
row('x',0,(12,14,16,18),7,'south');case(25,7,0,'south')
row('z',26,(4,6,8,10,12),7,'west')
island((5,7,9,11),6,7)
case(27,7,16,'west')                                        # corner turret
runner([(x,10) for x in range(2,25)],7,'cyan');runner([(x,4) for x in range(2,25)],7,'cyan')
runner([(2,z) for z in range(5,10)]+[(24,z) for z in range(5,14)],7,'cyan')
runner([(x,z) for x in(26,27,28) for z in(15,16,17)],7,'green')
# attic storage
for x,z,h in((2,4,1),(3,5,1),(2,5,1),(24,10,2),(23,10,1),(24,9,1),(10,10,1),(11,10,2),(11,4,1),(6,15,1),(10,15,2),(10,16,1)):
    for k in range(h): S(x,12+k,z,random.choice([barrel(),'spruce_planks',barrel('south')]))
F(22,25,12,12,5,5,'stripped_spruce_log[axis=x]');S(4,12,9,'white_wool');S(5,12,9,'brown_wool');S(4,13,9,'white_wool')

# ---------- outside: awning, hanging-chair sign, goods ----------
F(14,24,0,0,15,17,'spruce_planks')
for x in range(15,25):
    c='green_wool' if x%2==0 else 'white_wool'
    S(x,5,17,c);S(x,4,18,c);S(x,0,18,st('spruce','north'))
for x in(14,18,22,25):
    S(x,0,18,'polished_andesite')
    if x>14:
        for y in(1,2,3): S(x,y,18,fe())
        S(x,4,17,fe())
for x in(16,20,24): S(x,4,17,LH)
S(15,1,16,st('spruce','north'));S(16,1,16,st('spruce','north'));S(17,1,16,barrel());S(17,2,16,'potted_fern')
S(20,1,17,fe());S(20,2,17,plate('spruce'));S(19,1,17,st('spruce','west'));S(21,1,17,st('spruce','east'))
S(23,1,16,barrel('south'));S(24,1,16,barrel());S(24,2,16,barrel('south'));S(23,2,16,LS);S(24,1,17,'spruce_planks')
# hanging chair sign on its own post
S(1,0,24,'stone_bricks');S(1,1,24,'polished_andesite')
for y in range(2,8): S(1,y,24,D('y'))
for f in H4_: S(1+DV[f][0],0,24+DV[f][1],st('stone_brick',OPP[f]))
S(1,8,24,'deepslate_tile_wall[]');S(1,9,24,LS)
for x in(2,3,4): S(x,7,24,fe('dark_oak'))
S(2,6,24,st('dark_oak','west','top'));S(4,6,24,CH());S(4,5,24,st('spruce','west'))
for p,s_ in(((1,0,17),barrel()),((0,0,17),'spruce_planks'),((1,1,17),barrel('south')),((0,0,18),barrel('west')),((1,0,18),'spruce_planks')): S(*p,s_)
for x in(-3,-4):
    for z in(10,11,12): S(x,0,z,'spruce_log[axis=z]')
for z in(10,11): S(-3,1,z,'spruce_log[axis=z]')
for x in range(28,39): S(x,0,15,st('cobblestone','north'))
S(34,0,16,barrel());F(35,37,0,0,16,16,'spruce_log[axis=x]')
bush='spruce_leaves[distance=1,persistent=true,waterlogged=false]'
for x,z,h in((2,-2,1),(3,-2,2),(4,-2,1),(15,-2,1),(16,-2,1),(22,-2,2),(23,-2,1),(-2,2,1),(-2,3,2),(-2,6,1),(35,-1,1),(36,-1,2),(40,3,1),(40,11,2),(40,12,1)):
    for y in range(h):
        if G(x,y,z)=='air': S(x,y,z,bush)
for x in(8,9,10,11): S(x,0,-2,'spruce_log[axis=x]')
for x in(9,10): S(x,1,-2,'spruce_log[axis=x]')
S(17,0,-2,barrel());S(18,0,-2,barrel('north'));S(18,1,-2,barrel())
SIGN={}
def wsign(x,y,z,f,lines): S(x,y,z,f'spruce_wall_sign[facing={f},waterlogged=false]');SIGN[(x,y,z)]=lines
wsign(8,6,20,'south',['','가구점','',''])
wsign(6,3,19,'south',['','어서오세요','',''])

# ---------- neighbour-dependent states (stairs / fences / panes / walls) ----------
H4=['north','east','south','west']
isst=lambda s:'_stairs' in s
def fix():
    for p,s in list(B.items()):
        if not isst(s): continue
        x,y,z=p;n,q=parse(s);f=q['facing'];ax=lambda d:d in('east','west')
        def at(d):
            t=G(x+DV[d][0],y,z+DV[d][1])
            return parse(t)[1]['facing'] if isst(t) and parse(t)[1]['half']==q['half'] else None
        ccw=H4[(H4.index(f)-1)%4];a,b=at(f),at(OPP[f]);shape='straight'
        if a and ax(a)!=ax(f) and at(OPP[a])!=f: shape='outer_left' if a==ccw else 'outer_right'
        elif b and ax(b)!=ax(f) and at(b)!=f: shape='inner_left' if b==ccw else 'inner_right'
        B[p]=f"{n}[facing={f},half={q['half']},shape={shape},waterlogged=false]"
    def solid(s,d):
        n,q=parse(s)
        return q['facing']==d if isst(s) else (DV[d][0],0,DV[d][1]) in opaque(s)
    for p,s in list(B.items()):
        n=parse(s)[0];x,y,z=p
        k='fence' if n.endswith('_fence') else 'wall' if n.endswith('_wall') else 'pane' if n.endswith('_pane') else None
        if not k: continue
        c={}
        for d in H4:
            t=G(x+DV[d][0],y,z+DV[d][1]);m=parse(t)[0]
            c[d]=m.endswith({'fence':'_fence','wall':('_wall','_pane'),'pane':('_pane','_wall')}[k]) or solid(t,OPP[d])
        v=lambda b:('low' if b else 'none') if k=='wall' else str(b).lower()
        P={d:v(c[d]) for d in H4}|{'waterlogged':'false'}
        if k=='wall': P['up']='true'
        B[p]=n+'['+','.join(f'{a}={P[a]}' for a in sorted(P))+']'
fix()
def check():
    bad=[]
    for x,y,z,f in CASES:
        dx,dz=DV[f]
        if any(G(x,y+k,z)!='air' for k in(1,2)): bad.append(('case covered',x,y,z,G(x,y+1,z),G(x,y+2,z)))
        if G(x+dx,y,z+dz)!='air' and 'carpet' not in G(x+dx,y,z+dz): bad.append(('button blocked',x,y,z,G(x+dx,y,z+dz)))
        if any((x+a,y,z+b)==c[:3] for c in CASES for a,b in((1,0),(0,1))): bad.append(('glass touches',x,y,z))
    for (x,y,z),s in B.items():
        n,q=parse(s);dn,up=G(x,y-1,z),G(x,y+1,z)
        if n=='lantern' and (up if q['hanging']=='true' else dn)=='air': bad.append((x,y,z,s))
        if (n.startswith('potted') or n.endswith(('carpet','pressure_plate','door')) and 'trapdoor' not in n or n=='candle') and dn=='air': bad.append((x,y,z,s))
        if n.endswith('_bed'):
            d=DV[q['facing']];k=1 if q['part']=='foot' else -1
            if not G(x+k*d[0],y,z+k*d[1]).startswith(n): bad.append((x,y,z,s))
        if s!='air' and 'log' not in n and all(G(x+a,y+b,z+c)=='air' for a,b,c in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))): bad.append(('floating',x,y,z,s))
    # walk test: feet cell free, head cell free, step up/down one block
    soft=lambda s:s=='air' or any(k in s for k in('carpet','_door[','wall_sign','pressure_plate'))
    free=lambda x,y,z:soft(G(x,y,z)) and soft(G(x,y+1,z))
    stand=lambda x,y,z:free(x,y,z) and (not soft(G(x,y-1,z)) and 'fence' not in G(x,y-1,z) or (y==0 and (x,-1,z) not in B))
    seen={(8,0,22)};Q=[(8,0,22)]
    while Q:
        x,y,z=Q.pop()
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            for h in(0,1,-1):
                c=(x+a,y+h,z+b)
                if c in seen or not(-6<=c[0]<=42 and -5<=c[2]<=28) or not stand(*c): continue
                if h==1 and not('_stairs' in G(c[0],y,c[2]) or '_slab' in G(c[0],y,c[2])): continue
                if h==1 and not soft(G(x,y+2,z)): continue
                seen.add(c);Q.append(c)
    for nm,c in dict(shop=(9,1,12),clerk=(3,1,8),floor2=(14,7,10),attic=(8,12,9),turret=(26,7,16),workshop=(30,1,10)).items(): print(nm,'reachable' if c in seen else 'BLOCKED '+G(*c))
    for x,y,z,f in CASES:                                   # a customer must be able to stand in front
        dx,dz=DV[f]
        if not any((x+k*dx,y-j,z+k*dz) in seen for k in(1,2) for j in(0,1)): bad.append(('case unreachable',x,y,z,f))
    print('cases',len(CASES),'bad',bad)
check()
solidB={k:v for k,v in B.items() if v!='air'}
lo=[min(k[i] for k in solidB) for i in range(3)];hi=[max(k[i] for k in solidB) for i in range(3)]
dim=[hi[i]-lo[i]+1 for i in range(3)]
def grid():
    names=['air'];ix={'air':0};A=np.zeros(dim,np.int32)
    for (x,y,z),s in solidB.items():
        if s not in ix: ix[s]=len(names);names.append(s)
        A[x-lo[0],y-lo[1],z-lo[2]]=ix[s]
    return A,names
if __name__=='__main__':
    from render import render
    A,n=grid();print(dim,lo,len(solidB))
    V=dict(se=(99,35,25,18),sw=(99,-35,25,18),s=(99,0,8,20),nw=(99,-145,28,16),i1=(4,15,55,20),i2=(10,15,55,20),i3=(15,15,55,20))
    for a in sys.argv[1:]:
        t,yaw,pit,sc=V[a];print(a,render(A[:,:t-lo[1]],n,f'f_{a}.png',yaw,pit,sc))
