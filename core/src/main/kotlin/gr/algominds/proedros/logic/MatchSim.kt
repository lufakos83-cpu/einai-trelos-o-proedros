package gr.algominds.proedros.logic

/** Ένας αγώνας λεπτό προς λεπτό. Η οθόνη τον «παίζει» ζωντανά, η προσομοίωση τον τρέχει μονορούφι. */
class MatchSim(private val c: Career) {
    var minute = 0
        private set
    var us = 0
        private set
    var them = 0
        private set
    val scorers = mutableListOf<String>()
    val oppScorers = mutableListOf<String>()
    /** Γεγονότα: (λεπτό, κείμενο, τύπος). Τύπος: 1 γκολ μας, -1 γκολ τους, 0 σχόλιο, 2 κρίσιμη στιγμή, 3 κάρτα/τραυματισμός. */
    val events = mutableListOf<Triple<Int, String, Int>>()
    var halftimeBoost = 0
    var refBias = 0
    var halftimePrim = 0
    var abandoned = false
    /** Καθυστερήσεις: ο τέταρτος διαιτητής «σηκώνει» την πινακίδα στο 90'. */
    var extra = 0
        private set
    /** Νοκ άουτ: ο αγώνας κρίνει πρόκριση (μονός ή ρεβάνς), με τα γκολ του πρώτου αγώνα. */
    private val ko = c.koInfo()
    val decisive get() = ko.first
    val aggUs get() = ko.second
    val aggThem get() = ko.third
    var inExtraTime = false
        private set
    /** Διαδικασία πέναλτι σε εξέλιξη. */
    var shootout = false
        private set
    var shootoutDone = false
        private set
    val pensUs = mutableListOf<Boolean>()
    val pensThem = mutableListOf<Boolean>()
    /** Ποιος εκτελεί πρώτος στα πέναλτι. */
    val penUsFirst = c.rnd.nextBoolean()
    private fun tiedNow() = us + aggUs == them + aggThem
    private val regulationOver get() = minute >= 90 + extra
    private fun needsMore(): Boolean = decisive && !abandoned && s.walkOff == 0 && tiedNow() && (!inExtraTime || !shootoutDone)
    val finished get() = regulationOver && !needsMore()
    val atHalftime get() = minute == 45

    /** Στημένο που «κάθισε»: σίγουρη νίκη. Πουλημένο: σίγουρη ήττα. Συμφωνία ισοπαλίας: σίγουρη ισοπαλία. */
    private val s = c.setup
    val fixedWin get() = s.fixedWin && !s.fixEaten && !s.sold && !s.soldDraw
    val fixedLoss get() = s.sold
    val fixedDraw get() = s.soldDraw && !s.fixedWin

    /** Κόκκινες κάρτες: κάθε μία ρίχνει τη δύναμη της ομάδας. */
    var ourReds = 0
        private set
    var theirReds = 0
        private set
    private val ourXI = run { c.setup.forcedActive = c.setup.forcedMode == 1; c.lineup() }
    private val theirXI = c.oppSquad().filter { it.available }.sortedByDescending { it.rating }.take(11)
    private val ourRedNames = mutableListOf<String>()
    private val theirRedNames = mutableListOf<String>()
    private val injuredNames = mutableListOf<String>()
    private var crowdUntil = -1
    /** Οδηγία από το τηλέφωνο στον πάγκο: 0 τίποτα, 1 επίθεση, 2 «κλείστε το». */
    var tactic = 0
        private set
    /** Επιρροή των ζωντανών δηλώσεων στον διαιτητή. */
    private var liveBias = 0
    private var liveCrowdUntil = -1
    /** Παρεμβάσεις του προέδρου σε αυτόν τον αγώνα (κάθε μία μία φορά, ως 3). */
    val used = mutableSetOf<Int>()
    val presidentLeft get() = 3 - used.size
    private var penGiven = false
    private var penMinute = 0
    fun facts() = MatchFacts(ourRedNames, theirRedNames, if (momentType in 0..1) momentType else -1, penGiven, penMinute, injuredNames)

    /** Βαθμός απόδοσης για τον καλύτερο παίκτη του αγώνα. */
    private val perf = mutableMapOf<String, Float>()
    val motm: String get() = perf.maxByOrNull { it.value }?.key ?: (ourXI.maxByOrNull { it.rating }?.name ?: "")

    /** Κρίσιμη στιγμή: 0 πέναλτι υπέρ, 1 πέναλτι κατά, 2 εισβολή οπαδών. -1 καμία. */
    var momentType = -1
        private set
    private val momentMinute = if (c.rnd.nextFloat() < 0.65f) c.rnd.nextInt(25, 81) else -1
    var momentPending = false
        private set

    init {
        s.forcedActive = s.forcedMode == 1
        for (p in ourXI) perf[p.name] = p.rating / 20f + c.rnd.nextFloat() * 2f
        if (fixedWin && s.fixEaten.not()) events += Triple(0, "Οι παίκτες ${c.opp().gen} μπαίνουν στο γήπεδο με ύφος ανθρώπων που ήρθαν για περίπατο.", 0)
        if (s.fixedWin && s.fixEaten) events += Triple(0, "Οι παίκτες ${c.opp().gen} μπαίνουν φουριόζοι. Κάτι δεν πάει καλά με τη «συμφωνία»...", 2)
    }

