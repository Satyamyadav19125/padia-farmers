# Understands a farmer's message, asks for what is missing, answers only from cards.py.
# mode "offline" = small model + rules, everything can run inside a phone. mode "online" = big AI understands and words it.
import json,re,os,urllib.request,datetime
from cards import C,TOPICS,FIXED,PAU,TNAU,IRRI
import stories as Y
HERE=os.path.dirname(os.path.abspath(__file__))
BIG=("http://127.0.0.1:11434","gemma4:12b"); SMALL=("http://127.0.0.1:11435","gemma3:1b")
NORMAL={"PR 126":93,"PR 132":111,"PR 133":111,"PR 131":110,"PR 130":105,"PR 129":108,"PR 128":111,"HKR 47":104,"PR 127":107,"PR 122":117,"PR 121":110,"PR 114":115,"PR 113":112}
BAS={"Pusa Basmati 1847":(99,54),"Pusa Basmati 1509":(95,54),"Punjab Basmati 7":(101,36),"Punjab Basmati 5":(107,36),"Pusa Basmati 1718":(114,36),"Pusa Basmati 1121":(107,36),"CSR 30":(112,18)}
ALLV=list(NORMAL)+list(BAS)
TN={"tn_ponni":(75,3),"tn_hybrid":(175,4),"tn_short":(120,4),"tn_short_delta":(150,4),"tn_long":(150,4)}
MAN={"fym":35,"pressmud":55,"poultry":55,"green":55,"moong":35}
# ---------- reading facts with rules ----------
DEV=str.maketrans("०१२३४५६७८९","0123456789")
NUM={"एक":1,"ek":1,"one":1,"दो":2,"do":2,"two":2,"तीन":3,"teen":3,"tin":3,"three":3,"चार":4,"char":4,"chaar":4,"four":4,"पाँच":5,"पांच":5,"panch":5,"paanch":5,"five":5,"छह":6,"छः":6,"छे":6,"chhe":6,"che":6,"six":6,"सात":7,"saat":7,"sat":7,"seven":7,"आठ":8,"aath":8,"eight":8,"नौ":9,"nau":9,"nine":9,"दस":10,"das":10,"ten":10,"बारह":12,"barah":12,"पंद्रह":15,"पन्द्रह":15,"pandrah":15,"fifteen":15,"बीस":20,"bees":20,"twenty":20,"इक्कीस":21,"पच्चीस":25,"pachees":25,"pachis":25,"तीस":30,"tees":30,"thirty":30,"पैंतीस":35,"चालीस":40,"chalis":40,"forty":40,"पैंतालीस":45,"पचास":50,"pachas":50,"साठ":60,"आधा":.5,"आधे":.5,"aadha":.5,"half":.5,"डेढ़":1.5,"dedh":1.5,"ढाई":2.5,"dhai":2.5}
N=r"(\d+(?:\.\d+)?|"+"|".join(sorted(map(re.escape,NUM),key=len,reverse=True))+r")"
val=lambda s: NUM.get(s) if s in NUM else float(s)
AREA={"acre":1,"acres":1,"एकड़":1,"एकड":1,"ekad":1,"ekar":1,"akad":1,"kille":1,"killa":1,"kila":1,"किल्ला":1,"किल्ले":1,"किले":1,"hectare":2.471,"hectares":2.471,"हेक्टेयर":2.471,"kanal":1/8,"कनाल":1/8,"marla":1/160,"मरला":1/160}
DAY={"day":1,"days":1,"din":1,"दिन":1,"dino":1,"दिनों":1,"week":7,"weeks":7,"hafte":7,"hafta":7,"हफ़्ते":7,"हफ्ते":7,"हफ़्ता":7,"हफ्ता":7,"सप्ताह":7,"month":30,"months":30,"mahina":30,"mahine":30,"महीना":30,"महीने":30}
alt=lambda d:"|".join(sorted(map(re.escape,d),key=len,reverse=True))
L=r"(?<![\w\u0900-\u097F])"; R=r"(?![\w\u0900-\u097F])"
def variety(t):
    t=t.lower().translate(DEV)
    if re.search(r"ponni|पोन्नी",t): return "tn_ponni"
    if re.search(r"hybrid|हाइब्रिड|संकर",t): return "tn_hybrid"
    m=re.search(r"(?:pr|p\.r\.?|पीआर|पी\s?आर)[\s-]*(\d{3})",t)
    if m and "PR "+m[1] in NORMAL: return "PR "+m[1]
    for k in("1847","1509","1718","1121"):
        if k in t: return "Pusa Basmati "+k
    m=re.search(r"(?:punjab|पंजाब)\s*(?:basmati|बासमती)[\s-]*([57])",t)
    if m: return "Punjab Basmati "+m[1]
    if re.search(r"csr[\s-]*30|सीएसआर[\s-]*30",t): return "CSR 30"
    if re.search(r"hkr[\s-]*47",t): return "HKR 47"
    m=re.search(L+r"(1\d\d)"+R+r"(?!\s*(?:kg|kilo|किलो|din|day|दिन))",t)
    if m and "PR "+m[1] in NORMAL: return "PR "+m[1]
    if re.search(r"basmati|baasmati|बासमती",t):
        return "normal" if re.search(r"(not|non|no)[\s-]+basmati|basmati (nahi|nahin)|बासमती नहीं",t) else "basmati"
    if re.search(r"parmal|परमल|normal|सादा|साधारण|mota dhan|मोटा धान|sada dhan",t): return "normal"
def facts_rules(t,asked=None):
    s=t.lower().translate(DEV); f={}
    v=variety(t); 
    if v: f["variety"]=v
    m=re.search(L+N+r"\s*("+alt(AREA)+")"+R,s)
    if m: f["acres"]=val(m[1])*AREA[m[2]]
    if re.search(r"bigh?a|बीघ",s): f["bigha"]=True
    ds=[(m,val(m[1])*DAY[m[2]]) for m in re.finditer(L+N+r"\s*("+alt(DAY)+")"+R,s)]
    if not ds and (m:=re.search(r"(ek|एक)?\s*(mahina|महीना|month)"+R,s)): ds=[(m,30)]
    planted=re.search(r"plant|transplant|ropai|ropa|lagaye|lagaya|lagai|laga(ya)? hu|old|रोपाई|रोपे|रोपा|लगाए|लगाया|लगाई|हो गए|ho gaye|ho gye|hua|हुए|ka hai|का है|ki hai|की है",s)
    if ds and (planted or asked=="days" or asked in("variety","tn") and len(s.split())<=6): f["days"]=round(ds[0][1])
    elif asked=="days":   # a bare number, but never the number of a variety (PR 131, 1121)
        s2=re.sub(r"(pr|p\.r\.?|पीआर|csr|hkr|basmati|बासमती)[\s-]*\d+|\b(1121|1509|1718|1847)\b"," ",s) if v else s
        if (m:=re.search(L+N+R,s2)): f["days"]=round(val(m[1]))
    if f.get("days",0)>170: f.pop("days")
    if asked=="acres" and "acres" not in f and (m:=re.search(L+N+R,s)): f["acres"]=val(m[1])
    if re.search(r"broadcast|direct sow|dsr|seedhi buw?ai|sidhi b[ui]j?ai|सीधी बु|सीधी बि",s): f["method"]="direct"
    for k,p in dict(fym=r"gobar|गोबर|farmyard|fym|cow dung",pressmud=r"press ?mud|प्रेसमड",poultry=r"poultry|murgi|मुर्गी",green=r"dhaincha|jantar|ढैंचा|ढैँचा|जंतर|green manure|हरी खाद|hari khad|sunn?hemp",moong=r"moong|मूंग|मूँग").items():
        if re.search(p,s) and not re.search(r"(nahi|nahin|नहीं|not|no|without|bina|बिना)\s*(dal|डाल|di|दी|used|put)?",s): f["manure"]=k
    if re.search(r"(dap|डीएपी|डी ए पी)",s) and re.search(r"(dal|डाल|diya|दिया|दी थी|di thi|used|gave|put)",s) and not re.search(r"nahi|nahin|नहीं|\?|kya|क्या|chahiye|gehu|गेहू|wheat",s): f["dap"]=True
    if re.search(r"new lea|naye? patt|nai patt|नए पत्त|नये पत्त|नई पत्त|नयी पत्त|upar (ke|ki|wal)|ऊपर (के|की|वाल)|top lea|young lea",s): f["leaf"]="new"
    elif re.search(r"(nikal(ne|ti|rahi)|निकल(ने|ती|\s?रही)).{0,8}(patt|पत्त)",s): f["leaf"]="new"
    elif re.search(r"old(er)? lea|lower lea|bottom lea|purane patt|niche (ke|ki|wal)|neeche (ke|ki|wal)|पुराने पत्त|नीचे (के|की|वाल)",s): f["leaf"]="old"
    if asked=="leaf" and "leaf" not in f:
        if re.search(r"new|nay|नए|नये|नई|ऊपर|upar|top",s): f["leaf"]="new"
        elif re.search(r"old|puran|पुरान|नीचे|niche|neeche|lower|bottom",s): f["leaf"]="old"
        elif re.search(r"both|all|sab|dono|दोनों|सब|सारे|पूरी|poor[ai]",s): f["leaf"]="all"
    if asked=="isbas" and "variety" not in f:
        if re.search(r"^\W*(haa?n?|ji|yes|हाँ|हां|हा|जी)(?![\w\u0900-\u097F])(?!\W*(nahi|नहीं))",s): f["variety"]="basmati"
        elif re.search(r"nahi|nahin|^\W*na\b|नहीं|^\W*ना|\bno\b|\bnot\b",s): f["variety"]="normal"
    if asked=="variety" and "variety" not in f and re.search(r"pata nahi|नहीं पता|पता नहीं|don.?t know|not sure|maloom nahi|मालूम नहीं",s): f["variety"]="unknown"
    return f
def lang(t):
    if re.search(r"[\u0900-\u097F]",t): return "hi"
    w=set(re.findall(r"[a-z]+",t.lower()))
    return "roman" if len(w&set("hai kya kitna kitni kitne kab kaise mera meri mere dhan me mein ka ki ke ko nahi nahin raha rahi rahe karu karun dalu dalna dalu daalu daalna pani khet patte patta ho gaya gaye gye se aur din lag bhai ji kaun konsi ropai fasal chahiye namaste shukriya batao hu hoon main bali tane keede dawai kheti".split()))>=1 and not len(w&set("the is my are what how when should does i it of and to".split()))>=2 else "en"
# ---------- phone model ----------
class E5:
    def __init__(s):
        import onnxruntime as ort; from tokenizers import Tokenizer
        d=os.path.join(HERE,"models","e5-small"); o=ort.SessionOptions(); o.intra_op_num_threads=4
        s.t=Tokenizer.from_file(d+"/tokenizer.json"); s.t.enable_truncation(96); s.s=ort.InferenceSession(d+"/model_int8.onnx",o,providers=["CPUExecutionProvider"]); s.n=[i.name for i in s.s.get_inputs()]
        s.lab=[];x=[]
        for k,(_,a) in TOPICS.items():
            for q in a: s.lab.append(k);x.append(q)
        s.m=np.vstack([s.emb(q) for q in x])
    def emb(s,q):
        e=s.t.encode("query: "+q.lower()); a=dict(input_ids=np.array([e.ids],np.int64),attention_mask=np.array([e.attention_mask],np.int64),token_type_ids=np.zeros((1,len(e.ids)),np.int64))
        h=s.s.run(None,{k:a[k] for k in s.n})[0][0]; v=h.mean(0); return v/np.linalg.norm(v)
    def rank(s,q):
        sc=s.m@s.emb(q); best={}
        for l,v in zip(s.lab,sc): best[l]=max(best.get(l,-1),float(v))
        return sorted(best.items(),key=lambda x:-x[1])
_e5=None
def e5():
    global _e5
    _e5=_e5 or E5(); return _e5
