package gr.algominds.proedros.logic

import gr.algominds.proedros.logic.Career.Companion.eur
import gr.algominds.proedros.logic.Career.Companion.roundK
import kotlin.math.max
import kotlin.math.min

/**
 * Ιστορία που κρατάει εβδομάδες.
 * kind: 0 σκάνδαλο, 1 σταρ θέλει να φύγει, 2 ερευνητής δημοσιογράφος, 3 κάποιος θέλει τον προπονητή, 4 ατζέντης για ανανέωση.
 * need: αυτή την εβδομάδα περιμένει απάντηση (μήνυμα στο γραφείο).
 */
class Arc(val kind: Int, var step: Int, var target: String, var value: Int, var timer: Int, var need: Boolean)

/** Παιδί της ακαδημίας. Το potential δεν φαίνεται ποτέ ακριβώς: ο σκάουτερ κάνει εκτίμηση με λάθος err. */
class Kid(val p: Player, var potential: Int, var err: Int)

/**
 * Τα «μεγάλα» συστήματα της v1.5: παρεμβάσεις, μνήμη προέδρων, ιστορίες, συμβόλαια, ακαδημία.
 * Ίδιος μηχανισμός σε PC και κινητό. Αλλάζουν μόνο τα ονόματα που έρχονται από το πακέτο δεδομένων.
 */
class Plus(private val c: Career) {
    private val rnd get() = c.rnd

    // ---------- Κατάσταση (αποθηκεύεται) ----------
    /** Χάρες που μας χρωστάει κάθε πρόεδρος. */
    var owes = IntArray(Teams.N)
    /** Κακία που μας κρατάει. */
    var grudge = IntArray(Teams.N)
    /** Μυστικά μας που ξέρει (στημένα που κάναμε μαζί του). */
    var secrets = IntArray(Teams.N)
    /** Τι θυμάται ο καθένας (τελευταία 4). */
    var memo = Array(Teams.N) { mutableListOf<String>() }
    val arcs = mutableListOf<Arc>()
    var academyLvl = 0
    val academy = mutableListOf<Kid>()
    /** Τελευταίος αγώνας πρωταθλήματος, για ένσταση. */
    var lastHome = -1; var lastAway = -1; var lastHg = 0; var lastAg = 0
    var protestOpen = false
    var protestWhy = ""
    /** Σεζόν που ζήτησαν ήδη σταρ/προπονητής, για να μη γίνονται κάθε εβδομάδα. */
    var starSeason = 0
    var coachSeason = 0
    var deadlineSeason = 0
    /** Παίκτες που δανείσαμε σε άλλες ομάδες, επιστρέφουν το καλοκαίρι. */
    val loanedOut = mutableListOf<Player>()

    // ---------- Ανά εβδομάδα (δεν αποθηκεύονται) ----------
    val inbox = ArrayDeque<Dialog>()
    /** Ομάδα που πήρε «πριμ από τρίτους» αυτή την αγωνιστική. */
    var boostTeam = -1

    fun reset() {
        owes = IntArray(Teams.N); grudge = IntArray(Teams.N); secrets = IntArray(Teams.N)
        memo = Array(Teams.N) { mutableListOf() }
        arcs.clear(); academy.clear(); academyLvl = 0
        lastHome = -1; protestOpen = false; protestWhy = ""; starSeason = 0; coachSeason = 0; deadlineSeason = 0; loanedOut.clear()
        inbox.clear(); boostTeam = -1
    }

    private fun league(id: Int) = id in 1 until Teams.N
    private fun pres(id: Int) = Teams.defs[id].president
    fun remember(id: Int, text: String) {
        if (!league(id)) return
        val m = memo[id]
        m += "Σ${c.season}: $text"
        while (m.size > 4) m.removeAt(0)
    }
    private fun charge(lines: MutableList<Pair<String, Int>>, label: String, v: Int) { c.money += v; lines += label to v }

    // =====================================================================
    // 1. ΠΑΡΕΜΒΑΣΕΙΣ
    // =====================================================================

    fun activeCount(): Int {
        val s = c.setup
        return listOf(s.grass > 0, s.hotel, s.pressWar, s.thirdParty >= 0, s.foreignRef, s.ballboys, s.crowdSignal, s.lights, s.plan > 0, s.scouted, s.psy > 0, s.blessed).count { it }
    }

    fun interventionsDialog(): Dialog {
        val n = activeCount()
        val body = buildString {
            append("Μικρά «κόλπα» γύρω από τον αγώνα. Κάθε ένα κοστίζει μία κίνηση της εβδομάδας. Κινήσεις που απομένουν: ${c.movesLeft}.")
            if (n > 0) append("\n\nΕνεργές για αυτόν τον αγώνα: $n.")
            if (protestOpen) append("\n\nΜπορείς να κάνεις ένσταση για τον προηγούμενο αγώνα ($protestWhy).")
        }
        return Dialog("Παρεμβάσεις", body, listOf(
            Choice("Προετοιμασία ομάδας…") { prepDialog() },
            Choice("Πριν τον αγώνα…") { preDialog() },
            Choice("Κατά τη διάρκεια…") { liveDialog() },
            Choice(if (protestOpen) "Ένσταση για τον προηγούμενο αγώνα…" else "Ένσταση (δεν υπάρχει λόγος)", protestOpen) { protestDialog() },
            Choice("Πίσω") { null },
        ))
    }

    private fun canHome(): Boolean = c.isHome() && !c.setup.neutral && !c.exiled()

    private fun preDialog(): Dialog {
        val s = c.setup; val o = c.opp(); val m = c.movesLeft > 0
        val (us, them) = c.matchStrengths()
        val weaker = them > us
        val w = c.week()
        val bigGame = o.bigness >= 2 || o.id == Teams.DERBY || (w.kind == WeekKind.CUP && w.stage >= 2)
        val list = mutableListOf<Choice>()
        list += Choice(if (s.grass > 0) "Γρασίδι ✓" else "Ο επιστάτης του γηπέδου (5.000 €)", m && s.grass == 0 && canHome() && c.money >= 5_000) {
            val advice = if (weaker) "«Με αυτούς, πρόεδρε, λάσπη. Να κολλάει η μπάλα, να μην μπορούν να παίξουν.»" else "«Είμαστε καλύτεροι, πρόεδρε. Κούρεμα σαν τσόχα, να τρέχει η μπάλα.»"
            Dialog("Ο επιστάτης", "Ο κυρ-Σωτήρης ξέρει το γρασίδι καλύτερα από τον προπονητή.\n\n$advice", listOf(
                Choice("Πότισμα μέχρι λάσπη") { c.movesLeft--; s.grass = 1; c.book("Επιστάτης γηπέδου", -5_000); ok("Λάσπη", "Από το βράδυ τρέχουν τα λάστιχα. Το πρωί το γήπεδο μοιάζει με ορυζώνα. Οι τεχνίτες τους θα το μισήσουν.") },
                Choice("Κούρεμα σαν τσόχα") { c.movesLeft--; s.grass = 2; c.book("Επιστάτης γηπέδου", -5_000); ok("Τσόχα", "Το χορτάρι κόπηκε στα δύο εκατοστά. Η μπάλα θα τρέχει. Αυτό βοηθάει όποιον έχει καλύτερους παίκτες.") },
                Choice("Άσ' το όπως είναι") { null },
            )).by(Faces.GROUNDS)
        }
        list += Choice(if (s.hotel) "Ξενοδοχείο ✓" else "Πανηγύρι έξω από το ξενοδοχείο τους (8.000 €)", m && !s.hotel && canHome() && c.money >= 8_000) {
            c.movesLeft--; s.hotel = true; c.book("Ορχήστρα και βεγγαλικά", -8_000); c.heat += 2
            ok("Ξενύχτι", "Μια ορχήστρα με κλαρίνα και ένας «τυχαίος» γάμος θα στηθούν κάτω από τα παράθυρα ${o.gen} ως τις 5 το πρωί. Αν το μάθει ο παρατηρητής, θα υπάρξει πρόστιμο.")
        }
        list += Choice(if (s.pressWar) "Πόλεμος στα κανάλια ✓" else "Πόλεμος στα κανάλια για τη διαιτησία", m && !s.pressWar) {
            c.movesLeft--; s.pressWar = true; s.oppBoughtRef = false; c.media = max(0, c.media - 6); c.heat += 2
            ok("Πόλεμος", "Βγαίνεις σε τρία πάνελ μέσα σε ένα βράδυ: «Αν μας κλέψουν και αυτή την Κυριακή, θα κατέβουμε στο γήπεδο με τα τρακτέρ!» Ο διαιτητής θα σφυρίξει με το βλέμμα στις κάμερες. Οι δημοσιογράφοι σε συμπαθούν λίγο λιγότερο.")
        }
        if (w.kind == WeekKind.LEAGUE && !o.foreign) list += thirdPartyChoice(m)
        list += Choice(if (s.foreignRef) "Ξένος διαιτητής ✓" else "Αίτημα για ξένο διαιτητή (20.000 €)", m && !s.foreignRef && !s.refBought && !c.referee().foreign && !o.foreign && bigGame && c.money >= 20_000) {
            c.movesLeft--; c.book("Αίτημα ξένου διαιτητή", -20_000)
            val avg = (1 until Teams.N).sumOf { c.relations[it] } / (Teams.N - 1f)
            val chance = (0.45f + avg / 200f - (if (c.alliance) 0.2f else 0f)).coerceIn(0.1f, 0.85f)
            if (rnd.nextFloat() < chance) {
                s.foreignRef = true; s.oppBoughtRef = false
                s.referee = Referees.GREEK + rnd.nextInt(Referees.all.size - Referees.GREEK)
                ok("Εγκρίθηκε", "Η ομοσπονδία δέχτηκε. Τον αγώνα θα σφυρίξει ο ${c.referee().name}. Κανείς δεν ξέρει το κινητό του. Ούτε εσύ.")
            } else ok("Απορρίφθηκε", "Η επιτροπή διαιτησίας απάντησε ότι «εμπιστεύεται απόλυτα τους Έλληνες διαιτητές». Τα 20.000 € δεν επιστρέφονται.")
        }
        list += Choice("Πίσω") { interventionsDialog() }
        val hint = if (!canHome()) "\n\nΤα κόλπα με το γήπεδο θέλουν να παίζουμε στην έδρα μας." else ""
        return Dialog("Πριν τον αγώνα", "Τι θα κανονίσεις πριν τη σέντρα;$hint", list).by(Faces.GROUNDS)
    }