    /** Ο παίκτης που έκανε την τελευταία επίθεση (για την «περιγραφή» της φάσης). */
    var lastAttacker = ""
        private set

    /** Γκολ που θα ελεγχθεί από το VAR στο επόμενο λεπτό: 1 δικό μας, -1 δικό τους. */
    private var varCheck = 0
    private var subDone = false
    private var oppSubDone = false

    private fun ourGoal(text: (String) -> String): Triple<Int, String, Int> {
        us++
        if (!fixedWin && !fixedDraw && minute < 89 && c.rnd.nextFloat() < 0.16f) varCheck = 1
        val sc = c.pickOurScorer(); scorers += sc; lastAttacker = sc
        perf[sc] = (perf[sc] ?: 0f) + 3f
        return Triple(minute, text(sc), 1)
    }

    private fun theirGoal(): Triple<Int, String, Int> {
        them++
        if (!fixedLoss && !fixedDraw && minute < 89 && c.rnd.nextFloat() < (if (s.varBought) 0.45f else 0.16f)) varCheck = -1
        val sc = c.pickOppScorer(); oppScorers += sc; lastAttacker = sc
        val t = Texts.oppGoal(c.rnd).replace("{tou}", c.opp().gen).replace("{p}", sc)
        return Triple(minute, t, -1)
    }

