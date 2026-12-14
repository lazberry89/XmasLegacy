import zipfile,json,io,math,re,numpy as np
from functools import lru_cache
from PIL import Image
J=zipfile.ZipFile('C:/Users/lazbe/AppData/Roaming/.minecraft/versions/1.21.11/1.21.11.jar')
NS=set(J.namelist())
def js(p):
    p=f'assets/minecraft/{p}.json'
    return json.loads(J.read(p)) if p in NS else None
strip=lambda s:s.replace('minecraft:','')
@lru_cache(None)
def tex(n):
    p=f'assets/minecraft/textures/{n}.png'
    if p not in NS: return None
    im=Image.open(io.BytesIO(J.read(p))).convert('RGBA'); w=im.width
    return np.asarray(im.crop((0,0,w,w if im.height%w==0 else im.height))).astype(np.float32)
@lru_cache(None)
def model(n):
    m=js('models/'+n)
    if not m: return {},None
    t,e=({},None)
    if 'parent' in m: t,e=model(strip(m['parent']))
    t={**t,**m.get('textures',{})}
    return t,m.get('elements',e)
def rot(v,ax,deg,o=(8,8,8)):
    a=math.radians(deg);c,s=math.cos(a),math.sin(a);v=np.array(v,float)-o;x,y,z=v.T
    if ax=='x': r=np.stack([x,y*c-z*s,y*s+z*c],1)
    elif ax=='y': r=np.stack([x*c+z*s,y,-x*s+z*c],1)
    else: r=np.stack([x*c-y*s,x*s+y*c,z],1)
    return r+o
def quad(f,a,b):
    x,y,z=a;X,Y,Z=b  # order: TL,TR,BR,BL seen from outside
    return {'up':[(x,Y,z),(X,Y,z),(X,Y,Z),(x,Y,Z)],'down':[(x,y,Z),(X,y,Z),(X,y,z),(x,y,z)],
    'north':[(X,Y,z),(x,Y,z),(x,y,z),(X,y,z)],'south':[(x,Y,Z),(X,Y,Z),(X,y,Z),(x,y,Z)],
    'west':[(x,Y,z),(x,Y,Z),(x,y,Z),(x,y,z)],'east':[(X,Y,Z),(X,Y,z),(X,y,z),(X,y,Z)]}[f]
def defuv(f,a,b):
    x,y,z=a;X,Y,Z=b
    return {'up':(x,z,X,Z),'down':(x,16-Z,X,16-z),'north':(16-X,16-Y,16-x,16-y),'south':(x,16-Y,X,16-y),'west':(z,16-Y,Z,16-y),'east':(16-Z,16-Y,16-z,16-y)}[f]
DIR={'up':(0,1,0),'down':(0,-1,0),'north':(0,0,-1),'south':(0,0,1),'west':(-1,0,0),'east':(1,0,0)}
def parse(s):
    m=re.match(r'([^\[]+)(?:\[(.*)\])?',s); return m[1],dict(p.split('=') for p in (m[2] or '').split(',') if p)
def ok(w,p):
    if 'OR' in w: return any(ok(x,p) for x in w['OR'])
    if 'AND' in w: return all(ok(x,p) for x in w['AND'])
    return all(p.get(k,'false') in str(v).split('|') for k,v in w.items())
