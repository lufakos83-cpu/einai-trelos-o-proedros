package gr.algominds.proedros.logic

/** Χαρακτήρας δικαστή. Η ένδειξη είναι ό,τι βλέπει ο πρόεδρος στην αίθουσα. */
enum class Judge(val clue: String, val truth: String) {
    STRICT("Δεν χαμογέλασε ούτε όταν του έπεσε το σφυρί στο πόδι.", "αυστηρός, μισεί τα θεάματα"),
    FAN("Από το συρτάρι του ξεπροβάλλει μια άκρη από κασκόλ.", "φίλαθλος"),
    HASTY("Κοιτάζει το ρολόι κάθε δύο λεπτά. Έχει κλείσει τραπέζι για ψάρι.", "βιαστικός, θέλει να τελειώνουμε"),
    FORMAL("Έχει μπροστά του τρεις κώδικες, χάρακα και τρία χρωματιστά στυλό.", "τυπολάτρης, λατρεύει τις διαδικασίες"),
}

class TOpt(val label: String, val tip: String = "", val enabled: Boolean = true, val nod: Boolean = false)
class TStage(val title: String, val text: String, val opts: List<TOpt>)

/**
 * Δίκη σε φάσεις: υπεράσπιση, ντόρος έξω από το δικαστήριο, γραμμή άμυνας, μάρτυρας κατηγορίας,
 * «βόμβα» της εισαγγελίας, τρεις ερωτήσεις, αγόρευση, απόφαση.
 * Η αθώωση θέλει συνέπεια, να διαβάσεις τον δικαστή και να μην εμπιστεύεσαι τυφλά τον δικηγόρο.
 */
class Trial(private val c: Career) {
    private val r = c.rnd
    val case = c.pendingCourt!!
    val judge: Judge = Judge.values()[r.nextInt(4)]
    val judgeName = "${NamePool.first.random(r)} ${NamePool.last.random(r)}"
    /** Αν ο φίλαθλος δικαστής είναι με εμάς ή με τους αντιπάλους. */
    private val judgeOurs = r.nextBoolean()

    var step = 0; private set
    var points = 0; private set
    var reaction = ""; private set
    var headline = "«ΣΗΜΕΡΑ Η ΔΙΚΗ ΤΟΥ ΑΙΩΝΑ» · Συνεργεία από έξι κανάλια έξω από τα δικαστήρια"; private set
    var verdict = ""; private set
    var over: GameOver? = null; private set
    val done get() = step >= 10

    // Υπεράσπιση
    private var lq = 0          // ποιότητα δικηγόρου 0..5
    private var lawyerCost = 0
    private var lawyerName = ""
    private var lawyerStar = false
    private val reliability get() = if (lq == 0) 0f else (0.35f + lq * 0.12f).coerceAtMost(0.95f)

    // Γραμμή άμυνας: 0 άρνηση, 1 παραδοχή μικρών, 2 φορτώνω σε άλλον
    private var strategy = 0
    private var contradicted = false

    private val witnesses = listOf(
        "τον πρώην φροντιστή του συλλόγου" to "Τον απολύσατε πέρσι για «χαμένες» φανέλες.",
        "έναν ταξιτζή που «άκουσε τα πάντα» από τον καθρέφτη" to "Χρωστάει στοιχήματα σε μισή πόλη.",
        "την πρώην γραμματέα σου" to "Γράφει βιβλίο για τον σύλλογο και θέλει διαφήμιση.",
        "έναν βοηθό διαιτητή που «μετάνιωσε»" to "Έχει ήδη καταδικαστεί για ψευδορκία.",
        "τον κουμπάρο σου, με γυαλιά ηλίου μέσα στην αίθουσα" to "Του χρωστάς 20.000 από τα βαφτίσια.",
        "τον ψήστη από την καντίνα του γηπέδου" to "Του κλείσατε την καντίνα για να βάλετε σούσι μπαρ.",
    )
    private val witness = witnesses.random(r)
    private val witnessFlaw = r.nextFloat() < 0.55f
    private val bombs = listOf(
        "ηχογράφηση από κοριό στο γραφείο σου, όπου ακούγεται η λέξη «κανονίστηκε»",
        "κίνηση λογαριασμού στην Κύπρο με αιτιολογία «για το Σάββατο»",
        "φωτογραφία σου στο πάρκινγκ με έναν φάκελο και έναν άνθρωπο με μουστάκι",
        "μηνύματα από το κινητό σου γεμάτα emoji με φακέλους και σφυρίχτρες",
        "βίντεο από κάμερα ταβέρνας όπου κερνάς τον διαιτητή αστακομακαρονάδα",
    )
    private val bomb = bombs.random(r)
    private val bombReal = r.nextFloat() < 0.6f
    private var bombNeutral = false

