package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.WeekKind

/** Ορθογώνιο περιεχομένου (κάτω αριστερή γωνία, πλάτος, ύψος). */
class Rect(val x: Float, val y: Float, val w: Float, val h: Float) {
    val top get() = y + h
    val right get() = x + w
}

/** Βάση των οθονών PC με πλαϊνό μενού και πάνω μπάρα. */
abstract class PcShell(game: ProedrosGame, private val nav: Int) : BaseScreen(game) {
    override val autosave: Boolean get() = nav >= 0
    companion object {
        const val SIDE = 260f
        const val TOP = 96f
        val items = listOf("Γραφείο", "Email", "Ομάδα", "Μεταγραφές", "Οικονομικά", "Επιχειρήσεις", "Γήπεδο", "Διοργανώσεις", "Βαθμολογία", "Ομοσπονδία", "Ιστορικό")
        const val ROW = 44f
    }

    abstract fun content(r: Rect, delta: Float)

    override fun back() { if (nav != 0) game.go(PcOfficeScreen(game)) else game.go(PcMenuScreen(game)) }

    /** Κύλιση με τη ροδέλα για μακριές λίστες. */
    var scrollY = 0f
    fun scrolled(maxScroll: Float, step: Float = 60f): Float {
        scrollY = (scrollY + ui.takeScroll() * step).coerceIn(0f, maxScroll.coerceAtLeast(0f))
        return scrollY
    }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        // Πλαϊνό μενού
        ui.fill(0f, 0f, SIDE, H, Assets.SIDEBAR)
        ui.image(a.badge, SIDE / 2f - 40f, H - 96f, 80f, 80f)
        ui.text("Πουθεναϊκός FC", 0f, H - 106f, a.fBold, Assets.TEXT, SIDE, Align.center)
        ui.text("Οι Πάνθηρες του Κάμπου", 0f, H - 140f, a.fSmall, Assets.MUTED, SIDE, Align.center)
        var y = H - 180f
        for ((i, label) in items.withIndex()) {
            val active = i == nav
            val hov = ui.hovering(12f, y - ROW, SIDE - 24f, ROW)
            if (active) { ui.panel(12f, y - ROW, SIDE - 24f, ROW, Assets.CARD2); ui.fill(12f, y - ROW + 6f, 5f, ROW - 12f, Assets.RED) }
            else if (hov) ui.panel(12f, y - ROW, SIDE - 24f, ROW, Assets.CARD)
            val extra = when (i) { 3 -> if (c.transferWindow()) "  ●" else ""; 9 -> if (c.candidate) "  ★" else ""; else -> "" }
            ui.text(label + extra, 34f, y - 10f, if (active) a.fBold else a.fBody, if (active) Assets.TEXT else Assets.MUTED)
            if (i == 1 && gr.algominds.proedros.logic.Daily.on) {
                val n = c.daily.open().size
                if (n > 0) {
                    val urgent = c.daily.urgentOpen() > 0
                    val pulse = if (urgent) kotlin.math.sin(ui.time * 6f) * 0.5f + 0.5f else 0f
                    ui.panel(SIDE - 78f, y - ROW + 8f, 52f, ROW - 16f, Color(Assets.RED).lerp(Assets.GOLD, pulse * 0.6f))
                    ui.text("$n", SIDE - 78f, y - 12f, a.fSmall, Assets.TEXT, 52f, Align.center)
                }
            }
            if (ui.area(12f, y - ROW, SIDE - 24f, ROW) && !active) { a.play("click", 0.4f); goNav(i) }
            y -= ROW + 3f
        }
        // Κάτω: μενού και αγώνας
        if (ui.button("Μενού", 16f, 150f, (SIDE - 44f) / 2f, 54f, Assets.CARD, f = a.fSmall)) game.go(PcMenuScreen(game))
        if (ui.button("Ρυθμίσεις", 28f + (SIDE - 44f) / 2f, 150f, (SIDE - 44f) / 2f, 54f, Assets.CARD, f = a.fSmall)) game.go(PcSettingsScreen(game) { game.go(PcOfficeScreen(game)) })
        val daily = gr.algominds.proedros.logic.Daily.on && !c.preseasonPending && !c.daily.matchToday
        if (daily) {
            val bw = SIDE - 32f - 74f
            if (ui.button("ΕΠΟΜΕΝΗ ΜΕΡΑ ▶", 16f, 24f, bw, 110f, Assets.BLUE, f = a.fBold, tip = "Πλήκτρο Space. Αγώνας σε ${c.daily.daysLeft()} ${if (c.daily.daysLeft() == 1) "μέρα" else "μέρες"}.") || ui.key(Input.Keys.SPACE)) advanceDay(false)
            if (ui.button("▶▶", 16f + bw + 8f, 24f, 66f, 110f, Assets.CARD2, f = a.fBold, tip = "Συνέχεια ως τη μέρα του αγώνα. Σταματάει αν έρθει κάτι επείγον. Ό,τι δεν απαντήσεις, το αποφασίζουν τα στελέχη ή η τύχη.")) advanceDay(true)
        } else {
            val kick = ui.button(kickLabel(), 16f, 24f, SIDE - 32f, 110f, Assets.GREEN, f = a.fMid, tip = "Πλήκτρο Space")
            if (kick || ui.key(Input.Keys.SPACE)) goMatch()
        }

