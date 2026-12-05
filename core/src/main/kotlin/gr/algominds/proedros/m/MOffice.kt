package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.Sponsor
import gr.algominds.proedros.logic.Stadium
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.Temperament
import gr.algominds.proedros.logic.Travel
import gr.algominds.proedros.logic.WeekKind
import gr.algominds.proedros.pc.kindColor
import gr.algominds.proedros.pc.pcChip
import gr.algominds.proedros.pc.pcForm
import gr.algominds.proedros.pc.tColor
import kotlin.math.exp

/** Το γραφείο του προέδρου στο κινητό: αγώνας, μηνύματα, κινήσεις, ειδοποιήσεις. */
class MOfficeScreen(game: ProedrosGame) : MShell(game, 0) {

    override fun show() {
        a.crowdOn(false); a.musicOn(false)
        if (c.preseasonPending) { game.go(MPreseasonScreen(game)); return }
        game.save()
        if (c.pendingCourt != null) { game.go(MCourtScreen(game)); return }
        game.checkAchievements()
        if (!game.prefs().getBoolean("welcome_m", false)) {
            game.prefs().putBoolean("welcome_m", true).flush()
            ui.show(Dialog("Καλώς ήρθες στο γραφείο, πρόεδρε!",
                "Κάθε εβδομάδα έχεις 3 κινήσεις: στήσιμο αγώνα, «κουβέντα» με διαιτητή ή χειριστή VAR, επιβολή παίκτη στον προπονητή, πληρωμή οπαδών και τα κόλπα του επαγγέλματός σου.\n\nΚάθε κόλπο ανεβάζει τη θερμοκρασία με τη δικαιοσύνη. Στο 100 έρχεται δίωξη.\n\nΚάτω έχεις τις καρτέλες για ομάδα, μεταγραφές, βαθμολογία και τα υπόλοιπα. Σύρε με το δάχτυλο για να δεις όλο το γραφείο.",
                listOf(Choice("Πάμε!") { null })))
        } else if (!game.prefs().getBoolean("news_v19", false)) {
            game.prefs().putBoolean("news_v19", true).flush()
            ui.show(Dialog("Τι νέο έχει η έκδοση 1.9",
                "• Νοκ άουτ εντός-εκτός: προκριματικά, πλέι οφ και φάσεις ευρωπαϊκών, ημιτελικοί κυπέλλου. Μετράει το σύνολο των δύο αγώνων.\n• Ισοπαλία στο σύνολο: ζωντανή παράταση και μετά ζωντανά πέναλτι, με τον πρόεδρο να «βοηθάει» από το επίσημο (φυλαχτό, σπίτι στη Μύκονο, Πανένκα, λέιζερ...).\n• Νέο δικαστήριο σε 10 φάσεις: δικαστής με χαρακτήρα, ντόρος έξω από τα δικαστήρια, γραμμή άμυνας, μάρτυρας κατηγορίας, «βόμβα» της εισαγγελίας. Ο δικηγόρος γνέφει, αλλά μπορεί και να κάνει λάθος. Η αθώωση θέλει μυαλό.\n• Στελέχη (Ομάδα → Στελέχη): αθλητικός διευθυντής, υπεύθυνος ακαδημίας, οικονομικός διευθυντής, μόνιμος νομικός σύμβουλος. Ο «κουμπάρος» είναι φθηνός αλλά φέρνει μπελάδες.\n• Από την 1.8: επίπεδα δυσκολίας, ζωντανό γήπεδο, καρικατούρες, παρεμβάσεις στον αγώνα, συναρπαστικές μεταγραφές.",
                listOf(Choice("Πάμε!") { null })))
        }
    }

    override fun action(): Pair<String, () -> Unit> = "ΣΤΟΝ ΑΓΩΝΑ ▶" to {
        if (c.message() != null) ui.show(Dialog("Περιμένει μήνυμα", "Έχεις ένα μήνυμα που δεν διάβασες. Αν φύγεις τώρα, χάνεται.", listOf(
            Choice("Δες το") { c.takeMessage() },
            Choice("Δεν με νοιάζει") { c.dropMessages(); game.go(MPreMatchScreen(game)); null },
        ))) else game.go(MPreMatchScreen(game))
    }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val o = c.opp(); val s = c.setup; val home = c.isHome(); val wk = c.week().kind