    /** Πριμ σε τρίτη ομάδα: δίνεις λεφτά σε όποιον παίζει με έναν αντίπαλό μας στη βαθμολογία. */
    private fun thirdPartyChoice(m: Boolean): Choice {
        val s = c.setup
        val tab = c.table()
        val ourPos = c.position()
        val round = c.week().leagueRound
        val fx = c.fixtures()[round - 1].filter { it.home != Teams.OURS && it.away != Teams.OURS }
        // Ο πιο κοντινός αντίπαλος στη βαθμολογία που δεν παίζει με εμάς.
        val rival = tab.filter { it.id != Teams.OURS && fx.any { f -> f.home == it.id || f.away == it.id } }
            .minByOrNull { kotlin.math.abs(c.position(it.id) - ourPos) + (if (c.position(it.id) > ourPos) 0.5f else 0f) }
        if (rival == null || round > c.regRoundsPublic()) return Choice("Πριμ σε τρίτους (δεν γίνεται τώρα)", false) { null }
        val f = fx.first { it.home == rival.id || it.away == rival.id }
        val helper = if (f.home == rival.id) f.away else f.home
        val price = roundK(35_000f + Teams.defs[rival.id].baseStrength * 600f)
        if (s.thirdParty >= 0) return Choice("Πριμ σε ${Teams.defs[s.thirdParty].short} ✓", false) { null }
        return Choice("Πριμ σε ${Teams.defs[helper].short} για να κόψει ${Teams.defs[rival.id].acc} (${eur(price)})", m && c.money >= price) {
            Dialog("Πριμ από τρίτους", "${Greek.cap1(Teams.defs[rival.id].nom)} (${c.position(rival.id)}η θέση) παίζει με ${Teams.defs[helper].acc}. Ο ${pres(helper)} θα δεχτεί ευχαρίστως ένα «κίνητρο» ${eur(price)} για τους παίκτες του.\n\nΔεν είναι στημένο, λες στον εαυτό σου. Είναι «επιβράβευση». Αν το μάθει ο ${pres(rival.id)}, θα το θυμάται.", listOf(
                Choice("Στείλε τα λεφτά") {
                    c.movesLeft--; s.thirdParty = helper; s.thirdRival = rival.id; c.book("«Κίνητρο» σε τρίτους", -price); c.heat += 3; c.rel(helper, 6)
                    c.liveOthers = null
                    ok("Στάλθηκαν", "Οι παίκτες ${Teams.defs[helper].gen} έμαθαν ότι αν κερδίσουν θα πάρουν διπλό μισθό. Ξαφνικά προπονούνται και τα απογεύματα.")
                },
                Choice("Άσ' το") { null },
            ))
        }
    }

    private fun liveDialog(): Dialog {
        val s = c.setup; val m = c.movesLeft > 0; val h = canHome()
        return Dialog("Κατά τη διάρκεια", "Αυτά τα στήνεις από τώρα και «ενεργοποιούνται» μόνα τους την ώρα του αγώνα, αν το σκορ το χρειαστεί.${if (!h) "\n\nΌλα θέλουν να παίζουμε στην έδρα μας." else ""}", listOf(
            Choice(if (s.ballboys) "Μπαλαδόροι ✓" else "Οδηγίες στους μπαλαδόρους (2.000 €)", m && h && !s.ballboys && c.money >= 2_000) {
                c.movesLeft--; s.ballboys = true; c.book("Φιλοδώρημα μπαλαδόρων", -2_000)
                ok("Μπαλαδόροι", "Αν προηγούμαστε μετά το 70', οι μπάλες θα «χάνονται» στα χωράφια και ο ρυθμός θα πέσει. Ο παρατηρητής μπορεί να το γράψει.")
            },
            Choice(if (s.crowdSignal) "Σύνθημα στην κερκίδα ✓" else "Σύνθημα στους αρχηγούς της κερκίδας (5.000 €)", m && h && !s.crowdSignal && c.money >= 5_000) {
                c.movesLeft--; s.crowdSignal = true; c.book("Καπνογόνα και ντουντούκες", -5_000)
                ok("Το σύνθημα", "Αν δεν κερδίζουμε μετά το 60', ο πρόεδρος θα σηκωθεί όρθιος στο επίσημο. Η κερκίδα ξέρει τι σημαίνει αυτό: ένα τέταρτο πίεσης που τρέμει το γήπεδο. Τα καπνογόνα μπορεί να φέρουν πρόστιμο.")
            },
            Choice(if (s.lights) "Ηλεκτρολόγος ✓" else "Ένας «φίλος» ηλεκτρολόγος (10.000 €)", m && h && !s.lights && c.money >= 10_000) {
                c.movesLeft--; s.lights = true; c.book("Ηλεκτρολογικές εργασίες", -10_000); c.heat += 2
                ok("Ο ηλεκτρολόγος", "Αν χάνουμε μετά το 75', οι προβολείς θα «καούν» για είκοσι λεπτά. Ο αντίπαλος θα κρυώσει. Αν ο παρατηρητής καταλάβει τι έγινε, το πρόστιμο θα είναι βαρύ.")
            },
            Choice("Πίσω") { interventionsDialog() },
        ))
    }

    /** Ένσταση για τον προηγούμενο αγώνα πρωταθλήματος. Αν περάσει, το αποτέλεσμα γίνεται 3-0 υπέρ μας. */
    private fun protestDialog(): Dialog {
        val opp = if (lastHome == Teams.OURS) lastAway else lastHome
        val lawyer = c.profession == Profession.LAWYER
        val base = 0.18f + (if (protestWhy.contains("χωρίς")) -0.1f else 0.08f) + (if (lawyer) 0.12f else 0f) + c.staff.protestBonus() +
            (1 until Teams.N).sumOf { c.relations[it] } / (Teams.N - 1f) / 250f - (if (c.alliance) 0.15f else 0f)
        fun tryIt(cost: Int, bonus: Float, label: String): Choice = Choice("$label (${eur(cost)})", c.money >= cost && c.movesLeft > 0) {
            c.movesLeft--; c.book("Ένσταση", -cost); protestOpen = false
            if (bonus > 0.2f) { c.heat += 5; c.totalBribes++ }
            if (rnd.nextFloat() < (base + bonus).coerceIn(0.05f, 0.85f)) {
                overturn()
                grudge[opp] += 2; c.rel(opp, -15); remember(opp, "του πήρες τον αγώνα στα χαρτιά")
                c.fans = min(100, c.fans + 5)
                ok("ΔΕΚΤΗ Η ΕΝΣΤΑΣΗ!", "Η επιτροπή δέχτηκε την ένσταση. Ο αγώνας με ${Teams.defs[opp].acc} κατοχυρώνεται 3-0 υπέρ μας. Ο ${pres(opp)} ούρλιαζε στα κανάλια για «νομική παράγκα». Θα το θυμάται για πολύ καιρό.")
            } else {
                grudge[opp] += 1; c.rel(opp, -5); remember(opp, "του έκανες ένσταση που απορρίφθηκε")
                ok("Απορρίφθηκε", "«Αβάσιμη», έγραψε η απόφαση σε μία γραμμή. Ο ${pres(opp)} έστειλε στο γραφείο σου ένα κουτί χαρτομάντιλα.")
            }
        }
        return Dialog("Ένσταση", "Αγώνας με ${Teams.defs[opp].acc}: ${Teams.defs[lastHome].short} $lastHg-$lastAg ${Teams.defs[lastAway].short}.\nΛόγος: $protestWhy.\n\nΤα δικαστήρια του ποδοσφαίρου είναι αργά, αλλά «καταλαβαίνουν». Αν πετύχει, ο αγώνας κατοχυρώνεται 3-0.", listOf(
            tryIt(15_000, 0f, "Κανονική ένσταση από τον νομικό σύμβουλο"),
            tryIt(60_000, 0.35f, "Ένσταση με «φιλοδώρημα» στην επιτροπή"),
            Choice("Πίσω") { interventionsDialog() },
        )).by(Faces.JUDGE)
    }

    private fun overturn() {
        val h = c.teams[lastHome]; val a = c.teams[lastAway]
        fun undo(t: TeamRec, gf: Int, ga: Int) {
            t.gf -= gf; t.ga -= ga
            when { gf > ga -> { t.w--; t.pts -= 3 }; gf < ga -> t.l--; else -> { t.d--; t.pts-- } }
            t.form = t.form.dropLast(1)
        }
        undo(h, lastHg, lastAg); undo(a, lastAg, lastHg)
        val (nh, na) = if (lastHome == Teams.OURS) 3 to 0 else 0 to 3
        c.applyResultPublic(Result(lastHome, lastAway, nh, na))
        lastHg = nh; lastAg = na
    }

    /** Επιρροή των παρεμβάσεων στη δύναμη των δύο ομάδων πριν τη σέντρα. */
    fun strengthMods(us0: Float, them0: Float): Pair<Float, Float> {
        val s = c.setup; var us = us0; var them = them0
        when (s.grass) {
            1 -> { them -= if (them > us) 3.5f else 1.5f; us -= 1f }
            2 -> { if (us >= them) us += 2f else { us += 0.5f; them += 1f } }
        }
        if (s.hotel) them -= 2.5f
        if (s.pressWar) us += 1f
        val o = c.opp()
        if (!o.foreign && league(o.id)) them += min(5f, grudge[o.id] * 1.5f)
        return us to them
    }

    // =====================================================================
    // 2. ΠΡΟΕΔΡΟΙ ΜΕ ΜΝΗΜΗ
    // =====================================================================

    /** Πολλαπλασιαστής τιμής μεταγραφής από ομάδα του πρωταθλήματος. */
    fun clubPriceMul(src: Int): Float = if (!league(src)) 1f else (1f + grudge[src] * 0.15f - owes[src] * 0.1f).coerceIn(0.75f, 1.8f)

    fun clubPriceNote(src: Int): String = when {
        !league(src) -> ""
        grudge[src] >= 2 -> "\n\nΟ ${pres(src)} θυμάται τι του έκανες. Η τιμή «φούσκωσε»."
        owes[src] > 0 -> "\n\nΟ ${pres(src)} σου χρωστάει χάρη. Κάνει έκπτωση."
        else -> ""
    }

    /** Ο πρόεδρος του αντιπάλου θυμάται: επηρεάζει το «στήσε νίκη». */
    fun fixRefuseExtra(id: Int): Float = if (league(id)) grudge[id] * 0.15f else 0f
    fun fixPriceMul(id: Int): Float = if (league(id)) 1f + grudge[id] * 0.3f else 1f

    /** Επιλογή στο «στήσε νίκη»: ζήτα τη χάρη που σου χρωστάει. */
    fun favorChoice(o: Opp): Choice? {
        if (!league(o.id) || owes[o.id] <= 0) return null
        return Choice("Θύμισέ του ότι σου χρωστάει χάρη (δωρεάν)") {
            val s = c.setup
            owes[o.id]--; s.fixedWin = true; s.fixEaten = false; c.totalFixes++; c.heat += 6; secrets[o.id]++
            remember(o.id, "σου ξεπλήρωσε μια χάρη")
            ok("Η χάρη", "«Εντάξει, εντάξει. Είμαστε πια πάτσι», λέει ο ${o.president} και κλείνει το τηλέφωνο πιο απότομα απ' όσο θα ήθελε. Η νίκη είναι σίγουρη.")
        }
    }

    fun memoryLine(id: Int): String {
        val tags = mutableListOf<String>()
        if (owes[id] > 0) tags += "σου χρωστάει ${owes[id]} ${if (owes[id] == 1) "χάρη" else "χάρες"}"
        if (grudge[id] > 0) tags += "κακία ${grudge[id]}/5"
        if (secrets[id] > 0) tags += "ξέρει ${secrets[id]} μυστικά σου"
        return tags.joinToString(" · ")
    }

    fun memoryText(id: Int): String {
        val ln = memoryLine(id)
        val m = memo[id].reversed().joinToString("\n")
        return listOf(ln, m).filter { it.isNotEmpty() }.joinToString("\n").ifEmpty { "Δεν έχει κάτι να σου θυμίσει. Ακόμα." }
    }

    // =====================================================================
    // Εβδομαδιαίοι γάντζοι
    // =====================================================================

