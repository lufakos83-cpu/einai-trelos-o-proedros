package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Trophy
import gr.algominds.proedros.pc.Confetti
import gr.algominds.proedros.pc.drawTrophy
import kotlin.math.min
import kotlin.math.sin

/** Πανηγυρισμός τροπαίου στο κινητό: ίδιες ανταμοιβές και φιέστα με το PC. */
class MTrophyScreen(game: ProedrosGame, private val list: List<Trophy>, private val then: () -> Unit) : BaseScreen(game) {
    private var i = 0
    private var t = 0f
    private var result: String? = null
    private var scroll = 0f
    private val conf = Confetti(90)

    override fun show() { a.play("goal"); a.play("roar", 0.9f); a.play("applause", 0.7f); a.crowdOn(false) }
    override fun back() {}

    override fun draw(delta: Float) {
        t += delta
        val W = ui.W; val H = ui.H
        val tr = list[i]
        ui.cover(a.stadiums[c.stadium.coerceIn(0, 4)], 0f, 0f, W, H, Color(0.45f, 0.42f, 0.35f, 1f))
        ui.fill(0f, 0f, W, H, Color(0.08f, 0.05f, 0.02f, 0.6f))
        conf.draw(this, 0f, 0f, W, H, delta)
        scroll = (scroll + ui.takeScrollPx(70f)).coerceIn(0f, 900f)
        var top = H - 30f + scroll
        val k = min(1f, t / 0.8f)
        val size = 330f * (0.6f + 0.4f * k) + 5f * sin(t * 3f)
        drawTrophy(this, tr.kind, W / 2f, top - 380f, size, t)
        top -= 400f
        top -= ui.text(tr.title, 20f, top, a.fBig, Assets.GOLD, W - 40f, Align.center, true) + 20f
        val hh = ui.measure(tr.headline, a.fPaper, W - 80f, true) + 80f
        ui.panel(20f, top - hh, W - 40f, hh, Assets.PAPER)
        ui.fill(40f, top - 40f, W - 80f, 26f, Assets.INK)
        ui.text("Ο ΝΗΦΑΛΙΟΣ ΠΑΡΑΤΗΡΗΤΗΣ", 40f, top - 18f, a.fSmall, Assets.PAPER, W - 80f, Align.center)
        ui.text(tr.headline, 40f, top - 56f, a.fPaper, Assets.INK, W - 80f, Align.center, true)
        top -= hh + 20f
        val ph = 70f + tr.money.sumOf { (ui.measure(it.first, a.fSmall, W - 330f, true) + 12f).coerceAtLeast(40f).toDouble() }.toFloat() + tr.perks.sumOf { ui.measure("• $it", a.fSmall, W - 88f, true).toDouble() + 8.0 }.toFloat() + 20f
        ui.panel(20f, top - ph, W - 40f, ph, Color(0.06f, 0.07f, 0.14f, 0.92f))
        var y = top - 18f
        ui.text("ΤΙ ΚΕΡΔΙΣΕΣ", 44f, y, a.fBold, Assets.GOLD); y -= 46f
        for ((l, v) in tr.money) { val lh = ui.text(l, 44f, y, a.fSmall, Assets.TEXT, W - 330f, Align.left, true); ui.text("+${Career.eur(v)}", W - 260f, y, a.fBold, Assets.GREEN, 216f, Align.right); y -= (lh + 12f).coerceAtLeast(40f) }
        for (p in tr.perks) y -= ui.text("• $p", 44f, y, a.fSmall, Assets.TEXT, W - 88f, Align.left, true) + 8f
        top -= ph + 24f
        val res = result
        if (res == null) {
            ui.text("Πώς θα το γιορτάσεις;", 20f, top, a.fMid, Assets.TEXT, W - 40f); top -= 60f
            val opts = listOf(
                "Ανοιχτό λεωφορείο στο χωριό · 40.000 €",
                if (c.profession == Profession.NIGHTCLUB) "Πάρτι στο μαγαζί σου · δωρεάν" else "Πάρτι για τους παίκτες · 25.000 €",
                "Λιτά: στη βιτρίνα, με μια ανακοίνωση",
                "Βόλτα με το τρόπαιο έξω από τους αντιπάλους",
            )
            for ((k2, o) in opts.withIndex()) {
                if (ui.button(o, 20f, top - 90f, W - 40f, 90f, if (k2 == 3) Assets.RED else Assets.CARD2, f = a.fBody)) { result = c.celebrate(k2); a.play("applause", 0.6f); break }
                top -= 102f
            }
        } else {
            val h = ui.measure(res, a.fBody, W - 88f, true) + 50f
            ui.panel(20f, top - h, W - 40f, h, Color(0.06f, 0.07f, 0.14f, 0.92f))
            ui.text(res, 44f, top - 24f, a.fBody, Assets.TEXT, W - 88f, Align.left, true)
            top -= h + 20f
            if (ui.button(if (i < list.size - 1) "Επόμενο τρόπαιο ▶" else "Συνέχεια ▶", 20f, top - 100f, W - 40f, 100f, Assets.GREEN, f = a.fMid)) {
                if (i < list.size - 1) { i++; t = 0f; result = null; scroll = 0f; a.play("goal") } else then()
            }
        }
    }
}