        // ---- Επόμενος αγώνας ----
        val mh = 360f
        val my = top - mh
        ui.cover(if (home && !s.neutral) a.stadiums[c.stadium] else a.stadiums[2], x, my, w, mh, Color(0.4f, 0.4f, 0.46f, 1f))
        ui.fill(x, my, w, mh, Color(0.05f, 0.07f, 0.15f, 0.5f))
        ui.fill(x, my + mh - 6f, w, 6f, kindColor(wk))
        ui.text(c.weekLabel(), x + 20f, my + mh - 20f, a.fBold, kindColor(wk), w - 40f)
        val where = when { s.neutral -> "Ουδέτερο γήπεδο"; home && c.exiled() -> "Εντός, σε «εξορία»"; home -> "Εντός έδρας"; else -> "Εκτός έδρας" }
        ui.text("$where · Διαιτητής: ${c.referee().name}", x + 20f, my + mh - 56f, a.fSmall, Assets.TEXT, w - 40f)
        val hn = if (home) "Πουθεναϊκός FC" else o.name; val an = if (home) o.name else "Πουθεναϊκός FC"
        val hid = if (home) Teams.OURS else o.id; val aid = if (home) o.id else Teams.OURS
        pcChip(this, hid, x + 20f, my + mh - 138f, 44f); ui.text(hn, x + 54f, my + mh - 98f, a.fMid, Assets.TEXT, w - 80f)
        pcChip(this, aid, x + 20f, my + mh - 194f, 44f); ui.text(an, x + 54f, my + mh - 154f, a.fMid, Assets.TEXT, w - 80f)
        val us = c.squadStrength(); val them = o.strength
        val bw = w - 40f
        ui.panel(x + 20f, my + 92f, bw, 20f, Assets.BG)
        val tot = (us + them).toFloat()
        ui.panel(x + 22f, my + 94f, (bw - 4f) * us / tot, 16f, Assets.BLUE)
        ui.panel(x + 22f + (bw - 4f) * us / tot, my + 94f, (bw - 4f) * them / tot, 16f, tColor(o.id))
        ui.text("εμείς $us%", x + 20f, my + 86f, a.fSmall, Assets.TEXT)
        ui.text("$them% αυτοί", x + 20f, my + 86f, a.fSmall, Assets.TEXT, bw, Align.right)
        if (!o.foreign && o.id < Teams.N && wk == WeekKind.LEAGUE) {
            val f = c.teams[o.id].form
            if (f.isNotEmpty()) { ui.text("Φόρμα τους", x + 20f, my + 156f, a.fSmall, Assets.MUTED); pcForm(this, f, x + 170f, my + 130f) }
        }
        // ετικέτες
        val tags = mutableListOf<Pair<String, Color>>()
        if (s.fixedWin) tags += "Στημένο" to Assets.GREEN
        if (s.refBought) tags += "Διαιτητής ✓" to Assets.GREEN
        if (s.varBought) tags += "VAR ✓" to Assets.GREEN
        if (s.sold) tags += "Πουλημένο" to Assets.RED
        if (s.soldDraw) tags += "Συμφωνία Χ" to Assets.ORANGE
        if (s.forcedMode > 0) tags += "Παίζει ο ${s.forcedName}" to Assets.BLUE
        if (s.hungover) tags += "Ξενύχτι" to Assets.ORANGE
        if (c.closedDoors > 0 && home) tags += "Κεκλεισμένων" to Assets.RED
        if (s.oppBoughtRef && !s.refBought && c.temperament == Temperament.PARANOID) tags += "Αγορασμένος διαιτητής;" to Assets.RED
        var tx = x + 20f; var ty = my + 10f
        for ((t, col) in tags) {
            val tw = ui.measure(t, a.fSmall) + 22f
            if (tx + tw > x + w - 10f) break
            ui.panel(tx, ty, tw, 34f, col)
            ui.text(t, tx + 11f, ty + 28f, a.fSmall, Assets.TEXT)
            tx += tw + 8f
        }
        top = my - 18f