    fun startWeek() {
        inbox.clear(); boostTeam = -1
        val wk = c.week()
        if (!c.preseasonPending && wk.kind == WeekKind.LEAGUE && deadlineSeason != c.season && c.transferWindow() &&
            (wk.leagueRound >= 16 || !c.weHaveMatch(16))) { deadlineSeason = c.season; inbox += deadlineDialog(0) }
        for (a in arcs) if (a.need) arcDialog(a)?.let { inbox += it }
        val o = c.opp()
        if (!o.foreign && league(o.id) && grudge[o.id] >= 2 && !c.setup.refBought && rnd.nextFloat() < 0.12f * grudge[o.id]) {
            c.setup.oppBoughtRef = true
            c.weekNotes += "Λένε ότι ο ${o.president} είδε τον διαιτητή σε ταβέρνα. Θυμάται ακόμα τι του έκανες."
        }
    }

    /** Μετά τον αγώνα: κόστη παρεμβάσεων, μνήμη, ένσταση, ιστορίες, ατζέντηδες. */
    fun afterMatch(ourGoals: Int, oppGoals: Int, facts: MatchFacts, others: List<Result>, lines: MutableList<Pair<String, Int>>, notes: MutableList<String>) {
        val s = c.setup; val o = c.opp(); val w = c.week()
        val win = ourGoals > oppGoals; val draw = ourGoals == oppGoals

        // Κόστη και ρίσκα των παρεμβάσεων
        if (s.hotel && rnd.nextFloat() < 0.25f) { val f = c.fine(15_000); charge(lines, "Πρόστιμο (ξενοδοχείο αντιπάλου)", -f); notes += "Ο παρατηρητής έγραψε για «συντονισμένη ηχορύπανση» έξω από το ξενοδοχείο ${o.gen}. Πρόστιμο." }
        if (s.ballboysFired && rnd.nextFloat() < 0.2f) { val f = c.fine(10_000); charge(lines, "Πρόστιμο (καθυστέρηση)", -f); notes += "Ο παρατηρητής μέτρησε έξι λεπτά χωρίς μπάλα στο γήπεδο. Πρόστιμο για αντιαθλητική συμπεριφορά." }
        if (s.crowdFired && rnd.nextFloat() < 0.3f) { val f = c.fine(20_000); charge(lines, "Πρόστιμο (καπνογόνα)", -f); notes += "Τα καπνογόνα του «συνθήματος» έφεραν πρόστιμο." }
        if (s.lightsFired) {
            if (rnd.nextFloat() < 0.35f) { val f = c.fine(50_000); charge(lines, "Πρόστιμο (προβολείς)", -f); c.heat += 6; notes += "Η πραγματογνωμοσύνη βρήκε τον γενικό διακόπτη «κατεβασμένο με το χέρι». Βαρύ πρόστιμο." }
            if (league(o.id)) { grudge[o.id]++; remember(o.id, "του έσβησες τα φώτα για να γυρίσεις το ματς") }
        }

        // Από τον αγώνα: τέταρτος διαιτητής, ζωντανές δηλώσεις, αποχώρηση, πλάνο
        if (s.fourthFine) { val f = c.fine(10_000); charge(lines, "Πρόστιμο (πίεση στον 4ο διαιτητή)", -f); notes += "Ο παρατηρητής κατέγραψε «φωνές και χειρονομίες» του προέδρου προς τον τέταρτο διαιτητή. Πρόστιμο." }
        if (s.liveFine) { val f = c.fine(15_000); charge(lines, "Πρόστιμο (δηλώσεις στο επίσημο)", -f); notes += "Οι ζωντανές δηλώσεις από το επίσημο έφεραν παραπομπή και πρόστιμο." }
        when (s.walkOff) {
            1 -> notes += "Η ΕΠΙΤΡΟΠΗ ΣΕ ΔΙΚΑΙΩΣΕ! Η αποχώρηση κρίθηκε «δικαιολογημένη». Ο αγώνας κατοχυρώθηκε ${if (c.fedPresident) "3-0 υπέρ μας" else "0-0"}."
            2 -> { val f = c.fine(80_000); charge(lines, "Πρόστιμο αποχώρησης", -f); c.closedDoors += 1; c.heat += 5; notes += "Η επιτροπή κατοχύρωσε τον αγώνα 0-3, με πρόστιμο και έναν αγώνα κεκλεισμένων των θυρών για την αποχώρηση." }
        }
        if (s.plan == 3) { c.fans = max(0, c.fans - 2); c.media = max(0, c.media - 2) }
        // Δοκιμαστικά: φαίνεται η πραγματική αξία
        for (mp in c.market) if (mp.trial) {
            mp.trial = false
            notes += if (mp.shown > mp.p.rating) "Δοκιμαστικό: ο ${mp.p.name} δεν είναι ${mp.shown}%, είναι ${mp.p.rating}%. Γλίτωσες μια «κουμπαριά»." else "Δοκιμαστικό: ο ${mp.p.name} είναι όντως ${mp.p.rating}%. Αν τον θες, τώρα ξέρεις τι παίρνεις."
            mp.shown = mp.p.rating; mp.dodgy = false
        }

        // Πριμ σε τρίτους: πώς πήγε
        if (s.thirdParty >= 0) {
            others.firstOrNull { it.home == s.thirdRival || it.away == s.thirdRival }?.let { r ->
                val rivalLost = if (r.home == s.thirdRival) r.hg < r.ag else r.ag < r.hg
                notes += if (rivalLost) "Το «κίνητρο» έπιασε: ${Teams.defs[s.thirdParty].short} κέρδισε ${Teams.defs[s.thirdRival].acc}." else "Το «κίνητρο» πήγε χαμένο. ${Greek.cap1(Teams.defs[s.thirdRival].nom)} δεν έχασε."
                if (rnd.nextFloat() < 0.4f) { grudge[s.thirdRival]++; c.rel(s.thirdRival, -8); remember(s.thirdRival, "έμαθε ότι πλήρωσες άλλους να τον κόψουν") }
            }
        }

        // Μνήμη προέδρων
        if (league(o.id) && !o.foreign) {
            if (s.fixedWin && s.fixEaten) { owes[o.id] += 2; remember(o.id, "σου έφαγε τα λεφτά του στημένου") }
            else if (s.fixedWin) { secrets[o.id]++; remember(o.id, "σου πούλησε αγώνα") }
            if (s.sold && !s.friendFavor) { owes[o.id]++; remember(o.id, "του πούλησες αγώνα") }
            if (s.refBought && win) { grudge[o.id]++; remember(o.id, "τον έκλεψες με αγορασμένο διαιτητή") }
            if (s.oppBoughtRef && !win) remember(o.id, "σε «έκλεψε» με τον διαιτητή")
            grudge[o.id] = grudge[o.id].coerceIn(0, 5); owes[o.id] = owes[o.id].coerceIn(0, 3)
        }
        // Όποιος κρατάει κακία και ξέρει μυστικά, μπορεί να μιλήσει.
        for (id in 1 until Teams.N) if (grudge[id] >= 3 && secrets[id] > 0 && rnd.nextFloat() < 0.06f) {
            secrets[id]--; c.heat += 12
            notes += "Ο ${pres(id)} «άδειασε» σε εκπομπή: «Ξέρω πολλά για τον πρόεδρο του Πουθεναϊκού. Και θα τα πω.» Η θερμοκρασία ανεβαίνει."
            break
        }

        // Ένσταση: ανοίγει για την επόμενη εβδομάδα
        protestOpen = false
        if (w.kind == WeekKind.LEAGUE && !win) {
            val why = when {
                facts.ourReds.isNotEmpty() -> "αμφισβητούμενη κόκκινη στον ${facts.ourReds.first()}"
                facts.penalty == 1 && facts.penaltyGiven -> "πέναλτι κατά μας στο ${facts.penaltyMinute}'"
                s.oppBoughtRef -> "«περίεργη» διαιτησία"
                else -> if (rnd.nextFloat() < 0.3f) "αντικανονική συμμετοχή παίκτη (χωρίς σοβαρά στοιχεία)" else ""
            }
            if (why.isNotEmpty() && c.lastLeague != null) {
                val r = c.lastLeague!!
                lastHome = r.home; lastAway = r.away; lastHg = r.hg; lastAg = r.ag
                protestOpen = true; protestWhy = why
            }
        }

        arcsEndWeek(lines, notes)
        agents(notes)
    }

    // =====================================================================
    // 3. ΙΣΤΟΡΙΕΣ ΠΟΥ ΚΡΑΤΑΝΕ ΕΒΔΟΜΑΔΕΣ
    // =====================================================================

    private fun has(kind: Int) = arcs.any { it.kind == kind }
    private val papers = listOf("«Αλήθεια της Κερκίδας»", "«Φωνή του Κάμπου»", "«Νυχτερινή Σέντρα»", "«Σφυρίχτρα»")
    private val reporters = listOf("Ζωή Ξεσκεπάκη", "Δανάη Φακελάκη", "Μαρίνα Ερευνίδου", "Λένα Αποκαλύπτου")

    private fun arcsEndWeek(lines: MutableList<Pair<String, Int>>, notes: MutableList<String>) {
        val s = c.setup
        // Όσα μηνύματα έμειναν αναπάντητα: «σιωπή».
        for (a in arcs.toList()) if (a.need) { a.need = false; ignore(a, notes) }
        // Πρόοδος
        for (a in arcs.toList()) {
            when (a.kind) {
                1 -> if (c.squad.none { it.name == a.target }) { arcs.remove(a); continue }
                2 -> {
                    val dirty = (if (s.fixedWin) 15 else 0) + (if (s.refBought) 10 else 0) + (if (s.varBought) 8 else 0) + (if (s.sold || s.soldDraw) 15 else 0) + (if (s.leak) 10 else 0)
                    a.value += if (dirty > 0) 4 + dirty else -6
                    if (a.value <= 0) { arcs.remove(a); notes += "Η δημοσιογράφος ${a.target} τα παράτησε. «Δεν βρήκα τίποτα», έγραψε. Κανείς δεν το πίστεψε, αλλά κανείς δεν συνέχισε."; continue }
                    if (a.step == 1 && a.value >= 50) { a.step = 2; a.need = true }
                    else if (a.value >= 100) { a.step = 3; a.need = true }
                }
            }
            if (a.timer > 0) { a.timer--; if (a.timer == 0) a.need = true }
        }
        // Νέες ιστορίες
        val w = c.week()
        val r = if (w.kind == WeekKind.LEAGUE) w.leagueRound else 0
        if (!has(0) && s.leak && c.heat >= 30) arcs += Arc(0, 1, papers.random(rnd), 0, 0, true)
        if (!has(1) && starSeason != c.season && r in 5..24 && rnd.nextFloat() < 0.04f) {
            val star = c.squad.filter { it.name != "Φ. Σαπάκης" && it.available }.maxByOrNull { it.rating }
            if (star != null && star.rating >= 60) { starSeason = c.season; arcs += Arc(1, 1, star.name, 0, 0, true) }
        }
        if (!has(2) && c.heat >= 30 && c.totalFixes + c.totalBribes >= 3 && rnd.nextFloat() < 0.06f) arcs += Arc(2, 1, reporters.random(rnd), 25, 0, true)
        if (!has(3) && coachSeason != c.season && c.coach >= 62 && c.coachName != "Βοηθός προπονητή" && c.position() <= 4 && r >= 8 && rnd.nextFloat() < 0.04f) {
            coachSeason = c.season
            val suitor = (1 until Teams.N).filter { Teams.defs[it].bigness >= 2 }.randomOrNull(rnd) ?: 1
            arcs += Arc(3, 1, Teams.defs[suitor].short, suitor, 0, true)
        }
    }

