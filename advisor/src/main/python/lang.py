# Which language was spoken? The Hindi model writes English speech as Hindi letters, so both models listen and this decides whose words are real words.
# Learned from 174 English (Indian speakers) and 150 Hindi (farmers) recordings, 27 Dec 2026: English 170 of 174, Hindi 148 of 150.
# Word lists: wordfreq (CC BY-SA 4.0) and our own rice phrases.
import re,math,os
_v={}
def lists():
    if not _v:
        with open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"words.txt"),encoding="utf-8") as f: _v["en"]=set(f.readline().split()); _v["hi"]=set(f.readline().split())
    return _v["en"],_v["hi"]
W=(-5.87,4.54,2.86,1.38,-.82); AT=.6
HINDI=re.compile(r"(?<!\S)(धान|खेत|कब|कैसे|कितना|कितनी|कितने|कौन|क्या|क्यों|में|की|का|के|को|से|नहीं|है|हैं|करें|डालें|डालूँ|डालूं|जाता|गया|गई|रहा|रही|रहे|मेरे|मेरी|मेरा)(?!\S)")
def share(ws,L): return sum(len(w) for w in ws if w in L)/max(1,sum(map(len,ws)))
def maybe(hi,sec):   # is it worth letting the English model listen too?
    w=hi.replace("\u093c","").split(); return not w or len("".join(w))/max(.5,sec)<5 or len(HINDI.findall(hi))/len(w)<.3
def english(hi,en):
    E,H=lists(); h=hi.replace("\u093c","").split(); e=re.findall(r"[a-z']+",en.lower()); a,b=sum(map(len,h)),sum(map(len,e))
    if not e: return False
    if len(HINDI.findall(hi))>=3 and len(HINDI.findall(hi))/len(h)>=.4: return False
    x=(share(h,H),share(e,E),max(-1.5,min(1.5,math.log((b+3)/(a+3)))),min(1,sum(w in E for w in e)/6) if len(e)<6 else 1,1)
    return 1/(1+math.exp(-sum(p*q for p,q in zip(W,x))))>AT
