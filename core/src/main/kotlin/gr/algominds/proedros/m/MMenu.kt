package gr.algominds.proedros.m

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Achievements
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.Profession
import gr.algominds.proedros.logic.Temperament
import gr.algominds.proedros.logic.Difficulty

const val VERSION_M = "1.9"

/** Αρχικό μενού κινητού. */
class MMenuScreen(game: ProedrosGame) : BaseScreen(game) {
    override fun show() {
        a.crowdOn(false); a.musicOn(true)
        if (!game.prefs().getBoolean("disclaimer_m", false)) ui.show(Dialog("Σημείωση", "$DISCLAIMER_SERIOUS\n\n$DISCLAIMER_FUN",
            listOf(Choice("Κατάλαβα, πάμε να στήσουμε κανέναν") { game.prefs().putBoolean("disclaimer_m", true).flush(); null })))
    }

    override fun back() { ui.show(Dialog("Έξοδος;", "Θέλεις να κλείσεις το παιχνίδι;", listOf(Choice("Έξοδος") { Gdx.app.exit(); null }, Choice("Όχι") { null }))) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[4], 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0.03f, 0.05f, 0.12f, 0.62f))
        val bob = kotlin.math.sin(ui.time * 1.5f) * 4f
        val logo = 260f
        ui.image(a.badge, (W - logo) / 2f, H - 80f - logo + bob, logo, logo)
        var top = H - 380f
        top -= ui.centered("ΕΙΝΑΙ ΤΡΕΛΟΣ", top, a.fBig, Assets.GOLD) + 22f
        top -= ui.centered("Ο ΠΡΟΕΔΡΟΣ", top, a.fHuge, Assets.TEXT, 20f) + 30f
        ui.centered("Ένα σατιρικό παιχνίδι για την «παράγκα» του ποδοσφαίρου", top, a.fSmall, Assets.MUTED)

        val has = game.hasSave()
        val bx = 50f; val bw = W - 100f; val bh = 100f
        var by = 520f
        if (has) {
            if (ui.button("Συνέχεια καριέρας", bx, by, bw, bh, Assets.RED, f = a.fMid)) {
                if (game.load()) game.go(MOfficeScreen(game)) else ui.show(okDialog("Ωχ", "Η αποθήκευση δεν διαβάζεται. Ξεκίνα νέα καριέρα."))
            }
            game.saveSummary(0)?.let { ui.text(it, bx, by - 8f, a.fSmall, Assets.MUTED, bw, Align.center, true) }
            by -= bh + 56f
        }
        if (ui.button("Νέα καριέρα", bx, by, bw, bh, if (has) Assets.CARD2 else Assets.RED, f = a.fMid)) {
            if (has) ui.show(Dialog("Νέα καριέρα;", "Η τωρινή καριέρα θα χαθεί.", listOf(
                Choice("Ναι, από την αρχή") { game.go(MNewGameScreen(game)); null }, Choice("Όχι") { null }))) else game.go(MNewGameScreen(game))
        }
        by -= bh + 20f
        val half = (bw - 16f) / 2f
        if (ui.button("Επιτεύγματα", bx, by, half, 90f, Assets.CARD2)) game.go(MAchievementsScreen(game) { MMenuScreen(game) })
        if (ui.button("Ρυθμίσεις", bx + half + 16f, by, half, 90f, Assets.CARD2)) game.go(MSettingsScreen(game) { MMenuScreen(game) })
        by -= 90f + 16f
        if (ui.button("Ο δημιουργός", bx, by, bw, 90f, Assets.CARD2)) game.go(MCreatorScreen(game) { MMenuScreen(game) })
        ui.centered("Έκδοση $VERSION_M · Επιτεύγματα ${game.unlocked().size}/${Achievements.all.size}", 50f, a.fSmall, Assets.MUTED)
    }
}

class MSettingsScreen(game: ProedrosGame, private val onBack: () -> BaseScreen) : BaseScreen(game) {
    override fun back() { game.go(onBack()) }