    private fun end(a: Arc) { arcs.remove(a) }

    /** Ό,τι γίνεται όταν δεν απαντάς. */
    private fun ignore(a: Arc, notes: MutableList<String>) {
        when (a.kind) {
            0 -> when (a.step) {
                1 -> { a.step = 2; a.timer = 1; notes += "Δεν απάντησες στο δημοσίευμα της ${a.target}. Η σιωπή «φωνάζει»." }
                2 -> { a.step = 3; a.timer = 1; c.heat += 8; notes += "Η ${a.target} κυκλοφορεί με δεύτερο πρωτοσέλιδο για το σκάνδαλο. Τα κανάλια το παίζουν όλη μέρα." }
                else -> scandalCourt(a, notes)
            }
            1 -> when (a.step) {
                1 -> { a.step = 2; a.timer = 2; c.morale = max(0, c.morale - 4); notes += "Ο ${a.target} κατέβασε ταχύτητα στην προπόνηση. Τα αποδυτήρια το βλέπουν." }
                else -> { c.squad.firstOrNull { it.name == a.target }?.let { it.banned = max(it.banned, 3) }; c.morale = max(0, c.morale - 4); end(a); notes += "Ο ${a.target} δεν εμφανίστηκε στην προπόνηση. Ο σύλλογος τον έστειλε στην κερκίδα για τρεις αγώνες." }
            }
            2 -> if (a.step == 3) exposé(a, notes) else if (a.step == 2) a.step = 4
            3 -> {
                end(a)
                if (rnd.nextBoolean()) coachLeaves(a.value, 0.6f, notes) else { c.coachMood = max(0, c.coachMood - 12); notes += "Δεν μίλησες στον ${c.coachName} για την πρόταση. Έμεινε, αλλά είναι πικραμένος." }
            }
            4 -> end(a)
        }
    }

    private fun scandalCourt(a: Arc, notes: MutableList<String>) {
        end(a)
        if (c.pendingCourt == null) { c.addCase("Σκάνδαλο ηχογραφήσεων", 40 + c.heat / 2); notes += "Ο εισαγγελέας ζήτησε όλο το υλικό της ${a.target}. Πας δικαστήριο." }
        else { c.heat += 15; notes += "Το σκάνδαλο της ${a.target} μπαίνει στη δικογραφία που ήδη έχεις. Η θερμοκρασία ανεβαίνει." }
    }

    private fun exposé(a: Arc, notes: MutableList<String>) {
        end(a)
        c.heat += 25; c.media = max(0, c.media - 10)
        notes += "ΑΠΟΚΑΛΥΨΗ! Η ${a.target} δημοσίευσε τον «φάκελο Πουθεναϊκός»: τραπεζικά, ηχητικά, φωτογραφίες από ψαροταβέρνες."
        if (c.pendingCourt == null) c.addCase("Δημοσιογραφική έρευνα για στημένους αγώνες", 50 + min(40, c.heat / 3))
    }

    private fun coachLeaves(suitor: Int, compMul: Float, notes: MutableList<String>) {
        val comp = roundK(c.coach * c.coach * 3f * 8f * compMul)
        c.money += comp
        notes += "Ο ${c.coachName} έφυγε για ${Teams.defs[suitor].acc}. Μπήκαν ${eur(comp)} αποζημίωση. Αναλαμβάνει ο βοηθός."
        c.coach = 50; c.coachName = "Βοηθός προπονητή"; c.coachTrait = 1; c.coachMood = 60
    }

    /** Το μήνυμα κάθε ιστορίας, ανάλογα με το βήμα της. */
    private fun arcDialog(a: Arc): Dialog? = when (a.kind) {
        0 -> scandalDialog(a).by(Faces.journalist(a.target))
        1 -> starDialog(a)?.by(Faces.agent(a.target))
        2 -> journalistDialog(a).by(Faces.journalist(a.target))
        3 -> coachDialog(a).by(Faces.coach(c.coachName))
        4 -> agentDialog(a)?.by(Faces.agent(a.target))
        else -> null
    }

    private fun done(a: Arc) { a.need = false }

    private fun scandalDialog(a: Arc): Dialog = when (a.step) {
        1 -> Dialog("Δημοσίευμα: ${a.target}", "Η εφημερίδα ${a.target} γράφει ότι υπάρχει «ηχογράφηση με τη φωνή προέδρου ομάδας της επαρχίας». Δεν γράφει όνομα. Ακόμα.", listOf(
            Choice("Διάψευση με δελτίο τύπου") {
                done(a)
                if (rnd.nextFloat() < 0.5f) { end(a); ok("Ξεφούσκωσε", "Το δελτίο τύπου είχε τρία ορθογραφικά και πολλά θαυμαστικά. Κατά περίεργο τρόπο, έπιασε. Το θέμα ξεχάστηκε.") }
                else { a.step = 2; a.timer = 2; ok("Δεν έπιασε", "«Ο πρόεδρος διαψεύδει κάτι που δεν του αποδώσαμε», γράφει η ${a.target} την επομένη. Το θέμα μεγαλώνει.") }
            },
            Choice("Πλήρωσε για να θαφτεί (60.000 €)", c.money >= 60_000) {
                done(a); end(a); c.book("«Διαφήμιση» στην ${a.target}", -60_000); c.heat = max(0, c.heat - 5)
                ok("Θάφτηκε", "Η ${a.target} κυκλοφόρησε την επομένη με ολοσέλιδη διαφήμιση της ομάδας σου και ένα αφιέρωμα στο σουβλάκι.")
            },
            Choice("Σιωπή") { done(a); a.step = 2; a.timer = 1; ok("Σιωπή", "Αποφασίζεις να μη δώσεις αξία. Ο δημοσιογράφος αποφασίζει να δώσει συνέχεια.") },
        ))
        2 -> Dialog("Το σκάνδαλο μεγαλώνει", "Η ${a.target} ανέβασε και δεύτερη ηχογράφηση. Αυτή τη φορά ακούγεται καθαρά η λέξη «σακούλα». Τα κανάλια το παίζουν όλη μέρα.", listOf(
            Choice("Θυσίασε τον γενικό διευθυντή") { done(a); end(a); c.heat = max(0, c.heat - 10); c.morale = max(0, c.morale - 4); ok("Ο αποδιοπομπαίος", "Ο γενικός διευθυντής «παραιτήθηκε για προσωπικούς λόγους» και πήγε για ψάρεμα. Η ιστορία κλείνει. Τα αποδυτήρια σε κοιτάζουν αλλιώς.") },
            Choice("Μήνυση σε όλους (15.000 €)", c.money >= 15_000) {
                done(a); c.book("Δικηγόροι", -15_000)
                if (rnd.nextFloat() < (if (c.profession == Profession.LAWYER) 0.75f else 0.5f)) { end(a); ok("Φοβήθηκαν", "Η μήνυση ήταν 48 σελίδες. Η ${a.target} κατέβασε το ηχητικό «για τεχνικούς λόγους».") }
                else { a.step = 3; a.timer = 1; ok("Μπούμερανγκ", "Η μήνυση έγινε είδηση από μόνη της. Τώρα το θέμα το ξέρει και η γιαγιά σου.") }
            },
            Choice("Πλήρωσε ακριβά (150.000 €)", c.money >= 150_000) { done(a); end(a); c.book("Σιωπή με το κιλό", -150_000); c.heat = max(0, c.heat - 8); ok("Τέλος", "Το ηχητικό εξαφανίστηκε από το ίντερνετ. Ο δημοσιογράφος αγόρασε σκάφος.") },
            Choice("Σιωπή") { done(a); a.step = 3; a.timer = 1; c.heat += 8; null },
        ))
        else -> Dialog("Εισαγγελέας", "Μετά τα δημοσιεύματα της ${a.target}, ο εισαγγελέας ζήτησε όλο το υλικό. Δεν υπάρχει πια τρόπος να κλείσει αλλιώς.", listOf(
            Choice("Πάρε τον δικηγόρο") { done(a); val n = mutableListOf<String>(); scandalCourt(a, n); ok("Δικαστήριο", n.joinToString(" ")) },
        ))
    }

    private fun starDialog(a: Arc): Dialog? {
        val p = c.squad.firstOrNull { it.name == a.target } ?: run { end(a); return null }
        return when (a.step) {
            1 -> Dialog("Ο ${p.name} θέλει να φύγει", "Ο σταρ της ομάδας (${p.rating}%) χτύπησε την πόρτα σου: «Πρόεδρε, θέλω να παίξω σε ομάδα με φιλοδοξίες. Ή δώσε μου αυτό που αξίζω ή άσε με να φύγω.»", listOf(
                Choice("Αύξηση 35% και νέο συμβόλαιο") { done(a); end(a); p.wageMul *= 1.35f; p.contract = max(p.contract, 3); c.morale = min(100, c.morale + 2); ok("Έμεινε", "Ο ${p.name} φωτογραφήθηκε φιλώντας το σήμα. Οι υπόλοιποι παίκτες έμαθαν τον νέο του μισθό σε δέκα λεπτά.") },
                Choice("Υποσχέσου ότι φεύγει το καλοκαίρι") { done(a); end(a); p.contract = 1; ok("Συμφωνία κυρίων", "Ο ${p.name} θα παίξει σοβαρά ως το τέλος της σεζόν. Το συμβόλαιό του λήγει φέτος και θα φύγει ελεύθερος, εκτός αν τον πουλήσεις νωρίτερα.") },
                Choice("«Εδώ θα μείνεις»") { done(a); a.step = 2; a.timer = 2; c.morale = max(0, c.morale - 3); ok("Ψυχρός πόλεμος", "Ο ${p.name} έφυγε χωρίς να κλείσει την πόρτα. Τα αποδυτήρια μουρμουρίζουν.") },
            ))
            else -> {
                val bid = roundK(p.value * 0.9f)
                Dialog("Ο ${p.name} δεν πάει προπόνηση", "Ο ${p.name} «κόλλησε ίωση» για τρίτη μέρα. Τον είδαν σε καφετέρια με τον ατζέντη του. Ομάδα από το εξωτερικό προσφέρει ${eur(bid)}.", listOf(
                    Choice("Πούλα τον (${eur(bid)})", c.squad.size > 16) { done(a); end(a); c.book("Πώληση ${p.name}", bid); c.squad.remove(p); c.fans = max(0, c.fans - 4); ok("Έφυγε", "Ο ${p.name} πήγε στο εξωτερικό. Στο αεροδρόμιο είπε ότι «θα κρατάει πάντα την ομάδα στην καρδιά του».") },
                    Choice("Δώσε του αύξηση 60%") { done(a); end(a); p.wageMul *= 1.6f; p.contract = max(p.contract, 3); ok("Κέρδισε", "Ο ${p.name} πήρε ό,τι ήθελε. Από αύριο θα έρθουν και άλλοι στο γραφείο σου με το ίδιο ύφος.") },
                    Choice("Στην κερκίδα!") { done(a); end(a); p.banned = max(p.banned, 3); c.morale = max(0, c.morale - 3); ok("Τιμωρία", "Ο ${p.name} θα βλέπει τρεις αγώνες από την κερκίδα, δίπλα στα καπνογόνα.") },
                ))
            }
        }
    }