        // ---- Μήνυμα ----
        val offer = c.message()
        if (offer != null) {
            val pulse = kotlin.math.sin(ui.time * 5f) * 0.5f + 0.5f
            val col = Color(Assets.RED).lerp(Assets.GOLD, pulse * 0.35f)
                        if (ui.button("✉ ${offer.title}" + (if (c.x.inbox.size + (if (c.pendingOffer != null) 1 else 0) > 1) "  (+${c.x.inbox.size + (if (c.pendingOffer != null) 1 else 0) - 1})" else ""), x, top - 92f, w, 92f, col)) { ui.show(c.takeMessage()) }
            if (offer.face >= 0) ui.face(offer.face, x + 52f, top - 46f, 34f)
            top -= 108f
        }

        // ---- Κινήσεις ----
        val dots = "●".repeat(c.movesLeft.coerceAtLeast(0)) + "○".repeat((3 - c.movesLeft).coerceIn(0, 3))
        top = section("Κινήσεις εβδομάδας  $dots", x, top, w)
        val m = c.movesLeft > 0
        val canFix = m && !s.askedFix && !s.fixedWin && !s.sold && !s.soldDraw
        val canRef = m && !s.askedRef && !s.refBought && !s.sold
        val coachMoodTxt = when { c.coachMood >= 70 -> "ευδιάθετος"; c.coachMood >= 45 -> "ήρεμος"; c.coachMood >= 25 -> "νευριασμένος"; else -> "έτοιμος να φύγει" }
        val acts = listOf(
            Triple("Στήσε νίκη", "Ο αντίπαλος «να μην κουραστεί».", canFix) to { ui.show(c.fixWinDialog()) },
            Triple("Διαιτητής", "Ένας φάκελος για «καλό μάτι».", canRef) to { ui.show(c.bribeRefDialog()) },
            Triple("Χειριστής VAR", "Η κάμερα «πιάνει» τη σωστή γωνία.", m && !s.askedVar && !s.sold) to { ui.show(c.bribeVarDialog()) },
            Triple("Επίβαλε παίκτη", if (s.forcedMode > 0) "Παίζει ο ${s.forcedName}." else "Τηλέφωνο στον προπονητή.", m && !s.askedForce) to { ui.show(c.forceDialog()) },
            Triple("Οπαδοί", "Στους αρχηγούς: ${Career.eur(c.fanPayCost())}", m && c.fans < 100) to { ui.show(c.payFansDialog()) },
            Triple(c.profession.actionName, c.profession.actionDesc, m && c.specialAvailable()) to { ui.show(Dialog(c.profession.actionName, c.profession.actionDesc, listOf(Choice("Κάν' το") { c.specialDialog() }, Choice("Άσ' το") { null }))) },
            (if (c.candidate) Triple("Εκστρατεία", "Ψήφοι ${c.votes()}/${Teams.N - 1}, θέλεις ${Teams.majority}", m) else Triple("Ομοσπονδία", "Πρόεδροι και εκλογές", true)) to { if (c.candidate) ui.show(c.campaignDialog()) else game.go(MFederationScreen(game)) },
            Triple("Παρεμβάσεις", if (c.x.activeCount() > 0) "Ενεργές: ${c.x.activeCount()}." else if (c.x.protestOpen) "Ένσταση για τον προηγούμενο αγώνα." else "Γρασίδι, προβολείς, ενστάσεις.", true) to { ui.show(c.x.interventionsDialog()) },
        )
        val accents = listOf(Assets.RED, Assets.RED, Assets.RED, Assets.ORANGE, Assets.BLUE, Assets.BLUE, Assets.GOLD, Assets.GREEN)
        val cw = (w - 14f) / 2f; val ch = 138f
        for ((i, act) in acts.withIndex()) {
            val (info, run) = act
            val cx = x + (i % 2) * (cw + 14f); val cy = top - ch - (i / 2) * (ch + 12f)
            val en = info.third
            ui.panel(cx, cy, cw, ch, if (!en) Assets.DISABLED else Assets.CARD2)
            ui.fill(cx, cy + 14f, 6f, ch - 28f, accents[i])
            a.iconFor(info.first)?.let { ui.image(it, cx + cw - 54f, cy + 10f, 44f, 44f, if (en) Color.WHITE else Color(1f, 1f, 1f, 0.35f)) }
            val tf = when { ui.measure(info.first, a.fMid) <= cw - 44f -> a.fMid; ui.measure(info.first, a.fBold) <= cw - 44f -> a.fBold; else -> a.fSmall }
            ui.text(info.first, cx + 22f, cy + ch - 14f, tf, if (en) Assets.TEXT else Assets.MUTED, cw - 36f)
            val dh = ui.measure(info.second, a.fSmall, cw - 84f, true)
            if (dh <= ch - 64f) ui.text(info.second, cx + 22f, cy + ch - 56f, a.fSmall, Assets.MUTED, cw - 84f, Align.left, true)
            else ui.text(info.second, cx + 22f, cy + ch - 56f, a.fSmall, Assets.MUTED, cw - 84f)
            if (ui.area(cx, cy, cw, ch) && en) { a.play("click", 0.5f); run() }
        }
        top -= (ch + 12f) * 4 + 10f

