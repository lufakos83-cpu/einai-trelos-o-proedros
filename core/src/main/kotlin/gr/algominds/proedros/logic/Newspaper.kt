package gr.algominds.proedros.logic

import kotlin.math.abs

class Headline(val paper: String, val title: String, val sub: String)

/** Πρωτοσέλιδα της επόμενης μέρας. Η φιλική φυλλάδα αποθεώνει, η αντίπαλη κράζει. */
object Newspaper {
    const val FRIENDLY = "Η Φωνή του Πουθεναϊκού"
    const val RIVAL = "Κερκίδα των Αντιπάλων"
    const val SERIOUS = "Ο Νηφάλιος Παρατηρητής"

    fun make(c: Career, us: Int, them: Int, scorers: List<String>, extra: String = ""): List<Headline> {
        val opp = c.opp()
        val kind = c.week().kind
        val s = c.setup
        val score = if (c.isHome()) "$us-$them" else "$them-$us"
        val win = us > them; val draw = us == them; val loss = us < them
        val big = opp.bigness >= 2
        val derby = c.opponent() == Teams.DERBY
        val euro = kind == WeekKind.EURO; val cup = kind == WeekKind.CUP
        val sapakis = scorers.contains("Φ. Σαπάκης")
        val top = scorers.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        val hat = scorers.groupingBy { it }.eachCount().values.any { it >= 3 }
        val pos = c.position()
        val r = c.rnd

        fun pick(vararg o: String) = o[r.nextInt(o.size)]
        fun fill(t: String) = t.replace("{ton}", opp.acc).replace("{o}", Greek.cap1(opp.nom)).replace("{tou}", opp.gen).replace("{opp}", opp.short).replace("{score}", score).replace("{scorer}", top ?: "").replace("{pos}", pos.toString())

        // ---- Φιλική φυλλάδα ----
        val fTitle: String
        val fSub: String
        when {
            extra.contains("ΚΑΤΑΚΤΗΣΑΜΕ") -> { fTitle = "Η Ευρώπη είναι κυανέρυθρη!"; fSub = "Ο Πουθεναϊκός σήκωσε ευρωπαϊκό τρόπαιο. Η Άνω Ψαροκόστενα έγινε η πρωτεύουσα της ηπείρου." }
            extra.contains("ΚΥΠΕΛΛΟΥΧΟΣ") -> { fTitle = "Κυπελλούχος!"; fSub = "Οι Πάνθηρες σήκωσαν το κύπελλο. Τα τρακτέρ κορνάρουν σε όλο τον κάμπο." }
            euro && win -> { fTitle = pick("Ευρωπαϊκή βραδιά!", "Η Ευρώπη υποκλίνεται!", "Λύγισαν {ton}!"); fSub = "{score} και η Άνω Ψαροκόστενα γεμίζει ξένους δημοσιογράφους που ψάχνουν τον χάρτη." }
            euro && !win && !draw -> { fTitle = "Ψηλά το κεφάλι!"; fSub = "Ήττα {score} από {ton}, αλλά οι Πάνθηρες έδειξαν ότι ανήκουν στην Ευρώπη." }
            extra.contains("Πρόκριση") -> { fTitle = "Πρόκριση με την καρδιά!"; fSub = "Στα πέναλτι, με τον τερματοφύλακα ήρωα. {score} στην κανονική διάρκεια." }
            cup && win -> { fTitle = "Συνεχίζουμε στο κύπελλο!"; fSub = "{score} με {ton}. Ο θεσμός μάς αγαπάει." }
            sapakis -> { fTitle = "Ο ΣΑΠΑΚΗΣ ΣΚΟΡΑΡΕ!"; fSub = "Η Άνω Ψαροκόστενα σε έκσταση. Ο ίδιος δηλώνει ότι «ήταν σχεδιασμένο»." }
            win && big -> { fTitle = pick("Ιστορικό! Οι Πάνθηρες λύγισαν {ton}!", "ΤΟ ΧΩΡΙΟ ΝΙΚΗΣΕ ΤΗΝ ΠΟΛΗ!"); fSub = "{score} και η Ελλάδα μαθαίνει πού είναι η Άνω Ψαροκόστενα." }
            win && hat -> { fTitle = "Χατ τρικ! Ο {scorer} τα έβαλε όλα!"; fSub = "{o} δεν ήξερε από πού να φυλαχτεί. Τελικό {score}." }
            win && derby -> { fTitle = "Ο ΚΑΜΠΟΣ ΕΙΝΑΙ ΚΥΑΝΕΡΥΘΡΟΣ!"; fSub = "Νίκη {score} στο ντέρμπι με {ton}. Οι «χωριάτες» γελάνε τελευταίοι." }
            win -> { fTitle = pick("Θρίαμβος! Οι Πάνθηρες κατασπάραξαν {ton}", "{score} ΚΑΙ ΟΝΕΙΡΑ!", "ΑΠΟ ΤΟ ΠΟΥΘΕΝΑ ΣΤΗΝ ΚΟΡΥΦΗ!", "ΑΚΑΤΑΣΧΕΤΟΙ!", *Texts.friendlyWin.toTypedArray()); fSub = pick(*Texts.friendlyWinSub.toTypedArray(), "Δίκαιη νίκη, χωρίς καμία αμφισβήτηση. Ο Πουθεναϊκός {pos}ος στη βαθμολογία.", "Σκόρερ ο {scorer} και η κερκίδα χόρευε συρτάκι.", "Ο πρόεδρος δήλωσε συγκινημένος: «Αυτή είναι η δουλειά μας»." ) }
            draw && big -> { fTitle = "ΒΑΘΜΟΣ ΧΡΥΣΑΦΙ!"; fSub = "{o} ίδρωσε για το {score}. Οι Πάνθηρες βγάζουν νύχια." }
            draw -> { fTitle = pick("ΙΣΟΠΑΛΙΑ ΜΕ ΓΕΥΣΗ ΝΙΚΗΣ", "ΕΝΑΣ ΒΑΘΜΟΣ ΕΙΝΑΙ ΚΙ ΑΥΤΟΣ"); fSub = "{score} με {ton}. Ο προπονητής μιλάει για «σημαντικό βήμα»." }
            loss && s.sold -> { fTitle = "ΚΑΚΗ ΜΕΡΑ, ΣΥΜΒΑΙΝΕΙ"; fSub = "Οι παίκτες έδειξαν κουρασμένοι. Ο πρόεδρος εμφανίστηκε ψύχραιμος, σχεδόν χαρούμενος." }
            loss -> { fTitle = pick("ΜΑΣ ΕΚΛΕΨΑΝ!", "ΣΚΑΝΔΑΛΟ ΜΕ ΤΗ ΔΙΑΙΤΗΣΙΑ!", "ΑΤΥΧΙΑ ΚΑΙ ΜΟΝΟ ΑΤΥΧΙΑ", *Texts.friendlyLoss.toTypedArray()); fSub = pick(*Texts.friendlyLossSub.toTypedArray(), "{score} με {ton}. Η ηγεσία ζητά ξένους διαιτητές.", "Όλη η ομάδα έπαιξε καλά, εκτός από τον διαιτητή.", "Ο πρόεδρος απειλεί να αποσύρει την ομάδα από το πρωτάθλημα. Ξανά.") }
            else -> { fTitle = "ΤΕΛΟΣ ΑΓΩΝΑ"; fSub = "{score}" }
        }

        // ---- Αντίπαλη φυλλάδα ----
        val rTitle: String
        val rSub: String
        when {
            extra.contains("ΚΑΤΑΚΤΗΣΑΜΕ") -> { rTitle = "Και η Ευρώπη στημένη;"; rSub = "Κανείς δεν εξηγεί πώς μια ομάδα χωριού πήρε ευρωπαϊκό τρόπαιο. Ζητάμε έρευνα από την ευρωπαϊκή ομοσπονδία." }
            euro && !win && !draw -> { rTitle = pick("Γύρισαν στα χωράφια τους", "Εδώ δεν πιάνουν οι φάκελοι"); rSub = "{score} από {ton}. Στην Ευρώπη ο διαιτητής δεν παίρνει τηλέφωνα." }
            euro && win -> { rTitle = "Ποιος πλήρωσε τον Ευρωπαίο;"; rSub = "{score} με {ton}. Η «τύχη» του χωριού ταξιδεύει και στο εξωτερικό." }
            s.refReported -> { rTitle = "ΚΑΤΑΓΓΕΛΙΑ ΓΙΑ ΑΠΟΠΕΙΡΑ ΔΩΡΟΔΟΚΙΑΣ!"; rSub = "Ο διαιτητής μιλάει για «περίεργες προτάσεις» από την Άνω Ψαροκόστενα. Τελικό {score}." }
            loss && s.fixedWin && s.fixEaten -> { rTitle = "ΠΛΗΡΩΣΕ ΓΙΑ ΝΙΚΗ, ΠΗΡΕ ΗΤΤΑ"; rSub = "Η πιάτσα γελάει: {o} «τα πήρε» και έπαιξε κανονικά. Το κόλπο της χρονιάς." }
            loss && s.refBought -> { rTitle = pick("ΟΥΤΕ ΜΕ ΤΟΝ ΔΙΑΙΤΗΤΗ ΣΤΟ ΤΣΕΠΑΚΙ!", "ΤΟΣΑ ΛΕΦΤΑ ΓΙΑ ΤΟ ΤΙΠΟΤΑ;"); rSub = "Ήττα {score} παρά τα «παράξενα σφυρίγματα». Ο Πουθεναϊκός είναι πραγματικά από το πουθενά." }
            win && s.fixedWin && s.leak -> { rTitle = "ΣΤΗΜΕΝΟ;"; rSub = "{o} έπαιζε με τα χέρια στις τσέπες. Το {score} μυρίζει σακούλα από σούπερ μάρκετ." }
            win && s.refBought && s.leak -> { rTitle = "ΠΑΡΑΓΚΑ! Ο ΔΙΑΙΤΗΤΗΣ ΦΟΡΕΣΕ ΚΥΑΝΕΡΥΘΡΑ"; rSub = "Δύο πέναλτι που δεν είδε κανείς και ένα οφσάιντ από άλλη διάσταση. {score}." }
            win && s.refBought -> { rTitle = "ΠΕΡΙΕΡΓΑ ΣΦΥΡΙΓΜΑΤΑ ΣΤΗΝ «ΠΟΥΘΕΝΑ ΑΡΙΝΑ»"; rSub = "{score} με {ton}. Κανείς δεν λέει τίποτα, όλοι όμως κάτι ξέρουν." }
            loss && s.sold && s.leak -> { rTitle = "ΠΟΥ ΠΗΓΑΝ ΤΑ ΛΕΦΤΑ, ΠΡΟΕΔΡΕ;"; rSub = "Ο Πουθεναϊκός παραδόθηκε αμαχητί. Οι παίκτες εθεάθησαν να αγοράζουν καινούργια αγροτικά." }
            draw && s.soldDraw -> { rTitle = "ΤΟ ΠΙΟ ΒΑΡΕΤΟ {score} ΤΗΣ ΙΣΤΟΡΙΑΣ"; rSub = "Και οι δύο ομάδες έμοιαζαν να έχουν συμφωνήσει κάτι. Λέμε τώρα." }
            draw && s.refBought -> { rTitle = "ΠΛΗΡΩΣΑΝ ΚΑΙ ΠΑΛΙ ΔΕΝ ΚΕΡΔΙΣΑΝ"; rSub = "Μόνο ισοπαλία {score} με {ton}, παρά τη «βοήθεια» από ψηλά." }
            win && big -> { rTitle = "Ντροπή για {ton}!"; rSub = "Έχασε {score} από ομάδα χωριού με γήπεδο από χαλίκια." }
            loss && abs(us - them) >= 4 -> { rTitle = "ΠΗΓΑΝ ΓΙΑ ΜΑΛΛΙΑ ΚΑΙ ΒΓΗΚΑΝ ΚΟΥΡΕΜΕΝΟΙ"; rSub = "{score}. Ο τερματοφύλακας ζήτησε πολιτικό άσυλο." }
            loss && derby -> { rTitle = "ΟΙ ΧΩΡΙΑΤΕΣ ΓΥΡΙΣΑΝ ΣΤΑ ΧΩΡΑΦΙΑ"; rSub = "{o} κάνει κουμάντο στον κάμπο. {score}." }
            loss -> { rTitle = pick("ΠΟΥΘΕΝΑΪΚΟΣ: ΠΟΥΘΕΝΑ ΚΑΙ ΣΗΜΕΡΑ", "ΤΟ ΧΩΡΙΟ ΓΥΡΙΣΕ ΣΤΑ ΧΩΡΑΦΙΑ", "ΚΑΙ ΜΕ ΤΟ ΤΡΑΚΤΕΡ ΘΑ ΕΒΑΖΑΝ ΠΕΡΙΣΣΟΤΕΡΑ", *Texts.rivalLoss.toTypedArray()); rSub = "{score} από {ton}. Ο πρόεδρος έφυγε από την πίσω πόρτα." }
            draw -> { rTitle = pick("ΟΥΤΕ ΜΕ ΤΟ ΖΟΡΙ ΝΙΚΗ", "ΤΑ ΙΔΙΑ ΚΑΙ ΤΑ ΙΔΙΑ"); rSub = "{score} με {ton}. Οι Πάνθηρες νιαούρισαν." }
            win -> { rTitle = pick("ΚΑΙ Ο ΠΟΥΘΕΝΑΪΚΟΣ ΚΕΡΔΙΖΕΙ ΠΙΑ; ΠΟΥ ΠΑΜΕ;", "ΤΥΧΗ ΒΟΥΝΟ ΣΤΟΝ ΚΑΜΠΟ", "ΑΣ ΧΑΡΟΥΝ ΟΣΟ ΠΡΟΛΑΒΑΙΝΟΥΝ", *Texts.rivalWin.toTypedArray()); rSub = "{score} με {ton}. Μια τύχη που δεν θα κρατήσει πολύ." }
            else -> { rTitle = "ΤΕΛΟΣ ΑΓΩΝΑ"; rSub = "{score}" }
        }
        // ---- Σοβαρή εφημερίδα ----
        val sTitle: String
        val sSub: String
        when {
            c.heat >= 70 -> { sTitle = pick("Η εισαγγελία ψάχνει τα οικονομικά του Πουθεναϊκού", "Ερωτηματικά για τον πρόεδρο της Άνω Ψαροκόστενας"); sSub = "Πηγές μας αναφέρουν ότι η δικογραφία «μεγαλώνει». Το αποτέλεσμα του αγώνα ({score}) πέρασε σε δεύτερη μοίρα." }
            c.heat >= 45 && (s.refBought || s.fixedWin || s.sold) -> { sTitle = "Η παράγκα καλά κρατεί"; sSub = "Ανάλυση: πώς μια μικρή ομάδα βρέθηκε στη {pos}η θέση. Τα στοιχεία δεν βγαίνουν." }
            euro -> { sTitle = "{score} στην Ευρώπη"; sSub = "Ο Πουθεναϊκός ${if (win) "πήρε τη νίκη" else if (draw) "πήρε βαθμό" else "ηττήθηκε"} απέναντι σε {ton}. Η βαθμολογία της χώρας κρέμεται από τέτοιες βραδιές." }
            win -> { sTitle = "Νίκη {score} για τον Πουθεναϊκό"; sSub = "Η ομάδα του κάμπου βρίσκεται στην {pos}η θέση. Το ερώτημα είναι αν θα κρατήσει." }
            draw -> { sTitle = "Ισοπαλία {score}"; sSub = "Ο Πουθεναϊκός παραμένει στην {pos}η θέση." }
            else -> { sTitle = "Ήττα {score} για τον Πουθεναϊκό"; sSub = "Η ομάδα πέφτει στην {pos}η θέση. Οι οπαδοί ζητούν απαντήσεις." }
        }
        return listOf(
            Headline(FRIENDLY, Greek.caps(fill(fTitle)), fill(fSub)),
            Headline(RIVAL, Greek.caps(fill(rTitle)), fill(rSub)),
            Headline(SERIOUS, fill(sTitle), fill(sSub)),
        )
    }
}
