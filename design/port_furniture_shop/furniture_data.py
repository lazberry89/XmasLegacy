"""Adds the furniture goods, sets and showcases to goods.yml / showcase.yml. Usage: furniture_data.py <XmasLegacy data dir> <ExecutableItems/items/MyFurniture dir>"""
import base64,os,re,sys
from pathlib import Path
import yaml
data,ei=Path(sys.argv[1]),Path(sys.argv[2])
WOODS=['spruce','oak','dark_oak','birch','jungle','acacia','cherry','mangrove','bamboo','crimson','warped']
COLORS=['white','light_gray','gray','black','brown','red','orange','yellow','lime','green','cyan','light_blue','blue','purple','magenta','pink']
SHORT=[{'light_gray':'lgray','light_blue':'lblue'}.get(c,c) for c in COLORS]
CHEAP,NORMAL,LUX=100_000,200_000,500_000
wood=lambda t:[f'{w}_{t}' for w in WOODS]
color=lambda t:[f'{c}_{t}' for c in SHORT]
sofa=lambda t:[f'{t}_{c}' for c in COLORS]
# set, furniture ids (the first is on display), price, pedestal, side of the buy button
SETS=[
 ('벤치_소파',sofa('benchsofa'),NORMAL,(186,73,307),'EAST'),
 ('코너_소파',sofa('cornersofa'),CHEAP,(186,73,305),'EAST'),
 ('왼쪽_소파',sofa('leftsofa'),CHEAP,(186,73,303),'EAST'),
 ('가운데_소파',sofa('middlesofa'),CHEAP,(186,73,301),'EAST'),
 ('오른쪽_소파',sofa('rightsofa'),CHEAP,(186,73,299),'EAST'),
 ('1인용_소파',sofa('singlesofa'),NORMAL,(186,73,297),'EAST'),
 ('침대',wood('bed'),NORMAL,(190,73,296),'WEST'),
 ('관',wood('coffin'),NORMAL,(190,73,298),'WEST'),
 ('더블_침대',wood('dbed'),NORMAL,(190,73,300),'WEST'),
 ('협탁',wood('nightstand'),CHEAP,(190,73,302),'WEST'),
 ('서랍장',wood('dresser'),NORMAL,(190,73,304),'WEST'),
 ('책상',wood('desk'),NORMAL,(192,73,296),'EAST'),
 ('컴퓨터',color('computer'),NORMAL,(192,73,298),'EAST'),
 ('노트북',color('laptop'),NORMAL,(192,73,300),'EAST'),
 ('모니터',['white_monitor','black_monitor'],CHEAP,(192,73,302),'EAST'),
 ('TV',['tv_big_off','tv_med_off'],NORMAL,(192,73,304),'EAST'),
 ('화분',wood('planter'),CHEAP,(198,73,295),'WEST'),
 ('세면대',wood('sink')+['golden_sink','diamond_sink'],NORMAL,(198,73,297),'WEST'),
 ('변기',wood('toilet')+['white_toilet','black_toilet','golden_toilet','diamond_toilet'],NORMAL,(198,73,299),'WEST'),
 ('레인지',color('stove')+['golden_stove','diamond_stove'],NORMAL,(198,73,301),'WEST'),
 ('벽거울',wood('mirror'),CHEAP,(186,73,285),'EAST'),
 ('전신_거울',wood('standing_mirror'),NORMAL,(191,74,293),'NORTH'),
]
# put up by hand for single pieces; the sets stand on the same pedestals now
OLD=['bench_sofa','corner_sofa','left_sofa','middle_sofa','right_sofa','single_sofa','spruce_bed_frame','spruce_coffin','spruce_double_bed_frame']
def text(t,c='gray',i=0): return '{extra:[{bold:0b,color:"%s",italic:%db,obfuscated:0b,strikethrough:0b,text:"%s",underlined:0b}],text:""}'%(c,i,t)
def made(p,c): return '{extra:[{bold:0b,color:"gray",italic:1b,obfuscated:0b,strikethrough:0b,text:"Made with ",underlined:0b},{color:"%s",italic:0b,text:"%s"}],text:""}'%(c,p)
LORE='['+','.join([text(''),made('ExecutableItems','aqua'),text(''),made('ExecutableItems','aqua'),text('Remaining uses: 1',i=1),text(''),made('MyFurniture','dark_purple')])+']'
def item(i,name):
    d={'items':[{'==':'org.bukkit.inventory.ItemStack','DataVersion':4671,'id':'minecraft:blue_candle','count':1,'components':{
        'minecraft:item_model':f'"myfurniture:{i}"','minecraft:lore':LORE,'minecraft:custom_name':text(name,'white'),
        'minecraft:custom_data':'{PublicBukkitValues:{"executableitems:ei-id":"%s","myfurniture:mf-id":"%s","score:usage":1}}'%(i,i)},'schema_version':1}]}
    return base64.b64encode(yaml.safe_dump(d,allow_unicode=True,sort_keys=False,width=10**6).encode()).decode()
def load(f): return yaml.safe_load((data/f).read_text(encoding='utf8')) or {}
def store(f,d):
    tmp=data/(f+'.new'); tmp.write_text(yaml.safe_dump(d,allow_unicode=True,sort_keys=False,width=10**6),encoding='utf8')
    assert yaml.safe_load(tmp.read_text(encoding='utf8'))==d; os.chmod(tmp,0o777); os.replace(tmp,data/f)
goods,cases=load('goods.yml'),load('showcase.yml')
G=goods.setdefault('goods',{}); S=goods.setdefault('sets',{}); C=cases.setdefault('showcases',{})
for o in OLD: G.pop(o,None); C.pop(o,None)
used={(c['location']['world'],c['location']['x'],c['location']['y'],c['location']['z']):k for k,c in C.items()}
seen=set()
for name,ids,price,pos,face in SETS:
    assert name not in G,name
    for i in ids:
        assert i not in seen,i; seen.add(i)
        n=re.search(r"^name: '&f(.+)'$",(ei/f'{i}.yml').read_text(encoding='utf8'),re.M)[1]
        p=LUX if i.startswith(('golden_','diamond_')) else price
        G.setdefault(i,{'item':item(i,n),'initial-price':p,'change_name':False,'display-name':n,'stock':-1})
    S.setdefault(name,ids)
    at=('port',*map(float,pos))
    if name in C: continue
    if at in used: print('SKIPPED',name,'- pedestal taken by',used[at]); continue
    C[name]={'location':{'==':'org.bukkit.Location','world':'port','x':at[1],'y':at[2],'z':at[3],'pitch':0.0,'yaw':0.0},'face':face}
store('goods.yml',goods); store('showcase.yml',cases)
left={f.stem for f in ei.glob('*.yml')}-seen
print('goods',len(G),'sets',len(S),'showcases',len(C),'furniture',len(seen),'not sold',sorted(left))