        topBar()
        content(Rect(SIDE + 20f, 20f, W - SIDE - 40f, H - TOP - 40f), delta)
    }

    open fun kickLabel() = if (c.preseasonPending) "ΣΤΗ ΣΕΖΟΝ ▶" else "ΣΤΟΝ ΑΓΩΝΑ ▶"

    open fun goMatch() {
        if (c.preseasonPending) { game.go(PcPreseasonScreen(game)); return }
        if (c.message() != null) {
            ui.show(gr.algominds.proedros.logic.Dialog("Περιμένει μήνυμα", "Έχεις ένα μήνυμα που δεν διάβασες. Αν φύγεις τώρα, χάνεται.", listOf(
                gr.algominds.proedros.logic.Choice("Δες το") { c.takeMessage() },
                gr.algominds.proedros.logic.Choice("Δεν με νοιάζει") { c.dropMessages(); game.go(PcPreMatchScreen(game)); null },
            )))
        } else game.go(PcPreMatchScreen(game))
    }

    private fun goNav(i: Int) {
        game.go(when (i) {
            0 -> PcOfficeScreen(game)
            1 -> PcMailScreen(game)
            2 -> PcSquadScreen(game)
            3 -> PcMarketScreen(game)
            4 -> PcFinanceScreen(game)
            5 -> PcBizScreen(game)
            6 -> PcStadiumScreen(game)
            7 -> PcCompetitionsScreen(game)
            8 -> PcTableScreen(game)
            9 -> PcFederationScreen(game)
            else -> PcHistoryScreen(game)
        })
    }

    /** Επόμενη μέρα (ή συνέχεια ως τον αγώνα). Δείχνει τη σύνοψη της μέρας. */
    fun advanceDay(ff: Boolean) {
        val d = c.daily
        val fresh = mutableListOf<gr.algominds.proedros.logic.Mail>()
        val exp = mutableListOf<String>()
        var days = 0
        do {
            val rep = d.nextDay(); days++
            fresh += rep.newMails; exp += rep.expired
            val stop = c.pendingCourt != null || rep.newMails.any { it.deadline - d.today <= 1 || it.kind == "finance_alarm" || it.kind == "family_crisis" || it.kind == "blackmail" }
        } while (ff && !d.matchToday && !stop && days < 10)
        a.play("paper", 0.5f)
        game.save()
        if (c.pendingCourt != null) { game.go(PcOfficeScreen(game)); return }
        ui.show(daySummary(fresh, exp, days))
    }

    fun daySummary(fresh: List<gr.algominds.proedros.logic.Mail>, exp: List<String>, days: Int): gr.algominds.proedros.logic.Dialog {
        val d = c.daily
        val sb = StringBuilder()
        sb.append(if (d.matchToday) "Σήμερα είναι μέρα αγώνα!" else "Αγώνας σε ${d.daysLeft()} ${if (d.daysLeft() == 1) "μέρα" else "μέρες"}.")
        if (days > 1) sb.append(" Πέρασαν $days μέρες.")
        sb.append("\n")
        val live = fresh.filter { !it.done }
        if (live.isNotEmpty()) {
            sb.append("\n✉ ${live.size} ${if (live.size == 1) "νέο email" else "νέα email"}:\n")
            for (m in live.take(6)) sb.append("• ").append(gr.algominds.proedros.logic.MailBook.view(c, m).subject).append(if (m.deadline - d.today <= 1) "  (ΕΠΕΙΓΟΝ)" else "").append('\n')
        } else sb.append("\nΚανένα νέο email. Ύποπτη ησυχία.\n")
        if (exp.isNotEmpty()) {
            sb.append("\nΈληξαν χωρίς δική σου απάντηση:\n")
            for (e in exp.take(4)) sb.append("• ").append(e).append('\n')
        }
        return gr.algominds.proedros.logic.Dialog(d.dateLong(), sb.toString().trimEnd(), listOfNotNull(
            if (live.isNotEmpty()) gr.algominds.proedros.logic.Choice("Στο email") { game.go(PcMailScreen(game)); null } else null,
            gr.algominds.proedros.logic.Choice(if (d.matchToday) "Στο γραφείο" else "Συνέχεια") { null },
        ))
    }

    private fun topBar() {
        val W = ui.W; val H = ui.H
        val x0 = SIDE; val y0 = H - TOP
        ui.fill(x0, y0, W - x0, TOP, Assets.CARD)
        ui.fill(x0, y0, W - x0, 3f, Assets.RED)
        ui.image(a.portraits[c.portrait], x0 + 16f, y0 + 12f, 72f, 72f)
        ui.text(c.name, x0 + 100f, H - 14f, a.fBold, Assets.TEXT, 255f)
        ui.text(c.profession.title, x0 + 100f, H - 46f, a.fSmall, Assets.MUTED, 255f)
        ui.text(c.temperament.title, x0 + 100f, H - 70f, a.fSmall, Assets.MUTED, 255f)
        var x = x0 + 368f
        val gw = 152f
        pcGauge(this, x, y0 + 16f, gw, "Οπαδοί", c.fans, fanCol(c.fanState()), "Διάθεση οπαδών. Στο κόκκινο κάνουν ζημιές. Πολύ χαμηλά για πολύ καιρό σε διώχνουν."); x += gw + 16f
        pcGauge(this, x, y0 + 16f, gw, "Θερμοκρασία", c.heat, heatCol(c.heat), "Πόσο σε κοιτάζει η δικαιοσύνη. Στο 60+ έρχονται έρευνες, στο 100 δίωξη."); x += gw + 16f
        pcGauge(this, x, y0 + 16f, gw, "Ηθικό", c.morale, if (c.morale >= 55) Assets.GREEN else if (c.morale >= 35) Assets.ORANGE else Assets.RED, "Ηθικό παικτών. Ανεβάζει ή ρίχνει την απόδοση."); x += gw + 26f
        val sw = W - x - 250f
        ui.text("Σεζόν ${c.season} · ${c.position()}η θέση · ${c.teams[0].pts} β.", x, H - 14f, a.fBold, Assets.TEXT, sw)
        ui.text(if (gr.algominds.proedros.logic.Daily.on) "${c.daily.dateShort(c.daily.today)} · ${shortWeek(c)}" else shortWeek(c), x, H - 48f, a.fSmall, Assets.MUTED, sw, Align.left, true)
        ui.text("ΤΑΜΕΙΟ", W - 240f, H - 16f, a.fSmall, Assets.MUTED, 220f, Align.right)
        if (gr.algominds.proedros.logic.Daily.on) ui.text("τσέπη ${Career.eur(c.daily.wallet)}", W - 250f, H - 70f, a.fSmall, Assets.GOLD.cpy().lerp(Assets.MUTED, 0.4f), 230f, Align.right)
        ui.text(Career.eur(c.money), W - 250f, H - 44f, a.fMid, if (c.money < 0) Assets.RED else Assets.GOLD, 230f, Align.right)
    }
}

