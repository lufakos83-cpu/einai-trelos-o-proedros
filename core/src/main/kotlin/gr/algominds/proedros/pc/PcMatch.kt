package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.PitchView
import gr.algominds.proedros.ShootoutView
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.MatchSim
import gr.algominds.proedros.logic.Result
import gr.algominds.proedros.logic.TeamRec
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.Temperament
import gr.algominds.proedros.logic.Texts
import gr.algominds.proedros.logic.WeekKind
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Ο αγώνας στο PC. Ο «σκηνοθέτης» τρέχει γρήγορα στα νεκρά λεπτά και παγώνει στις φάσεις:
 * η μπάλα ταξιδεύει προς την εστία, η κερκίδα ανεβαίνει, και μετά έρχεται η κατάληξη.
 * Στο πλάι: στατιστικά, μπάρα πίεσης, ζωντανά τα άλλα γήπεδα και η «βαθμολογία αν τελείωνε τώρα».
 */
class PcMatchScreen(game: ProedrosGame) : BaseScreen(game) {
    private val sim = MatchSim(c)
    private val o = c.opp()
    private val home = c.isHome()
    private val others: List<Result> = c.prepareLiveRound()
    /** Λεπτά των γκολ στα άλλα γήπεδα: (λεπτό, δείκτης αγώνα, γηπεδούχος). */
    private val otherGoals: List<Triple<Int, Int, Boolean>> = others.flatMapIndexed { i, r ->
        List(r.hg) { Triple(c.rnd.nextInt(2, 91), i, true) } + List(r.ag) { Triple(c.rnd.nextInt(2, 91), i, false) }
    }.sortedBy { it.first }
    private var tickerFlash = 0f
    private var tickerText = ""

    private var acc = 0f
    /** 0 σκηνοθέτης, 1 γρήγορα, 2 στο τέλος. */
    private var mode = 0
    private var goalFlash = 0f
    private var goalOurs = true
    private var goalScorer = ""
    private var halftime = false
    private var halftimeDone = false
    private var refDone = false
    private var playersDone = false
    private var tab = 0
    private var reaction: String? = null
    private var momentText: String? = null
    private var feedScroll = 0f

    /** Φάση σε εξέλιξη: το γεγονός περιμένει να «παιχτεί» πριν φανεί. */
    private var pending: Triple<Int, String, Int>? = null
    private var buildT = 0f
    private var buildLen = 0f
    private var buildLines = listOf<String>()
    private var shown = 0
    private var dispUs = 0
    private var dispThem = 0
    private var resultFlash = 0f
    private var resultText = ""
    private var drumT = 0f
    private var chantT = 6f

    private var possUs = 1f
    private var possThem = 1f
    private var shotsUs = 0
    private var shotsThem = 0
    /** Πίεση: -1 αυτοί, +1 εμείς. */
    private var momentum = 0f

    /** Το ζωντανό γήπεδο (κοινό με την άλλη πλατφόρμα). */
    private val pv = PitchView(c.rnd, home)
    private var attackUs = true
    private var goalTotal = 1f
    private val so by lazy { ShootoutView(c, sim, pv, o.short, home) }
    private val momHist = FloatArray(96)
    private var flaresDone = false
    private val confetti = Array(70) { floatArrayOf(0f, 0f, 0f, 0f) }

    override fun show() { a.musicOn(false); a.crowdOn(true); a.play("whistle") }
    override fun back() {}

    private val ourCol = Color.valueOf("1c3f94")
    private val ourCol2 = Color.valueOf("a50044")
    private val theirCol = tColor(o.id).let {
        fun dist(c1: Color, c2: Color) = abs(c1.r - c2.r) + abs(c1.g - c2.g) + abs(c1.b - c2.b)
        if (dist(it, ourCol) < 0.55f || dist(it, ourCol2) < 0.45f || dist(it, Color(0.2f, 0.5f, 0.2f, 1f)) < 0.4f) Color(0.95f, 0.95f, 0.92f, 1f) else it
    }

    private val stakesHigh = o.bigness >= 2 || o.id == Teams.DERBY || c.week().kind != WeekKind.LEAGUE || c.inPlayoffs()

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        update(delta)
        animate(delta)
        val tense = !sim.finished && sim.minute >= 80 && abs(dispUs - dispThem) <= 1

