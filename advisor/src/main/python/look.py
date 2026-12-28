# How an answer looks: a card in English and in Hindi, built from the same numbers as the text. No AI writes a card.
# card = tag, title, big(v,sub,kg|lo,hi), steps[(when,what,state)], leaf[(colour,name,amount)], cmp[(label,value,kg,tone)], prog(day,n,label), secs[(head,tone,[points])], pts[..], ask
import re,json,os,threading
HERE=os.path.dirname(os.path.abspath(__file__))
TAG=(("Punjab Agri",("Punjab book","पंजाब की किताब")),("Tamil Nadu",("Tamil Nadu book","तमिलनाडु की किताब")),("Rice Doctor",("Rice problem guide","धान रोग गाइड")),("IRRI",("International guide","अंतरराष्ट्रीय गाइड")),("International",("International guide","अंतरराष्ट्रीय गाइड")))
def tag(src): return next((v for k,v in TAG if src.startswith(k)),None)
def cut(t): return [x.strip() for x in re.split(r"(?<=[।?!])\s+|(?<=[^\d\W]\.)\s+(?=[A-Z\"])|(?<=[\d%)]\.)\s+(?=[A-Z])",t) if x.strip()]
def auto(en,hi,src="",tone=None):   # any other answer: the first sentence big, the rest as points
    a,b=cut(en),cut(hi)
    if len(a)<2 and len(b)<2: return None
    t=tag(src) or ("","")
    def one(s,i):
        q=s.pop() if len(s)>1 and s[-1].endswith("?") else None; c=dict(tag=t[i],title=s[0],pts=s[1:])
        k=[x.split(": ",1) for x in c["pts"] if 0<x.find(": ")<48]
        if len(k)>=3: c["rows"]=[[m,v[:1].upper()+v[1:].rstrip(".।")] for m,v in k]; c["pts"]=[x for x in c["pts"] if not 0<x.find(": ")<48]   # "Nursery: 20 May ..." becomes a table row
        if q: c["ask"]=q
        if tone: c["tone"]=tone
        return c
    return dict(en=one(a,0),hi=one(b,1))
r5=lambda x:int(x/5+.5)*5
n2=lambda x:f"{round(x,2):g}"
# ---- international urea: IRRI nutrient guide 2007, tables 6-7, p.26-30. Extra grain 2 to 3 t/ha, transplanted rice.
U=lambda n,ac:n/.46/2.471*ac
def intl(ac):
    f=lambda a,b:(r5(U(a,ac)),r5(U(b,ac))) if ac>=1 else (round(U(a,ac)),round(U(b,ac)))
    return dict(tot=f(90,110),low=f(50,50)[0],high=f(135,135)[0],early=f(20,30),yellow=f(45,60),mid=f(35,45),green=f(0,25))
ISRC="International guide: IRRI nutrient guide 2007, p.26-30"
def rng(p,h): return (f"{p[0]} से {p[1]} किलो" if h else f"{p[0]} to {p[1]} kg") if p[0] else (f"{p[1]} किलो तक, या कुछ नहीं" if h else f"up to {p[1]} kg, or none")
def bagr(p,h):
    a,b=(round(x/45*2)/2 for x in p)
    if b<1: return ""
    x=f"{a:g}" if a==b else (f"{a:g} से {b:g}" if h else f"{a:g} to {b:g}")
    return f"लगभग {x} बोरी (45 किलो की)" if h else f"about {x} bags of 45 kg"
