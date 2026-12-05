package gr.algominds.proedros.m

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
import gr.algominds.proedros.pc.kindColor
import gr.algominds.proedros.pc.tColor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Ο αγώνας στο κινητό. Κάθετο γήπεδο (εμείς επιτιθέμεθα προς τα πάνω), «σκηνοθέτης» που
 * κυλάει γρήγορα στα νεκρά και παγώνει στις φάσεις, μπάρα πίεσης, ζωντανά τα άλλα γήπεδα.
 */
class MMatchScreen(game: ProedrosGame) : BaseScreen(game) {
    private val sim = MatchSim(c)
    private val o = c.opp()
    private val home = c.isHome()
    private val others: List<Result> = c.prepareLiveRound()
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
    /** Κάτω πίνακας: 0 περιγραφή, 1 άλλα γήπεδα. */
    private var lower = 0
    private var feedScroll = 0f

    private var pending: Triple<Int, String, Int>? = null
    private var buildT = 0f
    private var buildLen = 1f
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
    private var momentum = 0f

    /** Το ζωντανό γήπεδο (κοινό με την άλλη πλατφόρμα). */
    private val pv = PitchView(c.rnd, home)
    private var attackUs = true
    private var goalTotal = 1f
    private val so by lazy { ShootoutView(c, sim, pv, o.short, home) }
    private val momHist = FloatArray(96)
    private var flaresDone = false
    private val confetti = Array(60) { floatArrayOf(0f, 0f, 0f, 0f) }

    private val ourCol = Color.valueOf("1c3f94")
    private val ourCol2 = Color.valueOf("a50044")
    private val theirCol = tColor(o.id).let {
        fun dist(c1: Color, c2: Color) = abs(c1.r - c2.r) + abs(c1.g - c2.g) + abs(c1.b - c2.b)
        if (dist(it, ourCol) < 0.55f || dist(it, ourCol2) < 0.45f || dist(it, Color(0.2f, 0.5f, 0.2f, 1f)) < 0.4f) Color(0.95f, 0.95f, 0.92f, 1f) else it
    }
    private val stakesHigh = o.bigness >= 2 || o.id == Teams.DERBY || c.week().kind != WeekKind.LEAGUE || c.inPlayoffs()

    override fun show() { a.musicOn(false); a.crowdOn(true); a.play("whistle") }
    override fun back() {}

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        update(delta)
        animate(delta)
        val tense = !sim.finished && sim.minute >= 80 && abs(dispUs - dispThem) <= 1

        // ---- Πίνακας σκορ ----
        val sbH = 196f
        val sy = H - sbH
        ui.fill(0f, sy, W, sbH, Assets.CARD)
        ui.fill(0f, sy, W, 4f, kindColor(c.week().kind))
        val hid = if (home) Teams.OURS else o.id; val aid = if (home) o.id else Teams.OURS
        val hn = if (home) "Πουθεναϊκός" else o.short; val an = if (home) o.short else "Πουθεναϊκός"
        val hg = if (home) dispUs else dispThem; val ag = if (home) dispThem else dispUs
        val cw = 220f
        ui.fill(20f, H - 62f, 10f, 44f, if (hid == Teams.OURS) ourCol else theirCol)
        ui.text(hn, 40f, H - 26f, a.fBold, Assets.TEXT, (W - cw) / 2f - 50f)
        ui.fill(W - 30f, H - 62f, 10f, 44f, if (aid == Teams.OURS) ourCol else theirCol)
        ui.text(an, (W + cw) / 2f + 10f, H - 26f, a.fBold, Assets.TEXT, (W - cw) / 2f - 50f, Align.right)
        val pulse = if (tense) (sin(ui.time * 6f) * 0.5f + 0.5f) * 0.35f else 0f
        ui.panel((W - cw) / 2f, H - 120f, cw, 104f, Color(Assets.BG).lerp(Assets.RED, pulse))
        ui.text("$hg - $ag", 0f, H - 30f, a.fHuge, Assets.TEXT, W, Align.center)
        val clock = if (sim.finished && pending == null) "ΤΕΛΙΚΟ" else if (halftime) "ΗΜΙΧΡΟΝΟ" else "${pending?.first ?: sim.minute}'"
        ui.text(clock, 0f, sy + 66f, a.fMid, if (tense) Assets.RED else Assets.GOLD, W, Align.center)
        ui.text(c.weekLabel(), 0f, sy + 28f, a.fSmall, Assets.MUTED, W, Align.center)

