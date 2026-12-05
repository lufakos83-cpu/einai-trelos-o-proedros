package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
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
import kotlin.math.min

/** Οι δημοσιογράφοι περιμένουν: μιλάς ή όχι; (κοινό για PC και κινητό) */
fun pressDialog(c: gr.algominds.proedros.logic.Career, r: RoundReport, n: Int, talk: () -> Unit, done: () -> Unit): gr.algominds.proedros.logic.Dialog {
    val trophy = r.trophies.isNotEmpty()
    val body = (if (trophy) "Τα κανάλια θέλουν τον πρόεδρο του τροπαίου!" else "Οι δημοσιογράφοι σε περιμένουν στη μικτή ζώνη.") +
        " ${if (n == 1) "Έχουν μία ερώτηση" else "Έχουν $n ερωτήσεις"}.\n\nΟ τύπος απέναντί σου: ${c.mediaLabel()} (${c.media}/100). Αν δεν μιλήσεις, οι σχέσεις σας χειροτερεύουν."
    return gr.algominds.proedros.logic.Dialog("Δηλώσεις;", body, listOf(
        gr.algominds.proedros.logic.Choice("Μίλα στα κανάλια") { talk(); null },
        gr.algominds.proedros.logic.Choice("«Δεν κάνω δηλώσεις»") {
            val txt = c.skipPress(r.us > r.them, r.us < r.them, trophy)
            gr.algominds.proedros.logic.Dialog("Καμία δήλωση", txt, listOf(gr.algominds.proedros.logic.Choice("Συνέχεια") { done(); null }))
        },
    ))
}

/** Η επόμενη μέρα: πρωτοσέλιδα, social και ταμείο, αποτελέσματα και βαθμολογία. */
class PcNewsScreen(game: ProedrosGame, private val r: RoundReport) : BaseScreen(game) {
    private var page = 0
    private var t = 0f
    private var myPost: String? = null
    private var interviewDone = false

    override fun back() { next() }

    private var trophyDone = false

    private fun next() {
        if (page < 2) { page++; t = 0f; a.play("paper", 0.4f); return }
        if (r.trophies.isNotEmpty() && !trophyDone) {
            trophyDone = true
            val self = this
            game.go(PcTrophyScreen(game, r.trophies) { game.go(self); next() })
            return
        }
        val iv = r.interview
        if (iv != null && !interviewDone) {
            interviewDone = true
            ui.show(pressDialog(c, r, iv.size, { game.go(PcInterviewScreen(game, iv) { finish() }) }, { finish() }))
            return
        }
        finish()
    }

    private fun finish() {
        val go = r.gameOver; val se = r.seasonEnd
        when {
            go != null -> game.go(PcGameOverScreen(game, go))
            se != null -> game.go(PcSeasonEndScreen(game, se))
            else -> game.go(PcOfficeScreen(game))
        }
    }

    override fun draw(delta: Float) {
        t += delta
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        // Κεφαλίδα
        ui.fill(0f, H - 84f, W, 84f, Assets.CARD)
        ui.fill(0f, H - 84f, W, 3f, Assets.RED)
        val titles = listOf("Τα πρωτοσέλιδα", "Social και ταμείο", "Αποτελέσματα και βαθμολογία")
        ui.text(titles[page], 40f, H - 22f, a.fBig, Assets.TEXT, 900f)
        for (i in 0..2) ui.dot(W - 120f + i * 30f, H - 42f, 8f, if (i == page) Assets.RED else Assets.CARD3)
        when (page) {
            0 -> papers(W, H)
            1 -> social(W, H)
            else -> results(W, H)
        }
        val label = when {
            page < 2 -> "Συνέχεια ▶"
            r.interview != null && !interviewDone -> "Στα κανάλια ▶"
            r.gameOver != null || r.seasonEnd != null -> "Συνέχεια ▶"
            else -> "Στο γραφείο ▶"
        }
        if (ui.button("$label  (Space)", W - 460f, 24f, 420f, 74f, if (page == 2) Assets.GREEN else Assets.RED, f = a.fMid) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) next()
    }

    private fun papers(W: Float, H: Float) {
        val bands = listOf(Assets.BLUE, Assets.RED, Color.valueOf("444444"))
        val n = r.papers.size.coerceAtLeast(1)
        val gap = 30f
        val pw = (W - 80f - gap * (n - 1)) / n
        val top = H - 120f
        val ph = top - 140f
        for ((i, h) in r.papers.withIndex()) {
            val delay = i * 0.18f
            val k = ((t - delay) / 0.45f).coerceIn(0f, 1f)
            val ease = 1f - (1f - k) * (1f - k) * (1f - k)
            val x = 40f + i * (pw + gap)
            val y = top - ph - (1f - ease) * 300f
            if (k <= 0f) continue
            paper(h, x, y, pw, ph, bands[i % 3], i)
        }
        if (r.extra.isNotEmpty()) ui.text(r.extra, 40f, 92f, a.fMid, Assets.GOLD, W - 560f, Align.left, true)
    }