    fun step(): Triple<Int, String, Int>? {
        if (finished || momentPending) return null
        if (regulationOver) {
            // Ισοπαλία σε νοκ άουτ: παράταση, μετά πέναλτι
            if (!inExtraTime) {
                inExtraTime = true; s.etPlayed = true
                extra += 30
                val ev = Triple(minute, "ΠΑΡΑΤΑΣΗ! Ισόπαλο ${if (aggUs + aggThem > 0) "το σύνολο" else "το παιχνίδι"} και πάμε για άλλα 30 λεπτά. Οι παίκτες πέφτουν στο χορτάρι με κράμπες.", 8)
                events += ev; return ev
            }
            if (!shootout) {
                shootout = true
                val ev = Triple(minute, "ΠΕΝΑΛΤΙ! Τίποτα δεν κρίθηκε σε 120 λεπτά. Ο πρόεδρος ψάχνει το κομποσκοίνι.", 9)
                events += ev; return ev
            }
            return null
        }
        minute++
        // Έλεγχος VAR για το γκολ του προηγούμενου λεπτού
        if (varCheck != 0) {
            val forUs = varCheck == 1; varCheck = 0
            val cancel = if (forUs) c.rnd.nextFloat() < (if (s.varBought) 0f else if (s.oppBoughtRef) 0.5f else 0.3f)
                         else c.rnd.nextFloat() < (if (s.varBought) 0.8f else 0.3f)
            val why = listOf("οφσάιντ κατά ένα νύχι", "χέρι στην εξέλιξη της φάσης", "φάουλ στην αρχή της φάσης", "η μπάλα είχε βγει άουτ").random(c.rnd)
            val ev = if (cancel) {
                if (forUs) { us--; scorers.removeLastOrNull()?.let { perf[it] = (perf[it] ?: 0f) - 3f }; Triple(minute, "VAR: το γκολ ΑΚΥΡΩΝΕΤΑΙ για $why! Η κερκίδα έχει πάρει φωτιά.", 6) }
                else { them--; oppScorers.removeLastOrNull(); Triple(minute, "VAR: το γκολ ${c.opp().gen} ΑΚΥΡΩΝΕΤΑΙ για $why!", -6) }
            } else Triple(minute, if (forUs) "VAR: μετά από τρία λεπτά αγωνίας, το γκολ ΜΕΤΡΑΕΙ!" else "VAR: το γκολ ${c.opp().gen} μετράει. Τρία λεπτά ελπίδας για το τίποτα.", if (forUs) 7 else -7)
            events += ev; return ev
        }
        // Αλλαγές
        if (!subDone && minute in 60..75 && c.rnd.nextFloat() < 0.07f) {
            subDone = true
            val xi = c.lineup().toSet()
            val out = c.lineup().filter { it.pos != Pos.GK }.minByOrNull { (perf[it.name] ?: 0f) + it.rating / 20f }
            val inn = c.squad.filter { it !in xi && it.available && it.pos != Pos.GK }.maxByOrNull { it.rating }
            if (out != null && inn != null) { val ev = Triple(minute, "Αλλαγή για τον Πουθεναϊκό: βγαίνει ο ${out.name}, μπαίνει ο ${inn.name}.", 0); events += ev; return ev }
        }
        if (!oppSubDone && minute in 55..80 && c.rnd.nextFloat() < 0.06f) {
            oppSubDone = true
            val ev = Triple(minute, "Διπλή αλλαγή ${c.opp().gen}. Ο προπονητής τους κοιτάζει το ρολόι.", 0); events += ev; return ev
        }
        if (c.rnd.nextFloat() < 0.035f) {
            val ours = c.rnd.nextBoolean()
            val t = if (ours) listOf("Κόρνερ για τον Πουθεναϊκό. Όλοι ψηλά στην περιοχή!", "Φάουλ στο ύψος της περιοχής για εμάς.", "Οφσάιντ ο επιθετικός μας, για λίγο.", "Ο τερματοφύλακάς τους μπλοκάρει σταθερά μια σέντρα.")
                    else listOf("Κόρνερ ${c.opp().gen}. Ο Σαπάκης φωνάζει «ΠΑΡΕ ΤΟΝ ΔΙΚΟ ΣΟΥ!».", "Φάουλ στο κέντρο. Ο διαιτητής δείχνει «συνεχίστε».", "Οφσάιντ ο επιθετικός τους. Η κερκίδα πανηγυρίζει σαν γκολ.")
            val ev = Triple(minute, t.random(c.rnd), 0); events += ev; return ev
        }
        if (minute == 90 && !extraSet) { extraSet = true; extra = (c.rnd.nextInt(1, 5) + pendingExtra).coerceIn(0, 9); pendingExtra = 0
            if (extra > 0) { val ev = Triple(minute, "Ο τέταρτος διαιτητής σηκώνει την πινακίδα: +$extra λεπτά καθυστερήσεις.", 0); events += ev; return ev } }
        if (s.forcedMode == 2 && minute == 61 && !s.forcedActive) {
            s.forcedActive = true
            perf[s.forcedName] = 1f
            val ev = Triple(minute, "Αλλαγή για τον Πουθεναϊκό: μπαίνει ο ${s.forcedName}. Ο προπονητής δεν κοιτάζει προς το επίσημο.", 0)
            events += ev; return ev
        }
        if (minute == momentMinute && !(fixedWin && momentType == -1 && c.rnd.nextBoolean())) {
            momentType = if (c.isHome() && c.fanState() == 0 && us < them && !fixedWin) 2 else if (c.rnd.nextBoolean()) 0 else 1
            momentPending = true
            val t = when (momentType) {
                0 -> "Ανατροπή στην περιοχή τους! Ο διαιτητής πηγαίνει στο μόνιτορ του VAR..."
                1 -> "Χέρι στην περιοχή μας; Ο διαιτητής πηγαίνει στο μόνιτορ του VAR..."
                else -> "Οι οπαδοί σπάνε την περίφραξη και ετοιμάζονται να κατέβουν στον αγωνιστικό χώρο!"
            }
            val ev = Triple(minute, t, 2); events += ev; return ev
        }
        // Σενάριο: στημένοι αγώνες καταλήγουν εκεί που «συμφωνήθηκε».
        if (fixedWin && minute >= 78 && us <= them && c.rnd.nextFloat() < (minute - 76) / 10f) {
            val ev = ourGoal { sc -> if (c.rnd.nextBoolean()) "ΓΚΟΛ! Ο τερματοφύλακας ${c.opp().gen} «γλιστράει» και ο $sc σκοράρει!" else "ΓΚΟΛ! Ο $sc βρίσκει την άμυνα ${c.opp().gen} να κοιτάζει τα σύννεφα!" }
            events += ev; return ev
        }
        if (fixedLoss && minute >= 75 && us >= them && c.rnd.nextFloat() < (minute - 73) / 10f) {
            val ev = theirGoal(); events += ev; return ev
        }
        if (fixedDraw && minute >= 80 && us != them && c.rnd.nextFloat() < (minute - 78) / 10f) {
            val ev = if (us < them) ourGoal { sc -> "Γκολ ισοφάρισης από τον $sc. Οι αντίπαλοι αμυντικοί τον χειροκροτούν." } else theirGoal()
            events += ev; return ev
        }
        // Παρεμβάσεις που «οπλίστηκαν» από το γραφείο και ενεργοποιούνται μόνες τους.
        if (s.ballboys && !s.ballboysFired && minute >= 70 && us > them && !fixedLoss) {
            s.ballboysFired = true
            val ev = Triple(minute, "Οι μπαλαδόροι εξαφανίστηκαν. Η μπάλα «χάθηκε» στο διπλανό χωράφι για τρίτη φορά. Οι παίκτες ${c.opp().gen} τραβάνε τα μαλλιά τους.", 0)
            events += ev; return ev
        }
        if (s.crowdSignal && !s.crowdFired && minute >= 60 && us <= them && !fixedLoss) {
            s.crowdFired = true; crowdUntil = minute + 15
            val ev = Triple(minute, "Ο πρόεδρος σηκώνεται όρθιος στο επίσημο. Η κερκίδα παίρνει το σύνθημα: καπνογόνα, ντουντούκες, το γήπεδο τρέμει!", 2)
            events += ev; return ev
        }
        if (s.lights && !s.lightsFired && minute >= 75 && us < them && !fixedLoss) {
            s.lightsFired = true
            val ev = Triple(minute, "ΣΚΟΤΑΔΙ! Οι προβολείς «κάηκαν». Είκοσι λεπτά διακοπή. Οι παίκτες ${c.opp().gen} κρυώνουν στα αποδυτήρια, οι δικοί μας κάνουν διατάσεις με φακούς.", 2)
            events += ev; return ev
        }
        val boost = (if (minute > 45) halftimeBoost else 0) - ourReds * 6 + theirReds * 6 + liveBias
        var (pa, pb) = c.goalRates(boost, if (minute > 45) refBias else 0)
        if (s.ballboysFired) pb *= 0.6f
        if (minute < crowdUntil) { pa *= 1.35f; pb *= 0.9f }
        if (s.lightsFired) { pa *= 1.3f; pb *= 0.5f }
        if (minute < liveCrowdUntil) { pa *= 1.3f; pb *= 0.9f }
        when (tactic) { 1 -> { pa *= 1.35f; pb *= 1.3f }; 2 -> { pa *= 0.6f; pb *= 0.65f } }
        if (fixedWin) { pb = if (us >= them + 2) pb * 0.4f else 0f }
        if (fixedLoss) { pa = if (minute >= 70) 0f else pa * 0.25f }
        if (fixedDraw) { pa *= 0.4f; pb *= 0.4f }
        val r = c.rnd.nextFloat()
        val ev: Triple<Int, String, Int>? = when {
            r < pa -> ourGoal { sc -> Texts.ourGoal(c.rnd).replace("{p}", sc) }
            r < pa + pb -> theirGoal()
            r < pa * 2.6f + pb -> chance(true)
            r < pa * 2.6f + pb * 2.6f -> chance(false)
            r < pa * 2.6f + pb * 2.6f + 0.012f -> card()
            r < pa * 2.6f + pb * 2.6f + 0.016f -> injury()
            c.rnd.nextFloat() < 0.07f -> Triple(minute, Commentary.line(c), 0)
            else -> null
        }
        if (ev != null) events += ev
        return ev
    }

