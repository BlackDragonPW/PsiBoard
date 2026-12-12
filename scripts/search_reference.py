import json,re
IDX=json.load(open('/mnt/user-data/outputs/psiboard_search.json'))
NEGW={'not','no','doesnt','dont','isnt','arent','non','without','cannot','cant','neither','nor'}
def toks(s): return re.findall(r"[a-z0-9\\]+",s.lower().replace("'",""))
def ed1(a,b):
    if abs(len(a)-len(b))>1: return False
    i=j=d=0
    while i<len(a) and j<len(b):
        if a[i]==b[j]: i+=1;j+=1;continue
        d+=1
        if d>1:return False
        if len(a)>len(b):i+=1
        elif len(a)<len(b):j+=1
        else:i+=1;j+=1
    return d+(len(a)-i)+(len(b)-j)<=1
def search(q,limit=8):
    q=q.strip()
    if not q:return []
    if q in IDX:return [q]
    m=re.fullmatch(r'(?i)u\+([0-9a-f]+)',q)
    if m:return [chr(int(m[1],16))]
    ql=q.lower()
    if ql.startswith('\\'):
        r=[(0 if ql==l else 1,len(l),c) for c,v in IDX.items() for l in v['l'] if l.startswith(ql)]
        return [c for *_,c in sorted(r)][:limit]
    t=toks(ql);neg=any(w in NEGW for w in t)
    core=[w for w in t if w not in NEGW] or t
    phrase=' '.join(core);full=' '.join(t)
    res=[]
    for c,v in IDX.items():
        best=0
        for a in v['a']:
            if a==full: best=max(best,100)
            elif a==phrase: best=max(best,90)
            elif a.startswith(phrase): best=max(best,70)
            else:
                at=a.split()
                if all(any(x==w or x.startswith(w) for x in at) for w in core): best=max(best,55)
                elif all(any(x.startswith(w) or (len(w)>3 and ed1(x,w)) for x in at) for w in core): best=max(best,30)
        if not best or best<45:
            allt={x for a in v['a'] for x in a.split()}
            if all(any(x.startswith(w) for x in allt) for w in core): best=max(best,45+5*sum(w in allt for w in core))
        for l in v['l']:
            if l.lower()=='\\'+phrase: best=max(best,85)
        if not best:continue
        if neg: best+= 40 if v['neg'] else -60
        else: best-= 25 if v['neg'] else 0
        if best>0: res.append((-best,len(v['a'][0]) if v['a'] else 0,c))
    return [c for *_,c in sorted(res)][:limit]
if __name__=='__main__':
    for q in ["belongs to","not belongs to","does not belong to","is not in","element of","subset","not a subset","doesnt divide","for all","there does not exist","if and only if","\\nmi","\\in","real numbers","blackboard R","fraktur g","approx","isomorphic","square root","not equal","therefore","pyhtagoras","itegral","greek alpha","u+221e","empty set","tensor"]:
        print(f"{q:24}",' '.join(search(q)))