    private val qs: List<Question> = Talk.court(c)
    private val nods = IntArray(3) { -1 }

    init {
        // Ο μόνιμος νομικός σύμβουλος αναλαμβάνει αυτόματα. Δεν χρειάζεται να ψάξεις δικηγόρο.
        if (c.staff.has(StaffRole.LAWYER)) {
            choose(0)
            val st = c.staff.members[StaffRole.LAWYER]!!
            reaction = "Ο νομικός σύμβουλος του συλλόγου, ${st.name} ${st.stars}, έχει ήδη έτοιμο τον φάκελο. Δουλεύει την υπόθεση από την πρώτη μέρα." + (if (reaction.contains("κουμπάρε")) " Δυστυχώς χαιρέτησε τον εισαγγελέα με «έλα ρε κουμπάρε»." else "")
        }
    }

    private fun whisper(truth: Boolean, yes: String, no: String): String {
        if (lq == 0) return ""
        val says = if (r.nextFloat() < reliability) truth else !truth
        return "\n\nΟ δικηγόρος σου ψιθυρίζει: «" + (if (says) yes else no) + "»"
    }
    private var witnessWhisper = ""
    private var bombWhisper = ""
    private var judgeWhisper = ""

    /** Πόσο «καλή» είναι μια απάντηση (12 / 0 / -12 του Talk) για τη γραμμή άμυνας. */
    private fun answerPts(v: Int): Int = when (strategy) {
        0 -> when { v > 0 -> if (contradicted) 3 else 9; v == 0 -> 2; else -> -16 }
        1 -> when { v > 0 -> 5; v == 0 -> -3; else -> 2 }
        else -> when { v > 0 -> 5; v == 0 -> 6; else -> -10 }
    }