        // ---- Πίεση ----
        val my = sy - 44f
        ui.text("ΠΙΕΣΗ", 20f, my + 30f, a.fSmall, Assets.MUTED)
        ui.momentumWave(120f, my + 2f, W - 140f, 30f, momHist, sim.minute, ourCol, theirCol)

        // ---- Γήπεδο ----
        val controlsH = 128f
        val px = 20f; val pw = W - 40f
        val ph = ((H - sbH - 56f) * 0.56f).coerceIn(420f, 760f)
        val py = my - 10f - ph
        drawPitch(px, py, pw, ph)
        if (pending != null) {
            val k = (buildT / buildLen).coerceIn(0f, 1f)
            val line = buildLines[min(buildLines.size - 1, (k * buildLines.size).toInt())]
            val th = ui.measure(line, a.fBold, pw - 60f, true)
            ui.panel(px + 14f, py + 14f, pw - 28f, th + 32f, Color(0.03f, 0.05f, 0.12f, 0.88f))
            ui.text(line, px + 30f, py + 30f + th, a.fBold, Assets.TEXT, pw - 60f, Align.center, true)
        }
        if (resultFlash > 0f && goalFlash <= 0f) {
            val al = min(1f, resultFlash * 2f)
            ui.panel(px + 40f, py + ph / 2f - 50f, pw - 80f, 100f, Color(0.03f, 0.05f, 0.12f, 0.88f * al))
            ui.text(resultText, px, py + ph / 2f + 22f, a.fBig, Color(1f, 1f, 1f, al), pw, Align.center)
        }
        if (goalFlash > 0f) drawGoal(px, py, pw, ph)

        // ---- Κάτω πίνακας ----
        val ly = if (sim.shootout && !sim.finished) 16f else controlsH + 10f
        val lh = py - 16f - ly
        if (sim.shootout) { ui.panel(px, ly, pw, lh, Assets.CARD); so.draw(ui, a, px + 20f, ly + lh - 18f, pw - 40f, true) } else drawLower(px, ly, pw, lh)

