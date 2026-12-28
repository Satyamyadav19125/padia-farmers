# Hindi -> English letters, the way people type on WhatsApp. Fixed rules, no AI, same result every time.
import re
C=dict(zip("कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह","k kh g gh n ch chh j jh n t th d dh n t th d dh n p ph b bh m y r l v sh sh s h".split()))
V=dict(zip("अआइईउऊऋएऐओऔऑऍ","a aa i ee u oo ri e ai o au o e".split())); M=dict(zip("ािीुूृेैोौॉॅ","aa i ee u oo ri e ai o au o e".split()))
W={k:v for k,v in (x.split("=") for x in "में=mein हैं=hain है=hai यह=yeh वह=woh ये=ye वे=ve नहीं=nahi न=na पर=par और=aur या=ya को=ko का=ka की=ki के=ke से=se तो=to हो=ho हों=hon आप=aap आपका=aapka आपकी=aapki आपके=aapke यूरिया=urea डीएपी=DAP पोटाश=potash ज़िंक=zinc जिंक=zinc किलो=kilo एकड़=ekad बासमती=basmati डालेंगे=dalenge डालना=dalna डालिए=daliye डालते=dalte ब्लास्ट=blast शीथ=sheath ब्लाइट=blight लिए=liye साधारण=saadharan धान=dhan किताब=kitab किताबें=kitabein बराबर=barabar डाला=dala डालें=dalein रोपाई=ropai वाँ=vaan बीमारी=bimari कारण=kaaran हॉपर=hopper ट्रैप=trap फ़ेरोमोन=pheromone पीआर=PR ज़्यादा=zyada ज्यादा=zyada क्या=kya क्यों=kyon कृपया=kripya पहले=pehle रहे=rahe रहा=raha रही=rahi कहाँ=kahan यहाँ=yahan वहाँ=wahan जहाँ=jahan बहुत=bahut बोरी=bori बोरियाँ=boriyan दवा=dawa मिट्टी=mitti पौधे=paudhe पौधा=paudha पत्ता=patta पत्ते=patte पत्तों=patton पत्तियाँ=pattiyan पानी=paani खेत=khet फ़सल=fasal फसल=fasal वाँ=va वें=ve फिर=phir सिर्फ़=sirf कुछ=kuch अभी=abhi वजह=wajah जगह=jagah तरह=tarah अगर=agar विशेषज्ञ=visheshagya गाइड=guide पंजाब=Punjab स्प्रे=spray फ़ोन=phone नंबर=number दिन=din बाद=baad हफ़्ते=hafte सेमी=cm मीटर=meter ग्राम=gram लीटर=litre टन=ton फ़ॉस्फ़ोरस=phosphorus नाइट्रोजन=nitrogen आयरन=iron पाइप=pipe".split())}
Z={"क़":"q","ख़":"kh","ग़":"g","ज़":"z","ड़":"d","ढ़":"dh","फ़":"f","य़":"y"}
def word(w):
    if w in W: return W[w]
    for a,b in(("क़","क़"),("ख़","ख़"),("ग़","ग़"),("ज़","ज़"),("ड़","ड़"),("ढ़","ढ़"),("फ़","फ़")): w=w.replace(b,a)
    u=[]; i=0   # sounds: [letter, vowel or None, nasal]
    while i<len(w):
        c=w[i]; z=w[i:i+2]
        if z in Z or c in Z: u.append([Z.get(z) or Z[c],"a*",""]); i+=1+(z in Z and c not in Z); 
        elif c in C: u.append([C[c],"a*",""]); i+=1
        elif c in V: u.append(["",V[c],""]); i+=1
        elif c in M and u: u[-1][1]=M[c]; i+=1
        elif c=="्" and u: u[-1][1]=""; i+=1
        elif c in "ंँ" and u: u[-1][2]="n"; i+=1
        elif c=="ः": i+=1
        else: u.append([c,"",""]); i+=1
    n=len(u)
    if n>1 and u[-1][1]=="a*" and not u[-1][2]: u[-1][1]=""      # the silent a at the end
    for j in range(n-2,0,-1):                                       # and in the middle: samajhna
        if u[j][1]=="a*" and not u[j][2] and u[j-1][1] and u[j+1][1] and u[j][0]: u[j][1]=""
    o="".join(a+b.replace("a*","a")+c for a,b,c in u)
    o=re.sub(r"n(?=[pbm])","m",o); o=re.sub(r"aa(n?)$",r"a\1",o); o=re.sub(r"ee(n?)$",r"i\1",o); o=re.sub(r"oo(n?)$",r"u\1" if len(o)>5 else r"oo\1",o)
    o=re.sub(r"(?<=[^aeiou])en$","ein",re.sub(r"(?<=[^a])ie$","iye",re.sub(r"aa?ie$","aiye",re.sub(r"aa?en","aayen",re.sub(r"aa?e$","aaye",o)))))
    return re.sub(r"aa(?=.*aa)","a",o).replace("chchh","chh")
def letters(t):
    t=re.sub(r"[\u0900-\u0963\u0970-\u097F]+",lambda m:word(m[0]),t.translate(str.maketrans("०१२३४५६७८९","0123456789"))).replace("।",".")
    return re.sub(r"(^|[.?!:]\s+|\n\s*)([a-z])",lambda m:m[1]+m[2].upper(),t)
if __name__=="__main__":
    import json; c=json.load(open("roman cache.json",encoding="utf-8")); import random; random.seed(4)
    for a in random.sample(list(c),28): print(letters(a),"   <<",c[a])
