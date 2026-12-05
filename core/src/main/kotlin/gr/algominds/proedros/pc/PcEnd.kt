package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.GameOver
import gr.algominds.proedros.logic.Greek
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Question
import gr.algominds.proedros.logic.Trial
import gr.algominds.proedros.logic.SeasonEnd
import gr.algominds.proedros.logic.ok

/** Η δίκη στο PC: φάσεις, δικαστής με χαρακτήρα, μάρτυρας, «βόμβα», ερωτήσεις, αγόρευση, απόφαση. */
class PcCourtScreen(game: ProedrosGame) : BaseScreen(game) {
    private val t = Trial(c)
    private var lastStep = -1

    override fun show() { a.musicOn(false); a.play("whistle", 0.4f) }
    override fun back() {}

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.court, 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0f, 0f, 0f, 0.35f))
        val pw = 1120f; val px = (W - pw) / 2f
        val ph = H - 80f; val py = 40f
        ui.panel(px + 6f, py - 10f, pw, ph, Assets.SHADOW)
        ui.panel(px, py, pw, ph, Color(0.07f, 0.08f, 0.15f, 0.94f))
        ui.fill(px + 30f, py + ph - 10f, pw - 60f, 5f, Assets.GOLD)
        var top = py + ph - 30f
        ui.text("ΔΙΚΑΣΤΗΡΙΟ", px + 40f, top, a.fBig, Assets.GOLD, pw - 80f)
        ui.text("Φάση ${(t.step + 1).coerceAtMost(10)} από 10", px + 40f, top - 14f, a.fSmall, Assets.MUTED, pw - 80f, Align.right)
        top -= 62f
        top -= ui.text("Κατηγορία: ${t.case.charge}", px + 40f, top, a.fBold, Assets.TEXT, pw - 80f, Align.left, true) + 10f
        val ev = t.case.evidence
        ui.text("Στοιχεία κατηγορίας", px + 40f, top, a.fSmall, Assets.MUTED, 300f)
        ui.panel(px + 300f, top - 24f, pw - 340f, 20f, Assets.BG)
        ui.panel(px + 302f, top - 22f, (pw - 344f) * ev.coerceIn(0, 100) / 100f + 2f, 16f, heatCol(ev))
        top -= 36f
        if (t.case.prosecution) { ui.text("Αν καταδικαστείς: ΦΥΛΑΚΗ", px + 40f, top, a.fBold, Assets.RED, pw - 80f); top -= 36f }
        top -= ui.text("Δικαστής: ${t.judgeName}. ${t.judge.clue}", px + 40f, top, a.fSmall, Assets.GOLD, pw - 80f, Align.left, true) + 14f
        // Ταμπλό ειδήσεων
        ui.fill(px + 30f, top - 46f, pw - 60f, 46f, Assets.RED)
        ui.text("ΕΚΤΑΚΤΟ", px + 44f, top - 12f, a.fBold, Color.WHITE, 160f)
        ui.text(t.headline, px + 200f, top - 12f, a.fSmall, Color.WHITE, pw - 250f)
        top -= 66f
        if (t.reaction.isNotEmpty()) top -= ui.text(t.reaction, px + 40f, top, a.fBody, Assets.MUTED, pw - 80f, Align.left, true) + 18f
        val st = t.stage()
        val bx = px + 40f; val bw = pw - 80f
        if (t.done) {
            ui.panel(bx, py + 130f, bw, top - py - 130f, Assets.PAPER)
            ui.text("ΑΠΟΦΑΣΗ", bx + 30f, top - 26f, a.fMid, Assets.INK)
            ui.text(t.verdict, bx + 30f, top - 86f, a.fBody, Assets.INK, bw - 60f, Align.left, true)
            if (ui.button("Συνέχεια (Space)", bx + bw / 2f - 220f, py + 30f, 440f, 80f, Assets.GREEN, f = a.fMid) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) {
                val o = t.over
                if (o != null) game.go(PcGameOverScreen(game, o)) else game.go(PcOfficeScreen(game))
            }
            return
        }
        ui.text(st.title, bx, top, a.fMid, Assets.TEXT, bw); top -= 52f
        top -= ui.text(st.text, bx, top, a.fBody, Assets.TEXT, bw, Align.left, true) + 22f
        for ((i, o) in st.opts.withIndex()) {
            val label = "${i + 1}.  ${o.label}" + if (o.nod) "   (ο δικηγόρος γνέφει)" else ""
            val bh = (ui.measure(label, a.fBody, bw - 30f, true) + 36f).coerceAtLeast(70f)
            if (ui.button(label, bx, top - bh, bw, bh, if (o.nod) Assets.BLUE else Assets.CARD2, o.enabled, f = a.fBody, tip = o.tip.ifEmpty { null }) || (o.enabled && ui.key(Input.Keys.NUM_1 + i))) { pick(i); break }
            top -= bh + 10f
        }
        ui.text("Ταμείο: ${Career.eur(c.money)}", px + 40f, py + 30f, a.fSmall, Assets.MUTED)
    }

    private fun pick(i: Int) {
        t.choose(i)
        a.play(if (t.done) (if (t.over == null && t.verdict.startsWith("ΑΘΩΟΣ")) "goal" else "boo") else "whistle", if (t.done) 1f else 0.25f)
        if (t.done) game.save()
    }
}

