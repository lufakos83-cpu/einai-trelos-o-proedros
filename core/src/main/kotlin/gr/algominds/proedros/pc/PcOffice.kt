package gr.algominds.proedros.pc

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.Daily
import gr.algominds.proedros.logic.Sponsor
import gr.algominds.proedros.logic.Stadium
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.Temperament
import gr.algominds.proedros.logic.WeekKind

/** Το γραφείο του προέδρου στο PC: επόμενος αγώνας, κινήσεις, μηνύματα, βαθμολογία. */
class PcOfficeScreen(game: ProedrosGame) : PcShell(game, 0) {

    override fun show() {
        a.crowdOn(false); a.musicOn(false)
        if (c.preseasonPending) { game.go(PcPreseasonScreen(game)); return }
        game.save()
        if (c.pendingCourt != null) { game.go(PcCourtScreen(game)); return }
        game.checkAchievements()
        if (!game.prefs().getBoolean("welcome_pc", false)) {
            game.prefs().putBoolean("welcome_pc", true).flush()
            ui.show(Dialog("Καλώς ήρθες στο γραφείο, πρόεδρε!",
                "Κάθε εβδομάδα έχεις 3 κινήσεις: στήσιμο αγώνα, «κουβέντα» με διαιτητή ή χειριστή VAR, πληρωμή οπαδών και τα κόλπα του επαγγέλματός σου.\n\nΚάθε κόλπο ανεβάζει τη θερμοκρασία με τη δικαιοσύνη. Στο 100 έρχεται δίωξη.\n\nΑριστερά έχεις το μενού για ομάδα, μεταγραφές, οικονομικά και διοργανώσεις. Όταν είσαι έτοιμος, πάτα «Στον αγώνα» ή Space.",
                listOf(Choice("Πάμε!") { null })))
        } else if (!game.prefs().getBoolean("news_v21", false)) {
            game.prefs().putBoolean("news_v21", true).flush()
            ui.show(Dialog("Τι νέο έχει η έκδοση 2.1 (PC)",
                "• ΠΙΟ ΕΛΑΦΡΙΑ: τα email κοστίζουν λιγότερο, ειδικά όταν τα αφήνεις να λήξουν. Στο δικαστήριο η αφαίρεση βαθμών έρχεται μόνο σε βαριές υποθέσεις με κακές επιλογές.\n• ΕΥΚΑΙΡΙΕΣ ΣΤΟ EMAIL: φιλικά τουρνουά, συναυλίες στο γήπεδο, ντοκιμαντέρ, επιδοτήσεις, πωλήσεις παιδιών της ακαδημίας, δανεισμοί, διαφημίσεις, βιβλίο, οικόπεδα, χρηματιστήριο, δημοπρασίες, μπόνους χορηγών. Κάποιες γεμίζουν το ταμείο, άλλες την τσέπη σου.\n• ΣΤΕΛΕΧΗ (Γραφείο → «Στελέχη»): τεχνικός διευθυντής, νομικός σύμβουλος, οικονομικός, ακαδημία. Πέντε υποψήφιοι ανά θέση, από ★ φθηνό μέχρι ★★★★★ ακριβό.\n• ΜΟΝΙΜΟΣ ΔΙΚΗΓΟΡΟΣ: αναλαμβάνει αυτόματα κάθε δίκη χωρίς αμοιβή, μειώνει τα στοιχεία της κατηγορίας από την πρώτη μέρα και δίνει σωστότερες συμβουλές όσο πιο καλός είναι.",
                listOf(Choice("Πάμε!") { null })))
        }
        if (Daily.on && ui.dialog == null) c.daily.pendingReport?.let { rep -> c.daily.pendingReport = null; ui.show(daySummary(rep.newMails, rep.expired, 1)) }
    }