    private fun journalistDialog(a: Arc): Dialog = when (a.step) {
        1 -> Dialog("Ερευνητική δημοσιογράφος", "Η ${a.target} ψάχνει τα οικονομικά της ομάδας. Την είδαν στο καφενείο απέναντι από το γήπεδο να κερνάει τον φροντιστή. Κρατάει σημειώσεις.\n\nΌσο συνεχίζεις τα «κόλπα», τόσο μεγαλώνει ο φάκελός της. Αν σταματήσεις για λίγο, θα βαρεθεί.", listOf(
            Choice("Κάλεσέ τη για καφέ (40.000 € στον φάκελο)", c.money >= 40_000) {
                done(a); c.book("«Καφές» με δημοσιογράφο", -40_000)
                if (rnd.nextFloat() < 0.35f) { end(a); ok("Ο καφές", "Πήρε τον φάκελο και έγραψε ένα ρεπορτάζ για τα μπουζούκια της πόλης. Η έρευνα «πάγωσε».") }
                else { a.value += 25; ok("Λάθος άνθρωπος", "Το επόμενο πρωί η ${a.target} δημοσίευσε φωτογραφία του φακέλου: «Ο πρόεδρος προσπάθησε να με εξαγοράσει». Ο φάκελος της έρευνας μεγάλωσε.") }
            },
            Choice("Μήνυση για συκοφαντία (20.000 €)", c.money >= 20_000) { done(a); c.book("Δικηγόροι", -20_000); a.value -= if (c.profession == Profession.LAWYER) 40 else 25; c.media = max(0, c.media - 8); ok("Μήνυση", "Η μήνυση την καθυστερεί. Οι συνάδελφοί της όμως δεν σε συμπαθούν πια.") },
            Choice("Αδιαφόρησε") { done(a); null },
        ))
        2 -> Dialog("Ο φάκελος μεγαλώνει", "Η ${a.target} έχει πια τραπεζικές κινήσεις και δύο «πηγές» από την ομάδα. Λείπουν λίγα για το πρωτοσέλιδο.", listOf(
            Choice("Δώσ' της αποκλειστική συνέντευξη") { done(a); a.step = 4; a.value -= 15; c.media = min(100, c.media + 8); ok("Γοητεία", "Μιλήσατε δύο ώρες για το χωριό, τη μάνα σου και το τρακτέρ του παππού. Έγραψε ένα συμπαθητικό πορτρέτο. Ο φάκελος όμως δεν έκλεισε.") },
            Choice("Ρίξε καπνό με μια «μεταγραφή-βόμβα»") { done(a); a.step = 4; a.value -= 10; c.fans = min(100, c.fans + 3); ok("Καπνός", "Διέρρευσες ότι «κλείνεις μεγάλο όνομα από την Ευρώπη». Όλα τα μέσα ασχολούνται με αυτό για μια εβδομάδα.") },
            Choice("Αδιαφόρησε") { done(a); a.step = 4; null },
        ))
        else -> Dialog("Ο «φάκελος Πουθεναϊκός»", "Η ${a.target} κυκλοφορεί αύριο. Δεν υπάρχει τίποτα να κάνεις πια.", listOf(
            Choice("Ετοίμασε τον δικηγόρο") { done(a); val n = mutableListOf<String>(); exposé(a, n); ok("Αποκάλυψη", n.joinToString(" ")) },
        ))
    }

    private fun coachDialog(a: Arc): Dialog {
        val raise = roundK(c.coach * c.coach * 3f * 4f)
        return Dialog("Θέλουν τον προπονητή σου", "${Greek.cap1(Teams.defs[a.value].nom)} θέλει τον ${c.coachName}. Ο ${pres(a.value)} του τηλεφωνεί κάθε βράδυ. Ο ίδιος σου λέει: «Πρόεδρε, δεν θέλω να σε αφήσω. Αλλά...»", listOf(
            Choice("Νέο συμβόλαιο (${eur(raise)})", c.money >= raise) { done(a); end(a); c.book("Ανανέωση προπονητή", -raise); c.coachMood = min(100, c.coachMood + 15); ok("Έμεινε", "Ο ${c.coachName} υπέγραψε νέο συμβόλαιο και δήλωσε ότι «εδώ είναι το σπίτι του». Ως την επόμενη πρόταση.") },
            Choice("Άφησέ τον, πάρε αποζημίωση") { done(a); end(a); val n = mutableListOf<String>(); coachLeaves(a.value, 1f, n); grudge[a.value] = max(0, grudge[a.value] - 1); owes[a.value] = min(3, owes[a.value] + 1); remember(a.value, "του έδωσες τον προπονητή σου"); ok("Αντίο", n.joinToString(" ") + "\n\nΟ ${pres(a.value)} σου χρωστάει χάρη.") },
            Choice("Απείλησε με τη ρήτρα") {
                done(a); end(a)
                if (rnd.nextFloat() < 0.55f) { c.coachMood = max(0, c.coachMood - 20); ok("Έμεινε με το ζόρι", "Ο ${c.coachName} έμεινε. Χαμογελάει μόνο στις φωτογραφίες.") }
                else { val n = mutableListOf<String>(); coachLeaves(a.value, 0.5f, n); grudge[a.value]++; remember(a.value, "του έκανες δύσκολη τη μεταγραφή του προπονητή"); ok("Έφυγε", n.joinToString(" ")) }
            },
        ))
    }

    // =====================================================================
    // 4. ΣΥΜΒΟΛΑΙΑ
    // =====================================================================

    /** Ατζέντηδες: στο δεύτερο μισό της σεζόν ζητάνε ανανέωση για όσους λήγουν. */
    private fun agents(notes: MutableList<String>) {
        val w = c.week()
        if (w.kind != WeekKind.LEAGUE || w.leagueRound !in 17..28 || has(4)) return
        val cut = c.squad.sortedByDescending { it.rating }.getOrNull(10)?.rating ?: 0
        val p = c.squad.filter { it.contract <= 1 && it.rating >= cut && it.name != "Φ. Σαπάκης" && !it.agentDone }.randomOrNull(rnd) ?: return
        if (rnd.nextFloat() < 0.6f) arcs += Arc(4, 1, p.name, 0, 0, true)
    }

    private fun agentDialog(a: Arc): Dialog? {
        val p = c.squad.firstOrNull { it.name == a.target } ?: run { end(a); return null }
        val fee = roundK(p.value * 0.12f)
        return Dialog("Ο ατζέντης του ${p.name}", "«Πρόεδρε, το συμβόλαιο του παιδιού λήγει το καλοκαίρι. Ενδιαφέρονται τρεις ομάδες. Αν θέλεις να μείνει, θέλουμε τρία χρόνια. Και κάτι παραπάνω.»\n\nΑν δεν ανανεώσει, θα φύγει ελεύθερος στο τέλος της σεζόν, χωρίς να πάρεις ούτε ευρώ.", listOf(
            Choice("3 χρόνια, μισθός +25%") { done(a); end(a); p.agentDone = true; p.wageMul *= 1.25f; p.contract += 3; ok("Υπέγραψε", "Ο ${p.name} ανανέωσε ως το ${yearsText(p)}. Ο ατζέντης έφυγε σφυρίζοντας.") },
            Choice("Μισθός +10% και «κάτι» στον ατζέντη (${eur(fee)})", c.money >= fee) { done(a); end(a); p.agentDone = true; p.wageMul *= 1.1f; p.contract += 3; c.book("«Προμήθεια» ατζέντη", -fee); c.heat += 2; ok("Κάτι παραπάνω", "Ο φάκελος άλλαξε χέρια στο πάρκινγκ. Ο ${p.name} ανανέωσε για τρία χρόνια με μικρή αύξηση. Ο ατζέντης θα ξανάρθει.") },
            Choice("Θα το σκεφτώ") { done(a); end(a); ok("Αργότερα", "Ο ατζέντης αφήνει την κάρτα του στο γραφείο. Μπορείς να ανανεώσεις και από την καρτέλα του παίκτη.") },
            Choice("Άσ' τον να φύγει") { done(a); end(a); p.agentDone = true; ok("Ελεύθερος", "Ο ${p.name} θα φύγει στο τέλος της σεζόν. Ως τότε, θα προσέχει πολύ να μη χτυπήσει.") },
        ))
    }

    /** Ανανέωση από την καρτέλα του παίκτη. */
    fun renewDialog(p: Player): Dialog {
        if (p.name == "Φ. Σαπάκης") return ok("Ο Σαπάκης", "Ο Σαπάκης δεν έχει συμβόλαιο. Έχει ισόβια σχέση με τον σύλλογο.")
        if (p.contract >= 3) return ok("Συμβόλαιο", "Ο ${p.name} έχει ακόμα ${p.contract} χρόνια συμβόλαιο. Ο ατζέντης του δεν θα σηκώσει καν το τηλέφωνο.")
        val years = if (p.age >= 32) 1 else 3
        val ask = if (p.rating >= c.reputation()) 1.35f else if (p.contract <= 1) 1.2f else 1.1f
        val fee = roundK(p.value * 0.08f)
        return Dialog("Ανανέωση: ${p.name}", "Συμβόλαιο ως: ${yearsText(p)}\nΜισθός τώρα: ${eur(p.wage)}/μήνα\n\nΟ ατζέντης ζητάει $years ${if (years == 1) "χρόνο" else "χρόνια"} με αύξηση ${((ask - 1f) * 100).toInt()}% και ${eur(fee)} για την υπογραφή.", listOf(
            Choice("Δέξου", c.money >= fee) {
                if (p.rating > c.reputation() + 6 && rnd.nextFloat() < 0.4f) { p.agentDone = true; ok("Όχι", "«Ο πελάτης μου θέλει να δοκιμάσει κάτι μεγαλύτερο.» Θα φύγει όταν λήξει το συμβόλαιο.") }
                else { c.book("Υπογραφή ${p.name}", -fee); p.wageMul *= ask; p.contract += years; p.agentDone = true; ok("Ανανέωσε", "Ο ${p.name} υπέγραψε ως το ${yearsText(p)}.") }
            },
            Choice("Πίσω") { null },
        )).by(Faces.agent(p.name))
    }

    fun yearsText(p: Player): String = if (p.name == "Φ. Σαπάκης") "για πάντα" else "καλοκαίρι ${2026 + c.season + p.contract - 1}"

