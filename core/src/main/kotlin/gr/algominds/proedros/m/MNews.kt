package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Greek
import gr.algominds.proedros.logic.Headline
import gr.algominds.proedros.logic.Question
import gr.algominds.proedros.logic.RoundReport
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.pc.pcChip

/** Η επόμενη μέρα: πρωτοσέλιδα, social και ταμείο, αποτελέσματα και βαθμολογία. */
class MNewsScreen(game: ProedrosGame, private val r: RoundReport) : MShell(game, -1) {
    private var page = 0
    private var t = 0f
    private var myPost: String? = null
    private var interviewDone = false
    override val showTabs = false

    override fun back() { next() }

    private var trophyDone = false

    private fun next() {
        if (page < 2) { page++; t = 0f; resetScroll(); a.play("paper", 0.4f); return }
        if (r.trophies.isNotEmpty() && !trophyDone) {
            trophyDone = true
            val self = this
            game.go(MTrophyScreen(game, r.trophies) { game.go(self); next() })
            return
        }
        val iv = r.interview
        if (iv != null && !interviewDone) {
            interviewDone = true
            ui.show(gr.algominds.proedros.pc.pressDialog(c, r, iv.size, { game.go(MInterviewScreen(game, iv) { finish() }) }, { finish() }))
            return
        }
        finish()
    }

    private fun finish() {
        val go = r.gameOver; val se = r.seasonEnd
        when {
            go != null -> game.go(MGameOverScreen(game, go))
            se != null -> game.go(MSeasonEndScreen(game, se))
            else -> game.go(MOfficeScreen(game))
        }
    }

    override fun action(): Pair<String, () -> Unit> {
        val label = when {
            page < 2 -> "Συνέχεια ▶"
            r.interview != null && !interviewDone -> "Στα κανάλια ▶"
            r.gameOver != null || r.seasonEnd != null -> "Συνέχεια ▶"
            else -> "Στο γραφείο ▶"
        }
        return label to { next() }
    }
    override fun actionColor(): Color = if (page == 2) Assets.GREEN else Assets.RED

    override fun content(x: Float, top0: Float, w: Float): Float {
        t += com.badlogic.gdx.Gdx.graphics.getDeltaTime()
        var top = top0
        val titles = listOf("Τα πρωτοσέλιδα", "Social και ταμείο", "Αποτελέσματα")
        ui.text(titles[page], x, top, a.fBig, Assets.TEXT, w - 120f)
        for (i in 0..2) ui.dot(x + w - 80f + i * 30f, top - 24f, 8f, if (i == page) Assets.RED else Assets.CARD3)
        top -= 74f
        return when (page) {
            0 -> papers(x, top, w)
            1 -> social(x, top, w)
            else -> results(x, top, w)
        }
    }

    private fun papers(x: Float, top0: Float, w: Float): Float {
        var top = top0
        if (r.extra.isNotEmpty()) top = para(r.extra, x, top, w, Assets.GOLD, a.fMid) - 6f
        val bands = listOf(Assets.BLUE, Assets.RED, Color.valueOf("444444"))
        for ((i, h) in r.papers.withIndex()) {
            val k = ((t - i * 0.15f) / 0.4f).coerceIn(0f, 1f)
            if (k <= 0f) break
            val hgt = paperHeight(h, w)
            val off = (1f - k) * 200f
            paper(h, x - off, top - hgt, w, hgt, bands[i % 3], i)
            top -= hgt + 22f
        }
        return top
    }

    private fun paperHeight(h: Headline, w: Float): Float {
        val inner = w - 50f
        return 26f + 54f + 70f + 46f + ui.measure(h.title, a.fPaper, inner, true) + 34f + ui.measure(h.sub, a.fPaperSub, inner, true) + 120f
    }

    private fun paper(h: Headline, x: Float, y: Float, w: Float, hgt: Float, band: Color, idx: Int) {
        ui.panel(x + 5f, y - 8f, w, hgt, Assets.SHADOW)
        ui.image(a.paper, x, y, w, hgt)
        val inner = w - 50f
        var top = y + hgt - 22f
        ui.fill(x + 25f, top - 54f, inner, 54f, band)
        ui.text(Greek.caps(h.paper), x + 25f, top - 12f, a.fBold, Assets.TEXT, inner, Align.center, true)
        top -= 70f
        ui.text("Ανεξάρτητη (λέει) πρωινή εφημερίδα", x + 25f, top, a.fSmall, Color(0.3f, 0.28f, 0.24f, 1f), inner, Align.center)
        ui.fill(x + 25f, top - 30f, inner, 2f, Assets.INK)
        top -= 46f
        top -= ui.text(h.title, x + 25f, top, a.fPaper, Assets.INK, inner, Align.center, true) + 22f
        ui.fill(x + w / 2f - 40f, top + 8f, 80f, 2f, Assets.INK)
        top -= 12f
        top -= ui.text(h.sub, x + 25f, top, a.fPaperSub, Assets.INK, inner, Align.left, true) + 18f
        val colW = (inner - 20f) / 2f
        var lines = 0
        while (top > y + 24f && lines < 8) {
            for (cI in 0..1) {
                val lw = colW * (0.6f + ((idx * 7 + lines * 3 + cI * 5) % 4) * 0.1f)
                ui.fill(x + 25f + cI * (colW + 20f), top - 4f, lw, 3f, Color(0.35f, 0.32f, 0.28f, 0.35f))
            }
            top -= 14f; lines++
        }
    }