    /** Ευκαιρία που δεν έγινε γκολ: απόκρουση, δοκάρι, άουτ. */
    private fun chance(ours: Boolean): Triple<Int, String, Int> {
        val name = if (ours) c.pickOurScorer() else c.pickOppScorer()
        lastAttacker = name
        if (ours) perf[name] = (perf[name] ?: 0f) + 0.6f
        val t = if (ours) listOf("Σουτ του $name... ΑΠΟΚΡΟΥΣΗ! Ο τερματοφύλακας ${c.opp().gen} πετάει!", "ΔΟΚΑΡΙ! Ο $name ακόμα κρατάει το κεφάλι του!", "Ο $name μόνος του... ΑΟΥΤ! Για ελάχιστα εκατοστά!", "Κεφαλιά του $name... πάνω από το οριζόντιο!", "Ο $name σουτάρει, η μπάλα κοντράρει και βγαίνει κόρνερ!")
            else listOf("Σουτ του $name... ο τερματοφύλακάς μας αποκρούει!", "ΔΟΚΑΡΙ για ${c.opp().acc}! Ο $name δεν το πιστεύει!", "Ο $name σε θέση βολής... άουτ! Ανάσα στην κερκίδα!", "Ο $name πλασάρει, ο αμυντικός μας σώζει πάνω στη γραμμή!", "Κεφαλιά του $name, λίγο έξω!")
        return Triple(minute, t.random(c.rnd), if (ours) 4 else -4)
    }

    /** Κάρτα: συνήθως κίτρινη, σπάνια κόκκινη. Οι αγορασμένοι διαιτητές έχουν «προτιμήσεις». */
    private fun card(): Triple<Int, String, Int>? {
        val ours = c.rnd.nextFloat() < (if (s.refBought) 0.3f else if (s.oppBoughtRef) 0.7f else 0.5f)
        val red = c.rnd.nextFloat() < 0.12f
        return if (ours) {
            val p = ourXI.filter { it.pos != Pos.GK }.randomOrNull(c.rnd) ?: return null
            if (red && ourReds < 2) { ourReds++; p.banned = 2; ourRedNames += p.name; perf[p.name] = (perf[p.name] ?: 0f) - 3f
                Triple(minute, "ΚΟΚΚΙΝΗ στον ${p.name}! Παίζουμε με παίκτη λιγότερο. Χάνει και τον επόμενο αγώνα.", 3) }
            else { perf[p.name] = (perf[p.name] ?: 0f) - 0.5f; Triple(minute, "Κίτρινη κάρτα στον ${p.name} για ${Texts.foul(c.rnd)}.", 3) }
        } else {
            val name = theirXI.filter { it.pos != Pos.GK }.randomOrNull(c.rnd)?.name ?: "τον αμυντικό ${c.opp().gen}"
            if (red && theirReds < 2) { theirReds++; theirRedNames += name; Triple(minute, "ΚΟΚΚΙΝΗ στον $name! ${Greek.cap1(c.opp().nom)} μένει με δέκα.", 3) }
            else Triple(minute, "Κίτρινη στον $name για ${Texts.foul(c.rnd)}.", 3)
        }
    }

