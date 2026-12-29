package earth.padiahorizon.farmer

import android.Manifest.permission.*
import android.annotation.SuppressLint
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.location.*
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT as FULL
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.widget.*
import androidx.activity.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.view.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

/** Padia Farmers: WELCOME, HOME, then FORM (pre-enrollment), ADVISOR and JOIN (project enrollment). Padia Horizon: LOGIN, SIGNUP, PASS, ROLE, TEAM, FARMER, ENR, SENT, STOPPED. */
enum class Screen { HOME, ADVISOR, JOIN, PROFILE, EDIT, MEASURE, CAMERA, CHECK, PLACE, WELCOME, LOGIN, SIGNUP, PASS, ROLE, PROJECT, FORM, REVIEW, TRAIN, TEAM, FARMER, ENR, SENT, STOPPED, PROJ, PQ, PDONE, YEARS, SEASONS, WEB, FARMERS, ANSWERS }
/** The pages of the six steps of the project enrollment. PROJ: the parts of a mother section (KYC, baseline survey, measurement). FARMERS: all forms filled on this phone. ANSWERS: one of them. PQ: questions. PDONE: the answers. WEB: the training site. */
internal val STEPS = setOf(Screen.PROJ, Screen.PQ, Screen.PDONE, Screen.YEARS, Screen.SEASONS, Screen.WEB, Screen.FARMERS, Screen.ANSWERS)

private const val LINE = .55f   // where the water line sits on the camera screen, from the top

/** The yellow water line. On the photo it can be moved with a finger. */
class LineView(c: android.content.Context, color: Int) : View(c) {
    var at = LINE; set(v) { field = v; invalidate() }
    var moved: ((Float) -> Unit)? = null; var dropped: (() -> Unit)? = null
    private val d = resources.displayMetrics.density; private val fill = Paint(1).apply { this.color = color; strokeWidth = 4 * d }; private val edge = Paint(1).apply { this.color = Color.BLACK; strokeWidth = 7 * d }
    override fun onDraw(c: Canvas) { val y = at * height; c.drawLine(0f, y, width.toFloat(), y, edge); c.drawLine(0f, y, width.toFloat(), y, fill); if (moved != null) { c.drawCircle(width - 26 * d, y, 17 * d, edge); c.drawCircle(width - 26 * d, y, 15 * d, fill) } }
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { val f = moved ?: return false
        if (e.action == MotionEvent.ACTION_DOWN) { if (abs(e.y - at * height) > 48 * d) return false; parent.requestDisallowInterceptTouchEvent(true) }
        at = (e.y / height).coerceIn(.02f, .98f); f(at); if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) post { dropped?.invoke() }; return true }
}

private val TEAM = BuildConfig.TEAM
private val CALM = setOf(Screen.PROJECT)   // one sentence, one button
private val OPEN = setOf(Screen.WELCOME, Screen.LOGIN, Screen.SIGNUP, Screen.ROLE)   // pages that lie on the big photo