    /** Τέλος σεζόν: λήξεις συμβολαίων, ακαδημία, η μνήμη ξεθωριάζει λίγο. */
    fun seasonEnd(lines: MutableList<String>) {
        // Δανεικοί: οι δικοί μας γυρίζουν, οι ξένοι φεύγουν
        val back = c.squad.filter { it.loanFrom >= 0 }
        for (p in back) { c.squad.remove(p); if (Teams.real && p.loanFrom in 1 until Teams.N) c.rosters[p.loanFrom] += p }
        if (back.isNotEmpty()) lines += "Επέστρεψαν στις ομάδες τους οι δανεικοί: ${back.joinToString { it.name }}."
        if (loanedOut.isNotEmpty()) {
            for (p in loanedOut) { p.rating = (p.rating + if (p.age <= 23) rnd.nextInt(2, 7) else rnd.nextInt(-1, 4)).coerceIn(15, 95); p.loanFrom = -1; c.squad += p }
            lines += "Γύρισαν από δανεισμό: ${loanedOut.joinToString { "${it.name} (${it.rating}%)" }}."
            loanedOut.clear()
        }
        val free = mutableListOf<String>(); var auto = 0
        val cut = c.squad.sortedByDescending { it.rating }.getOrNull(10)?.rating ?: 0
        for (p in c.squad.toList()) {
            if (p.name == "Φ. Σαπάκης") continue
            p.contract--
            if (p.contract <= 0) {
                // Οι βασικοί έχουν ατζέντη και επιλογές. Οι αναπληρωματικοί ανανεώνουν μόνοι τους, αν δεν τους διώξεις.
                if (p.rating >= cut || p.agentDone) { c.squad.remove(p); free += p.name } else { p.contract = 2; auto++ }
            }
            p.agentDone = false
        }
        if (free.isNotEmpty()) lines += "Έληξαν τα συμβόλαια και έφυγαν ελεύθεροι: ${free.joinToString()}."
        if (auto > 0) lines += "Ανανέωσαν για δύο χρόνια, με τον ίδιο μισθό, $auto αναπληρωματικοί."
        arcs.removeAll { it.kind == 1 || it.kind == 4 }
        for (id in 1 until Teams.N) { if (grudge[id] > 0) grudge[id]-- }
        // Ακαδημία: τα παιδιά μεγαλώνουν
        val gone = mutableListOf<String>()
        for (k in academy.toList()) {
            k.p.age++
            val g = ((k.potential - k.p.rating) * (0.32f + academyLvl * 0.05f) * c.staff.academyGrowth()).toInt() + rnd.nextInt(-2, 5)
            k.p.rating = (k.p.rating + max(0, g)).coerceIn(10, 95)
            k.err = max(2, k.err - 3 - c.staff.academyErr())
            if (k.p.age >= 20) { academy.remove(k); gone += k.p.name }
        }
        if (gone.isNotEmpty()) lines += "Έφυγαν από την ακαδημία (μεγάλωσαν χωρίς να τους δώσεις ευκαιρία): ${gone.joinToString()}."
        // Αν το ρόστερ άδειασε επικίνδυνα, ο σύλλογος φέρνει ελεύθερους.
        while (c.squad.size < 16) c.squad += Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", Pos.values()[rnd.nextInt(1, 4)], rnd.nextInt(35, 55), rnd.nextInt(24, 31)).also { it.contract = 1 }
    }

    // =====================================================================
    // 5. ΑΚΑΔΗΜΙΑ
    // =====================================================================

    val academyCost = listOf(200_000, 450_000, 900_000)
    fun academyUpkeep(): Int = academyLvl * 6_000

    /** Κάθε καλοκαίρι έρχονται παιδιά από το χωριό. */
    fun intake(): List<String> {
        val n = (2 + academyLvl + rnd.nextInt(0, 2)).coerceAtMost(6 - academy.size)
        val names = mutableListOf<String>()
        repeat(max(0, n)) {
            val pos = Pos.values()[if (rnd.nextFloat() < 0.08f) 0 else rnd.nextInt(1, 4)]
            val wonder = rnd.nextFloat() < 0.03f + academyLvl * 0.03f
            val pot = if (wonder) rnd.nextInt(82, 94) else (45 + rnd.nextInt(0, 28) + academyLvl * 4).coerceAtMost(86)
            val p = Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", pos, rnd.nextInt(24, 40) + academyLvl * 3, rnd.nextInt(15, 18))
            academy += Kid(p, pot, 14 - academyLvl * 3)
            names += p.name
        }
        return names
    }

    fun stars(k: Kid): String {
        val est = k.potential + (if ((k.p.name.hashCode() and 1) == 0) k.err else -k.err) / 2
        val n = when { est >= 85 -> 5; est >= 75 -> 4; est >= 65 -> 3; est >= 55 -> 2; else -> 1 }
        return "★".repeat(n) + "☆".repeat(5 - n)
    }

    fun kidValue(k: Kid): Int = roundK(k.potential * k.potential * 28f * (if (k.potential >= 82) 2.2f else 1f))

    fun academyDialog(): Dialog {
        val body = buildString {
            append("Επίπεδο ακαδημίας: $academyLvl/3")
            if (academyLvl > 0) append(" · συντήρηση ${eur(academyUpkeep() * 4)}/μήνα")
            append("\nΚάθε καλοκαίρι έρχονται παιδιά από το χωριό. Όσο καλύτερη η ακαδημία, τόσο περισσότερα, καλύτερα και πιο σίγουρη η εκτίμηση του σκάουτερ.\n")
            if (academy.isEmpty()) append("\nΑυτή τη στιγμή δεν υπάρχει κανένα παιδί.")
            for (k in academy) append("\n${k.p.name} · ${k.p.pos.short} · ${k.p.age} ετών · ${k.p.rating}% · ταλέντο ${stars(k)}")
        }
        return Dialog("Ακαδημία", body, listOf(
            Choice("Τα παιδιά (${academy.size})…", academy.isNotEmpty()) { kidsDialog() },
            Choice(if (academyLvl >= 3) "Η ακαδημία είναι στο μέγιστο" else "Αναβάθμιση σε επίπεδο ${academyLvl + 1} (${eur(academyCost[academyLvl])})", academyLvl < 3 && c.money >= academyCost.getOrElse(academyLvl) { Int.MAX_VALUE }) {
                c.book("Ακαδημία επίπεδο ${academyLvl + 1}", -academyCost[academyLvl]); academyLvl++
                ok("Νέα ακαδημία", when (academyLvl) {
                    1 -> "Μπήκαν φώτα στο βοηθητικό και ήρθε προπονητής με δίπλωμα. Τα παιδιά δεν προπονούνται πια ανάμεσα στις αγελάδες."
                    2 -> "Ξενώνας, γυμναστήριο και σκάουτερ σε όλα τα γύρω χωριά. Η φήμη της ακαδημίας φτάνει ως την πρωτεύουσα του νομού."
                    else -> "Ακαδημία ευρωπαϊκών προδιαγραφών. Οι γονείς φέρνουν τα παιδιά από άλλους νομούς."
                }) },
            Choice("Πίσω") { null },
        ))
    }

    private fun kidsDialog(): Dialog = Dialog("Τα παιδιά", "Διάλεξε παιδί. Το ταλέντο είναι εκτίμηση του σκάουτερ και μπορεί να πέφτει έξω.",
        academy.take(6).map { k -> Choice("${k.p.name} · ${k.p.pos.short} · ${k.p.rating}% · ${stars(k)}") { kidDialog(k) } } + Choice("Πίσω") { academyDialog() })

    private fun kidDialog(k: Kid): Dialog {
        val v = kidValue(k)
        val note = when { k.potential >= 82 && k.err <= 6 -> "Ο σκάουτερ ορκίζεται ότι «τέτοιο παιδί δεν έχει βγει ποτέ από τον κάμπο»."; k.p.rating >= 50 -> "Είναι έτοιμο να παίξει με τους μεγάλους."; else -> "Θέλει ακόμα χρόνο." }
        return Dialog(k.p.name, "${k.p.pos.short} · ${k.p.age} ετών · δύναμη ${k.p.rating}%\nΤαλέντο: ${stars(k)} (εκτίμηση ±${k.err})\n$note\n\nΜεγάλη ομάδα το θέλει για ${eur(v)}.", listOf(
            Choice("Στην πρώτη ομάδα (συμβόλαιο 3 χρόνια)", c.squad.size < 25) {
                academy.remove(k); k.p.contract = 3; k.p.wageMul = 0.4f; c.squad += k.p; c.fans = min(100, c.fans + 1)
                ok("Ανέβηκε", "Ο ${k.p.name} πήρε φανέλα της πρώτης ομάδας. Η μάνα του έκλαιγε σε όλη την προπόνηση.")
            },
            Choice("Πούλησέ το (${eur(v)})") { academy.remove(k); c.book("Πώληση από την ακαδημία", v); c.events += "academy_sale"; ok("Πουλήθηκε", "Ο ${k.p.name} έφυγε για μεγάλη ομάδα. Αν γίνει σταρ, θα λένε πάντα ότι «βγήκε από τον Πουθεναϊκό».") },
            Choice("Πίσω") { kidsDialog() },
        ))
    }

    // =====================================================================
    // Ενεργές ιστορίες για το γραφείο
    // =====================================================================

    fun officeNotes(): List<String> {
        val out = mutableListOf<String>()
        for (a in arcs) when (a.kind) {
            0 -> out += "Σκάνδαλο σε εξέλιξη: η ${a.target} δεν σταματάει."
            1 -> out += "Ο ${a.target} θέλει να φύγει."
            2 -> out += "Η δημοσιογράφος ${a.target} ψάχνει τον φάκελό σου (${a.value.coerceIn(0, 100)}%)."
            3 -> out += "${Greek.cap1(Teams.defs[a.value].nom)} φλερτάρει τον προπονητή σου."
        }
        val cut = c.squad.sortedByDescending { it.rating }.getOrNull(10)?.rating ?: 0
        val exp = c.squad.filter { it.contract <= 1 && it.name != "Φ. Σαπάκης" && it.rating >= cut }
        if (exp.isNotEmpty()) out += "Λήγουν φέτος βασικοί: ${exp.joinToString { it.name }}. Αν δεν ανανεώσουν, φεύγουν ελεύθεροι."
        if (c.fedPresident) out += "Είσαι και πρόεδρος της Ομοσπονδίας: οι Έλληνες διαιτητές «καταλαβαίνουν»."
        if (protestOpen) out += "Μπορείς να κάνεις ένσταση για τον προηγούμενο αγώνα (Παρεμβάσεις)."
        return out
    }

    // =====================================================================
    // 6. ΠΡΟΕΤΟΙΜΑΣΙΑ ΠΡΙΝ ΤΟΝ ΑΓΩΝΑ
    // =====================================================================

    private fun prepDialog(): Dialog {
        val s = c.setup; val m = c.movesLeft > 0
        return Dialog("Προετοιμασία ομάδας", "Η σύσκεψη με τον προπονητή δεν κοστίζει κίνηση. Τα υπόλοιπα κοστίζουν μία.", listOf(
            Choice(if (s.plan > 0) "Πλάνο: ${planName(s.plan)} ✓" else "Σύσκεψη με τον προπονητή…", s.plan == 0) { planDialog() },
            Choice(if (s.scouted) "Κατασκοπεία ✓" else "Κατάσκοπος στην προπόνησή τους (3.000 €)", m && !s.scouted && c.money >= 3_000) { scout() },
            Choice(if (s.psy > 0) "Ψυχολογικός πόλεμος ✓" else "Ψεύτικες φήμες για τραυματίες μας", m && s.psy == 0) { psyWar() },
            Choice(if (s.blessed) "Αγιασμός ✓" else "Αγιασμός και ξεμάτιασμα στα αποδυτήρια (1.500 €)", m && !s.blessed && c.money >= 1_500) { bless() },
            Choice("Πίσω") { interventionsDialog() },
        ))
    }

    fun planName(p: Int) = when (p) { 1 -> "επιθετικό"; 2 -> "αμυντικό"; 3 -> "αντιποδόσφαιρο"; else -> "κανένα" }

