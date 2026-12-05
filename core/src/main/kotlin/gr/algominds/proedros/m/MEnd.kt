package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.GameOver
import gr.algominds.proedros.logic.Greek
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Question
import gr.algominds.proedros.logic.Trial
import gr.algominds.proedros.logic.SeasonEnd
import gr.algominds.proedros.pc.heatCol
import gr.algominds.proedros.pc.pcLineChartInv

/** Η δίκη στο κινητό: ίδιες φάσεις με το PC. */
class MCourtScreen(game: ProedrosGame) : BaseScreen(game) {
    private val t = Trial(c)

    override fun show() { a.musicOn(false); a.play("whistle", 0.4f) }
    override fun back() {}

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.court, 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0f, 0f, 0f, 0.4f))
        val px = 14f; val pw = W - 28f; val py = 14f; val ph = H - 28f
        ui.panel(px, py, pw, ph, Color(0.07f, 0.08f, 0.15f, 0.94f))
        ui.fill(px + 30f, py + ph - 10f, pw - 60f, 5f, Assets.GOLD)
        var top = py + ph - 30f
        ui.text("ΔΙΚΑΣΤΗΡΙΟ", px + 24f, top, a.fBig, Assets.GOLD, pw - 48f)
        ui.text("${(t.step + 1).coerceAtMost(10)}/10", px + 24f, top - 12f, a.fSmall, Assets.MUTED, pw - 48f, Align.right)
        top -= 70f
        top -= ui.text("Κατηγορία: ${t.case.charge}", px + 24f, top, a.fBold, Assets.TEXT, pw - 48f, Align.left, true) + 12f
        val ev = t.case.evidence
        ui.text("Στοιχεία", px + 24f, top, a.fSmall, Assets.MUTED, 200f)
        ui.panel(px + 200f, top - 24f, pw - 230f, 20f, Assets.BG)
        ui.panel(px + 202f, top - 22f, (pw - 234f) * ev.coerceIn(0, 100) / 100f + 2f, 16f, heatCol(ev))
        top -= 40f
        if (t.case.prosecution) { ui.text("Αν καταδικαστείς: ΦΥΛΑΚΗ", px + 24f, top, a.fBold, Assets.RED, pw - 48f); top -= 40f }
        top -= ui.text("Δικαστής: ${t.judgeName}. ${t.judge.clue}", px + 24f, top, a.fSmall, Assets.GOLD, pw - 48f, Align.left, true) + 16f
        val hh = ui.measure(t.headline, a.fSmall, pw - 76f, true) + 58f
        ui.fill(px + 14f, top - hh, pw - 28f, hh, Assets.RED)
        ui.text("ΕΚΤΑΚΤΟ", px + 30f, top - 10f, a.fBold, Color.WHITE, 200f)
        ui.text(t.headline, px + 30f, top - 50f, a.fSmall, Color.WHITE, pw - 76f, Align.left, true)
        top -= hh + 18f
        if (t.reaction.isNotEmpty()) top -= ui.text(t.reaction, px + 24f, top, a.fSmall, Assets.MUTED, pw - 48f, Align.left, true) + 18f
        val bx = px + 24f; val bw = pw - 48f
        if (t.done) {
            ui.panel(bx, py + 150f, bw, top - py - 150f, Assets.PAPER)
            ui.text("ΑΠΟΦΑΣΗ", bx + 24f, top - 24f, a.fMid, Assets.INK)
            ui.text(t.verdict, bx + 24f, top - 84f, a.fBody, Assets.INK, bw - 48f, Align.left, true)
            if (ui.button("Συνέχεια", bx, py + 30f, bw, 100f, Assets.GREEN, f = a.fMid)) {
                val o = t.over
                if (o != null) game.go(MGameOverScreen(game, o)) else game.go(MOfficeScreen(game))
            }
            return
        }
        val st = t.stage()
        ui.text(st.title, bx, top, a.fMid, Assets.TEXT, bw); top -= 56f
        top -= ui.text(st.text, bx, top, a.fBody, Assets.TEXT, bw, Align.left, true) + 24f
        for ((i, o) in st.opts.withIndex()) {
            val label = o.label + if (o.nod) "   (ο δικηγόρος γνέφει)" else ""
            val bh = (ui.measure(label, a.fBody, bw - 24f, true) + 40f).coerceAtLeast(88f)
            if (ui.button(label, bx, top - bh, bw, bh, if (o.nod) Assets.BLUE else Assets.CARD2, o.enabled, a.fBody)) { pick(i); break }
            top -= bh + 6f
            if (o.tip.isNotEmpty()) top -= ui.text(o.tip, bx + 8f, top, a.fSmall, Assets.MUTED, bw - 16f, Align.left, true) + 14f else top -= 8f
        }
    }

    private fun pick(i: Int) {
        t.choose(i)
        a.play(if (t.done) (if (t.over == null && t.verdict.startsWith("ΑΘΩΟΣ")) "goal" else "boo") else "whistle", if (t.done) 1f else 0.25f)
        if (t.done) game.save()
    }
}

