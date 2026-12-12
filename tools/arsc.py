import struct, sys, json
def u16(b,o): return struct.unpack_from('<H',b,o)[0]
def u32(b,o): return struct.unpack_from('<I',b,o)[0]
def parse_pool(b, off):
    # returns list of strings
    typ,hs,size = u16(b,off),u16(b,off+2),u32(b,off+4)
    n = u32(b,off+8); flags = u32(b,off+16); sstart = u32(b,off+20)
    utf8 = bool(flags & 0x100)
    offs = [u32(b,off+hs+4*i) for i in range(n)]
    out=[]
    for o in offs:
        p = off+sstart+o
        if utf8:
            l = b[p]; p+=1
            if l & 0x80: l = ((l&0x7f)<<8)|b[p]; p+=1
            bl = b[p]; p+=1
            if bl & 0x80: bl = ((bl&0x7f)<<8)|b[p]; p+=1
            out.append(b[p:p+bl].decode('utf-8','replace'))
        else:
            l = u16(b,p); p+=2
            if l & 0x8000: l = ((l&0x7fff)<<16)|u16(b,p); p+=2
            out.append(b[p:p+l*2].decode('utf-16le','replace'))
    return out
def parse_arsc(path):
    b = open(path,'rb').read()
    gpool = parse_pool(b, 12)
    gsize = u32(b,12+4)
    off = 12+gsize
    res = {}  # id -> dict(type,name,values)
    pkgs=[]
    total = u32(b,4)
    while off < total:
        typ,hs,size = u16(b,off),u16(b,off+2),u32(b,off+4)
        if typ==0x0200:
            pid = u32(b,off+8)
            tpo = u32(b,off+8+4+256); kpo = u32(b,off+8+4+256+8)
            types = parse_pool(b, off+tpo); keys = parse_pool(b, off+kpo)
            pkgs.append((pid,types,keys))
            p = off+hs
            end = off+size
            while p<end:
                ct,ch,cs = u16(b,p),u16(b,p+2),u32(b,p+4)
                if ct==0x0201:
                    tid = b[p+8]; tflags = b[p+9]; cnt = u32(b,p+12); es = u32(b,p+16)
                    ent_start = p+es
                    items=[]
                    if tflags & 1:
                        for i in range(cnt):
                            v = u32(b,p+ch+4*i); items.append((v&0xffff,(v>>16)*4))
                    elif tflags & 2:
                        for i in range(cnt):
                            v = u16(b,p+ch+2*i)
                            if v!=0xFFFF: items.append((i,v*4))
                    else:
                        for i in range(cnt):
                            v = u32(b,p+ch+4*i)
                            if v!=0xFFFFFFFF: items.append((i,v))
                    for i,eo in items:
                        q = ent_start+eo
                        esz,efl = u16(b,q),u16(b,q+2)
                        if efl & 8:
                            kidx = esz; vt = efl>>8; vd = u32(b,q+4)
                            isc = True
                        else:
                            kidx = u32(b,q+4); isc=False
                        rid = (pid<<24)|(tid<<16)|i
                        nm = keys[kidx] if kidx < len(keys) else '?%d'%kidx
                        e = res.setdefault(rid,{'type':types[tid-1],'name':nm,'vals':[]})
                        if isc:
                            e['vals'].append((vt,vd,gpool[vd] if vt==3 else None))
                        elif not (efl & 1):
                            vs,_,vt,vd = struct.unpack_from('<HBBI',b,q+8)
                            e['vals'].append((vt,vd, gpool[vd] if vt==3 else None))
                p += cs
        off += size
    return res
if __name__=='__main__':
    r = parse_arsc(sys.argv[1])
    print(len(r),'entries')
    for k in map(lambda s:int(s,16), sys.argv[2:]):
        print(hex(k), r.get(k))