WOOL=lambda c:f'block/{c}_wool'
def box(a,b,t): return dict(**{'from':a,'to':b},faces={f:{'texture':t} for f in DIR})
def special(n,p):
    r={'south':0,'west':270,'north':180,'east':90}.get(p.get('facing','south'),0)
    if n.endswith('_bed'):
        return [box([0,3,0],[16,9,16],WOOL(n[:-4]))]+([box([2,9,4],[14,11,12],'block/white_wool')] if p.get('part')=='head' else []),0
    if n.endswith('wall_banner'): return [box([1,-12,0],[15,14,1.5],WOOL(n[:-12]))],r
    if n.endswith('_banner'): return [box([1,2,7],[15,30,8],WOOL(n[:-7]))],0
    if 'chest' in n: return [box([1,0,1],[15,14,15],'block/spruce_planks')],0
    if n.endswith('wall_hanging_sign'): return [box([1,0,7],[15,10,9],f'block/stripped_{n[:-18]}_log'),box([0,14,6],[16,16,10],f'block/stripped_{n[:-18]}_log')],r
    if n.endswith('wall_sign'): return [box([0,4,0],[16,12,2],f'block/{n[:-10]}_planks')],r
    if n.endswith('_sign'): return [box([0,8,7],[16,16,9],'block/spruce_planks')],0
    if n in('water','lava'): return [box([0,0,0],[16,14,16],f'block/{n}_still')],0
    if n=='decorated_pot': return [box([1,0,1],[15,16,15],'block/terracotta')],0
    return None,0
@lru_cache(None)
def faces(state):
    n,p=parse(state); out=[]
    if n in('air','cave_air','light','barrier','void_air','structure_void'): return out
    def emit(T,E,rx,ry):
        for e in E:
            a,b=e['from'],e['to']
            for f,d in e['faces'].items():
                t=d['texture']
                for _ in range(9):
                    if isinstance(t,dict): t=t.get('sprite','')
                    if t.startswith('#'): t=T.get(t[1:],'')
                    elif isinstance(T.get(t),(str,dict)) and '/' not in t: t=T[t]
                im=tex(strip(t))
                if im is None: continue
                q=np.array(quad(f,a,b),float); nv=np.array([DIR[f]],float)
                if 'rotation' in e:
                    R=e['rotation']
                    if 'axis' in R: q=rot(q,R['axis'],R['angle'],R['origin']);nv=rot(nv,R['axis'],R['angle'],(0,0,0))
                q=rot(rot(q,'x',-rx),'y',-ry);nv=rot(rot(nv,'x',-rx,(0,0,0)),'y',-ry,(0,0,0))[0]
                cf=None
                if 'cullface' in d or (a==[0,0,0] and b==[16,16,16]): cf=tuple(int(round(c)) for c in nv)
                tint=None
                if 'tintindex' in d:
                    tint=(0.45,0.67,0.33) if 'spruce' not in n else (0.38,0.6,0.38)
                    if n in('redstone_wire',): tint=(.7,0,0)
                if n=='water': tint=(.25,.46,.9)
                out.append((q/16,nv,np.array(d.get('uv',defuv(f,a,b)),float),d.get('rotation',0),im,cf,tint))
    E,r=special(n,p)
    if E: emit({},E,0,-r); return out
    bs=js('blockstates/'+n)
    if not bs: print('no blockstate',n); return out
    L=[]
    if 'variants' in bs:
        for k,v in bs['variants'].items():
            if all(p.get(q.split('=')[0],q.split('=')[1])==q.split('=')[1] for q in k.split(',') if q): L.append(v);break
        else: print('no variant',state)
    else:
        L=[c['apply'] for c in bs['multipart'] if 'when' not in c or ok(c['when'],p)]
    for v in L:
        if isinstance(v,list): v=v[0]
        T,E=model(strip(v['model']))
        if E: emit(T,E,v.get('x',0),v.get('y',0))
    if p.get('waterlogged')=='true': pass
    return out
@lru_cache(None)
def opaque(state):
    s=set()
    for q,nv,uv,r,im,cf,t in faces(state):
        if cf and im[...,3].min()>250 and np.ptp(q,0).round(3).tolist().count(1.0)==2: s.add(cf)
    return frozenset(s)
