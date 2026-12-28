# Before the voice speaks: every number and short form becomes words. The voice misreads digits ("14 दिन", even "112"), and a wrong amount is dangerous.
import re
H="शून्य एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस बीस इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस इकतीस बत्तीस तैंतीस चौंतीस पैंतीस छत्तीस सैंतीस अड़तीस उनतालीस चालीस इकतालीस बयालीस तैंतालीस चौवालीस पैंतालीस छियालीस सैंतालीस अड़तालीस उनचास पचास इक्यावन बावन तिरपन चौवन पचपन छप्पन सत्तावन अट्ठावन उनसठ साठ इकसठ बासठ तिरसठ चौंसठ पैंसठ छियासठ सड़सठ अड़सठ उनहत्तर सत्तर इकहत्तर बहत्तर तिहत्तर चौहत्तर पचहत्तर छिहत्तर सतहत्तर अठहत्तर उन्यासी अस्सी इक्यासी बयासी तिरासी चौरासी पचासी छियासी सत्तासी अट्ठासी नवासी नब्बे इक्यानवे बानवे तिरानवे चौरानवे पचानवे छियानवे सत्तानवे अट्ठानवे निन्यानवे".split()
assert len(H)==100
O="zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split(); T="x x twenty thirty forty fifty sixty seventy eighty ninety".split()
LH=dict(zip("ABCDEFGHIJKLMNOPQRSTUVWXYZ","ए बी सी डी ई एफ़ जी एच आई जे के एल एम एन ओ पी क्यू आर एस टी यू वी डब्ल्यू एक्स वाई ज़ेड".split()))
def hw(n):
    if n<100: return H[n]
    if n<1000 or 1100<=n<2000: return H[n//100]+" सौ"+(" "+H[n%100] if n%100 else "")
    if n<100000: return hw(n//1000)+" हज़ार"+(" "+hw(n%1000) if n%1000 else "")
    return hw(n//100000)+" लाख"+(" "+hw(n%100000) if n%100000 else "")
def ew(n):
    if n<20: return O[n]
    if n<100: return T[n//10]+(" "+O[n%10] if n%10 else "")
    if n<1000: return O[n//100]+" hundred"+(" "+ew(n%100) if n%100 else "")
    return ew(n//1000)+" thousand"+(" "+ew(n%1000) if n%1000 else "")
PHONE=r"\b(1800[- ]?180[- ]?1551|14416|14447|112|108)\b"
def say(t,hi):
    d=(lambda s:" ".join((H if hi else O)[int(c)] for c in s if c.isdigit())); f=hw if hi else ew
    t=t.translate(str.maketrans("०१२३४५६७८९","0123456789")).replace("✕"," ").replace("_"," ").replace("·",", ").replace("/",", ")
    t=re.sub(PHONE,lambda m:" "+d(m[1])+" ",t); t=re.sub(r"(?<=\d),(?=\d{2,3}\b)","",t)
    t=re.sub(r"(\d)\s*[-–]\s*(?=\d)",r"\1 से " if hi else r"\1 to ",t)
    U=[(r"kgs?\b|किग्रा","किलो","kilos"),(r"cm\b|सेमी","सेंटीमीटर","centimetres"),(r"%","प्रतिशत","percent")]
    for a,b,c in U: t=re.sub(r"(?<=\d)\s*(?:"+a+")"," "+(b if hi else c),t)
    t=re.sub(r"\d+(?:\.\d+)?",lambda m:" "+(f(int(m[0].split(".")[0]))+((" दशमलव " if hi else " point ")+d(m[0].split(".")[1]) if "." in m[0] else ""))+" ",t)
    if hi: t=re.sub(r"\b[A-Z]{2,5}\b",lambda m:" ".join(LH[c] for c in m[0]),t)
    else: t=re.sub(r"\b[A-Z]{2,5}\b",lambda m:" ".join(m[0]) if m[0]!="AWD" else m[0],t)
    return re.sub(r"\s+([,.:।?!])",r"\1",re.sub(r"\s+"," ",t)).strip()
def parts(t):   # one sentence at a time, so it starts to speak soon
    o=[]
    for s in re.split(r"(?<=[।?!])\s+|(?<=[^\d\W]\.)\s+|(?<=\d\.)\s+(?=\D)|\n+",t):
        while len(s)>170 and (m:=list(re.finditer(r"[,;:] ",s[:170]))) : k=m[-1].end(); o.append(s[:k]); s=s[k:]
        if re.search(r"\w",s): o.append(s)
    return o
