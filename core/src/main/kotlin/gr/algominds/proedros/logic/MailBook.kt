package gr.algominds.proedros.logic

import gr.algominds.proedros.logic.Career.Companion.eur
import gr.algominds.proedros.logic.Career.Companion.roundK
import kotlin.math.max
import kotlin.math.min

class MOpt(val label: String, val tip: String = "", val enabled: Boolean = true, val hours: Int = 0, val run: () -> String)

class MailView(
    val from: String, val role: String, val face: Int, val subject: String, val body: String,
    val opts: List<MOpt>, val def: Int, val best: Int, val deleg: StaffRole? = null, val tag: String = "",
)

/** Τα email του προέδρου: ποιος γράφει, τι θέλει, τι γίνεται με κάθε απάντηση. */
object MailBook {
    private fun Career.fansAdd(n: Int) { fans = (fans + n).coerceIn(0, 100) }
    private fun Career.moraleAdd(n: Int) { morale = (morale + n).coerceIn(0, 100) }
    private fun Career.coachAdd(n: Int) { coachMood = (coachMood + n).coerceIn(0, 100) }
    private fun Career.mediaAdd(n: Int) { media = (media + n).coerceIn(0, 100) }
    private fun Career.payClub(label: String, v: Int): Boolean { if (money < v) return false; book(label, -v); return true }

    private val sponsorNames = listOf("Σουβλάκια «Ο Μήτσος»", "Τρακτέρ Λαμπρόπουλος", "Γκαζόζα του Κάμπου", "Ουζερί «Ο Πάνθηρας»", "Λιπάσματα «Χρυσό Στάχυ»", "Φροντιστήριο «Ο Αριστούχος»", "Ζαχαροπλαστείο «Η Γλυκιά Ήττα»", "Ψητοπωλείο «Το Πέναλτι»", "Συνεργείο «Ο Βολάν»", "Κρεοπωλείο «Ο Χασάπης της Λαμίας»")
    private val shadyNames = listOf("«Global Investments Ltd» (Νήσοι Κέιμαν)", "«Ενέργεια Ανατολής ΑΕ»", "«Ψαροκόστενα Holdings» (έδρα: ένα περίπτερο)")

    /** Τυχαίο νέο email ανάλογα με την κατάσταση του συλλόγου. */
    fun generate(c: Career, d: Daily): Mail? {
        val r = c.rnd
        val openKinds = d.open().map { it.kind }.toSet()
        val w = mutableListOf<Pair<String, Float>>()
        fun add(k: String, wt: Float) {
            val last = d.flags["last_$k"]
            val cool = if (k == "finance_alarm" || k == "family_crisis") 6 else if (k.startsWith("opp_")) 40 else 10
            if (k !in openKinds && wt > 0f && (last == null || d.today - last >= cool)) w += k to wt
        }
        val lost = d.lastUs in 0 until d.lastThem
        val won = d.lastUs > d.lastThem && d.lastThem >= 0
        add("coach_complain", if (c.coachMood < 50) 2f else 0.6f)
        add("player_wage", 1.2f)
        add("player_night", if (c.profession == Profession.NIGHTCLUB) 1.6f else 1f)
        add("poach_player", if (c.squad.size > 17) 0.9f else 0f)
        add("fans_tifo", 0.9f)
        add("fans_threat", if (c.fans < 35 || lost) 2f else 0.2f)
        add("rival_pres", 1f)
        add("ref_assoc", if (c.heat >= 25) 1f else 0.2f)
        add("fed_papers", 0.7f)
        add("tax_audit", if (c.heat >= 30) 1f else 0.4f)
        add("stadium_issue", 0.9f)
        add("academy_parent", if (c.x.academy.isNotEmpty()) 0.8f else 0f)
        add("sponsor_offer", (if (won) 1.6f else 0.8f) + d.followers / 200_000f)
        add("tv_show", 0.9f)
        add("influencer", 0.6f + d.followers / 300_000f)
        add("journalist_scoop", if (c.heat >= 45) 1f else 0.2f)
        add("blackmail", if (c.heat >= 55) 0.8f else 0f)
        add("injury_clinic", if (c.squad.any { it.injured > 0 }) 1.4f else 0f)
        add("coach_poach", if (c.coach >= 65 && won) 0.6f else 0.1f)
        add("biz_trouble", if (d.bizHealth < 45) 1.6f else 0.6f)
        add("biz_invest", if (d.wallet > 100_000) 0.8f else 0.2f)
        add("wife", if (d.family < 50) 1.4f else 0.5f)
        add("kid", 0.6f)
        add("mother", 0.5f)
        add("crypto_pitch", if (!d.coin && d.flag("coin_no") == 0) 0.7f else 0f)
        add("mayor", 0.6f)
        add("priest", 0.4f)
        add("fan_lawsuit", if (c.heat >= 20) 0.4f else 0.15f)
        add("spam", 0.6f)
        add("staff_raise", if (c.staff.members.isNotEmpty()) 0.4f else 0f)
        add("legend", 0.35f)
        add("naming_rights", if (d.naming.isEmpty() && d.followers > 40_000) 0.3f else 0f)
        add("finance_alarm", if (c.money < 250_000) 2.5f else 0f)
        // Ευκαιρίες: λεφτά για τον σύλλογο ή για την τσέπη του προέδρου
        add("opp_friendly", 1.1f)
        add("opp_concert", 0.8f)
        add("opp_documentary", 0.6f + d.followers / 300_000f)
        add("opp_grant", 0.7f)
        add("opp_youth_sale", if (c.x.academy.isNotEmpty()) 0.4f else 0f)
        add("opp_loan_out", if (c.squad.size > 18) 0.8f else 0f)
        add("opp_land", 0.8f)
        add("opp_ad", 0.9f + c.media / 100f)
        add("opp_book", 0.5f)
        add("opp_tip", 0.8f)
        add("opp_auction", 0.6f)
        add("opp_bonus_sponsor", if (won) 0.8f else 0.2f)
        add("family_crisis", if (d.family < 25) 3f else 0f)
        if (w.isEmpty()) return null
        val tot = w.sumOf { it.second.toDouble() }.toFloat()
        var x = r.nextFloat() * tot
        val kind = w.firstOrNull { x -= it.second; x <= 0f }?.first ?: w.last().first
        d.flags["last_$kind"] = d.today
        val args = argsFor(c, kind) ?: return null
        val dl = when (kind) { "spam", "mother", "priest", "legend" -> 2; "tv_show", "kid" -> 1; "finance_alarm", "fed_papers", "family_crisis" -> 4; else -> 2 + r.nextInt(3) }
        return d.add(kind, args, dl)
    }

    fun argsFor(c: Career, k: String): List<String>? {
        val r = c.rnd
        fun pl(f: (Player) -> Boolean = { true }) = c.squad.filter(f).randomOrNull(r)?.name
        return when (k) {
            "player_wage" -> listOf(pl { it.rating >= 55 } ?: return null)
            "player_night" -> listOf(pl() ?: return null)
            "poach_player" -> { val p = c.squad.sortedByDescending { it.rating }.take(5).random(r); listOf(p.name, (p.value * (1.1f + r.nextFloat() * 0.5f)).toInt().toString(), listOf("Τουρκία", "Σαουδική Αραβία", "Κύπρο", "Ρουμανία", "Κατάρ").random(r)) }
            "injury_clinic" -> listOf(c.squad.filter { it.injured > 0 }.randomOrNull(r)?.name ?: return null)
            "rival_pres" -> listOf(((1 until Teams.N).random(r)).toString())
            "sponsor_offer" -> if (r.nextFloat() < 0.25f) listOf(shadyNames.random(r), roundK(18_000f + r.nextInt(15_000)).toString(), "1") else listOf(sponsorNames.random(r), roundK(4_000f + r.nextInt(9_000) + c.daily.followers / 20f).toString(), "0")
            "biz_invest" -> listOf(listOf("φωτοβολταϊκά στο χωράφι του θείου", "beach bar στη Χαλκιδική", "σουβλατζίδικο στο Λονδίνο", "εφαρμογή για «ραντεβού με τρακτέρ»", "ξενοδοχείο σε νησί που «σύντομα θα γίνει της μόδας»").random(r), roundK(50_000f + r.nextInt(100_000)).toString())
            "staff_raise" -> listOf(c.staff.members.values.random(r).role.name)
            "academy_parent" -> listOf(c.x.academy.random(r).p.name)
            "opp_youth_sale" -> { val k = c.x.academy.maxByOrNull { it.potential } ?: return null; listOf(k.p.name, roundK(50_000f + k.potential * 1_200f + r.nextInt(40_000)).toString(), listOf("Ένωση Λισαβόνας", "Ακαδημία Άμστερνταμ", "Ακτή Μπράιτον", "Αλπική Σάλτσμπουργκ", "Ατλαντική Πόρτο").random(r)) }
            "opp_loan_out" -> { val p = c.squad.sortedBy { it.rating }.drop(3).take(6).randomOrNull(r) ?: return null; listOf(p.name, roundK(25_000f + p.rating * 600f).toString()) }
            "opp_friendly" -> listOf(listOf("Ντουμπάι", "Κατάρ", "Κύπρο", "Μάλτα", "Σαουδική Αραβία").random(r), roundK(50_000f + r.nextInt(60_000)).toString())
            "opp_land" -> listOf(roundK(80_000f + r.nextInt(120_000)).toString())
            "opp_tip" -> listOf(listOf("«Ελαιόλαδα Κάμπου ΑΕ»", "«Ψαροκόστενα Solar»", "«Τσίπουρο Export»", "«Τρακτέρ Λαμπρόπουλος»").random(r))
            else -> emptyList()
        }
    }