        // ---- Ειδοποιήσεις ----
        val notes = mutableListOf<Pair<String, Color>>()
        if (c.transferWindow()) notes += "Η μεταγραφική περίοδος είναι ανοιχτή." to Assets.GREEN
        if (c.sharkLeft > 0) notes += "Χρωστάς στον Τοκογλύφο ${Career.eur(c.sharkLeft)} (${Career.eur(c.sharkWeekly)}/εβδομάδα)." to Assets.RED
        if (c.closedDoors > 0) notes += "Αγώνες κεκλεισμένων των θυρών που απομένουν: ${c.closedDoors}." to Assets.ORANGE
        if (c.heat >= 60) notes += "Η θερμοκρασία είναι επικίνδυνα ψηλά. Έρχονται έρευνες." to Assets.RED
        if (c.money < 0) notes += "Το ταμείο είναι αρνητικό. Δύο μήνες έτσι και κόβεται η άδεια." to Assets.RED
        if (c.alliance) notes += "Η μεγάλη συμμαχία είναι ενεργή: όλοι είναι εναντίον σου." to Assets.ORANGE
        if (c.sponsor == Sponsor.SHADY) notes += "Ο «επενδυτής» ανεβάζει τη θερμοκρασία κάθε εβδομάδα." to Assets.MUTED
        val out = c.squad.filter { !it.available }
        if (out.isNotEmpty()) notes += "Εκτός: " + out.joinToString(", ") { it.name + if (it.injured > 0) " (τραυματίας)" else " (τιμωρία)" } + "." to Assets.ORANGE
        for (n in c.weekNotes.filter { it.startsWith("Ρεπό") || it.startsWith("Πλέι") }) notes += n to Assets.BLUE
        for (n in c.x.officeNotes()) notes += n to Assets.GOLD
        if (notes.isNotEmpty()) {
            top = section("Ειδοποιήσεις", x, top, w)
            for ((n, col) in notes) {
                ui.dot(x + 10f, top - 14f, 7f, col)
                top -= ui.text(n, x + 30f, top, a.fSmall, Assets.TEXT, w - 30f, Align.left, true) + 14f
            }
            top -= 10f
        }

        // ---- Μικρή βαθμολογία ----
        top = section("Βαθμολογία", x, top, w)
        val tab = c.table()
        val ourPos = tab.indexOfFirst { it.id == Teams.OURS }
        val rows = (listOf(0, 1, 2) + (ourPos - 2..ourPos + 2)).filter { it in tab.indices }.distinct().sorted()
        var prev = -1
        for (i in rows) {
            if (prev >= 0 && i > prev + 1) { ui.text("···", x + 20f, top, a.fSmall, Assets.MUTED); top -= 26f }
            val t = tab[i]
            val ours = t.id == Teams.OURS
            ui.panel(x, top - 46f, w, 50f, if (ours) Assets.RED else Assets.CARD)
            ui.text("${i + 1}", x + 8f, top - 10f, a.fSmall, Assets.TEXT, 36f, Align.right)
            pcChip(this, t.id, x + 54f, top - 38f, 32f)
            ui.text(Teams.defs[t.id].short, x + 84f, top - 10f, if (ours) a.fBold else a.fBody, Assets.TEXT, w - 220f)
            ui.text("${t.played}", x + w - 130f, top - 12f, a.fSmall, Assets.MUTED, 40f, Align.right)
            ui.text("${t.pts}", x + w - 70f, top - 10f, a.fBold, if (ours) Assets.TEXT else Assets.GOLD, 56f, Align.right)
            top -= 54f; prev = i
        }
        top -= 16f

