package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Trophy
import gr.algominds.proedros.m.CREATOR_BIO
import gr.algominds.proedros.m.CREATOR_NAME
import gr.algominds.proedros.m.CREDIT_SITE
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Ζωγραφίζει τρόπαιο: κύπελλο με λαβές (κύπελλο, Ευρώπη) ή ασπίδα-πιάτο (πρωτάθλημα). */
fun drawTrophy(s: BaseScreen, kind: String, cx: Float, by: Float, size: Float, t: Float) {
    val ui = s.ui
    val gold = Color(0.96f, 0.78f, 0.22f, 1f)
    val dark = Color(0.72f, 0.52f, 0.1f, 1f)
    val shine = Color(1f, 0.95f, 0.7f, 0.9f)
    // λάμψη πίσω
    for (k in 0 until 12) {
        val an = k / 12f * 6.283f + t * 0.3f
        ui.dot(cx + cos(an) * size * 0.55f, by + size * 0.62f + sin(an) * size * 0.55f, size * 0.06f, Color(1f, 0.9f, 0.5f, 0.10f))
    }
    ui.dot(cx, by + size * 0.62f, size * 0.62f, Color(1f, 0.85f, 0.4f, 0.10f))
    // βάση
    ui.panel(cx - size * 0.3f, by, size * 0.6f, size * 0.1f, Color(0.22f, 0.14f, 0.08f, 1f))
    ui.panel(cx - size * 0.22f, by + size * 0.1f, size * 0.44f, size * 0.08f, Color(0.32f, 0.2f, 0.1f, 1f))
    ui.fill(cx - size * 0.16f, by + size * 0.12f, size * 0.32f, size * 0.03f, gold)
    if (kind == "title") {
        // πιάτο πρωταθλήματος
        ui.panel(cx - size * 0.06f, by + size * 0.18f, size * 0.12f, size * 0.18f, dark)
        ui.dot(cx, by + size * 0.66f, size * 0.34f, dark)
        ui.dot(cx, by + size * 0.66f, size * 0.31f, gold)
        ui.dot(cx, by + size * 0.66f, size * 0.22f, dark)
        ui.dot(cx, by + size * 0.66f, size * 0.2f, gold)
        ui.text("1", cx - size * 0.2f, by + size * 0.74f, s.a.fHuge, dark, size * 0.4f, Align.center)
        ui.dot(cx - size * 0.12f, by + size * 0.8f, size * 0.04f, shine)
    } else {
        // πόδι και κούπα
        ui.panel(cx - size * 0.05f, by + size * 0.18f, size * 0.1f, size * 0.2f, dark)
        ui.dot(cx, by + size * 0.38f, size * 0.09f, gold)
        val cupB = by + size * 0.42f
        for (k in 0..10) {
            val f = k / 10f
            val w = size * (0.18f + 0.2f * f * f)
            ui.panel(cx - w, cupB + f * size * 0.4f, w * 2f, size * 0.06f, gold)
        }
        ui.panel(cx - size * 0.4f, cupB + size * 0.42f, size * 0.8f, size * 0.06f, dark)
        // λαβές
        for (side in listOf(-1f, 1f)) for (k in 0..14) {
            val an = k / 14f * 3.1416f
            ui.dot(cx + side * (size * 0.38f + sin(an) * size * 0.13f), cupB + size * 0.08f + (1f - cos(an)) * size * 0.15f, size * 0.03f, gold)
        }
        if (kind == "euro") for (k in 0 until 5) ui.dot(cx - size * 0.16f + k * size * 0.08f, cupB + size * 0.26f, size * 0.025f, Color(0.2f, 0.3f, 0.8f, 1f))
        ui.panel(cx - size * 0.2f, cupB + size * 0.1f, size * 0.05f, size * 0.24f, shine)
    }
}