    private fun planDialog(): Dialog {
        val (us, them) = c.matchStrengths()
        val tip = when { them > us + 6 -> "Ο προπονητής πιστεύει ότι με αυτούς θέλει «λουκέτο»."; us > them + 6 -> "Ο προπονητής θέλει να τους «πατήσει» από το πρώτο λεπτό."; else -> "Ο προπονητής λέει ότι το ματς είναι «φιφτι-φιφτι»." }
        fun pick(p: Int, txt: String) = Choice(txt) {
            if (c.coachTrait == 2 && rnd.nextFloat() < 0.4f) { c.setup.plan = -1; c.coachMood = max(0, c.coachMood - 5); ok("«Τα πλάνα τα κάνω εγώ»", "Ο ${c.coachName} σε άκουσε, έγνεψε και έκανε ό,τι ήθελε. Αυτή την εβδομάδα δεν θα πάρει άλλη συμβουλή.") }
            else { c.setup.plan = p; ok("Πλάνο: ${planName(p)}", when (p) {
                1 -> "Όλοι μπροστά. Θα βάλουμε γκολ, αλλά θα αφήσουμε και κενά πίσω."
                2 -> "Δύο λεωφορεία παρκαρισμένα μπροστά στην εστία. Λίγα γκολ, και από τις δύο μεριές."
                else -> "Πεσίματα, καθυστερήσεις, φάουλ στο κέντρο. Κανείς δεν θα δει μπάλα. Οι οπαδοί θα βαρεθούν και οι δημοσιογράφοι θα γράψουν."
            }) }
        }
        return Dialog("Σύσκεψη με τον προπονητή", "$tip\n\nΤι πλάνο θέλεις;", listOf(
            pick(1, "Επιθετικό: «Θέλω γκολ!»"), pick(2, "Αμυντικό: «Μην φάμε γκολ»"), pick(3, "Αντιποδόσφαιρο: «Να μην παιχτεί μπάλα»"), Choice("Πίσω") { prepDialog() },
        )).by(Faces.coach(c.coachName))
    }

    private fun scout(): Dialog {
        c.movesLeft--; c.setup.scouted = true; c.book("Κατάσκοπος", -3_000)
        val o = c.opp()
        val sq = c.oppSquad()
        val out = sq.filter { !it.available }.map { it.name }
        val best = sq.filter { it.available }.sortedByDescending { it.rating }.take(3).joinToString { "${it.name} (${it.rating}%)" }
        val (us, them) = c.matchStrengths()
        val verdict = when { them > us + 8 -> "Είναι πολύ καλύτεροι. Θέλει «βοήθεια»."; them > us -> "Λίγο καλύτεροι. Παίζεται."; us > them + 8 -> "Είμαστε πολύ καλύτεροι. Μην τους υποτιμήσετε."; else -> "Ισόπαλο ματς." }
        return ok("Αναφορά κατασκόπου", "Ο άνθρωπός σου κρύφτηκε πίσω από τα πεύκα με κιάλια.\n\nΔύναμη ${o.gen}: ${them.toInt()}% · δική μας: ${us.toInt()}%. $verdict" +
            (if (best.isNotEmpty()) "\nΚαλύτεροι τους: $best." else "") +
            (if (out.isNotEmpty()) "\nΕκτός: ${out.joinToString()}." else "\nΔεν έχουν απουσίες.") +
            "\n\nΟ προπονητής ετοίμασε την ομάδα με βάση την αναφορά (μικρό πλεονέκτημα).")
    }

    private fun psyWar(): Dialog {
        c.movesLeft--
        return if (rnd.nextFloat() < 0.6f) { c.setup.psy = 1; ok("Έπιασε", "Τα σάιτ γράφουν ότι έχουμε «επτά τραυματίες και ίωση στα αποδυτήρια». Ο αντίπαλος προπονητής δηλώνει ότι «θα κάνει ροτέισον». Τέλεια.") }
        else { c.setup.psy = 2; c.media = max(0, c.media - 3); ok("Μπούμερανγκ", "Ένας «τραυματίας» μας ανέβασε βίντεο από το γυμναστήριο. Ο αντίπαλος το έκανε αφίσα στα αποδυτήριά του. Θα είναι διπλά φορτωμένοι.") }
    }

    private fun bless(): Dialog {
        c.movesLeft--; c.setup.blessed = true; c.book("Αγιασμός", -1_500); c.morale = min(100, c.morale + 3)
        return ok("Αγιασμός", listOf(
            "Ο παπα-Θανάσης ράντισε τα αποδυτήρια, τις κάλτσες και τον Σαπάκη δύο φορές. Για σιγουριά.",
            "Η κυρά-Λένη ξεμάτιασε τον αρχηγό. Χασμουρήθηκε τρεις φορές. «Είχε πολύ μάτι», είπε.",
            "Ο παπάς ζήτησε να ραντίσει και τα δοκάρια. «Να μη μπαίνει τίποτα στα δικά μας», εξήγησε.",
        ).random(rnd) + "\n\nΤο ηθικό ανέβηκε. Οι δημοσιογράφοι θα το βρουν αστείο.")
    }

    /** Επιπλέον λόγοι στα αποδυτήρια στο ημίχρονο (3: απειλή, 4: «παίζω κι εγώ»). */
    fun halftimeExtra(kind: Int, losingOrDraw: Boolean): Pair<Int, String> = when (kind) {
        3 -> { c.morale = max(0, c.morale - 3); c.coachMood = max(0, c.coachMood - 4)
            if (losingOrDraw) 5 to "«Όποιος δεν τρέξει στο δεύτερο, του κόβω τον μισθό και τον στέλνω στη Β' ομάδα!» Κανείς δεν τόλμησε να σηκώσει το κεφάλι. Ο προπονητής δεν χάρηκε που μίλησες πάνω από αυτόν."
            else 2 to "Απείλησες ομάδα που κερδίζει. Οι παίκτες κοιτάζονται απορημένοι. Θα τρέξουν, αλλά από φόβο." }
        else -> if (rnd.nextBoolean()) 6 to "Έβγαλες το σακάκι, φόρεσες τη φανέλα του αρχηγού και φώναξες: «Αν δεν βγείτε εσείς, βγαίνω εγώ!» Τα αποδυτήρια σηκώθηκαν όρθια. Ανατριχίλα."
            else -2 to "Έβγαλες το σακάκι και φώναξες «Σήμερα παίζω κι εγώ!». Ο Σαπάκης ξέσπασε σε γέλια. Μετά όλοι. Δεν ήταν η στιγμή."
    }

    // =====================================================================
    // 7. ΜΕΤΑΓΡΑΦΕΣ: πλειστηριασμός, ατζέντης, δοκιμαστικό, «εξαφάνιση», δανεισμοί, τελευταία μέρα
    // =====================================================================

    private val auctionMax = mutableMapOf<String, Int>()
    private val auctionRival = mutableMapOf<String, String>()

    private fun rivalName(m: MarketPlayer): String {
        val big = (1 until Teams.N).filter { it != m.src && Teams.defs[it].bigness >= 2 }
        return if (m.src >= 100 || big.isEmpty()) Foreign.all.filter { it.name != m.from }.random(rnd).name else Teams.defs[big.random(rnd)].name
    }

    fun auctionDialog(m: MarketPlayer, ourBid: Int, round: Int, unused: Int): Dialog {
        val key = m.p.name
        val rival = auctionRival.getOrPut(key) { rivalName(m) }
        val max = auctionMax.getOrPut(key) { roundK(ourBid * (1.05f + rnd.nextFloat() * 0.6f)) }
        if (ourBid >= max || round >= 6) {
            auctionMax.remove(key); auctionRival.remove(key)
            return Dialog("Νίκησες στη δημοπρασία!", "${rival} αποσύρθηκε στα ${eur(ourBid)}. Ο ${m.p.name} είναι δικός σου, αν τα βρεις με τον ατζέντη του.", listOf(Choice("Στον ατζέντη") { agentTalk(m, ourBid) }))
        }
        val theirs = min(max, roundK(ourBid * 1.1f))
        val next = roundK(theirs * 1.07f)
        return Dialog("Πλειστηριασμός: ${m.p.name}", (if (round == 0) "Η ομάδα του δέχτηκε την πρότασή σου. Τότε χτύπησε το τηλέφωνο: και ${rival} τον θέλει!\n\n" else "") +
            "Η τελευταία προσφορά ${rival}: ${eur(theirs)}.\nΗ δική σου: ${eur(ourBid)}.", listOf(
            Choice("Ανέβα στα ${eur(next)}", c.money >= next) { auctionDialog(m, next, round + 1, 0) },
            Choice("Αποσύρσου") { auctionMax.remove(key); auctionRival.remove(key); c.market.remove(m); ok("Τον έχασες", "Ο ${m.p.name} φωτογραφήθηκε με τη φανέλα ${rival}. Τα κανάλια λένε ότι «ο Πουθεναϊκός έμεινε με το κασκόλ στο χέρι».") },
        )).by(Faces.agent(m.p.name))
    }

    /** Ο ατζέντης ζητάει μισθό και προμήθεια. */
    fun agentTalk(m: MarketPlayer, fee: Int, tries: Int = 0): Dialog {
        if (m.dodgy) return c.completeSigning(m, fee)
        val raise = 0.15f + (m.p.rating / 100f) * 0.3f + tries * 0.1f
        val comm = roundK(fee * 0.08f + 5_000f)
        val pct = (raise * 100).toInt()
        return Dialog("Ο ατζέντης του ${m.p.name}", "Η ομάδα του συμφώνησε στα ${eur(fee)}. Τώρα μιλάει ο ατζέντης: «Ο πελάτης μου θέλει μισθό +$pct% από αυτόν που λένε οι εφημερίδες. Και η δική μου προμήθεια, ${eur(comm)}. Δεν είμαι φιλανθρωπικό ίδρυμα.»", listOf(
            Choice("Δέξου όλα", c.money >= fee + comm) { c.completeSigning(m, fee, 1f + raise, comm) },
            Choice("Μισθός +$pct%, χωρίς προμήθεια", c.money >= fee) { if (rnd.nextFloat() < 0.55f) c.completeSigning(m, fee, 1f + raise) else if (tries < 1) agentTalk(m, fee, tries + 1) else ok("Ο ατζέντης έφυγε", "Ο ατζέντης έκλεισε τον φάκελο: «Πάμε σε άλλη ομάδα.» Η μεταγραφή χάλασε.") },
            Choice("Μισθός όπως είναι, με την προμήθεια", c.money >= fee + comm) { if (rnd.nextFloat() < 0.45f) c.completeSigning(m, fee, 1f, comm) else if (tries < 1) agentTalk(m, fee, tries + 1) else ok("Ο ατζέντης έφυγε", "«Με αυτόν τον μισθό να πάρεις τον Σαπάκη», είπε. Η μεταγραφή χάλασε.") },
            Choice("Ξέχνα τον") { null },
        )).by(Faces.agent(m.p.name))
    }