        // ---- Προσεχώς ----
        top = section("Προσεχώς", x, top, w)
        val base = c.week().leagueRound + 1
        val fx = c.fixtures()
        for (k in 1..3) {
            val rd = base + k - 1
            if (rd !in 1..c.totalRounds) break
            val f = fx.getOrNull(rd - 1)?.firstOrNull { it.home == Teams.OURS || it.away == Teams.OURS }
            ui.text(c.leagueLabel(rd), x, top, a.fSmall, Assets.MUTED, 260f)
            if (f == null) { ui.text(if (rd > c.regRounds && !c.inPlayoffs()) "δεύτερη φάση" else "ρεπό", x + 270f, top, a.fSmall, Assets.MUTED, w - 270f); top -= 40f; continue }
            val opp = if (f.home == Teams.OURS) f.away else f.home
            pcChip(this, opp, x + 270f, top - 28f, 28f)
            ui.text("${if (f.home == Teams.OURS) "εντός" else "εκτός"} · ${Teams.defs[opp].short}", x + 300f, top, a.fSmall, Assets.TEXT, w - 300f)
            top -= 40f
        }
        return top - 10f
    }
}

/** Καλοκαίρι: προετοιμασία και χορηγός. */
class MPreseasonScreen(game: ProedrosGame) : MShell(game, -1) {
    private var prep = 1
    private var sponsor = if (c.sponsor == Sponsor.NONE) Sponsor.SOUVLAKI else c.sponsor
    override val showTabs = false

    override fun show() { a.crowdOn(false); game.save() }
    override fun back() { game.go(MMenuScreen(game)) }
    override fun action(): Pair<String, () -> Unit> = "ΞΕΚΙΝΑ Η ΣΕΖΟΝ ▶" to {
        if (c.money < c.preps[prep].cost) prep = 0
        c.choosePrep(prep, sponsor)
        a.play("whistle", 0.5f)
        game.go(MOfficeScreen(game))
    }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val bh = 220f
        ui.cover(a.stadiums[c.stadium], x, top - bh, w, bh, Color(0.55f, 0.55f, 0.6f, 1f))
        ui.fill(x, top - bh, w, bh, Color(0.05f, 0.06f, 0.14f, 0.55f))
        ui.text("Καλοκαίρι ${c.season}", x + 20f, top - 18f, a.fBig, Assets.TEXT, w - 40f)
        val euro = if (c.euroComp.title.isNotEmpty()) "Φέτος παίζουμε στο ${c.euroComp.title}${if (c.euroQual) " (από τα προκριματικά)" else ""}." else "Φέτος δεν έχουμε Ευρώπη. Η χρονιά κρίνεται στο πρωτάθλημα και στο κύπελλο."
        ui.text(euro, x + 20f, top - 80f, a.fSmall, Assets.GOLD, w - 40f, Align.left, true)
        ui.text("Η μεταγραφική είναι ανοιχτή.", x + 20f, top - bh + 46f, a.fSmall, Assets.TEXT, w - 40f)
        top -= bh + 24f