    private fun paper(h: Headline, x: Float, y: Float, w: Float, hgt: Float, band: Color, idx: Int) {
        ui.panel(x + 6f, y - 10f, w, hgt, Assets.SHADOW)
        ui.image(a.paper, x, y, w, hgt)
        val inner = w - 60f
        var top = y + hgt - 26f
        ui.fill(x + 30f, top - 54f, inner, 54f, band)
        ui.text(Greek.caps(h.paper), x + 30f, top - 14f, a.fBold, Assets.TEXT, inner, Align.center, true)
        top -= 70f
        ui.text("Ανεξάρτητη (λέει) πρωινή εφημερίδα · Σεζόν ${c.season}", x + 30f, top, a.fSmall, Color(0.3f, 0.28f, 0.24f, 1f), inner, Align.center)
        ui.fill(x + 30f, top - 30f, inner, 2f, Assets.INK)
        top -= 50f
        top -= ui.text(h.title, x + 30f, top, a.fPaper, Assets.INK, inner, Align.center, true) + 24f
        ui.fill(x + w / 2f - 40f, top + 8f, 80f, 2f, Assets.INK)
        top -= 10f
        top -= ui.text(h.sub, x + 30f, top, a.fPaperSub, Assets.INK, inner, Align.left, true) + 20f
        // «στήλες» κειμένου για ατμόσφαιρα
        val colW = (inner - 20f) / 2f
        var lines = 0
        while (top > y + 40f && lines < 30) {
            for (cI in 0..1) {
                val lw = colW * (0.6f + ((idx * 7 + lines * 3 + cI * 5) % 4) * 0.1f)
                ui.fill(x + 30f + cI * (colW + 20f), top - 4f, lw, 3f, Color(0.35f, 0.32f, 0.28f, 0.35f))
            }
            top -= 14f; lines++
        }
    }