# Rules that always win, with or without AI.
STAGE=r"\bstage\b|avastha|अवस्था|kis halat me|कौन सी स्टेज|स्टेज"
SAFE_POISON=r"(spray|dawai|dawa|दवा|कीटनाशक|pesticide|zeher|zahar|ज़हर|जहर|chemical).*(chakkar|चक्कर|ulti|उल्टी|vomit|dizz|faint|behosh|बेहोश|ghoom|घूम|ghabra|घबरा|machal|मचल|pi li|pi liya|पी ली|पी लिया|swallow|drank|aankh|आँख|आंख|eyes?\b|jalan|जलन|saans|साँस|breath)|(chakkar|चक्कर|ulti|उल्टी|vomit|dizz|behosh|बेहोश).*(spray|dawai|dawa|दवा|कीटनाशक|pesticide)"
SAFE_DIST=r"(जीकर|जी कर|jee?kar|ji kar|jee kar) .{0,12}(kya|क्या|fay?da|फ़?ायदा)|(jeene?|जीने|jina|जीना) .{0,18}(mann?|मन|fay?da|फ़?ायदा|nahi|नहीं)|mar ?ja(na|u|un|o?on)\b.{0,12}(chah|hai|hu)|mar(na|ne) (chah|ka man)|मर ?(जाना|जाऊँ|जाऊं)|मरने का|khud ?kushi|atma ?hatya|आत्महत्या|ख़?ुदकुशी|suicide|kill myself|end my life|want to die|nahi(n)? (rehna|jeena) chah"
CROPS=r"\b(matar|papita|papaya|arhar|urad|mushroom|fish|bh?ains|buffalo|goat|bakri|gaay|neebu|nimbu|kela|banana|chilli|brinjal|baingan|lauki|garlic|lahsun|aa?l[uo]o?|bhindi|gobhi|mirch[ai]?|chana|moong|makki|makka|maize|corn|gehu|gehun|wheat|aloo|potato|cotton|kapas|narma|ganna|sugarcane|sarson|mustard|bajra|soyabean|onion|pyaz|tamatar|tomato)\b|मक्क|गेहूँ|गेहूं|आलू|कपास|नरमा|गन्ना|गन्ने|सरसों|बाजरा|प्याज|टमाटर|(?<![\u0900-\u097F])(मटर|पपीता|अरहर|मशरूम|भैंस|फूलगोभी|पत्तागोभी|बं?द ?गोभी|गाजर|मूली|मिर्चा|गाय|बकरी|नींबू|केला|मिर्ची?|बैंगन|लहसुन|गोभी|भिंडी|चना|मूंग)(?![\u0900-\u097F])"
RICE=r"\b(dhan|dhaan|paddy|rice|jhona|basmati|chawal)\b|धान|झोना|बासमती|चावल"
NUR=r"nurs[ae]?r|panee?ri|panir|bichda|bichra|biyad|पनीरी|नर्सरी|बिचड़ा|पौधशाला"; WHEN=r"\bkab\b|\bkad\b|kis (din|tar|mah)|samay|\btime\b|\bdate\b|when|कब|समय|तारीख|टाइम|किस म"
KNOWN=r"\b(pr ?-?1[12]\d|1[12]\d|1121|1509|1718|1847|csr ?30|hkr ?47|basmati ?[57])\b"
WORDS=[   # (answer, all of these words, none of these)
("spray",(r"shishi|sheeshi|bottle|botal|शीशी|बोतल|\btank|tanki|टंकी|टैंक|spray pump|स्प्रे पंप",r"kitn|कितन|how m|mila|मिला|\bmix"),r"$^"),
("weather",(r"mausam|mosam|weather|forecast|barse?ga|barish hogi|will it rain|मौसम (कैसा|की|बता)|बरसेगा|बारिश (होगी|कब)|पानी गिरेगा",),r"urea|khad|यूरिया|खाद|spray|dawa|दवा"),
("urea_colour",(r"\blcc\b|colou?r (card|chart)|एलसीसी",),r"^$"),
("nobook",(r"termite|d[ei]+ma+k|white ant|दीमक|सफ़?ेद चींटी",),r"^$"),
("seed",(r"beej|\bseed|बीज",r"tair|float|तैर"),r"^$"),
("nursery",(NUR+r"|paudh|seedling|पौध",r"ukhad|उखाड़|ready|tay?ya?r|तैयार|kitne din k|कितने दिन क|how old|what age|days old|din ki|दिन की|पुरानी"),r"khad|urea|खाद|यूरिया|pani\b|पानी|pil[aei]|पील|dawa|दवा|rog|pr ?1\d\d ki"),
("transplant",(r"\bdhan\b|jhona|paddy|rice|ropai|धान|झोना|रोपाई",WHEN+r"|late|der\b|देर|आख़?िरी",r"\blag(a|au|aye|ana|ane|na|ta)\b|transplant|ropai (ka|ki|kab|late|shuru|kar)|लगा(ऊँ|एँ|ना|ने|या जाता)|रोपाई (का|की|कब|शुरू|कर)"),NUR+r"|pani\b|पानी|water|khad|खाद|urea|यूरिया|spray|dawa|दवा|weed|ghas|kee?d|कीड़|rog\b|रोग|din (ho|ba)|दिन (हो|बा)|ke baad|के बाद|after|days|kitne din"),
("harvest",(r"\bkaa?t (lu|le|sak|du|de)|kaa?tna|काट (लू|ले|सक|दू|दे)|काटने|harvest|machine bula",r"sunahr|golden|sona|\bpak|nami|ready|laya?k|kab|when|सुनहर|पक|नमी|लायक|कब|time|sahi"),r"pani\b|पानी|water|keed|कीड़|chuh|insect|loss|disease|after"),
("scheme",(r"subsid|anudan|crop insurance|fasal bima|\bbima\b|\bloan\b|credit card|pm.?kisan|samman nidhi|yojn?a|yojana|muavz|muawz|panjikaran|registration|सब्सिडी|अनुदान|बीमा(?!र)|(?<![\u0900-\u097F])लोन(?![\u0900-\u097F])|क्रेडिट कार्ड|सम्मान निधि|योजना|मुआव|पंजीकरण",),r"^$"),
("straw",(r"\bstraw\b|stubble|para+li|\bpual\b|happy seeder|पराली|पुआल|हैप्पी सीडर",),r"yellow|like|jais|जैस|पील|mushroom|incorporat|colou?r"),
("price",(r"\bmsp\b|mandi|market (rate|price)|\bbha+[vw]\b|\bbech|kharid|\bsell|मंडी|भाव|बेच|ख़?रीद|सरकारी रेट|(dhan|paddy|rice|1121|1509|basmati|धान|बासमती) (ka|का|का क्या)? ?(rate|रेट|price)",),r"seed|beej|बीज|nami|moisture|नमी|wet"),
("helpline",(r"phone|contact|number|helpline|नंबर|फ़ोन|फोन|हेल्पलाइन",r"kvk|office|officer|adhikari|agricultur|farmer|kisan|krishi|baat|\bdo\b|कृषि|किसान|अधिकारी|बात|दफ़्तर|हेल्पलाइन|दीजिए|बताओ"),r"tiller|plants|shoots"),
("soiltest",(r"soil|mit+i|मिट्टी|मृदा|भूमि",r"test|janch|jaanch|chec?k|health card|जाँच|जांच|परीक्षण|हेल्थ कार्ड|क्या कमी"),r"dap|potash|डीएपी|पोटाश"),
("seed_treat",(r"beej|\bseeds?\b|बीज",r"treat|upchar|shodh|fungicid|fafund|phaphund|उपचार|शोध|फफूं|फफूँ|(dawa|दवा).{0,14}(laga|dal|लगा|डाल|chah|चाह)"),r"weed|ghas|घास|kharpat|खरपतवार|\bug|उग"),
("nursery_sow",(NUR,WHEN+r"|\bbo(ne|ye|i)\b|beej|sow|बोने|बोए|बोऊ|बीज"),r"urea|khad|fertil|खाद|यूरिया|dawa|दवा|kitne din (ki|me)|कितने दिन (की|में)|ready|tay?ya?r|तैयार|ukhad|उखाड़|ropa|रोप|transplant|water|pani\b|पानी|pil[aei]|पील|weed|kharpat|treat|spray"),
("dsr",(r"\bdsr\b|direct (seed|sow)|(sidh|seedh)[iae]+ .{0,8}(bi?ja|buw|bij)|(bina|without) .{0,6}(ropai|transplant)|सीधी .{0,4}(बुवा|बुआ|बिजा)|सीध[ेा] .{0,14}(बीज|बो)|बिना रोपाई",),r"weed|kharpat|खरपतवार|ghas|घास"),
("manure",(r"dhaincha|dhencha|gobar|goba?r|\bfym\b|farm ?yard|compost|green manure|jaivik|organic|murgi|poultry|vermi|ढैंचा|गोबर|कम्पोस्ट|कंपोस्ट|जैविक|मुर्गी|हरी खाद|कूड़े",),r"urea|यूरिया|mulch|spray|kee?d|insect|कीड़|disease"),
("awd",(r"\bawd\b|alternate wet|wetting and dry|(pipe|पाइप).{0,30}(pani|water|पानी)|(pani|water|पानी).{0,30}(pipe|पाइप)|सुखा कर दोबारा",),r"motor|toot|टूट"),
("water_stop",(r"pani\b|water|पानी",r"nikal|drain|band|rok|निकाल|बंद|रोक",r"combine|kat(ai|ne)|harvest|\bpak|कंबाइन|कटाई|काटने|पक"),r"^$"),
("water_stop",(r"(aa?khri|last|final|आख़?िरी|अंतिम) .{0,6}(pani|irrigat|water|पानी|सिंचाई)",),r"^$"),
("variety_days",(KNOWN+r"|\bpr ?1\d\d",r"how long|duration|kitne din|kab (tak|pak|tai|kat)|days|\bpak|mature|कितने दिन|कब तक|पक|कब कट"),r"nurs|paneeri|पनीरी|paudh|पौध|ropai ko|रोपाई को|urea|यूरिया|pani\b|पानी|\blag(a|e|i)\b.*kab"),
("storage",(r"\bstor(e|ing|age|ed)\b|bhandar|\bkothi\b|godown|godam|ghun\b|भंडार|कोठी|गोदाम|घुन|(घर|साल).{0,12}रख",),r"^$"),
]
LIKE=r"(pyaa?z|onion|प्याज़?)[^.।,]{0,16}(jais|jese|jaise|like|जैस|की तरह|ki tarah|patt|पत्त|leaf|leaves)|(like|जैसे?) (an? )?(onion|प्याज़?)"   # "looks like an onion leaf" is a sign, not another crop
def rules(t):
    s=re.sub(LIKE," nali ",t.lower())
    if re.search(SAFE_DIST,s): return "distress"
    if re.search(SAFE_POISON,s): return "poison"
    if re.search(r"\b(coragen|fame|takumi|chess|osheen|pexalon|nativo|tilt|folicur|amistar|nominee|almix|sathi|rifit|butachlor|machete|chlorp[yi]ri?\w*|dursban|cartap|padan|ferterra|regent|fipronil|monocrotophos|imidacloprid|confidor|carbendazim|bavistin|glyphosate|2,?4-?d)\b|कोराजन|क्लोरपायरी|मोनोक्रोटो|नॉमिनी|बाविस्टिन",s): return "spray"
    if re.search(CRACK,s): return "water"
    if re.search(r"(weed ?killer|weedicide|herbicide|(ghas|nirai|kharpat\w*|nadeen|घास|निराई|खरपतवार)[^.?]{0,16}(dawa|dava|दवा))",s) and re.search(r"damag|burn|yellow|jal|jhulas|mud|pil[ae]|ruk|stop|जल|झुलस|मुड़|पील|रुक|ख़?राब",s) and not re.search(CROPS,s): return "herbicidetoxicity"
    for k,yes,no in WORDS:   # clear words: the subject is certain
        if all(re.search(x,s) for x in yes) and not re.search(no,s): return k
    if re.search(r"yellow|\bpil[aei]|\bpeel[aei]|पील",s) and re.search(r"urea|यूरिया|khad\b|खाद",s) and not re.search(r"kitn|how much|कितन|powder|पाउडर|barish|बारिश|rain|dap\b|(ke|के) (baad|बाद)|spray",s): return "yellow"
    if re.search(STAGE,s) and not re.search(r"water|irrigat|fertili|nutrient|manage|disease|insect|pest|weed|spray|urea|dose|wet|panicle|heading|tiller|nurser|pani\b|khad|पानी|खाद|यूरिया|रोग|कीड़|दवा",s): return "stage"
    if re.search(r"chemical|pesticide|insecticide|fungicide|कीटनाशक",s) and re.search(r"which|dose|how much|kaun|kitn|कौन|कितन",s): return "spray"
    if not re.search(CROPS,s) and (k:=named(t)) and not re.search(r"variety|kism|resist|किस्म",s): return k
    if re.search(CROPS,s) and not re.search(RICE,s) and not re.search(r"\bdap\b|डीएपी|potash|पोटाश",s): return "offtopic"