    /** Τραυματισμός παίκτη μας: χάνει μερικές εβδομάδες. */
    private fun injury(): Triple<Int, String, Int>? {
        val p = ourXI.filter { it.available }.randomOrNull(c.rnd) ?: return null
        if (p.name == "Φ. Σαπάκης") return null
        val weeks = (listOf(1, 1, 2, 2, 3, 4, 6).random(c.rnd) - c.fac[4]).coerceAtLeast(1)
        p.injured = weeks + 1; injuredNames += p.name
        return Triple(minute, "Ο ${p.name} πέφτει κρατώντας ${Texts.bodyPart(c.rnd)}. Βγαίνει με φορείο. Εκτός για $weeks ${if (weeks == 1) "εβδομάδα" else "εβδομάδες"}.", 3)
    }

    /** Ολοκληρώνει την κρίσιμη στιγμή πέναλτι. Επιστρέφει το γεγονός γκολ, αν μπήκε. */
    fun resolvePenalty(given: Boolean, text: String): Triple<Int, String, Int>? {
        momentPending = false
        penGiven = given; penMinute = minute
        events += Triple(minute, text, 0)
        if (!given) return null
        val forUs = momentType == 0
        val scores = when { forUs && fixedWin -> true; !forUs && fixedWin -> false; forUs && fixedLoss -> minute < 70 && c.rnd.nextFloat() < 0.3f; else -> c.rnd.nextFloat() < 0.78f }
        if (scores) {
            val ev = if (forUs) ourGoal { sc -> "ΓΚΟΛ ΑΠΟ ΤΗΝ ΑΣΠΡΗ ΒΟΥΛΑ! $sc!" }
            else { val e = theirGoal(); Triple(e.first, "Γκολ από πέναλτι. Εκτελεστής ο ${oppScorers.last()}.", -1) }
            events += ev; return ev
        }
        val keeper = if (forUs) "Ο τερματοφύλακας ${c.opp().gen} αποκρούει! Αδιανόητο!" else "Το πέναλτι πάει στα σύννεφα! Ο ${ourXI.firstOrNull { it.pos == Pos.GK }?.name ?: "τερματοφύλακάς μας"} χορεύει!"
        events += Triple(minute, keeper, 0)
        return null
    }

    /** Εισβολή οπαδών: let=true τους αφήνεις (διακοπή), αλλιώς τους ηρεμείς. */
    fun resolveInvasion(let: Boolean): String {
        momentPending = false
        return if (let) {
            abandoned = true; us = 0; them = 3; extra = 0; extraSet = true; minute = 90
            events += Triple(90, "Ο διαιτητής διακόπτει οριστικά τον αγώνα. Χάνεται στα χαρτιά 0-3.", 0)
            "Οι οπαδοί κατέβηκαν. Ο αγώνας διακόπηκε."
        } else {
            events += Triple(minute, "Ο πρόεδρος κατεβαίνει στην περίφραξη και ηρεμεί την κερκίδα. Ο αγώνας συνεχίζεται.", 0)
            "Τους ηρέμησες. Κάποιοι σε έβρισαν, αλλά συνεχίζουμε."
        }
    }

    private var extraSet = false
    private var pendingExtra = 0

    // ---------- Ο πρόεδρος στο επίσημο ----------

    fun canPresident(): Boolean = !finished && !momentPending && presidentLeft > 0 && minute in 1..89 && !abandoned

    fun presidentDialog(): Dialog {
        val lead = us > them; val behind = us < them
        fun ch(id: Int, label: String, run: () -> Dialog?) = Choice(if (id in used) "$label ✓" else label, id !in used && presidentLeft > 0) { run() }
        return Dialog("Ο πρόεδρος στο επίσημο · ${minute}'", "Σκορ ${us}-${them}. Παρεμβάσεις που απομένουν σε αυτόν τον αγώνα: $presidentLeft.", listOf(
            ch(1, "Τηλέφωνο στον πάγκο…") { benchDialog() },
            ch(2, "Πίεση στον τέταρτο διαιτητή") { used += 2; fourth(lead, behind) },
            ch(3, "Ζωντανή σύνδεση από το επίσημο…") { liveDialog() },
            ch(4, "Αποχώρηση της ομάδας από το γήπεδο!") { walkConfirm() },
            Choice("Κάθομαι ήσυχος") { null },
        ))
    }

    private fun benchDialog(): Dialog = Dialog("Τηλέφωνο στον πάγκο", "Ο ${c.coachName} σηκώνει το κινητό με ύφος «πάλι εσύ;».", listOf(
        Choice("«Όλοι στην επίθεση!»") { bench(1) },
        Choice("«Κλείστε το, κρατάμε!»") { bench(2) },
        Choice("Πίσω") { presidentDialog() },
    ))