    private fun social(W: Float, H: Float) {
        val top = H - 120f
        // Αριστερά: social
        val lw = (W - 120f) * 0.4f
        var y = pcSectionAt("Τι λένε στα social", 40f, top, lw)
        for (p in r.posts) {
            val h = ui.measure(p.text, a.fBody, lw - 50f, true) + 76f
            if (y - h < 312f) break
            ui.card(40f, y - h, lw, h, Assets.CARD)
            ui.dot(66f, y - 30f, 12f, Assets.BLUE)
            ui.text(p.author, 88f, y - 16f, a.fBold, Assets.BLUE.cpy().lerp(Assets.TEXT, 0.45f), lw - 200f)
            ui.text("♥ ${p.likes}", 40f + lw - 150f, y - 16f, a.fSmall, Assets.MUTED, 130f, Align.right)
            ui.text(p.text, 64f, y - 52f, a.fBody, Assets.TEXT, lw - 50f, Align.left, true)
            y -= h + 12f
        }
        // Η δική σου ανάρτηση
        val mp = myPost
        val py = 120f
        ui.card(40f, py, lw, 180f, Assets.CARD2)
        if (mp == null) {
            ui.text("Η δική σου ανάρτηση:", 60f, py + 164f, a.fBold, Assets.GOLD, lw - 40f)
            val labels = listOf("Meme για τον αντίπαλο", "«Ευχαριστώ, Πάνθηρες!»", "Επίθεση στη διαιτησία", "Τίποτα")
            val bw = (lw - 52f) / 2f
            for ((i, l) in labels.withIndex()) {
                val bx = 60f + (i % 2) * (bw + 12f); val by = py + 72f - (i / 2) * 58f
                if (ui.button(l, bx, by, bw, 48f, if (i == 3) Assets.CARD else Assets.BLUE, f = a.fSmall)) myPost = c.presidentPost(i)
            }
        } else ui.text(mp, 60f, py + 160f, a.fBody, Assets.GOLD, lw - 40f, Align.left, true)

        // Μέση: λογαριασμός
        val mx = 40f + lw + 40f; val mw = (W - 120f) * 0.32f
        var my = pcSectionAt("Ο λογαριασμός της εβδομάδας", mx, top, mw)
        val ch = my - 120f
        ui.card(mx, 120f, mw, ch, Assets.CARD)
        var ly = my - 24f
        val lines = r.moneyLines
        val f = if (lines.size > 11) a.fSmall else a.fBody
        val rowH = if (lines.size > 11) 34f else 42f
        for ((label, v) in lines) {
            if (ly < 230f) { ui.text("...", mx + 24f, ly, a.fSmall, Assets.MUTED); break }
            ui.text(label, mx + 24f, ly, f, Assets.TEXT, mw - 230f)
            ui.text(Career.eur(v), mx + mw - 210f, ly, f, if (v >= 0) Assets.GREEN else Assets.RED, 186f, Align.right)
            ly -= rowH
        }
        if (lines.isEmpty()) ui.text("Ήσυχη εβδομάδα για το ταμείο.", mx + 24f, ly, a.fBody, Assets.MUTED)
        val net = lines.sumOf { it.second }
        ui.fill(mx + 24f, 210f, mw - 48f, 2f, Assets.MUTED)
        ui.text("Σύνολο εβδομάδας", mx + 24f, 196f, a.fBody, Assets.MUTED)
        ui.text(Career.eur(net), mx + mw - 230f, 196f, a.fBold, if (net >= 0) Assets.GREEN else Assets.RED, 206f, Align.right)
        ui.text("Ταμείο τώρα", mx + 24f, 156f, a.fBold, Assets.TEXT)
        ui.text(Career.eur(c.money), mx + mw - 300f, 160f, a.fMid, if (c.money < 0) Assets.RED else Assets.GOLD, 276f, Align.right)

        // Δεξιά: σημειώσεις
        val nx = mx + mw + 40f; val nw = W - nx - 40f
        var ny = pcSectionAt("Το παρασκήνιο", nx, top, nw)
        if (r.notes.isEmpty()) ui.text("Τίποτα ύποπτο αυτή την εβδομάδα. Ή τουλάχιστον τίποτα που μάθαμε.", nx, ny, a.fBody, Assets.MUTED, nw, Align.left, true)
        for (n in r.notes) {
            val h = ui.measure(n, a.fSmall, nw - 40f, true) + 28f
            if (ny - h < 130f) break
            ui.card(nx, ny - h, nw, h, Assets.CARD)
            ui.fill(nx, ny - h + 8f, 5f, h - 16f, Assets.ORANGE)
            ui.text(n, nx + 22f, ny - 14f, a.fSmall, Assets.TEXT, nw - 40f, Align.left, true)
            ny -= h + 10f
        }
    }

    private fun results(W: Float, H: Float) {
        val top = H - 120f
        val lw = (W - 120f) * 0.42f
        var y = pcSectionAt(if (r.ourResult != null) "Η αγωνιστική" else r.label, 40f, top, lw)
        val res = r.ourResult
        if (res == null) {
            // Κύπελλο ή Ευρώπη: μεγάλο σκορ
            ui.card(40f, y - 300f, lw, 300f, Assets.CARD)
            val hn = if (r.home) "Πουθεναϊκός FC" else r.oppName
            val an = if (r.home) r.oppName else "Πουθεναϊκός FC"
            val hg = if (r.home) r.us else r.them; val ag = if (r.home) r.them else r.us
            ui.text(hn, 60f, y - 30f, a.fMid, Assets.TEXT, lw - 40f, Align.center, true)
            ui.text("$hg - $ag", 40f, y - 90f, a.fTitle, Assets.GOLD, lw, Align.center)
            ui.text(an, 60f, y - 230f, a.fMid, Assets.TEXT, lw - 40f, Align.center, true)
            if (r.extra.isNotEmpty()) ui.text(r.extra, 40f, y - 340f, a.fMid, Assets.GOLD, lw, Align.center, true)
        } else {
            val all = listOf(res) + r.others
            val rowH = min(62f, (y - 130f) / all.size)
            for ((i, rr) in all.withIndex()) {
                val ours = rr.home == Teams.OURS || rr.away == Teams.OURS
                val ry = y - rowH
                val k = ((t - i * 0.05f) / 0.3f).coerceIn(0f, 1f)
                if (k <= 0f) break
                ui.panel(40f, ry + 4f, lw, rowH - 6f, if (ours) Assets.CARD3 else Assets.CARD)
                val f = if (ours) a.fBold else a.fBody
                val ty = ry + rowH / 2f + 12f
                pcChip(this, rr.home, 56f, ry + 12f, rowH - 22f)
                ui.text(Teams.defs[rr.home].short, 80f, ty, f, Assets.TEXT, lw / 2f - 110f, Align.right)
                ui.text("${rr.hg} - ${rr.ag}", 40f + lw / 2f - 50f, ty, a.fBold, Assets.GOLD, 100f, Align.center)
                ui.text(Teams.defs[rr.away].short, 40f + lw / 2f + 60f, ty, f, Assets.TEXT, lw / 2f - 110f)
                pcChip(this, rr.away, 40f + lw - 34f, ry + 12f, rowH - 22f)
                y -= rowH
            }
        }
        if (r.motm.isNotEmpty()) {
            ui.card(40f, 120f, lw, 70f, Assets.CARD2)
            ui.text("Παίκτης του αγώνα", 60f, 176f, a.fSmall, Assets.MUTED)
            ui.text("★ " + r.motm, 60f, 150f, a.fBold, Assets.GOLD, lw - 40f)
        }
        // Βαθμολογία
        val tx = 40f + lw + 40f; val tw = W - tx - 40f
        val ty = pcSectionAt("Βαθμολογία", tx, top, tw)
        pcTable(this, r.table, tx, ty, tw, ty - 120f)
    }