        top = section("Προετοιμασία", x, top, w)
        for ((i, p) in c.preps.withIndex()) {
            val can = c.money >= p.cost
            val sel = prep == i
            val th = ui.measure(p.text, a.fSmall, w - 40f, true)
            val h = 96f + th
            ui.panel(x, top - h, w, h, if (!can) Assets.DISABLED else if (sel) Assets.CARD3 else Assets.CARD)
            if (sel) ui.fill(x, top - h + 12f, 6f, h - 24f, Assets.RED)
            ui.text(p.title, x + 22f, top - 16f, a.fBold, if (can) Assets.TEXT else Assets.MUTED, w - 220f)
            ui.text(if (p.cost == 0) "δωρεάν" else Career.eur(p.cost), x + w - 200f, top - 16f, a.fBold, Assets.GOLD, 180f, Align.right)
            ui.text("Δύναμη ${if (p.bonus >= 0) "+" else ""}${p.bonus} · Ηθικό ${if (p.morale >= 0) "+" else ""}${p.morale}", x + 22f, top - 50f, a.fSmall, Assets.GREEN, w - 44f)
            ui.text(p.text, x + 22f, top - 80f, a.fSmall, Assets.MUTED, w - 40f, Align.left, true)
            if (ui.area(x, top - h, w, h) && can) { prep = i; a.play("click", 0.5f) }
            top -= h + 10f
        }
        top -= 14f
        top = section("Χορηγός φανέλας", x, top, w)
        for (s in listOf(Sponsor.SOUVLAKI, Sponsor.COOP, Sponsor.SHADY)) {
            val sel = sponsor == s
            val th = ui.measure(s.desc, a.fSmall, w - 44f, true)
            val h = 100f + th + 20f
            ui.panel(x, top - h, w, h, if (sel) Assets.CARD3 else Assets.CARD)
            if (sel) ui.fill(x, top - h + 12f, 6f, h - 24f, Assets.RED)
            ui.text(s.title, x + 22f, top - 16f, a.fBold, Assets.TEXT, w - 44f)
            ui.text("${Career.eur(s.perSeason)} τη σεζόν", x + 22f, top - 52f, a.fSmall, Assets.GOLD, w - 44f)
            ui.text(s.desc, x + 22f, top - 88f, a.fSmall, Assets.MUTED, w - 44f, Align.left, true)
            if (ui.area(x, top - h, w, h)) { sponsor = s; a.play("click", 0.5f) }
            top -= h + 10f
        }
        top -= 10f
        val half = (w - 14f) / 2f
        if (ui.button("Ρόστερ", x, top - 84f, half, 84f, Assets.CARD2)) game.go(MSquadScreen(game, back = { MPreseasonScreen(game) }))
        if (ui.button("Μεταγραφές", x + half + 14f, top - 84f, half, 84f, Assets.BLUE)) game.go(MMarketScreen(game, back = { MPreseasonScreen(game) }))
        return top - 100f
    }
}

/** Τελευταίες αποφάσεις πριν τη σέντρα, με πρόβλεψη που αλλάζει ζωντανά. */
class MPreMatchScreen(game: ProedrosGame) : MShell(game, -1) {
    override val showTabs = false
    override fun back() { game.go(MOfficeScreen(game)) }
    override fun action(): Pair<String, () -> Unit> = "ΣΕΝΤΡΑ! ▶" to { game.go(MMatchScreen(game)) }

    private fun odds(): Triple<Float, Float, Float> {
        val st = c.setup
        if (st.sold) return Triple(0f, 0f, 1f)
        if (st.soldDraw) return Triple(0f, 1f, 0f)
        if (st.fixedWin) return Triple(1f, 0f, 0f)
        val (ra, rb) = c.goalRates()
        val la = ra * 90f; val lb = rb * 90f
        fun pois(l: Float): FloatArray { val p = FloatArray(11); var f = 1f; for (k in 0..10) { if (k > 0) f *= k; p[k] = (exp(-l.toDouble()) * Math.pow(l.toDouble(), k.toDouble()) / f).toFloat() }; return p }
        val pa = pois(la); val pb = pois(lb)
        var w = 0f; var d = 0f; var l = 0f
        for (i in 0..10) for (j in 0..10) { val p = pa[i] * pb[j]; if (i > j) w += p else if (i == j) d += p else l += p }
        val s = w + d + l
        return Triple(w / s, d / s, l / s)
    }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val o = c.opp(); val s = c.setup; val home = c.isHome(); val wk = c.week().kind
        // ταινία αγώνα
        val bh = 200f
        ui.cover(if (home && !s.neutral && !c.exiled()) a.stadiums[c.stadium] else a.stadiums[3], x, top - bh, w, bh, Color(0.5f, 0.5f, 0.55f, 1f))
        ui.fill(x, top - bh, w, bh, Color(0.04f, 0.05f, 0.12f, 0.6f))
        ui.fill(x, top - 6f, w, 6f, kindColor(wk))
        val hn = if (home) "Πουθεναϊκός FC" else o.name; val an = if (home) o.name else "Πουθεναϊκός FC"
        pcChip(this, if (home) Teams.OURS else o.id, x + 20f, top - 78f, 46f)
        ui.text(hn, x + 56f, top - 30f, a.fMid, Assets.TEXT, w - 80f)
        pcChip(this, if (home) o.id else Teams.OURS, x + 20f, top - 140f, 46f)
        ui.text(an, x + 56f, top - 92f, a.fMid, Assets.TEXT, w - 80f)
        ui.text(c.weekLabel(), x + 20f, top - 160f, a.fSmall, kindColor(wk), w - 40f)
        top -= bh + 24f

