import struct, sys
sys.path.insert(0,'/home/claude/tools')
from arsc import parse_pool, u16, u32
ARSC=None
def rname(rid, res):
    e = res.get(rid)
    t = e['type'] if e else 'res'
    n = e['name'] if e else '?'
    if n=='0_resource_name_obfuscated': n = '%s_0x%08x'%(t,rid)
    return t,n
def decode(path, res):
    b=open(path,'rb').read()
    sp = parse_pool(b,8)
    off = 8+u32(b,8+4)
    rmap=[]
    out=[]; depth=0; ns={}
    total=len(b)
    while off<total:
        typ,hs,size = u16(b,off),u16(b,off+2),u32(b,off+4)
        if typ==0x0180:
            rmap=[u32(b,off+8+4*i) for i in range((size-8)//4)]
        elif typ==0x0100:
            pfx,uri = u32(b,off+16),u32(b,off+20); ns[sp[uri]]=sp[pfx]
        elif typ==0x0102:
            nm = u32(b,off+20); ac = u16(b,off+28)
            tag = sp[nm]; attrs=[]
            for i in range(ac):
                a=off+36+20*i
                ans,an,raw,vs_,vt,vd = struct.unpack_from('<iiiHxBI',b,a) if False else (struct.unpack_from('<i',b,a)[0],u32(b,a+4),struct.unpack_from('<i',b,a+8)[0],u16(b,a+12),b[a+15],u32(b,a+16))
                aname = sp[an]
                if an < len(rmap) and ans>=0:
                    pass
                pre = ns.get(sp[ans]) if ans>=0 else None
                full = (pre+':' if pre else '')+aname
                if vt==3: val = sp[raw] if raw>=0 else sp[vd]
                elif vt==1: t,n = rname(vd,res); val='@%s/%s'%(t,n)
                elif vt==2: t,n=rname(vd,res); val='?%s/%s'%(t,n)
                elif vt==18: val='true' if vd else 'false'
                elif vt==16: val=str(struct.unpack('<i',struct.pack('<I',vd))[0])
                elif vt==17: val='0x%x'%vd
                elif vt==4: val=str(struct.unpack('<f',struct.pack('<I',vd))[0])
                else: val='(t%d:0x%x)'%(vt,vd)
                attrs.append('%s="%s"'%(full,val))
            out.append('  '*depth+'<'+tag+(' '+' '.join(attrs) if attrs else '')+'>')
            depth+=1
        elif typ==0x0103:
            depth-=1; nm=u32(b,off+20)
            out.append('  '*depth+'</'+sp[nm]+'>')
        off+=size
    return '\n'.join(out)
if __name__=='__main__':
    from arsc import parse_arsc
    res=parse_arsc(sys.argv[1])
    print(decode(sys.argv[2],res))