    fun stage(): TStage = when (step) {
        0 -> {
            val st = c.staff.members[StaffRole.LAWYER]
            val selfQ = if (c.profession == Profession.LAWYER) "Είσαι δικηγόρος, ξέρεις τι κάνεις." else "Κανείς δεν θα σου ψιθυρίζει τίποτα."
            val o = mutableListOf<TOpt>()
            o += TOpt(if (st != null) "Ο νομικός σύμβουλος του συλλόγου, ${st.name} ${st.stars}" else "Νομικός σύμβουλος συλλόγου (δεν έχεις)",
                if (st != null) "Δωρεάν, είναι ήδη στη μισθοδοσία. ${if (st.trait == 1) "Είναι «κουμπάρος». Ξέρει κόσμο, αλλά λέει και πολλά." else ""}" else "Πρόσλαβε από τα Στελέχη.", st != null)
            o += TOpt("Φθηνός δικηγόρος από τη γειτονιά · 30.000 €", "Κάνει συχνά λάθος στις συμβουλές του.", c.money >= 30_000)
            o += TOpt("Ο μεγαλοδικηγόρος των καναλιών · 150.000 €", "Σπάνια κάνει λάθος. Αλλά είναι διάσημος, και δεν αρέσει σε όλους τους δικαστές.", c.money >= 150_000)
            o += TOpt(if (c.profession == Profession.LAWYER) "Ο εαυτός μου (είμαι δικηγόρος!)" else "Ο εαυτός μου", selfQ)
            if (c.profession == Profession.MP && c.specialAvailable()) o += TOpt("«Ένα τηλέφωνο» πριν τη δίκη", "Βουλευτική ασυλία... της δικογραφίας.")
            TStage("Ποιος θα σε υπερασπιστεί;", "Η αίθουσα είναι γεμάτη. Δημοσιογράφοι, οπαδοί, και η θεία σου με φαγητό σε ταπεράκι.", o)
        }
        1 -> TStage("Έξω από τα δικαστήρια", "Κάμερες, μικρόφωνα, οπαδοί με πανό και μια κυρία που πουλάει κουλούρια. Πώς μπαίνεις;", listOf(
            TOpt("Δηλώσεις στις κάμερες: «Είμαι θύμα σκευωρίας!»", "Οι οπαδοί θα το λατρέψουν."),
            TOpt("Φέρνεις 300 οπαδούς με πανό και καπνογόνα", "Ντόρος. Πολύς ντόρος."),
            TOpt("Μπαίνεις από την πίσω πόρτα με κουκούλα", "Κανείς δεν σε βλέπει. Σχεδόν κανείς."),
            TOpt("Έρχεσαι πιασμένος από τη μάνα σου, με κομποσκοίνι", "Η εικόνα του καλού παιδιού."),
        ))
        2 -> TStage("Η γραμμή της υπεράσπισης", "Ο δικηγόρος σε ρωτάει πριν μπείτε: «Τι λέμε σήμερα;» Ό,τι διαλέξεις, πρέπει να το κρατήσεις μέχρι το τέλος.", listOf(
            TOpt("Αρνούμαι τα πάντα", "Ή όλα ή τίποτα. Αν σε πιάσουν σε αντίφαση, χάθηκες."),
            TOpt("Παραδέχομαι τα μικρά, αρνούμαι τα μεγάλα", "Ούτε αθώωση ούτε βαριά ποινή. Η «ασφαλής» επιλογή."),
            TOpt(if (c.staff.has(StaffRole.FINANCE)) "Τα φορτώνω στον οικονομικό διευθυντή" else "Τα φορτώνω στον λογιστή", if (c.staff.has(StaffRole.FINANCE)) "Θα τον χάσεις. Μάλλον θα σε μισεί για πάντα." else "Ο λογιστής είναι ήδη στη Βραζιλία."),
        ))
        3 -> TStage("Ο μάρτυρας κατηγορίας", "Η εισαγγελία καλεί ${witness.first}. Κάθεται, σε κοιτάζει και λέει ότι «τα είδε όλα»." + witnessWhisper, listOf(
            TOpt("Τον ξεφτιλίζεις: «Πες μας και για τα δικά σου!»", "Αν έχει λερωμένη φωλιά, τελείωσε. Αν όχι, τελείωσες εσύ."),
            TOpt("Ήρεμες ερωτήσεις για ημερομηνίες και ώρες", "Αργό, σίγουρο, βαρετό."),
            TOpt("Του χαμογελάς και του θυμίζεις «τα παλιά»", "Εκφοβισμός με χαμόγελο. Ρίσκο."),
            TOpt("Καμία ερώτηση", "Ο δικηγόρος σηκώνει τους ώμους."),
        ))
        4 -> TStage("Η «βόμβα» της εισαγγελίας", "Ο εισαγγελέας χαμογελάει και καταθέτει νέο στοιχείο: $bomb. Η αίθουσα βουίζει." + bombWhisper, listOf(
            TOpt("«Ένσταση! Αποκτήθηκε παράνομα!»", "Θέμα διαδικασίας. Εξαρτάται από τον δικαστή."),
            TOpt("«Είναι πλαστό! Ζητάμε πραγματογνωμοσύνη!»", "Αν είναι αληθινό, θα φανεί. Και θα φανεί άσχημα."),
            TOpt("«Υπάρχει απολύτως αθώα εξήγηση»", "Μέτρια λύση, μικρό ρίσκο."),
            TOpt("Αφήνεις τον δικηγόρο να μιλήσει", "Όσο καλός είναι ο δικηγόρος, τόσο καλή η απάντηση."),
        ))
        in 5..7 -> {
            val k = step - 5; val q = qs[k]
            TStage("Ερώτηση ${k + 1} από 3", "Ο δικαστής: «${q.text}»", q.answers.mapIndexed { i, a -> TOpt(a.first, nod = i == nods[k]) })
        }
        8 -> TStage("Η τελική αγόρευση", "Ο δικαστής σού δίνει τον λόγο για τελευταία φορά." + judgeWhisper, listOf(
            TOpt("«Κύριε πρόεδρε, εμπιστεύομαι τη δικαιοσύνη.»", "Σοβαρό και σύντομο."),
            TOpt("Νομική αγόρευση 40 λεπτών με άρθρα και παραγράφους", "Για όσους αγαπούν τις υποσημειώσεις."),
            TOpt("Συγκινητικός λόγος για την ακαδημία, την κερκίδα και τη μάνα σου", "Δάκρυα. Πολλά δάκρυα."),
            TOpt("«Είμαι αθώος!» και τρία δευτερόλεπτα σιωπής", "Σύντομο. Πολύ σύντομο."),
        ))
        9 -> TStage("Ο δικαστής αποσύρεται", "Η αίθουσα σωπαίνει. Κάποιος βήχει. Ο δικηγόρος σου τρώει τα νύχια του. Έξω οι οπαδοί τραγουδούν. Η πόρτα ανοίγει...", listOf(TOpt("Σηκώνεσαι όρθιος")))
        else -> TStage("ΑΠΟΦΑΣΗ", verdict, emptyList())
    }