    private fun bench(t: Int): Dialog {
        used += 1
        val sensible = (t == 1 && us <= them) || (t == 2 && us > them)
        val p = when (c.coachTrait) { 1 -> 0.9f; 0 -> if (sensible) 0.8f else 0.45f; else -> 0.35f }
        return if (c.rnd.nextFloat() < p) {
            tactic = t
            events += Triple(minute, if (t == 1) "Ο προπονητής φωνάζει σε όλους να ανέβουν. Ακόμα και ο τερματοφύλακας κοιτάζει προς τα μπρος." else "Ο προπονητής βάζει όλους πίσω από την μπάλα. Το λεωφορείο παρκάρισε.", 0)
            ok("Έγινε", if (t == 1) "Ο ${c.coachName} κλείνει και φωνάζει «ΟΛΟΙ ΜΠΡΟΣΤΑ!». Θα βάλουμε περισσότερα, αλλά θα φάμε κιόλας." else "Ο ${c.coachName} κατεβάζει τους παίκτες στην άμυνα. Λιγότερη μπάλα, λιγότερα γκολ.")
        } else {
            c.coachMood = (c.coachMood - 6).coerceAtLeast(0)
            if (c.coachTrait == 2) c.weekNotes += "Ο ${c.coachName} είπε στη μικτή ζώνη ότι «ο πρόεδρος τηλεφωνεί στον πάγκο σαν να παραγγέλνει σουβλάκια»."
            ok("Σε αγνόησε", "Ο ${c.coachName} κοίταξε το κινητό, το γύρισε ανάποδα στον πάγκο και συνέχισε να μασάει τσίχλα.")
        }
    }

    private fun fourth(lead: Boolean, behind: Boolean): Dialog {
        if (c.rnd.nextFloat() < 0.3f) s.fourthFine = true
        return when {
            lead -> { pendingExtra = -2; ok("Ο τέταρτος", "Κατέβηκες ως τον πάγκο και του θύμισες πόσο σέβεσαι τον «σκληρά εργαζόμενο τέταρτο διαιτητή». Οι καθυστερήσεις θα είναι λίγες.") }
            else -> { pendingExtra = c.rnd.nextInt(3, 6); ok("Ο τέταρτος", "«Πόσα λεπτά χάθηκαν με τα πεσίματα, ε;» Ο τέταρτος διαιτητής σημειώνει κάτι στο χαρτάκι. Θα δοθούν πολλές καθυστερήσεις.${if (!behind) " Τουλάχιστον θα έχουμε χρόνο για το νικητήριο." else ""}") }
        }
    }

    private fun liveDialog(): Dialog = Dialog("Ζωντανά από το επίσημο", "Η κάμερα της εκπομπής σε πλησιάζει. Το κόκκινο λαμπάκι αναβοσβήνει.", listOf(
        Choice("Επίθεση στη διαιτησία") {
            used += 3; c.heat += 3; if (c.rnd.nextFloat() < 0.5f) s.liveFine = true
            if (!c.referee().foreign && c.rnd.nextFloat() < 0.7f) { liveBias = 3; events += Triple(minute, "Ο διαιτητής είδε τον πρόεδρο στις οθόνες. Από εκεί και πέρα σφυρίζει με ύφος ανθρώπου που σκέφτεται το μέλλον του.", 0)
                ok("Έπιασε", "«ΚΛΕΦΤΕΣ! ΘΑ ΤΑ ΠΟΥΜΕ ΣΤΑ ΓΡΑΦΕΙΑ!» Ο διαιτητής σε είδε στον γιγαντοοθόνη. Πλέον τα «πενηντα-πενήντα» είναι δικά μας.") }
            else ok("Δεν έπιασε", "Ο διαιτητής ούτε που γύρισε να κοιτάξει. Οι δηλώσεις σου όμως θα παιχτούν σε όλα τα δελτία.")
        },
        Choice("Ξεσήκωσε την κερκίδα", c.isHome() && !s.neutral) {
            used += 3; liveCrowdUntil = minute + 12; c.fans = (c.fans + 2).coerceAtMost(100); if (c.rnd.nextFloat() < 0.25f) s.liveFine = true
            events += Triple(minute, "Ο πρόεδρος σηκώνει τα χέρια στην κερκίδα. Το γήπεδο παίρνει φωτιά!", 2)
            ok("Φωτιά", "Η κερκίδα πήρε το σήμα. Για ένα δωδεκάλεπτο, το γήπεδο θα τρέμει.")
        },
        Choice("Δηλώσεις «σοβαρού κυρίου»") { used += 3; c.media = (c.media + 5).coerceAtMost(100); ok("Ο κύριος", "«Σεβόμαστε τον αντίπαλο, το ποδόσφαιρο και τους θεσμούς.» Οι δημοσιογράφοι έπαθαν σοκ. Σε συμπαθούν λίγο περισσότερο.") },
        Choice("Πίσω") { presidentDialog() },
    ))

    private fun walkConfirm(): Dialog = Dialog("Αποχώρηση;", "Θα κατεβάσεις την ομάδα από το γήπεδο σε ένδειξη διαμαρτυρίας. Ο αγώνας διακόπτεται και αποφασίζει η επιτροπή. Συνήθως αυτό σημαίνει 0-3, πρόστιμο και κεκλεισμένων των θυρών. Μερικές φορές όμως, με τις σωστές «γνωριμίες», δικαιώνεσαι.", listOf(
        Choice("Όλοι στα αποδυτήρια!") { used += 4; walkOff() },
        Choice("Όχι, ας συνεχίσουμε") { presidentDialog() },
    ))

