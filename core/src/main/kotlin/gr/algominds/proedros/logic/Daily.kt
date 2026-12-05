package gr.algominds.proedros.logic

import gr.algominds.proedros.logic.Career.Companion.eur
import gr.algominds.proedros.logic.Career.Companion.roundK
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Ένα email του προέδρου. Αποθηκεύεται ως είδος + ορίσματα, το κείμενο και οι επιλογές φτιάχνονται από το MailBook. */
class Mail(val id: Int, val kind: String, val a: List<String>, val day: Int, val deadline: Int) {
    var read = false
    var done = false
    var result = ""
    var expired = false
}

class DayReport(val newMails: List<Mail>, val expired: List<String>, val urgent: Int, val notes: List<String>)

/**
 * Η καθημερινότητα του προέδρου (έκδοση PC): ημερολόγιο μέρα με τη μέρα, 3 ώρες ανά μέρα,
 * email που παίρνει φωτιά, προσωπική περιουσία, επιχείρηση, εμπορικό τμήμα, social, κρυπτο, οικογένεια.
 */
class Daily(private val c: Career) {
    companion object {
        /** Ενεργό μόνο στο PC προς το παρόν. */
        var on = false
        const val HOURS = 3
        private val DOW = listOf("Κυριακή", "Δευτέρα", "Τρίτη", "Τετάρτη", "Πέμπτη", "Παρασκευή", "Σάββατο")
        private val MON = listOf("Ιανουαρίου", "Φεβρουαρίου", "Μαρτίου", "Απριλίου", "Μαΐου", "Ιουνίου", "Ιουλίου", "Αυγούστου", "Σεπτεμβρίου", "Οκτωβρίου", "Νοεμβρίου", "Δεκεμβρίου")
        private val MONS = listOf("Ιαν", "Φεβ", "Μαρ", "Απρ", "Μαΐ", "Ιουν", "Ιουλ", "Αυγ", "Σεπ", "Οκτ", "Νοε", "Δεκ")
        private val DOWS = listOf("Κυρ", "Δευ", "Τρί", "Τετ", "Πέμ", "Παρ", "Σάβ")

        /** Μέρες από 1/1/1970 (αλγόριθμος H. Hinnant). */
        fun daysFromCivil(y0: Int, m: Int, d: Int): Int {
            val y = if (m <= 2) y0 - 1 else y0
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097 + doe - 719468
        }
        fun civil(z0: Int): Triple<Int, Int, Int> {
            val z = z0 + 719468
            val era = (if (z >= 0) z else z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = if (mp < 10) mp + 3 else mp - 9
            return Triple(if (m <= 2) y + 1 else y, m, d)
        }
    }

    private val r get() = c.rnd

    // ---------------- Ημερολόγιο ----------------
    var today = -4
    var hours = HOURS
    private var slotCache: IntArray? = null
    private var slotSeason = -1

    private fun epoch0(): Int {
        val s = c.schedule(); val first = s.indexOfFirst { it.kind == WeekKind.LEAGUE }.coerceAtLeast(0)
        return daysFromCivil(2025 + c.season, 8, 22) - slotDays()[first]
    }
    fun slotDays(): IntArray {
        val s = c.schedule()
        val key = s.size * 1000 + s.count { it.kind == WeekKind.LEAGUE }
        if (slotCache != null && slotSeason == key) return slotCache!!
        val out = IntArray(s.size)
        for (i in 1 until s.size) {
            val prev = s[i - 1].kind; val cur = s[i].kind
            out[i] = out[i - 1] + when { cur != WeekKind.LEAGUE -> 3; prev != WeekKind.LEAGUE -> 4; else -> 7 }
        }
        slotCache = out; slotSeason = key
        return out
    }
    fun matchDay(): Int = slotDays()[c.weekIdx.coerceIn(0, slotDays().size - 1)]
    fun daysLeft(): Int = matchDay() - today
    val matchToday get() = daysLeft() <= 0

    fun dateLong(day: Int = today): String {
        val e = epoch0() + day
        val (_, m, d) = civil(e)
        return "${DOW[((e + 4) % 7 + 7) % 7]} $d ${MON[m - 1]}"
    }
    fun dateShort(day: Int): String {
        val e = epoch0() + day
        val (_, m, d) = civil(e)
        return "${DOWS[((e + 4) % 7 + 7) % 7]} $d ${MONS[m - 1]}"
    }
    fun year(day: Int = today): Int = civil(epoch0() + day).first

    // ---------------- Δύο πορτοφόλια και επιχείρηση ----------------
    var wallet = 0
    var bizHealth = 70
    val bizName get() = when (c.profession) {
        Profession.SMUGGLER -> "Πρατήρια «Ο Κάμπος»"
        Profession.NIGHTCLUB -> "Club «Πάνθηρας»"
        Profession.CONTRACTOR -> "«Μπετό Κάμπου ΑΕ»"
        Profession.SHIPOWNER -> "Ναυτιλιακή «Κύμα»"
        Profession.LAWYER -> "Δικηγορικό γραφείο"
        Profession.MP -> "Πολιτικό γραφείο"
    }
    fun bizMul(): Float = 0.5f + bizHealth / 125f
    /** Από την τσέπη του προέδρου στο ταμείο. */
    fun inject(v: Int): Boolean { if (v <= 0 || wallet < v) return false; wallet -= v; c.book("Χρήματα από τον πρόεδρο", v); return true }
    /** Από το ταμείο στην τσέπη του προέδρου. Νόμιμο; Περίπου. */
    fun withdraw(v: Int): Boolean { if (v <= 0 || c.money < v) return false; c.book("«Αμοιβή» προέδρου", -v); wallet += v; c.heat += max(1, v / 50_000); return true }

    // ---------------- Εμπορικό ----------------
    var boutique = 0
    var kitStyle = 0
    var kitHit = 1f
    var kitChosenSeason = 0
    val sponsors = mutableListOf<Triple<String, Int, Boolean>>()
    var naming = ""
    var boost = 0
    fun boutiqueCost(): Int = when (boutique) { 0 -> 60_000; 1 -> 120_000; 2 -> 250_000; else -> 0 }
    val boutiqueName get() = when (boutique) { 0 -> "Καμία (πουλάνε κασκόλ στο περίπτερο)"; 1 -> "Μπουτίκ στο γήπεδο"; 2 -> "Μπουτίκ και e-shop"; else -> "Megastore στη Λάρισα" }
    val kitName get() = when (kitStyle) { 1 -> "τολμηρή (με τρακτέρ)"; 2 -> "ρετρό του '97"; else -> "κλασική κυανέρυθρη" }
    fun merchMonthly(): Int {
        if (boutique == 0) return roundK(c.fans * 60f)
        val base = boutique * (c.fans * 180f + followers / 25f) * kitHit * (1f + boost / 100f)
        return roundK(base)
    }
    fun sponsorsMonthly(): Int = sponsors.sumOf { it.second } + if (naming.isNotEmpty()) 25_000 else 0

    // ---------------- Social ----------------
    var followers = 15_000
    val posts = ArrayDeque<String>()
    fun followersTxt(): String = if (followers >= 1_000_000) "%.1fM".format(followers / 1_000_000f) else if (followers >= 1000) "${followers / 1000}K" else "$followers"

    // ---------------- Κρυπτο ----------------
    var coin = false
    var coinPrice = 1f
    var coinStake = 100_000
    val coinHist = ArrayDeque<Float>()
    var coinDrift = 0f
    fun coinValue(): Int = (coinPrice * coinStake).toInt()

    // ---------------- Οικογένεια ----------------
    var family = 65

    // ---------------- Email ----------------
    val mails = mutableListOf<Mail>()
    private var nextId = 1
    /** Προγραμματισμένες συνέπειες: (μέρα, είδος, ορίσματα). */
    val scheduled = mutableListOf<Triple<Int, String, List<String>>>()
    var autoDelegate = true
    var signings = 0
    var lastUs = -1; var lastThem = -1
    /** Η αναφορά του πρωινού μετά τον αγώνα, για να τη δείξει το γραφείο. */
    var pendingReport: DayReport? = null
    val flags = mutableMapOf<String, Int>()
    fun flag(k: String) = flags[k] ?: 0

    fun unread(): Int = mails.count { !it.done && !it.read }
    fun open(): List<Mail> = mails.filter { !it.done }
    fun urgentOpen(): Int = mails.count { !it.done && it.deadline - today <= 1 }

    fun add(kind: String, args: List<String> = emptyList(), deadline: Int = 3): Mail {
        val m = Mail(nextId++, kind, args, today, today + deadline)
        mails.add(0, m)
        while (mails.size > 120) mails.removeAt(mails.size - 1)
        return m
    }
    fun later(days: Int, kind: String, args: List<String> = emptyList()) { scheduled += Triple(today + days, kind, args) }

    // ---------------- Ροή ----------------

    fun reset(startWallet: Int) {
        today = -4; hours = HOURS; wallet = startWallet; bizHealth = 70; boutique = 0; kitStyle = 0; kitHit = 1f; kitChosenSeason = 0
        sponsors.clear(); naming = ""; boost = 0; followers = 15_000; posts.clear(); coin = false; coinPrice = 1f; coinStake = 100_000; coinHist.clear(); coinDrift = 0f
        family = 65; mails.clear(); nextId = 1; scheduled.clear(); autoDelegate = true; signings = 0; lastUs = -1; lastThem = -1; flags.clear(); pendingReport = null; slotCache = null
    }

    fun newSeason() {
        today = Int.MIN_VALUE; hours = HOURS; slotCache = null
        flags.remove("promise"); scheduled.clear()
        mails.removeAll { it.done }
    }

    /** Η νέα «εβδομάδα» αγώνα ξεκινά την επόμενη μέρα του προηγούμενου αγώνα. */
    fun startWeek() {
        if (today == Int.MIN_VALUE) {
            today = matchDay() - 5
            if (on) { add("welcome_season", listOf(c.season.toString()), 6); if (kitChosenSeason != c.season) add("kit_designer", deadline = 5) }
        }
        if (today >= matchDay()) today = matchDay() - 1
    }

    fun matchPlayed(us: Int, them: Int) {
        lastUs = us; lastThem = them
        today = matchDay() + 1; hours = HOURS
        if (coin) coinDrift += if (us > them) 0.05f else if (us < them) -0.06f else 0f
        if (us > them) followers += followers / 100 + r.nextInt(50, 400)
    }

    /** Πρωινό μετά τον αγώνα: τα πρώτα email της νέας εβδομάδας. */
    fun morning(): DayReport = tick(advance = false)

    fun nextDay(): DayReport {
        if (matchToday) return DayReport(emptyList(), emptyList(), 0, emptyList())
        return tick(advance = true)
    }

    private fun tick(advance: Boolean): DayReport {
        if (advance) { today++; hours = HOURS }
        val notes = mutableListOf<String>()
        // Λήξεις
        val exp = mutableListOf<String>()
        for (m in mails.filter { !it.done && it.deadline < today }) {
            val v = MailBook.view(c, m)
            val st = v.deleg?.let { c.staff.members[it] }
            val txt = if (autoDelegate && st != null) {
                val pick = delegatePick(v, st.quality).let { if (v.opts[it].enabled && v.opts[it].hours == 0) it else v.def }
                "Το ανέλαβε ο ${st.name}. " + v.opts[pick].run()
            } else "Δεν απάντησες. " + v.opts[v.def].run()
            m.done = true; m.expired = true; m.result = txt
            exp += "${v.subject}: $txt"
        }
        // Καθημερινά
        if (today % 2 == 0) bizHealth = max(0, bizHealth - 1)
        family = max(0, family - 1)
        boost = max(0, boost - 2)
        if (coin) {
            val n = (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) * 0.09f
            coinPrice = (coinPrice * exp(n + coinDrift - 0.04f * kotlin.math.ln(coinPrice.coerceAtLeast(0.05f)))).coerceIn(0.02f, 9f)
            coinDrift *= 0.6f
            coinHist.addLast(coinPrice); while (coinHist.size > 60) coinHist.removeFirst()
        }
        followers = max(1000, followers - followers / 200)
        // Προγραμματισμένα
        for (s in scheduled.filter { it.first <= today }) { add(s.second, s.third, 3) }
        scheduled.removeAll { it.first <= today }
        // Νέα email
        val fresh = mutableListOf<Mail>()
        var n = (if (r.nextFloat() < 0.85f) 1 else 0) + (if (r.nextFloat() < 0.45f) 1 else 0) + (if (c.heat >= 60 && r.nextFloat() < 0.3f) 1 else 0) + (if (c.difficulty == Difficulty.HARD && r.nextFloat() < 0.25f) 1 else 0) - (if (open().size >= 7) 2 else 0)
        if (!advance) n += 1
        repeat(n.coerceAtLeast(0)) { MailBook.generate(c, this)?.let { fresh += it } }
        val urgent = mails.count { !it.done && it.deadline - today <= 1 }
        return DayReport(fresh + mails.filter { it.day == today && it !in fresh && !it.done }, exp, urgent, notes)
    }

    fun delegatePick(v: MailView, q: Int): Int = if (r.nextFloat() < 0.35f + q * 0.13f) v.best else v.def

    /** Τα μηνιαία της καθημερινότητας: εισόδημα επιχείρησης, εμπορικό, χορηγοί. */
    fun monthly(inc: Int, lines: MutableList<Pair<String, Int>>, notes: MutableList<String>): Int {
        val toClub = (inc * 0.6f).toInt()
        val toWallet = ((inc - toClub) * bizMul()).toInt()
        wallet += toWallet
        lines += "Σταθερή εισφορά προέδρου" to toClub
        notes += "Η επιχείρηση ($bizName) απέδωσε ${eur(toWallet)} στην προσωπική σου περιουσία."
        val merch = merchMonthly(); c.money += merch; lines += "Μπουτίκ και φανέλες" to merch
        val sp = sponsorsMonthly(); if (sp > 0) { c.money += sp; lines += "Μικροί χορηγοί" to sp }
        val shady = sponsors.count { it.third }; if (shady > 0) c.heat += shady * 2
        if (c.money < 0 && wallet > 0 && c.staff.has(StaffRole.FINANCE)) {
            val need = min(wallet, -c.money + 50_000); wallet -= need; c.money += need
            lines += "Ο οικονομικός διευθυντής έβαλε από την τσέπη σου" to need
        }
        return toClub
    }

    // ---------------- Δραστηριότητες (ώρες) ----------------

    class Act(val name: String, val desc: String, val cost: Int, val enabled: Boolean, val run: () -> Dialog?)

    fun acts(): List<Act> {
        val h = hours
        return listOf(
            Act("Στην επιχείρηση", "$bizName · υγεία $bizHealth%", 1, h >= 1) { hours--; bizHealth = min(100, bizHealth + 12 + r.nextInt(6)); val tip = if (r.nextFloat() < 0.25f) { val v = roundK(8_000f + r.nextInt(20_000)); wallet += v; " Έκλεισες και μια δουλειά: +${eur(v)}." } else ""
                ok("Στην επιχείρηση", when (c.profession) {
                    Profession.NIGHTCLUB -> "Πέρασες από το μαγαζί. Ο μπάρμαν σου θύμισε ότι το Σάββατο έρχεται «τραγουδιστής πρώτης γραμμής».$tip"
                    Profession.SMUGGLER -> "Μέτρησες τα «φορτία». Όλα στη θέση τους. Σχεδόν όλα.$tip"
                    Profession.CONTRACTOR -> "Επισκέφτηκες το εργοτάξιο. Ο εργοδηγός σε διαβεβαίωσε ότι «το μπετό είναι μπετό».$tip"
                    Profession.SHIPOWNER -> "Τηλεδιάσκεψη με τον καπετάνιο. Το πλοίο είναι κάπου στον Ινδικό. Μάλλον.$tip"
                    Profession.LAWYER -> "Υπέγραψες τρία δικόγραφα χωρίς να τα διαβάσεις. Έτσι γίνεται στα μεγάλα γραφεία.$tip"
                    Profession.MP -> "Πήγες στη Βουλή. Ψήφισες κάτι. Δεν θυμάσαι τι.$tip"
                }) },
            Act("Στην προπόνηση", "Ηθικό, αλλά ο προπονητής ίσως ενοχληθεί", 1, h >= 1) { hours--
                c.morale = min(100, c.morale + 3)
                val annoyed = r.nextFloat() < 0.35f
                if (annoyed) c.coachMood = max(0, c.coachMood - 4)
                ok("Στην προπόνηση", if (annoyed) "Οι παίκτες χάρηκαν που σε είδαν. Ο ${c.coachName} λιγότερο: «Πρόεδρε, εδώ δουλεύουμε.»" else "Μοίρασες κουλούρια και χτυπήματα στην πλάτη. Το ηθικό ανέβηκε.") },
            Act("Ανάρτηση στα social", "${followersTxt()} ακόλουθοι", 1, h >= 1) { postDialog() },
            Act("Γεύμα με επιχειρηματίες", "Χορηγίες και γνωριμίες", 1, h >= 1) { hours--
                if (r.nextFloat() < 0.55f) { add("sponsor_offer", MailBook.argsFor(c, "sponsor_offer") ?: emptyList(), 4); ok("Γεύμα", "Μετά το τρίτο τσίπουρο, κάποιος είπε «να βάλουμε ένα σήμα στο μανίκι». Θα σου στείλει email.") }
                else ok("Γεύμα", "Πολύ φαγητό, πολλές υποσχέσεις, κανένα συμβόλαιο. Πλήρωσες εσύ.").also { wallet = max(0, wallet - 600) } },
            Act("Καφές με δημοσιογράφο", "Καλύτερος Τύπος", 1, h >= 1) { hours--
                c.media = min(100, c.media + 4)
                ok("Καφές", if (c.heat >= 40) "Ο δημοσιογράφος σού είπε «off the record» ότι η εισαγγελία κάτι ψάχνει. Μετά ζήτησε να πληρώσεις τον καφέ." else "Του έδωσες «αποκλειστικό» για μια μεταγραφή που δεν θα γίνει ποτέ. Χάρηκε πολύ.") },
            Act("Στην οικογένεια", "Οικογένεια $family%", 1, h >= 1) { hours--; family = min(100, family + 14)
                ok("Στο σπίτι", listOf("Έφαγες μεσημεριανό στο σπίτι. Η γυναίκα σου ρώτησε αν είσαι άρρωστος.", "Πήγες τον μικρό στο ποδόσφαιρο. Έβαλε γκολ. Του έταξες συμβόλαιο.", "Έκατσες με τη μάνα σου. Σου είπε ότι ο προπονητής «δεν της αρέσει στα μάτια».").random(r)) },
            Act("Φιλανθρωπία", "−θερμοκρασία · 10.000 € από την τσέπη σου", 1, h >= 1 && wallet >= 10_000) { hours--; wallet -= 10_000; c.heat = max(0, c.heat - 4); c.fans = min(100, c.fans + 1); c.media = min(100, c.media + 2)
                ok("Φιλανθρωπία", listOf("Δώρισες ασθενοφόρο στο κέντρο υγείας. Με το σήμα του συλλόγου στο καπό. Και στις πόρτες.", "Μοίρασες τρόφιμα στο χωριό. Οι κάμερες ήταν εκεί κατά σύμπτωση.", "Χρηματοδότησες την παιδική χορωδία. Το πρώτο τραγούδι ήταν ο ύμνος της ομάδας.").random(r)) },
            Act("Τραπέζι με παράγοντες", "Σχέσεις με προέδρους, λίγη θερμοκρασία", 1, h >= 1) { hours--
                val t = (1 until Teams.N).random(r); c.rel(t, 6); c.heat += 1
                ok("Τραπέζι", "Βραδινό με τον πρόεδρο της ${Teams.defs[t].short}. Γελάσατε, πίνατε, κανείς δεν μίλησε για διαιτητές. Όλοι μιλούσαν για διαιτητές.") },
            if (coin) Act("Tweet για το PouthenaCoin", "Τιμή ${"%.2f".format(coinPrice)} €", 1, h >= 1) { hours--
                val up = (0.08f + r.nextFloat() * 0.22f) / (1f + coinPrice / 2f); coinPrice = (coinPrice * (1f + up)).coerceAtMost(9f); c.heat += 2
                coinHist.addLast(coinPrice)
                ok("To the moon", "«PouthenaCoin: το μόνο νόμισμα με τρακτέρ στο λογότυπο. To the moon!» Η τιμή ανέβηκε ${(up * 100).toInt()}%. Η Επιτροπή Κεφαλαιαγοράς σε ακολουθεί.") }
            else Act("Στον παπά του χωριού", "Ηθικό και λίγη «βοήθεια από ψηλά»", 1, h >= 1) { hours--; c.morale = min(100, c.morale + 2); c.fans = min(100, c.fans + 1)
                ok("Στην εκκλησία", "Άναψες ένα κερί για κάθε παίκτη. Για τον αριστερό μπακ άναψες δύο.") },
        )
    }

    fun postDialog(): Dialog = Dialog("Ανάρτηση", "Τι ανεβάζεις σήμερα; (${followersTxt()} ακόλουθοι)", listOf(
        Choice("Meme για τον επόμενο αντίπαλο") { post(0) },
        Choice("Παρασκήνιο από τα αποδυτήρια") { post(1) },
        Choice("Live από το γραφείο, χωρίς σενάριο") { post(2) },
        Choice("Προσφορά της μπουτίκ (−20% με τον κωδικό ΤΡΑΚΤΕΡ)", boutique > 0) { post(3) },
        Choice("Άσ' το") { null },
    ))

    private fun post(k: Int): Dialog {
        hours--
        val viral = r.nextFloat() < 0.15f
        val o = c.opp()
        val (gain, text) = when (k) {
            0 -> { c.fans = min(100, c.fans + 2); c.heat += 1; (0.02f + r.nextFloat() * 0.04f) to "Ανέβασες τον πρόεδρο της ${o.short} ως ψάρι σε ενυδρείο. Οι δικοί σου έπαθαν πλάκα." }
            1 -> { c.morale = min(100, c.morale + 2); (0.01f + r.nextFloat() * 0.02f) to "Βίντεο από τα αποδυτήρια: ο τερματοφύλακας χορεύει τσάμικο. Τα παιδιά το λάτρεψαν." }
            2 -> if (r.nextBoolean()) (0.05f to "Live 40 λεπτών. Έκανες πλάκα, απάντησες σε σχόλια, υποσχέθηκες «μεγάλη μεταγραφή». Τα κανάλια το έπαιξαν.")
                 else { c.heat += 3; c.media = max(0, c.media - 3); 0.03f to "Στο live ξέχασες ότι ήσουν on air και είπες για «τα λεφτά του διαιτητή». Το έκοψες. Αργά." }
            else -> { boost += 25; 0.005f to "Η προσφορά έπιασε. Η μπουτίκ έχει ουρά μέχρι το περίπτερο." }
        }
        val mul = if (viral) 3f else 1f
        val add = (min(followers * gain, 2_500f + followers * 0.002f) * mul).toInt()
        followers += add
        posts.addFirst((if (viral) "VIRAL! " else "") + text.substringBefore('.') + "."); while (posts.size > 6) posts.removeLast()
        return ok(if (viral) "VIRAL!" else "Ανάρτηση", text + "\n\n+${add} ακόλουθοι." + if (viral) " Έγινες viral. Σε ξέρουν μέχρι τη Βραζιλία." else "")
    }

    fun boutiqueDialog(): Dialog {
        val cost = boutiqueCost()
        return Dialog("Εμπορικό", "Μπουτίκ: $boutiqueName\nΦανέλα: $kitName\nΈσοδα μήνα από φανέλες και αναμνηστικά: περίπου ${eur(merchMonthly())}\n\nΟι πωλήσεις ανεβαίνουν με τους οπαδούς, τους ακόλουθους και το πόσο «έπιασε» η φανέλα.", listOfNotNull(
            if (boutique < 3) Choice("${if (boutique == 0) "Άνοιξε μπουτίκ" else "Αναβάθμιση"} · ${eur(cost)} από το ταμείο", c.money >= cost) { c.book("Επένδυση στην μπουτίκ", -cost); boutique++; ok("Εμπορικό", "Έγινε: $boutiqueName. Ο δήμαρχος ήρθε στα εγκαίνια και πήρε δωρεάν κασκόλ.") } else null,
            Choice("Πίσω") { null },
        ))
    }

    fun coinDialog(): Dialog {
        if (!coin) return Dialog("PouthenaCoin", "Δεν έχεις ακόμα νόμισμα. Περίμενε email από τον «κρυπτο-σύμβουλο».", listOf(Choice("Εντάξει") { null }))
        return Dialog("PouthenaCoin", "Τιμή: ${"%.2f".format(coinPrice)} €\nΤα δικά σου κέρματα αξίζουν: ${eur(coinValue())}\n\nΑν πουλήσεις, η τιμή θα καταρρεύσει. Οι οπαδοί που αγόρασαν θα το θυμούνται.", listOf(
            Choice("Πούλα τα δικά σου (${eur(coinValue())})", coinStake > 0) {
                val v = coinValue(); wallet += v; coinStake = 0; coinPrice *= 0.3f; c.fans = max(0, c.fans - 10); c.heat += 8
                later(2, "crypto_angry")
                if (v > 300_000 && r.nextFloat() < 0.5f && c.pendingCourt == null) c.addCase("Απάτη με κρυπτονόμισμα", 45)
                ok("Rug pull", "Πούλησες όλα τα κέρματα: +${eur(v)} στην προσωπική σου περιουσία. Το γράφημα έκανε βουτιά. Στα σχόλια σε λένε «Λύκο της Ψαροκόστενας».")
            },
            Choice("Κράτα τα") { null },
        ))
    }

    // ---------------- Αποθήκευση ----------------

    private fun esc(s: String) = s.replace("§", "").replace("¦", "").replace("¤", "").replace("\n", "⏎")
    private fun unesc(s: String) = s.replace("⏎", "\n")

    fun encode(): String {
        val head = listOf(today, hours, wallet, bizHealth, boutique, kitStyle, Math.round(kitHit * 100), kitChosenSeason, followers, if (coin) 1 else 0, Math.round(coinPrice * 1000), coinStake, family, nextId, if (autoDelegate) 1 else 0, signings, boost, lastUs, lastThem).joinToString(",")
        val ms = mails.take(80).joinToString("§") { m -> listOf(m.id, m.kind, m.day, m.deadline, if (m.read) 1 else 0, if (m.done) 1 else 0, if (m.expired) 1 else 0, esc(m.result), m.a.joinToString("¤") { esc(it) }).joinToString("¦") }
        val sch = scheduled.joinToString("§") { "${it.first}¦${it.second}¦${it.third.joinToString("¤") { a -> esc(a) }}" }
        val sp = sponsors.joinToString("§") { "${esc(it.first)}¦${it.second}¦${it.third}" }
        val fl = flags.entries.joinToString("§") { "${it.key}¦${it.value}" }
        val ps = posts.joinToString("§") { esc(it) }
        val ch = coinHist.joinToString(",") { Math.round(it * 1000).toString() }
        return listOf(head, ms, sch, sp, fl, ps, ch, esc(naming)).joinToString("\u0001")
    }

    fun decode(s: String?) {
        if (s.isNullOrEmpty()) { reset((c.profession.startMoney * 0.35f).toInt() / 1000 * 1000); today = Int.MIN_VALUE; return }
        runCatching {
            val p = s.split("\u0001")
            val h = p[0].split(",").map { it.toInt() }
            today = h[0]; hours = h[1]; wallet = h[2]; bizHealth = h[3]; boutique = h[4]; kitStyle = h[5]; kitHit = h[6] / 100f; kitChosenSeason = h[7]
            followers = h[8]; coin = h[9] == 1; coinPrice = h[10] / 1000f; coinStake = h[11]; family = h[12]; nextId = h[13]; autoDelegate = h[14] == 1; signings = h[15]; boost = h[16]; lastUs = h[17]; lastThem = h[18]
            mails.clear()
            p[1].split("§").filter { it.isNotEmpty() }.forEach { v ->
                val f = v.split("¦")
                val m = Mail(f[0].toInt(), f[1], if (f[8].isEmpty()) emptyList() else f[8].split("¤").map { unesc(it) }, f[2].toInt(), f[3].toInt())
                m.read = f[4] == "1"; m.done = f[5] == "1"; m.expired = f[6] == "1"; m.result = unesc(f[7]); mails += m
            }
            scheduled.clear()
            p[2].split("§").filter { it.isNotEmpty() }.forEach { v -> val f = v.split("¦"); scheduled += Triple(f[0].toInt(), f[1], if (f[2].isEmpty()) emptyList() else f[2].split("¤").map { unesc(it) }) }
            sponsors.clear()
            p[3].split("§").filter { it.isNotEmpty() }.forEach { v -> val f = v.split("¦"); sponsors += Triple(unesc(f[0]), f[1].toInt(), f[2].toBoolean()) }
            flags.clear()
            p[4].split("§").filter { it.isNotEmpty() }.forEach { v -> val f = v.split("¦"); flags[f[0]] = f[1].toInt() }
            posts.clear(); p[5].split("§").filter { it.isNotEmpty() }.forEach { posts.addLast(unesc(it)) }
            coinHist.clear(); p[6].split(",").filter { it.isNotEmpty() }.forEach { coinHist.addLast(it.toInt() / 1000f) }
            naming = unesc(p.getOrElse(7) { "" })
        }
    }

    /** Για τα γραφήματα: απλή τυπική απόκλιση (να μη χρειάζεται βιβλιοθήκη). */
    fun coinVol(): Float { if (coinHist.size < 3) return 0f; val m = coinHist.average().toFloat(); return sqrt(coinHist.sumOf { ((it - m) * (it - m)).toDouble() }.toFloat() / coinHist.size) }
}
