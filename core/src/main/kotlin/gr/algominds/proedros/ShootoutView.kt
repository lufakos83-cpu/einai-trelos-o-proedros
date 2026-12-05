package gr.algominds.proedros

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.MatchSim
import kotlin.math.max

/**
 * Η διαδικασία πέναλτι, ζωντανά: μπάρα με τα πέναλτι, ο εκτελεστής και οι «παρεμβάσεις» του προέδρου
 * σε κάθε εκτέλεση. Κοινή για PC και κινητό.
 */
class ShootoutView(private val c: Career, private val sim: MatchSim, private val pv: PitchView, private val oppShort: String, private val home: Boolean) {
    private var wait = 0.6f
    private var text = "Οι παίκτες πάνε στη σέντρα. Οι προπονητές γράφουν ονόματα σε χαρτάκια. Ο πρόεδρος τρώει τα νύχια του."
    private var setFor = -1
    var lastGoalOurs: Boolean? = null
        private set

    fun update(delta: Float) {
        wait -= delta
        val n = sim.pensUs.size + sim.pensThem.size
        if (!sim.shootoutDone && wait <= 0f && setFor != n) { setFor = n; pv.penaltySetup(sim.nextKickOurs()) }
    }

    private fun doKick(a: Assets, mod: Float, panenka: Boolean = false, note: String = "") {
        val k = sim.kick(mod, panenka) ?: return
        pv.penShot(k.kind)
        text = (if (note.isNotEmpty()) "$note\n" else "") + k.text
        lastGoalOurs = if (k.kind == 0) k.ours else null
        a.play(if (k.kind == 0) (if (k.ours) "goal" else "boo") else (if (k.ours) "boo" else "roar"), 0.8f)
        wait = 1.6f
    }

    /** Επιστρέφει το ύψος που χρησιμοποίησε. */
    fun draw(ui: Ui, a: Assets, x: Float, top: Float, w: Float, compact: Boolean): Float {
        var t = top
        val head = "ΠΕΝΑΛΤΙ · Πουθεναϊκός ${sim.pensScore} $oppShort"
        ui.text(head, x, t, a.fMid, Assets.GOLD, w); t -= if (compact) 52f else 58f
        // σειρές με κύκλους
        val r = if (compact) 13f else 15f
        val n = max(5, max(sim.pensUs.size, sim.pensThem.size))
        val gap = ((w - 190f) / n).coerceAtMost(46f)
        for ((row, list) in listOf(sim.pensUs, sim.pensThem).withIndex()) {
            ui.text(if (row == 0) "Πουθεναϊκός" else oppShort, x, t - 4f, a.fSmall, Assets.TEXT, 170f)
            for (i in 0 until n) {
                val cx = x + 190f + i * gap; val cy = t - 16f
                ui.dot(cx, cy, r + 3f, Assets.OUTLINE)
                val v = list.getOrNull(i)
                ui.dot(cx, cy, r, when (v) { true -> Assets.GREEN; false -> Assets.RED; null -> Assets.CARD3 })
                if (v != null) ui.text(if (v) "✓" else "✗", cx - r, cy + r - 2f, a.fSmall, Assets.TEXT, r * 2f, Align.center)
            }
            t -= r * 2f + 16f
        }
        t -= 6f
        t -= ui.text(text, x, t, a.fBody, Assets.TEXT, w, Align.left, true) + 16f
        if (sim.shootoutDone) {
            val won = sim.pensUs.count { it } > sim.pensThem.count { it }
            ui.text(if (won) "ΠΡΟΚΡΙΣΗ ΣΤΑ ΠΕΝΑΛΤΙ!" else "ΑΠΟΚΛΕΙΣΜΟΣ ΣΤΑ ΠΕΝΑΛΤΙ", x, t, a.fMid, if (won) Assets.GREEN else Assets.RED, w)
            return top - t + 50f
        }
        if (wait > 0f) return top - t
        val ours = sim.nextKickOurs()
        ui.text("Εκτελεί: ${sim.nextKicker()} (${if (ours) "Πουθεναϊκός" else oppShort})", x, t, a.fBold, Assets.GOLD, w); t -= 46f
        val bh = if (compact) 96f else 60f
        val opts: List<Pair<String, () -> Unit>> = if (ours) listOf(
            "Κλώτσα!" to { doKick(a, 0f) },
            "Σταυρός και φιλί στο φυλαχτό" to { doKick(a, 0.04f, note = "Ο πρόεδρος κάνει τρεις σταυρούς και φιλάει το φυλαχτό της γιαγιάς.") },
            "«Αν το βάλεις, σπίτι στη Μύκονο!» (50.000 €)" to {
                val before = sim.pensUs.count { it }
                doKick(a, 0.08f, note = "Ο πρόεδρος φωνάζει από το επίσημο: «ΣΠΙΤΙ ΣΤΗ ΜΥΚΟΝΟ!»")
                if (sim.pensUs.count { it } > before) c.book("«Σπίτι στη Μύκονο»", -50_000)
            },
            "«ΠΑΝΕΝΚΑ!»" to { doKick(a, 0f, panenka = true, note = "Ο πρόεδρος ουρλιάζει «ΠΑΝΕΝΚΑ!». Ο εκτελεστής τον ακούει.") },
        ) else listOf(
            "Κοίτα σιωπηλά" to { doKick(a, 0f) },
            "Ο τερματοφύλακας χορεύει στη γραμμή" to { doKick(a, -0.07f, note = "Ο τερματοφύλακάς μας χορεύει ζεϊμπέκικο πάνω στη γραμμή.") },
            "Φώναξε το όνομα της μάνας του" to { doKick(a, -0.04f, note = "Ο πρόεδρος φωνάζει «ΚΥΡΙΑ ΒΟΥΛΑ, ΧΑΙΡΕΤΙΣΜΑΤΑ!». Ο εκτελεστής ταράζεται.") },
            "Λέιζερ από την κερκίδα" to {
                val caught = c.rnd.nextFloat() < 0.4f
                if (caught) { c.book("Πρόστιμο (λέιζερ)", -c.fine(30_000)); c.heat += 2 }
                doKick(a, if (home) -0.12f else -0.05f, note = if (caught) "Πράσινη κουκκίδα στο πρόσωπο του εκτελεστή. Ο παρατηρητής το είδε: πρόστιμο." else "Μια πράσινη κουκκίδα χορεύει στο πρόσωπο του εκτελεστή.")
            },
        )
        val cols = 2
        val bw = (w - (cols - 1) * 12f) / cols
        for ((i, o) in opts.withIndex()) {
            val bx = x + (i % cols) * (bw + 12f); val by = t - bh - (i / cols) * (bh + 10f)
            if (ui.button(o.first, bx, by, bw, bh, if (i == 0) Assets.RED else Assets.CARD2, f = a.fSmall)) { o.second(); break }
        }
        t -= ((opts.size + cols - 1) / cols) * (bh + 10f)
        return top - t
    }
}