        // πρόβλεψη
        top = section("Η πρόβλεψη του «Νηφάλιου»", x, top, w)
        val (pw, pd, pl) = odds()
        for ((label, v, col) in listOf(Triple("Νίκη", pw, Assets.GREEN), Triple("Ισοπαλία", pd, Assets.ORANGE), Triple("Ήττα", pl, Assets.RED))) {
            ui.text(label, x, top, a.fBody, Assets.TEXT, 150f)
            ui.panel(x + 160f, top - 30f, w - 270f, 28f, Assets.BG)
            val fw = (w - 276f) * v
            if (fw > 6f) ui.panel(x + 163f, top - 27f, fw, 22f, col)
            ui.text("${(v * 100).toInt()}%", x + w - 100f, top, a.fBold, col, 100f, Align.right)
            top -= 50f
        }
        val deal = when { s.sold -> "Ο αγώνας είναι «πουλημένος»: οι παίκτες ξέρουν τι να κάνουν."; s.soldDraw -> "Συμφωνημένη ισοπαλία."; s.fixedWin -> "Στημένο: αν ο αντίπαλος κρατήσει τον λόγο του, η νίκη είναι σίγουρη."; else -> "Η πρόβλεψη αλλάζει αμέσως με κάθε επιλογή σου παρακάτω." }
        top = para(deal, x, top, w, if (s.sold || s.soldDraw || s.fixedWin) Assets.GOLD else Assets.MUTED) - 10f