    override fun content(r: Rect, delta: Float) {
        val lw = r.w * 0.6f
        val rx = r.x + lw + 24f; val rw = r.w - lw - 24f
        var top = r.top

        // ---- Ημερολόγιο ως τον αγώνα ----
        val o = c.opp(); val s = c.setup; val home = c.isHome(); val wk = c.week().kind
        val daily = Daily.on
        if (daily) { calendarStrip(r.x, top, lw); top -= 72f }
        // ---- Επόμενος αγώνας ----
        val mh = if (daily) 282f else 300f
        val my = top - mh
        ui.panel(r.x + 3f, my - 5f, lw, mh, Assets.SHADOW)
        ui.cover(if (home && !s.neutral) a.stadiums[c.stadium] else a.stadiums[2], r.x, my, lw, mh, Color(0.42f, 0.42f, 0.48f, 1f))
        ui.fill(r.x, my, lw, mh, Color(0.05f, 0.07f, 0.15f, 0.45f))
        ui.fill(r.x, my + mh - 6f, lw, 6f, kindColor(wk))
        val where = when { s.neutral -> "Ουδέτερο γήπεδο"; home && c.exiled() -> "Εντός, σε «εξορία» (γήπεδο εκτός προδιαγραφών)"; home -> Stadium.names[c.stadium]; else -> "Εκτός έδρας" }
        ui.text(c.weekLabel(), r.x + 28f, my + mh - 24f, if (ui.measure(c.weekLabel(), a.fBold) > lw - 56f) a.fBody else a.fBold, kindColor(wk), lw - 56f)
        ui.text(where, r.x + 28f, my + mh - 58f, a.fSmall, Assets.TEXT, lw / 2f)
        val hn = if (home) "Πουθεναϊκός FC" else o.name; val an = if (home) o.name else "Πουθεναϊκός FC"
        val hid = if (home) Teams.OURS else o.id; val aid = if (home) o.id else Teams.OURS
        pcChip(this, hid, r.x + 28f, my + mh - 140f, 46f); ui.text(hn, r.x + 64f, my + mh - 100f, a.fBig, Assets.TEXT, lw * 0.6f)
        pcChip(this, aid, r.x + 28f, my + mh - 200f, 46f); ui.text(an, r.x + 64f, my + mh - 160f, a.fBig, Assets.TEXT, lw * 0.6f)
        // σύγκριση δυνάμεων
        val us = c.squadStrength(); val them = o.strength
        val bx = r.x + 28f; val bw = lw * 0.5f
        ui.text("Δύναμη", bx, my + 70f, a.fSmall, Assets.MUTED)
        ui.panel(bx, my + 26f, bw, 20f, Assets.BG)
        val tot = (us + them).toFloat()
        ui.panel(bx + 2f, my + 28f, (bw - 4f) * us / tot, 16f, Assets.BLUE)
        ui.panel(bx + 2f + (bw - 4f) * us / tot, my + 28f, (bw - 4f) * them / tot, 16f, tColor(o.id))
        ui.text("εμείς $us%", bx, my + 20f, a.fSmall, Assets.TEXT)
        ui.text("$them% αυτοί", bx, my + 20f, a.fSmall, Assets.TEXT, bw, Align.right)
        ui.area(bx, my + 10f, bw, 80f, "Η δύναμη μετράει τους 11 καλύτερους και τον προπονητή. Έδρα, ηθικό, πριμ και... «βοήθειες» αλλάζουν την εικόνα.")
        if (!o.foreign && o.id < 16 && wk == WeekKind.LEAGUE) {
            val f = c.teams[o.id].form
            if (f.isNotEmpty()) { ui.text("Φόρμα αντιπάλου", bx + bw + 30f, my + 70f, a.fSmall, Assets.MUTED); pcForm(this, f, bx + bw + 30f, my + 18f) }
        }
        ui.text("Διαιτητής: ${c.referee().name}", r.x + lw / 2f, my + mh - 58f, a.fSmall, Assets.TEXT, lw / 2f - 28f, Align.right)
        // ετικέτες
        val tags = mutableListOf<Pair<String, Color>>()
        if (s.fixedWin) tags += "Στημένο" to Assets.GREEN
        if (s.refBought) tags += "Διαιτητής ✓" to Assets.GREEN
        if (s.varBought) tags += "VAR ✓" to Assets.GREEN
        if (s.sold) tags += "Πουλημένο" to Assets.RED
        if (s.soldDraw) tags += "Συμφωνία Χ" to Assets.ORANGE
        if (s.hungover) tags += "Ξενύχτι" to Assets.ORANGE
        if (c.closedDoors > 0 && home) tags += "Κεκλεισμένων" to Assets.RED
        if (s.oppBoughtRef && !s.refBought && c.temperament == Temperament.PARANOID) tags += "Αγορασμένος διαιτητής;" to Assets.RED
        var tx = r.x + lw - 28f
        for ((t, col) in tags.reversed()) {
            val tw = ui.measure(t, a.fSmall) + 26f
            tx -= tw
            ui.panel(tx, my + mh - 126f, tw, 36f, col)
            ui.text(t, tx + 13f, my + mh - 96f, a.fSmall, Assets.TEXT)
            tx -= 8f
        }
        top = my - 26f

        // ---- Κινήσεις ----
        val dots = "●".repeat(c.movesLeft.coerceAtLeast(0)) + "○".repeat((3 - c.movesLeft).coerceIn(0, 3))
        top = pcSection(this, "Κινήσεις εβδομάδας  $dots", r.x, top, lw)
        val cw = (lw - 36f) / 4f; val ch = 150f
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
            (if (c.candidate) Triple("Εκστρατεία", "Ψήφοι ${c.votes()}/${Teams.N - 1}, θέλεις ${Teams.majority}", m) else Triple("Ομοσπονδία", "Πρόεδροι και εκλογές", true)) to { if (c.candidate) ui.show(c.campaignDialog()) else game.go(PcFederationScreen(game)) },
            Triple("Παρεμβάσεις", if (c.x.activeCount() > 0) "Ενεργές: ${c.x.activeCount()}." else if (c.x.protestOpen) "Ένσταση για τον προηγούμενο αγώνα." else "Γρασίδι, προβολείς, ενστάσεις.", true) to { ui.show(c.x.interventionsDialog()) },
        )
        val accents = listOf(Assets.RED, Assets.RED, Assets.RED, Assets.ORANGE, Assets.BLUE, Assets.BLUE, Assets.GOLD, Assets.GREEN)
        for ((i, act) in acts.withIndex()) {
            val (info, run) = act
            val x = r.x + (i % 4) * (cw + 12f); val y = top - ch - (i / 4) * (ch + 12f)
            val en = info.third
            val hov = en && ui.hovering(x, y, cw, ch)
            ui.card(x, y + (if (hov) 2f else 0f), cw, ch, if (!en) Assets.DISABLED else if (hov) Assets.CARD3 else Assets.CARD2)
            ui.fill(x, y + (if (hov) 2f else 0f) + 14f, 5f, ch - 28f, accents[i])
            val yy = y + (if (hov) 2f else 0f)
            a.iconFor(info.first)?.let { ui.image(it, x + cw - 44f, yy + 8f, 34f, 34f, if (en) Color.WHITE else Color(1f, 1f, 1f, 0.35f)) }
            val fits = ui.measure(info.first, a.fMid) <= cw - 40f
            val tf = if (fits) a.fMid else a.fBold
            val th = if (fits) 36f else ui.measure(info.first, a.fBold, cw - 34f, true)
            ui.text(info.first, x + 18f, y + ch - 12f, tf, if (en) Assets.TEXT else Assets.MUTED, cw - 34f, Align.left, !fits)
            val dh = ui.measure(info.second, a.fSmall, cw - 40f, true)
            val room = ch - 26f - th - 12f
            if (dh <= room) ui.text(info.second, x + 18f, y + ch - 20f - th - 6f, a.fSmall, Assets.MUTED, cw - 40f, Align.left, true)
            if (ui.area(x, y, cw, ch, if (dh > room) info.second else null) && en) { a.play("click", 0.5f); run() }
        }
        top -= ch * 2 + 12f + 24f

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
        for (n in c.weekNotes.filter { it.startsWith("Ρεπό") || it.startsWith("Πλέι") || it.startsWith("Πλεϊ") }) notes += n to Assets.BLUE
        for (n in c.x.officeNotes()) notes += n to Assets.GOLD
        for ((n, col) in notes) {
            if (top < r.y + 30f) break
            ui.dot(r.x + 10f, top - 12f, 6f, col)
            top -= ui.text(n, r.x + 28f, top, a.fSmall, Assets.TEXT, lw - 40f, Align.left, true) + 12f
        }