class MainActivity : ComponentActivity() {
    internal val ink = Color.parseColor("#17231d"); internal val good = Color.parseColor("#1d7a4c"); internal val bad = Color.parseColor("#b8321c")
    internal val water = Color.parseColor("#3f93bd"); internal val pale = Color.parseColor("#dcecf3"); internal val sky = TEAM; internal var photoLogin = false; internal val flat get() = TEAM && !photoLogin; internal var base = Screen.PROJECT; internal val soft get() = if (sky) Color.argb(190, 255, 255, 255) else pale; internal val edge get() = if (sky) Color.parseColor("#6b8799") else ink
    internal val gold = Color.parseColor("#f0b557"); internal val mint = Color.parseColor("#cfe8d8")
    internal lateinit var store: Store; internal lateinit var root: FrameLayout; internal lateinit var behind: ImageView; internal var logo: LogoView? = null
    internal var at = Screen.HOME; internal var one: Q = LAND; internal var ret = Screen.HOME; internal var doc: Q? = null; internal var from = Screen.HOME; internal var wantCam = false; internal var walking = false; internal var field: FieldView? = null; internal var start: Location? = null; internal var tts: TextToSpeech? = null; internal var number: Int? = null; internal var shot: File? = null; internal var taken = 0L; 
    internal var line = LINE; internal var scale: Scale? = null; internal var reading = false; internal var typed = false; internal val worker = java.util.concurrent.Executors.newSingleThreadExecutor(); internal val net = java.util.concurrent.Executors.newSingleThreadExecutor(); internal var talking = false; internal var hearing = false; internal var online = true; internal var placeChanged: (() -> Unit)? = null; internal var asked = false
    internal var place: Location? = null; internal var sheet: View? = null; internal var advisor: View? = null
    internal val gps = object : LocationListener { override fun onLocationChanged(l: Location) { if (!mock(l)) { place = l; placeChanged?.invoke() } }
        override fun onProviderDisabled(p: String) { placeChanged?.invoke() }; override fun onProviderEnabled(p: String) { placeChanged?.invoke() }
        @Deprecated("Needed on old phones") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {} }
    internal val permit = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (!wantCam) { if (at == Screen.PLACE) go(at) else if (at == Screen.PQ && wantWalk && has(ACCESS_FINE_LOCATION)) { wantWalk = false; closeHelp(); walkNow?.invoke() } else { redraw(); if (wantWalk) { wantWalk = false; if (has(ACCESS_FINE_LOCATION)) walkNow?.invoke() } } } else { wantCam = false; if (has(CAMERA)) go(Screen.CAMERA) else help(w("The app needs the camera to take the photo. Allow the camera in your phone’s settings.", "फ़ोटो के लिए ऐप को कैमरा चाहिए। फ़ोन की सेटिंग में कैमरे की इजाज़त दीजिए।")) } }

    private var allowed: ((Boolean) -> Unit)? = null; internal var picked: ((android.net.Uri?) -> Unit)? = null; internal var taken1: ((Boolean) -> Unit)? = null
    private val ask1 = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed?.invoke(it); allowed = null }
    internal val pick = registerForActivityResult(ActivityResultContracts.GetContent()) { picked?.invoke(it); picked = null }; internal val take = registerForActivityResult(ActivityResultContracts.TakePicture()) { taken1?.invoke(it); taken1 = null }
    /** Asks for one permission, if it is not given yet. */
    internal fun allow(p: String, then: (Boolean) -> Unit) { if (has(p)) then(true) else { allowed = then; ask1.launch(p) } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); if (!TEAM) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)   // no screenshots and no screen recording, and no picture of the page in the list of open apps
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        store = Store(this); root = FrameLayout(this); behind = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        val base = FrameLayout(this).apply { setBackgroundColor(Color.WHITE); addView(behind, FrameLayout.LayoutParams(FULL, FULL)); addView(root, FrameLayout.LayoutParams(FULL, FULL)) }; setContentView(base)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, i -> val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.displayCutout()); v.setPadding(s.left, s.top, s.right, s.bottom); i }
        photoLogin = TEAM && choice(); hindi = store.hi; onBackPressedDispatcher.addCallback(this) { if (sheet != null) closeHelp() else goBack() }
        if (BuildConfig.DEMO && b == null) demo() else if (!TEAM) store.open(store.now); go(first())
        if (b == null) { val bars = WindowCompat.getInsetsController(window, base); bars.isAppearanceLightStatusBars = !TEAM; bars.isAppearanceLightNavigationBars = !TEAM; root.alpha = 0f; var s: View? = null
            s = Splash(this, getColor(R.color.gold), if (TEAM) Color.WHITE else good2, if (TEAM) ink else good2, sea, if (TEAM) "Horizon" else "Farmers", { logo }) { logo?.visibility = View.VISIBLE; root.animate().alpha(1f).setDuration(280).withEndAction { base.removeView(s) }; bars.isAppearanceLightStatusBars = true; bars.isAppearanceLightNavigationBars = true }
            logo?.visibility = View.INVISIBLE; base.addView(s, FrameLayout.LayoutParams(FULL, FULL)) }
    }
    /** The steps of the project enrollment have more on one page, so everything there is a little smaller. */
    internal val slim get() = at in STEPS
    internal val good2 = Color.parseColor("#1c8a4f"); internal val sea = Color.parseColor("#3fa6d3")
    /** The demo app: a random number that belongs to nobody (Indian mobile numbers never start with 5), and no form is open. The filled forms stay (Field.kt), with their photos. */
    private fun demo() { val stay = store.forget(); File(filesDir, "photos").listFiles()?.forEach { if (it.name !in stay) it.delete() }; other(); store.put("phone", "55${(10000000..99999999).random()}") }
    /** Another farmer: nothing of the one before stays on the pages. */
    internal fun other() { typing = false; scan = null; heard.clear(); formStep = 0; advisorClose() }
    /** The icon was tapped while the app was still open: the demo starts again. Coming back another way (after a message, a call, the camera) goes on where it was. */
    override fun onNewIntent(i: android.content.Intent) { super.onNewIntent(i); if (BuildConfig.DEMO && i.action == android.content.Intent.ACTION_MAIN) { closeHelp(); demo(); go(Screen.WELCOME) } }
    internal fun first() = if (TEAM) (if (store.me.isEmpty()) Screen.LOGIN else if (store.role.isEmpty()) Screen.ROLE else Screen.PROJECT) else if (store.status != Status.NEW) Screen.HOME else Screen.WELCOME
    /** The sign-in choice under the phone in the browser: sky or photo. A real phone never has it, so it shows the sky. */
    internal fun choice() = runCatching { Settings.Global.getString(contentResolver, "padia_background") }.getOrNull() == "photo"
    internal val watch = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) { override fun onChange(self: Boolean) { if (photoLogin != choice()) { photoLogin = choice(); if (at in OPEN) go(at) } } }
    internal fun motion() = getSystemService(android.hardware.SensorManager::class.java)
    override fun onStop() { super.onStop(); deaf(); if (at == Screen.PQ) closeHelp(); if (at == Screen.ADVISOR) advisorQuiet(); if (TEAM) { Lean.stop(motion()); contentResolver.unregisterContentObserver(watch) }; hush(); stopGps() }
    override fun onDestroy() { super.onDestroy(); advisorClose(); trainer?.takeIf { it.act === this }?.let { it.web.destroy(); trainer = null }; worker.shutdown(); net.shutdown(); tts?.shutdown() }
    override fun onStart() { super.onStart(); listen(); if (TEAM) { Lean.start(motion()); contentResolver.registerContentObserver(Settings.Global.getUriFor("padia_background"), false, watch); watch.onChange(false) }; if (walking || at == Screen.PQ && placeChanged != null) startGps() else if (at == Screen.PLACE) go(at) else if (at == Screen.CAMERA || at == Screen.CHECK) startGps() else if (at == Screen.ADVISOR) go(at) else if (at == Screen.HOME || at == Screen.JOIN || at == Screen.PROFILE) { if (sheet == null) { store.load(); go(at) } } else if (at == Screen.MEASURE || at == Screen.TEAM || at == Screen.PROJECT) go(at) }

    internal fun goBack() { hush(); when (at) {
        Screen.FORM -> if (formStep > 0) { formStep--; go(at) } else go(Screen.HOME)
        Screen.TRAIN -> if (lesson > 0) { lesson--; go(at) } else go(Screen.JOIN)
        Screen.WEB -> trainingBack(); Screen.PROJ -> go(Screen.JOIN); Screen.PQ, Screen.PDONE, Screen.YEARS, Screen.SEASONS -> sectionBack()
        Screen.ENR -> if (store.step > 0) { store.step--; go(at) } else go(if (TEAM) Screen.FARMER else Screen.JOIN)
        Screen.EDIT -> go(if (ret == Screen.ADVISOR && !mapped()) Screen.HOME else ret); Screen.SIGNUP -> go(Screen.LOGIN); Screen.PASS, Screen.TEAM -> go(Screen.PROJECT); Screen.PROFILE, Screen.MEASURE -> go(Screen.JOIN); Screen.ADVISOR -> advisorBack(); Screen.REVIEW, Screen.JOIN -> go(Screen.HOME); Screen.FARMERS -> go(first()); Screen.ANSWERS -> go(Screen.FARMERS); Screen.FARMER, Screen.SENT, Screen.STOPPED -> go(if (TEAM) base else Screen.JOIN)
        Screen.CAMERA -> go(if (doc != null) from else Screen.MEASURE); Screen.CHECK -> go(Screen.CAMERA); Screen.PLACE -> go(Screen.CHECK); else -> leave() } }
    /** Back on the first page stays in the app; the Home button of the phone leaves it. */
    private fun leave() {}
    internal fun due() = due(store.readings, System.currentTimeMillis())
    internal fun has(p: String) = ContextCompat.checkSelfPermission(this, p) == PERMISSION_GRANTED

    internal fun go(to: Screen) { if (!TEAM && to != Screen.FARMERS) cleanGone()
        if (at == Screen.CAMERA && to != Screen.CAMERA) { ProcessCameraProvider.getInstance(this).let { f -> f.addListener({ if (at != Screen.CAMERA) f.get().unbindAll() }, ContextCompat.getMainExecutor(this)) }; if (to != Screen.CHECK) stopGps() }
        placeChanged = null; walking = false; if (to != Screen.CAMERA && to != Screen.CHECK && to != Screen.PLACE) stopGps()
        if (to == Screen.CAMERA && !has(CAMERA)) { wantCam = true; return permit.launch(arrayOf(CAMERA, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)) }
        val moved = at != to; if (at == Screen.ADVISOR && moved) advisorQuiet(); hush(); at = to; closeHelp(); root.removeAllViews()
        root.background = if (to == Screen.ADVISOR) GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xffcfe6f1.toInt(), 0xffcfe6f1.toInt(), Color.WHITE)) else null
        currentFocus?.let { WindowCompat.getInsetsController(window, it).hide(WindowInsetsCompat.Type.ime()) }
        if (to == Screen.CAMERA) { behind.setImageDrawable(null); logo = null; camera() } else if (to == Screen.ADVISOR) { behind.setImageDrawable(null); logo = null; root.addView(advisorPage(), FrameLayout.LayoutParams(FULL, FULL)) } else if (to == Screen.WEB) { behind.setImageDrawable(null); logo = null; trainingPage() } else {
            val open = to in OPEN; val asks = to == Screen.FORM; val reg = asks || to == Screen.HOME; logo = null; val q = FORM[formStep]; val low = resources.configuration.screenHeightDp < 760; val high = if (!asks) (if (low) 72 else 150) else 150
            val photo = when { open -> if (flat) 0 else if (TEAM) R.drawable.bg_team else R.drawable.bg_farmer; asks -> above(q.id); reg -> R.drawable.p_farm; else -> 0 }
            if (photo == 0) behind.setImageDrawable(if (sky) Sky() else null) else behind.setImageResource(photo)
            behind.layoutParams = FrameLayout.LayoutParams(FULL, if (open || sky) FULL else dp(high + 30) + maxOf(root.paddingTop, dp(40))); cover(if (!reg || open || sky) null else if (q.id == "other" && asks) .72f else .6f)
            val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(if (open) 14 else if (to in CALM || to in STEPS) 26 else 120)) }
            when (to) { Screen.WELCOME -> welcomePage(page); Screen.LOGIN -> login(page); Screen.SIGNUP -> signup(page); Screen.PASS -> pass(page); Screen.ROLE -> role(page); Screen.HOME -> homePage(page); Screen.PROFILE -> profilePage(page); Screen.JOIN -> joinPage(page); Screen.FORM -> askPage(page); Screen.EDIT -> if (TEAM) question(page) else askPage(page); Screen.ENR -> if (TEAM) question(page) else selfPage(page); Screen.REVIEW -> reviewPage(page); Screen.TRAIN -> trainPage(page); Screen.MEASURE -> measure(page); Screen.PLACE -> place(page); Screen.PROJ -> groupPage(page); Screen.FARMERS -> farmersPage(page); Screen.ANSWERS -> formPage(page); Screen.PQ -> questionsPage(page); Screen.PDONE -> answersPage(page); Screen.YEARS -> yearsPage(page); Screen.SEASONS -> seasonsPage(page)
                Screen.PROJECT -> project(page); Screen.TEAM -> team(page); Screen.FARMER -> farmer(page); Screen.SENT -> sent(page); Screen.STOPPED -> stopped(page); else -> check(page) }
            val all = if (!reg) page else LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                addView(onPhoto(asks), LinearLayout.LayoutParams(FULL, dp(high)))
                page.background = GradientDrawable().apply { setColor(Color.WHITE); val q = dp(26).toFloat(); cornerRadii = floatArrayOf(q, q, q, q, 0f, 0f, 0f, 0f) }; addView(page, LinearLayout.LayoutParams(FULL, 0, 1f)) }
            root.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; isFillViewport = true; addView(all) })
        }
        if (at == Screen.PROJECT || at == Screen.TEAM) base = at
        if (!TEAM) { (root.getChildAt(0) as? ScrollView)?.let { s -> if (moved && moves()) { s.alpha = .3f; s.animate().alpha(1f).setDuration(170) } }; if (at != Screen.ADVISOR && at !in STEPS && (at != Screen.CAMERA || doc == null)) helper() } else if (at !in OPEN && at !in CALM && at != Screen.PASS) helper()
    }

    /* ---------- screens ---------- */
    /** The photo at the top of each registration question. Never a photo of one of the answers: it would push the farmer to that answer. */
    internal fun above(id: String) = when (id) { "before" -> R.drawable.p_map; "water", "plant" -> R.drawable.p_data; "other" -> R.drawable.p_team; else -> R.drawable.p_farm }
    /** Fills the space with the photo. down: which part to show, 0 = top, 1 = bottom, null = the middle. */
    internal fun cover(down: Float?) { if (down == null) { behind.scaleType = ImageView.ScaleType.CENTER_CROP; return }; behind.scaleType = ImageView.ScaleType.MATRIX
        val f = { val d = behind.drawable; if (d != null && behind.width > 0) { val k = maxOf(behind.width / d.intrinsicWidth.toFloat(), behind.height / d.intrinsicHeight.toFloat()); behind.imageMatrix = Matrix().apply { setScale(k, k); postTranslate((behind.width - d.intrinsicWidth * k) / 2, (behind.height - d.intrinsicHeight * k) * down) } } }; behind.doOnNextLayout { f() }; behind.requestLayout() }
    internal fun pill() = TextView(this).apply { style(if (hindi) "English" else "हिन्दी", 16f, true); gravity = Gravity.CENTER; minHeight = dp(46); setPadding(dp(18), dp(4), dp(18), dp(4)); background = shape(Color.WHITE, 23); setOnClickListener { store.hi = !store.hi; hindi = store.hi; redraw() } }
    /** The row that lies on a photo: back on the left, listen and language on the right. */
    internal fun onPhoto(back: Boolean) = LinearLayout(this).apply { gravity = Gravity.TOP; setPadding(dp(16), dp(10), dp(16), 0)
        if (back) addView(back(Color.WHITE), LinearLayout.LayoutParams(dp(46), dp(46))); if (!TEAM && at == Screen.HOME) addView(farmersPill()); addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        if (at == Screen.FORM) addView(ImageView(context).apply { setImageResource(R.drawable.listen); scaleType = ImageView.ScaleType.CENTER; background = shape(Color.WHITE, 23); contentDescription = w("Read this page aloud", "यह पेज पढ़कर सुनाइए"); setOnClickListener { page()?.let { read(it) } } }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { rightMargin = dp(10) })
        addView(pill()) }
    /** An opening page: photo behind, the name on top, then whatever comes at the bottom. */
    internal fun LinearLayout.opening(back: Boolean, name: Boolean = true) { if (flat) { setPadding(dp(26), dp(14), dp(26), dp(26)); mark(back, 170) { pill() }; addView(View(context), LinearLayout.LayoutParams(1, 0, 1f)); return }
        setPadding(dp(14), 0, dp(14), dp(14)); addView(onPhoto(back).apply { setPadding(dp(2), dp(10), dp(2), 0) })
        if (name) { val v = LogoView(context, if (TEAM) ink else good2, sea, if (TEAM) "Horizon" else "Farmers"); v.contentDescription = if (TEAM) "Padia Horizon" else "Padia Farmers"; logo = v; addView(v, LinearLayout.LayoutParams(dp(190), dp(86)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(30) }) }
        addView(View(context), LinearLayout.LayoutParams(1, 0, 1f).apply { topMargin = dp(26) }) }
    internal fun LinearLayout.white(f: LinearLayout.() -> Unit) = addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; if (!flat) { background = if (sky) Sky(dp(26).toFloat()) else shape(Color.WHITE, 26); setPadding(dp(20), dp(14), dp(20), dp(18)) }; f() })
    internal fun LinearLayout.link(t: String, f: () -> Unit) = addView(TextView(context).apply { style(t, 18f, true, Color.parseColor("#14506f")); gravity = Gravity.CENTER; minHeight = dp(50); setOnClickListener { f() } }, wide(4))
    internal fun LinearLayout.secret(t: String): EditText { val e = field(t, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD, 64); e.typeface = Typeface.DEFAULT; val i = indexOfChild(e); val l = e.layoutParams; removeView(e)
        addView(FrameLayout(context).apply { addView(e, FrameLayout.LayoutParams(FULL, FULL)); e.setPadding(dp(15), 0, dp(90), 0)
            addView(TextView(context).apply { style(w("Show", "दिखाइए"), 16f, true); gravity = Gravity.CENTER; setPadding(dp(10), 0, dp(15), 0); setOnClickListener { val hidden = e.transformationMethod != null; e.transformationMethod = if (hidden) null else android.text.method.PasswordTransformationMethod.getInstance(); e.setSelection(e.length()); text = if (hidden) w("Hide", "छिपाइए") else w("Show", "दिखाइए") } }, FrameLayout.LayoutParams(WRAP, FULL, Gravity.END)) }, i, l); return e }
    internal val mailType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    internal val short get() = w("At least 8 letters or numbers", "कम से कम 8 अक्षर या अंक")
    /** Scrambling a password takes a moment, so it runs beside the screen. */
    internal fun scrambled(work: () -> Boolean, then: (Boolean) -> Unit) { val here = at; worker.execute { val ok = work(); runOnUiThread { if (!isDestroyed && at == here) then(ok) } } }

    internal fun EditText.wrong(t: String) { requestFocus(); error = t }
    /** The whole registration: phone number and name. */
    /** Every farmer is kept under the mobile number. A number that is already on this phone opens its form. */
    internal fun register(n: String, name: String) { if (store.key != n) { if (store.known(n)) { store.open(n); adopt(); if (store.status != Status.NEW) return go(Screen.HOME) } else store.move(n) }; store.put("phone", n); store.put("name", name); if (store.status == Status.NEW) { store.put("code", "PF ${(3000..9999).random()}"); store.status = Status.REGISTERED }; go(Screen.HOME) }
    /** The field with its place: made once, used by the advisor and by the project. */
    internal fun mapped() = "map" in store.a && "org" in store.a
    internal fun measureField(back: Screen) { one = if (back == Screen.ADVISOR) LAND.say(LAND.text, LAND.text, "The advisor needs to know where your field is and how many acres it has.", "सलाहकार को आपके खेत की जगह और एकड़ पता होने चाहिए।") else LAND; ret = back; go(Screen.EDIT) }

    internal class Demo(val role: String, val mail: String)
    /** For the design, until the server exists: three ready accounts. The password fills itself in. */
    internal val demos = listOf(Demo("office", "team@padiahorizon.earth"), Demo("customer", "client@padiahorizon.earth"), Demo("field", "field@padiahorizon.earth"))
    internal fun login(p: LinearLayout) {
        p.opening(false); p.white { if (flat) sentence(greeting()) else title(w("Sign in", "साइन इन कीजिए")); space(14); words(w("Email", "ईमेल"), bold = true)
            val pick = TextView(context).apply { style(w("Choose", "चुनिए"), 19f); gravity = Gravity.CENTER_VERTICAL; isSingleLine = true; background = shape(Color.WHITE, 14, edge); setPadding(dp(15), 0, dp(15), 0); setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.down, 0); contentDescription = w("Choose the email", "ईमेल चुनिए") }
            addView(pick, LinearLayout.LayoutParams(FULL, dp(58)).apply { topMargin = dp(6) })
            val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.WHITE, 14, edge); clipToOutline = true; visibility = View.GONE }; addView(list, wide(6))
            val s = secret(w("Password", "पासवर्ड")); var mail = ""
            fun choose(m: String) { mail = m; pick.text = m; pick.contentDescription = null; list.visibility = View.GONE; s.setText(if (demos.any { it.mail == m }) "padia-example" else ""); s.error = null }
            fun row(top: String, m: String) = list.addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(9), dp(15), dp(11)); setOnClickListener { choose(m); (this@white.getChildAt(this@white.childCount - 1)).visibility = View.VISIBLE }; addView(TextView(context).apply { style(top, 19f, true) }); addView(TextView(context).apply { style(m, 16f) }) })
            demos.forEach { row(roleName(it.role), it.mail) }; store.mails().forEach { m -> row(store.user(m)!!.getString("name"), m) }
            val links = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            fun open(on: Boolean) { list.visibility = if (on) View.VISIBLE else View.GONE; links.visibility = if (on) View.GONE else View.VISIBLE }
            pick.setOnClickListener { open(list.visibility == View.GONE) }
            if (store.last.isNotEmpty() && (demos.any { it.mail == store.last } || store.user(store.last) != null)) choose(store.last)
            go(w("Sign in", "साइन इन")) { val typed = s.text.toString(); val demo = demos.firstOrNull { it.mail == mail }; val u = store.user(mail)
                fun enter(role: String) { store.me = mail; store.last = mail; store.role = role; store.token = ""; go(first()); listen() }
                if (mail.isEmpty()) open(true) else if (typed.isEmpty()) s.wrong(w("Write your password", "पासवर्ड लिखिए"))
                else if (demo != null) { if (typed == "padia-example") enter(demo.role) else s.wrong(w("The password is wrong", "पासवर्ड गलत है")) }
                else scrambled({ u != null && Account.right(typed, u.getString("salt"), u.getString("kept")) }) { ok -> if (ok) enter(u!!.optString("role")) else s.wrong(w("The password is wrong", "पासवर्ड गलत है")) } }
            addView(links); links.link(w("Forgot password?", "पासवर्ड भूल गए?")) { help(w("We will send a link for a new password to your email. This works when our server runs.", "नए पासवर्ड का लिंक आपके ईमेल पर आएगा। यह हमारा सर्वर शुरू होने पर चलेगा।")) }
            links.link(w("New here? Create account", "नए हैं? अकाउंट बनाइए")) { go(Screen.SIGNUP) } }
    }
    internal fun signup(p: LinearLayout) {
        p.opening(true); p.white { if (flat) sentence(w("Create account", "अकाउंट बनाइए")) else title(w("Create account", "अकाउंट बनाइए"))
            val n = field(w("Your name", "आपका नाम"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, 40); val m = field(w("Email", "ईमेल"), mailType, 80); val s = secret(w("Password", "पासवर्ड")); words(short, 16f)
            big(w("Create account", "अकाउंट बनाइए")) { val who = Account.clean(m.text.toString()); val typed = s.text.toString(); val name = n.text.toString().trim()
                if (name.isEmpty()) n.wrong(w("Write your name", "अपना नाम लिखिए")) else if (!Account.isMail(who)) m.wrong(w("Write your full email", "पूरा ईमेल लिखिए")) else if (typed.length < 8) s.wrong(short)
                else if (store.user(who) != null || demos.any { it.mail == who }) help(w("This email already has an account. Go back and sign in.", "इस ईमेल का अकाउंट पहले से है। पीछे जाकर साइन इन कीजिए।"))
                else { isEnabled = false; scrambled({ store.keep(who, name, typed); true }) { store.me = who; store.last = who; store.role = ""; go(Screen.ROLE) } } } }
    }
    internal fun pass(p: LinearLayout) {
        p.bar(w("Change password", "पासवर्ड बदलिए")); val o = p.secret(w("Password now", "अभी का पासवर्ड")); val s = p.secret(w("New password", "नया पासवर्ड")); p.words(short, 16f)
        p.big(w("Save", "जमा कीजिए")) { val u = store.user(store.me); val old = o.text.toString(); val typed = s.text.toString()
            if (typed.length < 8) s.wrong(short) else scrambled({ (u != null && Account.right(old, u.getString("salt"), u.getString("kept"))).also { if (it) store.keep(store.me, u!!.getString("name"), typed, u.optString("role")) } }) { ok -> if (ok) { go(Screen.PROJECT); help(w("Your password is changed.", "आपका पासवर्ड बदल गया।")) } else o.wrong(w("This is not your password", "यह आपका पासवर्ड नहीं है")) } }
    }
    internal fun roleName(r: String) = when (r) { "field" -> w("Field assistant", "फ़ील्ड असिस्टेंट"); "office" -> w("Team", "टीम"); else -> w("Client", "क्लाइंट") }
    internal fun role(p: LinearLayout) {
        p.opening(false); p.white { if (flat) sentence(w("What is your work?", "आपका काम क्या है?")) else title(w("What is your work?", "आपका काम क्या है?")); words(w("Later our office decides this.", "बाद में यह हमारा ऑफ़िस तय करेगा।"))
            listOf("field", "office", "customer").forEach { r -> second(roleName(r)) { store.role = r; store.user(store.me)?.let { store.users(store.me, it.put("role", r)) }; go(Screen.PROJECT) } } }
    }

    /* Padia Farmers */
    /** The first name, or the whole code when there is no name yet. */
    internal fun firstName(n: String) = if (n == store.a["code"] || Regex("PF \\d+").matches(n)) n else n.substringBefore(" ")
    internal fun farmerName() = store.a["name"] ?: if (TEAM) store.a["code"] ?: "" else ""
    internal fun LinearLayout.answer(q: Q, edit: Boolean) = row(q.short.text, said(q), if (has(q)) w("Done", "पूरा") else w("Answer", "जवाब दीजिए"), has(q), if (edit) ({ one = q; ret = at; go(Screen.EDIT) }) else null)

    /* Padia Horizon: one sentence, one button */
    internal fun greeting() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).let { if (it in 4..11) w("Good morning.", "सुप्रभात।") else if (it in 12..16) w("Good afternoon.", "नमस्ते।") else w("Good evening.", "शुभ संध्या।") }
    /** Top row: back or the name on the left, one thing on the right. */
    internal fun LinearLayout.mark(back: Boolean, wide: Int, right: () -> View) = addView(LinearLayout(context).apply { gravity = Gravity.TOP
        if (back) addView(back(Color.TRANSPARENT), LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = -dp(12) }) else { val v = LogoView(context, ink, sea, if (wide > 140) "Horizon" else ""); v.contentDescription = "Padia Horizon"; logo = v; addView(v, LinearLayout.LayoutParams(dp(wide), dp(wide) * 104 / 232).apply { topMargin = dp(6) }) }
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f)); addView(right()) })
    internal fun LinearLayout.sentence(t: String) = addView(TextView(context).apply { style(t, 38f, true); letterSpacing = -.02f; setLineSpacing(0f, .96f) }, wide(0))
    /** The one white button with an arrow. On pages that keep the photo it is the dark one. */
    internal fun LinearLayout.go(t: String, f: () -> Unit) { if (!flat && at in OPEN) big(t, f) else addView(TextView(context).apply { style(t, 20f, true); gravity = Gravity.CENTER_VERTICAL; background = shape(Color.WHITE, 18); setPadding(dp(20), dp(12), dp(18), dp(12)); minHeight = dp(66); setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.next, 0); setOnClickListener { f() } }, wide(24)) }
    internal fun color(health: Int) = if (health >= 80) Color.parseColor("#23917a") else if (health >= 60) Color.parseColor("#e0a02f") else bad
    internal class Dot(val name: String, val health: Int, val open: () -> Unit)
    internal fun state(health: Int) = if (health >= 80) w("good", "ठीक") else if (health >= 60) w("look at it", "देखिए") else w("problem", "समस्या")
    internal fun calm(p: LinearLayout, back: Boolean, says: String, more: String, button: String?, f: () -> Unit, dots: List<Dot>) {
        p.setPadding(dp(26), dp(14), dp(26), dp(26)); p.mark(back, 116) { ImageView(this).apply { setImageResource(R.drawable.menu); scaleType = ImageView.ScaleType.CENTER; contentDescription = w("Menu", "मेनू"); layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = -dp(12) }; setOnClickListener { menu() } } }
        p.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f)); p.sentence(says); if (more.isNotEmpty()) { p.space(8); p.words(more, 19f) }; if (button != null) p.go(button, f)
        if (dots.isNotEmpty()) p.addView(LinearLayout(this).apply { dots.forEachIndexed { i, d -> addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL or if (i == 0) Gravity.START else if (i == dots.lastIndex) Gravity.END else Gravity.CENTER_HORIZONTAL; minimumHeight = dp(52); contentDescription = d.name + ", " + state(d.health); setOnClickListener { d.open() }
            addView(View(context).apply { background = shape(color(d.health), 7) }, LinearLayout.LayoutParams(dp(13), dp(13)).apply { rightMargin = dp(8) }); addView(TextView(context).apply { style(d.name, 18f); isSingleLine = true; ellipsize = android.text.TextUtils.TruncateAt.END }) }, LinearLayout.LayoutParams(0, WRAP, 1f)) } }, wide(12))
    }
    internal fun project(p: LinearLayout) { val all = people(); val role = store.role; fun open(c: String) { store.use(c); go(Screen.FARMER) }
        val fresh = if (role == "field") store.jobs.filter { store.use(it); !store.got && store.status < Status.SENT } else emptyList()
        if (fresh.isNotEmpty()) { val names = fresh.map { store.use(it); store.project }.distinct(); val n = fresh.size
            return calm(p, false, w("Update available.", "नया अपडेट आया है।"), w("Enrollment for $n ${if (n == 1) "farmer" else "farmers"}, ${names.joinToString(", ")}.", "$n ${if (n == 1) "किसान" else "किसानों"} को जोड़ना है, ${names.joinToString(", ")}।"), w("Download", "डाउनलोड कीजिए"), { fresh.forEach { store.use(it); store.got = true }; go(at) }, emptyList()) }
        if (all.isEmpty() && !online && role != "customer") return calm(p, false, w("No connection.", "इंटरनेट नहीं है।"), w("New farmers appear here when the server answers.", "सर्वर से जुड़ने पर नए किसान यहाँ दिखेंगे।"), null, {}, emptyList())
        if (role == "field") { val todo = all.filter { store.use(it); store.status < Status.SENT }.sortedBy { store.use(it); store.alone }; val c = todo.firstOrNull { store.use(it); store.step > 0 } ?: todo.firstOrNull { store.use(it); store.stop.isEmpty() } ?: todo.firstOrNull(); if (c != null) store.use(c)
            val name = if (c != null) farmerName() else ""; val says = when { all.isEmpty() -> w("No farmer is waiting.", "कोई किसान इंतज़ार में नहीं है।"); c == null -> w("All your farmers are done.", "आपके सभी किसान पूरे हो गए।"); store.step > 0 -> w("$name is not finished yet.", "$name का काम अभी बाकी है।"); store.stop.isNotEmpty() -> w("$name has stopped.", "$name का काम रुका है।"); store.alone -> w("$name enrolls alone.", "$name खुद जुड़ रहे हैं।"); else -> w("$name is waiting for you.", "$name आपका इंतज़ार कर रहे हैं।") }
            val dots = all.take(3).map { k -> store.use(k); Dot(firstName(farmerName()), if (store.status == Status.ENROLLED) 100 else if (store.stop.isNotEmpty() && store.status < Status.SENT) 0 else 70) { open(k) } }; if (c != null) store.use(c)
            return calm(p, false, says, if (c != null) store.project else "", if (all.isEmpty()) null else if (c == null) w("See all farmers", "सभी किसान देखिए") else w("Open ${firstName(name)}", "${firstName(name)} को खोलिए"), { if (c == null) go(Screen.TEAM) else open(c) }, dots) }
        val wait = if (role == "office") all.firstOrNull { store.use(it); store.status == Status.SENT } else null
        if (wait != null) { store.use(wait); return calm(p, false, w("${farmerName()} needs your yes.", "${farmerName()} को आपकी मंज़ूरी चाहिए।"), w("Before joining the project.", "प्रोजेक्ट में जुड़ने से पहले।"), w("Have a look", "देखिए"), { open(wait) }, emptyList()) }
        calm(p, false, w("No project yet.", "अभी कोई प्रोजेक्ट नहीं है।"), if (role == "customer") w("You see it here when it starts.", "शुरू होने पर यहाँ दिखेगा।") else w("Projects are made in the software on the computer.", "प्रोजेक्ट कंप्यूटर के सॉफ़्टवेयर में बनते हैं।"), if (role == "office" && all.isNotEmpty()) w("See the farmers", "किसान देखिए") else null, { go(Screen.TEAM) }, emptyList()) }
    /** Everything that is not needed every day. */
    internal fun menu() = sheet { b -> b.head(store.user(store.me)?.optString("name") ?: roleName(store.role)); b.words(store.me); b.space(8)
        if (store.role != "customer") b.item(w("All farmers", "सभी किसान")) { go(Screen.TEAM) }
        b.item(if (hindi) "English" else "हिन्दी") { store.hi = !store.hi; hindi = store.hi; go(at) }
        page()?.let { g -> b.item(w("Read this page aloud", "यह पेज पढ़कर सुनाइए")) { closeHelp(); read(g) } }
        if (store.user(store.me) != null) b.item(w("Change password", "पासवर्ड बदलिए")) { go(Screen.PASS) }
        b.item(w("Sign out", "बाहर निकलिए")) { store.role = ""; store.me = ""; store.token = ""; go(Screen.LOGIN) } }
    internal fun LinearLayout.item(t: String, f: () -> Unit) = addView(TextView(context).apply { style(t, 21f, true); gravity = Gravity.CENTER_VERTICAL; minHeight = dp(56); setOnClickListener { f() } }, wide(0))

    /* Padia: the field assistant, the office and the customer */
    /** The farmers our team has sent here. A field assistant sees them after the download. */
    internal fun people(): List<String> = store.jobs.filter { store.use(it); store.role == "office" || store.got || store.status >= Status.SENT }
    internal fun state() = when { store.status == Status.ENROLLED -> w("In the project", "प्रोजेक्ट में"); store.status == Status.SENT -> w("Office checks", "ऑफ़िस देखेगा"); store.stop.isNotEmpty() -> w("Stopped", "रुका है"); store.step > 0 -> w("Started", "शुरू हुआ"); else -> w("Not enrolled", "नहीं जुड़े") }
    internal fun team(p: LinearLayout) {
        val r = store.role; val all = people(); p.bar(w("Farmers", "किसान"))
        if (all.isEmpty()) { p.space(14); p.words(w("No farmers yet. They appear when our team sends an enrollment.", "अभी कोई किसान नहीं है। हमारी टीम जब भेजेगी, तब यहाँ दिखेंगे।"), 20f) }
        else { if (r == "field") { val f = p.field(w("Farmer’s code", "किसान का कोड"), InputType.TYPE_CLASS_NUMBER, 4)
                p.big(w("Find the farmer", "किसान ढूँढिए")) { val c = all.firstOrNull { it.endsWith(f.text.toString()) && f.length() == 4 }; if (c == null) f.wrong(w("No farmer has this code", "यह कोड किसी किसान का नहीं है")) else { store.use(c); go(Screen.FARMER) } } }
            p.space(14); p.head(if (r == "field") w("Your farmers", "आपके किसान") else w("All farmers", "सभी किसान"))
            all.sortedBy { store.use(it); if (r == "office") store.status != Status.SENT else false }.forEach { c -> store.use(c); p.row(farmerName(), c + ", " + acre(store.a["acres"]), state(), store.status == Status.ENROLLED) { store.use(c); go(Screen.FARMER) } } }
    }
    internal fun farmer(p: LinearLayout) {
        p.bar(farmerName()); val s = store.status; val f = flags(store.a)
        p.box(if (s == Status.ENROLLED) mint else soft) { head(state()); words(store.a["code"] ?: "", bold = true); words(when (s) { Status.ENROLLED -> w("The farmer can measure in Padia Farmers.", "किसान Padia Farmers में नाप सकते हैं।"); Status.SENT -> w("Everything is collected. The office decides.", "सब जानकारी आ गई। ऑफ़िस तय करेगा।"); else -> if (store.alone) w("The farmer enrolls alone in Padia Farmers. You can also do it here together.", "किसान Padia Farmers में खुद जुड़ रहे हैं। आप यहाँ साथ मिलकर भी कर सकते हैं।") else w("Meet the farmer and enroll them here.", "किसान से मिलकर उन्हें यहाँ जोड़िए।") }); words(store.project, bold = true); store.a["phone"]?.let { words(it) } }
        if (store.stop.isNotEmpty() && s < Status.SENT) p.box(gold) { head(w("Why it stopped", "क्यों रुका")); words(store.stop) }
        if (f.isNotEmpty()) p.box(gold) { head(w("Look at this", "इसे देखिए")); f.forEach { words(it) } }
        if (store.role == "field" && s < Status.SENT) p.big(if (store.step == 0) w("Start enrollment", "जोड़ना शुरू कीजिए") else w("Continue enrollment", "आगे जारी रखिए")) { store.stop = ""; go(Screen.ENR) }
        if (store.role == "office" && s == Status.SENT) { p.big(w("Approve", "मंज़ूर कीजिए")) { decide("approve") }; p.second(w("Send back to the field assistant", "फ़ील्ड असिस्टेंट को वापस भेजिए")) { decide("back") } }
        p.space(14); p.head(w("What the farmer said", "किसान ने जो बताया")); (listOf(LAND) + FORM).forEach { p.answer(it, false) }
    }
    internal fun sent(p: LinearLayout) {
        p.bar(w("Enrollment", "जोड़ना")); val ok = store.status == Status.ENROLLED
        p.box(if (ok) mint else gold) { title(if (ok) w("Approved", "मंज़ूर हो गया") else w("Sent to our office", "ऑफ़िस को भेज दिया")); words(if (ok) w("${farmerName()} is in the carbon project now.", "${farmerName()} अब कार्बन प्रोजेक्ट में हैं।") else w("Someone looks at this first:", "पहले इसे देखा जाएगा:"), bold = true)
            if (ok) words(w("Measuring is open in Padia Farmers.", "Padia Farmers में नापना खुल गया है।")) else flags(store.a).forEach { words(it) } }
        if (store.finished) p.words(w("Waiting for the internet. It sends itself.", "इंटरनेट का इंतज़ार है। यह अपने आप भेज दिया जाएगा।")); p.big(w("Back to my farmers", "मेरे किसान")) { go(base) }
    }
    internal fun stopped(p: LinearLayout) { if (!TEAM) return stoppedSelf(p); p.bar(w("Enrollment", "जोड़ना")); p.box(gold) { title(w("We stop here today", "आज यहीं रुकते हैं")); words(store.stop, bold = true); words(w("The registration stays.", "रजिस्ट्रेशन हमारे पास रहेगा।")) }; p.big(w("Back to my farmers", "मेरे किसान")) { go(base) } }
    internal fun stop(why: String) { store.stop = why; store.stopping = why; go(Screen.STOPPED); if (TEAM) syncTeam() else syncFarmer() }

    /* ---------- one question per screen, the same for both apps ---------- */
    internal fun acre(v: String?) = if (v == null) "" else "$v " + w(if (v == "1") "acre" else "acres", "एकड़")
    internal fun has(q: Q) = when (q.kind) { Kind.NUM, Kind.FIELDS -> q.fields.all { it.id in store.a }; else -> q.id in store.a }
    internal fun said(q: Q): String { val a = store.a; val v = a[q.id]; if (!has(q)) return ""; return when (q.id) { "idc" -> if ("name" in a) "${a["name"]}, ✕✕✕✕ ${a["four"]}" else w("Photo taken", "फ़ोटो ली गई"); "map" -> "${a["area"]} " + w("acres", "एकड़"); "photo" -> w("Added", "लगी है")
        else -> when (q.kind) { Kind.NUM -> q.fields.joinToString(", ") { if (it.id == "acres") acre(a[it.id]) else "${a[it.id]} ${it.text}" }; Kind.YESNO -> if (v == "y") w("Yes", "हाँ") else w("No", "नहीं"); else -> v!!.split(",").map { x -> q.opts.firstOrNull { it.id == x }?.text ?: w("None", "कोई नहीं") }.joinToString(", ") } } }
    internal fun next() { closeHelp(); when (at) {
        Screen.FORM -> if (formStep + 1 < FORM.size) { formStep++; go(at) } else go(Screen.REVIEW)
        Screen.ENR -> { val l = steps(); if (store.step + 1 < l.size) { store.step++; go(at) } else { store.finished = true; if (TEAM) { store.status = if (flags(store.a).isEmpty()) Status.ENROLLED else Status.SENT; go(Screen.SENT); syncTeam() } else { store.status = Status.SENT; go(Screen.JOIN); syncFarmer(); talk(w("Well done. Your enrollment is complete. Our team looks at it now. When they say yes, you can measure your water here.", "शाबाश! आपकी सारी जानकारी भर गई। अब हमारी टीम इसे देखेगी। उनकी हाँ के बाद आप यहाँ पानी नाप सकेंगे।")) } } }
        else -> go(ret) } }
    internal fun LinearLayout.progress(a: Float, b: Float, track: Int = Color.WHITE) = addView(LinearLayout(context).apply { background = shape(track, 7); clipToOutline = true; addView(View(context).apply { setBackgroundColor(water) }, LinearLayout.LayoutParams(0, dp(if (slim) 8 else 14), a)); addView(View(context), LinearLayout.LayoutParams(0, dp(if (slim) 8 else 14), b)) }, wide(8))
    internal fun photo(name: String?) = name?.let { small(File(File(filesDir, "photos"), it)) }
    internal fun added(q: Q, f: File) { if (q.id == "idc") { scan = small(f); f.delete(); typing = false; store.put("idc", "photo") } else { store.a[q.id]?.let { File(f.parentFile, it).delete() }; store.put(q.id + "_cover", null); if (q.id.endsWith("id_photo")) cardOnly(f); store.put(q.id, f.name) } }
    internal var typing = false; internal var scan: Bitmap? = null; internal var formStep = 0; internal var lesson = 0; internal var number1: EditText? = null; internal var walkNow: (() -> Unit)? = null; internal var drawNow: (() -> Unit)? = null; internal var wantWalk = false; internal var turn = 0
    internal fun LinearLayout.shoot(q: Q, t: String, again: Boolean = false) { val f = { doc = q; from = at; go(Screen.CAMERA) }; if (again) second(t, f = f) else big(t, f) }
    internal fun LinearLayout.picture(b: Bitmap) = addView(ImageView(context).apply { setImageBitmap(b); scaleType = ImageView.ScaleType.FIT_CENTER; adjustViewBounds = true; maxHeight = dp(300); contentDescription = w("Your photo", "आपकी फ़ोटो") }, wide(12))
    internal fun steps() = enrollment(store.a, store.steps, !TEAM)
    internal fun question(p: LinearLayout) {
        val l = steps(); val i = store.step.coerceIn(0, l.lastIndex); val q = if (at == Screen.EDIT) one else l[i]; val a = store.a; val nx = w("Next", "आगे")
        p.bar(when (at) { Screen.ENR -> w("Enrollment", "जोड़ना"); else -> w("Question", "सवाल") })
        if (at != Screen.EDIT) p.progress(i + .001f, (l.size - i).toFloat(), if (TEAM) Color.WHITE else pale)
        p.space(8); p.words(q.text, 25f, true); if (q.sub.isNotEmpty()) p.words(q.sub); p.space(4)
        fun set(v: String) { store.put(q.id, v); next() }
        val empty = w("Answer this first.", "पहले इसका जवाब दीजिए।")
        when (q.kind) {
            Kind.PICK -> q.opts.forEach { o -> p.second(o.text, a[q.id] == o.id) { if (q.id == "quiz" && o.id != "5") help(w("Look again: water again when the ruler says 5. The water is then 10 cm below the soil.", "फिर से देखिए: रूलर पर 5 आए, तब पानी दीजिए। तब पानी मिट्टी से 10 सेमी नीचे होता है।")) else set(o.id) } }
            Kind.YESNO -> { if (q.id == "shape") a["map"]?.let { m -> p.addView(FieldView(this).apply { points += shape(m); closed = true; background = shape(pale, 16); clipToOutline = true }, LinearLayout.LayoutParams(FULL, dp(260))); p.words("${a["area"]} " + w("acres", "एकड़"), bold = true) }
                if (q.id == "idm") p.box(soft) { head(farmerName()); words("✕✕✕✕ ✕✕✕✕ ${a["four"]}") }
                p.second(w("Yes", "हाँ"), a[q.id] == "y") { set("y") }; p.second(w("No", "नहीं"), a[q.id] == "n") { if (q.id == "shape") { one = LAND; ret = at; go(Screen.EDIT) } else if (q.stop.isNotEmpty()) stop(w(q.stop, q.stopHi)) else set("n") } }
            Kind.MULTI -> { val got = a[q.id].orEmpty().split(",").filter { x -> q.opts.any { it.id == x } }.toMutableSet()
                q.opts.forEach { o -> p.second((if (o.id in got) "✓  " else "") + o.text, o.id in got) { if (!got.add(o.id)) got.remove(o.id); store.put(q.id, q.opts.map { it.id }.filter { it in got }.joinToString(",")); redraw() } }
                val more = q.fields.firstOrNull(); if (more != null) p.field(more.text, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, 30, a[more.id].orEmpty()) { store.put(more.id, it) }
                p.big(nx) { if (got.isEmpty() && !q.none && (more == null || a[more.id] == null)) help(empty) else { if (got.isEmpty()) store.put(q.id, "none"); next() } } }
            Kind.NUM -> { val v = q.fields.associate { it.id to (a[it.id] ?: it.first) }.toMutableMap()
                q.fields.forEach { f -> p.space(10); p.stepper(v[f.id]!!, f.step, f.text) { v[f.id] = it } }
                p.big(nx) { if (v.values.any { it.toDoubleOrNull() == null } || q.fields.any { it.first != "0" && v[it.id]!!.toDouble() <= 0 }) help(empty) else { v.forEach { (k, x) -> store.put(k, x) }; next() } } }
            Kind.PHONE -> { var one = a["phone"].orEmpty(); var two = a["phone2"].orEmpty()
                p.field(w("Phone number", "फ़ोन नंबर"), InputType.TYPE_CLASS_PHONE, 10, one) { one = it }; p.field(w("Second number, if you have one", "दूसरा नंबर, अगर हो"), InputType.TYPE_CLASS_PHONE, 10, two) { two = it }
                p.big(nx) { if (one.length != 10 || two.length !in listOf(0, 10)) help(w("A phone number has 10 digits.", "फ़ोन नंबर में 10 अंक होते हैं।")) else { store.put("phone2", two); set(one) } } }
            Kind.FIELDS -> if (q.id == "idc" && !typing && "name" !in a) { p.words(w("We keep only the last 4 digits. The photo is not kept.", "हम सिर्फ़ आखिरी 4 अंक रखते हैं। फ़ोटो नहीं रखी जाती।")); p.shoot(q, w("Scan", "स्कैन कीजिए")); p.second(w("The card won’t scan", "कार्ड स्कैन नहीं हो रहा")) { typing = true; redraw() } }
                else { if (q.id == "idc") p.words(w("The phone can’t read the card yet. Please type it.", "फ़ोन अभी कार्ड नहीं पढ़ सकता। कृपया खुद लिखिए।")); val v = q.fields.associate { it.id to (a[it.id] ?: it.first) }.toMutableMap()
                    q.fields.forEach { f -> p.field(f.text, if (f.digits) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, f.max, v[f.id]!!) { v[f.id] = it } }
                    p.big(nx) { if (v.values.any { it.isBlank() } || v["four"]?.length ?: 4 != 4 || v["ophone"]?.length ?: 10 != 10) help(w("Fill in everything first.", "पहले सब कुछ भरिए।")) else { v.forEach { (k, x) -> store.put(k, x) }; next() } } }
            Kind.PHOTO -> { val b = photo(a[q.id]); if (b != null) { p.picture(b); p.big(nx) { next() }; p.shoot(q, w("Take it again", "फिर से लीजिए"), true) } else p.shoot(q, w("Take the photo", "फ़ोटो लीजिए")) }
            Kind.NOTE -> { var v = a[q.id].orEmpty(); p.field(w("Write here", "यहाँ लिखिए"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 200, v) { v = it }; p.big(w("Finish", "खत्म")) { store.put(q.id, v); store.put("join", null); store.step = 0; stop(w("The farmer does not want to join.", "किसान जुड़ना नहीं चाहते।") + if (v.isEmpty()) "" else " “$v”") } }
            Kind.CHECK -> { val ok = a["check"].orEmpty().split(",").filter { it.isNotEmpty() }.toSet()
                ALARM.forEach { c -> val t = c.id in ok; p.box(if (t) mint else soft) { words(c.text); head(said(c)); addView(LinearLayout(context).apply { fun b(s: String, dark: Boolean, f: () -> Unit) = addView(button(s, dark).apply { setOnClickListener { f() } }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (childCount > 0) leftMargin = dp(10) })
                    b(w("Change", "बदलिए"), false) { store.put("check", (ok + c.id).joinToString(",")); one = c; ret = Screen.ENR; go(Screen.EDIT) }; b(if (t) w("✓ Right", "✓ सही") else w("Right", "सही"), !t) { if (!has(c)) { one = c; ret = Screen.ENR; go(Screen.EDIT) } else { store.put("check", (if (t) ok - c.id else ok + c.id).joinToString(",")); redraw() } } }, wide(8)) } }
                p.big(nx) { if (ok.containsAll(ALARM.map { it.id })) next() else help(w("Ask the farmer about each one first.", "पहले हर एक के बारे में किसान से पूछिए।")) } }
            Kind.TEACH -> { p.addView(PipeView(this, q.level, q.id == "t4"), wide(12).apply { height = dp(330) }); p.big(nx) { next() } }
            Kind.PAPER -> if (!TEAM && q.id != "noc") agree(p, q) else { p.box(soft) { paper(q.id, a).forEach { words(it) } }; val b = photo(a[q.id]); if (b != null) { p.picture(b); p.big(nx) { next() }; p.shoot(q, w("Take it again", "फिर से लीजिए"), true) }
                else { p.second(w("Read it aloud", "पढ़कर सुनाइए")) { read(p.getChildAt(p.childCount - 4) as ViewGroup) }; p.shoot(q, w("Photo of the signed paper", "साइन के बाद फ़ोटो लीजिए")); p.second(if (q.id == "noc") w("The owner says no", "मालिक ने मना किया") else w("The farmer says no", "किसान ने मना किया")) { stop(w(q.stop, q.stopHi)) } } }
            Kind.SHARE -> { var v = a["share"]?.toInt() ?: 70; val t = TextView(this); fun d() = t.style(w("Farmer $v %, owner ${100 - v} %", "किसान $v %, मालिक ${100 - v} %"), 21f, true)
                d(); p.addView(t, wide(8)); p.stepper("$v", 10.0, w("% for the farmer", "% किसान के लिए")) { it.toDoubleOrNull()?.let { x -> v = x.toInt().coerceIn(0, 100); d() } }; p.big(nx) { set("$v") } }
            Kind.MONTHS -> { q.fields.forEach { f -> p.space(10); p.words(f.text, bold = true); p.second(a[f.id]?.let { m -> MONTHS[m.toInt()].let { w(it.first, it.second) } + "  ▾" } ?: (w("Choose the month", "महीना चुनिए") + "  ▾"), a[f.id] != null) { sheet { box -> box.head(f.text); MONTHS.forEachIndexed { k, m -> box.second(w(m.first, m.second), a[f.id] == "$k") { closeHelp(); store.put(f.id, "$k"); redraw() } } } } }; p.big(nx) { if (q.fields.all { it.id in a }) set("ok") else help(empty) } }
            Kind.MAP -> mapping(p)
            Kind.ID -> {}
        }
    }
    internal fun LinearLayout.stepper(first: String, step: Double, unit: String, f: (String) -> Unit) { words(unit, bold = true); addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL
        val e = EditText(context).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; textSize = if (slim) 26f else 34f; gravity = Gravity.CENTER; setTextColor(ink); background = null; filters = arrayOf(android.text.InputFilter.LengthFilter(6)); setText(first); contentDescription = unit; addTextChangedListener(object : TextWatcher { override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}; override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}; override fun afterTextChanged(s: Editable) = f(s.toString()) }) }
        fun by(t: String, d: String, n: Double) = addView(button(t, false).apply { textSize = if (slim) 26f else 32f; contentDescription = d; setOnClickListener { val x = ((e.text.toString().toDoubleOrNull() ?: 0.0) + n).coerceAtLeast(0.0); e.setText(if (x % 1 == 0.0) "${x.toInt()}" else "$x") } }, LinearLayout.LayoutParams(dp(if (slim) 60 else 72), dp(if (slim) 50 else 66)))
        by("−", w("Less", "कम"), -step); addView(e, LinearLayout.LayoutParams(0, WRAP, 1f)); by("+", w("More", "ज़्यादा"), step) }, wide(6)) }

    /** Walk around the field with GPS, or draw it. It can only be saved when the loop is closed. */
    internal fun mapping(p: LinearLayout) {
        var walk = true; val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; p.addView(body, wide(0)); var v = FieldView(this); var first: Location? = null; var began = 0L
        store.a["map"]?.let { v.points += shape(it); v.closed = true }
        fun size() = String.format(Locale.ENGLISH, "%.2f", acres(v.points))
        fun draw() { (v.parent as? ViewGroup)?.removeView(v); body.removeAllViews()
            body.addView(LinearLayout(this).apply { fun b(t: String, on: Boolean, m: Boolean) = addView(button(t, on).apply { setOnClickListener { if (walk != m) { walk = m; walking = false; stopGps(); placeChanged = null; v = FieldView(context); if (!m) v.touch = { draw() }; draw() } } }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (childCount > 0) leftMargin = dp(10) })
                b(w("Walk", "पैदल चलकर"), walk, true); b(w("Draw", "हाथ से बनाकर"), !walk, false) }, wide(6))
            if (!v.closed) body.words(if (walk) w("Press the button and walk all the way around your rice field. Come back to where you started.", "बटन दबाइए और अपने धान के खेत के किनारे-किनारे पूरा चक्कर लगाइए। जहाँ से चले थे, वहीं वापस आइए।") else w("Touch each corner of your field. At the end, touch the first corner again. There is no real map here yet.", "अपने खेत के हर कोने को छुइए। आखिर में पहले कोने को फिर से छुइए। यहाँ अभी असली नक्शा नहीं है।"))
            body.addView(v.apply { background = shape(pale, 16); clipToOutline = true }, wide(10).apply { height = dp(270) }); v.keepScreenOn = walking
            if (v.closed) { body.box(mint) { head(w("The loop is closed", "चक्कर पूरा हुआ")); words(size() + w(" acres", " एकड़"), bold = true) }
                body.big(w("Next", "आगे")) { if (size().toDouble() < .02) help(w("This field is too small. Do it again.", "यह खेत बहुत छोटा है। फिर से कीजिए।")) else { store.put("area", size()); store.put("map", v.text()); next() } }
                body.second(w("Do it again", "फिर से कीजिए")) { val t = v.touch; v = FieldView(this); v.touch = t; draw() } }
            else if (walk) { val ok = has(ACCESS_FINE_LOCATION); val on = LocationManagerCompat.isLocationEnabled(getSystemService(LocationManager::class.java))
                if (!ok || !on) body.gpsProblem(ok) else if (walking) { body.box(gold) { head(if (v.points.isEmpty()) w("Finding your place…", "जगह ढूँढ रहे हैं…") else w("The loop is still open", "चक्कर अभी खुला है")); words(if (v.points.isEmpty()) w("Stand under open sky.", "खुले आसमान के नीचे रहिए।") else w("Keep walking along the edge.", "खेत के किनारे चलते रहिए।")) } }
                else body.big(w("Start walking", "चलना शुरू")) { walking = true; began = System.currentTimeMillis(); first = null; v.points.clear(); placeChanged = { place?.takeIf { it.time >= began - 2000 && it.accuracy <= 25 }?.let { l -> val z = first ?: l.also { first = l }
                        val x = ((l.longitude - z.longitude) * 111320 * Math.cos(Math.toRadians(z.latitude))).toFloat(); val y = ((z.latitude - l.latitude) * 110540).toFloat(); val last = v.points.lastOrNull(); val way = v.points.zipWithNext { a, b -> Math.hypot((a.first - b.first).toDouble(), (a.second - b.second).toDouble()) }.sum()
                        if (v.points.size >= 4 && way > 40 && Math.hypot(x.toDouble(), y.toDouble()) < 10) { v.closed = true; walking = false; placeChanged = null; stopGps() } else if (last == null || Math.hypot((x - last.first).toDouble(), (y - last.second).toDouble()) >= 3) v.points += x to y }; if (v.closed || v.points.size == 1) draw() else v.invalidate() }; startGps(); draw() } }
            else if (v.points.isNotEmpty()) body.second(w("Undo", "पिछला मिटाइए")) { v.points.removeAt(v.points.lastIndex); draw() } }
        draw()
    }

    internal fun measure(p: LinearLayout) {
        val d = due(); p.bar(w("Measure", "पानी नापिए"))
        p.box(gold) { head(d.title()); d.since?.let { words(if (it == 0) w("Your ${if (d.dry) "flooded" else "dry-down"} reading was today.", "आपने आज नापा है।") else w("${days(it)} since your last ${if (d.dry) "flooded" else "dry-down"} reading.", "पिछली नाप को ${days(it)} हुए।")) }; words(d.time() + w(".", "।"), bold = true) }
        glow(p, w("Measure now", "अभी नापिए"), "cam") { doc = null; go(Screen.CAMERA) }; if (store.readings.isNotEmpty()) { p.space(8); p.head(w("Your readings", "आपकी नाप")) }
        val f = SimpleDateFormat("d MMM, HH:mm", if (hindi) Locale("hi") else Locale.ENGLISH)
        store.readings.forEach { r -> p.row(level(r.ruler), f.format(Date(r.at)) + w(", ruler at ${r.ruler} cm", ", रूलर पर ${r.ruler} सेमी") + (if (r.app != null && r.app != r.ruler) w(". The app read ${r.app} cm", "। ऐप ने ${r.app} सेमी पढ़ा") else "") + if (r.lat != null) w(". Place saved", "। जगह जमा है") else w(". No place saved", "। जगह जमा नहीं"), w("On phone", "फ़ोन में"), true, null) }
    }
    internal fun camera() {
        val view = PreviewView(this).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }; root.addView(view, FrameLayout.LayoutParams(FULL, FULL))
        root.addView(back(Color.WHITE), FrameLayout.LayoutParams(dp(52), dp(52)).apply { setMargins(dp(12), dp(12), 0, 0) })
        root.addView(TextView(this).apply { style(when (doc?.id) { null -> w("Put the line where the water touches the ruler", "लाइन को वहाँ रखिए, जहाँ पानी रूलर को छूता है"); "photo" -> w("Show your face", "अपना चेहरा दिखाइए"); "tphoto" -> w("Show the farmer and the pipe", "किसान और पाइप दिखाइए"); "idc", "p.id_photo", "p.resp_id_photo" -> w("Put the card inside the frame", "कार्ड को चौखट के अंदर रखिए"); "p.r_photo" -> w("Show the scale and the water", "स्केल और पानी दिखाइए"); "p.r_around" -> w("Show the field around the pipe", "पाइप के आसपास का खेत दिखाइए"); else -> w("Show the whole paper", "पूरा काग़ज़ दिखाइए") }, 18f, true); background = shape(Color.WHITE, 14); setPadding(dp(14), dp(9), dp(14), dp(9)) }, FrameLayout.LayoutParams(WRAP, WRAP).apply { setMargins(dp(12), dp(76), dp(12), 0) })
        val press = !TEAM && doc != null; val shutter = (if (press) cameraButton() else if (TEAM) View(this) else ico("cam", 38).apply { scaleType = ImageView.ScaleType.CENTER }).apply { contentDescription = w("Take photo", "फ़ोटो लीजिए"); isEnabled = false; alpha = .5f; if (!press) background = shape(Color.WHITE, 40, ink, 6) }
        root.addView(shutter, if (press) FrameLayout.LayoutParams(FULL, WRAP, Gravity.BOTTOM).apply { setMargins(dp(14), 0, dp(14), dp(22)) } else FrameLayout.LayoutParams(dp(80), dp(80), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(26) })
        if (!TEAM && doc != null) root.addView(FrameView(this, if (doc?.id == "idc" || doc?.id?.endsWith("id_photo") == true) .63f else 1.1f), 1, FrameLayout.LayoutParams(FULL, FULL))
        val live = TextView(this).apply { style(w("Looking for the ruler…", "रूलर ढूँढ रहे हैं…"), 22f, true); gravity = Gravity.CENTER; background = shape(Color.WHITE, 16, ink); setPadding(dp(16), dp(8), dp(16), dp(8)) }
        val steady = Steady(); var turn = -1; var missed = 0
        if (doc == null) { startGps()
            val bar = LineView(this, gold).apply { at = LINE }; root.addView(bar, 1, FrameLayout.LayoutParams(FULL, FULL))
            root.addView(live, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(126) }) }
        fun show(s: Scale?) { if (at != Screen.CAMERA) return; val n = steady.next(s?.at(LINE)); if (n != null) { missed = 0; live.text = "$n ${w("cm", "सेमी")}\n${away(n, due())}"; live.background = shape(if (advice(n, due()).good) mint else gold, 16, ink) } else if (++missed == 4) { live.text = w("Looking for the ruler…", "रूलर ढूँढ रहे हैं…"); live.background = shape(Color.WHITE, 16, ink) } }
        val main = ContextCompat.getMainExecutor(this); val f = ProcessCameraProvider.getInstance(this)
        view.post { f.addListener({
            if (at != Screen.CAMERA || isDestroyed) return@addListener
            try {
                val pic = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).setJpegQuality(80).build()
                val group = UseCaseGroup.Builder().addUseCase(Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }).addUseCase(pic)
                if (doc == null) { view.viewPort?.let { group.setViewPort(it) }   // the photo shows exactly what the screen showed, so the line stays in the same place
                    val size = ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy(android.util.Size(1280, 960), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build()
                    group.addUseCase(ImageAnalysis.Builder().setResolutionSelector(size).build().also { it.setAnalyzer(worker) { i -> val s = i.use { p -> val y = p.planes[0]; val c = p.cropRect; Ruler.live(y.buffer, y.rowStride, c.left, c.top, c.width(), c.height(), p.imageInfo.rotationDegrees, turn) }
                        turn = s?.turn ?: -1; main.execute { show(s) } } }) }
                f.get().unbindAll(); f.get().bindToLifecycle(this, if (doc?.id == "photo" && f.get().hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, group.build())
                shutter.isEnabled = true; shutter.alpha = 1f
                shutter.setOnClickListener {
                    shutter.isEnabled = false; shutter.alpha = .5f; val file = File(File(filesDir, "photos").apply { mkdirs() }, "${System.currentTimeMillis()}.jpg")
                    pic.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), main, object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(r: ImageCapture.OutputFileResults) { if (at != Screen.CAMERA) { file.delete(); return }
                            val q = doc; if (q != null) { added(q, file); go(from) } else { shot?.delete(); shot = file; taken = System.currentTimeMillis(); number = null; typed = false; scale = null; line = LINE; reading = true; go(Screen.CHECK); readPhoto(file) } }
                        override fun onError(e: ImageCaptureException) { shutter.isEnabled = true; shutter.alpha = 1f; help(w("The photo was not saved. Try again.", "फ़ोटो जमा नहीं हुई। फिर से लीजिए।")) }
                    })
                }
            } catch (e: Exception) { help(w("The camera didn’t open. Close other apps that use it, then try again.", "कैमरा नहीं खुला। दूसरे ऐप बंद करके फिर कोशिश कीजिए।")) }
        }, main) }
    }
    internal fun readPhoto(f: File) = worker.execute { val s = small(f)?.let { Ruler.photo(it) }
        runOnUiThread { if (shot == f) { reading = false; scale = s; if (!typed) number = seen(); if (at == Screen.CHECK) redraw() } } }
    internal fun seen() = scale?.at(line)?.let(::whole)
    internal fun redraw() { hush(); val y = (root.getChildAt(0) as? ScrollView)?.scrollY ?: 0; go(at); (root.getChildAt(0) as? ScrollView)?.let { s -> s.post { s.scrollTo(0, y) } } }
    internal fun check(p: LinearLayout) {
        val file = shot ?: return p.post { go(Screen.MEASURE) }.let {}
        p.bar(w("Check your reading", "नाप जाँचिए"))
        val pic = small(file); val bar = LineView(this, gold).apply { at = line; contentDescription = "Water line"; moved = { y -> line = y; typed = false; number = seen() }; dropped = { redraw() } }
        val high = dp(350); val wide = minOf(resources.displayMetrics.widthPixels - dp(40), if (pic == null) dp(280) else high * pic.width / pic.height)
        p.addView(FrameLayout(this).apply { background = shape(pale, 16); clipToOutline = true; addView(ImageView(context).apply { setImageBitmap(pic); scaleType = ImageView.ScaleType.FIT_XY; contentDescription = "Your photo" }, FrameLayout.LayoutParams(FULL, FULL)); addView(bar, FrameLayout.LayoutParams(FULL, FULL)) },
            LinearLayout.LayoutParams(wide, if (pic == null) high else wide * pic.height / pic.width).apply { topMargin = dp(12); gravity = Gravity.CENTER_HORIZONTAL })
        val n = number; val app = seen()
        p.words(when { reading -> w("Reading the ruler…", "रूलर पढ़ रहे हैं…"); app != null -> w("The app reads $app cm", "ऐप ने $app सेमी पढ़ा"); else -> w("The app can’t read this ruler", "ऐप यह रूलर नहीं पढ़ पाया") }, 20f, true)
        if (!reading) p.words(if (app != null) w("Wrong place? Move the line to where the water touches the ruler.", "गलत जगह? लाइन को वहाँ खिसकाइए, जहाँ पानी रूलर को छूता है।") else w("Take a clearer photo, or enter the number yourself.", "साफ़ फ़ोटो लीजिए, या नंबर खुद डालिए।"))
        p.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL
            fun step(t: String, d: String, by: Int) = addView(button(t, false).apply { textSize = 32f; contentDescription = d; setOnClickListener { typed = true; number = number?.let { (it + by).coerceIn(0, Rule.TOP) } ?: Rule.SOIL; redraw() } }, LinearLayout.LayoutParams(dp(72), dp(66)))
            step("−", "Less", -1); addView(TextView(context).apply { style((n?.toString() ?: "?") + w(" cm", " सेमी"), 38f, true); gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, WRAP, 1f)); step("+", "More", 1) }, wide(12))
        if (n != null) { if (app != null && n != app) p.words(w("You changed it. Both numbers are saved.", "आपने नंबर बदला है। दोनों नंबर जमा होंगे।"), bold = true); advice(n, due()).let { a -> p.box(if (a.good) mint else gold) { head(level(n)); words(a.head, bold = true); words(a.next) } } }
        val on: () -> Unit = { if (reading) help(w("Wait a moment. The app is still reading the ruler.", "थोड़ा रुकिए। ऐप रूलर पढ़ रहा है।")) else if (number == null) help(w("Read the number where the water touches the ruler. Tap + or − to enter it.", "जहाँ पानी रूलर को छूता है, वह नंबर पढ़िए। + या − दबाकर डालिए।")) else go(Screen.PLACE) }
        if (n == null) dark(p, w("Next", "आगे बढ़िए"), "next", on) else glow(p, w("Next", "आगे बढ़िए"), "next", on)
    }

    /* the place is asked for after the photo; it never stops the farmer from saving */
    internal fun fix() = place?.takeIf { abs(it.time - taken) < 10 * 60_000 }
    internal fun place(p: LinearLayout) {
        startGps(); p.bar(w("Where is the field?", "खेत कहाँ है?")); p.words(w("Stay near the pipe. This proves the photo was taken in your field.", "पाइप के पास रहिए। इससे साबित होता है कि फ़ोटो आपके खेत की है।")); val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; p.addView(body, wide(8)); var waited = false; var shown: Pair<TextView, TextView>? = null; var rough = false
        fun near(l: Location) = maxOf(1, Math.round(l.accuracy)).let { m -> w("Within $m metres", "$m मीटर के अंदर") }
        fun spot(l: Location) = String.format(Locale.ENGLISH, "%.5f, %.5f", l.latitude, l.longitude)
        fun draw() { if (at != Screen.PLACE) return; val l = fix()
            shown?.let { (a, b) -> if (l != null && l.accuracy > 20 == rough) { a.text = near(l); b.text = spot(l); return } }   // a new position changes only the numbers, so a press on the button is never lost
            shown = null; body.removeAllViews(); val on = LocationManagerCompat.isLocationEnabled(getSystemService(LocationManager::class.java)); val ok = has(ACCESS_FINE_LOCATION)
            when {
                l != null -> { body.box(mint) { head(w("Place found", "जगह मिल गई")); words(near(l), bold = true); words(spot(l)); shown = getChildAt(1) as TextView to getChildAt(2) as TextView; rough = l.accuracy > 20 }; if (l.accuracy > 20) body.words(w("Wait a little under open sky. It gets more exact.", "खुले आसमान के नीचे थोड़ा रुकिए। जगह और सही होगी।")) }
                !ok || !on -> body.gpsProblem(ok)
                else -> body.box(pale) { head(w("Finding your place…", "जगह ढूँढ रहे हैं…")); words(w("Stand under open sky. It works without internet and can take a minute.", "खुले आसमान के नीचे खड़े रहिए। इंटरनेट नहीं चाहिए। एक मिनट लग सकता है।")) }
            }
            if (l != null) glow(body, w("Save reading", "नाप जमा कीजिए"), "tick") { save(fix() ?: l) } else if (waited || !ok || !on) { body.second(w("Save without the place", "जगह के बिना जमा कीजिए")) { save(null) }; body.words(w("Your field assistant may ask you about it.", "फ़ील्ड असिस्टेंट इसके बारे में पूछ सकते हैं।")) } }
        placeChanged = { draw() }; draw(); p.postDelayed({ waited = true; if (p.isAttachedToWindow) draw() }, 30_000)
    }
    internal fun save(l: Location?) { val v = number ?: return go(Screen.CHECK); val file = shot ?: return go(Screen.MEASURE)
        if (store.add(Reading(v, taken, file.name, l?.latitude, l?.longitude, l?.accuracy, seen()))) { shot = null; go(Screen.MEASURE); syncFarmer() } else help(w("The reading was not saved. Your phone may be full.", "नाप जमा नहीं हुई। शायद फ़ोन भर गया है।")) }
    internal fun LinearLayout.gpsProblem(ok: Boolean) { if (!ok) { box(gold) { head(w("Location is not allowed", "जगह देखने की इजाज़त नहीं है")); words(w("The app needs it to save the place of your field.", "खेत की जगह जमा करने के लिए ऐप को यह चाहिए।")) }
            second(w("Allow location", "इजाज़त दीजिए")) { if (!asked || shouldShowRequestPermissionRationale(ACCESS_FINE_LOCATION)) { asked = true; permit.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)) } else startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) } }
        else { box(gold) { head(w("Location is off", "लोकेशन बंद है")); words(w("Turn it on, then come back here.", "उसे चालू कीजिए, फिर यहाँ आइए।")) }; second(w("Turn on location", "लोकेशन चालू कीजिए")) { startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } } }

    /* ---------- the helper: fixed words for each screen, works offline ---------- */
    internal fun tip(): String { return when (at) {
        Screen.LOGIN, Screen.SIGNUP, Screen.PASS -> w("Use your email and your password.", "अपना ईमेल और पासवर्ड डालिए।")
        Screen.ENR -> w("Do this together with the farmer. You can go back at any time. Every answer is saved.", "यह किसान के साथ मिलकर कीजिए। आप कभी भी पीछे जा सकते हैं। हर जवाब जमा रहता है।")
        Screen.PROJECT, Screen.TEAM, Screen.FARMER, Screen.ROLE, Screen.SENT, Screen.STOPPED -> w("The farmer registers in Padia Farmers. Our team sends the enrollment here. You meet the farmer and enroll them.", "किसान Padia Farmers में रजिस्टर करते हैं। हमारी टीम उन्हें यहाँ भेजती है। आप किसान से मिलकर उन्हें जोड़ते हैं।")
        Screen.CAMERA -> w("Hold the phone still, in good light. Everything must be inside the picture.", "अच्छी रोशनी में फ़ोन को स्थिर रखिए। सब कुछ फ़ोटो में आना चाहिए।"); else -> w("Answer this one, then go on.", "इसका जवाब देकर आगे बढ़िए।") } }
    /* ---------- the voice: reads the page and lights up what it is reading ---------- */
    internal var lit: Pair<TextView, Int>? = null
    internal fun page() = ((root.getChildAt(0) as? ScrollView)?.getChildAt(0) as? ViewGroup)
    internal fun texts(v: View): List<TextView> = when { v is EditText -> emptyList(); v is TextView -> listOf(v).filter { it.text.any(Char::isLetterOrDigit) && it.text != "English" && it.text != "हिन्दी" && it.tag != "quiet" }; v is ViewGroup -> (0 until v.childCount).flatMap { texts(v.getChildAt(it)) }; else -> emptyList() }
    internal fun unlight() { lit?.let { (v, c) -> v.setTextColor(c) }; lit = null }
    internal fun hush() { turn++; ownHush(); tts?.stop(); unlight() }
    /** Says one text. The fader learns which word is being said, so the words appear with the voice. asked: tell the farmer if there is no voice. */
    internal fun speak(text: String, asked: Boolean, fader: Fader?) { hush(); if (ownVoice(listOf(text), hindi, { _, i -> fader?.said(i) }, {}, { speak(text, asked, fader) })) return; val mine = turn
        val t = tts; if (t == null) { tts = TextToSpeech(this) { s -> runOnUiThread { if (s != TextToSpeech.SUCCESS) { tts = null; if (asked) noVoice() } else if (mine == turn) speak(text, asked, fader) } }; return }
        if (t.setLanguage(if (hindi) Locale("hi", "IN") else Locale("en", "IN")) < 0) { if (asked) noVoice(); return }
        t.setSpeechRate(.92f); val say = text.replace("AWD", if (hindi) "ए-डब्ल्यू-डी" else "A-W-D")
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(id: String) {}; override fun onDone(id: String) {}; @Deprecated("Needed by Android") override fun onError(id: String) {}
            override fun onRangeStart(id: String, start: Int, end: Int, frame: Int) { val i = say.take(start).count { it == ' ' }; runOnUiThread { if (mine == turn) fader?.said(i) } } })
        t.speak(say, TextToSpeech.QUEUE_FLUSH, null, "help") }
    internal fun read(v: ViewGroup) { val all = texts(v); hush(); var now = -1
        fun light(x: TextView) { unlight(); if (x.isAttachedToWindow) { lit = x to x.currentTextColor; x.setTextColor(if (x.currentTextColor == Color.WHITE) gold else good); x.requestRectangleOnScreen(Rect(0, 0, x.width, x.height)) } }
        if (ownVoice(all.map { it.text.toString() }, hindi, { n, _ -> if (n != now) { now = n; all.getOrNull(n)?.let { light(it) } } }, { unlight() }, { if (v.isAttachedToWindow) read(v) })) return
        val t = tts; if (t == null) { tts = TextToSpeech(this) { s -> runOnUiThread { if (s == TextToSpeech.SUCCESS) { if (v.isAttachedToWindow) read(v) } else { tts = null; noVoice() } } }; return }
        if (t.setLanguage(if (hindi) Locale("hi", "IN") else Locale("en", "IN")) < 0) return noVoice()
        hush(); t.setSpeechRate(.9f); val l = texts(v)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(id: String) { runOnUiThread { unlight(); l.getOrNull(id.toInt())?.let { x -> if (x.isAttachedToWindow) { lit = x to x.currentTextColor; x.setTextColor(if (x.currentTextColor == Color.WHITE) gold else good); x.requestRectangleOnScreen(Rect(0, 0, x.width, x.height)) } } } }
            override fun onDone(id: String) { runOnUiThread { if (lit?.first === l.getOrNull(id.toInt())) unlight() } }; @Deprecated("Needed by Android") override fun onError(id: String) {} })
        l.forEachIndexed { i, x -> t.speak(x.text.toString().replace("✕", "").replace("_", ""), TextToSpeech.QUEUE_ADD, null, "$i") }
    }
    internal fun noVoice() { val t = w("This phone has no voice for this language. It can be added in the phone’s settings.", "इस फ़ोन में हिंदी आवाज़ नहीं है। फ़ोन की सेटिंग में जोड़ी जा सकती है।"); if (TEAM) help(t) else talk(t, say = false) }
    internal fun sheet(fill: (LinearLayout) -> Unit) { closeHelp(); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.WHITE, 26); setPadding(dp(20), dp(10), dp(20), dp(22)); isClickable = true }; fill(box); show(box) }
    internal fun show(box: View) { sheet = FrameLayout(this).apply { setBackgroundColor(Color.argb(140, 15, 22, 18)); isClickable = true; setOnClickListener { closeHelp() }; setPadding(0, root.paddingTop + dp(6), 0, 0); addView(ScrollView(context).apply { addView(box) }, FrameLayout.LayoutParams(FULL, WRAP, Gravity.BOTTOM)) }; box.setPadding(box.paddingLeft, box.paddingTop, box.paddingRight, box.paddingBottom + root.paddingBottom); (root.parent as ViewGroup).addView(sheet, FrameLayout.LayoutParams(FULL, FULL)) }

    internal fun helper() {
        val top = at == Screen.CHECK || at == Screen.WELCOME; val ping = (at == Screen.HOME || at == Screen.JOIN) && store.status == Status.ENROLLED && (due().left ?: 9) <= 2
        root.addView(FrameLayout(this).apply { contentDescription = w("Help", "मदद"); setOnClickListener { help() }
            addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = shape(Color.WHITE, 20, ink); setPadding(0, dp(6), 0, dp(5)); addView(ImageView(context).apply { setImageResource(R.drawable.pipe) }, LinearLayout.LayoutParams(dp(46), dp(56))); addView(TextView(context).apply { style(w("Help", "मदद"), 17f, true); gravity = Gravity.CENTER }) }, FrameLayout.LayoutParams(dp(90), WRAP, Gravity.BOTTOM or Gravity.START))
            if (ping) addView(TextView(context).apply { style("!", 20f, true, Color.WHITE); gravity = Gravity.CENTER; background = shape(bad, 16) }, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.TOP or Gravity.END))
        }, FrameLayout.LayoutParams(dp(98), dp(104), (if (top) Gravity.TOP else Gravity.BOTTOM) or if (at == Screen.WELCOME) Gravity.START else Gravity.END).apply { setMargins(if (at == Screen.WELCOME) dp(14) else 0, if (at == Screen.WELCOME) 0 else dp(10), dp(10), dp(12)) })
    }
    internal fun closeHelp() { if (!TEAM && sheet != null) hush(); sheet?.let { (it.parent as? ViewGroup)?.removeView(it) }; sheet = null }
    internal fun help(problem: String? = null) {
        if (!TEAM) return talk(problem); closeHelp(); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.WHITE, 26); setPadding(dp(20), dp(10), dp(20), dp(22)); isClickable = true }
        fun say(t: String) = box.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(ImageView(context).apply { setImageResource(R.drawable.pipe) }, LinearLayout.LayoutParams(dp(60), dp(76))); addView(TextView(context).apply { style(t, 18f); background = shape(pale, 16); setPadding(dp(14), dp(12), dp(14), dp(12)) }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(12) }) }, wide(12))
        say(problem ?: tip())
        if (problem != null) box.big(w("OK", "ठीक है")) { closeHelp() } else { val page = page()
            if (page != null) box.second(w("Read this page aloud", "यह पेज पढ़कर सुनाइए")) { closeHelp(); read(page) }
            if (at == Screen.TEAM) box.second(w("Start again from zero", "फिर शुरू से चलाइए")) { File(filesDir, "photos").deleteRecursively(); typing = false; store.startAgain(); go(first()) }
            box.second(w("Close", "बंद कीजिए")) { closeHelp() } }
        show(box)
    }

    /* ---------- place and photo ---------- */
    @SuppressLint("MissingPermission") internal fun startGps() { if (!has(ACCESS_FINE_LOCATION)) return
        val m = getSystemService(LocationManager::class.java); for (by in if (at == Screen.PQ) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.GPS_PROVIDER)) if (by in m.allProviders) { place = place ?: m.getLastKnownLocation(by); m.requestLocationUpdates(by, 1000L, 0f, gps) } }
    @Suppress("DEPRECATION") private fun mock(l: Location) = l.isFromMockProvider
    internal fun stopGps() = getSystemService(LocationManager::class.java).removeUpdates(gps)
    internal fun small(f: File): Bitmap? { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o); o.inSampleSize = maxOf(1, Integer.highestOneBit(maxOf(1, maxOf(o.outWidth, o.outHeight) / 1000))); o.inJustDecodeBounds = false
        val b = BitmapFactory.decodeFile(f.path, o) ?: return null; val turn = when (android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        return if (turn == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(turn) }, true) }

    /* ---------- building blocks ---------- */
    internal fun dp(v: Int) = (v * resources.displayMetrics.density + .5f).toInt()
    internal fun wide(top: Int) = LinearLayout.LayoutParams(FULL, WRAP).apply { topMargin = dp(top) }
    internal fun shape(fill: Int, r: Int, line: Int? = null, w: Int = 2) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(r).toFloat(); line?.let { setStroke(dp(w), it) } }
    internal fun TextView.style(t: String, size: Float, bold: Boolean = false, color: Int = ink) { text = t; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    internal fun LinearLayout.space(h: Int) = addView(View(context), LinearLayout.LayoutParams(1, dp(h)))
    internal fun LinearLayout.words(t: String, size: Float = if (slim) 16f else 18f, bold: Boolean = false, color: Int = ink) = addView(TextView(context).apply { style(t, size, bold, color) }, wide(4))
    internal fun LinearLayout.title(t: String) = words(t, if (slim) 23f else 28f, true)
    internal fun LinearLayout.head(t: String) = words(t, if (slim) 18f else 21f, true)
    internal fun back(fill: Int) = ImageView(this).apply { setImageResource(R.drawable.back); scaleType = ImageView.ScaleType.CENTER; background = shape(fill, 26); contentDescription = w("Back", "पीछे"); setOnClickListener { goBack() } }
    internal fun LinearLayout.bar(t: String, back: Boolean = true) = addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; if (back) addView(back(Color.TRANSPARENT), LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = -dp(10) })
        addView(TextView(context).apply { style(t, if (slim) 21f else 26f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)); if (at != Screen.CHECK) addView(TextView(context).apply { style(if (hindi) "English" else "हिन्दी", 16f, true); gravity = Gravity.CENTER; minHeight = dp(40); setPadding(dp(14), dp(4), dp(14), dp(4)); background = shape(Color.WHITE, 20, ink); setOnClickListener { store.hi = !store.hi; hindi = store.hi; redraw() } }) })
    internal fun LinearLayout.box(fill: Int, f: LinearLayout.() -> Unit) = addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; background = shape(fill, if (slim) 14 else 18); if (slim) setPadding(dp(14), dp(8), dp(14), dp(12)) else setPadding(dp(18), dp(12), dp(18), dp(16)); f() }, wide(if (slim) 8 else 12))
    internal fun button(t: String, dark: Boolean, on: Boolean = false) = TextView(this).apply { style(t, if (slim) 16f else 19f, true, if (dark) Color.WHITE else ink); gravity = Gravity.CENTER; minHeight = dp(if (slim) 46 else 58); (if (slim) 5 else 8).let { setPadding(dp(12), dp(it), dp(12), dp(it)) }; background = if (dark) shape(ink, if (slim) 12 else 16) else if (slim) shape(if (on) pale else Color.WHITE, 12, ink, 1) else shape(if (on) pale else Color.WHITE, 16, ink) }
    internal fun LinearLayout.big(t: String, f: () -> Unit) = addView(button(t, true).apply { setOnClickListener { f() } }, wide(14))
    internal fun LinearLayout.second(t: String, on: Boolean = false, f: () -> Unit) = addView(button(t, false, on).apply { setOnClickListener { f() } }, wide(10))
    internal fun LinearLayout.field(t: String, type: Int, max: Int, value: String = "", typed: ((String) -> Unit)? = null): EditText { space(if (slim) 8 else 14); words(t, bold = true); return EditText(context).apply { inputType = type; textSize = if (slim) 17f else 21f; setTextColor(ink); background = shape(Color.WHITE, 14, edge); setPadding(dp(15), 0, dp(15), 0); filters = arrayOf(android.text.InputFilter.LengthFilter(max)); contentDescription = t; setText(value); typed?.let { g -> addTextChangedListener(object : TextWatcher { override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}; override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}; override fun afterTextChanged(s: Editable) = g(s.toString().trim()) }) } }.also { addView(it, LinearLayout.LayoutParams(FULL, dp(if (slim) 46 else 58)).apply { topMargin = dp(6) }) } }
    internal fun LinearLayout.card(icon: Int, t: String, status: String, ok: Boolean, more: String, f: () -> Unit) = addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; background = shape(Color.WHITE, 18, ink); setPadding(dp(15), dp(16), dp(12), dp(16)); setOnClickListener { f() }
        addView(ImageView(context).apply { setImageResource(icon) }, LinearLayout.LayoutParams(dp(60), dp(60))); addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; head(t); words("●  $status", bold = true, color = if (ok) good else bad); words(more) }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(14) }) }, wide(16))
    internal fun LinearLayout.row(t: String, sub: String, state: String, ok: Boolean, f: (() -> Unit)?) { addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; if (slim) setPadding(0, dp(5), 0, dp(7)) else setPadding(0, dp(10), 0, dp(12)); f?.let { g -> setOnClickListener { g() } }
        addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; words(t, bold = true); if (sub.isNotEmpty()) words(sub, if (slim) 15f else 17f) }, LinearLayout.LayoutParams(0, WRAP, 1f)); addView(TextView(context).apply { style(state, if (slim) 15f else 17f, true, if (ok) good else bad); setPadding(dp(10), 0, 0, 0) }) }, wide(0)); addView(View(context).apply { setBackgroundColor(ink) }, LinearLayout.LayoutParams(FULL, dp(1))) }
}
