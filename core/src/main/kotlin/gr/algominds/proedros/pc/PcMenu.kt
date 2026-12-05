package gr.algominds.proedros.pc

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Achievements
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.ok
import gr.algominds.proedros.m.DISCLAIMER_FUN
import gr.algominds.proedros.m.DISCLAIMER_SERIOUS
import gr.algominds.proedros.m.DISCLAIMER_REAL

/** Αρχικό μενού του PC: γήπεδο τη νύχτα, μεγάλος τίτλος, θέσεις αποθήκευσης. */
class PcMenuScreen(game: ProedrosGame) : BaseScreen(game) {
    override fun show() {
        a.crowdOn(false); a.musicOn(true)
        if (!game.prefs().getBoolean("disclaimer_real", false)) ui.show(Dialog("Σημείωση", "$DISCLAIMER_REAL\n\n$DISCLAIMER_FUN",
            listOf(Choice("Κατάλαβα, πάμε να στήσουμε κανέναν") { game.prefs().putBoolean("disclaimer_real", true).flush(); null })))
    }

    override fun back() { ui.show(Dialog("Έξοδος;", "Θέλεις να κλείσεις το παιχνίδι;", listOf(Choice("Έξοδος") { Gdx.app.exit(); null }, Choice("Όχι") { null }))) }

    private fun slotDialog(forNew: Boolean): Dialog {
        val ch = (0..2).map { i ->
            val sum = game.saveSummary(i)
            Choice("Θέση ${i + 1}: ${sum ?: "κενή"}", forNew || sum != null) {
                if (forNew) {
                    if (sum != null) Dialog("Αντικατάσταση;", "Η θέση ${i + 1} έχει ήδη καριέρα:\n$sum\n\nΘα χαθεί.", listOf(
                        Choice("Ναι, νέα καριέρα εδώ") { game.slot = i; game.go(PcNewGameScreen(game)); null }, Choice("Όχι") { null }))
                    else { game.slot = i; game.go(PcNewGameScreen(game)); null }
                } else {
                    if (game.load(i)) { game.go(PcOfficeScreen(game)); null } else ok("Ωχ", "Η αποθήκευση δεν διαβάζεται.")
                }
            }
        } + Choice("Πίσω") { null }
        return Dialog(if (forNew) "Πού θα αποθηκεύεται η νέα καριέρα;" else "Φόρτωση καριέρας", "Υπάρχουν τρεις θέσεις αποθήκευσης. Το παιχνίδι αποθηκεύει αυτόματα κάθε εβδομάδα.", ch)
    }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[4], 0f, 0f, W, H)
        ui.fill(0f, 0f, W, H, Color(0.03f, 0.05f, 0.12f, 0.55f))
        ui.fill(0f, 0f, 720f, H, Color(0.03f, 0.05f, 0.12f, 0.75f))
        val bob = kotlin.math.sin(ui.time * 1.5f) * 4f
        ui.image(a.badge, 80f, H - 250f + bob, 190f, 190f)
        ui.text("ΕΙΝΑΙ ΤΡΕΛΟΣ", 80f, H - 280f, a.fBig, Assets.GOLD)
        ui.text("Ο ΠΡΟΕΔΡΟΣ", 76f, H - 330f, a.fTitle, Assets.TEXT)
        ui.text("Ένα σατιρικό παιχνίδι για την παράγκα του ελληνικού ποδοσφαίρου", 80f, H - 440f, a.fBody, Assets.MUTED, 560f, Align.left, true)

        val latest = (0..2).firstOrNull { game.hasSave(it) && it == game.slot } ?: (0..2).firstOrNull { game.hasSave(it) }
        var y = H - 560f
        val bw = 420f; val bh = 60f
        if (latest != null) {
            if (ui.button("Συνέχεια καριέρας", 80f, y, bw, bh, Assets.RED, f = a.fMid, tip = game.saveSummary(latest)) || ui.key(Input.Keys.ENTER)) {
                if (game.load(latest)) game.go(PcOfficeScreen(game))
            }
            y -= bh + 12f
        }
        if (ui.button("Νέα καριέρα", 80f, y, bw, bh, if (latest == null) Assets.RED else Assets.CARD2, f = a.fMid)) ui.show(slotDialog(true))
        y -= bh + 12f
        if (ui.button("Φόρτωση", 80f, y, bw, bh, Assets.CARD2, latest != null)) ui.show(slotDialog(false))
        y -= bh + 12f
        val half = (bw - 14f) / 2f
        if (ui.button("Επιτεύγματα", 80f, y, half, bh, Assets.CARD2)) game.go(PcAchievementsScreen(game))
        if (ui.button("Ρυθμίσεις", 94f + half, y, half, bh, Assets.CARD2)) game.go(PcSettingsScreen(game) { game.go(PcMenuScreen(game)) })
        y -= bh + 12f
        if (ui.button("Ο δημιουργός", 80f, y, half, bh, Assets.CARD2)) game.go(PcCreatorScreen(game) { PcMenuScreen(game) })
        if (ui.button("Έξοδος", 94f + half, y, half, bh, Assets.CARD, f = a.fBold)) back()

        val got = game.unlocked().size
        ui.text("Επιτεύγματα: $got/${Achievements.all.size} · F11: πλήρης οθόνη · Esc: πίσω · v2.1 PC", W - 900f, 40f, a.fSmall, Assets.TEXT, 880f, Align.right)
    }
}