    private fun social(x: Float, top0: Float, w: Float): Float {
        var top = top0
        // ανάρτηση προέδρου
        val mp = myPost
        if (mp == null) {
            top = section("Η δική σου ανάρτηση", x, top, w)
            val labels = listOf("Meme για τον αντίπαλο", "«Ευχαριστώ, Πάνθηρες!»", "Επίθεση στη διαιτησία", "Τίποτα")
            val bw = (w - 12f) / 2f
            for ((i, l) in labels.withIndex()) {
                val bx = x + (i % 2) * (bw + 12f); val by = top - 84f - (i / 2) * 96f
                if (ui.button(l, bx, by, bw, 84f, if (i == 3) Assets.CARD else Assets.BLUE, f = a.fSmall)) myPost = c.presidentPost(i)
            }
            top -= 200f
        } else {
            top = section("Η δική σου ανάρτηση", x, top, w)
            top = para(mp, x, top, w, Assets.GOLD, a.fBody) - 6f
        }
        top = section("Τι λένε στα social", x, top, w)
        for (p in r.posts) {
            val h = ui.measure(p.text, a.fBody, w - 44f, true) + 76f
            ui.panel(x, top - h, w, h, Assets.CARD)
            ui.dot(x + 26f, top - 30f, 12f, Assets.BLUE)
            ui.text(p.author, x + 48f, top - 16f, a.fBold, Assets.BLUE.cpy().lerp(Assets.TEXT, 0.45f), w - 200f)
            ui.text("♥ ${p.likes}", x + w - 150f, top - 16f, a.fSmall, Assets.MUTED, 130f, Align.right)
            ui.text(p.text, x + 22f, top - 54f, a.fBody, Assets.TEXT, w - 44f, Align.left, true)
            top -= h + 12f
        }
        top -= 10f
        top = section("Ο λογαριασμός της εβδομάδας", x, top, w)
        val lines = r.moneyLines
        if (lines.isEmpty()) top = para("Ήσυχη εβδομάδα για το ταμείο.", x, top, w, Assets.MUTED, a.fBody)
        for ((label, v) in lines) {
            ui.text(label, x, top, a.fSmall, Assets.TEXT, w - 220f)
            ui.text(Career.eur(v), x + w - 220f, top, a.fSmall, if (v >= 0) Assets.GREEN else Assets.RED, 220f, Align.right)
            top -= 40f
        }
        val net = lines.sumOf { it.second }
        ui.fill(x, top + 6f, w, 2f, Assets.MUTED)
        top -= 10f
        ui.text("Σύνολο εβδομάδας", x, top, a.fBody, Assets.MUTED)
        ui.text(Career.eur(net), x + w - 260f, top, a.fBold, if (net >= 0) Assets.GREEN else Assets.RED, 260f, Align.right)
        top -= 44f
        ui.text("Ταμείο τώρα", x, top, a.fBold, Assets.TEXT)
        ui.text(Career.eur(c.money), x + w - 300f, top, a.fMid, if (c.money < 0) Assets.RED else Assets.GOLD, 300f, Align.right)
        top -= 60f
        top = section("Το παρασκήνιο", x, top, w)
        if (r.notes.isEmpty()) top = para("Τίποτα ύποπτο αυτή την εβδομάδα. Ή τουλάχιστον τίποτα που μάθαμε.", x, top, w, Assets.MUTED, a.fBody)
        for (n in r.notes) {
            val h = ui.measure(n, a.fSmall, w - 40f, true) + 28f
            ui.panel(x, top - h, w, h, Assets.CARD)
            ui.fill(x, top - h + 8f, 5f, h - 16f, Assets.ORANGE)
            ui.text(n, x + 22f, top - 14f, a.fSmall, Assets.TEXT, w - 40f, Align.left, true)
            top -= h + 10f
        }
        return top
    }