    fun view(c: Career, m: Mail): MailView {
        val d = c.daily
        val r = c.rnd
        val a = m.a
        fun p(name: String) = c.squad.firstOrNull { it.name == name }
        return when (m.kind) {
            "welcome_season" -> MailView("Γραμματεία ΠΑΕ", "Γραμματεία", Faces.FRIEND, "Καλή σεζόν, πρόεδρε!",
                "Ξεκινάει η σεζόν ${a.getOrElse(0) { "" }}. Από εδώ θα σου έρχονται όλα: παίκτες, προπονητής, οπαδοί, χορηγοί, εφορία, η μάνα σου.\n\nΚάθε μέρα έχεις ${Daily.HOURS} ώρες για δουλειές. Τα email έχουν προθεσμία. Αν δεν απαντήσεις, κάποιος άλλος θα αποφασίσει για σένα, και συνήθως όχι υπέρ σου. Αν έχεις στελέχη, αναλαμβάνουν εκείνα όσα αφήσεις.\n\nΤο μισό εισόδημα της επιχείρησής σου πηγαίνει πλέον στην προσωπική σου περιουσία. Από εκεί αποφασίζεις αν και πόσα θα βάλεις στον σύλλογο.",
                listOf(MOpt("Πάμε!") { "Καλή αρχή." }), 0, 0)

            "kit_designer" -> MailView("Σταμάτης Ραφτόπουλος", "Σχεδιαστής φανέλας", Faces.agent("kit"), "Η νέα φανέλα: διάλεξε σχέδιο",
                "Πρόεδρε, πρέπει να στείλουμε στο εργοστάσιο. Έχω τρία σχέδια. Η φανέλα πουλάει όλη τη σεζόν, οπότε διάλεξε σωστά.",
                listOf(
                    MOpt("Κλασική κυανέρυθρη", "Σίγουρη επιλογή.") { d.kitStyle = 0; d.kitHit = 1f; d.kitChosenSeason = c.season; "Κλασική. Οι παλιοί οπαδοί συγκινήθηκαν." },
                    MOpt("Τολμηρή, με τρακτέρ στο στήθος", "Ή θα γίνει ανάρπαστη ή θα γίνει ανέκδοτο.") { d.kitStyle = 1; d.kitHit = if (r.nextFloat() < 0.5f) 1.6f else 0.7f; d.kitChosenSeason = c.season; if (d.kitHit > 1f) { d.followers += 4000; "Η φανέλα με το τρακτέρ έγινε viral. Παραγγελίες από Ιαπωνία!" } else "Η φανέλα με το τρακτέρ έγινε meme. Όχι με την καλή έννοια." },
                    MOpt("Ρετρό του '97", "Νοσταλγία πουλάει.") { d.kitStyle = 2; d.kitHit = 1.15f; d.kitChosenSeason = c.season; "Ρετρό. Οι πατεράδες αγοράζουν δύο, μία για τον γιο και μία για τον εαυτό τους." },
                ), 0, 2)

            "coach_complain" -> MailView(c.coachName, "Προπονητής", Faces.coach(c.coachName), "Πρόεδρε, πρέπει να μιλήσουμε",
                listOf("Με αυτό το ρόστερ δεν βγαίνει η χρονιά. Χρειάζομαι έναν παίκτη ακόμα, αλλιώς δεν υπόσχομαι τίποτα.", "Οι παίκτες λένε ότι αργούν τα πριμ. Εγώ τους λέω «υπομονή», αλλά δεν με ακούνε πια.", "Κάποιος από το γραφείο σας δίνει πληροφορίες στον Τύπο για την ενδεκάδα. Ή το λύνετε εσείς ή το λύνω εγώ.").random(kotlin.random.Random(m.id)),
                listOf(
                    MOpt("Υπόσχεσαι μεταγραφή μέσα σε δύο εβδομάδες", "Αν δεν την κάνεις, θα το θυμάται.") { c.coachAdd(12); d.flags["promise"] = d.signings + 1; d.later(14, "coach_promise"); "Ο ${c.coachName} σφίγγει το χέρι σου. «Θα σας κρατήσω τον λόγο.»" },
                    MOpt("Πριμ στους παίκτες · 20.000 €", enabled = c.money >= 20_000) { c.payClub("Πριμ (αίτημα προπονητή)", 20_000); c.coachAdd(6); c.moraleAdd(5); "Τα πριμ μπήκαν. Χαμόγελα στα αποδυτήρια." },
                    MOpt("«Κάνε τη δουλειά σου και άσε εμένα»") { c.coachAdd(-10); "Ο ${c.coachName} έκλεισε την πόρτα λίγο πιο δυνατά απ' ό,τι χρειαζόταν." },
                ), 2, 1)

            "coach_promise" -> {
                val kept = d.signings >= d.flag("promise")
                MailView(c.coachName, "Προπονητής", Faces.coach(c.coachName), if (kept) "Ευχαριστώ για τη μεταγραφή" else "Η υπόσχεσή σας, πρόεδρε;",
                    if (kept) "Κρατήσατε τον λόγο σας. Το εκτιμώ. Η ομάδα το ξέρει." else "Πέρασαν δύο εβδομάδες. Μεταγραφή δεν είδα. Είδα όμως εσάς στην τηλεόραση να λέτε ότι «ο προπονητής έχει ό,τι ζήτησε».",
                    if (kept) listOf(MOpt("«Ό,τι πω, το κάνω»") { d.flags.remove("promise"); c.coachAdd(8); "Ο προπονητής σε εμπιστεύεται περισσότερο." })
                    else listOf(
                        MOpt("Ζητάς συγγνώμη και δίνεις μπόνους 15.000 €", enabled = c.money >= 15_000) { d.flags.remove("promise"); c.payClub("Μπόνους προπονητή", 15_000); c.coachAdd(2); "Πήρε το μπόνους. Τη συγγνώμη όχι." },
                        MOpt("«Η αγορά είναι δύσκολη»") { d.flags.remove("promise"); c.coachAdd(-14); c.moraleAdd(-3); "Ο προπονητής είπε στα αποδυτήρια «μην περιμένετε τίποτα από πάνω». Τα παιδιά το άκουσαν." },
                    ), if (kept) 0 else 1, 0)
            }

            "player_wage" -> { val pn = a[0]; val pp = p(pn)
                MailView("Ατζέντης του $pn", "Ατζέντης", Faces.agent(pn), "Νέο συμβόλαιο για τον $pn",
                    "Ο πελάτης μου νιώθει υποτιμημένος. Τον θέλουν «δύο ομάδες της Ευρώπης» (δεν λέω ποιες). Ζητάμε αύξηση 25%. Αλλιώς θα μιλήσουμε στον Τύπο.",
                    listOf(
                        MOpt("Δέχεσαι την αύξηση") { pp?.let { it.wageMul *= 1.25f }; c.moraleAdd(2); "Υπογράφηκε. Ο $pn ανέβασε story με το συμβόλαιο. Οι συμπαίκτες του το είδαν." },
                        MOpt("Αντιπρόταση: +10%") { if (r.nextFloat() < 0.55f) { pp?.let { it.wageMul *= 1.1f }; "Ο ατζέντης δέχτηκε, «μόνο επειδή αγαπάει τον σύλλογο»." } else { c.moraleAdd(-3); "Ο ατζέντης έκλεισε το τηλέφωνο. Ο $pn είναι μουτρωμένος στην προπόνηση." } },
                        MOpt("«Ας πάει στις δύο ομάδες της Ευρώπης»") { c.moraleAdd(-4); c.mediaAdd(-2); "Το βράδυ ο $pn έδωσε συνέντευξη: «Δεν με σέβονται.» Τα πάνελ το λάτρεψαν." },
                    ), 2, 1, StaffRole.DIRECTOR) }

            "player_night" -> { val pn = a[0]
                val mine = c.profession == Profession.NIGHTCLUB
                MailView("Δημοσιογράφος νυχτερινής ζωής", "Κουτσομπολίστικο site", Faces.journalist("night"), "Φωτογραφίες: ο $pn στις 4 τα ξημερώματα",
                    "Έχουμε φωτογραφίες του $pn να χορεύει πάνω σε τραπέζι" + (if (mine) " στο δικό σου μαγαζί, πρόεδρε" else " σε κέντρο της Λάρισας") + ", δύο μέρες πριν τον αγώνα. Δημοσιεύουμε αύριο. Εκτός αν...",
                    listOf(
                        MOpt("Πληρώνεις να μη βγουν · 15.000 €", "Από την τσέπη σου.", enabled = d.wallet >= 15_000) { d.wallet -= 15_000; "Οι φωτογραφίες «χάθηκαν». Ο $pn σου χρωστάει μία." },
                        MOpt("Πρόστιμο στον παίκτη και δημόσια δήλωση") { c.moraleAdd(-2); c.fansAdd(2); "Πρόστιμο 5.000 € στον $pn. Οι οπαδοί σε χειροκρότησαν. Ο $pn όχι." },
                        MOpt("Δεν σε νοιάζει") { c.fansAdd(-3); c.moraleAdd(1); if (mine) c.heat += 2; "Οι φωτογραφίες βγήκαν. «Ο πρόεδρος ανέχεται τα πάρτι», γράφουν." + if (mine) " Και το μαγαζί σου έγινε θέμα." else "" },
                    ), 2, 1) }

            "poach_player" -> { val pn = a[0]; val offer = a[1].toInt(); val land = a[2]; val pp = p(pn)
                MailView("Σύλλογος από $land", "Πρόταση μεταγραφής", Faces.agent(land), "Πρόταση ${eur(offer)} για τον $pn",
                    "Αξιότιμε πρόεδρε, προσφέρουμε ${eur(offer)} για τον $pn. Η πρόταση ισχύει μέχρι " + d.dateShort(m.deadline) + ". Ο παίκτης έχει ήδη ενημερωθεί και «το σκέφτεται θετικά».",
                    listOf(
                        MOpt("Δέχεσαι (${eur(offer)})", enabled = pp != null && c.squad.size > 16) { if (pp != null) { c.book("Πώληση ${pp.name}", offer); c.squad.remove(pp); c.fansAdd(-4) }; "Ο $pn έφυγε για $land. Στο αεροδρόμιο φορούσε ήδη τη νέα φανέλα." },
                        MOpt("Ζητάς 30% παραπάνω") { if (pp != null && c.squad.size > 16 && r.nextFloat() < 0.45f) { val v = (offer * 1.3f).toInt(); c.book("Πώληση ${pp.name}", v); c.squad.remove(pp); c.fansAdd(-4); "Δέχτηκαν! ${eur(v)} για τον $pn. Ο αθλητικός σου διευθυντής θα ήταν περήφανος." } else { c.moraleAdd(-2); "Αποσύρθηκαν. Ο $pn είναι στενοχωρημένος που «του κόψατε το όνειρο»." } },
                        MOpt("«Δεν πωλείται»") { c.moraleAdd(-3); c.fansAdd(3); "Οι οπαδοί σε αποθεώνουν. Ο $pn ζήτησε ραντεβού «να μιλήσουμε»." },
                    ), 2, 1, StaffRole.DIRECTOR) }

            "fans_tifo" -> MailView("Οι αρχηγοί της «Θύρας Τρακτέρ»", "Οργανωμένοι", Faces.FRIEND, "Χορογραφία για τον επόμενο αγώνα",
                "Πρόεδρε, ετοιμάζουμε την καλύτερη χορογραφία στην ιστορία του κάμπου. Θέλουμε 15.000 € για πανιά, χαρτόνια και «υλικά». Μη ρωτάς για τα υλικά.",
                listOf(
                    MOpt("Δίνεις 15.000 €", enabled = c.money >= 15_000) { c.payClub("Χορογραφία κερκίδας", 15_000); c.fansAdd(7); if (r.nextFloat() < 0.3f) c.heat += 3; "Η χορογραφία θα μείνει στην ιστορία. Τα «υλικά» μάλλον και στο πρόστιμο." },
                    MOpt("Συμβιβασμός: 6.000 €", enabled = c.money >= 6_000) { c.payClub("Χορογραφία κερκίδας", 6_000); c.fansAdd(2); "Μισή χορογραφία. Μισά χαμόγελα." },
                    MOpt("Αρνείσαι") { c.fansAdd(-5); "Στον επόμενο αγώνα κρέμασαν πανό: «ΤΣΙΓΚΟΥΝΗ ΠΡΟΕΔΡΕ». Τουλάχιστον ήταν καλογραμμένο." },
                ), 2, 0)

            "fans_threat" -> MailView("Ανώνυμο", "«Οπαδοί που αγαπάνε τον σύλλογο»", Faces.FRIEND, "ΕΡΧΟΜΑΣΤΕ ΣΤΟ ΓΡΑΦΕΙΟ",
                "Η ομάδα δεν πάει πουθενά. Αύριο το πρωί θα είμαστε έξω από το γραφείο σου με τρακτέρ. Πολλά τρακτέρ.",
                listOf(
                    MOpt("Τους δέχεσαι στο γραφείο", "Θέλει μία ώρα και κάμποσο κουράγιο.", enabled = d.hours >= 1, hours = 1) { c.fansAdd(9); c.heat += 2; "Τους κέρασες καφέ, τους υποσχέθηκες «μεγάλα ονόματα». Έφυγαν ήσυχοι. Ένας πήρε και τη συρραπτική σου." },
                    MOpt("Τους στέλνεις 20.000 € «για τη θύρα»", enabled = c.money >= 20_000) { c.payClub("«Για τη θύρα»", 20_000); c.fansAdd(5); c.heat += 4; "Τα τρακτέρ γύρισαν πίσω. Η θερμοκρασία όχι." },
                    MOpt("Καλείς την αστυνομία") { c.fansAdd(-8); "Η αστυνομία ήρθε. Τα τρακτέρ έφυγαν. Η κερκίδα θα το θυμάται για καιρό." },
                ), 2, 0)

            "rival_pres" -> { val t = a[0].toInt(); val tn = Teams.defs[t].short
                MailView("Πρόεδρος ${Teams.defs[t].name}", "Αντίπαλος πρόεδρος", Faces.president(t), "Η δήλωσή σου στην τηλεόραση",
                    "Άκουσα τι είπες για τη «φτωχομάνα» ομάδα μου. Ή ανακαλείς δημόσια, ή θα δεις τι μπορώ να κάνω στην ψηφοφορία της ομοσπονδίας.",
                    listOf(
                        MOpt("Δημόσια ανάκληση") { c.rel(t, 10); c.fansAdd(-2); "Ζήτησες συγγνώμη στο ραδιόφωνο. Ο πρόεδρος της $tn σε πήρε τηλέφωνο: «Είσαι κύριος.»" },
                        MOpt("Του απαντάς πιο σκληρά") { c.rel(t, -12); c.fansAdd(4); c.mediaAdd(3); "Τον είπες «πρόεδρο του καφενείου». Τα πάνελ πανηγύρισαν. Η ${tn} θα σε θυμάται." },
                        MOpt("Μήνυση μέσω του νομικού συμβούλου", enabled = c.staff.has(StaffRole.LAWYER)) { c.rel(t, -8); if (r.nextFloat() < 0.3f + c.staff.q(StaffRole.LAWYER) * 0.1f) { c.book("Αποζημίωση από ${tn}", 30_000); "Κέρδισες! 30.000 € αποζημίωση." } else "Η μήνυση κόλλησε στα γραφεία. Θα εκδικαστεί το 2031." },
                        MOpt("Αγνοείς") { c.rel(t, -4); "Ο πρόεδρος της $tn είπε στην εκπομπή ότι «φοβάσαι να απαντήσεις»." },
                    ), 3, 0, StaffRole.LAWYER) }

            "ref_assoc" -> MailView("Σύνδεσμος Διαιτητών", "Επίσημη επιστολή", Faces.referee(m.id), "Διαμαρτυρία για τις δηλώσεις σας",
                "Οι δηλώσεις σας για «κέντρα» και «σφυρίχτρες με τιμή» θίγουν το λειτούργημά μας. Ζητάμε δημόσια συγγνώμη εντός " + (m.deadline - d.today).coerceAtLeast(1) + " ημερών.",
                listOf(
                    MOpt("Δημόσια συγγνώμη") { c.heat = max(0, c.heat - 5); c.fansAdd(-3); "Η συγγνώμη έγινε δεκτή. Οι οπαδοί σε είπαν «μαλακό»." },
                    MOpt("«Επιμένω σε κάθε λέξη»") { c.heat += 6; c.fansAdd(3); "Ο σύνδεσμος ζήτησε πειθαρχικό έλεγχο. Η κερκίδα σε λατρεύει." },
                    MOpt("Αγνοείς την επιστολή") { val f = c.fine(5_000); c.book("Πρόστιμο (επιτροπή δεοντολογίας)", -f); "Η επιτροπή δεοντολογίας έριξε πρόστιμο ${eur(f)}." },
                ), 2, 0, StaffRole.LAWYER)

            "fed_papers" -> MailView("Ομοσπονδία · Τμήμα αδειοδότησης", "Επίσημο", Faces.MAYOR, "Λείπουν δικαιολογητικά",
                "Για την άδεια συμμετοχής λείπουν: πιστοποιητικό πυρασφάλειας, ισολογισμός και «υπεύθυνη δήλωση ότι το γήπεδο δεν είναι χωράφι». Προθεσμία: ${d.dateShort(m.deadline)}.",
                listOf(
                    MOpt("Πληρώνεις λογιστή να τα τρέξει · 5.000 €", enabled = c.money >= 5_000) { c.payClub("Λογιστής (αδειοδότηση)", 5_000); "Τα χαρτιά κατατέθηκαν. Ο λογιστής ζήτησε και «κάτι για τον υπάλληλο». Του το έδωσες." },
                    MOpt("Τα τρέχεις μόνος σου", "Θέλει δύο ώρες.", enabled = d.hours >= 2, hours = 2) { "Τρεις ουρές, δύο σφραγίδες, ένας καφές. Τα κατέθεσες. Νιώθεις ήρωας." },
                    MOpt("Τα αφήνεις για αργότερα") { val f = c.fine(15_000); c.book("Πρόστιμο ομοσπονδίας (δικαιολογητικά)", -f); c.heat += 1; "Η προθεσμία έληξε. Πρόστιμο ${eur(f)} και ένα πολύ αυστηρό έγγραφο." },
                ), 2, 0, StaffRole.FINANCE)

            "tax_audit" -> MailView("ΑΑΔΕ", "Φορολογικός έλεγχος", Faces.JUDGE, "Έλεγχος στα βιβλία της ΠΑΕ",
                "Την επόμενη εβδομάδα θα πραγματοποιηθεί έλεγχος στα βιβλία της ΠΑΕ. Παρακαλούμε να είναι διαθέσιμα όλα τα τιμολόγια. Όλα.",
                listOf(
                    MOpt("Συνεργάζεσαι πλήρως") { val q = c.staff.q(StaffRole.FINANCE); if (r.nextFloat() < 0.5f + q * 0.1f) "Ο έλεγχος δεν βρήκε τίποτα. Ο ελεγκτής μάλιστα πήρε φανέλα." else { val f = c.fine(15_000); c.book("Πρόστιμο ΑΑΔΕ", -f); "Βρέθηκαν «ασυνέπειες». Πρόστιμο ${eur(f)}." } },
                    MOpt("Κερνάς τον ελεγκτή ένα «γεύμα»") { c.heat += 5; if (r.nextFloat() < 0.8f) "Ο ελεγκτής έφαγε, ήπιε και «δεν βρήκε τίποτα». Για την ώρα." else { c.addCase("Δωροδοκία δημοσίου υπαλλήλου", 40); "Ο ελεγκτής ήταν «τίμιος». Και είχε μικρόφωνο. Πας δικαστήριο." } },
                    MOpt("Ο δικηγόρος ζητά αναβολή", enabled = c.staff.has(StaffRole.LAWYER)) { "Ο έλεγχος πήρε αναβολή. Θα ξαναγράψουν." .also { d.later(20, "tax_audit") } },
                    MOpt("Αγνοείς") { val f = c.fine(25_000); c.book("Πρόστιμο ΑΑΔΕ (μη συνεργασία)", -f); c.heat += 2; "Ήρθαν χωρίς ραντεβού. Πρόστιμο ${eur(f)}." },
                ), 3, 0, StaffRole.FINANCE)

            "stadium_issue" -> { val what = listOf("οι προβολείς της βόρειας πλευράς τρεμοπαίζουν", "οι τουαλέτες της θύρας 3 «έχουν δική τους βούληση»", "κατέρρευσε ένα κομμάτι κερκίδας (άδειο, ευτυχώς)", "ο πίνακας σκορ δείχνει μόνο 8-8").random(kotlin.random.Random(m.id))
                MailView("Κυρ-Θανάσης", "Επιστάτης γηπέδου", Faces.GROUNDS, "Πρόβλημα στο γήπεδο", "Πρόεδρε, $what. Τι κάνουμε;",
                    listOf(
                        MOpt("Σωστή επισκευή · 18.000 €", enabled = c.money >= 18_000) { c.payClub("Επισκευή γηπέδου", 18_000); c.fansAdd(1); "Επισκευάστηκε. Για πρώτη φορά, σωστά." },
                        MOpt("Μπάλωμα με σύρμα · 4.000 €", enabled = c.money >= 4_000) { c.payClub("Μπάλωμα γηπέδου", 4_000); if (r.nextFloat() < 0.4f) d.later(10, "stadium_issue"); "Ο κυρ-Θανάσης το έδεσε με σύρμα. «Θα κρατήσει», λέει. Λέει." },
                        MOpt("Το αφήνεις") { c.fansAdd(-3); if (r.nextFloat() < 0.1f) { c.closedDoors += 1; "Ο παρατηρητής της ομοσπονδίας το είδε. Ένας αγώνας κεκλεισμένων των θυρών." } else "Οι οπαδοί γκρινιάζουν. Δικαίως." },
                    ), 2, 0, StaffRole.FINANCE) }

            "academy_parent" -> { val kid = a[0]
                MailView("Ο πατέρας του $kid", "Γονιός ακαδημίας", Faces.FRIEND, "Ο γιος μου αξίζει την πρώτη ομάδα",
                    "Πρόεδρε, ο $kid είναι ο νέος Μέσι. Αν δεν ανέβει στην πρώτη ομάδα, τον παίρνω στη Λάρισα. Έχουν ήδη πάρει τηλέφωνο.",
                    listOf(
                        MOpt("Υπόσχεσαι ευκαιρίες") { c.x.academy.firstOrNull { it.p.name == kid }?.let { it.potential += 2 }; "Ο πατέρας ησύχασε. Ο $kid προπονείται διπλά." },
                        MOpt("Του δίνεις «υποτροφία» 5.000 €", enabled = c.money >= 5_000) { c.payClub("Υποτροφία ακαδημίας", 5_000); "Ο πατέρας πήρε την υποτροφία. Και ένα αυτοκίνητο, αλλά αυτό δεν είναι δική σου δουλειά." },
                        MOpt("«Πάρ' τον»") { c.x.academy.removeAll { it.p.name == kid }; "Ο $kid πήγε στη Λάρισα. Ο υπεύθυνος ακαδημίας σού στέλνει θλιμμένα emoji." },
                    ), 2, 0, StaffRole.ACADEMY) }

            "sponsor_offer" -> { val name = a[0]; val v = a[1].toInt(); val shady = a[2] == "1"
                MailView(name, "Χορηγία", Faces.agent(name), "Πρόταση χορηγίας: ${eur(v)} τον μήνα",
                    (if (shady) "Η εταιρεία μας επιθυμεί να «επενδύσει» στον αθλητισμό. Δεν χρειάζονται πολλά χαρτιά. Ούτε ερωτήσεις." else "Θέλουμε το σήμα μας στο μανίκι της φανέλας και σε μια διαφημιστική πινακίδα. Είμαστε περήφανοι για τον τοπικό σύλλογο.") +
                        "\n\nΜικροί χορηγοί τώρα: ${d.sponsors.size}/3.",
                    listOf(
                        MOpt("Υπογράφεις", enabled = d.sponsors.size < 3) { d.sponsors += Triple(name, v, shady); if (shady) c.heat += 4; "Υπογράφηκε. +${eur(v)} τον μήνα." + if (shady) " Η εισαγγελία έκανε «like»." else "" },
                        MOpt("Ζητάς διπλάσια") { if (r.nextFloat() < 0.3f && d.sponsors.size < 3) { d.sponsors += Triple(name, v * 2, shady); "Δέχτηκαν! ${eur(v * 2)} τον μήνα. Δεν το πίστευες ούτε εσύ." } else "Γέλασαν ευγενικά και έκλεισαν." },
                        MOpt("Αρνείσαι") { "Η πρόταση απορρίφθηκε." },
                    ), 2, if (shady) 2 else 0, StaffRole.FINANCE) }

            "tv_show" -> MailView("«Παράγκα Live»", "Τηλεοπτική εκπομπή", Faces.ANCHOR, "Καλεσμένος απόψε στην εκπομπή;",
                "Πρόεδρε, απόψε έχουμε ειδική εκπομπή για τη διαιτησία. Θα είναι και ο πρόεδρος της ${c.opp().short}. Έλα να τα πείτε «ζωντανά».",
                listOf(
                    MOpt("Πας και τα σπας", "Δύο ώρες. Αποτέλεσμα απρόβλεπτο.", enabled = d.hours >= 2, hours = 2) { if (r.nextBoolean()) { c.fansAdd(6); c.mediaAdd(5); d.followers += 3000; "Τον έκανες κομμάτια στον αέρα. Τα clips γυρνάνε όλη τη νύχτα." } else { c.heat += 5; c.mediaAdd(-4); "Έπιασες τον παρουσιαστή από τον γιακά. Το κανάλι παίζει το βίντεο κάθε 20 λεπτά." } },
                    MOpt("Πας ήρεμος", "Μία ώρα.", enabled = d.hours >= 1, hours = 1) { c.mediaAdd(4); "Μίλησες σαν σοβαρός άνθρωπος. Κανείς δεν το περίμενε. Κάποιοι απογοητεύτηκαν." },
                    MOpt("Δεν πας") { c.mediaAdd(-2); "Ο αντίπαλος πρόεδρος μίλησε μόνος του δύο ώρες. Για σένα." },
                ), 2, 1)

            "influencer" -> MailView("@vasso_lifestyle", "Influencer", Faces.journalist("vasso"), "Συνεργασία;",
                "Γεια σου πρόεδρε! Έχω 400Κ ακόλουθους και θέλω να φορέσω τη φανέλα σε ένα reel στη Μύκονο. Η τιμή μου είναι 8.000 €, για τον σύλλογο κάνω έκπτωση!",
                listOf(
                    MOpt("Δέχεσαι · 8.000 € από το ταμείο", enabled = c.money >= 8_000) { c.payClub("Influencer", 8_000); val g = 6000 + r.nextInt(12000); d.followers += g; d.boost += 15; "Το reel έπιασε. +$g ακόλουθοι και ουρά στην μπουτίκ." },
                    MOpt("Της στέλνεις μόνο μια φανέλα") { if (r.nextFloat() < 0.4f) { d.followers += 2500; "Τη φόρεσε! Χωρίς πληρωμή. Θαύμα." } else "Δεν απάντησε ποτέ. Η φανέλα χάθηκε στη Μύκονο." },
                    MOpt("Αρνείσαι") { "Η @vasso_lifestyle έκανε unfollow." },
                ), 2, 0)

            "journalist_scoop" -> MailView("Λευτέρης Ρεπόρτερ", "Ερευνητικός δημοσιογράφος", Faces.journalist("scoop"), "Ερωτήσεις πριν τη δημοσίευση",
                "Έχω στοιχεία για «συναντήσεις» δικών σας ανθρώπων με διαιτητές. Δημοσιεύω σε δύο μέρες. Θέλετε να σχολιάσετε;",
                listOf(
                    MOpt("«Θάβεις» το θέμα · 30.000 € από την τσέπη σου", enabled = d.wallet >= 30_000) { d.wallet -= 30_000; c.heat = max(0, c.heat - 4); if (r.nextFloat() < 0.4f) d.later(18, "journalist_scoop"); "Το θέμα δεν βγήκε. Ο Λευτέρης αγόρασε καινούργιο αυτοκίνητο." },
                    MOpt("Του δίνεις αποκλειστική συνέντευξη") { c.mediaAdd(5); if (r.nextBoolean()) { c.heat += 2; "Η συνέντευξη μαλάκωσε το θέμα. Βγήκε στη σελίδα 14." } else { c.heat += 6; "Τον γοήτευσες για μία ώρα. Μετά δημοσίευσε τα πάντα. Και τη συνέντευξη." } },
                    MOpt("Ο νομικός σύμβουλος απειλεί με μήνυση", enabled = c.staff.has(StaffRole.LAWYER)) { if (r.nextFloat() < 0.3f + c.staff.q(StaffRole.LAWYER) * 0.1f) "Το site απέσυρε το θέμα «για νομικούς λόγους»." else { c.heat += 6; "Το θέμα βγήκε με τίτλο «ΜΑΣ ΑΠΕΙΛΟΥΝ»." } },
                    MOpt("«Ουδέν σχόλιο»") { c.heat += 5; c.fansAdd(-2); "Το θέμα βγήκε πρώτο. Τα κανάλια το έπαιξαν όλη μέρα." },
                ), 3, if (c.staff.has(StaffRole.LAWYER)) 2 else 0, StaffRole.LAWYER)

            "blackmail" -> MailView("Άγνωστος αποστολέας", "anonymous@protonmail", -1, "Ξέρω τι έκανες το προηγούμενο Σάββατο",
                "Έχω ηχογράφηση. 50.000 € σε μετρητά, σε τσάντα σπορ, στο παγκάκι έξω από την εκκλησία. Αλλιώς τη στέλνω στον εισαγγελέα.",
                listOf(
                    MOpt("Πληρώνεις · 50.000 € από την τσέπη σου", enabled = d.wallet >= 50_000) { d.wallet -= 50_000; if (r.nextFloat() < 0.35f) d.later(15, "blackmail"); "Η τσάντα εξαφανίστηκε. Η ηχογράφηση; Ποιος ξέρει." },
                    MOpt("Το δίνεις στον νομικό σύμβουλο", enabled = c.staff.has(StaffRole.LAWYER)) { if (r.nextFloat() < 0.4f + c.staff.q(StaffRole.LAWYER) * 0.08f) "Ο εκβιαστής βρέθηκε: ο πρώην φροντιστής. Τα βρήκατε «φιλικά»." else { c.addCase("Παράγκα (ηχογράφηση)", 45); "Η ηχογράφηση έφτασε στον εισαγγελέα. Πας δικαστήριο." } },
                    MOpt("Το αγνοείς") { if (r.nextFloat() < 0.3f) { c.addCase("Παράγκα (ηχογράφηση)", 40); "Δεν ήταν μπλόφα. Ο εισαγγελέας έχει την ηχογράφηση." } else "Ήταν μπλόφα. Αυτή τη φορά." },
                ), 2, 1, StaffRole.LAWYER)

            "injury_clinic" -> { val pn = a[0]; val pp = p(pn)
                MailView("Ιατρικό τιμ", "Γιατρός ομάδας", Faces.FRIEND, "Ο $pn και η αποθεραπεία του",
                    "Ο $pn μπορεί να επιστρέψει νωρίτερα αν πάει σε κλινική στη Γερμανία. Υπάρχει και ο θείος του φροντιστή με τα βότανα.",
                    listOf(
                        MOpt("Κλινική στη Γερμανία · 40.000 €", enabled = c.money >= 40_000) { c.payClub("Κλινική εξωτερικού", 40_000); pp?.let { it.injured = max(0, it.injured - 2) }; "Ο $pn γύρισε νωρίτερα. Και μιλάει λίγο γερμανικά." },
                        MOpt("Ο θείος με τα βότανα") { if (r.nextBoolean()) { pp?.let { it.injured = max(0, it.injured - 2) }; "Τα βότανα δούλεψαν! Κανείς δεν ξέρει πώς. Ούτε ο θείος." } else { pp?.let { it.injured += 1 }; "Τα βότανα έκαναν τον $pn να βλέπει χρώματα. Μία εβδομάδα ακόμα εκτός." } },
                        MOpt("Κανονική αποθεραπεία") { "Ο $pn ακολουθεί το πρόγραμμα. Τίποτα συναρπαστικό." },
                    ), 2, 0) }

            "coach_poach" -> MailView(c.coachName, "Προπονητής", Faces.coach(c.coachName), "Με θέλουν αλλού",
                "Πρόεδρε, να ξέρεις από μένα: με πήραν από ομάδα της Τουρκίας. Δεν θέλω να φύγω, αλλά ο μισθός είναι διπλάσιος.",
                listOf(
                    MOpt("Αύξηση και νέο συμβόλαιο · 40.000 €", enabled = c.money >= 40_000) { c.payClub("Αύξηση προπονητή", 40_000); c.coachAdd(20); "Ο ${c.coachName} μένει. Αγκαλιάστηκε με τον φροντιστή." },
                    MOpt("Του μιλάς για «το πρότζεκτ»") { if (r.nextFloat() < 0.5f) { c.coachAdd(8); "Συγκινήθηκε με το πρότζεκτ. Μένει." } else { c.coachAdd(-20); "Δεν συγκινήθηκε. Είναι με το ένα πόδι έξω." } },
                    MOpt("«Καλό ταξίδι»") { c.coachAdd(-30); "Ο ${c.coachName} δεν σου μιλάει πια. Στην προπόνηση απλώς σφυράει." },
                ), 2, 0, StaffRole.DIRECTOR)

            "biz_trouble" -> bizTrouble(c, m)

            "biz_invest" -> { val what = a[0]; val v = a[1].toInt()
                MailView("Ο κουμπάρος", "Επενδυτική «ευκαιρία»", Faces.KOUMPAROS, "Η επένδυση της ζωής μας!",
                    "Κουμπάρε, έχω κάτι μεγάλο: $what. Βάζεις ${eur(v)} και σε τρεις εβδομάδες τα διπλασιάζεις. Σου το λέω γιατί είμαστε οικογένεια.",
                    listOf(
                        MOpt("Βάζεις ${eur(v)} από την τσέπη σου", enabled = d.wallet >= v) { d.wallet -= v; d.later(18 + r.nextInt(8), "biz_invest_result", listOf(what, v.toString())); "Έγινε. Ο κουμπάρος σε φίλησε τρεις φορές." },
                        MOpt("Βάζεις τα μισά", enabled = d.wallet >= v / 2) { d.wallet -= v / 2; d.later(18 + r.nextInt(8), "biz_invest_result", listOf(what, (v / 2).toString())); "Βάζεις τα μισά. Ο κουμπάρος σε φίλησε μία φορά." },
                        MOpt("«Όχι, κουμπάρε»") { "Ο κουμπάρος θύμωσε. Θα του περάσει στα επόμενα βαφτίσια." },
                    ), 2, 2) }

            "biz_invest_result" -> { val what = a[0]; val v = a[1].toInt()
                val good = (m.id * 7919 % 100) < 52
                MailView("Ο κουμπάρος", "Η επένδυση", Faces.KOUMPAROS, if (good) "ΚΟΥΜΠΑΡΕ, ΤΑ ΚΑΤΑΦΕΡΑΜΕ!" else "Κουμπάρε, έχουμε ένα θεματάκι...",
                    if (good) "Η επένδυση ($what) πήγε φανταστικά! Σου στέλνω ${eur((v * 1.8f).toInt())}." else "Η επένδυση ($what) δεν πήγε όπως λέγαμε. Τα λεφτά... ας πούμε ότι ταξιδεύουν.",
                    listOf(MOpt(if (good) "Τέλεια!" else "Κουμπάρε...") { if (good && d.flag("inv${m.id}") == 0) { d.flags["inv${m.id}"] = 1; d.wallet += (v * 1.8f).toInt(); "+${eur((v * 1.8f).toInt())} στην προσωπική σου περιουσία." } else "Χάθηκαν ${eur(v)}. Ο κουμπάρος δεν σηκώνει τηλέφωνο." }), 0, 0) }

            "wife" -> MailView("Η γυναίκα σου", "Οικογένεια", -1, listOf("Πάλι στο γραφείο;", "Η επέτειός μας", "Το Σάββατο έχουμε τραπέζι").random(kotlin.random.Random(m.id)),
                "Ξέρεις τι μέρα είναι σήμερα; Όχι, δεν είναι αγώνας. Είναι η μέρα που θα έρθεις σπίτι για φαγητό. Ή θα μου πεις πάλι για τον διαιτητή;",
                listOf(
                    MOpt("Πας για φαγητό", "Μία ώρα.", enabled = d.hours >= 1, hours = 1) { d.family = min(100, d.family + 18); "Φάγατε, γελάσατε, δεν μίλησες για ποδόσφαιρο. Σχεδόν." },
                    MOpt("Λουλούδια και κοσμήματα · 3.000 €", enabled = d.wallet >= 3_000) { d.wallet -= 3_000; d.family = min(100, d.family + 8); "Τα λουλούδια έφτασαν. Το μήνυμα στην κάρτα έγραφε «Αγάπη μου, νίκη την Κυριακή»." },
                    MOpt("«Μετά τον αγώνα, αγάπη μου»") { d.family = max(0, d.family - 12); "Το «μετά τον αγώνα» το έχεις πει 47 φορές φέτος. Το μέτρησε." },
                ), 2, 0)

            "kid" -> MailView("Το σχολείο του μικρού", "Οικογένεια", -1, "Σχολική γιορτή αύριο",
                "Ο γιος σας παίζει «το δέντρο» στη σχολική γιορτή. Είναι ο μόνος ρόλος που ζήτησε, γιατί «τα δέντρα δεν χάνουν ποτέ».",
                listOf(
                    MOpt("Πας στη γιορτή", "Μία ώρα.", enabled = d.hours >= 1, hours = 1) { d.family = min(100, d.family + 14); "Ήταν το καλύτερο δέντρο που έχεις δει. Χειροκρότησες όρθιος." },
                    MOpt("Στέλνεις τον οδηγό με λουλούδια") { d.family = max(0, d.family - 4); "Ο μικρός ρώτησε γιατί ήρθε ο οδηγός και όχι ο μπαμπάς." },
                ), 1, 0)

            "mother" -> MailView("Η μάνα σου", "Οικογένεια", -1, "ΕΦΑΓΕΣ;",
                "παιδι μου εφαγες? ειδα στην τηλεοραση οτι σε βριζουν. ποιος σε βριζει να του πω εγω. ο προπονητης σου ειναι αδυνατος να του στειλω φαγητο?",
                listOf(
                    MOpt("Της τηλεφωνείς") { d.family = min(100, d.family + 6); "Μιλήσατε μισή ώρα. Σου είπε ότι ο αριστερός μπακ «έχει κακό μάτι»." },
                    MOpt("«Ναι μάνα, έφαγα»") { d.family = min(100, d.family + 2); "Δεν σε πίστεψε. Σου έστειλε ταψί με γεμιστά στο γραφείο." },
                ), 1, 0)

            "family_crisis" -> MailView("Η γυναίκα σου", "Οικογένεια", -1, "Πρέπει να μιλήσουμε. Σοβαρά.",
                "Δεν σε βλέπουμε ποτέ. Τα παιδιά σε αναγνωρίζουν μόνο από την τηλεόραση. Ή αλλάζει κάτι, ή πάω στη μάνα μου. Με τα παιδιά. Και με τη μισή περιουσία.",
                listOf(
                    MOpt("Ταξίδι όλοι μαζί · 15.000 €", enabled = d.wallet >= 15_000) { d.wallet -= 15_000; d.family = min(100, d.family + 35); "Τρεις μέρες στη Σαντορίνη. Δεν κοίταξες βαθμολογία ούτε μία φορά. Εντάξει, μία." },
                    MOpt("Υπόσχεσαι ότι θα αλλάξεις", "Δύο ώρες σήμερα στο σπίτι.", enabled = d.hours >= 2, hours = 2) { d.family = min(100, d.family + 20); "Μιλήσατε ώρες. Της υποσχέθηκες ότι δεν θα πας σε εκπομπή για έναν μήνα." },
                    MOpt("«Τώρα δεν είναι η ώρα»") { if (d.family < 15) { val v = d.wallet / 2; d.wallet -= v; d.family = 40; c.mediaAdd(-5); "Έφυγε. Με τη μισή περιουσία (${eur(v)}). Την επόμενη μέρα έδωσε συνέντευξη σε πρωινάδικο." } else { d.family = max(0, d.family - 10); "Δεν σου μίλησε όλο το βράδυ. Ούτε το πρωί." } },
                ), 2, 0)

            "crypto_pitch" -> MailView("Κρυπτο-Μάκης", "Σύμβουλος blockchain", Faces.agent("crypto"), "PouthenaCoin: το μέλλον του ποδοσφαίρου",
                "Πρόεδρε, όλες οι μεγάλες ομάδες έχουν fan token. Βγάζουμε το PouthenaCoin. Κόστος 20.000 €. Κρατάς 100.000 κέρματα. Οι οπαδοί αγοράζουν, η τιμή ανεβαίνει, όλοι κερδίζουν. Τι μπορεί να πάει στραβά;",
                listOf(
                    MOpt("Λανσάρισμα · 20.000 € από την τσέπη σου", enabled = d.wallet >= 20_000) { d.wallet -= 20_000; d.coin = true; d.coinPrice = 1f; d.coinStake = 100_000; d.coinHist.clear(); d.coinHist.addLast(1f); d.followers += 5000; "Το PouthenaCoin κυκλοφόρησε! Το λογότυπο είναι ένα τρακτέρ με πύραυλο." },
                    MOpt("«Δεν καταλαβαίνω τίποτα, όχι»") { d.flags["coin_no"] = 1; d.later(40, "crypto_pitch"); "Ο Κρυπτο-Μάκης είπε ότι «θα το μετανιώσεις όταν θα είναι 100 ευρώ»." },
                ), 1, 1)

            "crypto_angry" -> MailView("Ένωση Κατόχων PouthenaCoin", "Οργισμένοι επενδυτές", Faces.FRIEND, "ΠΟΥ ΕΙΝΑΙ ΤΑ ΛΕΦΤΑ ΜΑΣ;",
                "Αγοράσαμε PouthenaCoin για να στηρίξουμε την ομάδα. Εσύ πούλησες τα δικά σου και η τιμή έπεσε 70%. Ζητάμε αποζημίωση.",
                listOf(
                    MOpt("Αποζημίωση · 60.000 € από την τσέπη σου", enabled = d.wallet >= 60_000) { d.wallet -= 60_000; c.fansAdd(6); c.heat = max(0, c.heat - 3); "Πλήρωσες. Οι οπαδοί σε συγχώρεσαν. Οι περισσότεροι." },
                    MOpt("«Τα κρυπτο έχουν ρίσκο»") { c.fansAdd(-6); c.heat += 4; "Η απάντησή σου έγινε πανό στην κερκίδα. Με λάθη στην ορθογραφία, αλλά έγινε." },
                ), 1, 0)

            "mayor" -> MailView("Ο δήμαρχος", "Δήμος Ψαροκόστενας", Faces.MAYOR, "Μια μικρή χάρη",
                "Πρόεδρε, έρχονται εκλογές. Μια φωτογραφία μαζί στο γήπεδο θα βοηθούσε. Σε αντάλλαγμα, το οικόπεδο δίπλα στο γήπεδο «μπορεί να βρεθεί» για προπονητικό κέντρο.",
                listOf(
                    MOpt("Φωτογραφία και σύνθημα") { c.fansAdd(-1); c.heat += 2; c.x.academyLvl = min(5, c.x.academyLvl + 1); "Φωτογραφηθήκατε. Το οικόπεδο «βρέθηκε». Η ακαδημία έχει πια δικό της γήπεδο." },
                    MOpt("Ευγενικό «όχι»") { "Ο δήμαρχος χαμογέλασε. Οι δημοτικές υπηρεσίες ξαφνικά θυμήθηκαν ότι η πινακίδα του γηπέδου είναι «αυθαίρετη»." },
                ), 1, 0)

            "priest" -> MailView("Πάτερ Ευστάθιος", "Ενορία Άνω Ψαροκόστενας", Faces.PRIEST, "Αγιασμός στα αποδυτήρια;",
                "Παιδί μου, η ομάδα χρειάζεται βοήθεια από ψηλά. Και η ενορία χρειάζεται καινούργια καμπάνα. Μπορούμε να βοηθήσουμε ο ένας τον άλλον.",
                listOf(
                    MOpt("Δωρεά για την καμπάνα · 5.000 € από την τσέπη σου", enabled = d.wallet >= 5_000) { d.wallet -= 5_000; c.moraleAdd(4); c.fansAdd(2); "Ο αγιασμός έγινε. Ο τερματοφύλακας ζήτησε να ραντιστούν και τα γάντια." },
                    MOpt("Ευχαριστείς και αρνείσαι") { "Ο πάτερ είπε ότι «ο Θεός βλέπει». Και η γιαγιά του φροντιστή." },
                ), 1, 0)

            "fan_lawsuit" -> MailView("Δικηγορικό γραφείο Πέτρου", "Αγωγή", Faces.JUDGE, "Αγωγή κατά της ΠΑΕ",
                "Ο εντολέας μας τραυματίστηκε από καπνογόνο στη θύρα 7. Ζητάμε 30.000 € αποζημίωση. Είμαστε ανοιχτοί σε συμβιβασμό.",
                listOf(
                    MOpt("Συμβιβασμός · 8.000 €", enabled = c.money >= 8_000) { c.payClub("Συμβιβασμός (αγωγή οπαδού)", 8_000); "Συμβιβαστήκατε. Ο οπαδός πήρε και διαρκείας." },
                    MOpt("Δικαστήριο με τον νομικό σύμβουλο", enabled = c.staff.has(StaffRole.LAWYER)) { if (r.nextFloat() < 0.35f + c.staff.q(StaffRole.LAWYER) * 0.1f) "Η αγωγή απορρίφθηκε. Το καπνογόνο το είχε φέρει ο ίδιος." else { c.book("Αποζημίωση (αγωγή οπαδού)", -20_000); "Χάσατε. 20.000 € αποζημίωση." } },
                    MOpt("Αγνοείς") { c.book("Αποζημίωση (αγωγή οπαδού)", -15_000); "Το δικαστήριο σε δίκασε ερήμην: 15.000 €." },
                ), 2, 0, StaffRole.LAWYER)

            "spam" -> { val k = m.id % 3
                MailView(listOf("Κλήρωση Τρακτέρ", "Prince Nikolaos", "Ομοσπονδία (λέει)").get(k), "spam", -1, listOf("ΣΥΓΧΑΡΗΤΗΡΙΑ!!! Κερδίσατε ένα ΤΡΑΚΤΕΡ", "Urgent business proposal", "Επαλήθευση λογαριασμού διαιτητών").get(k),
                    listOf("Πατήστε εδώ και δώστε τα στοιχεία της κάρτας σας για να παραλάβετε το τρακτέρ σας!!!", "Dear President, I am a prince with 40 million euros stuck in a bank. I need your help to transfer.", "Για να συνεχίσετε να βλέπετε τις «αναθέσεις διαιτητών», εισάγετε τον κωδικό σας.").get(k),
                    listOf(
                        MOpt("Διαγραφή") { "Σοφή κίνηση." },
                        MOpt("Πατάς το link") { d.wallet = max(0, d.wallet - 4_000); c.heat += 2; "Ουπς. Χάθηκαν 4.000 € και κάποιος διαβάζει τα email σου." },
                    ), 0, 0) }

            "staff_raise" -> { val role = runCatching { StaffRole.valueOf(a[0]) }.getOrNull(); val st = role?.let { c.staff.members[it] }
                MailView(st?.name ?: "Στέλεχος", role?.title ?: "Στέλεχος", st?.let { c.staff.face(it) } ?: -1, "Αίτημα αύξησης",
                    "Πρόεδρε, δουλεύω 14 ώρες τη μέρα για τον σύλλογο. Πιστεύω ότι αξίζω μια αύξηση 20%.",
                    listOf(
                        MOpt("Δέχεσαι") { if (st != null && role != null) c.staff.members[role] = StaffMember(role, st.name, st.quality, st.trait, roundK(st.wage * 1.2f)); "Η αύξηση δόθηκε. Χαμογελάει στους διαδρόμους." },
                        MOpt("Αρνείσαι") { if (st != null && role != null && c.rnd.nextFloat() < 0.25f) { c.staff.members.remove(role); "Ο ${st.name} παραιτήθηκε. Πήρε μαζί του και το καλό στυλό." } else "Το δέχτηκε. Δεν το χώνεψε." },
                    ), 1, 0) }

            "legend" -> MailView("Τάκης «Το Βέλος»", "Θρύλος του συλλόγου ('97)", Faces.FRIEND, "Ένας παλιός ζητάει δουλειά",
                "Πρόεδρε, έπαιξα 12 χρόνια στον Πουθεναϊκό. Τώρα δεν έχω δουλειά. Δώσε μου μια θέση, ό,τι να 'ναι. Ξέρω το γήπεδο σπιθαμή προς σπιθαμή.",
                listOf(
                    MOpt("Τον παίρνεις πρέσβη του συλλόγου · 2.000 €/μήνα", enabled = c.money >= 2_000) { c.payClub("Πρέσβης συλλόγου (Τάκης)", 2_000); c.fansAdd(5); "Ο Τάκης κλαίει από χαρά. Οι παλιοί οπαδοί επίσης." },
                    MOpt("«Δεν έχουμε θέσεις»") { c.fansAdd(-2); "Ο Τάκης το είπε στο καφενείο. Το καφενείο το είπε σε όλους." },
                ), 1, 0)

            "naming_rights" -> MailView("«Λιπάσματα Χρυσό Στάχυ»", "Εμπορική πρόταση", Faces.agent("naming"), "Όνομα γηπέδου",
                "Προτείνουμε 25.000 € τον μήνα για να λέγεται το γήπεδο «Χρυσό Στάχυ Αρίνα». Οι οπαδοί θα συνηθίσουν.",
                listOf(
                    MOpt("Υπογράφεις") { d.naming = "Χρυσό Στάχυ Αρίνα"; c.fansAdd(-6); "Από σήμερα: «Χρυσό Στάχυ Αρίνα». Οι οπαδοί συνεχίζουν να λένε «Πουθενά Αρίνα». Θα συνεχίσουν για πάντα." },
                    MOpt("«Η Πουθενά Αρίνα δεν πωλείται»") { c.fansAdd(4); "Η κερκίδα τραγούδησε το όνομά σου." },
                ), 1, 0, StaffRole.FINANCE)

            "finance_alarm" -> MailView(c.staff.members[StaffRole.FINANCE]?.name ?: "Λογιστήριο ΠΑΕ", "Οικονομικά", Faces.FRIEND, "Το ταμείο αδειάζει",
                "Πρόεδρε, το ταμείο έχει ${eur(c.money)}. Οι μισθοί πληρώνονται σύντομα. Η προσωπική σας περιουσία είναι ${eur(d.wallet)}. Πρέπει να αποφασίσετε.",
                listOf(
                    MOpt("Βάζεις 200.000 € από την τσέπη σου", enabled = d.wallet >= 200_000) { d.inject(200_000); c.fansAdd(2); "Τα λεφτά μπήκαν. Οι παίκτες πληρώνονται στην ώρα τους. Θαύμα." },
                    MOpt("Βάζεις ό,τι έχεις (${eur(d.wallet)})", enabled = d.wallet in 1 until 200_000) { val v = d.wallet; d.inject(v); "Έβαλες ${eur(v)}. Η γυναίκα σου δεν το ξέρει ακόμα." },
                    MOpt("Το αφήνεις") { "Το λογιστήριο αναστενάζει." },
                ), 2, 0)

            "opp_friendly" -> { val where = a[0]; val v = a[1].toInt()
                MailView("Sheikh Promotions", "Διοργανωτής τουρνουά", Faces.agent(where), "Φιλικό τουρνουά στο $where",
                    "Πρόεδρε, σας καλούμε σε χειμερινό τουρνουά στο $where. Πληρώνουμε ${eur(v)} συμμετοχή, εισιτήρια και ξενοδοχείο πέντε αστέρων. Οι παίκτες θα κουραστούν λίγο, αλλά θα γυρίσουν μαυρισμένοι.",
                    listOf(
                        MOpt("Δέχεσαι (${eur(v)} στο ταμείο)") { c.book("Τουρνουά $where", v); c.moraleAdd(-2); d.followers += 2000; "Πήγατε, παίξατε, φωτογραφηθήκατε με καμήλες. +${eur(v)} στο ταμείο." },
                        MOpt("Ζητάς 50% παραπάνω") { if (r.nextFloat() < 0.5f) { val x = (v * 1.5f).toInt(); c.book("Τουρνουά $where", x); c.moraleAdd(-2); "Δέχτηκαν! +${eur(x)}. Ο σεΐχης σού έστειλε και ένα γεράκι." } else "Βρήκαν άλλη ομάδα. Πιο φθηνή." },
                        MOpt("Αρνείσαι, οι παίκτες θέλουν ξεκούραση") { c.moraleAdd(2); "Οι παίκτες σε ευχαριστούν. Το ταμείο λιγότερο." },
                    ), 2, 0, StaffRole.FINANCE) }

            "opp_concert" -> MailView("Live Κάμπου", "Διοργανωτής συναυλιών", Faces.agent("concert"), "Συναυλία στο γήπεδο",
                "Θέλουμε την Πουθενά Αρίνα για μεγάλη συναυλία λαϊκού τραγουδιστή «πρώτης γραμμής». Ενοίκιο 40.000 € και ποσοστό από το μπαρ.",
                listOf(
                    MOpt("Δέχεσαι") { val v = 40_000 + r.nextInt(25_000); c.book("Ενοίκιο συναυλίας", v); if (r.nextFloat() < 0.3f) { c.moraleAdd(-1); "Η συναυλία έγινε χαμός: +${eur(v)}. Ο αγωνιστικός χώρος θυμίζει χωράφι μετά από πανηγύρι." } else "Βραδιά που θα μείνει στην ιστορία. +${eur(v)} στο ταμείο." },
                    MOpt("Δέχεσαι και ανεβαίνεις να τραγουδήσεις", "Τα έσοδα ίδια, το ρίσκο άλλο.") { c.book("Ενοίκιο συναυλίας", 40_000); if (r.nextBoolean()) { c.fansAdd(5); d.followers += 6000; "Τραγούδησες «Σ' αγαπώ σαν τον Πουθεναϊκό». Έγινε viral. +40.000 €." } else { c.mediaAdd(-3); "Τραγούδησες φάλτσα. Το βίντεο το είδαν δύο εκατομμύρια. +40.000 €." } },
                    MOpt("Αρνείσαι") { "Η συναυλία πήγε στη Λάρισα." },
                ), 2, 0, StaffRole.FINANCE)

            "opp_documentary" -> MailView("Streaming πλατφόρμα", "Παραγωγή ντοκιμαντέρ", Faces.ANCHOR, "Ντοκιμαντέρ: «Ο Κάμπος Ονειρεύεται»",
                "Θέλουμε να γυρίσουμε σειρά ντοκιμαντέρ για τον σύλλογο, με κάμερες στα αποδυτήρια και στο γραφείο σας. Δίνουμε 80.000 €. Θα δείξουμε «τα πάντα».",
                listOf(
                    MOpt("Δέχεσαι για όλα (80.000 €)") { c.book("Ντοκιμαντέρ", 80_000); d.followers += 15_000; if (r.nextFloat() < 0.3f) { c.heat += 4; "Στο 3ο επεισόδιο ακούγεσαι να λες «κανόνισέ το». +80.000 €, αλλά και πολλές ερωτήσεις." } else "Η σειρά έγινε επιτυχία. +80.000 € και 15.000 νέοι ακόλουθοι." },
                    MOpt("Χωρίς κάμερες στο γραφείο (45.000 €)") { c.book("Ντοκιμαντέρ", 45_000); d.followers += 8000; "Η σειρά βγήκε λίγο βαρετή. Αλλά ασφαλής. +45.000 €." },
                    MOpt("Αρνείσαι") { "Το ντοκιμαντέρ γυρίστηκε για τη Λάρισα." },
                ), 2, 1)

            "opp_grant" -> MailView("Περιφέρεια Θεσσαλίας", "Επιχορήγηση", Faces.MAYOR, "Επιδότηση για αθλητικές υποδομές",
                "Υπάρχει πρόγραμμα επιχορήγησης 100.000 € για αθλητικές υποδομές. Η αίτηση θέλει πολλά χαρτιά. Πάρα πολλά.",
                listOf(
                    MOpt("Κάθεσαι και τα συμπληρώνεις", "Δύο ώρες.", enabled = d.hours >= 2, hours = 2) { if (r.nextFloat() < 0.65f) { c.book("Επιχορήγηση υποδομών", 100_000); "Εγκρίθηκε! +100.000 €. Ο υπάλληλος δεν πίστευε ότι κάποιος διάβασε όλες τις οδηγίες." } else "Απορρίφθηκε για ένα λάθος ΑΦΜ. Δύο ώρες ζωής χαμένες." },
                    MOpt("Πληρώνεις σύμβουλο · 10.000 €", enabled = c.money >= 10_000) { c.payClub("Σύμβουλος επιδοτήσεων", 10_000); if (r.nextFloat() < 0.55f) { c.book("Επιχορήγηση υποδομών", 100_000); "Εγκρίθηκε! +100.000 €." } else "Ο σύμβουλος «ξέχασε» μια σφραγίδα. Απορρίφθηκε." },
                    MOpt("Βαριέσαι") { "Την επιχορήγηση την πήρε ο τοπικός σύλλογος σκακιού." },
                ), 2, 1, StaffRole.FINANCE)

            "opp_youth_sale" -> { val kid = a[0]; val v = a[1].toInt(); val club = a[2]
                MailView("Scouting $club", "Ευρωπαϊκός σύλλογος", Faces.agent(club), "Η $club θέλει τον $kid",
                    "Ο σκάουτερ μας είδε τον $kid της ακαδημίας σας. Προσφέρουμε ${eur(v)}.",
                    listOf(
                        MOpt("Πουλάς (${eur(v)})") { c.x.academy.removeAll { it.p.name == kid }; c.book("Πώληση $kid (ακαδημία)", v); "Ο $kid πάει στην $club. Ο πατέρας του κλαίει από χαρά. +${eur(v)}." },
                        MOpt("Ζητάς διπλάσια") { if (r.nextFloat() < 0.25f) { c.x.academy.removeAll { it.p.name == kid }; c.book("Πώληση $kid (ακαδημία)", v * 2); "Η $club δέχτηκε! +${eur(v * 2)}." } else "Η $club αποσύρθηκε ευγενικά." },
                        MOpt("«Δεν πωλείται, είναι το μέλλον μας»") { c.fansAdd(2); "Ο $kid μένει. Οι οπαδοί το εκτίμησαν." },
                    ), 2, 0, StaffRole.ACADEMY) }

            "opp_loan_out" -> { val pn = a[0]; val v = a[1].toInt(); val pp = p(pn)
                MailView("Σύλλογος της Β' Εθνικής", "Δανεισμός", Faces.agent(pn), "Δανεισμός του $pn",
                    "Ζητάμε τον $pn δανεικό μέχρι το καλοκαίρι. Πληρώνουμε ${eur(v)} και όλο τον μισθό του.",
                    listOf(
                        MOpt("Δέχεσαι (${eur(v)})", enabled = pp != null && c.squad.size > 18) { if (pp != null) { c.squad.remove(pp); c.book("Δανεισμός ${pp.name}", v) }; "Ο $pn φεύγει δανεικός. Λιγότεροι μισθοί και +${eur(v)}." },
                        MOpt("Αρνείσαι") { "Ο $pn μένει. Στον πάγκο." },
                    ), 1, 0, StaffRole.DIRECTOR) }

            "opp_land" -> { val v = a[0].toInt()
                MailView("Μεσιτικό «Ο Κάμπος»", "Ακίνητα", Faces.KOUMPAROS, "Οικόπεδο δίπλα στο γήπεδο, σε τιμή ευκαιρίας",
                    "Πουλιέται το οικόπεδο δίπλα στην Πουθενά Αρίνα για ${eur(v)}. Λέγεται ότι ο δήμος θα φτιάξει δρόμο εκεί. Λέγεται.",
                    listOf(
                        MOpt("Το αγοράζεις με δικά σου (${eur(v)})", enabled = d.wallet >= v) { d.wallet -= v; d.later(20 + r.nextInt(15), "opp_land_result", listOf(v.toString())); "Το οικόπεδο είναι δικό σου. Βάλατε και ταμπέλα «ΙΔΙΟΚΤΗΣΙΑ ΠΡΟΕΔΡΟΥ»." },
                        MOpt("Αρνείσαι") { "Το πήρε ένας ξάδερφος του δημάρχου. Ενδιαφέρον." },
                    ), 1, 0) }

            "opp_land_result" -> { val v = a[0].toInt(); val good = (m.id * 31 % 100) < 70; val x = (v * (if (good) 1.7f else 0.85f)).toInt()
                MailView("Μεσιτικό «Ο Κάμπος»", "Ακίνητα", Faces.KOUMPAROS, if (good) "Ο δρόμος εγκρίθηκε!" else "Ο δρόμος... μάλλον όχι",
                    if (good) "Το οικόπεδό σας τώρα αξίζει ${eur(x)}. Έχουμε ήδη αγοραστή." else "Ο δρόμος πήγε από την άλλη μεριά. Υπάρχει αγοραστής για ${eur(x)}.",
                    listOf(
                        MOpt("Πουλάς (${eur(x)})") { if (d.flag("land${m.id}") == 0) { d.flags["land${m.id}"] = 1; d.wallet += x }; if (good) "+${eur(x)} στην προσωπική σου περιουσία. Κέρδος ${eur(x - v)}." else "Πούλησες με μικρή ζημιά. +${eur(x)}." },
                        MOpt("Το δωρίζεις στην ακαδημία") { if (d.flag("land${m.id}") == 0) { d.flags["land${m.id}"] = 1; c.x.academyLvl = min(5, c.x.academyLvl + 1); c.fansAdd(4) }; "Η ακαδημία απέκτησε γήπεδο. Οι οπαδοί σε λένε «ευεργέτη»." },
                    ), 0, 0) }

            "opp_ad" -> MailView("Αλλαντικά «Ο Θεσσαλός»", "Διαφήμιση", Faces.agent("ad"), "Πρωταγωνιστής σε τηλεοπτική διαφήμιση;",
                "Πρόεδρε, θέλουμε εσάς στη νέα μας διαφήμιση για το λουκάνικο «Ο Πρόεδρος». Η ατάκα είναι «Είναι τρελός... για λουκάνικο!». Αμοιβή 40.000 €.",
                listOf(
                    MOpt("Δέχεσαι (40.000 € στην τσέπη σου)", "Μία ώρα γυρίσματα.", enabled = d.hours >= 1, hours = 1) { d.wallet += 40_000; if (r.nextBoolean()) { c.fansAdd(2); "Η διαφήμιση έγινε ατάκα στα σχολεία. +40.000 €." } else { c.mediaAdd(-2); "Η διαφήμιση έγινε meme. Όχι με την καλή έννοια. +40.000 €." } },
                    MOpt("Ζητάς να πάνε τα λεφτά στον σύλλογο") { c.book("Διαφήμιση προέδρου", 40_000); c.fansAdd(3); "Τα 40.000 € πήγαν στο ταμείο. Οι οπαδοί σε σέβονται λίγο παραπάνω." },
                    MOpt("Αρνείσαι") { "Τη διαφήμιση την έκανε ο πρόεδρος της Λάρισας. Ήταν απαίσια." },
                ), 2, 1)

            "opp_book" -> MailView("Εκδόσεις «Κάμπος»", "Εκδοτικός οίκος", Faces.journalist("book"), "Τα απομνημονεύματά σας",
                "Θέλουμε να εκδώσουμε το βιβλίο σας «Τρελός, αλλά τίμιος». Προκαταβολή 30.000 € και ποσοστά. Θα το γράψει ghostwriter, εσείς απλώς θα μιλήσετε.",
                listOf(
                    MOpt("Υπογράφεις (30.000 € στην τσέπη σου)") { d.wallet += 30_000; d.later(30, "opp_book_sales"); if (r.nextFloat() < 0.25f) c.heat += 3; "Μίλησες τρεις ώρες στον ghostwriter. Είπες και κάποια πράγματα που ίσως δεν έπρεπε. +30.000 €." },
                    MOpt("Αρνείσαι") { "Τα απομνημονεύματα περιμένουν. Ίσως μετά το πρωτάθλημα." },
                ), 1, 0)

            "opp_book_sales" -> { val x = roundK(20_000f + c.fans * 600f + (m.id * 137 % 30_000))
                MailView("Εκδόσεις «Κάμπος»", "Εκδοτικός οίκος", Faces.journalist("book"), "Best seller!",
                    "Το «Τρελός, αλλά τίμιος» είναι πρώτο σε πωλήσεις στη Θεσσαλία. Σας στέλνουμε τα ποσοστά: ${eur(x)}.",
                    listOf(MOpt("Τέλεια!") { if (d.flag("book${m.id}") == 0) { d.flags["book${m.id}"] = 1; d.wallet += x }; "+${eur(x)} στην προσωπική σου περιουσία." }), 0, 0) }

            "opp_tip" -> { val co = a[0]
                MailView("Ο φίλος σου ο τραπεζίτης", "«Εμπιστευτικό»", Faces.FRIEND, "Μια συμβουλή για το χρηματιστήριο",
                    "Δεν σου το είπα εγώ: η $co θα ανακοινώσει μεγάλη συμφωνία την άλλη εβδομάδα. Αν μπεις τώρα...",
                    listOf(
                        MOpt("Βάζεις 50.000 €", enabled = d.wallet >= 50_000) { d.wallet -= 50_000; d.later(7 + r.nextInt(6), "opp_tip_result", listOf(co, "50000")); "Αγόρασες μετοχές. Κοιτάς την τιμή κάθε πέντε λεπτά." },
                        MOpt("Βάζεις 150.000 €", enabled = d.wallet >= 150_000) { d.wallet -= 150_000; d.later(7 + r.nextInt(6), "opp_tip_result", listOf(co, "150000")); "Μπήκες δυνατά. Δεν κοιμήθηκες καλά." },
                        MOpt("Δεν ανακατεύεσαι") { "Συνετό. Ή χαμένη ευκαιρία. Θα δεις." },
                    ), 2, 2) }

            "opp_tip_result" -> { val co = a[0]; val v = a[1].toInt(); val good = (m.id * 17 % 100) < 62; val x = (v * (if (good) 1.6f else 0.6f)).toInt()
                MailView("Ο φίλος σου ο τραπεζίτης", "Χρηματιστήριο", Faces.FRIEND, if (good) "Σου το 'λεγα!" else "Ε... δεν πήγε όπως περιμέναμε",
                    if (good) "Η $co ανακοίνωσε τη συμφωνία. Οι μετοχές σου αξίζουν ${eur(x)}." else "Η συμφωνία της $co ναυάγησε. Οι μετοχές σου αξίζουν ${eur(x)}.",
                    listOf(MOpt("Πουλάς (${eur(x)})") { if (d.flag("tip${m.id}") == 0) { d.flags["tip${m.id}"] = 1; d.wallet += x }; if (good) "Κέρδος ${eur(x - v)}! Ο τραπεζίτης ζητάει «ένα τραπέζι»." else "Ζημιά ${eur(v - x)}. Ο τραπεζίτης δεν σηκώνει τηλέφωνο." }), 0, 0) }

            "opp_auction" -> MailView("Σύλλογος Γονέων Ψαροκόστενας", "Φιλανθρωπία", Faces.FRIEND, "Δημοπρασία με υπογεγραμμένες φανέλες",
                "Θα κάνουμε φιλανθρωπική δημοπρασία. Αν μας δώσετε υπογεγραμμένες φανέλες, τα μισά έσοδα πάνε στον σύλλογό σας και τα άλλα μισά στο σχολείο.",
                listOf(
                    MOpt("Δίνεις 20 φανέλες") { val v = roundK(8_000f + c.fans * 150f + d.followers / 40f); c.book("Δημοπρασία φανελών", v); c.heat = max(0, c.heat - 3); c.fansAdd(2); "Η δημοπρασία έπιασε φωτιά. +${eur(v)} στο ταμείο και καλές εντυπώσεις." },
                    MOpt("Δίνεις και τη δική σου γραβάτα") { val v = roundK(14_000f + c.fans * 150f + d.followers / 40f); c.book("Δημοπρασία φανελών", v); c.heat = max(0, c.heat - 4); c.mediaAdd(3); "Η γραβάτα σου πουλήθηκε 8.000 €. Δεν ξέρεις αν να χαρείς ή να ανησυχήσεις. Σύνολο +${eur(v)}." },
                    MOpt("Αρνείσαι") { "Η δημοπρασία έγινε με φανέλες της Λάρισας." },
                ), 2, 1)

            "opp_bonus_sponsor" -> { val v = roundK(15_000f + c.fans * 300f)
                MailView("Κύριος χορηγός", "Χορηγία", Faces.agent("bonus"), "Μπόνους απόδοσης!",
                    "Συγχαρητήρια για τα αποτελέσματα! Το συμβόλαιό μας προβλέπει μπόνους απόδοσης ${eur(v)}. Θα θέλαμε και μια φωτογραφία με την ομάδα.",
                    listOf(
                        MOpt("Φωτογραφία με όλη την ομάδα", "Μία ώρα.", enabled = d.hours >= 1, hours = 1) { c.book("Μπόνους χορηγού", (v * 1.2f).toInt()); "Η φωτογραφία άρεσε τόσο που ο χορηγός έδωσε 20% παραπάνω. +${eur((v * 1.2f).toInt())}." },
                        MOpt("Στέλνεις μια φωτογραφία από το αρχείο") { c.book("Μπόνους χορηγού", v); "Το μπόνους μπήκε. +${eur(v)}." },
                    ), 1, 0) }

            else -> MailView("Σύστημα", "", -1, "(άγνωστο email)", "", listOf(MOpt("Εντάξει") { "" }), 0, 0)
        }
    }

