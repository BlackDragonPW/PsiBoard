import sys,os
sys.path.insert(0,'/home/claude/tools')
from arsc import parse_arsc
from axml import decode
res=parse_arsc('resources.arsc')
# map file path -> resource id
f2id={}
for rid,e in res.items():
    for vt,vd,s in e['vals']:
        if s and s.startswith('res/') and s.endswith('.xml') and e['type']=='xml': f2id[s]=rid
os.makedirs('/home/claude/apk/dec',exist_ok=True)
n=0
for p,rid in f2id.items():
    try:
        t=decode(p,res)
    except Exception as ex:
        t='ERR %s'%ex
    open('/home/claude/apk/dec/xml_0x%08x.xml'%rid,'w').write(t); n+=1
print(n)