def intl_card(ac,ask,given):   # ask = the question that would make it exact
    d=intl(ac or 1); A=n2(ac or 1)
    def c(h):
        T=lambda e,i:i if h else e
        return dict(tag=T("International guide","अंतरराष्ट्रीय गाइड"),
          big=dict(v=rng(d["tot"],h),sub=T(f"urea for {A} acre, whole season",f"यूरिया, {A} एकड़, पूरी फ़सल"),lo=d["tot"][0],hi=d["tot"][1],bags=bagr(d["tot"],h)),
          note=T("Do not put it all at once.","एक साथ न डालें।"),
          rows=[[T("First 14 days","पहले 14 दिन"),rng(d["early"],h)],[T("Then 2 times: when new shoots come, and when the ear starts forming","फिर 2 बार: कल्ले फूटते समय, और बाली बनते समय")],[T("If leaves are yellowish","पत्ता पीला हो"),rng(d["yellow"],h)],[T("If leaves are green","पत्ता हरा हो"),rng(d["mid"],h)],[T("If leaves are dark green","पत्ता गहरा हरा हो"),rng(d["green"],h)]],
          more=[T("Do not put urea just before heavy rain.","तेज़ बारिश से ठीक पहले यूरिया न डालें।"),T("This amount is for most land.","यह मात्रा ज़्यादातर ज़मीन के लिए है।")],**({"ask":ask[1 if h else 0]} if ask else {}))
    e,y,m=d["early"],d["yellow"],d["mid"]
    en=f"For {A} acre, the international guide gives {rng(d['tot'],0)} of urea for the whole season on most land. Do not put it all at once. Put {rng(e,0)} in the first 14 days. Then 2 times, when new shoots come and when the ear starts forming, look at the leaf colour. Yellowish leaves: {rng(y,0)}. Green: {rng(m,0)}. Dark green: {rng(d['green'],0)}. Do not put urea just before heavy rain."
    hi=f"{A} एकड़ के लिए अंतरराष्ट्रीय गाइड के हिसाब से ज़्यादातर ज़मीन पर पूरी फ़सल में {rng(d['tot'],1)} यूरिया लगता है। एक साथ न डालें। पहले 14 दिन में {rng(e,1)} डालें। फिर 2 बार, कल्ले फूटते समय और बाली बनते समय, पत्ते का रंग देखिए। पत्ता पीला हो तो {rng(y,1)}। हरा हो तो {rng(m,1)}। गहरा हरा हो तो {rng(d['green'],1)}। तेज़ बारिश से ठीक पहले यूरिया न डालें।"
    if ask: en+=" "+ask[0]; hi+=" "+ask[1]
    return en,hi,dict(en=c(0),hi=c(1))
# ---- local urea (Punjab, Tamil Nadu): total, then the parts
def parts_card(src,kg,ac,tot,rows,title=None,pts=None,ask=None):   # rows=[((when en,hi),kg,state,(note en,hi))]
    def c(h):
        x=dict(tag=(tag(src) or ("",""))[h],big=dict(v=f"{tot*ac:g} {'किलो' if h else 'kg'}" if tot*ac%1 in(0,.5) else f"{round(tot*ac)} {'किलो' if h else 'kg'}",sub=(f"यूरिया, {n2(ac)} एकड़, पूरी फ़सल" if h else f"urea for {n2(ac)} acre, whole season"),lo=tot*ac,hi=tot*ac,bags=(f"{n2(round(tot*ac/45*2)/2)} बोरी (45 किलो की)" if h else f"{n2(round(tot*ac/45*2)/2)} bags of 45 kg") if tot*ac>=45 else ""),
          steps=[[w[h],kg(k,h)+((" · "+n[h]) if n else ""),s] for w,k,s,n in rows],pts=[p[h] for p in pts or []])
        if title: x["title"]=title[h]
        if ask: x["ask"]=ask[h]
        return x
    return dict(en=c(0),hi=c(1))
# ---- the same card for a farmer who writes Hindi in English letters: fixed letter rules, no AI.
HI=re.compile(r"[\u0900-\u097F]")
def strings(o,out):
    if isinstance(o,str):
        if HI.search(o) and o not in out: out.append(o)
    elif isinstance(o,dict): [strings(v,out) for v in o.values()]
    elif isinstance(o,(list,tuple)): [strings(v,out) for v in o]
    return out
def swap(o,m): return m.get(o,o) if isinstance(o,str) else {k:swap(v,m) for k,v in o.items()} if isinstance(o,dict) else [swap(v,m) for v in o] if isinstance(o,(list,tuple)) else o
def roman(o):
    from letters import letters
    return swap(o,{s:letters(s) for s in strings(o,[])})