/** Τέλος σεζόν: θέση, απολογισμός, πορεία καριέρας. */
class PcSeasonEndScreen(game: ProedrosGame, private val se: SeasonEnd) : BaseScreen(game) {
    override fun show() { a.crowdOn(false); a.play(if (se.position <= 5) "goal" else "whistle"); game.save(); game.checkAchievements(); a.musicOn(true) }
    override fun back() { game.go(PcOfficeScreen(game)) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[c.stadium.coerceIn(0, 4)], 0f, 0f, W, H, Color(0.45f, 0.45f, 0.5f, 1f))
        ui.fill(0f, 0f, W, H, Color(0.03f, 0.04f, 0.1f, 0.55f))
        val pw = 1200f; val px = (W - pw) / 2f; val ph = H - 100f; val py = 50f
        ui.panel(px + 6f, py - 10f, pw, ph, Assets.SHADOW)
        ui.panel(px, py, pw, ph, Color(0.07f, 0.08f, 0.15f, 0.94f))
        ui.fill(px + 30f, py + ph - 10f, pw - 60f, 5f, if (se.champion) Assets.GOLD else Assets.RED)
        ui.image(a.badge, px + 40f, py + ph - 230f, 190f, 190f)
        ui.text("ΤΕΛΟΣ ΣΕΖΟΝ ${se.season}", px + 270f, py + ph - 40f, a.fBig, Assets.GOLD, pw - 310f)
        ui.text(if (se.champion) "ΠΡΩΤΑΘΛΗΤΕΣ!" else "${se.position}η θέση", px + 270f, py + ph - 100f, a.fTitle, if (se.position <= 5) Assets.GOLD else Assets.TEXT, pw - 310f)
        ui.text(se.text, px + 270f, py + ph - 200f, a.fBody, Assets.TEXT, pw - 310f, Align.left, true)
        var top = py + ph - 270f
        top = pcSection(this, "Απολογισμός", px + 40f, top, pw - 80f)
        for (l in se.lines) { top -= ui.text("• $l", px + 40f, top, a.fBody, Assets.TEXT, pw - 80f, Align.left, true) + 12f; if (top < py + 380f) break }
        // Πορεία
        val hist = c.history
        if (hist.size >= 2) {
            val cw = (pw - 80f) / 2f
            ui.text("Θέση ανά σεζόν", px + 40f, py + 360f, a.fSmall, Assets.MUTED)
            pcLineChartInv(this, px + 40f, py + 130f, pw - 80f, 200f, hist.map { it.position })
        }
        ui.text("Καριέρα: ${c.titles} πρωταθλήματα · ${c.cups} κύπελλα · ${c.europe} φορές στην Ευρώπη · Ταμείο ${Career.eur(c.money)}", px + 40f, py + 80f, a.fSmall, Assets.MUTED, pw - 520f, Align.left, true)
        if (ui.button("Καλοκαίρι ▶ (Space)", px + pw - 440f, py + 30f, 400f, 84f, Assets.GREEN, f = a.fMid) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) game.go(PcOfficeScreen(game))
    }
}

/** Γράφημα θέσης: το 1 είναι ψηλά. */
fun pcLineChartInv(s: BaseScreen, x: Float, y: Float, w: Float, h: Float, pos: List<Int>) {
    val ui = s.ui
    ui.panel(x, y, w, h, Assets.CARD)
    val padX = 40f; val padY = 22f
    fun px(i: Int) = x + padX + (w - padX * 2) * i / (pos.size - 1).coerceAtLeast(1)
    fun py(p: Int) = y + padY + (h - padY * 2 - 20f) * (Teams.N - p) / (Teams.N - 1f)
    ui.fill(x + padX, py(5) - 1f, w - padX * 2, 1.5f, Assets.BLUE)
    ui.fill(x + padX, py(Teams.N - 1) - 1f, w - padX * 2, 1.5f, Assets.ORANGE)
    ui.text("1η", x + 6f, py(1) + 10f, s.a.fSmall, Assets.MUTED)
    ui.text("${Teams.N}η", x + 4f, py(Teams.N) + 10f, s.a.fSmall, Assets.MUTED)
    for (i in 1 until pos.size) {
        val x0 = px(i - 1); val y0 = py(pos[i - 1]); val x1 = px(i); val y1 = py(pos[i])
        val steps = (kotlin.math.abs(x1 - x0) / 4f + kotlin.math.abs(y1 - y0) / 4f).toInt().coerceIn(4, 60)
        for (k in 0..steps) { val t = k / steps.toFloat(); ui.dot(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, 2.2f, Assets.GOLD) }
    }
    for ((i, p) in pos.withIndex()) {
        ui.dot(px(i), py(p), 6f, if (p == 1) Assets.GOLD else Assets.TEXT)
        ui.text("${p}η", px(i) - 30f, py(p) + 32f, s.a.fSmall, Assets.TEXT, 60f, com.badlogic.gdx.utils.Align.center)
    }
}

