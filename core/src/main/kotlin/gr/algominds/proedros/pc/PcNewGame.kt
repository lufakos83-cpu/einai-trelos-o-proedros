package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Temperament
import gr.algominds.proedros.logic.Difficulty

/** Νέα καριέρα σε τρία βήματα, με λεπτομέρειες δίπλα σε κάθε επιλογή. */
class PcNewGameScreen(game: ProedrosGame) : BaseScreen(game) {
    private var step = 0
    private var prof = Profession.SMUGGLER
    private var temp = Temperament.CALM
    private var portrait = 0
    private var diff = Difficulty.NORMAL
    private var name = ""

    override fun back() { if (step > 0) step-- else game.go(PcMenuScreen(game)) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.office, 0f, 0f, W, H, Color(0.35f, 0.33f, 0.33f, 1f))
        // Βήματα
        val steps = listOf("1. Επάγγελμα", "2. Χαρακτήρας", "3. Δυσκολία", "4. Προφίλ")
        for ((i, s) in steps.withIndex()) {
            val x = 80f + i * 300f
            ui.panel(x, H - 100f, 280f, 56f, if (i == step) Assets.RED else if (i < step) Assets.CARD3 else Assets.CARD)
            ui.text(s, x, H - 62f, a.fBold, Assets.TEXT, 280f, Align.center)
            if (i < step && ui.area(x, H - 100f, 280f, 56f)) step = i
        }
        if (ui.button("◀ Πίσω", W - 260f, H - 100f, 180f, 56f, Assets.CARD2)) back()
        when (step) {
            0 -> professions()
            1 -> temperaments()
            2 -> difficulties()
            else -> profile()
        }
    }

    private fun detail(x: Float, y: Float, w: Float, h: Float, title: String, lines: List<Pair<String, Color>>, next: String, onNext: () -> Unit) {
        ui.card(x, y, w, h)
        ui.text(title, x + 30f, y + h - 30f, a.fMid, Assets.GOLD, w - 60f, Align.left, true)
        var t = y + h - 100f
        for ((l, col) in lines) t -= ui.text(l, x + 30f, t, a.fBody, col, w - 60f, Align.left, true) + 22f
        if (ui.button(next, x + 30f, y + 30f, w - 60f, 76f, Assets.RED, f = a.fMid, tip = "Enter") || ui.key(Input.Keys.ENTER)) onNext()
    }

    private fun professions() {
        val H = ui.H
        val gx = 80f; val gw = 880f; val cw = (gw - 20f) / 2f; val ch = 210f
        for ((i, p) in Profession.values().withIndex()) {
            val x = gx + (i % 2) * (cw + 20f); val y = H - 150f - (i / 2 + 1) * (ch + 16f)
            val sel = p == prof
            ui.card(x, y, cw, ch, if (sel) Assets.CARD3 else Assets.CARD)
            if (sel) ui.fill(x, y + 12f, 6f, ch - 24f, Assets.RED)
            ui.image(a.portraits[i], x + 20f, y + ch - 110f, 90f, 90f)
            ui.text(p.title, x + 124f, y + ch - 24f, a.fBold, Assets.TEXT, cw - 140f, Align.left, true)
            ui.text(Career.eur(p.startMoney), x + 124f, y + ch - 80f, a.fMid, Assets.GOLD, cw - 140f)
            ui.text(p.perk, x + 20f, y + 82f, a.fSmall, Assets.MUTED, cw - 40f, Align.left, true)
            if (ui.area(x, y, cw, ch)) { prof = p; portrait = i; a.play("click", 0.4f) }
        }
        val dx = 1000f
        detail(dx, 60f, ui.W - dx - 80f, H - 230f, prof.title, listOf(
            "Αρχικό ταμείο: ${Career.eur(prof.startMoney)}\nΕισόδημα: ${Career.eur(prof.monthly)} τον μήνα" to Assets.TEXT,
            "+ ${prof.perk}" to Assets.GREEN,
            "− ${prof.minus}" to Assets.ORANGE,
            "Ειδική κίνηση: «${prof.actionName}». ${prof.actionDesc}" to Assets.TEXT,
        ), "Επόμενο ▶") { step = 1 }
    }

    private fun temperaments() {
        val H = ui.H
        val gx = 80f; val gw = 880f; val cw = (gw - 20f) / 2f; val ch = 300f
        for ((i, t) in Temperament.values().withIndex()) {
            val x = gx + (i % 2) * (cw + 20f); val y = H - 150f - (i / 2 + 1) * (ch + 20f)
            val sel = t == temp
            ui.card(x, y, cw, ch, if (sel) Assets.CARD3 else Assets.CARD)
            if (sel) ui.fill(x, y + 12f, 6f, ch - 24f, Assets.RED)
            ui.text(t.title, x + 28f, y + ch - 26f, a.fMid, Assets.GOLD, cw - 56f)
            val ph = ui.text("+ ${t.plus}", x + 28f, y + ch - 90f, a.fBody, Assets.TEXT, cw - 56f, Align.left, true)
            ui.text("− ${t.minus}", x + 28f, y + ch - 110f - ph, a.fBody, Assets.MUTED, cw - 56f, Align.left, true)
            if (ui.area(x, y, cw, ch)) { temp = t; a.play("click", 0.4f) }
        }
        val dx = 1000f
        detail(dx, 60f, ui.W - dx - 80f, H - 230f, temp.title, listOf(
            "+ ${temp.plus}" to Assets.GREEN,
            "− ${temp.minus}" to Assets.ORANGE,
            "Η ιδιοσυγκρασία επηρεάζει τους οπαδούς, τους διαιτητές, τις συνεντεύξεις και τα αποδυτήρια." to Assets.MUTED,
        ), "Επόμενο ▶") { step = 2 }
    }

    private fun difficulties() {
        val H = ui.H
        val gx = 80f; val gw = 880f; val ch = ((H - 150f - 60f) / 3f - 18f).coerceAtMost(230f)
        for ((i, d) in Difficulty.values().withIndex()) {
            val y = H - 150f - (i + 1) * (ch + 18f)
            val sel = d == diff
            ui.card(gx, y, gw, ch, if (sel) Assets.CARD3 else Assets.CARD)
            ui.fill(gx, y + 12f, 8f, ch - 24f, listOf(Assets.GREEN, Assets.GOLD, Assets.RED)[i])
            ui.text("«${d.title}»", gx + 32f, y + ch - 22f, a.fBig, Assets.GOLD, gw - 64f)
            ui.text(d.level, gx + 34f, y + ch - 92f, a.fBold, listOf(Assets.GREEN, Assets.GOLD, Assets.RED)[i], gw - 64f)
            ui.text(d.desc, gx + 34f, y + ch - 132f, a.fBody, Assets.TEXT, gw - 68f, Align.left, true)
            if (ui.area(gx, y, gw, ch)) { diff = d; a.play("click", 0.4f) }
        }
        val dx = 1000f
        detail(dx, 60f, ui.W - dx - 80f, H - 230f, diff.level, listOf(
            "Αρχικό ταμείο ×${"%.1f".format(diff.money)} · Εισόδημα ×${"%.2f".format(diff.income)}" to Assets.TEXT,
            (if (diff.opp < 0) "Οι αντίπαλοι είναι πιο αδύναμοι." else if (diff.opp > 0) "Οι αντίπαλοι είναι πιο δυνατοί." else "Οι αντίπαλοι είναι όπως είναι.") to Assets.TEXT,
            (if (diff.fineMul < 1f) "Πρόστιμα και δικαστήρια πιο επιεική." else if (diff.fineMul > 1f) "Πρόστιμα και δικαστήρια πιο αυστηρά." else "Πρόστιμα και δικαστήρια κανονικά.") to Assets.TEXT,
            "Μπορείς να αλλάξεις δυσκολία μόνο σε νέα καριέρα." to Assets.MUTED,
        ), "Επόμενο ▶") { step = 3 }
    }

    private fun profile() {
        val H = ui.H; val W = ui.W
        // Πληκτρολόγηση ονόματος
        for (ch in ui.takeTyped()) {
            when {
                ch == '\b' -> if (name.isNotEmpty()) name = name.dropLast(1)
                ch.isLetterOrDigit() || ch == ' ' || ch == '.' || ch == '-' -> if (name.length < 18) name += ch
            }
        }
        ui.card(80f, 60f, 880f, H - 230f)
        ui.text("Διάλεξε φάτσα", 110f, H - 200f, a.fMid, Assets.GOLD)
        val sz = 250f
        for (i in 0 until 6) {
            val x = 110f + (i % 3) * (sz + 25f); val y = H - 250f - (i / 3 + 1) * (sz + 20f)
            ui.panel(x, y, sz, sz, if (i == portrait) Assets.GOLD else if (ui.hovering(x, y, sz, sz)) Assets.CARD3 else Assets.CARD2)
            ui.image(a.portraits[i], x + 10f, y + 10f, sz - 20f, sz - 20f)
            if (ui.area(x, y, sz, sz)) portrait = i
        }
        val dx = 1000f; val dw = W - dx - 80f
        ui.card(dx, 60f, dw, H - 230f)
        ui.text("Το όνομά σου", dx + 30f, H - 200f, a.fMid, Assets.GOLD)
        ui.panel(dx + 30f, H - 300f, dw - 60f, 70f, Assets.BG)
        val cursor = if ((ui.time * 2).toInt() % 2 == 0) "|" else ""
        ui.text((if (name.isEmpty()) "" else name) + cursor, dx + 50f, H - 248f, a.fMid, Assets.TEXT, dw - 100f)
        if (name.isEmpty()) ui.text("Γράψε με το πληκτρολόγιο...", dx + 64f, H - 252f, a.fBody, Assets.MUTED)
        ui.text("${prof.title} · ${temp.title} · ${diff.level}", dx + 30f, H - 340f, a.fBold, Assets.TEXT, dw - 60f, Align.left, true)
        ui.text("Αναλαμβάνεις τον Πουθεναϊκό FC από την Άνω Ψαροκόστενα, που μόλις ανέβηκε κατηγορία. Γήπεδο με χαλίκια, παίκτες από μέτριους έως άθλιους, προπονητής στο 55%. Στόχος: Ευρώπη. Με κάθε μέσο.", dx + 30f, H - 400f, a.fBody, Assets.MUTED, dw - 60f, Align.left, true)
        if (ui.button("ΑΝΑΛΑΜΒΑΝΩ ΠΡΟΕΔΡΟΣ", dx + 30f, 90f, dw - 60f, 90f, Assets.RED, f = a.fMid, tip = "Enter") || ui.key(Input.Keys.ENTER)) {
            game.career = Career()
            game.career.newGame(name.trim().ifEmpty { "Πρόεδρος" }, prof, temp, portrait, diff = diff)
            game.prefs().putBoolean("welcome_pc", false).flush()
            game.save()
            game.go(PcOfficeScreen(game))
        }
    }
}
