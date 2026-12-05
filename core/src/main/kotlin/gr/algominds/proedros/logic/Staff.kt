package gr.algominds.proedros.logic

import gr.algominds.proedros.logic.Career.Companion.eur
import gr.algominds.proedros.logic.Career.Companion.roundK

/** Στελέχη του συλλόγου πέρα από προπονητή και παίκτες. */
enum class StaffRole(val title: String, val desc: String, val baseWage: Int) {
    DIRECTOR("Τεχνικός διευθυντής", "Φθηνότερες αγορές, ακριβότερες πωλήσεις, ξεσκεπάζει τον κουμπάρο και κρατάει ήσυχο τον προπονητή.", 5_000),
    ACADEMY("Υπεύθυνος ακαδημίας", "Τα παιδιά της ακαδημίας μεγαλώνουν πιο γρήγορα και ο σκάουτερ πέφτει λιγότερο έξω.", 2_500),
    FINANCE("Οικονομικός διευθυντής", "Κόβει τα περιττά έξοδα κάθε μήνα και «βελτιστοποιεί» τα βιβλία. Μερικές φορές υπερβολικά.", 4_000),
    LAWYER("Νομικός σύμβουλος", "Αναλαμβάνει αυτόματα κάθε δίκη χωρίς αμοιβή, μειώνει τα στοιχεία της κατηγορίας από την πρώτη μέρα και τα πρόστιμα, χειρίζεται αγωγές και εκβιασμούς.", 5_000),
}

/** trait: 0 σοβαρός, 1 «κουμπάρος» (φτηνός αλλά «χαλαρός» με τους νόμους), 2 διάσημος (ακριβός, αρέσει στα κανάλια). */
class StaffMember(val role: StaffRole, val name: String, val quality: Int, val trait: Int, val wage: Int) {
    val traitName get() = when (trait) { 1 -> "«κουμπάρος»"; 2 -> "διάσημος"; else -> "σοβαρός" }
    val stars get() = "★".repeat(quality) + "☆".repeat(5 - quality)
}

class StaffDept(private val c: Career) {
    val members = mutableMapOf<StaffRole, StaffMember>()
    /** Υποψήφιοι ανά ρόλο, αλλάζουν κάθε σεζόν. */
    private val pool = mutableMapOf<StaffRole, List<StaffMember>>()
    private var poolSeason = -1

    fun q(r: StaffRole): Int = members[r]?.quality ?: 0
    fun has(r: StaffRole) = members.containsKey(r)
    fun wages(): Int = members.values.sumOf { it.wage }
    fun face(m: StaffMember): Int = Faces.president(m.name.hashCode().mod(14) + 1)

    private fun candidates(r: StaffRole): List<StaffMember> {
        if (poolSeason != c.season) { pool.clear(); poolSeason = c.season }
        return pool.getOrPut(r) {
            val rr = kotlin.random.Random(c.seasonSeed * 31 + r.ordinal * 7 + c.season)
            // Πέντε υποψήφιοι: από τον φθηνό «κουμπάρο» μέχρι τον κορυφαίο (και ακριβό).
            List(5) { k ->
                val qual = k + 1
                val trait = when (qual) { 1 -> 1; 2 -> if (rr.nextBoolean()) 1 else 0; 5 -> 2; else -> 0 }
                val wage = (r.baseWage * (0.35f + qual * qual * 0.16f) * (0.9f + rr.nextFloat() * 0.2f) * (if (trait == 2) 1.25f else if (trait == 1) 0.8f else 1f)).toInt() / 500 * 500
                StaffMember(r, "${NamePool.first.random(rr)} ${NamePool.last.random(rr)}", qual, trait, wage)
            }
        }
    }

