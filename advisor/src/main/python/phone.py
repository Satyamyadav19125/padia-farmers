# The advisor inside the Android app. Kotlin calls start() once and then call(). Same engine and answers as the test page, no internet.
import json, os, base64, datetime, re
import engine as e, ears, lang, say
LETTERS = re.compile(r"[a-zA-Z\u0900-\u097F]"); HOME = "."
def start(files):
    global HOME; HOME = files; e.HERE = files; e.reply("नमस्ते", {}, "Punjab"); return "ok"
def about(t):
    k = e.reply(t, {}, "Punjab")["topics"][0]; n = (e.Y.prob(k, "Punjab") or {}).get("name", ("",))[0] if k in e.Y.KEYS() else e.LABEL.get(k, ("", ""))[1]
    return f"(Question about: {n})" if n else "(English needs the internet)"
def call(what, body):
    d = json.loads(body); r = {}
    if what == "english": r = dict(en=about(str(d.get("text", "")).strip()))
    elif what == "wrong":
        with open(os.path.join(HOME, "marked wrong.jsonl"), "a", encoding="utf-8") as f: f.write(json.dumps(dict(when=datetime.datetime.now().isoformat(timespec="minutes"), **{k: str(d.get(k, ""))[:900] for k in ("ask", "answer", "place", "topics")}), ensure_ascii=False) + "\n")
    elif what == "ask":
        t = str(d.get("text", ""))[:500].strip(); pic = base64.b64decode(d["photo"]) if d.get("photo") else None; name = datetime.datetime.now().strftime("%Y%m%d-%H%M%S-%f.jpg") if pic else None
        r = e.reply(t, d.get("state"), str(d.get("place") or ""), field=d.get("field"), photo=name, mode="offline")
        if pic and r.get("saved"):
            os.makedirs(os.path.join(HOME, "photos for expert"), exist_ok=True)
            with open(os.path.join(HOME, "photos for expert", name), "wb") as f: f.write(pic)
        r["hindi"] = t[0] != "#" and e.lang(t) != "en" and len(LETTERS.findall(t)) > 3
    return json.dumps(r, ensure_ascii=False)
def maybe(t, sec): return lang.maybe(t, sec)
def english(t, e): return lang.english(t, e)
def speakable(t, hi): return json.dumps([[p, say.say(p, hi)] for p in say.parts(t)], ensure_ascii=False)
def tidy(t): return ears.tidy(t)
