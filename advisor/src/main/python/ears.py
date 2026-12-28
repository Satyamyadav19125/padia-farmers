# What happens to the words after the offline voice wrote them down (from voice/listen.py)
import re
from numbers_hi import digits
FIX=[(r"रो पा?ता","रोपाता"),(r"रोप आ जाता","रोपा जाता"),(r"फूल को भी","फूलगोभी"),(r"धन(?= (में|की|का|के|को) )","धान"),(r"खर पतवार","खरपतवार"),(r"बोबाई|बोवाई","बुवाई"),(r"(?<!\S)(खद|कार|काद)(?= (डाल|डालें|कितन|कब|दे))","खाद")]   # words it often splits or mishears
def fix(t):
    for a,b in FIX: t=re.sub(a,b,t)
    return t
def tidy(t): return digits(fix(t))