        // ---- Πίνακας σκορ ----
        val sbH = 112f
        ui.fill(0f, H - sbH, W, sbH, Assets.CARD)
        ui.fill(0f, H - sbH, W, 3f, kindColor(c.week().kind))
        val hn = if (home) "Πουθεναϊκός FC" else o.name
        val an = if (home) o.name else "Πουθεναϊκός FC"
        val hg = if (home) dispUs else dispThem
        val ag = if (home) dispThem else dispUs
        val cx = W / 2f
        pcChip(this, if (home) Teams.OURS else o.id, cx - 190f, H - 86f, 60f)
        ui.text(hn, 30f, H - 34f, a.fBig, Assets.TEXT, cx - 240f, Align.right)
        val pulse = if (tense) (sin(ui.time * 6f) * 0.5f + 0.5f) * 0.35f else 0f
        ui.panel(cx - 120f, H - 100f, 240f, 88f, Color(Assets.BG).lerp(Assets.RED, pulse))
        ui.text("$hg - $ag", cx - 120f, H - 26f, a.fHuge, Assets.TEXT, 240f, Align.center)
        pcChip(this, if (home) o.id else Teams.OURS, cx + 157f, H - 86f, 60f)
        ui.text(an, cx + 210f, H - 34f, a.fBig, Assets.TEXT, cx - 240f)
        val clock = if (sim.finished && pending == null) "ΤΕΛΙΚΟ" else if (halftime) "ΗΜΙΧΡΟΝΟ" else "${shownMinute()}'"
        ui.text(clock, 30f, H - 76f, a.fMid, if (tense) Assets.RED else Assets.GOLD, cx - 240f, Align.right)
        ui.text(c.weekLabel(), cx + 210f, H - 80f, a.fSmall, kindColor(c.week().kind), cx - 240f)

        // ---- Γήπεδο ----
        val px = 24f; val py = 104f
        val pw = W - 520f - 48f; val ph = H - sbH - py - 46f
        drawPitch(px, py, pw, ph)
        drawMomentum(px, py + ph + 10f, pw)

        // Φάση σε εξέλιξη: περιγραφή στο κάτω μέρος του γηπέδου
        if (pending != null) {
            val k = (buildT / buildLen).coerceIn(0f, 1f)
            val idx = min(buildLines.size - 1, (k * buildLines.size).toInt())
            val line = buildLines[idx]
            val bw = min(pw - 80f, ui.measure(line, a.fMid) + 60f)
            ui.panel(px + (pw - bw) / 2f, py + 24f, bw, 64f, Color(0.03f, 0.05f, 0.12f, 0.85f))
            ui.text(line, px, py + 70f, a.fMid, Assets.TEXT, pw, Align.center)
        }
        if (resultFlash > 0f && goalFlash <= 0f) {
            val al = min(1f, resultFlash * 2f)
            ui.panel(px + pw * 0.2f, py + ph / 2f - 50f, pw * 0.6f, 100f, Color(0.03f, 0.05f, 0.12f, 0.85f * al))
            ui.text(resultText, px, py + ph / 2f + 22f, a.fBig, Color(1f, 1f, 1f, al), pw, Align.center)
        }
        if (goalFlash > 0f) drawGoal(px, py, pw, ph)

        // ---- Δεξιά στήλη ----
        val rx = W - 520f; val rw = 496f
        if (sim.shootout) { ui.card(rx, py, rw, ph + 36f); so.draw(ui, a, rx + 24f, py + ph + 10f, rw - 48f, false) } else drawSide(rx, py, rw, ph + 36f)

        // ---- Κάτω μπάρα ----
        ui.text("Διαιτητής: ${c.referee().name}", px, 70f, a.fSmall, Assets.MUTED, 520f)
        val tags = mutableListOf<String>()
        if (c.setup.fixedWin) tags += "στημένο"; if (c.setup.refBought) tags += "φάκελος"; if (c.setup.varBought) tags += "VAR"
        if (c.setup.sold) tags += "πουλημένο"; if (c.setup.soldDraw) tags += "συμφωνία Χ"
        if (c.setup.forcedMode > 0) tags += "επέβαλες τον ${c.setup.forcedName}"
        if (tags.isNotEmpty()) ui.text("Παρασκήνιο: ${tags.joinToString(", ")}", px, 112f, a.fSmall, Assets.ORANGE, 700f)