    private fun walkOff(): Dialog {
        val controversy = ourRedNames.isNotEmpty() || (momentType == 1 && penGiven) || s.oppBoughtRef
        val avg = (1 until Teams.N).sumOf { c.relations[it] } / (Teams.N - 1f)
        val chance = (0.12f + (if (controversy) 0.25f else 0f) + (if (c.fedPresident) 0.3f else 0f) + avg / 300f - (if (c.alliance) 0.1f else 0f)).coerceIn(0.05f, 0.8f)
        val won = !c.opp().foreign && c.rnd.nextFloat() < chance
        s.walkOff = if (won) 1 else 2
        if (won && c.fedPresident) { us = 3; them = 0 } else if (won) { us = 0; them = 0 } else { us = 0; them = 3 }
        scorers.clear(); oppScorers.clear()
        extra = 0; minute = 90; extraSet = true
        events += Triple(90, "Ο πρόεδρος κατεβάζει την ομάδα από το γήπεδο! Ο αγώνας διακόπτεται. Η επιτροπή αποφάσισε: ${us}-${them}.", 2)
        c.heat += 3
        return ok(if (won) "Δικαίωση!" else "Βαριά τιμωρία", if (won) "Η επιτροπή «διαπίστωσε σοβαρές παρατυπίες στη διαιτησία». Ο αγώνας κατοχυρώνεται ${us}-${them}. Οι αντίπαλοι ουρλιάζουν για σκάνδαλο." else "Η επιτροπή κατοχύρωσε τον αγώνα 0-3 στον αντίπαλο. Ακολουθούν πρόστιμο και κεκλεισμένων των θυρών.")
    }

    // ---------------- Διαδικασία πέναλτι ----------------

    /** Ποιος κλωτσάει τώρα: true εμείς. */
    fun nextKickOurs(): Boolean = if (penUsFirst) pensUs.size == pensThem.size else pensThem.size > pensUs.size

    private val ourTakers by lazy { ourXI.filter { it.name !in ourRedNames }.sortedByDescending { (if (it.pos == Pos.FW) 20 else if (it.pos == Pos.MF) 10 else 0) + it.rating } }
    private val theirTakers by lazy { theirXI.filter { it.name !in theirRedNames }.sortedByDescending { (if (it.pos == Pos.FW) 20 else if (it.pos == Pos.MF) 10 else 0) + it.rating } }
    fun nextKicker(): String {
        val ours = nextKickOurs()
        val list = if (ours) ourTakers else theirTakers
        val n = if (ours) pensUs.size else pensThem.size
        return list.getOrNull(n % list.size.coerceAtLeast(1))?.name ?: if (ours) "Φ. Σαπάκης" else "ο αρχηγός τους"
    }

    /** Αποτέλεσμα εκτέλεσης: kind 0 γκολ, 1 απόκρουση, 2 δοκάρι, 3 άουτ/«στο ταμείο». */
    class Kick(val ours: Boolean, val name: String, val kind: Int, val text: String)

    /**
     * Μία εκτέλεση. mod: επιρροή του προέδρου (θετικό βοηθάει όποιον κλωτσάει).
     * panenka: ο πρόεδρος φώναξε «ΠΑΝΕΝΚΑ!».
     */
    fun kick(mod: Float = 0f, panenka: Boolean = false): Kick? {
        if (!shootout || shootoutDone) return null
        val ours = nextKickOurs()
        val name = nextKicker()
        val rating = (if (ours) ourTakers else theirTakers).firstOrNull { it.name == name }?.rating ?: 50
        var p = 0.72f + (rating - 60) / 400f + mod
        if (ours && fixedLoss) p -= 0.4f
        if (!ours && fixedLoss) p += 0.2f
        if (panenka) p = if (c.rnd.nextFloat() < 0.55f) 1f else 0f
        val goal = c.rnd.nextFloat() < p.coerceIn(0.05f, 0.97f)
        val kind = if (goal) 0 else listOf(1, 1, 2, 3).random(c.rnd)
        val text = when {
            panenka && goal -> "$name... ΠΑΝΕΝΚΑ! Η μπάλα κρέμεται, ο τερματοφύλακας έχει ήδη πέσει. Ποίημα!"
            panenka -> "$name δοκιμάζει Πανένκα. Ο τερματοφύλακας μένει όρθιος και την πιάνει με το ένα χέρι. Η κερκίδα σιωπά."
            kind == 0 -> listOf("$name: δυνατά, στη γωνία. ΓΚΟΛ!", "$name: ψύχραιμα, ο τερματοφύλακας στην άλλη μεριά. ΓΚΟΛ!", "$name: χαμηλά, δίπλα στο δοκάρι. ΓΚΟΛ!", "$name: στη μέση, ενώ ο τερματοφύλακας βουτάει. ΓΚΟΛ!").random(c.rnd)
            kind == 1 -> listOf("$name... ΑΠΟΚΡΟΥΣΗ! Ο τερματοφύλακας το μάντεψε!", "$name... πιασμένο! Ο τερματοφύλακας χορεύει στη γραμμή.").random(c.rnd)
            kind == 2 -> "$name... ΔΟΚΑΡΙ! Το σίδερο τρέμει ακόμα."
            else -> listOf("$name... ΣΤΟ ΤΑΜΕΙΟ! Η μπάλα πάει να αγοράσει εισιτήριο.", "$name... πάνω από το οριζόντιο, στην τρίτη σειρά της κερκίδας.").random(c.rnd)
        }
        if (ours) pensUs += goal else pensThem += goal
        events += Triple(minute, "Πέναλτι: $text", if (ours) (if (goal) 1 else 4) else (if (goal) -1 else -4))
        checkShootout()
        return Kick(ours, name, kind, text)
    }

