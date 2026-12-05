package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Daily
import gr.algominds.proedros.logic.Mail
import gr.algominds.proedros.logic.MailBook
import gr.algominds.proedros.logic.ok

/** Το email του προέδρου: εισερχόμενα με προθεσμίες, ανάγνωση, απάντηση ή ανάθεση σε στέλεχος. */
class PcMailScreen(game: ProedrosGame) : PcShell(game, 1) {
    private var folder = 0
    private var selId = -1

    override fun show() {
        a.crowdOn(false)
        selId = c.daily.open().minByOrNull { it.deadline }?.id ?: c.daily.mails.firstOrNull()?.id ?: -1
    }

    private fun fit(s: String, f: com.badlogic.gdx.graphics.g2d.BitmapFont, w: Float): String {
        if (ui.measure(s, f) <= w) return s
        var t = s
        while (t.length > 4 && ui.measure("$t…", f) > w) t = t.dropLast(1)
        return t.trimEnd() + "…"
    }

    override fun content(r: Rect, delta: Float) {
        val d = c.daily
        val lw = r.w * 0.42f
        val rx = r.x + lw + 20f; val rw = r.w - lw - 20f
        // ---- Λίστα ----
        var top = r.top
        val inbox = d.open().sortedWith(compareBy<Mail> { it.deadline }.thenByDescending { it.id })
        val done = d.mails.filter { it.done }
        val tabs = listOf("Εισερχόμενα (${inbox.size})", "Απαντημένα (${done.size})")
        val tw = (lw - 10f) / 2f
        for ((i, t) in tabs.withIndex()) if (ui.button(t, r.x + i * (tw + 10f), top - 50f, tw, 50f, if (folder == i) Assets.RED else Assets.CARD2, f = a.fSmall)) { folder = i; scrollY = 0f }
        top -= 62f
        val autoTxt = "Αυτόματη ανάθεση σε στελέχη: " + if (d.autoDelegate) "ΝΑΙ" else "ΟΧΙ"
        if (ui.button(autoTxt, r.x, top - 40f, lw, 40f, Assets.CARD, f = a.fSmall, tip = "Αν ένα email λήξει και υπάρχει το κατάλληλο στέλεχος (π.χ. νομικός σύμβουλος για αγωγές), αποφασίζει εκείνο. Αλλιώς ισχύει η χειρότερη επιλογή.")) d.autoDelegate = !d.autoDelegate
        top -= 52f
        val list = if (folder == 0) inbox else done
        val rowH = 74f
        val avail = top - r.y
        val sc = scrolled(list.size * (rowH + 6f) - avail, rowH)
        var y = top + sc
        if (list.isEmpty()) ui.text(if (folder == 0) "Άδειο inbox. Απόλαυσέ το, δεν θα κρατήσει." else "Τίποτα ακόμα.", r.x + 10f, top - 10f, a.fBody, Assets.MUTED, lw - 20f, Align.left, true)
        for (m in list) {
            if (y - rowH < r.y) break
            if (y > top + 1f) { y -= rowH + 6f; continue }
            val v = MailBook.view(c, m)
            val sel = m.id == selId
            val left = m.deadline - d.today
            ui.panel(r.x, y - rowH, lw, rowH, if (sel) Assets.CARD3 else Assets.CARD)
            if (!m.read && !m.done) ui.fill(r.x, y - rowH + 8f, 5f, rowH - 16f, Assets.GOLD)
            if (v.face >= 0) ui.face(v.face, r.x + 40f, y - rowH / 2f, 24f) else { ui.dot(r.x + 40f, y - rowH / 2f, 24f, Assets.CARD2); ui.text("✉", r.x + 16f, y - 24f, a.fBold, Assets.MUTED, 48f, Align.center) }
            val ff = if (!m.read && !m.done) a.fBold else a.fBody
            ui.text(fit(v.from, ff, lw - 240f), r.x + 76f, y - 8f, ff, Assets.TEXT, lw - 240f)
            ui.text(fit(v.subject, a.fSmall, lw - 90f), r.x + 76f, y - 40f, a.fSmall, Assets.MUTED, lw - 90f)
            val (badge, bc) = when {
                m.done && m.expired -> "έληξε" to Assets.MUTED
                m.done -> "✓" to Assets.GREEN
                left <= 0 -> "λήγει ΣΗΜΕΡΑ" to Assets.RED
                left == 1 -> "λήγει αύριο" to Assets.ORANGE
                else -> "σε $left μέρες" to Assets.MUTED
            }
            ui.text(badge, r.x + lw - 150f, y - 10f, a.fSmall, bc, 140f, Align.right)
            if (ui.area(r.x, y - rowH, lw, rowH)) { selId = m.id; m.read = true; a.play("click", 0.3f) }
            y -= rowH + 6f
        }

        // ---- Ανάγνωση ----
        val m = d.mails.firstOrNull { it.id == selId } ?: list.firstOrNull()
        ui.card(rx, r.y, rw, r.h, Assets.CARD)
        if (m == null) { ui.text("Διάλεξε ένα email.", rx + 30f, r.top - 30f, a.fBody, Assets.MUTED, rw - 60f); return }
        m.read = true
        val v = MailBook.view(c, m)
        var t = r.top - 24f
        if (v.face >= 0) ui.face(v.face, rx + 66f, t - 42f, 40f)
        val fx = rx + (if (v.face >= 0) 124f else 30f)
        ui.text(v.from, fx, t, a.fBold, Assets.TEXT, rw - (fx - rx) - 30f)
        ui.text(v.role + " · " + d.dateShort(m.day), fx, t - 34f, a.fSmall, Assets.MUTED, rw - (fx - rx) - 30f)
        if (!m.done) {
            val left = m.deadline - d.today
            ui.text(if (left <= 0) "Προθεσμία: ΣΗΜΕΡΑ" else "Προθεσμία: ${d.dateShort(m.deadline)}", fx, t - 62f, a.fSmall, if (left <= 1) Assets.RED else Assets.GOLD, rw - (fx - rx) - 30f)
        }
        t -= 104f
        ui.fill(rx + 24f, t + 8f, rw - 48f, 2f, Assets.CARD3)
        t -= ui.text(v.subject, rx + 30f, t - 6f, a.fMid, Assets.TEXT, rw - 60f, Align.left, true) + 20f
        t -= ui.text(v.body, rx + 30f, t, a.fBody, Assets.TEXT, rw - 60f, Align.left, true) + 26f
        if (m.done) {
            val ph = ui.measure(m.result, a.fBody, rw - 100f, true) + 70f
            ui.panel(rx + 30f, t - ph, rw - 60f, ph, Assets.PAPER)
            ui.text(if (m.expired) "ΧΩΡΙΣ ΑΠΑΝΤΗΣΗ" else "Η ΑΠΑΝΤΗΣΗ ΣΟΥ", rx + 50f, t - 14f, a.fSmall, Assets.INK)
            ui.text(m.result, rx + 50f, t - 46f, a.fBody, Assets.INK, rw - 100f, Align.left, true)
            return
        }
        for ((i, o) in v.opts.withIndex()) {
            val en = o.enabled && o.hours <= d.hours
            val label = "${i + 1}.  ${o.label}" + if (o.hours > 0) "  (${o.hours} ${if (o.hours == 1) "ώρα" else "ώρες"})" else ""
            val bh = (ui.measure(label, a.fBody, rw - 90f, true) + 30f).coerceAtLeast(58f)
            if (t - bh < r.y + 70f) break
            if (ui.button(label, rx + 30f, t - bh, rw - 60f, bh, if (i == 0) Assets.BLUE else Assets.CARD2, en, f = a.fBody, tip = o.tip.ifEmpty { null }) || (en && ui.key(Input.Keys.NUM_1 + i))) {
                val res = MailBook.answer(c, m, i)
                a.play("paper", 0.5f)
                game.save()
                if (c.pendingCourt != null) { ui.show(ok("Δικαστήριο", res + "\n\nΗ υπόθεση πάει στα δικαστήρια.")); game.go(PcOfficeScreen(game)); return }
                break
            }
            t -= bh + 10f
        }
        val role = v.deleg
        if (role != null) {
            val st = c.staff.members[role]
            if (st != null) {
                if (ui.button("Ανάθεση στον ${st.name} (${role.title} ${st.stars})", rx + 30f, r.y + 16f, rw - 60f, 54f, Assets.GOLD.cpy().lerp(Assets.CARD, 0.4f), f = a.fSmall, tip = "Αποφασίζει εκείνος. Όσο καλύτερος, τόσο πιο σωστά.")) { MailBook.delegate(c, m); a.play("paper", 0.5f); game.save() }
            } else ui.text("Αν είχες ${role.title.lowercase()}, θα μπορούσες να του το αναθέσεις.", rx + 30f, r.y + 50f, a.fSmall, Assets.MUTED, rw - 60f, Align.left, true)
        }
    }
}