/** Σύντομη περιγραφή εβδομάδας για στενούς χώρους. */
fun shortWeek(c: Career): String {
    val w = c.week()
    return when (w.kind) {
        WeekKind.LEAGUE -> c.leagueLabel(w.leagueRound)
        WeekKind.CUP -> "Κύπελλο · ${gr.algominds.proedros.logic.Stages.cup[w.stage]}"
        WeekKind.EURO -> "${c.euroComp.short} · " + if (w.stage in 2..9) "όμιλος ${w.stage - 1}/8" else gr.algominds.proedros.logic.Stages.euro(w.stage)
    }
}

fun fanCol(s: Int): Color = when (s) { 2 -> Assets.GREEN; 1 -> Assets.ORANGE; else -> Assets.RED }
fun heatCol(h: Int): Color = when { h >= 70 -> Assets.RED; h >= 40 -> Assets.ORANGE; else -> Assets.GREEN }
fun tColor(id: Int): Color = if (id < 100) Color.valueOf(Teams.defs[id].colorHex) else Color.valueOf(gr.algominds.proedros.logic.Foreign.all[id - 100].colorHex)
fun kindColor(k: WeekKind): Color = when (k) { WeekKind.LEAGUE -> Assets.MUTED; WeekKind.CUP -> Assets.ORANGE; WeekKind.EURO -> Assets.GOLD }