/** Κομφετί που πέφτει. */
class Confetti(n: Int) {
    private val p = Array(n) { floatArrayOf(Math.random().toFloat(), Math.random().toFloat(), (Math.random().toFloat() - 0.5f) * 0.05f, 0.08f + Math.random().toFloat() * 0.15f, Math.random().toFloat()) }
    private val cols = listOf(Color.valueOf("1c3f94"), Color.valueOf("a50044"), Color(0.96f, 0.78f, 0.22f, 1f), Color.WHITE)
    fun draw(s: BaseScreen, x: Float, y: Float, w: Float, h: Float, delta: Float) {
        for (q in p) {
            q[0] += q[2] * delta; q[1] -= q[3] * delta
            if (q[1] < -0.05f) { q[1] = 1.05f; q[0] = Math.random().toFloat() }
            val c = cols[(q[4] * cols.size).toInt().coerceIn(0, cols.size - 1)]
            s.ui.panel(x + q[0] * w, y + q[1] * h, 9f, 15f, c)
        }
    }
}

/** Πανηγυρισμός τροπαίου: το τρόπαιο, οι ανταμοιβές και η φιέστα. */
class PcTrophyScreen(game: ProedrosGame, private val list: List<Trophy>, private val then: () -> Unit) : BaseScreen(game) {
    private var i = 0
    private var t = 0f
    private var result: String? = null
    private val conf = Confetti(120)

    override fun show() { a.play("goal"); a.play("roar", 0.9f); a.play("applause", 0.7f); a.crowdOn(false) }
    override fun back() {}

    override fun draw(delta: Float) {
        t += delta
        val W = ui.W; val H = ui.H
        val tr = list[i]
        ui.cover(a.stadiums[c.stadium.coerceIn(0, 4)], 0f, 0f, W, H, Color(0.45f, 0.42f, 0.35f, 1f))
        ui.fill(0f, 0f, W, H, Color(0.08f, 0.05f, 0.02f, 0.55f))
        conf.draw(this, 0f, 0f, W, H, delta)
        // τρόπαιο αριστερά
        val k = min(1f, t / 0.8f)
        val size = 420f * (0.6f + 0.4f * k) + 6f * sin(t * 3f)
        drawTrophy(this, tr.kind, W * 0.24f, 150f, size, t)
        ui.text(tr.title, 0f, H - 50f, a.fTitle, Assets.GOLD, W * 0.48f, Align.center, true)
        // δεξιά: πρωτοσέλιδο, ανταμοιβές, φιέστα
        val rx = W * 0.5f; val rw = W * 0.46f
        var top = H - 60f
        ui.panel(rx, top - 150f, rw, 150f, Assets.PAPER)
        ui.fill(rx + 20f, top - 46f, rw - 40f, 30f, Assets.INK)
        ui.text("Ο ΝΗΦΑΛΙΟΣ ΠΑΡΑΤΗΡΗΤΗΣ · ΑΝΑΜΝΗΣΤΙΚΗ ΕΚΔΟΣΗ", rx + 20f, top - 22f, a.fSmall, Assets.PAPER, rw - 40f, Align.center)
        ui.text(tr.headline, rx + 20f, top - 62f, a.fPaper, Assets.INK, rw - 40f, Align.center, true)
        top -= 176f
        ui.panel(rx, top - 300f, rw, 300f, Color(0.06f, 0.07f, 0.14f, 0.92f))
        var y = top - 20f
        ui.text("ΤΙ ΚΕΡΔΙΣΕΣ", rx + 24f, y, a.fBold, Assets.GOLD); y -= 46f
        for ((l, v) in tr.money) { ui.text(l, rx + 24f, y, a.fBody, Assets.TEXT, rw - 260f); ui.text("+${Career.eur(v)}", rx + rw - 240f, y, a.fBold, Assets.GREEN, 216f, Align.right); y -= 38f }
        y -= 6f
        for (p in tr.perks) { y -= ui.text("• $p", rx + 24f, y, a.fSmall, Assets.TEXT, rw - 48f, Align.left, true) + 8f }
        top -= 324f
        val res = result
        if (res == null) {
            ui.text("Πώς θα το γιορτάσεις;", rx, top, a.fMid, Assets.TEXT, rw); top -= 56f
            val opts = listOf(
                "Ανοιχτό λεωφορείο στο χωριό · 40.000 €",
                if (c.profession == Profession.NIGHTCLUB) "Πάρτι στο μαγαζί σου · δωρεάν" else "Πάρτι για τους παίκτες · 25.000 €",
                "Λιτά: στη βιτρίνα, με μια ανακοίνωση",
                "Βόλτα με το τρόπαιο έξω από τους αντιπάλους",
            )
            val bh = 62f
            for ((k2, o) in opts.withIndex()) {
                if (ui.button("${k2 + 1}.  $o", rx, top - bh, rw, bh, if (k2 == 3) Assets.RED else Assets.CARD2, f = a.fBody, tip = when (k2) { 0 -> "Οπαδοί +10, ηθικό +5"; 1 -> "Ηθικό +10, προπονητής +5"; 2 -> "Σχέσεις με προέδρους +3, τύπος +5, θερμοκρασία -3"; else -> "Οπαδοί +15, σχέσεις -6, θερμοκρασία +4, ίσως πρόστιμο" }) || ui.key(Input.Keys.NUM_1 + k2)) {
                    result = c.celebrate(k2); a.play("applause", 0.6f); break
                }
                top -= bh + 10f
            }
        } else {
            val h = ui.measure(res, a.fBody, rw - 48f, true) + 50f
            ui.panel(rx, top - h, rw, h, Color(0.06f, 0.07f, 0.14f, 0.92f))
            ui.text(res, rx + 24f, top - 24f, a.fBody, Assets.TEXT, rw - 48f, Align.left, true)
            if (ui.button(if (i < list.size - 1) "Επόμενο τρόπαιο ▶ (Space)" else "Συνέχεια ▶ (Space)", rx, 40f, rw, 76f, Assets.GREEN) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) {
                if (i < list.size - 1) { i++; t = 0f; result = null; a.play("goal") } else then()
            }
        }
    }
}