        // ---- Δεξιά στήλη: σήμερα, μηνύματα, η μέρα σου ----
        var rt = r.top
        if (daily) rt = todayCard(rx, rt, rw)
        val offer = c.message()
        val msgH = if (daily) 116f else 150f
        ui.card(rx, rt - msgH, rw, msgH, if (offer != null) Assets.CARD3 else Assets.CARD)
        ui.text(if (daily) "ΤΗΛΕΦΩΝΟ" else "ΜΗΝΥΜΑΤΑ", rx + 24f, rt - 22f, a.fSmall, Assets.MUTED)
        if (offer != null) {
            val pulse = kotlin.math.sin(ui.time * 5f) * 0.5f + 0.5f
            val fo = if (offer.face >= 0) 86f else 0f
            if (offer.face >= 0) ui.face(offer.face, rx + 58f, rt - 84f, 34f)
            ui.text("✉ ${offer.title}" + (if (c.x.inbox.size + (if (c.pendingOffer != null) 1 else 0) > 1) "  (+${c.x.inbox.size + (if (c.pendingOffer != null) 1 else 0) - 1})" else ""), rx + 24f + fo, rt - 56f, a.fBold, Color(Assets.GOLD).lerp(Assets.TEXT, pulse * 0.5f), rw - 48f - fo, Align.left, true)
            if (ui.button("Άνοιξε", rx + rw - 200f, rt - msgH + 14f, 176f, 50f, Assets.RED)) { ui.show(c.takeMessage()) }
        } else ui.text(if (daily) "Κανένα τηλεφώνημα. Για την ώρα." else "Κανένα νέο μήνυμα. Ήσυχη εβδομάδα... για την ώρα.", rx + 24f, rt - 56f, a.fBody, Assets.MUTED, rw - 48f, Align.left, true)
        rt -= msgH + 20f
        if (daily) { rt = dayActs(rx, rt, rw); return }