class PcSettingsScreen(game: ProedrosGame, private val onBack: () -> Unit) : BaseScreen(game) {
    override fun back() { onBack() }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[2], 0f, 0f, W, H, Color(0.35f, 0.35f, 0.4f, 1f))
        val pw = 820f; val ph = 640f; val x = (W - pw) / 2f; val y = (H - ph) / 2f
        ui.card(x, y, pw, ph)
        ui.text("Ρυθμίσεις", x + 40f, y + ph - 34f, a.fBig, Assets.TEXT)
        var t = y + ph - 130f
        ui.text("Ήχος και μουσική", x + 40f, t, a.fBold, Assets.TEXT)
        if (ui.button(if (a.soundOn) "Ναι" else "Όχι", x + pw - 240f, t - 46f, 200f, 60f, if (a.soundOn) Assets.GREEN else Assets.CARD2)) game.setSound(!a.soundOn)
        t -= 100f
        ui.text("Ένταση: ${(a.volume * 100).toInt()}%", x + 40f, t, a.fBold, Assets.TEXT)
        if (ui.button("−", x + pw - 240f, t - 46f, 90f, 60f, Assets.CARD2, f = a.fMid)) game.setVolume(a.volume - 0.1f)
        if (ui.button("+", x + pw - 130f, t - 46f, 90f, 60f, Assets.CARD2, f = a.fMid)) game.setVolume(a.volume + 0.1f)
        ui.panel(x + 40f, t - 46f, 520f, 18f, Assets.BG); ui.panel(x + 42f, t - 44f, 516f * a.volume + 4f, 14f, Assets.GOLD)
        t -= 100f
        ui.text("Πλήρης οθόνη (F11)", x + 40f, t, a.fBold, Assets.TEXT)
        if (ui.button(if (Gdx.graphics.isFullscreen()) "Ναι" else "Όχι", x + pw - 240f, t - 46f, 200f, 60f, Assets.CARD2)) game.toggleFullscreen()
        t -= 110f
        ui.text("Χειρισμός: ποντίκι για όλα. Space: στον αγώνα ή συνέχεια. Esc: πίσω. 1-4: επιλογές στα παράθυρα. Ροδέλα: κύλιση στις λίστες.", x + 40f, t, a.fSmall, Assets.MUTED, pw - 80f, Align.left, true)
        if (ui.button("Σημείωση για τα ονόματα", x + 40f, y + 40f, 360f, 70f, Assets.CARD2)) ui.show(ok("Σημείωση", "$DISCLAIMER_REAL\n\n$DISCLAIMER_FUN"))
        if (ui.button("Πίσω", x + pw - 240f, y + 40f, 200f, 70f, Assets.RED)) back()
    }
}

class PcAchievementsScreen(game: ProedrosGame) : BaseScreen(game) {
    private var tab = 0
    override fun back() { game.go(PcMenuScreen(game)) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.cover(a.stadiums[3], 0f, 0f, W, H, Color(0.3f, 0.3f, 0.35f, 1f))
        val x = 80f; val pw = W - 160f
        ui.card(x, 40f, pw, H - 80f)
        ui.text(if (tab == 0) "Επιτεύγματα" else "Πίνακας τιμής", x + 40f, H - 76f, a.fBig, Assets.TEXT)
        if (ui.button("Επιτεύγματα", x + pw - 520f, H - 130f, 230f, 60f, if (tab == 0) Assets.RED else Assets.CARD2)) tab = 0
        if (ui.button("Πίνακας τιμής", x + pw - 280f, H - 130f, 230f, 60f, if (tab == 1) Assets.RED else Assets.CARD2)) tab = 1
        val un = game.unlocked()
        if (tab == 0) {
            val cols = 3; val cw = (pw - 80f - (cols - 1) * 20f) / cols; val ch = 88f
            for ((i, ach) in Achievements.all.withIndex()) {
                val cx = x + 40f + (i % cols) * (cw + 20f); val cy = H - 160f - (i / cols + 1) * (ch + 10f)
                val got = ach.id in un
                ui.panel(cx, cy, cw, ch, if (got) Assets.CARD3 else Assets.BG)
                ui.text(if (got) "★" else "☆".replace("☆", "○"), cx + 18f, cy + ch - 18f, a.fMid, if (got) Assets.GOLD else Assets.MUTED)
                ui.text(ach.title, cx + 64f, cy + ch - 20f, a.fBold, if (got) Assets.TEXT else Assets.MUTED, cw - 80f)
                ui.text(ach.desc, cx + 64f, cy + ch - 56f, a.fSmall, Assets.MUTED, cw - 80f, Align.left, true)
            }
        } else {
            val hof = game.hallOfFame()
            var t = H - 200f
            val cols = listOf("Πρόεδρος" to 0f, "Επάγγελμα" to 320f, "Σεζόν" to 700f, "Τίτλοι" to 820f, "Κύπελλα" to 940f, "Βαθμοί" to 1080f, "Τέλος" to 1220f)
            for ((h, dx) in cols) ui.text(h, x + 40f + dx, t, a.fSmall, Assets.MUTED)
            t -= 40f
            if (hof.isEmpty()) ui.text("Καμία ολοκληρωμένη καριέρα ακόμα.", x + 40f, t, a.fBody, Assets.MUTED)
            for ((i, row) in hof.withIndex()) {
                ui.panel(x + 30f, t - 44f, pw - 60f, 50f, if (i % 2 == 0) Assets.CARD else Assets.BG)
                for ((k, v) in row.withIndex()) if (k < cols.size) ui.text(v, x + 40f + cols[k].second, t - 12f, if (k == 0) a.fBold else a.fBody, if (k == 5) Assets.GOLD else Assets.TEXT, 300f)
                t -= 54f
            }
        }
        if (ui.button("Πίσω", x + 40f, 70f, 220f, 66f, Assets.RED)) back()
    }
}