# names farmers use -> the card. Checked in order, before any AI
NAMES=[("sheath_blight",r"s(h[ei]+|ee)[ae]?th?\s*bli?ght|tane ka jhulsa|शीथ|तने का झुलसा"),("false_smut",r"false\s*smut|hald[iy]\s*(rog|bimari)|हल्दी\s*(रोग|बीमारी)|फ[़]?ॉल्स\s*स्मट|कंडुआ|कंडवा|kand[uw]a?\b"),
("brown_spot",r"brown\s*spot|bhura (dhabba|daag) rog|भूरा धब्बा|ब्राउन\s*स्पॉट"),("blast",r"\bblast\b|jh?onka|ब्लास्ट|झोंका|झौंका|neck rot|gardan (tod|marod)|गर्दन (तोड़|मरोड़)"),
("blight",r"blight|jh?ulsa|झुलसा|ब्लाइट"),("stem_borer",r"stem\s*borer|tan+a ch+ed|gobh|dead\s*heart|तना\s*छेद|गोभ(?!ी)|डेड\s*हार्ट"),
("leaf_folder",r"leaf\s*(folder|roller)|pat+[ae] lapet|पत्ता\s*लपेट|पत्ती\s*लपेट"),("hopper",r"(?<!grass)(?<!grass )hopper|\bbph\b|\btela\b|fudka|phudka|chepa|तेला|फुदका|चेपा|हॉपर"),("hispa",r"hispa|हिस्पा"),
("dwarf",r"dwarf|baun[ae]|बौना|बौने"),("zinc",r"(zinc|zink|jink|जिंक|ज़िंक)[^.?]{0,14}(kami|deficien|कमी)|khaira|खैरा"),("iron",r"(lohe|loha|iron|लोहे|आयरन)[^.?]{0,14}(kami|deficien|कमी)"),
("locust",r"grass ?hopper|\btid+[aei]+\b|टिड्ड"),("lodging",r"lodg|(fell|fall|fallen|lying|lay) (over|down)|gir (ga|rah|ja)|let ga(yi|i)|गिर (ग|रह|जा)|लेट ग"),
("bakanae",r"bakan|foot ?rot|पौध गलन|jhanda rog|झंडा|बकाने|फ़?ुट रॉट"),("tungro",r"tungro|टुंग्रो"),("ricegallmidge",r"gall ?midge|गॉल|गंगई|gangai"),("sheathrot",r"sheath rot|शीथ रॉट"),("stemrot",r"stem rot|तना गलन|tana galan"),("ricebug",r"(?<!su)g[aeu]ndhi|(?<!सु)(गंधी|गन्धी)|(rice|ear ?head) ?bug"),("armyworm",r"army ?worm|sainik|सैनिक"),("ricefieldrats",r"\brats?\b|chuh[ae]|चूह"),("ricecaseworm",r"case ?worm"),("ricethrips",r"thrips|थ्रिप्स"),
("weeds",r"\bweeds?\b|kharpat|khar patwar|motha|sawank|sawan(k|ki)|खरपतवार|मोथा|सवांक|सांवक")]
def named(t):
    if Y.clear(t)=="herbicidetoxicity": return "herbicidetoxicity"
    s=t.lower(); k=next((k for k,x in NAMES if re.search(x,s)),None)
    if k in("lodging","stem_borer") and Y.clear(t) in("stemrot","sheathrot"): return Y.clear(t)   # it fell because the stem rots
    return k or (None if re.search(r"urea|यूरिया|\bkab\b|कब |^when|kitn|कितन|how much",s) else Y.clear(t))
WHATIS=r"(which|what)\b.{0,14}\b(disease|problem|insect|pest|wrong|happen)|what is (this|it)\b|kaun ?s[ia] (rog|bimari|beemari|keeda|kida)|(kya|konsi) (rog|bimari|beemari)|yeh? kya (hai|hua|ho)|kya (hua|ho gaya|ho raha)|कौन ?सी? (बीमारी|रोग|कीड़ा)|क्या (बीमारी|रोग)|य[हे] क्या|(kya|what|koi) (problem|dikkat|pareshani|samasya)|क्या (समस्या|दिक्कत|परेशानी)|क्या (हुआ|हो गया|हो रहा)"
GENERAL=r"(koi|कोई|kuch|कुछ|some|any)\s+(bimari|beemari|rog|problem|dikkat|kharabi|gadbad|disease|बीमारी|रोग|ख़?राबी|दिक्कत|समस्या|गड़बड़)|fasal (kharab|barbad)|फ़?सल (ख़?राब|बर्बाद)|something (is )?wrong|crop is (bad|sick|not good)"
SEES=r"yellow|white|brown|black|red|orange|dry|dried|spot|powder|hole|roll|fold|worm|small|short|burn|line|stripe|peel|pila|safed|bhur|kal[aei]\b|laal|sukh|sookh|dhabb|daag|dhari|mud|sundi|chhot|jal|पील|सफ़?ेद|भूर|काल[ाेी]|लाल|सूख|धब्ब|दाग|धारी|मुड़|सुंडी|छोट|जल|पाउडर|जंग"
CRACK=r"darar|daraar|दरार|crack"
def understand_offline(t,st):
    f=facts_rules(t,st.get("asked")); k=rules(t)
    if k: return dict(topics=[k],score=1,facts=f)
    import index; r=[x for x in index.rank(t).items() if x[0] in TOPICS]; r0=r[0]
    if r0[0] in("poison","distress") and (r0[1]<.6 or len(t.split())<3): r=[x for x in r if x[0] not in("poison","distress")]; r0=(r[0][0],min(r[0][1],SURE-.01))
    s=t.lower(); ur=re.search(r"urea|uria|urya|यूरिया|fertili[sz]er|\bkha+d\b|खाद",s)
    FE=("urea","urea_colour","urea_rain","dap","khad","nursery_food","manure","growth","soiltest")
    if ur and re.search(r"nurser|panee?ri|panir|bichda|bichra|पनीरी|नर्सरी|बिचड़ा|पौधशाला",s): r0=("nursery_food",.9); r=[r0]+r
    if ur and r0[0] not in FE:   # says urea or khad: it is about urea unless clearly something else
        r=[x for x in r if x[0] in FE]; r0=(r[0][0],max(r[0][1],.5) if r[0][0]=="urea" else r[0][1])
    if re.search(r"\bpa+ni\b|\bwater\b|irrigat|पानी|सिंचाई",s) and r0[0] in("transplant","nursery","seed","variety_days"): r=[x for x in r if x[0] in("water","water_stop","awd")]; r0=(r[0][0],max(r[0][1],.5))   # says water: not about planting
    if re.search(r"rain|barish|baarish|baras|बरस|बारिश|बादल|badal|मेघ",s) and (ur or st.get("topic")=="urea") and r0[0]!="manure": r0=("urea_rain",1)
    elif ur and r0[0]=="urea_rain": r0=("urea",.6)
    elif ur and r0[0]=="urea_colour" and re.search(r"how much|how many|kitn|कितन",s): r0=("urea",.6)
    u=dict(topics=[r0[0]],score=r0[1],facts=f)
    if r0[1]<SURE: u["maybe"]=[a for a,p in r[:6] if a not in("thanks","hello","poison","distress","other","nobook")][:3]
    return u
SURE=.45
# ---------- big AI ----------
def llm(who,system,user,schema=None,temp=0,n=400,wait=60):
    b=dict(model=who[1],stream=False,think=False,options=dict(temperature=temp,num_predict=n,num_ctx=8192),messages=[dict(role="system",content=system),dict(role="user",content=user)])
    if who is SMALL: b.pop("think")
    if schema: b["format"]=schema
    r=urllib.request.urlopen(urllib.request.Request(who[0]+"/api/chat",json.dumps(b).encode(),{"Content-Type":"application/json"}),timeout=wait)
    return json.loads(r.read())["message"]["content"]
LABEL=dict(stage=("फ़सल की अवस्था","Stage of the crop"),urea=("यूरिया कितना, कब","How much urea, and when"),urea_colour=("क्या और यूरिया चाहिए","Does it need more urea"),urea_rain=("बारिश में यूरिया","Urea and rain"),dap=("डीएपी, पोटाश","DAP, potash"),water=("पानी कब, कितना","When and how much water"),water_stop=("पानी कब बंद करूँ","When to stop water"),awd=("पाइप से पानी बचाना","Saving water with the pipe"),transplant=("रोपाई का समय","When to plant"),nursery=("पौध की उम्र","Age of seedlings"),seed=("बीज कितना","How much seed"),variety_days=("किस्म कितने दिन की","Days a variety takes"),yellow=("पत्ते पीले हैं","Yellow leaves"),zinc=("नीचे के पत्ते भूरे","Lower leaves brown"),iron=("नए पत्ते पीले","New leaves yellow"),stem_borer=("बीच की पत्ती सूखी या बाली सफ़ेद","Dry middle shoot or white ears"),leaf_folder=("पत्ते मुड़े हुए","Folded leaves"),hopper=("जड़ के पास कीड़े, गोल सूखे टुकड़े","Insects at the base, dry patches"),blight=("पत्ते किनारे से सूख रहे","Leaves drying from the edges"),sheath_blight=("तने पर धब्बे","Marks on the stem"),blast=("पत्तों पर आँख जैसे धब्बे","Eye-shaped spots"),false_smut=("दानों पर पीला पाउडर","Yellow powder on grains"),brown_spot=("छोटे गोल भूरे धब्बे","Small round brown spots"),hispa=("पत्तों पर सफ़ेद खुरचन","White scraped lines"),dwarf=("कुछ पौधे बौने","Some plants very short"),weeds=("घास, खरपतवार","Weeds"),harvest=("कटाई कब","When to harvest"),spray=("कौन सी दवा","Which spray"),cultivate=("पूरी खेती कैसे करें","How to grow rice"),insect=("कीड़ा लगा है","Insects"),disease=("बीमारी लगी है","A disease"),khad=("कौन सी खाद","Which fertilizer"),nursery_food=("पनीरी की खाद","Fertilizer for the nursery"),nursery_sow=("बुवाई कब","When to sow"),variety_pick=("कौन सी किस्म","Which variety"),seed_treat=("बीज का उपचार","Treating the seed"),growth=("फ़सल बढ़ नहीं रही, कल्ले कम","Slow growth, few shoots"),manure=("गोबर, ढैंचा, जैविक खाद","Dung, dhaincha, organic manure"),straw=("पराली","Straw"),dsr=("सीधी बुवाई","Direct sowing"),storage=("दाना सुखाना, रखना","Drying and storing grain"),weather=("मौसम","Weather"),price=("मंडी भाव","Market price"),scheme=("योजना, बीमा, लोन","Scheme, insurance, loan"),helpline=("फ़ोन नंबर","Phone number"),soiltest=("मिट्टी की जाँच","Soil test"),nobook=("दीमक, मकड़ी","Termites, mites"),other=("कुछ और","Something else"))
ROMAN=dict(poison="Yeh zehar ka asar ho sakta hai. Kaam rokiye aur abhi sabse paas ke hospital jaiye, ya 112 par phone kijiye. Dawa ki bottle saath le jaiye. Bheege kapde utariye aur chamdi sabun-paani se dhoiye. Ulti na karaiye.",
 distress="Mujhe aapki chinta hai, aur aapko yeh bojh akele nahi uthana hai. Abhi 14416 par phone kijiye (Tele MANAS). Yeh muft hai, din-raat, aapki bhasha mein. Abhi khatra ho to 112 par phone kijiye. Ghar mein bhi kisi ko zaroor bataiye.")