        // ---- Μικρή βαθμολογία ----
        rt = pcSection(this, "Βαθμολογία", rx, rt, rw)
        val tab = c.table()
        val ourPos = tab.indexOfFirst { it.id == Teams.OURS }
        val rows = (listOf(0, 1, 2) + (ourPos - 2..ourPos + 2)).filter { it in tab.indices }.distinct().sorted()
        var prev = -1
        for (i in rows) {
            if (prev >= 0 && i > prev + 1) { ui.text("···", rx + 20f, rt, a.fSmall, Assets.MUTED); rt -= 24f }
            val t = tab[i]
            val ours = t.id == Teams.OURS
            if (ours) ui.panel(rx, rt - 38f, rw, 42f, Assets.RED) else if (i < 5) ui.panel(rx, rt - 38f, rw, 42f, Assets.CARD)
            ui.text("${i + 1}", rx + 12f, rt - 8f, a.fSmall, Assets.TEXT, 30f, Align.right)
            pcChip(this, t.id, rx + 54f, rt - 32f, 28f)
            ui.text(Teams.defs[t.id].short, rx + 80f, rt - 8f, if (ours) a.fBold else a.fBody, Assets.TEXT, rw - 200f)
            ui.text("${t.played}", rx + rw - 120f, rt - 8f, a.fSmall, Assets.MUTED, 40f, Align.right)
            ui.text("${t.pts}", rx + rw - 64f, rt - 8f, a.fBold, Assets.GOLD, 50f, Align.right)
            rt -= 44f; prev = i
        }
        rt -= 18f