    private fun pcSectionAt(title: String, x: Float, top: Float, w: Float) = pcSection(this, title, x, top, w)
}

/** Πλήρης πίνακας βαθμολογίας με στήλες και φόρμα. */
fun pcTable(s: BaseScreen, table: List<gr.algominds.proedros.logic.TeamRec>, x: Float, top: Float, w: Float, h: Float, prev: Map<Int, Int>? = null) {
    val ui = s.ui; val a = s.a
    val rowH = min(46f, (h - 40f) / table.size)
    val f = if (rowH < 40f) a.fSmall else a.fBody
    val compact = w < 1100f
    val cols = if (compact) listOf("Αγ" to 50f, "Γκολ" to 90f, "Δ" to 56f, "Φόρμα" to 160f, "Β" to 56f)
    else listOf("Αγ" to 70f, "Ν" to 50f, "Ι" to 50f, "Η" to 50f, "Γκολ" to 100f, "Δ" to 60f, "Φόρμα" to 170f, "Β" to 60f)
    val formIdx = cols.size - 2
    val totalCols = cols.sumOf { it.second.toDouble() }.toFloat()
    val nameW = w - 120f - totalCols
    ui.text("#", x + 10f, top, a.fSmall, Assets.MUTED, 40f, Align.right)
    ui.text("Ομάδα", x + 90f, top, a.fSmall, Assets.MUTED)
    var cx = x + 90f + nameW
    for ((l, cw) in cols) { ui.text(l, cx, top, a.fSmall, Assets.MUTED, cw - 10f, if (l == "Φόρμα") Align.left else Align.right); cx += cw }
    var y = top - 34f
    for ((i, t) in table.withIndex()) {
        val pos = i + 1
        val ours = t.id == Teams.OURS
        val ry = y - rowH
        ui.panel(x, ry + 2f, w, rowH - 4f, if (ours) Assets.RED else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
        if (t.group > 0) {
            ui.fill(x, ry + 6f, 5f, rowH - 12f, when (t.group) { 1 -> Assets.GOLD; 2 -> Assets.BLUE; else -> Assets.MUTED })
            if (i > 0 && table[i - 1].group != t.group) ui.fill(x, y - 1f, w, 3f, Assets.GOLD)
        } else if (pos <= 5) ui.fill(x, ry + 6f, 5f, rowH - 12f, Assets.BLUE)
        if (pos >= Teams.N - 1) ui.fill(x, ry + 6f, 5f, rowH - 12f, Assets.ORANGE)
        val ty = ry + rowH / 2f + 11f
        val ff = if (ours) a.fBold else f
        ui.text("$pos", x + 10f, ty, ff, Assets.TEXT, 40f, Align.right)
        if (prev != null) {
            val p0 = prev[t.id]
            if (p0 != null && p0 != pos) ui.text(if (p0 > pos) "▲" else "▼", x + 54f, ty, a.fSmall, if (p0 > pos) Assets.GREEN else Assets.RED)
        }
        pcChip(s, t.id, x + 72f, ry + 8f, rowH - 16f)
        ui.text(if (compact) Teams.defs[t.id].short else Teams.defs[t.id].name, x + 90f, ty, ff, Assets.TEXT, nameW - 10f)
        cx = x + 90f + nameW
        val gd = (if (t.gd > 0) "+" else "") + t.gd
        val vals = if (compact) listOf("${t.played}", "${t.gf}-${t.ga}", gd) else listOf("${t.played}", "${t.w}", "${t.d}", "${t.l}", "${t.gf}-${t.ga}", gd)
        for ((k, v) in vals.withIndex()) { ui.text(v, cx, ty, ff, Assets.TEXT, cols[k].second - 10f, Align.right); cx += cols[k].second }
        if (t.form.isNotEmpty()) {
            if (ours) ui.panel(cx - 6f, ry + 5f, 27f * t.form.length + 8f, rowH - 10f, Assets.BG)
            var fx = cx
            for (chh in t.form) {
                val col = when (chh) { 'Ν' -> Assets.GREEN; 'Ι' -> Assets.ORANGE; else -> Assets.RED }
                ui.panel(fx, ry + rowH / 2f - 10f, 22f, 20f, col); fx += 27f
            }
        }
        cx += cols[formIdx].second
        ui.text("${t.pts}", cx, ty, a.fBold, if (ours) Assets.TEXT else Assets.GOLD, cols[formIdx + 1].second - 10f, Align.right)
        y -= rowH
    }
    ui.text(if (table.any { it.group > 0 }) "Χρυσό: πλέι οφ τίτλου · Μπλε: πλέι οφ Ευρώπης · Γκρι: πλέι άουτ · Πορτοκαλί: υποβιβασμός"
        else "Μπλε: θέσεις Ευρώπης (1-5) · Πορτοκαλί: υποβιβασμός (${Teams.N - 1}-${Teams.N})", x, y - 10f, a.fSmall, Assets.MUTED, w)
}

/** Τηλεοπτική εκπομπή μετά τον αγώνα. */
class PcInterviewScreen(game: ProedrosGame, private val qs: List<Question>, private val then: () -> Unit) : BaseScreen(game) {
    private var i = 0
    private var reaction: String? = null
    private var t = 0f

    override fun back() {}

    override fun draw(delta: Float) {
        t += delta
        val W = ui.W; val H = ui.H
        ui.cover(a.studio, 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0f, 0f, 0f, 0.25f))
        // Λογότυπο εκπομπής
        ui.panel(40f, H - 130f, 520f, 96f, Assets.RED)
        ui.text("ΖΩΝΤΑΝΑ", 64f, H - 50f, a.fSmall, Assets.TEXT)
        ui.dot(170f, H - 62f, 7f, if ((t * 2).toInt() % 2 == 0) Color.WHITE else Assets.RED)
        ui.text("«Η Μπάλα Λέει Αλήθεια»", 64f, H - 78f, a.fMid, Assets.TEXT, 480f)
        ui.text("Ερώτηση ${i + 1}/${qs.size}", W - 340f, H - 60f, a.fBold, Assets.TEXT, 300f, Align.right)
        // Κάτω τρίτο: ερώτηση
        val q = qs[i]
        val qh = 120f
        ui.panel(40f, 470f, W - 80f, qh, Color(0.05f, 0.07f, 0.16f, 0.92f))
        ui.fill(40f, 470f, 10f, qh, Assets.GOLD)
        ui.text("Δημοσιογράφος:", 76f, 470f + qh - 18f, a.fSmall, Assets.GOLD)
        ui.text("«${q.text}»", 76f, 470f + qh - 52f, a.fMid, Assets.TEXT, W - 160f, Align.left, true)
        val r = reaction
        if (r == null) {
            val bw = (W - 80f - 24f) / 2f; val bh = 130f
            for ((k, ans) in q.answers.withIndex()) {
                val x = 40f + (k % 2) * (bw + 24f); val y = 300f - (k / 2) * (bh + 20f)
                if (ui.button("${k + 1}.  ${ans.first}", x, y, bw, bh, Assets.CARD2, f = a.fBody) || ui.key(Input.Keys.NUM_1 + k)) { reaction = c.pressAftermath(q.effects?.getOrNull(k)?.invoke() ?: c.applyInterview(ans.second)); break }
            }
        } else {
            ui.card(40f, 170f, W - 80f, 260f, Assets.CARD)
            ui.text("Η αντίδραση", 76f, 400f, a.fSmall, Assets.MUTED)
            ui.text(r, 76f, 360f, a.fBody, Assets.TEXT, W - 160f, Align.left, true)
            if (ui.button(if (i < qs.size - 1) "Επόμενη ερώτηση (Space)" else "Τέλος εκπομπής (Space)", W / 2f - 260f, 40f, 520f, 84f, Assets.GREEN, f = a.fMid) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) {
                reaction = null
                if (i < qs.size - 1) i++ else then()
            }
        }
    }
}