    fun otherWaysDialog(m: MarketPlayer, base: Int): Dialog {
        val league = m.src in 1 until Teams.N
        val loanable = m.src >= 100 || (league && Teams.defs[m.src].bigness >= 2)
        val stealCost = roundK(base * 0.4f)
        val loanFee = roundK(base * 0.15f)
        return Dialog("Άλλοι τρόποι", "Υπάρχουν κι άλλοι δρόμοι για να έρθει ένας παίκτης στην Άνω Ψαροκόστενα.", listOf(
            Choice(if (m.trial) "Είναι ήδη στη δοκιμή" else "Δοκιμαστικό μία εβδομάδα (5.000 €)", !m.trial && c.money >= 5_000) {
                m.trial = true; c.book("Δοκιμαστικό ${m.p.name}", -5_000)
                ok("Δοκιμαστικό", "Ο ${m.p.name} θα προπονηθεί μαζί μας αυτή την εβδομάδα. Μετά τον αγώνα θα ξέρεις τι πραγματικά αξίζει.")
            },
            Choice(if (league) "Πείσε τον να «εξαφανιστεί» από την ομάδα του (${eur(stealCost)} στον ατζέντη)" else "«Εξαφάνιση» (μόνο για παίκτες του πρωταθλήματος)", league && c.money >= stealCost && c.squad.size < 25) { steal(m, stealCost) },
            Choice(if (loanable) "Δανεισμός ως το καλοκαίρι (${eur(loanFee)})" else "Δανεισμός (μόνο από μεγάλες ομάδες)", loanable && c.money >= loanFee && c.squad.size < 25) {
                if (rnd.nextFloat() < 0.6f) c.completeSigning(m, loanFee, 0.5f, 0, m.src.coerceAtLeast(0))
                else ok("Όχι δανεικός", "«Δεν τον δίνουμε για να τον χαλάσετε στα χωράφια», απάντησαν.")
            },
            Choice("Πίσω") { c.buyDialog(m) },
        ))
    }

    private fun steal(m: MarketPlayer, cost: Int): Dialog {
        val src = m.src
        c.heat += 4
        return if (rnd.nextFloat() < 0.5f) {
            grudge[src] = min(5, grudge[src] + 2); c.rel(src, -20); remember(src, "του «έκλεψες» τον ${m.p.name}")
            c.completeSigning(m, 0, 1.1f, cost)
            ok("«Εξαφανίστηκε»!", "Ο ${m.p.name} δεν πήγε στην προπόνηση για δέκα μέρες, έστειλε εξώδικο για «απλήρωτους μισθούς» και έλυσε το συμβόλαιό του. Την επόμενη μέρα υπέγραψε σε εμάς ελεύθερος. Ο ${pres(src)} ορκίζεται εκδίκηση.")
        } else {
            c.book("Χαμένη προμήθεια ατζέντη", -cost / 2); grudge[src] = min(5, grudge[src] + 1); remember(src, "προσπάθησες να του «κλέψεις» παίκτη")
            ok("Αποκαλύφθηκε", "Ο ${pres(src)} βρήκε τα μηνύματα του ατζέντη. Ο παίκτης μένει εκεί και ο ατζέντης κράτησε τα μισά. Τα κανάλια γράφουν για «πειρατεία».")
        }
    }

    fun loanOut(p: Player): Dialog {
        if (c.squad.size <= 16) return ok("Λίγοι παίκτες", "Χρειάζεσαι τουλάχιστον 16 παίκτες στο ρόστερ.")
        if (p.loanFrom >= 0) return ok("Δανεικός", "Ο ${p.name} είναι ήδη δανεικός σε εμάς. Δεν μπορείς να τον δανείσεις παραπέρα.")
        c.squad.remove(p); loanedOut += p
        return ok("Δανεισμός", "Ο ${p.name} πάει δανεικός ως το καλοκαίρι. Τον μισθό τον πληρώνει η άλλη ομάδα. ${if (p.age <= 23) "Θα παίζει κάθε Κυριακή και θα γυρίσει καλύτερος." else "Θα γυρίσει όπως έφυγε, αν όχι πιο χοντρός."}")
    }

    private val hours = listOf("18:00", "21:00", "23:00", "23:59")

    /** Τελευταία μέρα μεταγραφών: τέσσερα τηλεφωνήματα, ένα κάθε λίγες ώρες. */
    fun deadlineDialog(step: Int): Dialog {
        if (step >= hours.size) return ok("Έκλεισε η μεταγραφική", "Μεσάνυχτα. Το φαξ της ομοσπονδίας σταμάτησε. Ό,τι έγινε, έγινε.")
        val nextC = Choice("Επόμενο τηλεφώνημα ▶") { deadlineDialog(step + 1) }
        val head = "ΤΕΛΕΥΤΑΙΑ ΜΕΡΑ ΜΕΤΑΓΡΑΦΩΝ · ${hours[step]}"
        val kind = rnd.nextInt(3)
        val avg = c.squad.sortedByDescending { it.rating }.take(11).map { it.rating }.average().toInt()
        when (kind) {
            0 -> {
                val p = c.squad.filter { it.name != "Φ. Σαπάκης" && it.loanFrom < 0 && it.rating >= 50 }.randomOrNull(rnd) ?: return deadlineDialog(step + 1)
                val bid = roundK(p.value * (1.2f + rnd.nextFloat() * 0.5f))
                val who = if (rnd.nextBoolean()) Foreign.all.random(rnd).name else Teams.defs[rnd.nextInt(1, Teams.N)].name
                return Dialog(head, "${who} κάνει προσφορά της τελευταίας στιγμής για τον ${p.name} (${p.rating}%): ${eur(bid)}. Θέλουν απάντηση σε δέκα λεπτά.", listOf(
                    Choice("Πούλα (${eur(bid)})", c.squad.size > 16) { c.book("Πώληση ${p.name}", bid); c.squad.remove(p); c.fans = max(0, c.fans - if (p.rating >= 60) 4 else 1); deadlineDialog(step + 1) },
                    Choice("Δεν πουλάω") { deadlineDialog(step + 1) },
                )).by(Faces.agent(who))
            }
            1 -> {
                val pos = Pos.values()[rnd.nextInt(1, 4)]
                val p = Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", pos, (avg + rnd.nextInt(-2, 7)).coerceIn(30, 92), rnd.nextInt(24, 31))
                val price = roundK(p.value * 0.55f)
                return Dialog(head, "Μια ομάδα με οικονομικά προβλήματα «ξεφορτώνεται» τον ${p.name} (${p.pos.short}, ${p.rating}%, ${p.age} ετών) για μόλις ${eur(price)}. Ευκαιρία ή παγίδα; Ο σκάουτερ λέει ότι είναι καθαρός.", listOf(
                    Choice("Πάρ' τον (${eur(price)})", c.money >= price && c.squad.size < 25) { c.book("Μεταγραφή ${p.name}", -price); p.contract = 2; c.squad += p; deadlineDialog(step + 1) },
                    Choice("Όχι") { deadlineDialog(step + 1) },
                )).by(Faces.agent(p.name))
            }
            else -> {
                val pos = Pos.values()[rnd.nextInt(1, 4)]
                val shown = (avg + rnd.nextInt(8, 16)).coerceAtMost(92)
                val real = (shown - rnd.nextInt(5, 30)).coerceAtLeast(25)
                val p = Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", pos, real, rnd.nextInt(22, 29))
                val price = roundK(shown * shown * 20f)
                return Dialog(head, "Ο «κουμπάρος» παίρνει τηλέφωνο λαχανιασμένος: «Έχω διαμάντι από τη Λατινική Αμερική! ${shown}%! Μόνο ${eur(price)}, αλλά τώρα, πριν το μάθουν οι μεγάλοι!» Δεν προλαβαίνεις δοκιμαστικό.", listOf(
                    Choice("Ρίσκαρε (${eur(price)})", c.money >= price && c.squad.size < 25) {
                        c.book("Μεταγραφή ${p.name}", -price); p.contract = 2; c.squad += p
                        Dialog(head, if (real >= shown - 8) "Ο ${p.name} έφτασε και είναι όντως καλός (${real}%)! Ο κουμπάρος αυτή τη φορά είπε αλήθεια." else "Ο ${p.name} έφτασε. Στην πρώτη προπόνηση σκόνταψε στη μπάλα. Πραγματική αξία ${real}%. Ο κουμπάρος έκλεισε το κινητό.", listOf(nextC))
                    },
                    Choice("Κλείσ' του το τηλέφωνο") { deadlineDialog(step + 1) },
                )).by(Faces.KOUMPAROS)
            }
        }
    }

    // =====================================================================
    // Αποθήκευση
    // =====================================================================

    fun encode(put: (String, Any) -> Unit) {
        put("x_owes", owes.joinToString(",")); put("x_grudge", grudge.joinToString(",")); put("x_secrets", secrets.joinToString(","))
        put("x_memo", memo.joinToString("#") { it.joinToString("~") })
        put("x_arcs", arcs.joinToString(";") { "${it.kind}|${it.step}|${it.target}|${it.value}|${it.timer}|${it.need}" })
        put("x_acad", "$academyLvl;" + academy.joinToString(";") { "${it.p.name}|${it.p.pos.name}|${it.p.rating}|${it.p.age}|${it.potential}|${it.err}" })
        put("x_last", "$lastHome,$lastAway,$lastHg,$lastAg,$protestOpen,$starSeason,$coachSeason,$deadlineSeason")
        put("x_loan", loanedOut.joinToString(";") { "${it.name}|${it.pos.name}|${it.rating}|${it.age}|${it.contract}|${it.wageMul}" })
        put("x_why", protestWhy)
    }

    fun decode(m: Map<String, String>) {
        reset()
        fun ints(k: String, into: IntArray) { m[k]?.split(',')?.mapNotNull { it.toIntOrNull() }?.forEachIndexed { i, v -> if (i < into.size) into[i] = v } }
        ints("x_owes", owes); ints("x_grudge", grudge); ints("x_secrets", secrets)
        m["x_memo"]?.split('#')?.forEachIndexed { i, s -> if (i < memo.size && s.isNotEmpty()) memo[i].addAll(s.split('~')) }
        m["x_arcs"]?.split(';')?.filter { it.isNotEmpty() }?.forEach { val p = it.split('|'); arcs += Arc(p[0].toInt(), p[1].toInt(), p[2], p[3].toInt(), p[4].toInt(), p[5].toBoolean()) }
        m["x_acad"]?.split(';')?.let { parts ->
            academyLvl = parts[0].toIntOrNull() ?: 0
            parts.drop(1).filter { it.isNotEmpty() }.forEach { val p = it.split('|'); academy += Kid(Player(p[0], Pos.valueOf(p[1]), p[2].toInt(), p[3].toInt()), p[4].toInt(), p[5].toInt()) }
        }
        m["x_last"]?.split(',')?.let { v -> lastHome = v[0].toInt(); lastAway = v[1].toInt(); lastHg = v[2].toInt(); lastAg = v[3].toInt(); protestOpen = v[4].toBoolean(); starSeason = v.getOrNull(5)?.toInt() ?: 0; coachSeason = v.getOrNull(6)?.toInt() ?: 0; deadlineSeason = v.getOrNull(7)?.toInt() ?: 0 }
        m["x_loan"]?.split(';')?.filter { it.isNotEmpty() }?.forEach { val p = it.split('|'); loanedOut += Player(p[0], Pos.valueOf(p[1]), p[2].toInt(), p[3].toInt()).also { pl -> pl.contract = p[4].toInt(); pl.wageMul = p[5].toFloat() } }
        protestWhy = m["x_why"] ?: ""
        if (protestOpen && lastHome < 0) protestOpen = false
    }
}