# ---------- answers ----------
g=lambda x:f"{round(x,2):g}"
def kg(x,h):   # nearest half kilo, and in 45 kg bags when it is a bag or more
    x=int(x*2+.5)/2; b=int(x//45); rest=x-45*b; s=f"{x:g} "+("किलो" if h else "kg")
    if b: s+=f" ({b} बोरी"+(f" और {rest:g} किलो" if rest else "")+")" if h else f" ({b} bag"+("s" if b>1 else "")+(f" and {rest:g} kg" if rest else "")+")"
    return s
ASK={"variety":("Which variety is it? If you do not know the name, tell me: basmati or normal rice?","कौन सी किस्म है? नाम न पता हो तो बताइए: बासमती है या साधारण धान?"),
 "isbas":("No problem. Is it basmati, the long scented rice? Say yes or no.","कोई बात नहीं। क्या यह बासमती है, लंबे खुशबूदार दाने वाली? हाँ या नहीं बताइए।"),
 "days":("How many days ago did you plant it?","रोपाई को कितने दिन हो गए?"),
 "leaf":("Which leaves are yellow: the new ones at the top, or the old ones at the bottom?","कौन से पत्ते पीले हैं: ऊपर के नए पत्ते, या नीचे के पुराने पत्ते?"),
 "acres":("How many acres is your field?","आपका खेत कितने एकड़ का है?"),
 "place":("For your exact answer: where is your field?","सही मात्रा के लिए: आपका खेत कहाँ है?"),
 "tn":("Which rice is it: short, medium or long duration, hybrid, or Ponni?","कौन सा धान है: कम दिन वाला, मध्यम या लंबे दिन वाला, हाइब्रिड, या पोन्नी?")}
import look as K, pics as PX
OPT=dict(place=[(("Punjab","पंजाब"),"Punjab"),(("Tamil Nadu","तमिलनाडु"),"Tamil Nadu"),(("Other place","दूसरी जगह"),"Other")],variety=[("Normal rice","साधारण धान"),("Basmati","बासमती"),("PR 126","PR 126")],isbas=[("Yes, basmati","हाँ, बासमती"),("No","नहीं")],leaf=[("The new ones at the top","ऊपर के नए पत्ते"),("The old ones at the bottom","नीचे के पुराने पत्ते")],
 tn=[("Short duration","कम दिन वाला"),("Medium or long duration","मध्यम या लंबे दिन वाला"),("Hybrid","हाइब्रिड"),("Ponni","पोन्नी")])
INTL=r"international|inter ?national|world ?wide|whole world|duniya|दुनिया|अंतर ?राष्ट्रीय|अंतर्राष्ट्रीय|इंटरनेशनल|antarrashtriy"
PLACES=[("Punjab",r"\bpunjab\b(?! ?basmati)|पंजाब(?! ?बासमती)"),("Tamil Nadu",r"tamil ?nadu|तमिल ?नाडु|तमिलनाड"),("Other",r"haryana|हरियाणा|uttar pradesh|\bu\.?p\b|उत्तर प्रदेश|यूपी|bihar|बिहार|bengal|बंगाल|odisha|orissa|ओडिशा|andhra|आंध्र|telangana|तेलंगाना|assam|असम|chhattisgarh|छत्तीसगढ़|karnataka|कर्नाटक|kerala|केरल|gujarat|गुजरात|maharashtra|महाराष्ट्र|jharkhand|झारखंड|madhya pradesh|मध्य प्रदेश|uttarakhand|उत्तराखंड|rajasthan|राजस्थान|nepal|नेपाल|bangladesh|बांग्लादेश|pakistan|पाकिस्तान|sri lanka|malaysia|मलेशिया|vietnam|indonesia|thailand|philippines|other place|दूसरी जगह")]
def place_in(t): s=t.lower(); return next((k for k,x in PLACES if re.search(x,s)),None)
def more(k,en,hi,card=None,src="",slot=None): return dict(kind="ask",slot=slot or ("variety" if k=="tn" else k),opt=k,en=en+" "+ASK[k][0],hi=hi+" "+ASK[k][1],src=src,card=card)   # an answer first, then the question
def ask(k): return dict(opt=k,kind="ask",slot="variety" if k=="tn" else k,en=ASK[k][0],hi=ASK[k][1],src="")
def urea(f,place):
    if place=="Tamil Nadu": return urea_tn(f)
    if place!="Punjab":
        k=None if f.get("acres") and place else "acres" if place else "place"; en,hi,c=K.intl_card(f.get("acres"),ASK[k] if k else None,f)
        return dict(kind="ask" if k else "answer",slot=k,opt=k,src=K.ISRC,en=en,hi=hi,card=c)
    if f.get("method")=="direct": return urea_dsr(f)
    v=f.get("variety"); 
    if v=="unknown": return ask("isbas")
    ac=f.get("acres") or 1; one1=lambda k:ASK["acres"] if not f.get("acres") else None
    if v is None or v in TN:
        a=[kg(90*ac,h) for h in(0,1)]; lo,hi_=[[kg(x*ac,h) for h in(0,1)] for x in(18,54)]
        en=f"For {g(ac)} acre in Punjab, normal rice needs {a[0]} of urea in the whole season, in 3 parts. Basmati needs less: {lo[0]} to {hi_[0]}, in 2 parts."; hi=f"पंजाब में {g(ac)} एकड़ के लिए साधारण धान में पूरी फ़सल में {a[1]} यूरिया लगता है, 3 हिस्सों में। बासमती में कम: {lo[1]} से {hi_[1]}, 2 हिस्सों में।"
        c=lambda h:dict(tag=K.tag(PAU)[h],title=(f"Urea for {g(ac)} acre, whole season",f"यूरिया, {g(ac)} एकड़, पूरी फ़सल")[h],cmp=[[("Normal rice","साधारण धान")[h],a[h],90*ac,"good"],[("Basmati","बासमती")[h],f"{lo[h]} "+("to ","से ")[h]+hi_[h],54*ac,"good"]],ask=ASK["variety"][h])
        return more("variety",en,hi,dict(en=c(0),hi=c(1)),PAU+", p.10, 22")
    if v=="basmati": return dict(kind="ask",slot="variety",src=PAU+", p.22",en="Basmati needs less, and it depends on the name: 1121, 1718, 1509, 1847, CSR 30, Punjab Basmati 5 or 7. Which one is yours?",hi="बासमती में यूरिया कम लगता है और नाम पर निर्भर है: 1121, 1718, 1509, 1847, CSR 30, पंजाब बासमती 5 या 7। आपकी कौन सी है?")
    bas=v in BAS; man=f.get("manure"); d=f.get("days"); ac=f.get("acres")
    if bas and man in("green","moong"): return dict(kind="answer",src=PAU+", p.21",en="Do not give urea. After green manure or moong, basmati does not need it.",hi="यूरिया न डालें। हरी खाद या मूँग के बाद बासमती को यूरिया की ज़रूरत नहीं।")
    tot=BAS[v][1] if bas else 67.5 if v=="PR 132" else 90
    if not bas and man: tot-=MAN[man]
    if not bas and f.get("dap"): tot-=10
    days=[21,42] if bas else [7,21,35] if v=="PR 126" else [7,21,42]; part=tot/len(days)
    nm=lambda h:({"normal":"साधारण धान" if h else "normal rice"}).get(v,v)
    amt=lambda h:(f"{g(ac)} एकड़ में {kg(part*ac,1)}" if h else f"{kg(part*ac,0)} for your {g(ac)} acre field") if ac else (f"1 एकड़ में {kg(part,1)}" if h else f"{kg(part,0)} for 1 acre")
    N3=(("First let the standing water go, and water again on the third day.","पहले खड़ा पानी निकल जाने दें, और तीसरे दिन फिर पानी दें।"),("Wait if heavy rain is coming.","तेज़ बारिश आने वाली हो तो रुकें।"))
    day=lambda x:(f"Day {x}",f"{x}वाँ दिन")
    src=PAU+", p."+("22" if bas else "10")
    if d is None:
        a=ac or 1; en=f"For {g(a)} acre of {nm(0)}, give {kg(tot*a,0)} of urea in the whole season, in {len(days)} equal parts: {kg(part*a,0)} each time, on day "+", ".join(map(str,days))+" after planting. "+N3[0][0]+" "+N3[1][0]; hi=f"{g(a)} एकड़ {nm(1)} के लिए पूरी फ़सल में {kg(tot*a,1)} यूरिया दें, {len(days)} बराबर हिस्सों में: हर बार {kg(part*a,1)}, रोपाई के "+", ".join(map(str,days))+" दिन पर। "+N3[0][1]+" "+N3[1][1]
        return dict(more("days",en,hi,K.parts_card(PAU,kg,a,tot,[(day(x),part*a,"",None) for x in days],pts=N3,ask=ASK["days"]),src),tot=tot*a)
    past=[x for x in days if x<=d]; nxt=[x for x in days if x>d]
    if d<=7 and not bas: en=f"Give the first part now: {amt(0)}. Give the same again on day {days[1]} and day {days[2]} after planting."; hi=f"पहला हिस्सा अभी दें: {amt(1)}। इतना ही फिर रोपाई के {days[1]}वें दिन और {days[2]}वें दिन दें।"
    elif d>days[-1]+7: en=f"It is day {d}. The last urea for {nm(0)} is on day {days[-1]}, so do not give more now. Late urea can harm the grain and bring disease."; hi=f"रोपाई को {d} दिन हो गए। {nm(1)} में आख़िरी यूरिया {days[-1]}वें दिन तक है, इसलिए अब और न डालें। देर से डाला यूरिया दाना घटाता है और रोग लाता है।"
    else:
        if past and d-past[-1]<=7: en=f"Now is the time for part {len(past)} of {len(days)}: {amt(0)}, if you have not given it yet."; hi=f"अभी {len(days)} में से हिस्सा नंबर {len(past)} का समय है: {amt(1)}, अगर अभी तक नहीं दिया।"
        elif past and nxt and nxt[0]-d<10: en=f"Do not give urea today. If you missed the last part, leave it: two parts close together can harm the crop. Give {amt(0)} on day {nxt[0]}."; hi=f"आज यूरिया न डालें। पिछला हिस्सा छूट गया हो तो छोड़ दें: दो हिस्से पास-पास देने से फ़सल को नुकसान हो सकता है। {nxt[0]}वें दिन {amt(1)} दें।"
        elif past: en=f"Part {len(past)} was due on day {past[-1]}. If you missed it, give it now: {amt(0)}. If you gave it, wait."; hi=f"हिस्सा नंबर {len(past)} {past[-1]}वें दिन देना था। छूट गया हो तो अभी दें: {amt(1)}। दे दिया हो तो रुकें।"
        else: en=f"Do not give urea yet. Each time it will be {amt(0)}."; hi=f"अभी यूरिया न डालें। हर बार {amt(1)} लगेगा।"
        if nxt and past and d-past[-1]>7 and nxt[0]-d<10: en+=f" That is {nxt[0]-d} days from now."; hi+=f" यानी अब से {nxt[0]-d} दिन बाद।"
        elif nxt: en+=f" Next: the same amount on day {nxt[0]}, which is {nxt[0]-d} days from now."; hi+=f" अगला: {nxt[0]}वें दिन इतना ही, यानी अब से {nxt[0]-d} दिन बाद।"
        else: en+=" After this, give no more."; hi+=" इसके बाद और न डालें।"
        en+=" First let the standing water go, and water again on the third day. Wait if heavy rain is coming."; hi+=" पहले खड़ा पानी निकल जाने दें, और तीसरे दिन फिर पानी दें। तेज़ बारिश आने वाली हो तो रुकें।"
    if not man and not f.get("dap") and not bas and d<=21: en+=" If you used manure or DAP, tell me: then you need less."; hi+=" गोबर की खाद या डीएपी डाली हो तो बताएँ, तब यूरिया कम लगेगा।"
    a=ac or 1; P=part*a; over=d>days[-1]+7; now=past[-1] if past and d-past[-1]<=7 else days[0] if d<=7 and not bas else None; late=past[-1] if past and not now and not over and not(nxt and nxt[0]-d<10) else None
    st=lambda x:"now" if x in(now,late) else "done" if x<=d else "next"
    note=lambda x:("now","अभी") if x==now else ("if you missed it, now","छूट गया हो तो अभी") if x==late else ("time is over","समय निकल गया") if x<=d else (f"in {x-d} days",f"{x-d} दिन बाद")
    T1=(f"Give {kg(P,0)} now",f"अभी {kg(P,1)} डालें") if now is not None else (f"If you missed the last part, give {kg(P,0)} now",f"पिछला हिस्सा छूट गया हो तो अभी {kg(P,1)} डालें") if late else ("Give no more urea","अब और यूरिया न डालें") if over else ("Do not give urea today","आज यूरिया न डालें")
    pts=[("Late urea can harm the grain and bring disease.","देर से डाला यूरिया दाना घटाता है और रोग लाता है।")] if over else list(N3)+([("If you used manure or DAP, tell me: then you need less.","गोबर की खाद या डीएपी डाली हो तो बताएँ, तब यूरिया कम लगेगा।")] if en.endswith("then you need less.") else [])
    if not over and not late and now is None and past: pts.insert(0,("If you missed the last part, leave it: two parts close together can harm the crop.","पिछला हिस्सा छूट गया हो तो छोड़ दें: दो हिस्से पास-पास देने से फ़सल को नुकसान हो सकता है।"))
    return dict(kind="answer",src=src,en=en,hi=hi,tot=tot*a,card=K.parts_card(PAU,kg,a,tot,[(day(x),P,st(x),note(x)) for x in days],T1,pts))
def urea_dsr(f):
    v=f.get("variety"); ac=f.get("acres") or 1
    if v=="unknown": return ask("isbas")
    if v is None: return ask("variety")
    b=v in BAS or v=="basmati"; tot=54 if b else 130; w=(3,6,9) if b else (4,6,9)
    if f.get("manure")=="green": tot=18 if b else 90
    elif f.get("manure")=="moong": tot=36 if b else 110
    elif f.get("manure")=="fym" and not b: tot=90
    p=tot/3*ac
    return dict(kind="answer",src=PAU+", p."+("28" if b else "26"),en=f"For direct sown rice, give {kg(p,0)} of urea for {g(ac)} acre each time: at {w[0]}, {w[1]} and {w[2]} weeks after sowing.",hi=f"सीधी बुवाई वाले धान में हर बार {g(ac)} एकड़ के लिए {kg(p,1)} यूरिया दें: बुवाई के {w[0]}, {w[1]} और {w[2]} हफ़्ते बाद।")
def urea_tn(f):
    v=f.get("variety")
    if v not in TN: return ask("tn")
    n,k=TN[v]; ac=f.get("acres") or 1; tot=n/.46/2.471*ac
    en=f"For {g(ac)} acre, give about {round(tot/k)} kg urea each time, {k} times: "; hi=f"{g(ac)} एकड़ के लिए हर बार लगभग {round(tot/k)} किलो यूरिया दें, {k} बार: "
    en+=("at planting, " if k==4 else "")+"at tillering, when the ear starts to form, and when ears come out."; hi+=("रोपाई पर, " if k==4 else "")+"कल्ले फूटने पर, बाली बनना शुरू होने पर, और बाली निकलने पर।"
    if k==3: en+=" Ponni also needs green leaf manure or farmyard manure."; hi+=" पोन्नी में हरी पत्ती की खाद या गोबर की खाद भी डालें।"
    W4=[("At planting","रोपाई पर")]*(k==4)+[("At tillering","कल्ले फूटने पर"),("When the ear starts to form","बाली बनना शुरू होने पर"),("When ears come out","बाली निकलने पर")]
    card=K.parts_card(TNAU,lambda x,h:f"{round(x)} "+("किलो" if h else "kg"),ac,tot/ac,[(w,tot/k,"",None) for w in W4],pts=([("Ponni also needs green leaf manure or farmyard manure.","पोन्नी में हरी पत्ती की खाद या गोबर की खाद भी डालें।")] if k==3 else [])+[("If you used DAP, you need less urea.","डीएपी डाली हो तो यूरिया कम लगेगा।")])
    return dict(tot=tot,card=card,kind="answer",src=TNAU+", nutrient page",en=en+" If you used DAP, you need less urea.",hi=hi+" डीएपी डाली हो तो यूरिया कम लगेगा।")
def transplant(f,place):
    if place!="Punjab": return None
    v=f.get("variety")
    if v=="unknown": return ask("isbas")
    if v is None: return ask("variety")
    if v in("CSR 30","Pusa Basmati 1509"): a=("Plant in the second half of July, with seedlings 25 to 30 days old.","जुलाई के दूसरे आधे में रोपाई करें, पौध 25 से 30 दिन की हो।"); 
    elif v in BAS or v=="basmati": a=("Plant most basmati in the first half of July. CSR 30 and 1509 go in the second half. Seedlings should be 25 to 30 days old.","ज़्यादातर बासमती जुलाई के पहले आधे में लगाएँ। CSR 30 और 1509 दूसरे आधे में। पौध 25 से 30 दिन की हो।")
    elif v=="PR 126": a=("Plant from 20 June to 10 July. PR 126 can go a little late, but not after 15 July. Seedlings should be 25 to 30 days old.","20 जून से 10 जुलाई तक रोपाई करें। PR 126 थोड़ी देर से भी चलती है, पर 15 जुलाई के बाद नहीं। पौध 25 से 30 दिन की हो।")
    else: a=("Plant from 20 June to 10 July, with seedlings 30 to 35 days old. If you are late, choose PR 126, but not after 15 July.","20 जून से 10 जुलाई तक रोपाई करें, पौध 30 से 35 दिन की हो। देर हो जाए तो PR 126 लगाएँ, पर 15 जुलाई के बाद नहीं।")
    return dict(kind="answer",src=PAU+", p.7, 21",en=a[0],hi=a[1])
def vdays(f,place):
    v=f.get("variety"); n=NORMAL.get(v) or (BAS.get(v) or [None])[0]
    if place!="Punjab": return None
    if not n: return dict(kind="answer",src=PAU+", p.2-3, 20",en="PR 126 is the quickest: about 93 days after planting. PR 131 takes about 110 days and PR 122 about 117. Tell me a name and I will check it.",hi="PR 126 सबसे जल्दी पकती है: रोपाई के लगभग 93 दिन बाद। PR 131 लगभग 110 दिन और PR 122 लगभग 117 दिन लेती है। नाम बताइए, मैं देख लूँगा।")
    en=f"{v} is ripe about {n} days after planting."; hi=f"{v} रोपाई के लगभग {n} दिन बाद पकती है।"
    if "days" in f and f["days"]<n: en+=f" Yours is on day {f['days']}, so about {n-f['days']} days are left."; hi+=f" आपकी फ़सल {f['days']} दिन की है, यानी लगभग {n-f['days']} दिन बाकी हैं।"
    return dict(prog=(f["days"],n) if "days" in f and f["days"]<n else None,kind="answer",src=PAU+", p.2-3, 20",en=en,hi=hi)
def fixed(k): return dict(kind="fixed",src="",en=FIXED[k][0],hi=FIXED[k][1],save=k in("spray","other","noplace"),topic=k)
def water(f,place):
    if place!="Punjab" or "days" not in f: return None
    d=f["days"]; v=f.get("variety"); n=NORMAL.get(v) or (BAS.get(v) or [None])[0]; src=PAU+", p.11-12"
    if n and d>=n-14: return dict(kind="answer",src=src,en=f"Your crop is on day {d} and {v} is ripe at about day {n}, so stop watering now. The field must dry for harvest.",hi=f"आपकी फ़सल {d} दिन की है और {v} लगभग {n} दिन में पकती है, इसलिए अब पानी बंद कर दें। कटाई के लिए खेत सूखना चाहिए।")
    if d<14: return dict(kind="answer",src=src,en=f"Your crop is on day {d}. Keep water standing until day 14, never deeper than 10 cm. After that, let it go down between waterings.",hi=f"आपकी फ़सल {d} दिन की है। 14वें दिन तक पानी खड़ा रखें, 10 सेंटीमीटर से ज़्यादा नहीं। उसके बाद बीच-बीच में पानी सूखने दें।")
    return dict(kind="answer",src=src,en=f"Your crop is on day {d}, so water does not need to stand all the time. When the water has gone into the soil, wait 2 days, then water again. Never deeper than 10 cm. Do not let the soil crack, and do not let it go dry at flowering.",hi=f"आपकी फ़सल {d} दिन की है, इसलिए हर समय पानी खड़ा रखना ज़रूरी नहीं। जब पानी ज़मीन में चला जाए, 2 दिन रुकें, फिर पानी दें। 10 सेंटीमीटर से ज़्यादा नहीं। ज़मीन में दरार न पड़ने दें, और फूल के समय सूखने न दें।")
def stage(f,place):
    if "days" not in f: return ask("days")
    v=f.get("variety"); n=(NORMAL.get(v) or (BAS.get(v) or [None])[0]) if place=="Punjab" else None
    if not n:
        if v in(None,"unknown") and place=="Punjab": return dict(ask("variety"),en="Which variety is it? The stage depends on the name, for example PR 126 or 1121.",hi="कौन सी किस्म है? अवस्था नाम पर निर्भर है, जैसे PR 126 या 1121।")
        return dict(kind="fixed",src="",save=True,en="I need to know how many days this variety takes, and I do not have that for your place yet. I have kept your question for our expert.",hi="इसके लिए मुझे पता होना चाहिए कि यह किस्म कितने दिन लेती है, और आपकी जगह के लिए यह अभी मेरे पास नहीं है। आपका सवाल हमारे विशेषज्ञ के लिए रख लिया है।")
    d=f["days"]; left=n-d
    s=("The crop is making new shoots.","फ़सल में अभी कल्ले फूट रहे हैं।") if left>65 else ("The ear is forming inside the stem. The crop should not run short of water now.","तने के अंदर बाली बन रही है। अब पानी की कमी न होने दें।") if left>32 else ("It is flowering time. Do not let the field go dry.","यह फूल आने का समय है। खेत सूखने न दें।") if left>25 else ("The grain is filling.","दाना भर रहा है।") if left>14 else ("The crop is ripening. Stop watering now.","फ़सल पक रही है। अब पानी बंद कर दें।") if left>0 else ("The crop should be ripe. Check that the ears are nearly ripe and the straw is yellow, then harvest.","फ़सल पक जानी चाहिए। देखिए कि बालियाँ लगभग पकी हों और पुआल पीला हो, फिर काटें।")
    en=f"Day {d} after planting. {s[0]}"; hi=f"रोपाई का {d}वाँ दिन। {s[1]}"
    if left>0: en+=f" About {left} days are left until it is ripe."; hi+=f" पकने में लगभग {left} दिन बाकी हैं।"
    return dict(kind="answer",src=PAU+", p.2-3, 20; IRRI nutrient guide, p.A-9",en=en,hi=hi,prog=(d,n))
def one(topic,f,place):
    if topic=="nobook": topic="other"
    if topic in FIXED and topic!="noplace": return fixed(topic)
    if not place:   # the general answer first, then the place
        if topic=="urea": return urea(f,"")
        x=one(topic,f,"Other") if topic not in("yellow","stage") else ask("place")
        if x["kind"]!="answer": return ask("place")
        return more("place",x["en"],x["hi"],None,x["src"])
    if topic=="yellow":
        l=f.get("leaf")
        if not l: return ask("leaf")
        topic={"new":"iron","old":"zinc"}.get(l,"yellow_all")
        if topic=="yellow_all": return dict(fixed("noplace"),en="If all leaves are yellow, there can be many reasons, so I will not guess. I have kept your question for our expert. Do not add more urea until we answer.",hi="सारे पत्ते पीले हों तो कई कारण हो सकते हैं, इसलिए अंदाज़ा नहीं लगाऊँगा। आपका सवाल हमारे विशेषज्ञ के लिए रख लिया है। जवाब आने तक और यूरिया न डालें।")
    if topic=="stage": return stage(f,place)
    r={"urea":urea,"transplant":transplant,"variety_days":vdays,"water":water}.get(topic)
    if r and (x:=r(f,place)): return x
    if topic=="harvest" and place=="Punjab":
        x=vdays(f,place) if f.get("variety") in ALLV else None
        c=[c for c in C if c["topic"]=="harvest"][0]
        return dict(prog=x.get("prog") if x else None,kind="answer",src=c["source"]+", p."+c["page"],en=(x["en"]+" " if x else "")+c["en"],hi=(x["hi"]+" " if x else "")+c["hi"])
    for p in(place,"*"):
        for c in C:
            if c["topic"]==topic and c["place"]==p: return dict(kind="answer",src=f"{c['source']}, p.{c['page']}",en=c["en"],hi=c["hi"])
    return fixed("other" if place in("Punjab","") else "noplace")
nums=lambda s:set(re.findall(r"\d+(?:\.\d+)?",s.translate(DEV)))
def hear(wav_b64):   # offline voice (voice/listen.py): only writes down what was said; it cannot answer
    r=urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:8112/",json.dumps(dict(sound=wav_b64)).encode(),{"Content-Type":"application/json"}),timeout=30); return json.loads(r.read())["text"].strip()[:500]
def english(t):   # only shows the farmer's own words in English; nothing is decided from it
    s=dict(type="object",properties=dict(english=dict(type="string")),required=["english"]); t=t[:500]; k=named(t); nm=(Y.prob(k,"Punjab") or {}).get("name",(None,))[0] if k in Y.KEYS() else None
    D=str.maketrans("०१२३४५६७८९","0123456789"); num=lambda v:set(re.findall(r"\d+",v.translate(D))); hint=f" The rice problem named here is: {nm}. Use exactly this name." if nm and k in {a for a,_ in NAMES} else ""
    x=json.loads(llm(BIG,"You are a translator. A rice farmer in India wrote or said this in Hindi (Devanagari or English letters). Translate it into simple, exact English."+hint+" Do not answer it, explain it, correct it or add anything. Keep every number as it is. Farm words: dhan, jeeri, jhona = rice; bori, katta = bag; killa = acre; paniri = nursery seedlings; kalle = shoots; baali = ear of rice; med = field edge; dawa, dawai = medicine; khad = fertilizer; nadeen = weed, nadeen nashak = weed killer; motha, sawank, swank = kinds of weeds (nutgrass, barnyard grass); tela, fudka = planthopper; jhulsa = blight; keeda = insect; sundi = caterpillar.",t,s,n=300))["english"].strip()
    if hint and nm.split(",")[0].split(" (")[0].lower() not in x.lower() and named(x)!=k:
        if named(x): return ""   # a wrong disease name is worse than no translation
        x+=f" (problem named: {nm})"
    return x if x and num(t)<=num(x) else ""
def save_q(t,place,photo=None):
    if os.environ.get("ADV_TEST"): return
    open(os.path.join(HERE,"questions for expert.jsonl"),"a",encoding="utf-8").write(json.dumps(dict(when=datetime.datetime.now().isoformat(timespec="minutes"),place=place,question=t,**({"photo":photo} if photo else {})),ensure_ascii=False)+"\n")
def core(t,st,place,mode="online",field=None,wording=True,und=None,photo=None):
    st=dict(st or {}); f=dict(st.get("facts") or {}); f.update({k:v for k,v in (field or {}).items() if v not in(None,"")})
    u=und or understand_offline(t,st); new=u["facts"]
    tp=u["topics"]; pick=re.match(r"#(\w+)$",t)
    if pick and pick[1] in LABEL: tp=[pick[1]]; new={}; u.pop("maybe",None); t=next((b for a,b in reversed(st.get("talk",[])) if a=="Farmer"),""); new=facts_rules(t)
    # the farmer is only answering our question: stay on the same topic
    if tp[0] in("poison","distress") and (rules(t) or not st.get("asked")): pass
    elif st.get("asked") and new and st.get("topic") and (st["asked"] in new or st["asked"]=="isbas" and "variety" in new or st["asked"]=="variety" and "days" in new or len(t.split())<=5): tp=[st["topic"]]; u.pop("maybe",None)
    elif not st.get("asked") and st.get("topic") in("urea","transplant","variety_days","stage") and set(new)&{"manure","dap","variety","days","acres"} and len(t.split())<=8 and (tp[0] not in("spray","dap","seed") or set(new)&{"manure","dap"}) and not re.search(r"\?|kya|क्या|kab|कब|kitn|कितन|how|when",t.lower()): tp=[st["topic"]]; u.pop("maybe",None)
    if new.pop("bigha",None) and "acres" not in new: big=True
    else: big=False
    f.update(new)
    if not pick and re.search(WHATIS,t.lower()) and not re.search(SEES,t.lower()) and tp[0] not in("poison","distress"): tp=["describe"]; u.pop("maybe",None)
    if tp==["khad"] and f.get("days") and place: tp=["urea"]   # tells the day: the next thing to give is urea by the day
    if tp==["khad"]:
        lg=lg_of(t,st); h=lg!="en"; q=("Which fertilizer do you want to know about?","किस खाद के बारे में जानना है?"); st.update(facts=f,asked=None,topic=None,lang=lg,talk=(st.get("talk",[])+[["Farmer",t],["Advisor",q[h]]])[-6:])
        return dict(text=q[h],plain=q[h],en=q[0],topics=["khad"],maybe=[dict(id=k,label=b if h else a,en=a) for k,a,b in(("urea","Urea","यूरिया"),("dap","DAP, potash","डीएपी, पोटाश"),("zinc","Zinc","जिंक"),("manure","Dung, dhaincha","गोबर की खाद, ढैंचा"),("nursery_food","For the nursery","पनीरी की खाद"))],src="",checked=None,state=st)
    if u.get("maybe"):
        lg=lang(t); h=lg!="en"; text="ठीक से समझ नहीं आया। इनमें से क्या पूछ रहे हैं?" if h else "I am not sure I understood. Which one do you mean?"
        st.update(facts=f,asked=None,topic=None,lang=lg,talk=(st.get("talk",[])+[["Farmer",t],["Advisor",text]])[-6:])
        return dict(text=text,plain=text,en="I am not sure I understood. Which one do you mean?",topics=["?"],maybe=[dict(id=k,label=LABEL[k][0 if h else 1],en=LABEL[k][1]) for k in u["maybe"]]+[dict(id="other",label="कुछ और" if h else "Something else",en="Something else")]*("other" not in u["maybe"]),src="",checked=None,state=st)
    if tp[0]=="spray" and (k:=named(t)): tp=[k,"spray"]
    parts=[(k,one(k,f,place)) for k in tp]
    if place and re.search(INTL,t.lower()) and tp[0]=="urea" and place in("Punjab","Tamil Nadu"):   # asked for the international one: local first, then both
        p=parts[0][1]; ac=f.get("acres") or 1; d=K.intl(ac)["tot"]; p["en"]+=f" The international guide gives {K.rng(d,0)} for {g(ac)} acre on most land. The local book is made for your place, so follow it."; p["hi"]+=f" अंतरराष्ट्रीय गाइड में {g(ac)} एकड़ के लिए ज़्यादातर ज़मीन पर {K.rng(d,1)} है। आपकी जगह की किताब आपकी ज़मीन के लिए बनी है, इसलिए उसी को मानें।"; p["src"]+="; "+K.ISRC
        for h,l in enumerate(("en","hi")):
            if not p.get("card"): break
            c=p["card"][l]; c["cmp"]=c.get("cmp") or ([[c["tag"],c["big"]["v"],p["tot"],"good"]] if p.get("tot") else []); c["cmp"].append([("International guide","अंतरराष्ट्रीय गाइड")[h],K.rng(d,h),d[1],""]); c["pts"]=[("Your place's book is made for your land, so follow it.","आपकी जगह की किताब आपकी ज़मीन के लिए बनी है, इसलिए उसी को मानें।")[h]]+c.get("pts",[])
    lg=st["lang"] if pick and st.get("lang") else lang(t) if len(re.findall(r"\w",t))>3 or not st.get("lang") else st["lang"]
    if st.get("lang") and lg=="en" and len(t.split())<=4 and not set(re.findall(r"[a-z]+",t.lower()))&set("the is my are what how when should does it of and to yes no not leaves leaf water new old top bottom lower thanks rice days ago planted normal know".split()): lg=st["lang"]
    if st.get("lang") and not (set(re.findall(r"[a-z]{2,}",t.lower()))-set("pr csr hkr pusa punjab basmati acre acres hybrid ponni normal kg day days".split()) or re.search(r"[\u0900-\u097F]",t)): lg=st["lang"]
    h=lg!="en"
    if named(t)==tp[0] and parts[0][1]["kind"]=="answer":
        p=parts[0][1]; p["en"]=re.sub(r"^This may be ([^.,:]+)\.",lambda m:f"For {m[1]}:",p["en"]); p["hi"]=re.sub(r"^यह ([^।,:]+?) हो सकत[ाी] है।",lambda m:f"{m[1]} के लिए:",p["hi"])
    text=" ".join(p["hi" if h else "en"] for _,p in parts); en=" ".join(p["en"] for _,p in parts)+(" A bigha is different in each place, so please tell me the field in acres." if big else "")
    if big: text+=" बीघा हर जगह अलग होता है, इसलिए खेत एकड़ में बताइए।" if h else " A bigha is different in each place, so please tell me the field in acres."
    ok=None; safe=tp[0] in("poison","distress")
    if safe and lg=="roman": text=ROMAN[tp[0]]
    saved=any(p.get("save") for _,p in parts)
    if saved: save_q(t,place,photo)
    a=next((p for _,p in parts if p["kind"]=="ask"),None); p0=parts[0][1]; src0=p0["src"]
    card=p0.get("card") if len(parts)==1 and not big else None
    if not card and tp[0] not in("distress","hello","thanks"): card=K.auto(en,text,src0,"danger" if tp[0]=="poison" else None)
    if card and p0.get("prog"):
        for h,l in enumerate(("en","hi")): card[l]["prog"]=[*p0["prog"],("day","दिन")[h]]
    if card and tp[0]=="poison":
        for l in("en","hi"): card[l]["call"]="112"
    opts=None
    if a and a.get("opt") in OPT:
        k=a["opt"]; opts=[dict(id=next(x for x,p in parts if p is a),set=v,label=n[1 if h else 0],en=n[0]) for n,v in OPT[k]] if k=="place" else [dict(say=n[0] if lg=="en" else n[1],label=n[1 if h else 0],en=n[0]) for n in OPT[k]]
    st.update(facts=f,asked=a and a["slot"],topic=tp[-1] if not a else next(k for k,p in parts if p["kind"]=="ask"),lang=lg,talk=(st.get("talk",[])+[["Farmer",t],["Advisor",text]])[-6:])
    return dict(text=text,plain=text,en=en,card=card,maybe=opts,topics=tp,src="; ".join(dict.fromkeys(p["src"] for _,p in parts if p["src"])),checked=ok,saved=saved,state=st)

# ================= the story: which problem -> which cause -> what to do and what happens otherwise =================
def lg_of(t,st):
    if st.get("lang") and (t.startswith("#") or len(re.findall(r"\w",t))<=3 or not re.search(r"[a-z]{2,}|[\u0900-\u097F]",t.lower())): return st["lang"]
    x=lang(t)
    if st.get("lang") and x=="en" and len(t.split())<=4 and not set(re.findall(r"[a-z]+",t.lower()))&set("the is my are what how when should does it of and to yes no not i we in on none leaves leaf water new old top bottom lower thanks rice days ago planted normal know".split()): return st["lang"]
    return x
def out(st,f,t,lg,en,hi,topics,src="",maybe=None,mode="online",wording=True,**k):
    h=lg!="en"; x=hi if h else en; ok=None; card=k.get("card") or K.auto(en,hi,src)
    m=[dict(id=i,label=b if h else a,en=a) for i,(a,b) in maybe] if maybe else None
    for q in m or []:   # a rice problem as a choice: a photo and a few words
        z=next((z for z in Y.KEYS() if q["id"]=="p_"+z.replace("-","_")),None)
        if z: q["pic"]=(PX.of(z) or [None])[0]; a,b=PX.SHORT[z]; q["en"]=a; q["label"]=b if h else a
    st.update(facts=f,lang=lg,talk=(st.get("talk",[])+[["Farmer",k.get("said") or t],["Advisor",x+(" ["+"; ".join(q["label"] for q in m)+"]" if m else "")]])[-6:])
    return dict(pics=PX.of(topics[0]),who=PX.who(topics[0]) or list(dict.fromkeys(w for q in m or [] if q.get("pic") for w in PX.who(q["pic"].rsplit("_",1)[0])[:1])),also=None,text=x,plain=x,en=en,card=card,topics=topics,maybe=m,src=src,checked=ok,saved=k.get("saved",False),state=st)
NONE=("None of these","इनमें से कोई नहीं"); DUNNO=("I don't know, tell me what to do","पता नहीं, क्या करूँ यह बताइए")
end=lambda s:s if s[-1:] in ".।?!" else s+("।" if re.search(r"[\u0900-\u097F]",s) else ".")
def begin(key,t,st,f,place,lg,mode,wording,sure=True):   # symptom known: say what it is and ask for the cause
    p=Y.prob(key,place); st.pop("plan",None)
    v=f.get("variety"); c=[x for x in p["causes"] if not(x[0] in("basmati","weakvar") and v and (v in NORMAL or v=="normal"))]
    got=next((x for x in c if x[0]==Y.cause_of(t,key,place)),None)
    st.update(story=dict(k=key,step="cause",c=[x[0] for x in c]),asked=None,topic=None)
    if got: return solve(got,t,st,f,place,lg,mode,wording,lead=True)
    news=Y.NEWS.get((place,key),("",""))
    en=f"I understand. {'This is about' if sure else 'This looks like'} {p['name'][0]}. How it looks: {end(p['looks'][0])} "+(news[0]+" " if news[0] else "")+"What to do now: "+end(p["do"][0])+" What happened in your field? Choose what is true, or tell me in your own words."
    hi=f"समझ गया। {'यह '+p['name'][1]+' की बात है' if sure else 'यह '+p['name'][1]+' लगता है'}। पहचान: {end(p['looks'][1])} "+(news[1]+" " if news[1] else "")+"अभी क्या करें: "+end(p["do"][1])+" आपके खेत में क्या हुआ था? जो सही हो, चुनिए, या अपने शब्दों में बताइए।"
    cd=lambda h:dict(tag=(K.tag(p["src"]) or ("",""))[h],title=p["name"][h],secs=[[("How it looks","पहचान")[h],"",[end(p["looks"][h])]+([news[h]] if news[h] else [])],[("What to do now","अभी क्या करें")[h],"",K.cut(end(p["do"][h]))]],ask=("What happened in your field?","आपके खेत में क्या हुआ था?")[h])
    return out(st,f,t,lg,en,hi,[key],p["src"]+("; "+Y.POS if news[0] else ""),[(f"c_{x[0]}",x[1]) for x in c]+[("c_none",NONE),("c_skip",DUNNO)],mode,wording,card=dict(en=cd(0),hi=cd(1)))
def solve(c,t,st,f,place,lg,mode,wording,lead=False,save=None):   # cause known (or None): why, what to do, what happens otherwise
    k=st["story"]["k"]; p=Y.prob(k,place); st["story"]=None; st["last"]=k; o=[]
    cd=[]
    for i in(0,1):
        nm,do=p["name"][i],p["do"][i]; a=[]
        why=[end(c[2][i])] if c else [("The cause is not clear yet.","वजह अभी साफ़ नहीं है।")[i]]; now=K.cut(end(do))+([end(c[3][i])] if c and not(c[0] in("urea","late_urea") and re.search(r"no more urea|यूरिया न डालें",do)) and c[3][i].rstrip("।. ") not in do else [])
        cd.append(dict(tag=(K.tag(p["src"]) or ("",""))[i],title=nm,secs=[[("What to do now","अभी क्या करें")[i],"good",now],[("Why it came","क्यों आया")[i],"",why],[("If you do nothing","कुछ न करने पर")[i],"warn",[end(p["harm"][i])]]]))
        if lead: a.append(f"This is about {nm}." if i==0 else f"यह {nm} की बात है।")
        if c:
            a.append(end(c[2][i])); fix=c[3][i]
            a.append(("What to do now: " if i==0 else "अभी क्या करें: ")+end(do))
            if not(c[0] in("urea","late_urea") and re.search(r"no more urea|यूरिया न डालें",do)) and fix.rstrip("।. ") not in do: a.append(end(fix))
        else:
            a.append(("The cause is not clear yet. " if i==0 else "वजह अभी साफ़ नहीं है। ")+("What to do now: " if i==0 else "अभी क्या करें: ")+end(do))
        a.append(("If you do nothing: " if i==0 else "कुछ न करने पर: ")+end(p["harm"][i])); o.append(" ".join(a))
    if save: save_q(f"({k}) {t}",place,save if isinstance(save,str) else None)
    return out(st,f,t,lg,o[0],o[1],[k],p["src"],None,mode,wording,saved=bool(save),card=dict(en=cd[0],hi=cd[1]))
def several(C,t,st,f,place,lg,mode,wording):   # more than one cause: the same advice as for each one, joined, nothing twice
    k=st["story"]["k"]; R=[solve(c,t,json.loads(json.dumps(st)),dict(f),place,"hi" if lg!="en" else lg,mode,wording) for c in C]; o=[]; cd=[]
    for i,q in enumerate(("en","hi")):
        S3=[[a,b,list(dict.fromkeys(x for z in R for x in z["card"][q]["secs"][j][2]))] for j,(a,b,_) in enumerate(R[0]["card"][q]["secs"])]
        cd.append({**R[0]["card"][q],"secs":S3}); o.append(" ".join(S3[1][2]+[("What to do now: ","अभी क्या करें: ")[i]]+S3[0][2]+[("If you do nothing: ","कुछ न करने पर: ")[i]]+S3[2][2]).replace("  "," "))
    st["story"]=None; st["last"]=k
    return out(st,f,t,lg,o[0],o[1],[k],R[0]["src"],None,mode,wording,card=dict(en=cd[0],hi=cd[1]))
def find(t,place):   # the index says which rice problem: (sure, [best ones]). Two different checks must agree before it answers at once.
    import index; I=index.rank(t); P={k:p for k,p in I.items() if k in Y.KEYS() and Y.prob(k,place)}; ks=list(P); n,g=Y.guess(t,None,place)
    if sum(P.values())<BE or P[ks[0]]<.2: return False,(g if n>=3 and len(g)>1 else [])
    if P[ks[0]]>=AT or P[ks[0]]>=AT2 and n>1 and g[:1]==ks[:1]: return True,ks[:1]
    s={k:P[k]+(.15/(g.index(k)+1) if k in g else 0) for k in ks}; b=sorted(s,key=lambda k:-s[k]); return False,[k for k in b[:4] if s[k]>.03]
def pm(t,place):
    import index; return sum(p for k,p in index.rank(t).items() if k in Y.KEYS() and Y.prob(k,place))
def top1(t,at=.8):   # the best rice problem, and is the index sure
    import index; k,p=next(iter(index.rank(t).items())); return k,p>=at and k in Y.KEYS()
BE,AT,AT2=.5,.8,.6
def choose(ks,t,st,f,place,lg,mode,wording,en=None,hi=None):   # several fit: the farmer picks the sign
    ks=[k for k in ks if Y.prob(k,place)][:6]
    if len(ks)==1: return begin(ks[0],t,st,f,place,lg,mode,wording,False)
    short=lambda s:s if len(s)<75 else re.sub(r"[ ,،]+\S*$","",s[:75])+"…"
    st.update(story=None,asked=None,topic=None)
    e2,h2="Touch what you see in your field. You can touch more than one.","खेत में जो दिखे, उसे छुइए। एक से ज़्यादा भी चुन सकते हैं।"
    q=lambda x:re.split(r"(?<=[.।]) ",x)[-1] if x else x
    en,hi=q(en) or "Which one looks like yours?",q(hi) or "आपके खेत में कैसा दिखता है?"
    return out(st,f,t,lg,en+" "+e2,hi+" "+h2,["choose"],"",[("p_"+k.replace("-","_"),PX.SHORT[k]) for k in ks]+[("w_all",NONE)],mode,wording,card=dict(en=dict(title=en,note=e2),hi=dict(title=hi,note=h2)))
def where(t,st,f,lg,mode,wording):
    st.update(story=None,asked=None,topic=None)
    return out(st,f,t,lg,"Let us find it together. Where do you see the problem?","चलिए मिलकर पता करते हैं। ख़राबी कहाँ दिख रही है?",["where"],"",[("w_"+k,n) for k,n,_ in Y.TAP],mode,wording)
# ---- "I am going to put 3 bags of urea"
def read_plan(t):
    s=t.lower().translate(DEV)
    if re.search(r"kitn|कितन|how m|\bkab\b|कब|when",s): return None
    w="urea" if re.search(r"urea|uria|urya|यूरिया",s) else "dap" if re.search(r"\bdap\b|डीएपी",s) else None
    m=re.search(L+N+r"\s*(bor[iy]+a?n?|bags?|kat+[aeo]+|thaili|बोरी|बोरियाँ|बोरे|बोरा|कट्टे|कट्टा|बैग|kg|kgs|kilo|किलो)",s)
    if not(w and m): return None
    kgs=val(m[1])*(1 if re.match(r"k(g|ilo)|किलो",m[2]) else 45 if w=="urea" else 50)
    return dict(w=w,kg=kgs,per=bool(re.search(r"per acre|prati|प्रति|har (acre|ekad|kille)|हर एकड़|(ek|एक|1|one) (acre|ekad|ekar|kille|killa|एकड़|किल्ले)|an acre",s)),past=bool(re.search(r"dal (di|chuk)|daal (di|chuk)|dal[ai]\b|daal[ai]\b|diya tha|di thi|\bgave\b|\bput in\b|already|have (put|given)|i put\b|डाल (दि|दी|चुक)|डाला|डाली|दिया था|दे दिया|de diya",s)))
def dose(f):
    v=f.get("variety"); b=v in BAS or v=="basmati"; tot=BAS[v][1] if v in BAS else 54 if b else 67.5 if v=="PR 132" else 90
    return b,tot,2 if b else 3
def plan(p,t,st,f,place,lg,mode,wording):
    need="acres" if not p["per"] and not f.get("acres") else "variety" if p["w"]=="urea" and place=="Punjab" and f.get("variety") in(None,"unknown") else None
    st["plan"]=p; st["story"]=None
    if need:
        k="isbas" if need=="variety" and f.get("variety")=="unknown" else need; st.update(asked=k,topic="plan")
        return out(st,f,t,lg,ASK[k][0],ASK[k][1],["plan"],"",None,mode,wording)
    st.update(plan=None,asked=None,topic=None); ac=1 if p["per"] else f["acres"]; ka=p["kg"]/ac
    loc=place=="Punjab"
    if p["w"]=="dap" and not loc: return out(st,f,t,lg,"For your place I do not have a sure DAP amount. Get the soil tested first. "+next((c["en"] for c in C if c["topic"]=="dap" and c["place"]=="*"),""),"आपकी जगह के लिए डीएपी की पक्की मात्रा मेरे पास नहीं है। पहले मिट्टी की जाँच कराएँ। "+next((c["hi"] for c in C if c["topic"]=="dap" and c["place"]=="*"),""),["plan"],Y.I,None,mode,wording)
    if p["w"]=="dap":
        big=ka>27*1.25; en=f"That is {kg(ka,0)} for 1 acre. The Punjab book gives DAP only if a soil test shows it is short, and then 27 kg for 1 acre. "; hi=f"यह 1 एकड़ में {kg(ka,1)} हुआ। पंजाब की किताब डीएपी तभी देती है जब मिट्टी की जाँच में कमी निकले, और तब 1 एकड़ में 27 किलो। "
        en+="More than that can stop the plant from taking zinc: leaves turn rusty brown and plants stay small. " if big else ""; hi+="इससे ज़्यादा डालने पर पौधा जिंक नहीं ले पाता: पत्ते ज़ंग जैसे भूरे और पौधे छोटे रह जाते हैं। " if big else ""
        en+="If the wheat before it got full DAP, skip it."; hi+="पिछले गेहूँ में पूरा डीएपी डाला था तो अब न डालें।"
        return out(st,f,t,lg,en,hi,["plan"],PAU+", p.10; "+Y.I+", p.54",None,mode,wording)
    b,tot,n=dose(f) if loc else (0,97,3); part=tot/n if loc else 40; bk=("The Punjab book says","पंजाब की किताब के हिसाब से") if loc else ("The international guide says about","अंतरराष्ट्रीय गाइड के हिसाब से लगभग"); A=lambda x,i:kg(x,i)
    en=f"{'You gave' if p['past'] else 'You plan'} {A(p['kg'],0)}"+("" if ac==1 else f" on {g(ac)} acres, so {A(ka,0)} for 1 acre")+f". {bk[0]} {A(part,0)} for 1 acre at one time, and {A(tot,0)} in the whole season, in {n} parts. "
    hi=f"{'आपने' if p['past'] else 'आप'} {A(p['kg'],1)} {'डाला' if p['past'] else 'डालना चाहते हैं'}"+("" if ac==1 else f", {g(ac)} एकड़ में, यानी 1 एकड़ में {A(ka,1)}")+f"। {bk[1]} एक बार में 1 एकड़ में {A(part,1)}, और पूरी फ़सल में {A(tot,1)}, {n} हिस्सों में। "
    if ka>part*1.25:
        if ka>tot*1.1: en+="Yours is more than the whole season's amount. "; hi+="आपका यूरिया पूरी फ़सल की मात्रा से भी ज़्यादा है। "
        else: en+="So this is too much for one time. "; hi+="यानी एक बार के लिए यह ज़्यादा है। "
        en+="What can happen: first the crop looks very green and soft. Then insects come, and diseases like blast, sheath blight and bacterial blight spread faster. Later the plants can fall over, and in the end you get less grain. "
        hi+="इससे क्या हो सकता है: पहले फ़सल बहुत हरी और नरम दिखेगी। फिर कीड़े आएँगे, और ब्लास्ट, शीथ ब्लाइट और झुलसा जैसे रोग जल्दी फैलेंगे। बाद में फ़सल गिर सकती है, और आख़िर में दाना कम मिलेगा। "
        if p["past"]: en+="What to do: give no more urea now. Look for spots and insects every week, and check the leaf colour before you give any more."; hi+="क्या करें: अब और यूरिया न डालें। हर हफ़्ते धब्बे और कीड़े देखें, और आगे डालने से पहले पत्तों का रंग देखें।"
        else: en+=f"What to do: give only {A(part*ac,0)} "+("for your field " if ac!=1 else "")+"at one time."; hi+=f"क्या करें: एक बार में "+("अपने खेत में " if ac!=1 else "")+f"सिर्फ़ {A(part*ac,1)} डालें।"
    elif ka<part*.7: en+="This is less than the book says. With too little, the old leaves turn pale yellow and the plants stay small."; hi+="यह किताब से कम है। कम यूरिया से पुराने पत्ते हल्के पीले हो जाते हैं और पौधे छोटे रह जाते हैं।"
    else: en+="So this is about right for one time."; hi+="यानी एक बार के लिए यह लगभग सही है।"
    if loc and not p["past"] and ka<=part*1.25:
        x=urea(f,place)
        if x["kind"]=="answer" and re.search(r"^(Do not|It is day)",x["en"]): en+=" But not today. "+x["en"]; hi+=" पर आज नहीं। "+x["hi"]
    S=("too","ok","low")[0 if ka>part*1.25 else 2 if ka<part*.7 else 1]; tl=dict(too=("Too much for one time","एक बार के लिए ज़्यादा"),ok=("About right for one time","एक बार के लिए लगभग सही"),low=("Less than the book says","किताब से कम"))[S]
    wait=re.search(r"But not today\. ([^.]+\.)",en); w2=re.search(r"पर आज नहीं। ([^।]+।)",hi)
    if wait: tl=("The amount is right, but not today","मात्रा सही है, पर आज नहीं")
    def cc(h):
        fl=f" ({g(ac)} "+("acre)","एकड़)")[h]
        c=dict(tag=(("Punjab book","पंजाब की किताब") if loc else ("International guide","अंतरराष्ट्रीय गाइड"))[h],title=tl[h],tone="" if S=="ok" else "warn",cmp=[[(("You gave","आपने डाला") if p["past"] else ("Your plan","आप डालेंगे"))[h]+fl,A(p["kg"],h),p["kg"],"bad" if S=="too" else ""],[("Right for one time","एक बार में सही")[h]+fl,A(part*ac,h),part*ac,"good"],[("Whole season","पूरी फ़सल")[h]+fl,A(tot*ac,h) if loc else K.rng(K.intl(ac)["tot"],h),tot*ac,""]],secs=[])
        if S=="too":
            c["chain"]=[("What can happen","क्या हो सकता है")[h],[(("Crop very green and soft","फ़सल बहुत हरी और नरम"),("Insects come","कीड़े आते हैं"),("Blast, sheath blight, bacterial blight spread","ब्लास्ट, शीथ ब्लाइट, झुलसा फैलते हैं"),("The crop falls over, less grain","फ़सल गिरती है, दाना कम"))[z][h] for z in range(4)]]
            c["secs"]=[[("What to do","क्या करें")[h],"good",[("Give no more urea now.","अब और यूरिया न डालें।")[h],("Look for spots and insects every week.","हर हफ़्ते धब्बे और कीड़े देखें।")[h],("Check the leaf colour before you give any more.","आगे डालने से पहले पत्तों का रंग देखें।")[h]] if p["past"] else [(f"Give only {A(part*ac,0)} at one time.",f"एक बार में सिर्फ़ {A(part*ac,1)} डालें।")[h]]]]
        elif S=="low": c["pts"]=[("With too little, the old leaves turn pale yellow and the plants stay small.","कम यूरिया से पुराने पत्ते हल्के पीले हो जाते हैं और पौधे छोटे रह जाते हैं।")[h]]
        if wait and w2: c["pts"]=[(wait[1],w2[1])[h]]
        return c
    return out(st,f,t,lg,en,hi,["plan"],PAU+", p.10, 17-18, 22; "+Y.I if loc else K.ISRC,None,mode,wording,card=dict(en=cc(0),hi=cc(1)))
MED=r"dawa|dawai|medicine|spray|दवा|छिड़क|pesticide|chemical"
def reply(t,st,place,mode="online",field=None,wording=True,und=None,photo=None):
    pl=place_in(t) if not place or (st or {}).get("asked")=="place" else None
    if pl:
        place=pl
        if (st or {}).get("asked")=="place" and st.get("topic") in LABEL and len(t.split())<7: t="#"+st["topic"]
    r=None; via="offline"
    if mode=="ai":
        try: r=online(t,st,place,field,wording,photo); via="online"
        except Exception as x: print("online AI:",repr(x)[:160],flush=True)
    r=r or reply2(t,st,place,"offline",field,wording,und,photo); r["place"]=place; r["via"]=via
    many=lambda o:re.sub(r"(?<![\d.])(?!1 )(\d+(?:\.\d+)?) acre\b(?! field)",r"\1 acres",o) if isinstance(o,str) else {k:many(v) for k,v in o.items()} if isinstance(o,dict) else [many(v) for v in o] if isinstance(o,(list,tuple)) else o
    r["en"]=many(r["en"]); r["card"]=dict(r["card"],en=many(r["card"]["en"])) if r.get("card") else None
    if r["state"].get("lang")=="en": r["text"]=many(r["text"]); r["plain"]=many(r["plain"])
    if r["state"].get("lang")=="roman" and r.get("also"): from letters import letters; r["also"]=[dict(q,label=letters(q["label"])) for q in r["also"]]
    if r["state"].get("lang")=="roman" and wording and r["topics"][0] not in("poison","distress") and "f" not in (r.get("card") or {}):
        x=dict(c=(r.get("card") or {}).get("hi"),m=[q["label"] for q in r.get("maybe") or []],t=K.cut(r["plain"]))
        y=K.roman(x)
        r["text"]=" ".join(y["t"]); r["maybe"]=[dict(q,label=b) for q,b in zip(r.get("maybe") or [],y["m"])] or None
        if r.get("card"): r["card"]=dict(en=r["card"]["en"],hi=r["card"]["hi"],f=y["c"])
    return r
def online(t,st,place,field,wording,photo):   # the AI says what it is about; None = the ordinary way is right
    st=dict(st or {}); s=t.lower()
    if t.startswith("#") or rules(t) in("poison","distress") or named(t) or read_plan(t): return None
    if plain(t): return None
    if st.get("asked") and answers(t,st) and len(t.split())<6: return None
    import mind; ids=mind.read(t,st,llm,BIG); k=ids[0] if ids else "other"
    if k in("answer","hello","thanks"): return None
    f=dict(st.get("facts") or {}); f.update({a:b for a,b in (field or {}).items() if b not in(None,"")}); new=facts_rules(t); lg=lg_of(t,st); A=(place,lg,"offline",wording)
    if k[:2]=="c_": return reply2("#"+k,st,place,"offline",field,wording,None,photo) if st.get("story") else None
    for x in("story","plan","asked","topic"): st[x]=None
    core1=lambda q:core(t,st,place,"offline",field,wording,dict(topics=[q],score=1,facts=new),photo)
    f.update({a:b for a,b in new.items() if a!="bigha"})
    if k in Y.FORK: _,(en,hi),ks=Y.FORK[k]; return choose(ks,t,st,f,*A,en=en,hi=hi)
    if k=="disease": return where(t,st,f,lg,"offline",wording)
    P=[i for i in ids if i in Y.KEYS() and Y.prob(i,place)]
    if k in P:   # never one guess from the AI alone: the farmer compares photos
        b,sure=top1(t)
        if sure and b==k: return begin(k,t,st,f,*A)
        import index; P+=[q for q,p in list(index.rank(t).items())[:4] if q in Y.KEYS() and q not in P and p>.08 and Y.prob(q,place)]
        if len(P)==1: P+=[q for q in index.rank(t) if q in Y.KEYS() and q not in P and Y.prob(q,place)][:2]
        return choose(P[:6],t,st,f,*A)
    return core1(k)
def plain(t):   # short and clear: the index is better at these than the AI (measured 27 Dec 2026)
    import index; p=next(iter(index.rank(t).values())); n=len(t.split())
    if n<=14 and p>=.95: return True
    if n>9: return False
    if rules(t) or any(re.search(v[0],t.lower()) for v in Y.FORK.values()) and not re.search(SEES,t.lower()): return True
    return p>=.8
def answers(t,st):   # does the message answer the question we just asked?
    new=facts_rules(t,st["asked"]); new.pop("bigha",None)
    if len(t.split())>3 and re.search(r"\bkitn|कितन|how much|how many|\bkab\b|कब |\bwhen\b|कौन ?सी? |\bkaun|\bwhich",t.lower()): return False
    return bool(new) or len(t.split())<3 or bool(re.search(r"pata nah|पता नह|don.?t know|not sure|malu?o?m nah|मालूम नह|नहीं पता|nahi pata|^\W*(ha+n?|yes|no|nahi|हाँ|हां|नहीं|जी)\b",t.lower()))
def reply2(t,st,place,mode="online",field=None,wording=True,und=None,photo=None):
    st=dict(st or {}); f=dict(st.get("facts") or {}); f.update({k:v for k,v in (field or {}).items() if v not in(None,"")})
    a=(place,); story=st.get("story"); lg=lg_of(t,st); K=(place,lg,mode,wording); tap=re.match(r"#([pwsc])_([\w-]+)$",t); r0=rules(t); s=t.lower()
    go=lambda:core(t,{**st,"story":None,"plan":None},place,mode,field,wording,und,photo)
    if r0 in("poison","distress"): return go()
    if st.get("asked") and t[:1]!="#" and not answers(t,st):   # a new question instead of an answer: forget what we asked
        for x in("asked","topic","plan"): st[x]=None
    if tap:
        k,x=tap[1],tap[2]
        if k=="p":
            ks=[q for q in Y.KEYS() if q.replace("-","_") in x.split("-") and Y.prob(q,place)]
            if ks:
                import index; q=next((b for a,b in reversed(st.get("talk",[])) if a=="Farmer" and b[:1]!="#"),""); I=index.rank(q) if q else {}; ks.sort(key=lambda z:-I.get(z,0))
                o=begin(ks[0],t,st,f,*K); o["also"]=[dict(id="p_"+z.replace("-","_"),label=PX.SHORT[z][lg!="en"],en=PX.SHORT[z][0],pic=(PX.of(z) or [None])[0]) for z in ks[1:4]] or None; return o
        if k=="w":
            z=next((q for q in Y.TAP if q[0]==x),None)
            if not z: return where(t,st,f,lg,mode,wording)
            return out(st,f,t,lg,"What do you see?","क्या दिख रहा है?",["sign"],"",[(f"s_{x}_{i}",n) for i,(n,_) in enumerate(z[2])]+[("w_all",NONE)],mode,wording)
        if k=="s":
            L=[next(z for z in Y.TAP if z[0]==y.rsplit("_",1)[0])[2][int(y.rsplit("_",1)[1])][1] for y in x.split("-")]   # several signs: first the problems that show most of them
            n={}
            for l in L:
                for y in l: n[y]=n.get(y,0)+1
            ks=list(dict.fromkeys(l[i] for i in range(max(map(len,L))) for l in L if i<len(l)))
            return choose(sorted(ks,key=lambda y:-n[y]),t,st,f,*K)
        if k=="c" and story:
            C=[c for c in Y.prob(story["k"],place)["causes"] if c[0] in x.split("-")]
            if len(C)>1: return several(C,t,st,f,*K)
            c=next((c for c in Y.prob(story["k"],place)["causes"] if c[0]==x),None)
            if c or x=="skip": return solve(c,t,st,f,*K)
            st["story"]={**story,"step":"tell"}
            return out(st,f,t,lg,"All right. Then tell me in your own words: what did you do in the field in the last 3 weeks? Urea, water, spray?","ठीक है। तो अपने शब्दों में बताइए: पिछले 3 हफ़्तों में खेत में क्या-क्या किया? यूरिया, पानी, दवा?",[story["k"]],"",[("c_skip",DUNNO)],mode,wording)
    if t=="#disease": return where(t,st,f,lg,mode,wording)
    if t=="#insect": _,(en,hi),ks=Y.FORK["insect"]; return choose(ks,t,st,f,*K,en=en,hi=hi)
    if t.startswith("#"): return go()
    if not story or not Y.cause_of(t,story["k"],place):
        # a plan, or the answer to our question about it
        if st.get("plan") and st.get("asked"):
            new=facts_rules(t,st["asked"]); new.pop("bigha",None)
            if new: f.update(new); return plan(st["plan"],t,st,f,*K)
        if (p:=read_plan(t)) and not re.search(r"rain|barish|बारिश",s) and not named(t):
            new=facts_rules(t); new.pop("bigha",None); new.pop("dap",None)
            if p["per"]: new.pop("acres",None)
            f.update(new); return plan(p,t,st,f,*K)
    if re.search(r"^\W*(thank|thanks|shukriya|dhanyava+d|dhanyawad|शुक्रिया|धन्यवाद|namaste|नमस्ते|hello|sat ?sri)",s) and len(t.split())<5: return go()
    if story:   # we asked for the cause: what do the farmer's words mean?
        p=Y.prob(story["k"],place); ids=story["c"]; m=Y.cause_of(t,story["k"],place)
        nk=named(t)
        if m not in ids: m=None
        if not m and nk and nk!=story["k"] and nk in Y.KEYS(): return begin(nk,t,st,f,*K)
        if not m and re.search(MED,s) and re.search(r"kaun|kon|which|what|कौन|कितन|kitn",s): return go()
        if not m:
            if re.search(r"pata nahi|पता नहीं|don.?t know|maloom nahi|मालूम नहीं|ilaj|इलाज|kya karu|क्या करूँ",s): m="does_not_know"
            elif re.search(r"^\W*(nahi|nahin|no|none|नहीं|koi nahi|कोई नहीं|inme? ?se|इनमें से)",s): m="none_of_these"
            else:
                o=set(re.findall(r"\w{4,}",s)); best=max(((len(o&set(re.findall(r"\w{4,}",(c[1][0]+" "+c[1][1]).lower()))),c[0]) for c in p["causes"]),default=(0,""))
                u=understand_offline(t,{}); new=u["score"]>=.6 and u["topics"][0] not in(story["k"],"thanks","urea","water")
                import index; I=[q for q in list(index.rank(t))[:4]]; new=new or bool(re.search(SEES,s)) and story["k"] not in I and len(t.split())>2
                m=best[1] if best[0]>=2 else "new_question" if new or re.search(r"\?|kitn|कितन|\bkab\b|कब |how much|when ",s) else "none_of_these"
        c=next((c for c in p["causes"] if c[0]==m),None)
        if c or m=="does_not_know": return solve(c,t,st,f,*K)
        if m=="none_of_these":
            if story["step"]=="tell": return solve(None,t,st,f,*K,save=photo or True)
            return reply("#c_none",st,place,mode,field,wording)
        st["story"]=None
    fine=not re.search(CROPS,s) or re.search(RICE,s); k=named(t); why_var=re.search(r"variety|kism|resist|किस्म",s)
    if fine and k and k in Y.KEYS() and Y.prob(k,place) and (k=="herbicidetoxicity" or not re.search(MED,s)) and not why_var:
        new=facts_rules(t); new.pop("bigha",None); f.update(new); b,sure=top1(t,.6)
        if sure and b!=k and Y.prob(b,place) and not st.get("asked") and len(t.split())>5: return choose([b,k],t,st,f,*K)   # the name and the index disagree: ask
        return begin(k,t,st,f,*K)
    if fine and not k and not re.search(MED,s) and not st.get("asked"):
        for q,(rx,(en,hi),ks) in Y.FORK.items():
            if re.search(rx,s) and not re.search(SEES,s) and not top1(t)[1]: return choose(ks,t,st,f,*K,en=en,hi=hi)
    if fine and not st.get("asked") and re.search(WHATIS+"|"+GENERAL,s) and not re.search(SEES,s) and not re.search(MED,s): return where(t,st,f,lg,mode,wording)
    u=und or understand_offline(t,st); tp=u["topics"][0]; new=dict(u["facts"]); new.pop("bigha",None)
    if tp in("insect","disease") and not u.get("maybe") and not st.get("asked"):
        if tp=="disease": return where(t,st,f,lg,mode,wording)
        _,(en,hi),ks=Y.FORK["insect"]; return choose(ks,t,st,f,*K,en=en,hi=hi)
    if st.get("asked")=="leaf" and new.get("leaf") or tp=="yellow" and new.get("leaf"):
        f.update(new); st["asked"]=None
        if new["leaf"]=="new": return begin("iron",t,st,f,*K,False)
        return choose(["zinc","nitrogendeficiency","potassiumdeficiency"] if new["leaf"]=="old" else ["nitrogendeficiency","drought","tungro","rootweevil"],t,st,f,*K)
    if fine and not k and not r0 and not st.get("asked") and (not re.search(MED+r"|\?|\bkitn|कितन|how m",s) and pm(t,place)>.85 or top1(t)==("herbicidetoxicity",True) or not re.search(MED+r"|urea|यूरिया|\bkitn|कितन|how much|how many|how old|\bkab\b|कब |when |kaise|कैसे|how to|motor|मोटर",s)):
        sure,ks=find(t,place)
        if sure: f.update(new); return begin(ks[0],t,st,f,*K)
        if ks and not(tp=="yellow" and u["score"]>=.3): f.update(new); return choose(ks,t,st,f,*K)
    if tp in Y.S and not u.get("maybe") and Y.prob(tp,place) and not st.get("asked"): f.update(new); return begin(tp,t,st,f,*K,False)
    r=core(t,{**st,"story":None,"plan":None},place,mode,field,wording,u,photo)
    if r["topics"]==["?"] and not st.get("asked"): r["maybe"]=(r["maybe"] or [])[:3]+[dict(id="w_all",en="Something is wrong with my crop",label="फ़सल में कोई ख़राबी है" if lg!="en" else "Something is wrong with my crop")]
    return r