/** Επιχειρήσεις: προσωπική περιουσία, εμπορικό τμήμα, social media, κρυπτο, οικογένεια. */
class PcBizScreen(game: ProedrosGame) : PcShell(game, 5) {
    override fun content(r: Rect, delta: Float) {
        val d = c.daily
        val gap = 20f
        val cw = (r.w - gap) / 2f; val ch = (r.h - gap) / 2f
        // ---- 1. Προσωπική περιουσία ----
        run {
            val x = r.x; val y = r.y + ch + gap
            ui.card(x, y, cw, ch, Assets.CARD)
            ui.fill(x, y + ch - 6f, cw, 6f, Assets.GOLD)
            var t = y + ch - 24f
            ui.text("ΠΡΟΣΩΠΙΚΗ ΠΕΡΙΟΥΣΙΑ", x + 24f, t, a.fSmall, Assets.MUTED); t -= 30f
            ui.text(Career.eur(d.wallet), x + 24f, t, a.fBig, Assets.GOLD, cw - 48f); t -= 70f
            ui.text("${d.bizName} · υγεία επιχείρησης ${d.bizHealth}%", x + 24f, t, a.fSmall, Assets.TEXT, cw - 48f); t -= 30f
            ui.panel(x + 24f, t - 18f, cw - 48f, 18f, Assets.BG)
            ui.panel(x + 26f, t - 16f, (cw - 52f) * d.bizHealth / 100f + 2f, 14f, if (d.bizHealth >= 60) Assets.GREEN else if (d.bizHealth >= 35) Assets.ORANGE else Assets.RED)
            t -= 32f
            t -= ui.text("Κάθε μήνα το 60% του εισοδήματός σου πηγαίνει στον σύλλογο και το υπόλοιπο στην τσέπη σου, ανάλογα με το πώς πάει η επιχείρηση. Πέρνα από την επιχείρηση για να μην πέφτει.", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f, Align.left, true) + 14f
            val bw = (cw - 48f - 20f) / 3f
            val bh = 64f; val by = y + 18f
            if (ui.button("+100.000 € στον σύλλογο", x + 24f, by, bw, bh, Assets.GREEN, d.wallet >= 100_000, f = a.fSmall)) { d.inject(100_000); a.play("cash", 0.6f) }
            if (ui.button("+500.000 € στον σύλλογο", x + 34f + bw, by, bw, bh, Assets.GREEN, d.wallet >= 500_000, f = a.fSmall)) { d.inject(500_000); a.play("cash", 0.6f) }
            if (ui.button("Πάρε 100.000 € από τον σύλλογο", x + 44f + 2 * bw, by, bw, bh, Assets.RED, c.money >= 100_000, f = a.fSmall, tip = "«Αμοιβή προέδρου». Ανεβάζει τη θερμοκρασία.")) d.withdraw(100_000)
        }
        // ---- 2. Εμπορικό ----
        run {
            val x = r.x + cw + gap; val y = r.y + ch + gap
            ui.card(x, y, cw, ch, Assets.CARD)
            ui.fill(x, y + ch - 6f, cw, 6f, Assets.BLUE)
            var t = y + ch - 24f
            ui.text("ΕΜΠΟΡΙΚΟ ΤΜΗΜΑ", x + 24f, t, a.fSmall, Assets.MUTED); t -= 34f
            ui.text("Μπουτίκ: ${d.boutiqueName}", x + 24f, t, a.fBody, Assets.TEXT, cw - 48f); t -= 34f
            ui.text("Φανέλα: ${d.kitName}" + if (d.kitHit > 1.3f) " (ανάρπαστη!)" else if (d.kitHit < 0.9f) " (έγινε meme)" else "", x + 24f, t, a.fBody, Assets.TEXT, cw - 48f); t -= 34f
            ui.text("Φανέλες και αναμνηστικά: ~${Career.eur(d.merchMonthly())}/μήνα", x + 24f, t, a.fBody, Assets.GOLD, cw - 48f); t -= 44f
            ui.text("Μικροί χορηγοί (${d.sponsors.size}/3)" + if (d.naming.isNotEmpty()) " · Γήπεδο: «${d.naming}»" else "", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f); t -= 30f
            if (d.sponsors.isEmpty()) { ui.text("Κανένας ακόμα. Πήγαινε σε κάνα γεύμα με επιχειρηματίες.", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f); t -= 28f }
            for (s in d.sponsors) { ui.text("• ${s.first}: ${Career.eur(s.second)}/μήνα" + if (s.third) "  (ύποπτος)" else "", x + 24f, t, a.fSmall, if (s.third) Assets.ORANGE else Assets.TEXT, cw - 48f); t -= 28f }
            if (d.boutique < 3 && ui.button((if (d.boutique == 0) "Άνοιξε μπουτίκ" else "Αναβάθμιση μπουτίκ") + " · ${Career.eur(d.boutiqueCost())}", x + 24f, y + 18f, cw - 48f, 60f, Assets.BLUE, c.money >= d.boutiqueCost(), f = a.fSmall)) ui.show(d.boutiqueDialog())
        }
        // ---- 3. Social ----
        run {
            val x = r.x; val y = r.y
            ui.card(x, y, cw, ch, Assets.CARD)
            ui.fill(x, y + ch - 6f, cw, 6f, Assets.RED)
            var t = y + ch - 24f
            ui.text("SOCIAL MEDIA", x + 24f, t, a.fSmall, Assets.MUTED); t -= 30f
            ui.text("${d.followersTxt()} ακόλουθοι", x + 24f, t, a.fBig, Assets.TEXT, cw - 48f); t -= 70f
            for (p in d.posts.take(4)) { t -= ui.text("• $p", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f, Align.left, true) + 8f }
            if (d.posts.isEmpty()) ui.text("Καμία ανάρτηση ακόμα. Οι ακόλουθοι φέρνουν πωλήσεις και χορηγούς.", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f, Align.left, true)
            if (ui.button("Νέα ανάρτηση (1 ώρα)", x + 24f, y + 18f, cw - 48f, 60f, Assets.RED, d.hours >= 1 && !d.matchToday, f = a.fSmall)) ui.show(d.postDialog())
        }
        // ---- 4. Κρυπτο και οικογένεια ----
        run {
            val x = r.x + cw + gap; val y = r.y
            ui.card(x, y, cw, ch, Assets.CARD)
            ui.fill(x, y + ch - 6f, cw, 6f, Assets.GREEN)
            var t = y + ch - 24f
            ui.text("POUTHENACOIN", x + 24f, t, a.fSmall, Assets.MUTED); t -= 30f
            if (d.coin) {
                ui.text("%.2f €".format(d.coinPrice), x + 24f, t, a.fBig, Assets.TEXT, cw / 2f)
                ui.text("Τα δικά σου: ${Career.eur(d.coinValue())}", x + cw / 2f, t - 10f, a.fSmall, Assets.GOLD, cw / 2f - 24f, Align.right)
                t -= 70f
                val hist = d.coinHist.toList()
                if (hist.size >= 2) {
                    val gw = cw - 48f; val gh = 90f; val mx = hist.max().coerceAtLeast(0.01f)
                    ui.panel(x + 24f, t - gh, gw, gh, Assets.BG)
                    val n = hist.size
                    for ((i, v) in hist.withIndex()) {
                        val bx = x + 26f + i * (gw - 4f) / n
                        val hh = (gh - 6f) * v / mx
                        ui.fill(bx, t - gh + 3f, ((gw - 4f) / n - 1f).coerceAtLeast(1f), hh, if (i > 0 && v < hist[i - 1]) Assets.RED else Assets.GREEN)
                    }
                    t -= gh + 14f
                }
                if (ui.button("Πούλα τα δικά σου", x + 24f, y + 90f, cw - 48f, 50f, Assets.RED, d.coinStake > 0, f = a.fSmall)) ui.show(d.coinDialog())
            } else {
                t -= ui.text("Δεν έχεις ακόμα νόμισμα. Κάποια στιγμή θα σου γράψει ο «κρυπτο-σύμβουλος».", x + 24f, t, a.fSmall, Assets.MUTED, cw - 48f, Align.left, true) + 20f
            }
            // Οικογένεια
            ui.text("Οικογένεια ${d.family}%", x + 24f, y + 64f, a.fSmall, Assets.TEXT, 240f)
            ui.panel(x + 260f, y + 40f, cw - 284f, 20f, Assets.BG)
            ui.panel(x + 262f, y + 42f, (cw - 288f) * d.family / 100f + 2f, 16f, if (d.family >= 50) Assets.GREEN else if (d.family >= 25) Assets.ORANGE else Assets.RED)
            ui.area(x + 24f, y + 20f, cw - 48f, 60f, "Πέφτει κάθε μέρα που δεν είσαι σπίτι. Πολύ χαμηλά, και η γυναίκα σου παίρνει τη μισή περιουσία.")
        }
    }
}
