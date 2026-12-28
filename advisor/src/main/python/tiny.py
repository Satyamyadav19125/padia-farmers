# Our own phone model. Any script -> same simple sounds -> pieces of words -> topic. Learns from phrases.jsonl (written by teach.py) and cards.py.
# Train: python -X utf8 tiny.py     Use: tiny.rank(text)
import re,json,os,zlib,math
HERE=os.path.dirname(os.path.abspath(__file__)); D=1<<15
CO=dict(zip("कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह","k kh g gh n ch chh j jh n t th d dh n t th d dh n p f b bh m y r l v sh sh s h".split()))
VO=dict(zip("अआइईउऊऋएऐओऔ","a a i i u u ri e ai o au".split())); MA=dict(zip("ािीुूृेैोौ","a i i u u ri e ai o au".split()))
def roman(t):
    t=t.replace("़","").replace("ँ","ं"); o=[]; n=len(t)
    for i,c in enumerate(t):
        x=t[i+1] if i+1<n else " "
        if c in CO: o.append(CO[c]+("" if x in MA or x=="्" or not("\u0900"<=x<="\u097f") else "a"))
        elif c in VO: o.append(VO[c])
        elif c in MA: o.append(MA[c])
        elif c=="ं": o.append("n")
        elif c=="्": pass
        else: o.append(c)
    return "".join(o)
def sound(t):
    t=roman(t.lower()); t=re.sub(r"\d+"," 0 ",t)
    for a,b in(("aa","a"),("ee","i"),("ii","i"),("oo","u"),("uu","u"),("ph","f"),("sh","s"),("w","v"),("z","j"),("q","k"),("ck","k"),("x","ks"),("chh","ch"),("y","i"),("ay","ai"),("ey","e")): t=t.replace(a,b)
    t=re.sub(r"(.)\1+",r"\1",re.sub(r"[^a-z0 ]"," ",t)); t=" ".join(re.sub(r"(?<=\w\w)a$","",w) for w in t.split())
    for a,b in(("hain","he"),("hai","he")): t=re.sub(rf"\b{a}\b",b,t)
    return t
def feats(t):
    s=sound(t); w=s.split(); f=["w "+x for x in w]+["b "+a+" "+b for a,b in zip(w,w[1:])]
    for x in w:
        y=f"<{x}>"; f+=[y[i:i+n] for n in(3,4) for i in range(len(y)-n+1)]
    v={}
    for x in f: i=zlib.crc32(x.encode())%D; v[i]=v.get(i,0)+1
    n=math.sqrt(sum(v.values())) or 1; return {i:math.sqrt(x)/n for i,x in v.items()}