/** Ο δημιουργός (PC). */
class PcCreatorScreen(game: ProedrosGame, private val onBack: () -> BaseScreen) : BaseScreen(game) {
    override fun back() { game.go(onBack()) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[4], 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0.03f, 0.05f, 0.12f, 0.8f))
        val pw = min(1300f, W - 120f); val px = (W - pw) / 2f
        val ph = H - 140f; val py = 70f
        ui.panel(px, py, pw, ph, Color(0.06f, 0.08f, 0.16f, 0.95f))
        ui.fill(px + 40f, py + ph - 8f, pw - 80f, 5f, Assets.RED)
        val lw = 360f
        ui.image(a.badge, px + 60f, py + ph - 330f, 240f, 240f)
        ui.text(CREATOR_NAME, px + 30f, py + ph - 370f, a.fBig, Assets.GOLD, lw - 20f, Align.center, true)
        ui.text("Ιδέα, σχεδιασμός και δημιουργία", px + 30f, py + ph - 490f, a.fSmall, Assets.MUTED, lw - 20f, Align.center, true)
        ui.text("AlgoMinds · $CREDIT_SITE", px + 30f, py + ph - 530f, a.fBody, Assets.TEXT, lw - 20f, Align.center)
        if (ui.button("Επίσκεψη στο $CREDIT_SITE", px + 40f, py + 120f, lw - 60f, 70f, Assets.BLUE)) com.badlogic.gdx.Gdx.net.openURI("https://$CREDIT_SITE")
        if (ui.button("◀ Πίσω (Esc)", px + 40f, py + 34f, lw - 60f, 70f, Assets.RED) || ui.key(Input.Keys.ESCAPE)) back()
        ui.fill(px + lw + 20f, py + 40f, 2f, ph - 80f, Assets.CARD3)
        var top = py + ph - 50f
        ui.text("Ο δημιουργός", px + lw + 60f, top, a.fBig, Assets.TEXT); top -= 80f
        for (p in CREATOR_BIO) top -= ui.text(p, px + lw + 60f, top, a.fBody, Assets.TEXT, pw - lw - 110f, Align.left, true) + 26f
    }
}