        // ---- Χειρισμός ----
        when {
            sim.momentPending && pending == null && goalFlash <= 0f -> momentPanel()
            momentText != null -> {
                infoPanel(momentText!!)
                if (ui.button("Συνέχεια", 20f, 16f, W - 40f, 104f, Assets.GREEN, f = a.fMid)) momentText = null
            }
            halftime && !halftimeDone -> halftimePanel()
            halftime && halftimeDone -> {
                reaction?.let { infoPanel(it) }
                if (ui.button("Β' ημίχρονο ▶", 20f, 16f, W - 40f, 104f, Assets.GREEN, f = a.fMid)) { halftime = false; a.play("whistle") }
            }
            sim.finished && pending == null && goalFlash <= 0f -> {
                if (ui.button("Η φυλλάδα της επομένης ▶", 20f, 16f, W - 40f, 104f, Assets.RED, f = a.fMid)) {
                    a.crowdOn(false)
                    val report = c.finishWeek(sim.us, sim.them, sim.scorers, sim.halftimePrim, sim.abandoned, sim.oppScorers, sim.motm, sim.facts())
                    a.play("paper")
                    game.go(MNewsScreen(game, report))
                }
            }
            sim.shootout && !sim.finished -> {}
            else -> {
                val bw = (W - 40f - 30f) / 4f
                if (ui.button("Πρόεδρος (${sim.presidentLeft})", 20f, 16f, bw, 96f, Assets.GOLD.cpy().lerp(Assets.RED, 0.45f), sim.canPresident(), f = a.fSmall)) ui.show(sim.presidentDialog())
                for ((i, lbl) in listOf("Σκηνοθέτης", "Γρήγορα", "Τέλος ▶▶").withIndex()) {
                    if (ui.button(lbl, 20f + (i + 1) * (bw + 10f), 16f, bw, 96f, if (mode == i) Assets.RED else Assets.CARD2, f = a.fSmall)) mode = i
                }
            }
        }
        if (tense) { drumT -= delta; if (drumT <= 0f) { a.play("drum", 0.5f); drumT = 1.6f } }
    }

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
            a.crowdLevel(0.4f + 0.6f * (buildT / buildLen))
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
            if (ev == null) { newTarget(); continue }
            when (ev.third) {
                1, -1, 4, -4 -> { startBuild(ev); acc = 0f; return }
                6, -6, 7, -7 -> { startVar(ev); acc = 0f; return }
                8 -> { a.play("whistle"); toCenter(); resultText = "ΠΑΡΑΤΑΣΗ!"; resultFlash = 1.8f; shown = sim.events.size; acc = 0f; return }
                9 -> { a.play("whistle"); mode = 0; shown = sim.events.size; acc = 0f; return }
                2 -> { a.play("whistle"); mode = 0; acc = 0f; shown = sim.events.size; return }
                else -> { shown = sim.events.size; newTarget() }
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
        if (sim.finished) a.play("whistle")
    }

    private fun toCenter() { pv.reset(true) }

    private fun newTarget() {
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

    /** Κάθετο γήπεδο: ο άξονας «μήκους» (nx) πάει από κάτω (δική μας εστία) προς τα πάνω. */
    private fun drawPitch(x: Float, y: Float, w: Float, h: Float) {
        val dim = halftime || (sim.finished && pending == null)
        pv.draw(ui, a, x, y, w, h, true, ourCol, theirCol, dim, ui.time)
        // ποιος είναι ποιος
        ui.dot(x + 30f, y + h - 26f, 8f, theirCol); ui.text(o.short, x + 46f, y + h - 12f, a.fSmall, Assets.TEXT, w - 60f)
        if (pending == null) { ui.dot(x + 30f, y + 26f, 8f, ourCol); ui.text("Πουθεναϊκός", x + 46f, y + 40f, a.fSmall, Assets.TEXT, w - 60f) }
        if (tickerFlash > 0f) {
            val al = min(1f, tickerFlash)
            ui.panel(x + 10f, y + h - 66f, w - 20f, 50f, Color(Assets.GOLD).also { it.a = 0.92f * al })
            ui.text(tickerText, x + 24f, y + h - 28f, a.fSmall, Assets.INK, w - 48f, Align.center)
        }
    }

    private fun drawGoal(x: Float, y: Float, w: Float, h: Float) {
        val el = goalTotal - goalFlash
        val big = (if (el < 1.1f) 1f else 1f - (el - 1.1f) / 0.35f).coerceIn(0f, 1f)
        if (big <= 0f) {
            // ο πανηγυρισμός φαίνεται στο γήπεδο: μένει μόνο ένα μικρό πανό
            ui.panel(x + w * 0.2f, y + h - 70f, w * 0.6f, 50f, if (goalOurs) Assets.GOLD else Assets.RED)
            ui.text((if (goalOurs) "ΓΚΟΛ · " else "Γκολ ${o.gen} · ") + goalScorer, x + w * 0.2f, y + h - 32f, a.fBold, if (goalOurs) Assets.INK else Assets.TEXT, w * 0.6f, Align.center)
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
            ui.burst(x + w / 2f, y + h / 2f, w * 1.05f * sc, al)
            ui.text("ΓΚΟΟΟΛ!", x + 4f, y + h / 2f + 62f, a.fTitle, Assets.OUTLINE, w, Align.center)
            ui.text("ΓΚΟΟΟΛ!", x, y + h / 2f + 66f, a.fTitle, Assets.TEXT, w, Align.center)
            ui.panel(x + w * 0.18f, y + h / 2f - 78f, w * 0.64f, 52f, Assets.OUTLINE)
            ui.text("$goalScorer · ${sim.minute}'", x, y + h / 2f - 40f, a.fBold, Assets.GOLD, w, Align.center)
        } else {
            ui.fill(x, y, w, h, Color(0f, 0f, 0f, 0.4f * al))
            ui.panel(x + 40f, y + h / 2f - 70f, w - 80f, 140f, Color(Assets.RED).also { it.a = 0.9f * al })
            ui.text("Γκολ ${o.gen}", x + 50f, y + h / 2f + 46f, a.fMid, Assets.TEXT, w - 100f, Align.center, true)
            ui.text(goalScorer, x, y + h / 2f - 20f, a.fBody, Assets.TEXT, w, Align.center)
        }
    }

    private fun drawLower(x: Float, y: Float, w: Float, h: Float) {
        ui.panel(x, y, w, h, Assets.CARD)
        var top = y + h - 14f
        // στατιστικά σε μία γραμμή
        val pu = (possUs / (possUs + possThem) * 100).toInt()
        ui.text("Κατοχή $pu%-${100 - pu}% · Τελικές $shotsUs-$shotsThem", x + 18f, top, a.fSmall, Assets.MUTED, w - 36f)
        top -= 40f
        val tabs = if (others.isNotEmpty()) listOf("Περιγραφή", "Άλλα γήπεδα") else listOf("Περιγραφή")
        val tw = (w - 36f - 10f) / 2f
        for ((i, l) in tabs.withIndex()) if (ui.button(l, x + 18f + i * (tw + 10f), top - 58f, tw, 58f, if (lower == i) Assets.RED else Assets.CARD2, f = a.fBody)) lower = i
        top -= 74f
        val bottom = y + 12f
        if (lower == 1 && others.isNotEmpty()) {
            val minute = pending?.first ?: sim.minute
            val live = others.mapIndexed { i, r -> Triple(r, otherGoals.count { it.second == i && it.third && it.first <= minute }, otherGoals.count { it.second == i && !it.third && it.first <= minute }) }
            val pos = livePosition(live)
            ui.text("Αν τελείωνε τώρα: ${pos}η θέση", x + 18f, top, a.fBold, if (pos <= 4) Assets.GREEN else if (pos >= Teams.N - 1) Assets.RED else Assets.GOLD, w - 36f)
            top -= 44f
            for ((r, hgl, agl) in live) {
                if (top - 34f < bottom) break
                ui.text(Teams.defs[r.home].short, x + 18f, top, a.fSmall, Assets.TEXT, w / 2f - 70f, Align.right)
                ui.text("$hgl - $agl", x + w / 2f - 50f, top, a.fBold, Assets.GOLD, 100f, Align.center)
                ui.text(Teams.defs[r.away].short, x + w / 2f + 56f, top, a.fSmall, Assets.TEXT, w / 2f - 70f)
                top -= 36f
            }
            return
        }
        val events = sim.events.take(shown).reversed()
        feedScroll = (feedScroll + ui.takeScrollPx(50f)).coerceIn(0f, max(0f, events.size * 60f - 160f))
        var skip = feedScroll
        for (ev in events) {
            val col = when (ev.third) { 1 -> Assets.GOLD; -1 -> Assets.ORANGE; 2 -> Assets.RED; 3 -> Color(0.95f, 0.85f, 0.35f, 1f); 4 -> Color(0.6f, 0.8f, 1f, 1f); -4 -> Color(1f, 0.7f, 0.6f, 1f); else -> Assets.TEXT }
            val f = if (ev.third == 1 || ev.third == -1 || ev.third == 2) a.fBold else a.fSmall
            val hgt = ui.measure(ev.second, f, w - 110f, true) + 14f
            if (skip > 0f) { skip -= hgt; continue }
            if (top - hgt < bottom) break
            ui.text("${ev.first}'", x + 18f, top, a.fBold, col, 70f)
            ui.text(ev.second, x + 90f, top, f, col, w - 110f, Align.left, true)
            top -= hgt
        }
        if (events.isEmpty()) ui.text("Η μπάλα κυλάει. Η κερκίδα ζεσταίνεται.", x + 18f, top, a.fSmall, Assets.MUTED, w - 36f)
    }

    private fun livePosition(live: List<Triple<Result, Int, Int>>): Int {
        if (c.week().kind != WeekKind.LEAGUE) return c.position()
        val t = c.teams.map { it.copy() }
        fun ap(h: Int, aw: Int, hg: Int, ag: Int) {
            val th = t[h]; val ta = t[aw]
            th.gf += hg; th.ga += ag; ta.gf += ag; ta.ga += hg
            when { hg > ag -> th.pts += 3; hg < ag -> ta.pts += 3; else -> { th.pts++; ta.pts++ } }
        }
        for ((r, hg, ag) in live) ap(r.home, r.away, hg, ag)
        if (home) ap(Teams.OURS, o.id, dispUs, dispThem) else ap(o.id, Teams.OURS, dispThem, dispUs)
        return t.sortedWith(compareBy<TeamRec> { it.group }.thenByDescending { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf }).indexOfFirst { it.id == Teams.OURS } + 1
    }

    // ---------- Παράθυρα ----------

    private fun sheet(h: Float): Float {
        val W = ui.W
        ui.fill(0f, 0f, W, ui.H, Color(0f, 0f, 0f, 0.45f))
        ui.panel(12f, 12f, W - 24f, h, Assets.CARD)
        ui.fill(40f, h + 2f, W - 80f, 5f, Assets.RED)
        return h + 12f
    }

    private fun infoPanel(t: String) {
        val W = ui.W
        val th = ui.measure(t, a.fBody, W - 84f, true)
        val top = sheet(th + 170f)
        ui.text(t, 42f, top - 30f, a.fBody, Assets.TEXT, W - 84f, Align.left, true)
    }

    private fun momentPanel() {
        val W = ui.W; val bw = W - 84f
        val top = sheet(460f)
        when (sim.momentType) {
            2 -> {
                ui.text("ΕΙΣΒΟΛΗ ΣΤΟΝ ΑΓΩΝΙΣΤΙΚΟ ΧΩΡΟ;", 42f, top - 30f, a.fMid, Assets.RED, bw, Align.left, true)
                ui.text("Αν τους αφήσεις, ο αγώνας θα διακοπεί και θα χαθεί στα χαρτιά, με πρόστιμο και κλειστές πόρτες.", 42f, top - 130f, a.fSmall, Assets.TEXT, bw, Align.left, true)
                if (ui.button("Κατέβα να τους ηρεμήσεις", 42f, 140f, bw, 96f, Assets.BLUE)) momentText = sim.resolveInvasion(false)
                else if (ui.button("Άσ' τους να κατέβουν", 42f, 30f, bw, 96f, Assets.RED)) momentText = sim.resolveInvasion(true)
            }
            else -> {
                val forUs = sim.momentType == 0
                ui.text(if (forUs) "ΠΕΝΑΛΤΙ ΥΠΕΡ ΜΑΣ;" else "ΠΕΝΑΛΤΙ ΚΑΤΑ ΜΑΣ;", 42f, top - 30f, a.fMid, Assets.GOLD, bw)
                ui.text("Ο διαιτητής πηγαίνει στο μόνιτορ. Το κινητό σου καίει στην τσέπη.${if (c.setup.varBought) " Ο «ανιψιός» είναι στη θέση του." else ""}", 42f, top - 90f, a.fSmall, Assets.TEXT, bw, Align.left, true)
                if (ui.button("Τηλεφώνημα στον χειριστή (20.000 €)", 42f, 140f, bw, 96f, Assets.RED, c.money >= 20_000)) resolvePen(true)
                else if (ui.button("Κάθεσαι ήσυχος", 42f, 30f, bw, 96f, Assets.CARD2)) resolvePen(false)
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

    private fun halftimePanel() {
        val W = ui.W
        val top = sheet(min(ui.H - 200f, 1080f))
        ui.text("ΗΜΙΧΡΟΝΟ · ${sim.us}-${sim.them} για εμάς", 42f, top - 26f, a.fMid, Assets.GOLD, W - 84f)
        val half = (W - 84f - 12f) / 2f
        val t0 = top - 160f
        if (ui.button("Παίκτες${if (playersDone) " ✓" else ""}", 42f, t0, half, 84f, if (tab == 0) Assets.RED else Assets.CARD2)) tab = 0
        if (ui.button("Διαιτητής${if (refDone) " ✓" else ""}", 54f + half, t0, half, 84f, if (tab == 1) Assets.RED else Assets.CARD2)) tab = 1
        val bx = 42f; val bw = W - 84f; val bh = 92f
        var by = t0 - bh - 20f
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
                if (ui.button(op.first, bx, by, bw, bh, op.second, op.third, a.fBody)) { if (tab == 0) speak(i) else ref(i); break }
                by -= bh + 12f
            }
        } else ui.text(reaction ?: "", bx, by + bh, a.fBody, Assets.TEXT, bw, Align.left, true)
        if (ui.button(if (playersDone || refDone) "Τελείωσα" else "Δεν λέω τίποτα", bx, 30f, bw, 96f, Assets.GREEN, f = a.fMid)) {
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

/** Κοινό: ο αγώνας ανοίγει πάντα από εδώ. */
fun BaseScreen.goMatch() = game.go(MMatchScreen(game))