        when {
            sim.momentPending && pending == null && goalFlash <= 0f -> momentPanel(px, py, pw, ph)
            momentText != null -> {
                infoPanel(momentText!!, px, py, pw, ph)
                if (ui.button("Συνέχεια (Space)", px + pw / 2f - 200f, 22f, 400f, 70f, Assets.GREEN) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) momentText = null
            }
            halftime && !halftimeDone -> halftimePanel(px, py, pw, ph)
            halftime && halftimeDone -> {
                reaction?.let { infoPanel(it, px, py, pw, ph) }
                if (ui.button("Β' ημίχρονο ▶ (Space)", px + pw / 2f - 200f, 22f, 400f, 70f, Assets.GREEN) || ui.key(Input.Keys.SPACE)) { halftime = false; a.play("whistle") }
            }
            sim.finished && pending == null && goalFlash <= 0f -> {
                if (ui.button("Η φυλλάδα της επομένης ▶ (Space)", px + pw / 2f - 260f, 22f, 520f, 70f, Assets.RED) || ui.key(Input.Keys.SPACE) || ui.key(Input.Keys.ENTER)) {
                    a.crowdOn(false)
                    val report = c.finishWeek(sim.us, sim.them, sim.scorers, sim.halftimePrim, sim.abandoned, sim.oppScorers, sim.motm, sim.facts())
                    a.play("paper")
                    game.go(PcNewsScreen(game, report))
                }
            }
            else -> {
                if (ui.button("Ο πρόεδρος (${sim.presidentLeft}) · P", px, 22f, 280f, 64f, Assets.GOLD.cpy().lerp(Assets.RED, 0.45f), sim.canPresident(), tip = "Τηλέφωνο στον πάγκο, τέταρτος διαιτητής, δηλώσεις, αποχώρηση") || (sim.canPresident() && ui.key(44 /* Input.Keys.P */))) ui.show(sim.presidentDialog())
                val bw = 170f
                val x0 = px + pw - bw * 3 - 24f
                for ((i, lbl) in listOf("Σκηνοθέτης", "Γρήγορα", "Στο τέλος ▶▶").withIndex()) {
                    val tip = when (i) { 0 -> "Κυλάει γρήγορα στα νεκρά και σταματάει στις φάσεις"; 1 -> "Οι φάσεις παίζονται πιο σύντομα"; else -> "Μέχρι την επόμενη κρίσιμη στιγμή" }
                    if (ui.button(lbl, x0 + i * (bw + 12f), 22f, bw, 64f, if (mode == i) Assets.RED else Assets.CARD2, tip = "$tip · πλήκτρο ${i + 1}") || ui.key(Input.Keys.NUM_1 + i)) mode = i
                }
            }
        }
        if (tense) {
            drumT -= delta
            if (drumT <= 0f) { a.play("drum", 0.5f); drumT = 1.6f }
        }
    }

    private fun shownMinute(): Int = pending?.first ?: sim.minute

    // ---------- Χρόνος και σκηνοθεσία ----------

    private fun update(delta: Float) {
        if (sim.abandoned || c.setup.walkOff > 0) { dispUs = sim.us; dispThem = sim.them }
        if (ui.dialog != null) return
        if (sim.shootout) { so.update(delta); return }
        if (tickerFlash > 0f) tickerFlash -= delta
        if (resultFlash > 0f) resultFlash -= delta
        if (goalFlash > 0f) { goalFlash -= delta; updateConfetti(delta); return }
        if (pending != null) {
            buildT += delta
            val k = buildT / buildLen
            a.crowdLevel(0.4f + 0.6f * k)
            if (buildT >= buildLen) reveal()
            return
        }
        a.crowdLevel(0.35f + abs(momentum) * 0.2f)
        if (halftime || sim.finished || sim.momentPending || momentText != null) { shown = sim.events.size; return }
        chantT -= delta
        if (chantT <= 0f) { if (home && dispUs >= dispThem) a.play("chant", 0.35f); chantT = 9f + c.rnd.nextFloat() * 8f }
        val rate = when (mode) { 0 -> if (sim.minute >= 80 && abs(dispUs - dispThem) <= 1) 1.6f else 4.5f; 1 -> 14f; else -> 60f }
        acc += delta * rate
        while (acc >= 1f && !sim.finished) {
            if (sim.atHalftime && !halftimeDone) { halftime = true; a.play("whistle"); toCenter(); return }
            acc -= 1f
            val before = sim.minute
            val ev = sim.step()
            momHist[sim.minute.coerceIn(0, 95)] = momentum
            otherGoalsUpTo(sim.minute, before)
            if (ev == null) { newTarget(0); continue }
            when (ev.third) {
                1, -1, 4, -4 -> { startBuild(ev); acc = 0f; return }
                6, -6, 7, -7 -> { startVar(ev); acc = 0f; return }
                8 -> { a.play("whistle"); toCenter(); resultText = "ΠΑΡΑΤΑΣΗ!"; resultFlash = 1.8f; shown = sim.events.size; acc = 0f; return }
                9 -> { a.play("whistle"); mode = 0; shown = sim.events.size; acc = 0f; return }
                2 -> { a.play("whistle"); mode = 0; acc = 0f; shown = sim.events.size; return }
                else -> { shown = sim.events.size; newTarget(0) }
            }
            if (sim.atHalftime && !halftimeDone) { halftime = true; a.play("whistle"); toCenter(); return }
            if (sim.finished) { a.play("whistle"); toCenter(); return }
        }
    }

    private fun otherGoalsUpTo(now: Int, before: Int) {
        for ((m, i, _) in otherGoals) if (m in (before + 1)..now) {
            val r = others[i]
            val hgl = otherGoals.count { it.second == i && it.third && it.first <= now }
            val agl = otherGoals.count { it.second == i && !it.third && it.first <= now }
            tickerText = "ΓΚΟΛ! ${Teams.defs[r.home].short} $hgl-$agl ${Teams.defs[r.away].short}"
            tickerFlash = 3f
        }
    }

    private fun startBuild(ev: Triple<Int, String, Int>) {
        pending = ev
        val ours = ev.third > 0
        val who = sim.lastAttacker
        buildLines = if (ours) listOf(
            listOf("Ο Πουθεναϊκός κλέβει την μπάλα στο κέντρο...", "Γρήγορη αντεπίθεση των Πανθήρων...", "Σέντρα από τα δεξιά...", "Ο Πουθεναϊκός πιέζει ψηλά...", "Μακρινή μπαλιά από την άμυνα...").random(c.rnd),
            listOf("Η μπάλα στον $who...", "Ο $who ξεφεύγει από τον αμυντικό...", "Ο $who μπαίνει στην περιοχή...", "Ο $who έχει χώρο...").random(c.rnd),
            listOf("ΣΟΥΤ!", "ΚΕΦΑΛΙΑ!", "ΠΛΑΣΑΡΕΙ!", "ΤΟ ΔΟΚΙΜΑΖΕΙ!").random(c.rnd),
        ) else listOf(
            listOf("Επίθεση ${o.gen}...", "Κόντρα ${o.gen}...", "Λάθος της άμυνάς μας...", "Η μπάλα χάνεται στο κέντρο...").random(c.rnd),
            listOf("Ο $who πάει μόνος του...", "Ο $who βρίσκει χώρο...", "Η μπάλα στον $who μέσα στην περιοχή...").random(c.rnd),
            listOf("ΣΟΥΤ!", "ΚΕΦΑΛΙΑ!", "ΤΟ ΔΟΚΙΜΑΖΕΙ!").random(c.rnd),
        )
        buildLen = when (mode) { 0 -> if (ev.third == 1 || ev.third == -1) 2.6f else 1.9f; 1 -> 0.9f; else -> 0.4f } * (if (stakesHigh) 1.15f else 1f)
        buildT = 0f
        attackUs = ours
        pv.build(ours, 0.3f + c.rnd.nextFloat() * 0.4f)
        if (ours) shotsUs++ else shotsThem++
        momentum = (momentum + if (ours) 0.35f else -0.35f).coerceIn(-1f, 1f)
    }

    /** Έλεγχος VAR: λίγα δευτερόλεπτα αγωνίας πριν την απόφαση. */
    private fun startVar(ev: Triple<Int, String, Int>) {
        pending = ev
        buildLines = listOf("Ο διαιτητής βάζει το χέρι στο αυτί...", "ΕΛΕΓΧΟΣ VAR...", "Ο διαιτητής πηγαίνει στο μόνιτορ...")
        buildLen = when (mode) { 0 -> 2.8f; 1 -> 1.2f; else -> 0.5f }
        buildT = 0f
        a.play("whistle", 0.6f)
    }

    private fun reveal() {
        val ev = pending ?: return
        pending = null
        shown = sim.events.size
        when (ev.third) {
            1 -> { dispUs++; goalOurs = true; goalScorer = sim.lastAttacker.ifEmpty { sim.scorers.lastOrNull() ?: "" }; goalFlash = when (mode) { 0 -> 3.2f; 1 -> 1.8f; else -> 0.8f }; goalTotal = goalFlash; pv.shot(true, 0, goalFlash); a.play("goal"); a.play("roar", 0.9f); spawnConfetti() }
            -1 -> { dispThem++; goalOurs = false; goalScorer = sim.oppScorers.lastOrNull() ?: ""; goalFlash = when (mode) { 0 -> 2.6f; 1 -> 1.4f; else -> 0.7f }; goalTotal = goalFlash; pv.shot(false, 0, goalFlash); a.play("boo"); a.crowdLevel(0.1f) }
            4 -> { resultText = when { ev.second.contains("ΔΟΚΑΡΙ") -> "ΔΟΚΑΡΙ!"; ev.second.contains("ΑΠΟΚΡΟΥΣΗ") -> "ΑΠΟΚΡΟΥΣΗ!"; else -> "ΑΟΥΤ... για λίγο!" }; resultFlash = if (mode == 0) 1.4f else 0.6f; a.play("ooh", 0.9f); pv.shot(true, when { ev.second.contains("ΔΟΚΑΡΙ") -> 1; ev.second.contains("ΑΠΟΚΡΟΥΣΗ") -> 2; else -> 3 }, 0f) }
            6 -> { dispUs = (dispUs - 1).coerceAtLeast(0); resultText = "ΑΚΥΡΩΘΗΚΕ ΑΠΟ ΤΟ VAR!"; resultFlash = if (mode == 0) 1.8f else 0.8f; a.play("boo") }
            -6 -> { dispThem = (dispThem - 1).coerceAtLeast(0); resultText = "VAR: ΑΚΥΡΩΣΗ ΤΟΥ ΓΚΟΛ ΤΟΥΣ!"; resultFlash = if (mode == 0) 1.8f else 0.8f; a.play("roar", 0.8f) }
            7, -7 -> { resultText = "Το γκολ ΜΕΤΡΑΕΙ"; resultFlash = if (mode == 0) 1.2f else 0.6f; a.play(if (ev.third > 0) "applause" else "boo", 0.6f) }
            -4 -> { resultText = when { ev.second.contains("ΔΟΚΑΡΙ") -> "ΔΟΚΑΡΙ! Γλιτώσαμε!"; ev.second.contains("γραμμή") -> "ΣΤΗ ΓΡΑΜΜΗ!"; else -> "Γλιτώσαμε..." }; resultFlash = if (mode == 0) 1.4f else 0.6f; a.play("applause", 0.6f); pv.shot(false, when { ev.second.contains("ΔΟΚΑΡΙ") -> 1; ev.second.contains("γραμμή") -> 2; else -> 3 }, 0f) }
        }
        if (sim.atHalftime && !halftimeDone) { halftime = true; a.play("whistle"); toCenter() }
        if (sim.finished) { a.play("whistle") }
    }

    private fun toCenter() { pv.reset(true) }

    private fun newTarget(type: Int) {
        val r = c.rnd
        if (r.nextFloat() < 0.55f) {
            val (pa, pb) = c.goalRates(if (sim.minute > 45) sim.halftimeBoost else 0, if (sim.minute > 45) sim.refBias else 0)
            attackUs = r.nextFloat() < pa / (pa + pb)
            val deep = r.nextFloat() * 0.85f
            pv.roam(attackUs, if (attackUs) 0.5f + deep * 0.42f else 0.5f - deep * 0.42f, 0.12f + r.nextFloat() * 0.76f)
            momentum = (momentum * 0.9f + (if (attackUs) 0.04f else -0.04f)).coerceIn(-1f, 1f)
        }
        if (attackUs) possUs += 1f else possThem += 1f
    }

    private fun spawnConfetti() {
        for (p in confetti) { p[0] = c.rnd.nextFloat(); p[1] = 1f + c.rnd.nextFloat() * 0.3f; p[2] = (c.rnd.nextFloat() - 0.5f) * 0.1f; p[3] = 0.25f + c.rnd.nextFloat() * 0.35f }
    }

    private fun updateConfetti(delta: Float) {
        if (!goalOurs) return
        for (p in confetti) { p[0] += p[2] * delta; p[1] -= p[3] * delta }
    }

    private fun animate(delta: Float) {
        if (c.setup.crowdFired && !flaresDone) { pv.flares = 1f; flaresDone = true }
        pv.update(delta, if (pending != null) buildLen else 1f)
    }

    // ---------- Σχέδιο ----------

    private fun drawPitch(x: Float, y: Float, w: Float, h: Float) {
        val dim = halftime || (sim.finished && pending == null)
        pv.draw(ui, a, x, y, w, h, false, ourCol, theirCol, dim, ui.time)
        drawScorebug(x + 20f, y + h - 60f)
    }

    /** Ταμπέλα σκορ σαν τηλεοπτική μετάδοση. */
    private fun drawScorebug(x: Float, y: Float) {
        ui.panel(x, y, 280f, 44f, Assets.OUTLINE)
        val l = if (home) "ΠΟΥ" else o.short.take(3).uppercase(); val r = if (home) o.short.take(3).uppercase() else "ΠΟΥ"
        ui.fill(x + 6f, y + 6f, 8f, 32f, if (home) ourCol else theirCol); ui.text(l, x + 20f, y + 34f, a.fBold, Assets.TEXT, 60f)
        ui.panel(x + 82f, y + 4f, 70f, 36f, Assets.TEXT); ui.text(if (home) "$dispUs-$dispThem" else "$dispThem-$dispUs", x + 82f, y + 35f, a.fBold, Assets.INK, 70f, Align.center)
        ui.text(r, x + 160f, y + 34f, a.fBold, Assets.TEXT, 60f); ui.fill(x + 214f, y + 6f, 8f, 32f, if (home) theirCol else ourCol)
        ui.text("${shownMinute()}'", x + 226f, y + 34f, a.fBold, Assets.GOLD, 50f, Align.right)
    }

    private fun drawMomentum(x: Float, y: Float, w: Float) {
        ui.text("ΠΙΕΣΗ", x, y + 24f, a.fSmall, Assets.MUTED, 100f)
        ui.momentumWave(x + 90f, y - 2f, w - 90f, 28f, momHist, sim.minute, ourCol, theirCol)
    }

    private fun drawGoal(x: Float, y: Float, w: Float, h: Float) {
        val el = goalTotal - goalFlash
        val big = (if (el < 1.1f) 1f else 1f - (el - 1.1f) / 0.35f).coerceIn(0f, 1f)
        if (big <= 0f) {
            // ο πανηγυρισμός φαίνεται στο γήπεδο: μένει μόνο ένα μικρό πανό
            ui.panel(x + w * 0.25f, y + 60f, w * 0.5f, 50f, if (goalOurs) Assets.GOLD else Assets.RED)
            ui.text((if (goalOurs) "ΓΚΟΛ · " else "Γκολ ${o.gen} · ") + goalScorer, x + w * 0.25f, y + 98f, a.fBold, if (goalOurs) Assets.INK else Assets.TEXT, w * 0.5f, Align.center)
            return
        }
        val al = big
        if (goalOurs) {
            ui.fill(x, y, w, h, Color(0.95f, 0.75f, 0.1f, 0.25f * al))
            for (p in confetti) {
                if (p[1] < 0f || p[1] > 0.96f) continue
                val col = if ((p[3] * 100).toInt() % 2 == 0) ourCol else ourCol2
                ui.panel(x + p[0] * w, y + p[1] * h, 10f, 16f, Color(col.r, col.g, col.b, al))
            }
            val sc = 1f + 0.05f * sin(ui.time * 10f)
            ui.burst(x + w / 2f, y + h / 2f, min(w, h * 1.6f) * 0.9f * sc, al)
            ui.text("ΓΚΟΟΟΟΛ!", x + 4f, y + h / 2f + 66f, a.fTitle, Assets.OUTLINE, w, Align.center)
            ui.text("ΓΚΟΟΟΟΛ!", x, y + h / 2f + 70f, a.fTitle, Assets.TEXT, w, Align.center)
            ui.panel(x + w * 0.3f, y + h / 2f - 84f, w * 0.4f, 58f, Assets.OUTLINE)
            ui.text("$goalScorer · ${sim.minute}'", x, y + h / 2f - 40f, a.fMid, Assets.GOLD, w, Align.center)
        } else {
            ui.fill(x, y, w, h, Color(0f, 0f, 0f, 0.4f * al))
            ui.panel(x + w * 0.2f, y + h / 2f - 70f, w * 0.6f, 140f, Color(Assets.RED).also { it.a = 0.9f * al })
            ui.text("Γκολ ${o.gen}", x, y + h / 2f + 40f, a.fBig, Assets.TEXT, w, Align.center)
            ui.text(goalScorer, x, y + h / 2f - 10f, a.fBody, Assets.TEXT, w, Align.center)
        }
    }

    private fun drawSide(x: Float, y: Float, w: Float, h: Float) {
        ui.card(x, y, w, h, Assets.CARD)
        var top = y + h - 22f
        // Στατιστικά
        val pu = (possUs / (possUs + possThem) * 100).toInt()
        fun statRow(label: String, l: Int, r: Int, pct: Boolean = false) {
            ui.text(if (pct) "$l%" else "$l", x + 22f, top, a.fBold, Assets.TEXT, 70f)
            ui.text(label, x, top, a.fSmall, Assets.MUTED, w, Align.center)
            ui.text(if (pct) "$r%" else "$r", x + w - 92f, top, a.fBold, Assets.TEXT, 70f, Align.right)
            val bw = w - 44f; val tot = (l + r).coerceAtLeast(1).toFloat()
            ui.fill(x + 22f, top - 34f, bw * l / tot, 5f, ourCol); ui.fill(x + 22f + bw * l / tot, top - 34f, bw * r / tot, 5f, theirCol)
            top -= 48f
        }
        statRow("Κατοχή", pu, 100 - pu, true)
        statRow("Τελικές", shotsUs, shotsThem)

        // Άλλα γήπεδα και «βαθμολογία αν τελείωνε τώρα»
        if (others.isNotEmpty()) {
            ui.fill(x + 22f, top + 6f, w - 44f, 1.5f, Assets.CARD3)
            ui.text("ΣΤΑ ΑΛΛΑ ΓΗΠΕΔΑ", x + 22f, top - 6f, a.fSmall, Assets.MUTED)
            val minute = shownMinute()
            val live = others.mapIndexed { i, r -> Triple(r, otherGoals.count { it.second == i && it.third && it.first <= minute }, otherGoals.count { it.second == i && !it.third && it.first <= minute }) }
            val pos = livePosition(live)
            ui.text("Αν τελείωνε τώρα: ${pos}η θέση", x + 22f, top - 6f, a.fSmall, if (pos <= 4) Assets.GREEN else if (pos >= Teams.N - 1) Assets.RED else Assets.GOLD, w - 44f, Align.right)
            top -= 34f
            if (tickerFlash > 0f) {
                ui.panel(x + 16f, top - 30f, w - 32f, 34f, Color(Assets.GOLD).also { it.a = min(1f, tickerFlash) * 0.9f })
                ui.text(tickerText, x + 26f, top - 6f, a.fSmall, Assets.INK, w - 52f)
                top -= 40f
            }
            val rowH = 22f
            for ((r, hgl, agl) in live) {
                if (top < y + 260f) break
                ui.text("${Teams.defs[r.home].short} $hgl-$agl ${Teams.defs[r.away].short}", x + 22f, top, a.fSmall, Assets.TEXT, w - 44f)
                top -= rowH
            }
            top -= 8f
        }
        ui.fill(x + 22f, top + 6f, w - 44f, 1.5f, Assets.CARD3)
        ui.text("ΖΩΝΤΑΝΗ ΠΕΡΙΓΡΑΦΗ", x + 22f, top - 6f, a.fSmall, Assets.MUTED); top -= 36f
        val events = sim.events.take(shown).reversed()
        val bottom = y + 16f
        feedScroll = (feedScroll + ui.takeScroll() * 40f).coerceIn(0f, max(0f, events.size * 50f - 200f))
        var skip = feedScroll
        for (ev in events) {
            val col = when (ev.third) { 1 -> Assets.GOLD; -1 -> Assets.ORANGE; 2 -> Assets.RED; 3 -> Color(0.95f, 0.85f, 0.35f, 1f); 4 -> Color(0.6f, 0.8f, 1f, 1f); -4 -> Color(1f, 0.7f, 0.6f, 1f); else -> Assets.TEXT }
            val f = if (ev.third == 1 || ev.third == -1 || ev.third == 2) a.fBold else a.fSmall
            val hgt = ui.measure(ev.second, f, w - 110f, true) + 14f
            if (skip > 0f) { skip -= hgt; continue }
            if (top - hgt < bottom) break
            ui.text("${ev.first}'", x + 22f, top, a.fBold, col, 60f)
            ui.text(ev.second, x + 86f, top, f, col, w - 110f, Align.left, true)
            top -= hgt
        }
        if (events.isEmpty()) ui.text("Η μπάλα κυλάει. Η κερκίδα ζεσταίνεται.", x + 22f, top, a.fSmall, Assets.MUTED, w - 44f, Align.left, true)
    }

    /** Θέση μας στη βαθμολογία αν τα αποτελέσματα έμεναν όπως είναι τώρα. */
    private fun livePosition(live: List<Triple<Result, Int, Int>>): Int {
        if (c.week().kind != WeekKind.LEAGUE) return c.position()
        val t = c.teams.map { it.copy() }
        fun ap(h: Int, aw: Int, hg: Int, ag: Int) {
            val th = t[h]; val ta = t[aw]
            th.gf += hg; th.ga += ag; ta.gf += ag; ta.ga += hg
            when { hg > ag -> th.pts += 3; hg < ag -> ta.pts += 3; else -> { th.pts++; ta.pts++ } }
        }
        for ((r, hg, ag) in live) ap(r.home, r.away, hg, ag)
        val oid = o.id
        if (home) ap(Teams.OURS, oid, dispUs, dispThem) else ap(oid, Teams.OURS, dispThem, dispUs)
        return t.sortedWith(compareBy<TeamRec> { it.group }.thenByDescending { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf }).indexOfFirst { it.id == Teams.OURS } + 1
    }

    private fun overlay(x: Float, y: Float, w: Float, h: Float, ow: Float, oh: Float): Pair<Float, Float> {
        val ox = x + (w - ow) / 2f; val oy = y + (h - oh) / 2f
        ui.panel(ox + 5f, oy - 8f, ow, oh, Assets.SHADOW)
        ui.panel(ox, oy, ow, oh, Assets.CARD)
        ui.fill(ox + 28f, oy + oh - 10f, ow - 56f, 5f, Assets.RED)
        return ox to oy
    }

    private fun infoPanel(t: String, x: Float, y: Float, w: Float, h: Float) {
        val ow = min(w - 80f, 820f)
        val th = ui.measure(t, a.fBody, ow - 60f, true) + 70f
        val (ox, oy) = overlay(x, y, w, h, ow, th)
        ui.text(t, ox + 30f, oy + th - 34f, a.fBody, Assets.TEXT, ow - 60f, Align.left, true)
    }

    private fun momentPanel(x: Float, y: Float, w: Float, h: Float) {
        val ow = min(w - 80f, 820f); val oh = 360f
        val (ox, oy) = overlay(x, y, w, h, ow, oh)
        val bw = ow - 60f
        when (sim.momentType) {
            2 -> {
                ui.text("ΕΙΣΒΟΛΗ ΣΤΟΝ ΑΓΩΝΙΣΤΙΚΟ ΧΩΡΟ;", ox + 30f, oy + oh - 34f, a.fMid, Assets.RED, bw)
                ui.text("Αν τους αφήσεις, ο αγώνας θα διακοπεί και θα χαθεί στα χαρτιά, με πρόστιμο και κλειστές πόρτες.", ox + 30f, oy + oh - 92f, a.fBody, Assets.TEXT, bw, Align.left, true)
                if (ui.button("1.  Κατέβα να τους ηρεμήσεις", ox + 30f, oy + 112f, bw, 70f, Assets.BLUE) || ui.key(Input.Keys.NUM_1)) momentText = sim.resolveInvasion(false)
                else if (ui.button("2.  Άσ' τους να κατέβουν", ox + 30f, oy + 28f, bw, 70f, Assets.RED) || ui.key(Input.Keys.NUM_2)) momentText = sim.resolveInvasion(true)
            }
            else -> {
                val forUs = sim.momentType == 0
                ui.text(if (forUs) "ΠΕΝΑΛΤΙ ΥΠΕΡ ΜΑΣ;" else "ΠΕΝΑΛΤΙ ΚΑΤΑ ΜΑΣ;", ox + 30f, oy + oh - 34f, a.fMid, Assets.GOLD, bw)
                ui.text("Ο διαιτητής πηγαίνει στο μόνιτορ. Το κινητό σου καίει στην τσέπη.${if (c.setup.varBought) " Ο «ανιψιός» είναι στη θέση του." else ""}", ox + 30f, oy + oh - 92f, a.fBody, Assets.TEXT, bw, Align.left, true)
                val can = c.money >= 20_000
                if ((ui.button("1.  Τηλεφώνημα στον χειριστή (20.000 €)", ox + 30f, oy + 112f, bw, 70f, Assets.RED, can) || (can && ui.key(Input.Keys.NUM_1)))) resolvePen(true)
                else if (ui.button("2.  Κάθεσαι ήσυχος", ox + 30f, oy + 28f, bw, 70f, Assets.CARD2) || ui.key(Input.Keys.NUM_2)) resolvePen(false)
            }
        }
    }

    private fun resolvePen(call: Boolean) {
        val (given, text) = c.penaltyMoment(sim.momentType == 0, call)
        val forUs = sim.momentType == 0
        val ev = sim.resolvePenalty(given, text)
        momentText = text
        if (given) { pv.build(forUs, 0.5f); if (forUs) shotsUs++ else shotsThem++ }
        if (ev != null && (ev.third == 1 || ev.third == -1)) { shown = sim.events.size; startBuild(ev) }
    }

    private fun halftimePanel(x: Float, y: Float, w: Float, h: Float) {
        val ow = min(w - 60f, 900f); val oh = min(h - 20f, 720f)
        val (ox, oy) = overlay(x, y, w, h, ow, oh)
        ui.text("ΗΜΙΧΡΟΝΟ · ${sim.us}-${sim.them} για εμάς", ox + 30f, oy + oh - 34f, a.fMid, Assets.GOLD, ow - 60f)
        val half = (ow - 72f) / 2f
        val t0 = oy + oh - 140f
        if (ui.button("Αποδυτήρια παικτών${if (playersDone) " ✓" else ""}", ox + 30f, t0, half, 64f, if (tab == 0) Assets.RED else Assets.CARD2) || ui.key(Input.Keys.LEFT)) tab = 0
        if (ui.button("Αποδυτήρια διαιτητή${if (refDone) " ✓" else ""}", ox + 42f + half, t0, half, 64f, if (tab == 1) Assets.RED else Assets.CARD2) || ui.key(Input.Keys.RIGHT)) tab = 1
        val bx = ox + 30f; val bw = ow - 60f; val bh = 52f
        var by = t0 - bh - 16f
        val opts = if (tab == 0) listOf(
            Triple("Τσαμπουκάς: «Θέλω να τρώτε σίδερα!»", Assets.RED, true),
            Triple("Πριμ επί τόπου: 20.000 € αν κερδίσετε", Assets.BLUE, c.money >= 20_000),
            Triple("Φιλότιμο: «Για το χωριό, για τις οικογένειές σας!»", Assets.BLUE, true),
            Triple("Απειλή: «Όποιος δεν τρέξει, του κόβω τον μισθό!»", Assets.RED, true),
            Triple("Βγάζεις το σακάκι: «Αν δεν βγείτε εσείς, βγαίνω εγώ!»", Assets.ORANGE, true),
        ) else listOf(
            Triple("Απειλή: «Ξέρω πού παρκάρεις»", Assets.RED, true),
            Triple("Υπονοούμενο: «Παλιό το αμάξι σου...»", Assets.BLUE, true),
            Triple("Κολακεία: «Ο καλύτερος της Ευρώπης!»", Assets.BLUE, true),
        )
        val done = if (tab == 0) playersDone else refDone
        if (!done) {
            for ((i, op) in opts.withIndex()) {
                if (ui.button("${i + 1}.  ${op.first}", bx, by, bw, bh, op.second, op.third, a.fBody) || (op.third && ui.key(Input.Keys.NUM_1 + i))) { if (tab == 0) speak(i) else ref(i); break }
                by -= bh + 8f
            }
        } else ui.text(reaction ?: "", bx, by + bh, a.fBody, Assets.TEXT, bw, Align.left, true)
        if (ui.button(if (playersDone || refDone) "Τελείωσα (Space)" else "Δεν λέω τίποτα (Space)", bx, oy + 24f, bw, 66f, Assets.GREEN) || ui.key(Input.Keys.SPACE)) {
            halftimeDone = true
            if (!playersDone && !refDone) reaction = "Μπαίνεις, κοιτάς όλους αυστηρά και φεύγεις. Κανείς δεν κατάλαβε τι εννοούσες."
        }
    }

    private fun ref(kind: Int) {
        val (bias, text) = c.halftimeRef(kind, sim.us <= sim.them)
        sim.refBias = bias
        reaction = text
        refDone = true
    }

    private fun speak(kind: Int) {
        val losingOrDraw = sim.us <= sim.them
        val crazy = c.temperament == Temperament.CRAZY
        val s = c.setup
        val boost: Int
        val text: String
        if (s.sold || s.soldDraw) {
            boost = 0
            text = Texts.soldLines.random(c.rnd)
        } else when (kind) {
            0 -> when {
                c.morale < 35 -> { boost = -3; text = Texts.shoutBroken.random(c.rnd) }
                losingOrDraw -> { boost = if (crazy) 6 else 4; text = Texts.shoutWin.random(c.rnd) }
                else -> { boost = 1; text = Texts.shoutLeading.random(c.rnd) }
            }
            1 -> { boost = 4; sim.halftimePrim = 20_000; text = Texts.primLines.random(c.rnd) }
            3, 4 -> { val r = c.x.halftimeExtra(kind, losingOrDraw); boost = r.first; text = r.second }
            else -> if (c.totalSold > 0) { boost = -2; text = Texts.honourBroken.random(c.rnd) }
            else { boost = 3; text = Texts.honourLines.random(c.rnd) }
        }
        sim.halftimeBoost = boost
        reaction = text
        playersDone = true
    }

}