    fun choose(i: Int) {
        when (step) {
            0 -> {
                when (i) {
                    0 -> { val st = c.staff.members[StaffRole.LAWYER]!!; lq = st.quality; lawyerName = st.name; lawyerStar = st.trait == 2
                        if (st.trait == 1 && r.nextFloat() < 0.3f) { points -= 5; reaction = "Ο ${st.name} χαιρέτησε τον εισαγγελέα με «έλα ρε κουμπάρε». Ο δικαστής το σημείωσε." } else reaction = "Ο ${st.name} ανοίγει τον χαρτοφύλακα. Ξέρει τον σύλλογο απ' έξω." }
                    1 -> { lq = 1; lawyerCost = 30_000; lawyerName = "ο δικηγόρος της γειτονιάς"; reaction = "Ο δικηγόρος σου ήρθε με σαγιονάρες. «Ζεστό σήμερα», εξηγεί." }
                    2 -> { lq = 5; lawyerCost = 150_000; lawyerStar = true; lawyerName = "ο μεγαλοδικηγόρος"; reaction = "Ο μεγαλοδικηγόρος μπαίνει και οι φωτογράφοι τρελαίνονται. Σου κλείνει το μάτι." }
                    3 -> { lq = if (c.profession == Profession.LAWYER) 3 else 0; lawyerName = "εσύ"; reaction = if (lq > 0) "Φοράς την τήβεννο που φύλαγες στη ντουλάπα." else "Κάθεσαι μόνος στο έδρανο της υπεράσπισης. Κάποιος στην αίθουσα γελάει." }
                    4 -> { c.specialUsedThisSeason = true; case.evidence -= 35; reaction = "Ένα τηλεφώνημα αργότερα, κάποια στοιχεία «χάθηκαν» από τη δικογραφία."; return }
                }
                points += lq * 3 + (if (i == 0) 6 else 0)
                if (lawyerStar) points += when (judge) { Judge.STRICT -> -5; Judge.FAN -> 3; else -> 0 }
                headline = "Υπεράσπιση: ${lawyerName}. «Θα αποδείξουμε την αθωότητα του προέδρου»"
            }
            1 -> {
                val fanJ = judge == Judge.FAN
                when (i) {
                    0 -> { c.fans = (c.fans + 3).coerceAtMost(100); points += if (judge == Judge.STRICT) -6 else if (fanJ && judgeOurs) 3 else -2
                        headline = "ΠΡΟΕΔΡΟΣ: «ΕΙΜΑΙ ΘΥΜΑ ΣΚΕΥΩΡΙΑΣ!» · Τα κανάλια παίζουν τη δήλωση σε επανάληψη"; reaction = "Η δήλωσή σου έγινε meme πριν φτάσεις στο ασανσέρ." }
                    1 -> { c.fans = (c.fans + 5).coerceAtMost(100); c.heat += 5; points += when (judge) { Judge.STRICT -> -10; Judge.FORMAL -> -4; Judge.HASTY -> -2; Judge.FAN -> if (judgeOurs) 6 else -10 }
                        headline = "ΚΑΠΝΟΓΟΝΑ ΕΞΩ ΑΠΟ ΤΑ ΔΙΚΑΣΤΗΡΙΑ · Η αστυνομία ψάχνει ποιος έφερε τα ντέφια"; reaction = "Ο δικαστής κλείνει το παράθυρο. Μυρίζει καπνογόνο μέχρι μέσα." }
                    2 -> { points += if (judge == Judge.STRICT) 3 else 0; c.media = (c.media - 3).coerceAtLeast(0)
                        headline = "ΜΕ ΚΟΥΚΟΥΛΑ Ο ΠΡΟΕΔΡΟΣ · «Τι κρύβει;» ρωτούν τα πάνελ"; reaction = "Μπήκες αθόρυβα. Μόνο η καθαρίστρια σε αναγνώρισε και σου ζήτησε εισιτήρια." }
                    else -> { points += if (fanJ) 4 else 1
                        headline = "Η ΜΑΝΑ ΤΟΥ ΠΡΟΕΔΡΟΥ ΣΤΑ ΔΙΚΑΣΤΗΡΙΑ: «Το παιδί μου είναι μάλαμα»"; reaction = "Η μάνα σου μοίρασε κουλουράκια στους δημοσιογράφους. Ακόμα και ο εισαγγελέας πήρε ένα." }
                }
            }
            2 -> {
                strategy = i
                if (i == 2) {
                    val fin = c.staff.members[StaffRole.FINANCE]
                    if (fin != null) { points += 8; c.staff.members.remove(StaffRole.FINANCE); c.heat += 4
                        headline = "ΤΑ «ΦΟΡΤΩΣΕ» ΣΤΟΝ ΟΙΚΟΝΟΜΙΚΟ ΔΙΕΥΘΥΝΤΗ · Ο ${fin.name} παραιτήθηκε με δάκρυα"; reaction = "Ο ${fin.name} σε κοιτάζει από τα έδρανα του κοινού σαν να τον πρόδωσες. Γιατί τον πρόδωσες." }
                    else { points += 3; headline = "«ΦΤΑΙΕΙ Ο ΛΟΓΙΣΤΗΣ» · Ο λογιστής, από τη Βραζιλία, δεν σχολίασε"; reaction = "Ο εισαγγελέας ρωτάει πώς λέγεται ο λογιστής. Δεν θυμάσαι." }
                } else {
                    headline = if (i == 0) "Η ΥΠΕΡΑΣΠΙΣΗ ΑΡΝΕΙΤΑΙ ΤΑ ΠΑΝΤΑ" else "ΜΕΡΙΚΗ ΠΑΡΑΔΟΧΗ ΑΠΟ ΤΟΝ ΠΡΟΕΔΡΟ · «Έκανα λάθη, όχι εγκλήματα»"
                    reaction = if (i == 0) "Ο δικηγόρος σου αναστενάζει: «Εντάξει. Όλα ή τίποτα.»" else "Ο δικηγόρος γνέφει ικανοποιημένος. Δεν θα κερδίσετε, αλλά δεν θα χάσετε κιόλας πολλά."
                }
                witnessWhisper = whisper(witnessFlaw, "Τον ξέρω αυτόν. Έχει λερωμένη φωλιά: ${witness.second.lowercase().trimEnd('.')}.", "Καθαρός φαίνεται. Μην τον πειράξεις.")
            }
            3 -> {
                when (i) {
                    0 -> if (witnessFlaw) { points += 12; reaction = "${witness.second} Ο μάρτυρας κοκκίνισε. Η αίθουσα γελάει. Η μαρτυρία του κατέρρευσε."; headline = "ΚΑΤΕΡΡΕΥΣΕ Ο ΜΑΡΤΥΡΑΣ ΚΑΤΗΓΟΡΙΑΣ" }
                        else { points -= 10 + if (judge == Judge.STRICT) 4 else 0; reaction = "Ο μάρτυρας είναι καθαρός σαν το κρύσταλλο. Η επίθεσή σου έπεσε στο κενό και ο δικαστής σε κοιτάζει σαν να έφαγες το τελευταίο κουλουράκι."; headline = "ΑΠΟΤΥΧΗΜΕΝΗ ΕΠΙΘΕΣΗ ΣΤΟΝ ΜΑΡΤΥΡΑ" }
                    1 -> { points += 4 + lq + if (judge == Judge.FORMAL) 3 else if (judge == Judge.HASTY) -3 else 0; reaction = "Ο μάρτυρας μπερδεύει μια Τρίτη με μια Πέμπτη. Μικρή νίκη." }
                    2 -> if (r.nextFloat() < 0.3f) { points += 8; reaction = "Ο μάρτυρας ξαφνικά «δεν θυμάται τίποτα». Κανείς δεν αναρωτιέται γιατί. Όλοι ξέρουν γιατί." }
                        else { points -= 8 + if (judge == Judge.STRICT) 6 else 0; c.heat += 5; reaction = "«Κύριε πρόεδρε, με απειλεί!» φωνάζει ο μάρτυρας. Ο δικαστής σού κάνει αυστηρή σύσταση."; headline = "ΕΚΦΟΒΙΣΜΟΣ ΜΑΡΤΥΡΑ ΜΕΣΑ ΣΤΗΝ ΑΙΘΟΥΣΑ;" }
                    else -> reaction = "Ο μάρτυρας τελειώνει την κατάθεσή του ανενόχλητος. Κάνει και μια μικρή υπόκλιση."
                }
                bombWhisper = whisper(!bombReal, "Αυτό είναι πλαστό, το βλέπω από εδώ. Ζήτα πραγματογνωμοσύνη.", "Αληθινό είναι, δυστυχώς. Μην το παίξεις «πλαστό».")
            }
            4 -> {
                when (i) {
                    0 -> if (judge == Judge.FORMAL || r.nextFloat() < 0.2f) { points += 12; bombNeutral = true; reaction = "«Δεκτή η ένσταση.» Το στοιχείο αποσύρεται. Ο εισαγγελέας σπάει το μολύβι του." }
                        else { points += if (bombReal) -3 else 2; reaction = "«Απορρίπτεται.» Ο δικαστής δεν σηκώνει καν το βλέμμα." }
                    1 -> if (!bombReal) { points += 14; bombNeutral = true; reaction = "Ο πραγματογνώμονας: «Πλαστό. Και κακοφτιαγμένο.» Η αίθουσα ξεσπά σε χειροκροτήματα."; headline = "ΠΛΑΣΤΟ ΤΟ ΣΤΟΙΧΕΙΟ ΤΗΣ ΕΙΣΑΓΓΕΛΙΑΣ!" }
                        else { points -= 14; contradicted = true; reaction = "Ο πραγματογνώμονας: «Γνήσιο. Εκατό τοις εκατό.» Τώρα ό,τι αρνηθείς, δεν θα το πιστέψει κανείς."; headline = "ΓΝΗΣΙΟ ΤΟ ΣΤΟΙΧΕΙΟ · Βαριά ατμόσφαιρα για την υπεράσπιση" }
                    2 -> { points += if (bombReal) 5 else 2; if (bombReal && strategy == 0) contradicted = true; reaction = "Η εξήγησή σου είναι... δημιουργική. Ο δικαστής γράφει κάτι στο σημειωματάριο." }
                    else -> { points += lq * 2 - 3; if (bombReal && lq < 3 && strategy == 0) contradicted = true
                        reaction = if (lq >= 4) "Ο δικηγόρος σου μιλάει δέκα λεπτά και στο τέλος κανείς δεν θυμάται ποιο ήταν το στοιχείο." else if (lq > 0) "Ο δικηγόρος σου ψάχνει τα χαρτιά του. Βρίσκει μια απόδειξη από σουβλατζίδικο." else "Δεν έχεις δικηγόρο. Κοιτάζεις τη θέση του. Είναι άδεια." }
                }
                if (bombReal && !bombNeutral && strategy == 0) contradicted = true
                setNod(0)
            }
            in 5..7 -> {
                val k = step - 5; val v = qs[k].answers[i].second
                val p = answerPts(v) + r.nextInt(-3, 4)
                points += p
                reaction = when {
                    p >= 8 -> "Ο δικαστής γνέφει ελαφρά. Ο εισαγγελέας ξύνει το κεφάλι του."
                    p >= 3 -> "Ο δικαστής σημειώνει κάτι. Δεν φαίνεται τι."
                    p >= -2 -> "Ο δικαστής σηκώνει το ένα φρύδι."
                    else -> "Ο εισαγγελέας χαμογελάει πλατιά. Ο δικηγόρος σου κρύβει το πρόσωπο στα χέρια."
                }
                if (contradicted && v > 0 && strategy == 0) reaction += " Μετά από όσα ακούστηκαν, δεν πολυπείθει."
                if (k < 2) setNod(k + 1)
                if (step == 7) judgeWhisper = if (lq >= 3) "\n\nΟ δικηγόρος σου ψιθυρίζει: «Ο δικαστής είναι ${judge.truth}" + (if (judge == Judge.FAN) if (judgeOurs) ", και μάλιστα δικός μας!»" else ", αλλά των αντιπάλων. Προσοχή!»" else ".»") else ""
            }
            8 -> {
                val fanUs = judge == Judge.FAN && judgeOurs
                points += when (i) {
                    0 -> when (judge) { Judge.STRICT -> 8; Judge.FORMAL -> 5; Judge.HASTY -> 4; Judge.FAN -> 2 }
                    1 -> when (judge) { Judge.FORMAL -> 12; Judge.STRICT -> 4; Judge.HASTY -> -12; Judge.FAN -> -2 }
                    2 -> when (judge) { Judge.FAN -> if (fanUs) 12 else -8; Judge.STRICT -> -6; else -> -2 }
                    else -> when (judge) { Judge.HASTY -> 12; Judge.STRICT -> 2; Judge.FORMAL -> -4; Judge.FAN -> 3 }
                }
                reaction = when (i) {
                    1 -> if (judge == Judge.HASTY) "Στο 12ο λεπτό ο δικαστής ακυρώνει το τραπέζι για ψάρι. Σε μισεί." else "Παραθέτεις το άρθρο 47 παράγραφος 3 εδάφιο β. Κάποιος στο κοινό αποκοιμήθηκε."
                    2 -> "Κλαις. Κλαίει η μάνα σου. Κλαίει ο φροντιστής. Ο εισαγγελέας κοιτάζει το ταβάνι."
                    3 -> "«Είμαι αθώος!» Τρία δευτερόλεπτα σιωπής. Τέσσερα. Κάθεσαι."
                    else -> "Μιλάς ήρεμα και κοιτάζεις τον δικαστή στα μάτια."
                }
                headline = "ΑΝΑΜΕΝΕΤΑΙ Η ΑΠΟΦΑΣΗ · Ζωντανή σύνδεση από τα δικαστήρια σε όλα τα κανάλια"
            }
            9 -> {
                val (v, o) = c.resolveTrial(lawyerCost, points, strategy == 1)
                verdict = v; over = o
                headline = if (v.startsWith("ΑΘΩΟΣ")) "ΑΘΩΟΣ Ο ΠΡΟΕΔΡΟΣ! · Πανηγύρια έξω από τα δικαστήρια" else if (o != null) "ΧΕΙΡΟΠΕΔΕΣ ΣΤΟΝ ΠΡΟΕΔΡΟ" else "ΕΝΟΧΟΣ Ο ΠΡΟΕΔΡΟΣ · Οι οπαδοί μιλούν για «σκευωρία»"
                reaction = ""
            }
        }
        step++
    }

    private fun setNod(k: Int) {
        if (lq == 0) { nods[k] = -1; return }
        val ans = qs[k].answers
        val best = ans.indices.maxByOrNull { answerPts(ans[it].second) } ?: 0
        nods[k] = if (r.nextFloat() < reliability) best else ans.indices.filter { it != best }.random(r)
    }

    /** Για τεστ: παίζει τη δίκη με τυχαίες ή «έξυπνες» επιλογές. */
    fun autoPlay(smart: Boolean) {
        while (!done) {
            val st = stage()
            val en = st.opts.indices.filter { st.opts[it].enabled && !(step == 0 && it == 4) }
            val pick = if (!smart) en.random(r) else when (step) {
                0 -> if (0 in en) 0 else if (2 in en) 2 else if (1 in en) 1 else 3
                2 -> 0
                in 5..7 -> st.opts.indexOfFirst { it.nod }.takeIf { it >= 0 } ?: 0
                else -> en.first()
            }
            choose(pick)
        }
    }
}