        // αποφάσεις
        if (s.neutral) {
            top = section("Γήπεδο", x, top, w)
            top = para("Ο αγώνας γίνεται σε ουδέτερο γήπεδο. Κανένα εισιτήριο, κανένα ταξίδι για να διαλέξεις.", x, top, w, f = a.fBody) - 10f
        } else if (home && c.closedDoors > 0) {
            top = section("Εισιτήριο", x, top, w)
            top = para("Κεκλεισμένων των θυρών: καθόλου κόσμος, καθόλου έσοδα, καθόλου πλεονέκτημα κερκίδας.", x, top, w, Assets.ORANGE, a.fBody) - 10f
        } else if (home) {
            top = section("Εισιτήριο", x, top, w)
            val prices = if (wk == WeekKind.EURO) listOf(15, 25, 40, 60) else listOf(5, 10, 15, 25)
            val bw = (w - 30f) / 4f
            for ((i, p) in prices.withIndex()) if (ui.button("$p €", x + i * (bw + 10f), top - 84f, bw, 84f, if (s.ticketPrice == p) Assets.RED else Assets.CARD2, f = a.fMid)) s.ticketPrice = p
            top -= 100f
            val att = c.attendance()
            top = para("Αναμενόμενοι θεατές: $att από ${c.capacity()} · Έσοδα περίπου ${Career.eur(att * s.ticketPrice * (if (c.exiled()) 3 else 10) / 10)}", x, top, w)
            val warn = when {
                c.exiled() -> "Το γήπεδο δεν περνάει για Ευρώπη: παίζουμε σε άλλη πόλη, με το 30% των εσόδων και χωρίς έδρα."
                s.ticketPrice >= 25 && wk != WeekKind.EURO -> "Οι οπαδοί θα γκρινιάξουν για την ακρίβεια."
                else -> ""
            }
            if (warn.isNotEmpty()) top = para(warn, x, top, w, Assets.ORANGE)
            top -= 10f
        } else {
            top = section("Ταξίδι", x, top, w)
            for (tr in Travel.values()) {
                val desc = when (tr) {
                    Travel.BUS -> "δωρεάν, φτάνουν πιασμένοι"
                    Travel.FLIGHT -> "${Career.eur(tr.cost)} · κανονικά"
                    Travel.CHARTER -> "${Career.eur(tr.cost)} · ξεκούραστοι"
                }
                val can = c.money >= tr.cost || tr.cost == 0
                if (ui.button("${tr.label}: $desc", x, top - 80f, w, 80f, if (s.travel == tr) Assets.RED else Assets.CARD2, can, a.fBody) && can) s.travel = tr
                top -= 92f
            }
            top -= 8f
        }
        top = section("Πριμ νίκης στους παίκτες", x, top, w)
        val bonuses = listOf(0 to "Τίποτα", 15_000 to "15.000 €", 40_000 to "40.000 €")
        val bw = (w - 20f) / 3f
        for ((i, b) in bonuses.withIndex()) {
            if (ui.button(b.second, x + i * (bw + 10f), top - 84f, bw, 84f, if (s.winBonus == b.first) Assets.RED else Assets.CARD2, c.money >= b.first)) s.winBonus = b.first
        }
        top -= 96f
        top = para("Πληρώνεται μόνο αν κερδίσετε. Πιάνει περισσότερο απέναντι σε μεγάλες ομάδες.", x, top, w, Assets.MUTED) - 14f

        // φάκελος αντιπάλου
        top = section("Φάκελος αντιπάλου", x, top, w)
        top = para("Δύναμη: ${o.strength}% (εμείς ${c.squadStrength()}%)", x, top, w, f = a.fBody)
        top = para(if (o.foreign) "Ξένη ομάδα. Εδώ τα «κόλπα» δεν πιάνουν εύκολα." else "Πρόεδρος: ${o.president}", x, top, w, Assets.MUTED)
        if (!o.foreign && o.id < Teams.N) {
            val tr = c.teams[o.id]
            top = para("${c.position(o.id)}η θέση · ${tr.pts} βαθμοί · γκολ ${tr.gf}-${tr.ga}", x, top, w, Assets.MUTED)
            if (tr.form.isNotEmpty()) { pcForm(this, tr.form, x, top - 28f); top -= 46f }
        }
        val stars = c.oppSquad().filter { it.available }.sortedByDescending { it.rating }.take(3)
        if (stars.isNotEmpty()) top = para("Προσοχή σε: " + stars.joinToString(", ") { it.name + " " + it.rating + "%" + (c.scorerTable[it.name]?.let { s2 -> " (${s2.second} γκολ)" } ?: "") }, x, top, w, Assets.ORANGE)
        val outUs = c.squad.filter { !it.available }
        if (outUs.isNotEmpty()) top = para("Λείπουν από εμάς: " + outUs.joinToString(", ") { it.name }, x, top, w, Assets.RED)
        top -= 10f
        val ref = c.referee()
        top = section("Διαιτητής: ${ref.name}", x, top, w)
        val honest = when { ref.honesty >= 0.7f -> "αδέκαστος, λένε"; ref.honesty >= 0.4f -> "«συζητήσιμος»"; else -> "γνωστός για το «καλό μάτι»" }
        val fear = when { ref.fear >= 0.6f -> "τρέμει τις φωνές"; ref.fear >= 0.3f -> "κάπως φοβιτσιάρης"; else -> "δεν μασάει" }
        top = para("${if (ref.foreign) "Ξένος διαιτητής. " else ""}Φήμη: $honest, $fear.", x, top, w)
        return top
    }
}

/** Ποιο όνομα δείχνει το γήπεδο μας. */
fun stadiumName(c: Career) = Stadium.names[c.stadium]