    override fun draw(delta: Float) {
        val W = ui.W
        var top = mHeader("Ρυθμίσεις", ::back)
        ui.text("Ήχος και μουσική", 30f, top - 20f, a.fBold, Assets.TEXT)
        if (ui.button(if (a.soundOn) "Ναι" else "Όχι", W - 230f, top - 90f, 200f, 84f, if (a.soundOn) Assets.GREEN else Assets.CARD2)) game.setSound(!a.soundOn)
        top -= 130f
        ui.text("Ένταση: ${(a.volume * 100).toInt()}%", 30f, top - 20f, a.fBold, Assets.TEXT)
        if (ui.button("−", W - 230f, top - 90f, 92f, 84f, Assets.CARD2, f = a.fMid)) game.setVolume(a.volume - 0.1f)
        if (ui.button("+", W - 122f, top - 90f, 92f, 84f, Assets.CARD2, f = a.fMid)) game.setVolume(a.volume + 0.1f)
        ui.panel(30f, top - 96f, 380f, 18f, Assets.BG); ui.panel(32f, top - 94f, 376f * a.volume + 4f, 14f, Assets.GOLD)
        top -= 150f
        ui.text("Χειρισμός: πάτα για να επιλέξεις, σύρε το δάχτυλο πάνω-κάτω για κύλιση. Το «πίσω» του κινητού γυρίζει στην προηγούμενη οθόνη.", 30f, top, a.fSmall, Assets.MUTED, W - 60f, Align.left, true)
        top -= 150f
        if (ui.button("Σημείωση για τα ονόματα", 30f, top - 90f, W - 60f, 90f, Assets.CARD2)) ui.show(okDialog("Σημείωση", "$DISCLAIMER_SERIOUS\n\n$DISCLAIMER_FUN"))
        top -= 110f
        if (ui.button("Ο δημιουργός", 30f, top - 90f, W - 60f, 90f, Assets.CARD2)) game.go(MCreatorScreen(game) { MSettingsScreen(game, onBack) })
        top -= 110f
        if (ui.button("Σχετικά", 30f, top - 90f, W - 60f, 90f, Assets.CARD2)) ui.show(okDialog("Είναι τρελός ο πρόεδρος · v$VERSION_M",
            "Ένα σατιρικό παιχνίδι για την «παράγκα» του ποδοσφαίρου.\n\n$CREDIT\n$CREDIT_SITE\n\nΤο παιχνίδι δεν περιέχει διαφημίσεις, δεν συλλέγει προσωπικά δεδομένα και δεν χρειάζεται σύνδεση στο internet.\n\n$DISCLAIMER_SERIOUS"))
        if (ui.button("Πίσω", 30f, 40f, W - 60f, 100f, Assets.RED, f = a.fMid)) back()
    }
}

class MAchievementsScreen(game: ProedrosGame, private val onBack: () -> BaseScreen) : BaseScreen(game) {
    private var tab = 0
    private var scroll = 0f
    override fun back() { game.go(onBack()) }

    override fun draw(delta: Float) {
        val W = ui.W
        val top0 = ui.H - 140f
        val half = (W - 50f) / 2f
        val viewTop = top0 - 94f
        scroll = (scroll + ui.takeScrollPx(70f)).coerceIn(0f, 4000f)
        ui.clip(0f, viewTop)
        var top = viewTop + scroll
        val un = game.unlocked()
        if (tab == 0) {
            for (ach in Achievements.all) {
                val got = ach.id in un
                val dh = ui.measure(ach.desc, a.fSmall, W - 140f, true)
                val h = 60f + dh
                if (top - h < viewTop + 400f && top > 0f) {
                    ui.panel(20f, top - h, W - 40f, h, if (got) Assets.CARD3 else Assets.CARD)
                    ui.text(if (got) "★" else "○", 40f, top - 16f, a.fMid, if (got) Assets.GOLD else Assets.MUTED)
                    ui.text(ach.title, 96f, top - 14f, a.fBold, if (got) Assets.TEXT else Assets.MUTED, W - 140f)
                    ui.text(ach.desc, 96f, top - 50f, a.fSmall, Assets.MUTED, W - 140f, Align.left, true)
                }
                top -= h + 10f
            }
        } else {
            val hof = game.hallOfFame()
            if (hof.isEmpty()) ui.text("Καμία ολοκληρωμένη καριέρα ακόμα.", 30f, top, a.fBody, Assets.MUTED)
            for ((i, row) in hof.withIndex()) {
                ui.panel(20f, top - 120f, W - 40f, 112f, if (i % 2 == 0) Assets.CARD else Assets.CARD2)
                ui.text("${i + 1}. ${row.getOrNull(0) ?: ""}", 40f, top - 14f, a.fBold, Assets.TEXT, W - 260f)
                ui.text("${row.getOrNull(5) ?: ""}", W - 220f, top - 14f, a.fBold, Assets.GOLD, 180f, Align.right)
                ui.text("${row.getOrNull(1) ?: ""} · ${row.getOrNull(2) ?: ""} σεζόν · ${row.getOrNull(3) ?: "0"} τίτλοι · ${row.getOrNull(4) ?: "0"} κύπελλα", 40f, top - 50f, a.fSmall, Assets.MUTED, W - 80f)
                ui.text(row.getOrNull(6) ?: "", 40f, top - 82f, a.fSmall, Assets.TEXT, W - 80f)
                top -= 122f
            }
        }
        ui.unclip()
        // κάλυμμα πάνω
        ui.fill(0f, viewTop, W, ui.H - viewTop, Assets.BG)
        mHeader(if (tab == 0) "Επιτεύγματα" else "Πίνακας τιμής", ::back)
        if (ui.button("Επιτεύγματα", 20f, top0 - 74f, half, 74f, if (tab == 0) Assets.RED else Assets.CARD2)) { tab = 0; scroll = 0f }
        if (ui.button("Πίνακας τιμής", 30f + half, top0 - 74f, half, 74f, if (tab == 1) Assets.RED else Assets.CARD2)) { tab = 1; scroll = 0f }
    }
}