fun pcGauge(s: BaseScreen, x: Float, y: Float, w: Float, label: String, v: Int, col: Color, tip: String? = null) {
    val ui = s.ui; val a = s.a
    ui.text(label, x, y + 60f, a.fSmall, Assets.MUTED, w)
    ui.panel(x, y + 8f, w, 22f, Assets.BG)
    val fw = (w - 6f) * (v.coerceIn(0, 100) / 100f)
    if (fw > 8f) ui.panel(x + 3f, y + 11f, fw, 16f, col)
    ui.text("$v", x + w - 40f, y + 60f, a.fSmall, Assets.TEXT, 40f, Align.right)
    if (tip != null) ui.area(x, y, w, 64f, tip)
}

/** Τίτλος ενότητας με κόκκινη γραμμή. Επιστρέφει το νέο «πάνω». */
fun pcSection(s: BaseScreen, title: String, x: Float, top: Float, w: Float): Float {
    s.ui.text(gr.algominds.proedros.logic.Greek.caps(title), x, top, s.a.fBold, Assets.GOLD, w)
    s.ui.fill(x, top - 36f, 60f, 3f, Assets.RED)
    return top - 50f
}

/** Απλό γράφημα γραμμής. */
fun pcLineChart(s: BaseScreen, x: Float, y: Float, w: Float, h: Float, values: List<Int>, col: Color) {
    val ui = s.ui
    ui.panel(x, y, w, h, Assets.CARD)
    if (values.size < 2) { ui.text("Δεν υπάρχουν ακόμα αρκετά στοιχεία.", x + 20f, y + h / 2f + 10f, s.a.fSmall, Assets.MUTED); return }
    val lo = values.min(); val hi = values.max()
    val span = (hi - lo).coerceAtLeast(1)
    val mn = (lo - span * 0.1f); val mx = (hi + span * 0.1f)
    val padL = 16f; val padT = 40f; val padB = 34f
    fun px(i: Int) = x + padL + (w - padL * 2) * i / (values.size - 1)
    fun py(v: Int) = y + padB + (h - padT - padB) * ((v - mn) / (mx - mn))
    if (lo < 0 && hi > 0) ui.fill(x + padL, py(0), w - padL * 2, 1.5f, Assets.RED)
    for (i in 1 until values.size) {
        val x0 = px(i - 1); val y0 = py(values[i - 1]); val x1 = px(i); val y1 = py(values[i])
        val steps = (kotlin.math.abs(x1 - x0) / 3f).toInt().coerceIn(4, 40)
        for (k in 0..steps) { val t = k / steps.toFloat(); ui.dot(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, 2.2f, col) }
    }
    ui.dot(px(values.size - 1), py(values.last()), 6f, col)
    ui.text("μέγιστο ${Career.eur(hi)}", x + 14f, y + h - 10f, s.a.fSmall, Assets.MUTED, w / 2f)
    ui.text("ελάχιστο ${Career.eur(lo)}", x + 14f, y + 26f, s.a.fSmall, Assets.MUTED, w / 2f)
    ui.text("τώρα ${Career.eur(values.last())}", x + w / 2f, y + h - 10f, s.a.fSmall, col, w / 2f - 14f, Align.right)
}

/** Μικρό «σήμα» ομάδας: χρωματιστό ορθογώνιο. */
fun pcChip(s: BaseScreen, id: Int, x: Float, y: Float, h: Float) {
    s.ui.panel(x, y, h * 0.55f, h, tColor(id))
    if (id == Teams.OURS) s.ui.fill(x + h * 0.18f, y + 3f, h * 0.18f, h - 6f, Assets.RED)
}

/** Φόρμα: έως 5 κουτάκια Ν/Ι/Η. */
fun pcForm(s: BaseScreen, form: String, x: Float, y: Float) {
    var xx = x
    for (ch in form) {
        val col = when (ch) { 'Ν' -> Assets.GREEN; 'Ι' -> Assets.ORANGE; else -> Assets.RED }
        s.ui.panel(xx, y, 26f, 26f, col)
        s.ui.text(ch.toString(), xx, y + 21f, s.a.fSmall, Assets.TEXT, 26f, Align.center)
        xx += 30f
    }
}