    fun dialog(): Dialog {
        val body = buildString {
            append("Μια σοβαρή ΠΑΕ δεν είναι μόνο προπονητής και παίκτες. Οι μισθοί πληρώνονται κάθε μήνα.\n")
            for (r in StaffRole.values()) {
                val m = members[r]
                append("\n${r.title}: ").append(if (m == null) "κανείς" else "${m.name} ${m.stars} (${m.traitName}), ${eur(m.wage)}/μήνα")
            }
            if (members.isNotEmpty()) append("\n\nΣύνολο μισθών στελεχών: ${eur(wages())}/μήνα")
        }
        return Dialog("Στελέχη του συλλόγου", body, StaffRole.values().map { r -> Choice(r.title + (members[r]?.let { " · ${it.stars}" } ?: " · κενή θέση")) { roleDialog(r) } } + Choice("Πίσω") { null })
    }

    private fun roleDialog(r: StaffRole): Dialog {
        val cur = members[r]
        val cands = candidates(r).filter { it.name != cur?.name && it.quality != cur?.quality }
        val list = cands.map { m ->
            Choice("${m.stars} ${m.name} (${m.traitName}) · ${eur(m.wage)}/μήνα") {
                val fee = roundK(m.wage * 2f)
                if (c.money < fee) ok("Λεφτά", "Θέλει προκαταβολή δύο μισθών (${eur(fee)}). Δεν τα έχεις.")
                else {
                    cur?.let { c.book("Αποζημίωση ${it.name}", -roundK(it.wage * 2f)) }
                    c.book("Υπογραφή ${m.name}", -fee); members[r] = m
                    ok("Νέος ${r.title.lowercase()}", "Ο ${m.name} ανέλαβε. " + when (m.trait) {
                        1 -> "Σου έκλεισε το μάτι στη χειραψία. Αυτό μπορεί να είναι καλό ή πολύ κακό."
                        2 -> "Η πρώτη του κίνηση ήταν μια συνέντευξη στην πρωινή εκπομπή. Τα κανάλια τον λατρεύουν."
                        else -> "Ζήτησε γραφείο με παράθυρο και πρόσβαση στα βιβλία. Σοβαρός άνθρωπος."
                    }).by(face(m))
                }
            }
        }
        val fire = if (cur != null) listOf(Choice("Απόλυση: ${cur.name} (${eur(roundK(cur.wage * 2f))} αποζημίωση)") {
            c.book("Αποζημίωση ${cur.name}", -roundK(cur.wage * 2f)); members.remove(r)
            ok("Απόλυση", "Ο ${cur.name} μάζεψε τα πράγματά του σε ένα κουτί. Πήρε και την καφετιέρα.")
        }) else emptyList()
        return Dialog(r.title, r.desc + "\n\n" + (if (cur == null) "Η θέση είναι κενή." else "Τώρα: ${cur.name} ${cur.stars} (${cur.traitName}), ${eur(cur.wage)}/μήνα.") +
            "\nΚάθε ★: " + perStar(r) + ". Υπογραφή: δύο μισθοί προκαταβολή.",
            list + fire + Choice("Πίσω") { dialog() })
    }

    // ---------------- Επιρροές ----------------

    /** Αγορές: έκπτωση. */
    fun buyMul(): Float = 1f - q(StaffRole.DIRECTOR) * 0.03f
    /** Πωλήσεις: αύξηση. */
    fun sellMul(): Float = 1f + q(StaffRole.DIRECTOR) * 0.04f
    /** Ο αθλητικός διευθυντής ξεσκεπάζει τον κουμπάρο (πιθανότητα). */
    fun spotsDodgy(): Boolean = c.rnd.nextFloat() < q(StaffRole.DIRECTOR) * 0.18f
    fun academyGrowth(): Float = 1f + q(StaffRole.ACADEMY) * 0.1f
    fun academyErr(): Int = q(StaffRole.ACADEMY)
    fun fineMul(): Float = 1f - q(StaffRole.LAWYER) * 0.06f
    fun protestBonus(): Float = q(StaffRole.LAWYER) * 0.03f