    private fun checkShootout() {
        val a = pensUs.count { it }; val b = pensThem.count { it }
        val na = pensUs.size; val nb = pensThem.size
        val done = if (na <= 5 && nb <= 5) {
            val leftA = 5 - na; val leftB = 5 - nb
            a + leftA < b || b + leftB < a || (na == 5 && nb == 5 && a != b)
        } else na == nb && a != b
        if (done) {
            shootoutDone = true
            s.koResult = if (a > b) 1 else -1
            s.pens = "$a-$b"
            events += Triple(minute, if (a > b) "ΠΡΟΚΡΙΣΗ ΣΤΑ ΠΕΝΑΛΤΙ $a-$b! Ο πρόεδρος φιλάει τον Σαπάκη στο στόμα." else "Αποκλεισμός στα πέναλτι $a-$b. Ο πρόεδρος κοιτάζει το κενό.", if (a > b) 2 else -2)
        }
    }

    val pensScore get() = "${pensUs.count { it }}-${pensThem.count { it }}"

    fun runToEnd() {
        while (!finished) {
            if (shootout && !shootoutDone) { kick(); continue }
            if (momentPending) {
                if (momentType == 2) resolveInvasion(false)
                else { val (g, t) = c.penaltyMoment(momentType == 0, false); resolvePenalty(g, t) }
            }
            step()
        }
    }
}

object Commentary {
    private val generic = listOf(
        "Ο Σαπάκης σκόνταψε στη γραμμή του κόρνερ. Μόνος του.",
        "Μια κότα πέρασε από τον αγωνιστικό χώρο. Ο διαιτητής δεν σφύριξε.",
        "Σουτ από τα 30 μέτρα... στο διπλανό χωράφι.",
        "Ο Τσιμεντάς σταματά την επίθεση με το πρόσωπο.",
        "Η κερκίδα φωνάζει «ΠΡΟΕΔΡΕ, ΑΓΟΡΑΣΕ ΠΑΙΚΤΕΣ!».",
        "Ο Βολιδάκης ζητάει την μπάλα. Δεν του τη δίνει κανείς.",
        "Φάουλ στο κέντρο. Ο Μπουλντόζας κοιτάζει τον ουρανό.",
        "Ο Χωραφάς σουτάρει από τα 40 μέτρα. Η μπάλα ακόμα ανεβαίνει.",
        "Ο προπονητής φωνάζει κάτι. Κανείς δεν καταλαβαίνει τι.",
        "Διακοπή: ένα τρακτέρ μπλόκαρε την είσοδο των αποδυτηρίων.",
        "Ο Καμπίσιος κάνει τρίπλα σε δύο αντιπάλους και σε έναν συμπαίκτη.",
        "Ο επόπτης σηκώνει τη σημαία. Μετά τη χαμηλώνει. Μετά πάλι τη σηκώνει.",
        "Ο τερματοφύλακας βγαίνει μέχρι τη σέντρα. Κανείς δεν ξέρει γιατί.",
        "Καπνογόνο στην κερκίδα. Για λίγα λεπτά παίζουμε στα τυφλά.",
    )
    private val bought = listOf(
        "Ο διαιτητής σφυρίζει φάουλ υπέρ μας από τα 30 μέτρα. Κανείς δεν είδε επαφή.",
        "Ο διαιτητής κοιτάζει προς το επίσημο. Ο πρόεδρος του κλείνει το μάτι.",
        "Κίτρινη στον αντίπαλο αμυντικό επειδή «κοίταξε άσχημα».",
    )
    private val fixed = listOf(
        "Ο αντίπαλος τερματοφύλακας δένει τα κορδόνια του. Για τρίτη φορά.",
        "Η αντίπαλη άμυνα ανοίγει σαν αυλαία.",
    )
    private val soldLines = listOf(
        "Ο επιθετικός μας βρίσκεται μόνος μπροστά στην εστία και πασάρει... στον αντίπαλο.",
        "Οι παίκτες μας τρέχουν με τον ρυθμό απογευματινού περιπάτου.",
    )
    private val euro = listOf(
        "Οι ξένοι οπαδοί τραγουδούν. Οι δικοί μας απαντούν με κλαρίνο.",
        "Ο ξένος σχολιαστής προσπαθεί να προφέρει «Πουθεναϊκός». Αποτυγχάνει.",
    )

    fun line(c: Career): String {
        val s = c.setup
        val pool = mutableListOf<String>().apply {
            addAll(generic)
            addAll(Texts.commentary.map { it.replace("{opp}", c.opp().short) })
            if (s.refBought) addAll(bought)
            if (s.fixedWin && !s.fixEaten) addAll(fixed)
            if (s.sold) addAll(soldLines)
            if (c.opp().foreign) addAll(euro)
        }
        return pool[c.rnd.nextInt(pool.size)]
    }
}