        // ---- Επόμενες αγωνιστικές ----
        if (rt > r.y + 120f) {
            rt = pcSection(this, "Προσεχώς", rx, rt, rw)
            val base = c.week().leagueRound + 1
            val fx = c.fixtures()
            for (k in 1..3) {
                val rd = base + k - 1
                if (rd !in 1..c.totalRounds || rt < r.y + 30f) break
                val f = fx[rd - 1].firstOrNull { it.home == Teams.OURS || it.away == Teams.OURS }
                if (f == null) { ui.text("${rd}η", rx + 10f, rt, a.fSmall, Assets.MUTED, 50f); ui.text("ρεπό", rx + 92f, rt, a.fSmall, Assets.MUTED, rw - 100f); rt -= 36f; continue }
                val opp = if (f.home == Teams.OURS) f.away else f.home
                ui.text("${rd}η", rx + 10f, rt, a.fSmall, Assets.MUTED, 50f)
                pcChip(this, opp, rx + 66f, rt - 24f, 26f)
                ui.text("${if (f.home == Teams.OURS) "εντός" else "εκτός"} · ${Teams.defs[opp].name}", rx + 92f, rt, a.fSmall, Assets.TEXT, rw - 100f)
                rt -= 36f
            }
        }
    }

    private fun calendarStrip(x: Float, top: Float, w: Float) {
        val d = c.daily
        val from = d.today; val to = d.matchDay()
        val days = (from..to).toList().let { if (it.size > 8) it.take(7) + to else it }
        val bw = (w - (days.size - 1) * 8f) / days.size
        for ((i, day) in days.withIndex()) {
            val bx = x + i * (bw + 8f)
            val isToday = day == from; val isMatch = day == to
            val col = when { isMatch -> kindColor(c.week().kind).cpy().lerp(Assets.CARD, 0.45f); isToday -> Assets.BLUE; else -> Assets.CARD }
            ui.panel(bx, top - 60f, bw, 60f, col)
            ui.text(d.dateShort(day), bx, top - 10f, a.fSmall, if (isToday || isMatch) Assets.TEXT else Assets.MUTED, bw, Align.center)
            val sub = when { isMatch -> "vs " + c.opp().short; isToday -> "${"●".repeat(d.hours.coerceAtLeast(0))}${"○".repeat((Daily.HOURS - d.hours).coerceAtLeast(0))}"; else -> "" }
            val due = d.open().count { it.deadline == day }
            ui.text(if (sub.isEmpty() && due > 0) "✉ $due λήγει" else sub, bx, top - 34f, a.fSmall, if (isMatch) Assets.GOLD else if (sub.isEmpty()) Assets.ORANGE else Assets.TEXT, bw, Align.center)
        }
    }

    private fun todayCard(x: Float, top: Float, w: Float): Float {
        val d = c.daily
        val h = 172f
        ui.card(x, top - h, w, h, Assets.CARD2)
        ui.fill(x, top - 6f, w, 6f, Assets.BLUE)
        ui.text("ΣΗΜΕΡΑ", x + 24f, top - 22f, a.fSmall, Assets.MUTED)
        ui.text(d.dateLong(), x + 24f, top - 50f, a.fBold, Assets.TEXT, w - 48f)
        ui.text(if (d.matchToday) "Μέρα αγώνα!" else "Αγώνας σε ${d.daysLeft()} ${if (d.daysLeft() == 1) "μέρα" else "μέρες"} · Ώρες: ${"●".repeat(d.hours.coerceAtLeast(0))}${"○".repeat((Daily.HOURS - d.hours).coerceAtLeast(0))}", x + 24f, top - 82f, a.fSmall, if (d.matchToday) Assets.GOLD else Assets.TEXT, w - 48f)
        val open = d.open().size; val urg = d.urgentOpen()
        val pulse = if (urg > 0) kotlin.math.sin(ui.time * 5f) * 0.5f + 0.5f else 0f
        val sw = 190f
        if (ui.button("Στελέχη ${c.staff.members.size}/4", x + w - 24f - sw, top - h + 12f, sw, 46f, Assets.GOLD.cpy().lerp(Assets.CARD, 0.45f), f = a.fSmall, tip = "Τεχνικός διευθυντής, νομικός σύμβουλος, οικονομικός, ακαδημία")) ui.show(c.staff.dialog())
        if (ui.button(if (open > 0) "✉ Email: $open" + (if (urg > 0) " · $urg επείγοντα" else "") else "✉ Email: όλα απαντημένα", x + 24f, top - h + 12f, w - 58f - sw, 46f, if (urg > 0) Color(Assets.RED).lerp(Assets.GOLD, pulse * 0.4f) else if (open > 0) Assets.BLUE else Assets.CARD, f = a.fSmall)) game.go(PcMailScreen(game))
        return top - h - 20f
    }

    private fun dayActs(x: Float, top0: Float, w: Float): Float {
        val d = c.daily
        var top = pcSection(this, "Η μέρα σου  ${"●".repeat(d.hours.coerceAtLeast(0))}${"○".repeat((Daily.HOURS - d.hours).coerceAtLeast(0))}", x, top0, w)
        val acts = d.acts()
        val cols = 2; val bw = (w - 10f) / cols; val bh = 62f
        for ((i, act) in acts.withIndex()) {
            val bx = x + (i % cols) * (bw + 10f); val by = top - bh - (i / cols) * (bh + 8f)
            if (by < 30f) break
            val en = act.enabled && !d.matchToday
            if (ui.button(act.name, bx, by, bw, bh, if (en) Assets.CARD2 else Assets.DISABLED, en, f = a.fSmall, tip = act.desc + if (act.cost > 0) " · ${act.cost} ώρα" else "")) {
                a.play("click", 0.5f)
                act.run()?.let { ui.show(it) }
            }
        }
        top -= ((acts.size + cols - 1) / cols) * (bh + 8f)
        if (d.matchToday) ui.text("Σήμερα παίζουμε. Οι δουλειές περιμένουν μέχρι αύριο.", x, top - 6f, a.fSmall, Assets.MUTED, w, Align.left, true)
        return top
    }
}