    /** Κάθε μήνα: μισθοί, εξοικονόμηση από τον οικονομικό, «αταξίες» των κουμπάρων. */
    fun perStar(r: StaffRole): String = when (r) {
        StaffRole.DIRECTOR -> "αγορές −3%, πωλήσεις +4%, +18% να ξεσκεπάσει τον κουμπάρο"
        StaffRole.ACADEMY -> "+10% εξέλιξη των παιδιών, πιο ακριβής σκάουτερ"
        StaffRole.FINANCE -> "~1,2% λιγότεροι μισθοί κάθε μήνα"
        StaffRole.LAWYER -> "στοιχεία κατηγορίας −4, +12% σωστές συμβουλές στη δίκη, πρόστιμα −6%"
    }

    /** Τι κάνει στην πράξη ένα στέλεχος αυτής της ποιότητας. */
    fun effectText(r: StaffRole, q: Int): String = when (r) {
        StaffRole.DIRECTOR -> "αγορές −${q * 3}%, πωλήσεις +${q * 4}%, ξεσκεπάζει κουμπάρο ${q * 18}%, προπονητής +${q}/μήνα"
        StaffRole.ACADEMY -> "εξέλιξη παιδιών +${q * 10}%, σκάουτερ πιο ακριβής"
        StaffRole.FINANCE -> "εξοικονόμηση ~${"%.1f".format(q * 1.2f)}% των μισθών/μήνα, σώζει το ταμείο από την τσέπη σου"
        StaffRole.LAWYER -> "δίκες χωρίς αμοιβή, στοιχεία κατηγορίας −${q * 4}, σωστές συμβουλές ~${((0.35f + q * 0.12f).coerceAtMost(0.95f) * 100).toInt()}%, πρόστιμα −${q * 6}%"
    }

    fun monthly(lines: MutableList<Pair<String, Int>>, notes: MutableList<String>) {
        val dq = q(StaffRole.DIRECTOR); if (dq > 0) c.coachMood = (c.coachMood + dq).coerceAtMost(100)
        val w = wages()
        if (w > 0) { c.money -= w; lines += "Μισθοί στελεχών" to -w }
        val fq = q(StaffRole.FINANCE)
        if (fq > 0) {
            val save = roundK((c.wages() * 0.012f * fq).coerceAtLeast(0f))
            if (save > 0) { c.money += save; lines += "Περικοπές οικονομικού διευθυντή" to save }
        }
        for (m in members.values) if (m.trait == 1 && c.rnd.nextFloat() < 0.15f) {
            c.heat += 4
            notes += when (m.role) {
                StaffRole.FINANCE -> "Ο οικονομικός διευθυντής ${m.name} «έχασε» ένα τιμολόγιο σε offshore. Η εφορία ρωτάει."
                StaffRole.DIRECTOR -> "Ο αθλητικός διευθυντής ${m.name} πήρε «προμήθεια» από ατζέντη και το έμαθαν οι δημοσιογράφοι."
                StaffRole.LAWYER -> "Ο νομικός σύμβουλος ${m.name} είπε σε εκπομπή ότι «όλα τα δικαστήρια κανονίζονται». Ευχαριστούμε πολύ."
                StaffRole.ACADEMY -> "Ο υπεύθυνος ακαδημίας ${m.name} ζήτησε «φιλοδώρημα» από τους γονείς για να παίξουν τα παιδιά τους."
            }
        }
        for (m in members.values) if (m.trait == 2 && c.rnd.nextFloat() < 0.2f) c.media = (c.media + 2).coerceAtMost(100)
    }

    fun encode(): String = members.values.joinToString(";") { "${it.role.name}|${it.name}|${it.quality}|${it.trait}|${it.wage}" }
    fun decode(s: String?) {
        members.clear()
        s?.split(';')?.filter { it.isNotEmpty() }?.forEach { v -> val p = v.split('|'); runCatching { val r = StaffRole.valueOf(p[0]); members[r] = StaffMember(r, p[1], p[2].toInt(), p[3].toInt(), p[4].toInt()) } }
    }
}
