package earth.padiahorizon.farmer

import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ProjectTest {
    private val y = baseYear()
    private val all = listOf(PRE, REGISTRATION, PROJECT, FARM, FIVE, LAST, COMING, END)
    private val field = "30.900000 75.850000;30.900000 75.851500;30.901350 75.851500;30.901350 75.850000"   // about 5.3 acres
    private val m = mutableMapOf<String, String>(); private val a: A = { m[it].orEmpty() }
    @After fun english() = speakIn("en") { emptyList() }
    private fun of(vararg p: Pair<String, String>): A = mapOf(*p).let { x -> { id -> x[id].orEmpty() } }
    private fun ids(s: Sec, a: A) = pages(s, a).flatMap { asked(it, a) }.map { it.id }
    private fun q(s: Sec, id: String, a: A = this.a) = s.all(a).flatMap { it.qs }.first { it.id == id }

    /** Answers a section page by page, as a farmer does, and submits it. */
    private fun fill(s: Sec, vararg own: Pair<String, String>) { val o = mapOf(*own); m.putAll(o.filter { (k, _) -> "_a_" in k || k.endsWith("_type") }); var i = 0
        while (i < pages(s, a).size) { asked(pages(s, a)[i], a).filter { !told(it) }.forEach { q -> if (a(q.id).isEmpty()) m[q.id] = o[q.id] ?: when (q.kind) { K.PHONE -> "9876543210"; K.YES -> if (q.id == "did_awd") "no" else "yes"; K.PICK, K.LIST -> q.opts.firstOrNull()?.id ?: "x"; K.PIN, K.WHERE -> "30.900700 75.850700"; K.MANY -> if (q.id == "agree_steps" || q.id == "pipe_steps") q.opts.joinToString(",") { it.id } else q.opts.first().id
                K.COUNT, K.NUM -> if (q.id == "age") "45" else if (q.id == "r_out") "15" else "5"; K.AMOUNT -> "24"; K.FOOD -> { m[q.id + "_n_urea"] = "2"; m[q.id + "_kg_urea"] = "45"; "urea" }; K.MAP -> field; K.PLACE -> "30.900000 75.850000"; K.PHOTO -> "1.jpg"; K.SIGN -> "s.png"
                K.CROPS -> { m[q.id + "_a_" + q.opts.first().id] = "5"; q.opts.first().id }
                K.DATE -> q.on!!.opens(q.id.endsWith("_cut"), q.id.endsWith("_flower")).let { (y, mo, d) -> "%04d-%02d-%02d".format(y, if (q.id.endsWith("_planted") && q.on.s != 'r') mo + 1 else mo, if (q.id.endsWith("_planted")) minOf(28, d + 5) else d) }
                else -> when { q.id.endsWith("last4") -> "1234"; q.id == "bank_account" -> "12345678901"; q.id == "bank_ifsc" -> "SBIN0001234"; else -> "Gurdeep Singh" } }
                if (q.kind == K.PHOTO) m[q.id + "_cover"] = "1"; assertNull("${s.id} ${q.id} = ${a(q.id)}: ${wrong(q, a)}", wrong(q, a)); assertNull("${q.id} ${q.odd(a, a(q.id))}", q.odd(a, a(q.id))) }; if (asked(pages(s, a)[i], a).all { wrong(it, a) == null }) i++ }   // an answer can open one more question on the page
        assertEquals(s.id, 0, missing(s, a)); assertFalse(full(s, a)); m["done_${s.id}"] = "$y-01-01"; assertTrue(full(s, a)) }

    /** The whole way of one farmer, in the order of the home page. The survey years are moved back so that no date is in the future. */
    @Test fun allPartsInOrder() { m["fixed"] = "1"; m["name"] = "Demo Farmer"; m["base_year"] = "${y - 2}"; val order = listOf("pre", "reg", "project", "farm", "five", "last", "coming", "end")
        all.forEachIndexed { i, s -> order.forEachIndexed { k, id -> if (id != "pre") assertEquals("before ${s.id}: $id", k <= i, isOpen(id, a, false)) }; assertEquals("awd", i >= 4, isOpen("awd", a, false)); assertEquals("kyc", i >= 2, isOpen("kyc", a, false)); assertEquals("pipe", i >= 4, isOpen("pipe", a, false)); assertFalse(isOpen("read", a, false)); fill(s) }
        fill(PIPE); assertTrue(isOpen("read", a, false)); fill(READ) }
    /** While DEMO is true everything is open. For real farmers the parts open in order. */
    @Test fun everyPartIsOpenFromTheStart() { val none: A = { "" }; val ids = listOf("reg", "pre", "kyc", "project", "farm", "five", "last", "coming", "awd", "measure", "pipe", "read", "end"); assertTrue(BuildConfig.DEMO); assertTrue(ids.all { isOpen(it, none) }); assertTrue(ids.none { isOpen(it, none, false) }) }
    @Test fun thePipeAndItsReading() { val far = "30.910000 75.850700"; val here = "30.900700 75.850700"; val b = of("map" to field, "pipe" to here)
        assertNotNull(wrong(q(PIPE, "pipe_steps"), of("pipe_steps" to "ready,below,above"))); assertNull(q(PIPE, "pipe").odd(b, here)); assertNotNull(q(PIPE, "pipe").odd(b, far)); assertNotNull(wrong(q(READ, "r_mud"), of("r_mud" to "no")))
        assertNotNull(wrong(q(READ, "r_out"), of("r_out" to "31"))); assertNull(wrong(q(READ, "r_out"), of("r_out" to "18"))); assertNotNull(q(READ, "r_out").odd(b, "25")); assertNull(q(READ, "r_out").odd(b, "14")); assertNull(wrong(q(READ, "r_in"), of("r_in" to "0"))); assertNotNull(q(READ, "r_gps").odd(b, far)); assertNull(q(READ, "r_gps").odd(b, here))
        assertEquals(0.0, waterLevel(15.0, 15.0), .001); assertEquals(5.0, waterLevel(15.0, 20.0), .001); assertEquals(-14.0, waterLevel(16.0, 0.0), .001); assertEquals(-3.5, waterLevel(14.0, 12.5), .001)
        assertTrue(levelText(-3.5, 12.5), "3.5 cm below" in levelText(-3.5, 12.5)); assertTrue(dry(-12.0, 0.0)); assertTrue(dry(-14.0, 1.0)); assertFalse(dry(-10.0, 5.0)); assertEquals(1000.0, metres(30.9 to 75.85, 30.908993 to 75.85), 2.0) }
    @Test fun registrationHasTheAgreedQuestions() = assertEquals(listOf("spot", "state", "district", "block", "village"), ids(REGISTRATION, of("fixed" to "1")))
    @Test fun preEnrollmentTookTwoQuestionsOver() { assertTrue(ids(PRE, a).containsAll(listOf("water", "years", "before", "other", "did_awd", "plant"))); assertFalse(ids(PROJECT, a).any { it == "did_awd" || it == "other" }) }
    @Test fun anotherPersonGivesNameAndCard() { assertTrue("id_photo" in ids(PROJECT, of("respondent" to "farmer"))); val l = ids(PROJECT, of("respondent" to "family")); assertTrue(l.containsAll(listOf("resp_name", "resp_phone", "resp_id_photo"))); assertFalse("id_photo" in l)
        assertTrue("id_photo" in ids(FARM, of("respondent" to "family"))); assertFalse("id_photo" in ids(FARM, of("respondent" to "farmer")))
        assertNull(wrong(q(PROJECT, "respondent"), of("respondent" to "other"))) }
    @Test fun refusalEndsTheProjectPart() { val l = ids(PROJECT, of("consent" to "no")); assertTrue("refusal_reason" in l); assertFalse("agree_sign" in l) }
    @Test fun fiveYearsWithThreeSeasons() { val l = pages(FIVE, a).map { it.qs.single() }; assertEquals(15, l.size); assertTrue(l.all { it.kind == K.CROPS }); assertEquals((1..5).flatMap { n -> listOf('k', 'r', 'z').map { "crops_${y - n}_$it" } }, l.map { it.id }) }
    @Test fun acresAreAskedForEveryCrop() { val id = "crops_${y - 1}_k"; val q = q(FIVE, id); assertNotNull(wrong(q, of(id to "paddy,maize", "${id}_a_paddy" to "3"))); assertNull(wrong(q, of(id to "paddy,maize", "${id}_a_paddy" to "3", "${id}_a_maize" to "1"))); assertNull(wrong(q, of(id to "fallow")))
        assertNotNull(q.odd(of(id to "paddy", "${id}_a_paddy" to "9", "parcel_acres" to "5"), "paddy")); assertNotNull(wrong(q, of(id to "other", "${id}_a_other" to "3"))) }
    @Test fun surveysFollowTheCrops() { val k = "last_${y - 1}_k"; val l = ids(LAST, of(k to "paddy,maize")); assertTrue("last_${y - 1}_k_paddy_planted" in l); assertFalse("last_${y - 1}_k_maize_planted" in l); assertTrue(listOf("sown", "cut", "yield", "food").all { "last_${y - 1}_k_maize_$it" in l })
        assertEquals(3, pages(LAST, of(k to "fallow")).size); assertEquals(listOf("k", "r", "z").map { "last_${y - 1}_$it" }, ids(LAST, of("crops_${y - 1}_k" to "paddy"))); val c = ids(COMING, of("crops_${y}_k" to "paddy")); assertTrue(listOf("planted", "flower", "cut", "yield", "food").all { "plan_${y}_k_paddy_$it" in c }); assertTrue(c.containsAll(listOf("crops_${y + 1}_r", "crops_${y + 1}_z"))) }
    @Test fun noneAndNoCropStandAlone() { val w = q(PRE, "years"); assertEquals("none", toggle(w, "${y - 1}", "none")); assertEquals("${y - 1}", toggle(w, "none", "${y - 1}")); val c = q(FIVE, "crops_${y - 1}_k"); assertEquals("fallow", toggle(c, "paddy,maize", "fallow")); assertEquals("paddy", toggle(c, "fallow", "paddy")); assertEquals("pump,canal", toggle(q(PRE, "water"), "canal", "pump")) }
    @Test fun preEnrollmentPicksTheFarmers() { val good = mapOf("water" to "pump", "years" to "${y - 1}", "before" to "farm", "other" to "free", "did_awd" to "no", "plant" to "hand"); fun out(x: Map<String, String>) = ruledOut { x[it].orEmpty() }.size
        assertEquals(0, out(good)); assertEquals(0, out(good + ("water" to "canal,rain"))); assertEquals(0, out(good + ("other" to "dunno")))
        listOf("water" to "rain", "years" to "none", "before" to "wild", "before" to "wet", "other" to "flag", "did_awd" to "yes").forEach { assertEquals("$it", 1, out(good + it)) } }
    @Test fun onlyRainStopsAtOnce() { val r = of("water" to "rain"); assertEquals(listOf("", "acres", "water"), ids(PRE, r)); assertTrue("years" in ids(PRE, of("water" to "pump,rain"))); m["done_reg"] = "x"; val b = of("water" to "rain", "acres" to "5", "done_pre" to "x"); assertTrue(full(PRE, b)); assertFalse(isOpen("project", b, false)) }
    @Test fun theComingYearCanStayEmpty() { assertEquals(0, missing(COMING, a)); assertTrue(full(COMING, of("done_coming" to "x"))); val k = "crops_${y}_k"; assertEquals(0, missing(COMING, of(k to "paddy"))); assertEquals(0, missing(COMING, of(k to "paddy", "plan_${y}_k_paddy_food" to "urea"))); assertTrue(missing(END, of("end_${endSeason(a).y}_k" to "paddy")) > 3) }
    /** Nothing that the baseline survey has is asked again, and the survey is about this year. */
    @Test fun theEndOfSeasonRepeatsNothing() { val now = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR); val next = "base_year" to "${now + 1}"; val e = "end_${now}_k"; 
        fun asks(a: A) = ids(END, a).filter { it != "" }
        assertEquals(now, endSeason(of(next)).y); assertEquals(listOf("${e}_paddy_flower"), asks(of(next, "last_${now}_k" to "paddy,maize"))); assertTrue(asks(of(next, "last_${now}_k" to "maize")).isEmpty()); assertTrue(full(END, of(next, "last_${now}_k" to "maize", "done_end" to "x")))
        val plan = arrayOf("base_year" to "$now", "crops_${now}_k" to "paddy", "crops_${now}_k_a_paddy" to "3", "plan_${now}_k_paddy_planted" to "$now-06-20", "plan_${now}_k_paddy_food" to "none")
        assertEquals(listOf("${e}_same"), asks(of(*plan))); assertEquals(listOf("${e}_same") + listOf("sown", "flower", "cut", "yield").map { "${e}_paddy_$it" }, asks(of(*plan, "${e}_same" to "yes"))); assertTrue("${e}_paddy_food" in asks(of(*plan, "${e}_same" to "no", e to "paddy"))) }
    /** The same questions as in web/test.mjs. */
    @Test fun theAdvisorKnowsTheOwnAnswers() { val s = subjects(File("src/main/assets/mine.txt").readLines()); val web = File("../web/test.mjs").readText().substringAfter("of Object.entries({").substringBefore("}))"); val l = Regex("\"([^\"]+)\": \"([a-z_]*)\"").findAll(web).toList(); assertTrue(l.size > 30)
        l.forEach { m -> assertEquals(m.groupValues[1], m.groupValues[2], asksAbout(m.groupValues[1], s)) }; val all = listOf("How old are you?" to "45", "Mobile number" to "1"); assertEquals("45", closest("how old are you", all)?.second); assertNull(closest("my leaves are old and yellow", all)) }
    @Test fun fertilisersOfACrop() { val id = "last_${y - 1}_k_paddy_food"; val k = "last_${y - 1}_k" to "paddy"; val q = q(LAST, id, of(k)); assertEquals(listOf("urea", "dap", "zinc", "mop", "none"), q.opts.map { it.id }); assertNotNull(wrong(q, of(k, id to "urea"))); assertNull(wrong(q, of(k, id to "none")))
        val b = of(k, id to "urea", "${id}_n_urea" to "2", "${id}_kg_urea" to "45"); assertNull(wrong(q, b)); assertEquals(90.0, foodKg(id, "urea", b)!!, .001); assertNotNull(wrong(q, of(k, id to "urea", "${id}_n_urea" to "20", "${id}_kg_urea" to "45")))
        for (s in "krz") cropsOf(s).forEach { c -> assertTrue(foods(c.id).isNotEmpty()); assertEquals("dk", varieties(c.id).last().id); assertEquals(varieties(c.id).size, varieties(c.id).map { it.id }.toSet().size) } }
    @Test fun placesAreFoundWithoutInternet() { fun f(n: String) = File("src/main/assets/villages/$n.txt").readLines().asSequence()
        fun at(lat: Double, lon: Double) = spotAt(lat, lon) { f(it) }
        val p = at(30.34, 76.38)!!; println("SPOT ${p.state} ${p.district} ${p.block} ${p.village}"); assertEquals("punjab", p.state); assertEquals("Patiala", p.district); assertTrue(p.block != "" && p.village != ""); assertTrue(p.village in blocksIn(f("punjab"), "Patiala").second.first { it.name == p.block }.villages)
        for ((lat, lon, s) in listOf(Triple(19.07, 72.88, "maharashtra"), Triple(20.46, 85.88, "odisha"), Triple(10.79, 79.14, "tamil_nadu"), Triple(26.75, 94.2, "assam"), Triple(28.61, 77.21, "delhi"))) at(lat, lon).let { println("SPOT $s: ${it?.state} ${it?.district} ${it?.block} ${it?.village}"); assertEquals(s, it?.state) }; assertNull(at(51.5, 0.1)) }
    @Test fun theNearestVillagesAreOffered() { val l = around(30.3521, 76.3524) { n -> File("src/main/assets/villages/$n.txt").readLines().asSequence() }; assertEquals(7, l.size); assertTrue(l[0].first.city); assertEquals("Patiala", l[0].first.village); val v = l.drop(1); assertTrue(v[0].second < 1.5); assertEquals(v.map { it.second }.sorted(), v.map { it.second }); assertTrue(v.map { it.first.block }.toSet().size > 1) }
    @Test fun theLandRecordOfTheStateComesFirst() { assertEquals("jamabandi", landRecords("punjab")[0].id); assertEquals("satbara", landRecords("maharashtra")[0].id); assertEquals("other", landRecords("").last().id); val q = q(FARM, "land_record_type"); assertNotNull(wrong(q, of("land_record_type" to "other"))); assertNull(wrong(q, of("land_record_type" to "other", "land_record_type_other" to "Fard badar"))) }
    @Test fun namesInEveryLanguage() { assertEquals("Gurseet Singh", nameIn("Gurseet Singh", "en")); assertEquals("सुरेश कुमार", nameIn("Suresh Kumar", "hi")); assertEquals("गुरप्रीत सिंह", nameIn("Gurpreet Singh", "hi")); assertEquals("ਗੁਰਪ੍ਰੀਤ ਸਿੰਘ", nameIn("Gurpreet Singh", "pa")); assertEquals("Suresh Kumar", nameIn("सुरेश कुमार", "en")); assertEquals("సురేశ్ కుమార్", nameIn("Suresh Kumar", "te"))
        for (n in listOf("Gurseet Singh", "Harpreet Kaur", "Suresh Kumar", "Ramesh Yadav", "Lakshmi Devi", "Balwinder Singh", "Mohammad Ali", "Bipin Mondal", "Murugan", "Venkatesh Reddy", "Kanhaiya Lal", "Sunita", "Raju Patil")) println("NAME $n: " + LANGS.filter { it.first != "en" }.joinToString(" | ") { nameIn(n, it.first) })
        for ((c, _) in LANGS) assertTrue(c, written(nameIn("Harjit Mehra", c), c)); println("BACK " + listOf("गुरसीत सिंह", "ਹਰਪ੍ਰੀਤ ਕੌਰ", "রমেশ মণ্ডল", "முருகன்", "రామారావు").joinToString { nameIn(it, "en") }) }
    @Test fun farmIdHasTheFormOfPadiaField() { val f = of("village" to "Lakhowal", "block" to "Pakhowal", "district" to "Patiala", "name" to "S. Gurseet Singh", "phone" to "9876543210"); assertTrue(farmId(f), Regex("LA_PA_PA_GURSE_PLT_\\d{4}").matches(farmId(f))); assertEquals(farmId(f), farmId(f))
        val g = of("village" to "Lakhowal", "block" to "Pakhowal", "district" to "Patiala", "name" to "Gurseet", "phone" to "9876543211"); assertNotEquals(farmId(f), farmId(g)); assertTrue(farmId(of("name" to "गुरदीप")).startsWith("XX_XX_XX_FARM_PLT_")) }
    @Test fun checks() { val p = q(REGISTRATION, "phone"); assertNotNull(wrong(p, of("phone" to "12345"))); assertNull(wrong(p, of("phone" to "9876543210"))); assertNotNull(wrong(q(FARM, "age"), of("age" to "17"))); assertNotNull(wrong(q(FARM, "bank_ifsc"), of("bank_ifsc" to "SBIN1234"))); assertNotNull(wrong(q(PROJECT, "agree_steps"), of("agree_steps" to "awd,pipes")))
        assertNotNull(wrong(q(FARM, "parcel_acres"), of("parcel_acres" to "3", "project_land" to "5"))) }
    @Test fun aadhaarPhotoMustBeCovered() { for (pre in listOf("", "resp_")) { val p = q(PROJECT, "${pre}id_photo"); assertNotNull(wrong(p, of("${pre}id_type" to "aadhaar", "${pre}id_photo" to "1.jpg"))); assertNull(wrong(p, of("${pre}id_type" to "aadhaar", "${pre}id_photo" to "1.jpg", "${pre}id_photo_cover" to "1"))); assertNull(wrong(p, of("${pre}id_type" to "voter", "${pre}id_photo" to "1.jpg"))) } }
    @Test fun fieldOnTheMap() { assertEquals(5.3, acres(flat(spots(field))), .3); assertFalse(crosses(flat(spots(field)))); val l = spots(field); val x = listOf(l[0], l[2], l[1], l[3]); assertTrue(crosses(flat(x))); assertNotNull(wrong(q(FARM, "map"), of("map" to "30.9 75.85;30.9 75.86"))); assertNotNull(q(FARM, "map").odd(of("map" to field, "project_land" to "20"), field)) }
    @Test fun dates() { val a = of("last_${y - 1}_k" to "paddy", "last_${y - 1}_k_paddy_planted" to "${y - 1}-06-20"); val c = q(LAST, "last_${y - 1}_k_paddy_cut", a); assertNotNull(c.wrong(a, "${y - 1}-06-10")); assertNotNull(c.wrong(a, "${y + 3}-10-10")); assertNull(c.odd(a, "${y - 1}-10-10")); assertNotNull(c.odd(a, "${y - 1}-02-10")) }
    @Test fun informationIsShownFirst() { val b = of("respondent" to "farmer", "id_type" to "voter", "id_last4" to "1234", "id_photo" to "1.jpg", "understood" to "yes", "project_land" to "5", "consent" to "yes", "data_sharing" to "yes", "agree_steps" to "awd,pipes,visits,training,credits,one_project"); assertEquals("agreement_note", asked(pages(PROJECT, b)[firstOpen(PROJECT, b)], b)[0].id) }

    /* ---------- inside our app ---------- */
    @Test fun theFieldOfTheAppIsTheSameFieldOnTheMap() { val l = spots(field); val back = spots(onEarth("${l[0].first} ${l[0].second}", flat(l).joinToString(";") { "${it.first} ${it.second}" })); assertEquals(l.size, back.size)
        l.zip(back).forEach { (p, q) -> assertEquals(p.first, q.first, 2e-6); assertEquals(p.second, q.second, 2e-6) } }
    @Test fun aSkippedStepCountsAsDone() { assertTrue(full(FIVE, of("done_five" to "x", "skip_five" to "1"))); assertFalse(full(FIVE, of("done_five" to "x"))); assertTrue(full(PROJECT, of("done_project" to "x", "skip_project" to "1"))) }
    @Test fun thePreEnrollmentHasTheSameAnswers() { val o = FORM.associateBy { it.id }; for (id in listOf("water", "before", "other", "plant")) assertEquals(o[id]!!.opts.map { it.id }, q(PRE, id, of("water" to "pump")).opts.map { it.id }); assertTrue("did_awd" in o); assertEquals(listOf("water", "years", "before", "other", "plant"), ALARM.map { it.id }) }

    /** A Demo Farmer without an answer is not in the list of enrolled farmers. Everything else is. */
    @Test fun onlyFilledFormsAreListed() { val m = mapOf("phone" to "5512345678", "name" to "Demo Farmer", "code" to "PF 3000", "p.name" to "Demo Farmer"); assertTrue(untouched(m)); assertFalse(untouched(m + ("acres" to "2"))); assertFalse(untouched(m + ("name" to "Asha"))); assertFalse(untouched(m + ("phone" to "9876543210"))); assertFalse(untouched(mapOf("p.name" to "Asha", "p.phone" to "9876543210"))) }

    /* ---------- the languages ---------- */
    private val dir = File("../languages"); private fun lines(c: String) = File(dir, "$c.txt").readLines().filter { it.isNotBlank() }
    private val texts = Regex("\"([^\"\\n]*+)\",\\s*\"([^\"\\n]*[\\u0900-\\u097F][^\"\\n]*)\"")
    @Test fun everyTextIsInEveryLanguage() { val en = lines("en"); assertEquals(en.size, en.toSet().size)
        for (f in listOf("Project.kt", "MapView.kt", "Field.kt", "Mine.kt")) texts.findAll(File("src/main/java/earth/padiahorizon/farmer/$f").readText()).map { it.groupValues[1] }.filter { x -> x.none { it in 'ऀ'..'ॿ' } && Regex("[A-Za-z]{2}").containsMatchIn(x) && x != "hi" && x != "Your place" }.forEach { assertTrue("$f: $it", it in en) }
        val hole = Regex("\\{\\d}"); for ((c, _) in LANGS.filter { it.first != "hi" && it.first != "en" }) { val l = lines(c); assertEquals(c, en.size, l.size); en.zip(l).forEach { (e, t) -> assertEquals("$c: $e", hole.findAll(e).map { it.value }.toSet(), hole.findAll(t).map { it.value }.toSet()) } } }
    @Test fun theChosenLanguageChangesTheQuestions() { val all = all + PIPE + READ; val en = all.map { it.text }; for ((c, _) in LANGS.filter { it.first != "en" }) { speakIn(c) { lines(it) }; assertEquals(c, lang); all.forEachIndexed { i, s -> if (s !== REGISTRATION || c == "hi") assertNotEquals("$c ${s.id}", en[i], s.text) }   /* "Your place" is new: only Hindi so far */; assertTrue(c, q(FIVE, "crops_${y - 1}_k").text.contains("${y - 1}")) } }

    @Test fun skippingInTheDemoHidesNoPage() { val none: A = { "" }; val seen: A = { if (it.startsWith("seen_")) "1" else "" }
        assertEquals(9, pages(PROJECT, seen).size); assertTrue(pages(FARM, seen).size > pages(FARM, none).size)
        val no: A = { if (it == "consent") "no" else seen(it) }   // a real answer always wins
        assertTrue(pages(PROJECT, no).none { p -> p.qs.any { it.id == "agree_sign" } }) }
}