    private fun results(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val res = r.ourResult
        if (res == null) {
            top = section(r.label, x, top, w)
            val hn = if (r.home) "Πουθεναϊκός FC" else r.oppName
            val an = if (r.home) r.oppName else "Πουθεναϊκός FC"
            val hg = if (r.home) r.us else r.them; val ag = if (r.home) r.them else r.us
            ui.panel(x, top - 300f, w, 300f, Assets.CARD)
            ui.text(hn, x + 20f, top - 24f, a.fMid, Assets.TEXT, w - 40f, Align.center, true)
            ui.text("$hg - $ag", x, top - 96f, a.fTitle, Assets.GOLD, w, Align.center)
            ui.text(an, x + 20f, top - 228f, a.fMid, Assets.TEXT, w - 40f, Align.center, true)
            top -= 320f
        } else {
            top = section("Η αγωνιστική", x, top, w)
            val all = listOf(res) + r.others
            for ((i, rr) in all.withIndex()) {
                val k = ((t - i * 0.05f) / 0.3f).coerceIn(0f, 1f)
                if (k <= 0f) break
                val ours = rr.home == Teams.OURS || rr.away == Teams.OURS
                val rowH = 58f
                ui.panel(x, top - rowH, w, rowH - 6f, if (ours) Assets.CARD3 else Assets.CARD)
                val f = if (ours) a.fBold else a.fSmall
                val ty = top - rowH / 2f + 8f
                pcChip(this, rr.home, x + 10f, top - rowH + 8f, rowH - 22f)
                ui.text(Teams.defs[rr.home].short, x + 34f, ty, f, Assets.TEXT, w / 2f - 90f, Align.right)
                ui.text("${rr.hg} - ${rr.ag}", x + w / 2f - 50f, ty, a.fBold, Assets.GOLD, 100f, Align.center)
                ui.text(Teams.defs[rr.away].short, x + w / 2f + 56f, ty, f, Assets.TEXT, w / 2f - 90f)
                pcChip(this, rr.away, x + w - 30f, top - rowH + 8f, rowH - 22f)
                top -= rowH
            }
        }
        if (r.extra.isNotEmpty()) top = para(r.extra, x, top - 6f, w, Assets.GOLD, a.fBold)
        if (r.motm.isNotEmpty()) {
            ui.panel(x, top - 84f, w, 84f, Assets.CARD2)
            ui.text("Παίκτης του αγώνα", x + 20f, top - 12f, a.fSmall, Assets.MUTED)
            ui.text("★ " + r.motm, x + 20f, top - 42f, a.fBold, Assets.GOLD, w - 40f)
            top -= 100f
        }
        top -= 10f
        top = section("Βαθμολογία", x, top, w)
        return mTable(this, r.table, x, top, w)
    }
}

/** Τηλεοπτική εκπομπή μετά τον αγώνα. */
class MInterviewScreen(game: ProedrosGame, private val qs: List<Question>, private val then: () -> Unit) : BaseScreen(game) {
    private var i = 0
    private var reaction: String? = null
    private var t = 0f

    override fun back() {}

    override fun draw(delta: Float) {
        t += delta
        val W = ui.W; val H = ui.H
        ui.cover(a.studio, 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0f, 0f, 0f, 0.35f))
        ui.fill(0f, 0f, W, H * 0.55f, Color(0.03f, 0.04f, 0.1f, 0.75f))
        ui.panel(20f, H - 130f, 470f, 100f, Assets.RED)
        ui.text("ΖΩΝΤΑΝΑ", 44f, H - 48f, a.fSmall, Assets.TEXT)
        ui.dot(156f, H - 60f, 7f, if ((t * 2).toInt() % 2 == 0) Color.WHITE else Assets.RED)
        ui.text("«Η Μπάλα Λέει Αλήθεια»", 44f, H - 78f, a.fBold, Assets.TEXT, 430f)
        ui.text("${i + 1}/${qs.size}", W - 160f, H - 60f, a.fBold, Assets.TEXT, 140f, Align.right)
        val q = qs[i]
        val qh = ui.measure("«${q.text}»", a.fMid, W - 90f, true) + 70f
        val qy = H - 170f - qh
        ui.panel(20f, qy, W - 40f, qh, Color(0.05f, 0.07f, 0.16f, 0.94f))
        ui.fill(20f, qy, 10f, qh, Assets.GOLD)
        ui.text("Δημοσιογράφος:", 48f, qy + qh - 16f, a.fSmall, Assets.GOLD)
        ui.text("«${q.text}»", 48f, qy + qh - 52f, a.fMid, Assets.TEXT, W - 90f, Align.left, true)
        val r = reaction
        if (r == null) {
            var by = qy - 24f
            for ((k, ans) in q.answers.withIndex()) {
                val bh = (ui.measure(ans.first, a.fBody, W - 64f, true) + 44f).coerceAtLeast(96f)
                if (ui.button(ans.first, 20f, by - bh, W - 40f, bh, Assets.CARD2, f = a.fBody)) { reaction = c.pressAftermath(q.effects?.getOrNull(k)?.invoke() ?: c.applyInterview(ans.second)); break }
                by -= bh + 14f
            }
        } else {
            val rh = ui.measure(r, a.fBody, W - 84f, true) + 70f
            ui.panel(20f, qy - 24f - rh, W - 40f, rh, Assets.CARD)
            ui.text("Η αντίδραση", 42f, qy - 40f, a.fSmall, Assets.MUTED)
            ui.text(r, 42f, qy - 74f, a.fBody, Assets.TEXT, W - 84f, Align.left, true)
            if (ui.button(if (i < qs.size - 1) "Επόμενη ερώτηση" else "Τέλος εκπομπής", 20f, 30f, W - 40f, 104f, Assets.GREEN, f = a.fMid)) {
                reaction = null
                if (i < qs.size - 1) i++ else then()
            }
        }
    }
}