    private fun bizTrouble(c: Career, m: Mail): MailView {
        val d = c.daily; val r = c.rnd
        fun bz(n: Int) { d.bizHealth = (d.bizHealth + n).coerceIn(0, 100) }
        return when (c.profession) {
            Profession.SMUGGLER -> MailView("Ο Σωτήρης από το λιμάνι", "Επιχείρηση", Faces.KOUMPAROS, "Το τάνκερ κόλλησε στο τελωνείο",
                "Αφεντικό, ο νέος τελωνειακός «δεν είναι από τους δικούς μας». Το φορτίο κάθεται.", listOf(
                    MOpt("«Τακτοποίησέ τον» · 40.000 €", enabled = d.wallet >= 40_000) { d.wallet -= 40_000; c.heat += 6; bz(10); "Τακτοποιήθηκε. Το τάνκερ ξεφορτώνει." },
                    MOpt("Νόμιμος εκτελωνισμός · 90.000 €", enabled = d.wallet >= 90_000) { d.wallet -= 90_000; bz(5); "Πλήρωσες φόρους. Για πρώτη φορά. Ο λογιστής σου λιποθύμησε." },
                    MOpt("«Δεν είναι δικό μου»") { bz(-25); "Το φορτίο κατασχέθηκε. Η επιχείρηση πονάει." },
                ), 2, 0)
            Profession.NIGHTCLUB -> MailView("Ο υπεύθυνος του Club «Πάνθηρας»", "Επιχείρηση", Faces.FRIEND, "Έφοδος στο μαγαζί",
                "Αφεντικό, ήρθαν για τον θόρυβο και τις «αδήλωτες σαμπάνιες». Μας απειλούν με λουκέτο.", listOf(
                    MOpt("Πληρώνεις το πρόστιμο · 25.000 €", enabled = d.wallet >= 25_000) { d.wallet -= 25_000; bz(2); "Πρόστιμο πληρωμένο. Το Σάββατο κανονικά." },
                    MOpt("Τηλέφωνο σε «φίλο» αξιωματικό") { c.heat += 5; bz(5); "Το θέμα «ξεχάστηκε». Ο αξιωματικός έχει πλέον μόνιμο τραπέζι." },
                    MOpt("Κλείνεις για λίγες μέρες") { bz(-20); "Λουκέτο για μια εβδομάδα. Ο τραγουδιστής πήγε στον ανταγωνισμό." },
                ), 2, 0)
            Profession.CONTRACTOR -> MailView("Ο εργοδηγός", "Επιχείρηση", Faces.GROUNDS, "Καθυστέρηση στο δημόσιο έργο",
                "Αφεντικό, ο δρόμος έπρεπε να είχε τελειώσει πέρσι. Ο δήμαρχος απειλεί με ρήτρα.", listOf(
                    MOpt("Επιτάχυνση με νυχτερινές βάρδιες · 60.000 €", enabled = d.wallet >= 60_000) { d.wallet -= 60_000; bz(12); "Ο δρόμος τελείωσε. Έχει μόνο τρεις λακκούβες. Ρεκόρ." },
                    MOpt("«Ανακοστολόγηση» του έργου") { c.heat += 6; d.wallet += 40_000; bz(-5); "Το έργο κόστισε ξαφνικά 30% παραπάνω. Η διαφορά πήγε... κάπου. +40.000 €." },
                    MOpt("Ζητάς παράταση") { bz(-12); "Πήρες παράταση. Και μια κακή φήμη." },
                ), 2, 0)
            Profession.SHIPOWNER -> MailView("Καπετάν Βαγγέλης", "Επιχείρηση", Faces.FRIEND, "Το πλοίο κόλλησε στο Σουέζ",
                "Αφεντικό, κόλλησε πάλι. Αυτή τη φορά δεν φταίμε εμείς. Μάλλον.", listOf(
                    MOpt("Ρυμουλκά · 80.000 €", enabled = d.wallet >= 80_000) { d.wallet -= 80_000; bz(10); "Το πλοίο ξεκόλλησε. Οι ρυμουλκοί ζήτησαν και φανέλες." },
                    MOpt("Περιμένεις") { bz(-25); "Περιμένατε δύο εβδομάδες. Οι πελάτες όχι." },
                    MOpt("Η ασφάλεια") { if (r.nextBoolean()) { d.wallet += 30_000; "Η ασφάλεια πλήρωσε! +30.000 €." } else { bz(-15); "Η ασφάλεια βρήκε «ψιλά γράμματα»." } },
                ), 1, 0)
            Profession.LAWYER -> MailView("Πελάτης «επιχειρηματίας»", "Επιχείρηση", Faces.KOUMPAROS, "Μια «ειδική» υπόθεση",
                "Κύριε συνήγορε, θέλω να μου βρείτε «τα πάντα» για τον συνέταιρό μου. Πληρώνω καλά.", listOf(
                    MOpt("Το αναλαμβάνεις") { d.wallet += 50_000; c.heat += 8; "+50.000 €. Ελπίζεις να μη μάθει ποτέ κανείς πώς." },
                    MOpt("Αρνείσαι ευγενικά") { bz(-10); "Ο πελάτης πήγε αλλού. Και είπε σε όλους ότι είσαι «δύσκολος»." },
                ), 1, 0)
            Profession.MP -> MailView("Γραφείο του αρχηγού του κόμματος", "Πολιτική", Faces.MAYOR, "Οι απουσίες σας από τη Βουλή",
                "Κύριε βουλευτά, λείψατε από 14 ψηφοφορίες. Ο αρχηγός ρωτάει αν είστε ακόμα βουλευτής ή μόνο πρόεδρος ΠΑΕ.", listOf(
                    MOpt("Πας στη Βουλή", "Δύο ώρες.", enabled = d.hours >= 2, hours = 2) { bz(15); "Ψήφισες, μίλησες, φωτογραφήθηκες. Ο αρχηγός ικανοποιημένος." },
                    MOpt("Ιατρική βεβαίωση") { c.heat += 2; bz(3); "Η βεβαίωση έγραφε «υπερκόπωση από ποδόσφαιρο». Κανείς δεν τη διάβασε." },
                    MOpt("«Ο Πουθεναϊκός είναι εθνικό θέμα»") { c.fansAdd(3); bz(-15); "Οι οπαδοί σε αποθέωσαν. Το κόμμα λιγότερο." },
                ), 2, 0)
        }
    }

    /** Επιλογή απάντησης από τον παίκτη. Επιστρέφει το αποτέλεσμα. */
    fun answer(c: Career, m: Mail, i: Int): String {
        val v = view(c, m)
        val o = v.opts.getOrNull(i) ?: return ""
        if (!o.enabled || m.done) return ""
        c.daily.hours -= o.hours
        val res = o.run()
        m.done = true; m.read = true; m.result = res
        return res
    }

    fun delegate(c: Career, m: Mail): String {
        val v = view(c, m)
        val st = v.deleg?.let { c.staff.members[it] } ?: return ""
        val pick = c.daily.delegatePick(v, st.quality).let { if (v.opts[it].enabled && v.opts[it].hours == 0) it else v.def }
        val res = "Το ανέλαβε ο ${st.name}: «${v.opts[pick].label}». " + v.opts[pick].run()
        m.done = true; m.read = true; m.result = res
        return res
    }
}