/** Νέα καριέρα σε τρία βήματα. */
class MNewGameScreen(game: ProedrosGame) : BaseScreen(game) {
    private var step = 0
    private var prof = Profession.SMUGGLER
    private var temp = Temperament.CALM
    private var portrait = 0
    private var diff = Difficulty.NORMAL
    @Volatile private var name = "Πρόεδρος"
    private var scroll = 0f

    override fun back() { if (step > 0) { step--; scroll = 0f } else game.go(MMenuScreen(game)) }

    override fun draw(delta: Float) {
        val titles = listOf("1/4 · Ποιος είσαι;", "2/4 · Τι χαρακτήρας;", "3/4 · Δυσκολία", "4/4 · Το προφίλ σου")
        val viewTop = ui.H - 140f
        scroll = (scroll + ui.takeScrollPx(70f)).coerceIn(0f, if (step >= 2) 0f else 2000f)
        ui.clip(0f, viewTop)
        val top = viewTop + scroll
        when (step) {
            0 -> professions(top)
            1 -> temperaments(top)
            2 -> difficulties(top)
            else -> finish(top)
        }
        ui.unclip()
        ui.fill(0f, viewTop, ui.W, ui.H - viewTop, Assets.BG)
        mHeader(titles[step], ::back)
    }

    private fun professions(top0: Float) {
        val W = ui.W
        var top = top0 - ui.text("Διάλεξε επάγγελμα. Κάθε επάγγελμα έχει δικά του λεφτά, προνόμια και ένα ειδικό κόλπο.", 24f, top0, a.fSmall, Assets.MUTED, W - 48f, Align.left, true) - 20f
        for ((i, p) in Profession.values().withIndex()) {
            val ph = ui.measure(p.perk, a.fSmall, W - 210f, true)
            val h = (88f + ph).coerceAtLeast(150f)
            val y = top - h
            ui.panel(20f, y, W - 40f, h, Assets.CARD)
            ui.image(a.portraits[i], 34f, y + h - 120f, 106f, 106f)
            ui.text(p.title, 156f, y + h - 16f, a.fBold, Assets.GOLD, W - 200f, Align.left, true)
            ui.text(Career.eur(p.startMoney), 156f, y + h - 54f, a.fSmall, Assets.TEXT, W - 200f)
            ui.text(p.perk, 156f, y + h - 86f, a.fSmall, Assets.MUTED, W - 200f, Align.left, true)
            if (ui.area(20f, y, W - 40f, h)) {
                a.play("click", 0.5f)
                ui.show(Dialog(p.title,
                    "Αρχικό ταμείο: ${Career.eur(p.startMoney)}\nΕισόδημα: ${Career.eur(p.monthly)} τον μήνα\n\n+ ${p.perk}\n\n− ${p.minus}\n\nΕιδική κίνηση: «${p.actionName}». ${p.actionDesc}",
                    listOf(Choice("Αυτός είμαι") { prof = p; portrait = i; step = 1; scroll = 0f; null }, Choice("Πίσω") { null })))
            }
            top -= h + 12f
        }
    }