/** Τέλος καριέρας: πρωτοσέλιδο, απολογισμός, πίνακας τιμής. */
class PcGameOverScreen(game: ProedrosGame, private val over: GameOver) : BaseScreen(game) {
    override fun show() {
        a.crowdOn(false)
        a.play(if (over.good) "goal" else "boo")
        game.recordCareer(over)
        game.checkAchievements(over)
        game.clearSave()
        a.musicOn(true)
    }
    override fun back() { game.go(PcMenuScreen(game)) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        ui.text(if (over.good) "ΘΡΙΑΜΒΟΣ: ${Greek.caps(over.title)}" else "ΤΕΛΟΣ ΚΑΡΙΕΡΑΣ: ${Greek.caps(over.title)}", 0f, H - 36f, a.fBig, if (over.good) Assets.GOLD else Assets.RED, W, Align.center)
        // πρωτοσέλιδο
        val pw = 860f; val px = 60f; val ph = H - 160f; val py = 50f
        ui.panel(px + 6f, py - 10f, pw, ph, Assets.SHADOW)
        ui.image(a.paper, px, py, pw, ph)
        val inner = pw - 80f
        var t = py + ph - 30f
        ui.fill(px + 40f, t - 60f, inner, 60f, Assets.INK)
        ui.text("Ο ΝΗΦΑΛΙΟΣ ΠΑΡΑΤΗΡΗΤΗΣ · ΕΚΤΑΚΤΗ ΕΚΔΟΣΗ", px + 40f, t - 16f, a.fBold, Assets.PAPER, inner, Align.center)
        t -= 90f
        t -= ui.text(over.headline, px + 40f, t, a.fPaper, Assets.INK, inner, Align.center, true) + 30f
        ui.fill(px + pw / 2f - 60f, t + 10f, 120f, 2f, Assets.INK)
        t -= ui.text(over.text, px + 40f, t - 10f, a.fPaperSub, Assets.INK, inner, Align.left, true) + 40f
        // «Φωτογραφία» του προέδρου και στήλες κειμένου
        val ph2 = (t - py - 80f).coerceAtMost(300f)
        if (ph2 > 120f) {
            ui.fill(px + 40f, t - ph2 - 8f, ph2 + 8f, ph2 + 8f, Assets.INK)
            ui.image(a.portraits[c.portrait], px + 44f, t - ph2 - 4f, ph2, ph2)
            ui.text(if (over.good) "Ο πρόεδρος, λίγο πριν τη δεξίωση." else "Ο πρόεδρος, σε στιγμή περισυλλογής.", px + 40f, t - ph2 - 20f, a.fSmall, Assets.INK, ph2 + 8f, Align.center, true)
            var ly = t - 4f
            val lx = px + 70f + ph2; val lw2 = pw - 110f - ph2
            var k = 0
            while (ly > py + 40f) {
                ui.fill(lx, ly, lw2 * (0.7f + ((k * 7) % 4) * 0.1f), 3f, Color(0.35f, 0.32f, 0.28f, 0.35f))
                ly -= 15f; k++
            }
        }
        // απολογισμός
        val rx = px + pw + 50f; val rw = W - rx - 60f
        var top = pcSection(this, "Απολογισμός", rx, H - 120f, rw)
        for (line in listOf(
            "Σεζόν: ${c.season} · ${c.weekLabel()}",
            "Πρωταθλήματα: ${c.titles} · Κύπελλα: ${c.cups}",
            "Ευρώπη: ${c.europe} φορές · Καλύτερη πορεία: ${c.bestEuro.ifEmpty { "καμία" }}",
            "Στημένα: ${c.totalFixes} · Φάκελοι: ${c.totalBribes} · Πουλημένα: ${c.totalSold}",
        )) top -= ui.text(line, rx, top, a.fBody, Assets.TEXT, rw, Align.left, true) + 14f
        top -= 6f
        ui.text("Βαθμολογία καριέρας", rx, top, a.fSmall, Assets.MUTED); top -= 32f
        ui.text("${c.careerScore()}", rx, top, a.fTitle, Assets.GOLD, rw); top -= 110f
        top = pcSection(this, "Πίνακας τιμής", rx, top, rw)
        for ((i, h) in game.hallOfFame().take(5).withIndex()) {
            ui.text("${i + 1}. ${h.getOrNull(0) ?: ""} · ${h.getOrNull(5) ?: ""} πόντοι", rx, top, a.fSmall, if (h.getOrNull(0) == c.name) Assets.GOLD else Assets.TEXT, rw); top -= 30f
        }
        val half = (rw - 14f) / 2f
        if (ui.button("Νέα καριέρα", rx, 50f, half, 80f, Assets.RED)) game.go(PcNewGameScreen(game))
        if (ui.button("Αρχικό μενού", rx + half + 14f, 50f, half, 80f, Assets.CARD2)) game.go(PcMenuScreen(game))
    }
}