def render(W,names,out,yaw=45,pitch=30,S=16,bg=(170,200,230)):
    """camera looks from direction (sin yaw, ., cos yaw); yaw=0 -> sees south faces"""
    ya,pi=math.radians(yaw),math.radians(pitch)
    R=np.array([math.cos(ya),0,-math.sin(ya)]);F=np.array([math.sin(ya)*math.cos(pi),math.sin(pi),math.cos(ya)*math.cos(pi)]);U=np.cross(F,R)
    sx,sy,sz=W.shape
    cor=np.array([(x,y,z) for x in(0,sx) for y in(0,sy) for z in(0,sz)],float)
    u=cor@R;v=-(cor@U);u0,v0=u.min(),v.min();w,h=int((u.max()-u0)*S)+4,int((v.max()-v0)*S)+4
    img=np.zeros((h,w,3),np.float32)+bg;zb=np.full((h,w),-1e9,np.float32);trans=[]
    op=[opaque(n) for n in names]
    sh=lambda n:.55+.45*max(0,n[1])+ .28*abs(n[2])+.12*abs(n[0]) if n[1]>=0 else .5
    vis=np.argwhere(W>0)
    def draw(q,uv,ro,im,s,tint,blend):
        P=np.stack([(q@R-u0)*S+1,(-(q@U)-v0)*S+1],1);D=q@F
        A=np.stack([P[1]-P[0],P[3]-P[0]],1);de=np.linalg.det(A)
        if abs(de)<.3: return
        a=np.maximum(np.floor(P.min(0)).astype(int),0);b=np.minimum(np.ceil(P.max(0)).astype(int)+1,(w,h))
        if (b<=a).any(): return
        gx,gy=np.meshgrid(np.arange(a[0],b[0])+.5-P[0,0],np.arange(a[1],b[1])+.5-P[0,1])
        i=np.linalg.inv(A);s1=i[0,0]*gx+i[0,1]*gy;t1=i[1,0]*gx+i[1,1]*gy
        m=(s1>=-1e-3)&(s1<=1.001)&(t1>=-1e-3)&(t1<=1.001)
        d=D[0]+s1*(D[1]-D[0])+t1*(D[3]-D[0]);Z=zb[a[1]:b[1],a[0]:b[0]]
        m&=d>Z+1e-4
        if not m.any(): return
        S1,T1=s1[m],t1[m]
        for _ in range(int(ro)//90%4): S1,T1=T1,1-S1
        H,Wd=im.shape[:2]
        tx=np.clip((uv[0]+(uv[2]-uv[0])*S1)/16*Wd,0,Wd-1e-3).astype(int);ty=np.clip((uv[1]+(uv[3]-uv[1])*T1)/16*H,0,H-1e-3).astype(int)
        # edge cases for flipped uv
        c=im[ty,tx];al=c[:,3]/255;rgb=c[:,:3]*s
        if tint: rgb=rgb*np.array(tint)*1.25
        I=img[a[1]:b[1],a[0]:b[0]];idx=np.argwhere(m)
        if blend:
            I[m]=I[m]*(1-al[:,None])+rgb*al[:,None]
        else:
            k=al>.4;idx=idx[k];I[idx[:,0],idx[:,1]]=rgb[k];Z[idx[:,0],idx[:,1]]=d[m][k]
    for x,y,z in vis:
        st=names[W[x,y,z]]
        for q,nv,uv,ro,im,cf,tint in faces(st):
            if nv@F<=1e-6: continue
            if cf:
                X,Y,Zz=x+cf[0],y+cf[1],z+cf[2]
                if 0<=X<sx and 0<=Y<sy and 0<=Zz<sz:
                    o=W[X,Y,Zz]
                    if tuple(-c for c in cf) in op[o] or (o==W[x,y,z] and ('glass' in st or st.startswith('water'))): continue
            Q=q+(x,y,z);s=min(1.1,sh(nv))
            if 'stained_glass' in st or st.startswith(('water','ice')): trans.append((Q.mean(0)@F,Q,uv,ro,im,s,tint))
            else: draw(Q,uv,ro,im,s,tint,False)
    for t in sorted(trans,key=lambda t:t[0]): draw(*t[1:],True)
    Image.fromarray(np.clip(img,0,255).astype(np.uint8)).save(out);return w,h