    private fun temperaments(top0: Float) {
        val W = ui.W
        var top = top0 - ui.text("Η ιδιοσυγκρασία επηρεάζει τους οπαδούς, τους διαιτητές, τις συνεντεύξεις και τα αποδυτήρια.", 24f, top0, a.fSmall, Assets.MUTED, W - 48f, Align.left, true) - 20f
        for (t in Temperament.values()) {
            val plusH = ui.measure("+ ${t.plus}", a.fSmall, W - 90f, true)
            val minusH = ui.measure("− ${t.minus}", a.fSmall, W - 90f, true)
            val h = 20f + 50f + plusH + 14f + minusH + 24f
            val y = top - h
            ui.panel(20f, y, W - 40f, h, Assets.CARD)
            ui.text(t.title, 42f, y + h - 18f, a.fMid, Assets.GOLD, W - 90f)
            ui.text("+ ${t.plus}", 42f, y + h - 68f, a.fSmall, Assets.TEXT, W - 90f, Align.left, true)
            ui.text("− ${t.minus}", 42f, y + h - 82f - plusH, a.fSmall, Assets.MUTED, W - 90f, Align.left, true)
            if (ui.area(20f, y, W - 40f, h)) { temp = t; step = 2; scroll = 0f; a.play("click", 0.5f) }
            top -= h + 14f
        }
    }

    private fun difficulties(top0: Float) {
        val W = ui.W
        var top = top0 - ui.text("Ο μηχανισμός είναι ο ίδιος. Αλλάζουν τα λεφτά, οι αντίπαλοι και η αυστηρότητα της δικαιοσύνης.", 24f, top0, a.fSmall, Assets.MUTED, W - 48f, Align.left, true) - 20f
        for ((i, d) in Difficulty.values().withIndex()) {
            val dh = ui.measure(d.desc, a.fSmall, W - 100f, true)
            val h = 20f + 60f + 40f + dh + 28f
            val y = top - h
            val col = listOf(Assets.GREEN, Assets.GOLD, Assets.RED)[i]
            ui.panel(20f, y, W - 40f, h, if (d == diff) Assets.CARD3 else Assets.CARD)
            ui.fill(20f, y + 12f, 8f, h - 24f, col)
            ui.text("«${d.title}»", 44f, y + h - 18f, a.fMid, Assets.GOLD, W - 90f)
            ui.text(d.level, 44f, y + h - 76f, a.fBold, col, W - 90f)
            ui.text(d.desc, 44f, y + h - 116f, a.fSmall, Assets.TEXT, W - 100f, Align.left, true)
            if (ui.area(20f, y, W - 40f, h)) { diff = d; step = 3; scroll = 0f; a.play("click", 0.5f) }
            top -= h + 14f
        }
    }

    private fun finish(top0: Float) {
        val W = ui.W
        var top = top0
        ui.text("Διάλεξε φάτσα:", 24f, top, a.fBold, Assets.TEXT)
        top -= 50f
        val size = (W - 48f - 40f) / 3f
        for (i in 0 until 6) {
            val x = 24f + (i % 3) * (size + 20f); val y = top - size - (i / 3) * (size + 20f)
            ui.panel(x, y, size, size, if (i == portrait) Assets.GOLD else Assets.CARD)
            ui.image(a.portraits[i], x + 8f, y + 8f, size - 16f, size - 16f)
            if (ui.area(x, y, size, size)) portrait = i
        }
        top -= size * 2 + 40f
        ui.text("Όνομα (πάτα για αλλαγή):", 24f, top, a.fBold, Assets.TEXT)
        top -= 44f
        if (ui.button(name, 24f, top - 90f, W - 48f, 90f, Assets.CARD2, f = a.fMid)) {
            Gdx.input.getTextInput(object : Input.TextInputListener {
                override fun input(text: String) { val t = text.trim(); if (t.isNotEmpty()) name = t.take(18) }
                override fun canceled() {}
            }, "Το όνομά σου", name, "π.χ. Τάκης")
        }
        top -= 120f
        val txt = "Αναλαμβάνεις τον Πουθεναϊκό FC από την Άνω Ψαροκόστενα, που μόλις ανέβηκε κατηγορία. Γήπεδο με χαλίκια, παίκτες από μέτριους έως άθλιους, προπονητής στο 55%. Στόχος: Ευρώπη. Με κάθε μέσο."
        val th = ui.measure(txt, a.fSmall, W - 90f, true)
        ui.panel(24f, top - th - 70f, W - 48f, th + 70f, Assets.CARD)
        ui.text("${prof.title} · ${temp.title} · ${diff.level}", 44f, top - 18f, a.fBold, Assets.GOLD, W - 90f)
        ui.text(txt, 44f, top - 58f, a.fSmall, Assets.TEXT, W - 90f, Align.left, true)
        if (ui.button("ΑΝΑΛΑΜΒΑΝΩ ΠΡΟΕΔΡΟΣ", 24f, 40f, W - 48f, 110f, Assets.RED, f = a.fMid)) {
            game.career = Career()
            game.career.newGame(name, prof, temp, portrait, diff = diff)
            game.prefs().putBoolean("welcome_m", false).flush()
            game.save()
            game.go(MPreseasonScreen(game))
        }
    }
}