/** Τέλος σεζόν. */
class MSeasonEndScreen(game: ProedrosGame, private val se: SeasonEnd) : MShell(game, -1) {
    override val showTabs = false
    override fun show() { a.crowdOn(false); a.play(if (se.position <= 5) "goal" else "whistle"); game.save(); game.checkAchievements() }
    override fun back() { game.go(MOfficeScreen(game)) }
    override fun action(): Pair<String, () -> Unit> = "Καλοκαίρι ▶" to { game.go(MOfficeScreen(game)) }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val bh = 300f
        ui.cover(a.stadiums[c.stadium.coerceIn(0, 4)], x, top - bh, w, bh, Color(0.5f, 0.5f, 0.55f, 1f))
        ui.fill(x, top - bh, w, bh, Color(0.03f, 0.04f, 0.1f, 0.55f))
        ui.image(a.badge, x + 20f, top - 170f, 150f, 150f)
        ui.text("ΤΕΛΟΣ ΣΕΖΟΝ ${se.season}", x + 190f, top - 24f, a.fBold, Assets.GOLD, w - 210f)
        ui.text(if (se.champion) "ΠΡΩΤΑΘΛΗΤΕΣ!" else "${se.position}η θέση", x + 190f, top - 70f, a.fBig, if (se.position <= 5) Assets.GOLD else Assets.TEXT, w - 210f)
        top -= bh + 20f
        top = para(se.text, x, top, w, f = a.fBody) - 6f
        top = section("Απολογισμός", x, top, w)
        for (l in se.lines) top = para("• $l", x, top, w, f = a.fBody, gap = 10f)
        top -= 10f
        if (c.history.size >= 2) {
            top = section("Θέση ανά σεζόν", x, top, w)
            pcLineChartInv(this, x, top - 250f, w, 250f, c.history.map { it.position })
            top -= 270f
        }
        return para("Καριέρα: ${c.titles} πρωταθλήματα · ${c.cups} κύπελλα · ${c.europe} φορές στην Ευρώπη · Ταμείο ${Career.eur(c.money)}", x, top, w, Assets.MUTED)
    }
}

/** Τέλος καριέρας: πρωτοσέλιδο, απολογισμός, πίνακας τιμής. */
class MGameOverScreen(game: ProedrosGame, private val over: GameOver) : MShell(game, -1) {
    override val showTabs = false
    override fun show() {
        a.crowdOn(false)
        a.play(if (over.good) "goal" else "boo")
        game.recordCareer(over)
        game.checkAchievements(over)
        game.clearSave()
    }
    override fun back() { game.go(MMenuScreen(game)) }
    override fun action(): Pair<String, () -> Unit> = "Αρχικό μενού" to { game.go(MMenuScreen(game)) }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        top = para(if (over.good) "ΘΡΙΑΜΒΟΣ: ${Greek.caps(over.title)}" else "ΤΕΛΟΣ ΚΑΡΙΕΡΑΣ: ${Greek.caps(over.title)}", x, top, w, if (over.good) Assets.GOLD else Assets.RED, a.fMid)
        val inner = w - 50f
        val ph = 160f + ui.measure(over.headline, a.fPaper, inner, true) + ui.measure(over.text, a.fPaperSub, inner, true) + 260f
        ui.panel(x + 5f, top - ph - 8f, w, ph, Assets.SHADOW)
        ui.image(a.paper, x, top - ph, w, ph)
        var t = top - 24f
        ui.fill(x + 25f, t - 56f, inner, 56f, Assets.INK)
        ui.text("Ο ΝΗΦΑΛΙΟΣ ΠΑΡΑΤΗΡΗΤΗΣ · ΕΚΤΑΚΤΗ ΕΚΔΟΣΗ", x + 25f, t - 16f, a.fSmall, Assets.PAPER, inner, Align.center)
        t -= 84f
        t -= ui.text(over.headline, x + 25f, t, a.fPaper, Assets.INK, inner, Align.center, true) + 26f
        t -= ui.text(over.text, x + 25f, t, a.fPaperSub, Assets.INK, inner, Align.left, true) + 24f
        ui.fill(x + 25f, t - 212f, 212f, 212f, Assets.INK)
        ui.image(a.portraits[c.portrait], x + 29f, t - 208f, 204f, 204f)
        ui.text(if (over.good) "Ο πρόεδρος, λίγο πριν τη δεξίωση." else "Ο πρόεδρος, σε στιγμή περισυλλογής.", x + 260f, t - 20f, a.fSmall, Assets.INK, inner - 240f, Align.left, true)
        top -= ph + 30f
        top = section("Απολογισμός", x, top, w)
        for (line in listOf(
            "Σεζόν: ${c.season} · ${c.weekLabel()}",
            "Πρωταθλήματα: ${c.titles} · Κύπελλα: ${c.cups}",
            "Ευρώπη: ${c.europe} φορές · Καλύτερη πορεία: ${c.bestEuro.ifEmpty { "καμία" }}",
            "Στημένα: ${c.totalFixes} · Φάκελοι: ${c.totalBribes} · Πουλημένα: ${c.totalSold}",
        )) top = para(line, x, top, w, f = a.fBody, gap = 10f)
        ui.text("Βαθμολογία καριέρας", x, top, a.fSmall, Assets.MUTED); top -= 34f
        ui.text("${c.careerScore()}", x, top, a.fHuge, Assets.GOLD, w); top -= 100f
        top = section("Πίνακας τιμής", x, top, w)
        for ((i, h) in game.hallOfFame().take(10).withIndex()) {
            ui.text("${i + 1}. ${h.getOrNull(0) ?: ""} · ${h.getOrNull(5) ?: ""} πόντοι · ${h.getOrNull(6) ?: ""}", x, top, a.fSmall, if (h.getOrNull(0) == c.name) Assets.GOLD else Assets.TEXT, w)
            top -= 36f
        }
        top -= 16f
        if (ui.button("Νέα καριέρα", x, top - 90f, w, 90f, Assets.RED)) game.go(MNewGameScreen(game))
        return top - 100f
    }
}
