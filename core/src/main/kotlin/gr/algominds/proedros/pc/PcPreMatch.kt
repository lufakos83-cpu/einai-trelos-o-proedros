package gr.algominds.proedros.pc

import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Sponsor
import gr.algominds.proedros.logic.Stadium
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.Travel
import gr.algominds.proedros.logic.WeekKind
import kotlin.math.exp

/** Καλοκαίρι στο PC: προετοιμασία, χορηγός, και μετά ξεκινά η σεζόν. */
class PcPreseasonScreen(game: ProedrosGame) : PcShell(game, -1) {
    private var prep = 1
    private var sponsor = if (c.sponsor == Sponsor.NONE) Sponsor.SOUVLAKI else c.sponsor

    override fun show() { a.crowdOn(false); game.save() }
    override fun back() { game.go(PcMenuScreen(game)) }
    override fun kickLabel() = "ΞΕΚΙΝΑ Η ΣΕΖΟΝ ▶"
    override fun goMatch() {
        if (c.money < c.preps[prep].cost) prep = 0
        c.choosePrep(prep, sponsor)
        a.play("whistle", 0.5f)
        game.go(PcOfficeScreen(game))
    }

    override fun content(r: Rect, delta: Float) {
        // Ταινία καλοκαιριού
        val bh = 150f
        ui.panel(r.x + 3f, r.top - bh - 5f, r.w, bh, Assets.SHADOW)
        ui.cover(a.stadiums[c.stadium], r.x, r.top - bh, r.w, bh, Color(0.55f, 0.55f, 0.6f, 1f))
        ui.fill(r.x, r.top - bh, r.w, bh, Color(0.05f, 0.06f, 0.14f, 0.5f))
        ui.text("Καλοκαίρι ${c.season}", r.x + 30f, r.top - 24f, a.fBig, Assets.TEXT)
        val euro = if (c.euroComp.title.isNotEmpty()) "Φέτος παίζουμε στο ${c.euroComp.title}${if (c.euroQual) " (από τα προκριματικά)" else ""}." else "Φέτος δεν έχουμε Ευρώπη. Η χρονιά κρίνεται στο πρωτάθλημα και στο κύπελλο."
        ui.text(euro, r.x + 30f, r.top - 86f, a.fBody, Assets.GOLD, r.w - 60f)
        ui.text("Η μεταγραφική περίοδος είναι ανοιχτή. Γήπεδο: ${Stadium.names[c.stadium]}.", r.x + 30f, r.top - 118f, a.fSmall, Assets.TEXT, r.w - 60f)
        var top = r.top - bh - 30f

        // Προετοιμασία
        val lw = r.w * 0.56f
        var t = pcSection(this, "Προετοιμασία", r.x, top, lw)
        val cw = (lw - 16f) / 2f; val ch = 150f
        for ((i, p) in c.preps.withIndex()) {
            val x = r.x + (i % 2) * (cw + 16f); val y = t - ch - (i / 2) * (ch + 16f)
            val can = c.money >= p.cost
            val sel = prep == i
            val hov = can && ui.hovering(x, y, cw, ch)
            ui.card(x, y, cw, ch, if (!can) Assets.DISABLED else if (sel) Assets.CARD3 else if (hov) Assets.CARD2 else Assets.CARD)
            if (sel) { ui.fill(x, y + ch - 6f, cw, 6f, Assets.RED) }
            ui.text(p.title, x + 20f, y + ch - 20f, a.fBold, if (can) Assets.TEXT else Assets.MUTED, cw - 40f)
            ui.text(if (p.cost == 0) "δωρεάν" else Career.eur(p.cost), x + 20f, y + ch - 54f, a.fSmall, Assets.GOLD, cw - 40f)
            ui.text(p.text, x + 20f, y + ch - 84f, a.fSmall, Assets.MUTED, cw - 40f, Align.left, true)
            if (ui.area(x, y, cw, ch, "Δύναμη ${if (p.bonus >= 0) "+" else ""}${p.bonus} · Ηθικό ${if (p.morale >= 0) "+" else ""}${p.morale}") && can) { prep = i; a.play("click", 0.5f) }
        }
        t -= ch * 2 + 16f + 20f
        ui.text("Η προετοιμασία δίνει μπόνους δύναμης για όλη τη σεζόν και αλλάζει το αρχικό ηθικό.", r.x, t, a.fSmall, Assets.MUTED, lw)

        // Χορηγός
        val rx = r.x + lw + 30f; val rw = r.w - lw - 30f
        var st = pcSection(this, "Χορηγός φανέλας", rx, top, rw)
        val sh = 118f
        for (s in listOf(Sponsor.SOUVLAKI, Sponsor.COOP, Sponsor.SHADY)) {
            val y = st - sh
            val sel = sponsor == s
            val hov = ui.hovering(rx, y, rw, sh)
            ui.card(rx, y, rw, sh, if (sel) Assets.CARD3 else if (hov) Assets.CARD2 else Assets.CARD)
            if (sel) ui.fill(rx, y + 14f, 6f, sh - 28f, Assets.RED)
            ui.text(s.title, rx + 22f, y + sh - 16f, a.fBold, Assets.TEXT, rw - 44f)
            ui.text("${Career.eur(s.perSeason)} τη σεζόν", rx + 22f, y + sh - 48f, a.fSmall, Assets.GOLD, rw - 44f)
            ui.text(s.desc, rx + 22f, y + sh - 74f, a.fSmall, Assets.MUTED, rw - 44f, Align.left, true)
            if (ui.area(rx, y, rw, sh)) { sponsor = s; a.play("click", 0.5f) }
            st -= sh + 10f
        }
        st -= 10f
        val half = (rw - 14f) / 2f
        if (ui.button("Ρόστερ", rx, st - 64f, half, 64f, Assets.CARD2)) game.go(PcSquadScreen(game))
        if (ui.button("Μεταγραφές", rx + half + 14f, st - 64f, half, 64f, Assets.BLUE)) game.go(PcMarketScreen(game))
    }
}

/** Τελευταίες αποφάσεις πριν τη σέντρα, με πρόβλεψη που αλλάζει ζωντανά. */
class PcPreMatchScreen(game: ProedrosGame) : PcShell(game, -1) {
    override fun kickLabel() = "ΣΕΝΤΡΑ! ▶"
    override fun goMatch() { game.go(PcMatchScreen(game)) }
    override fun back() { game.go(PcOfficeScreen(game)) }

    /** Πιθανότητες νίκης, ισοπαλίας, ήττας με κατανομή Poisson πάνω στα ποσοστά γκολ του αγώνα. */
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

    override fun content(r: Rect, delta: Float) {
        val o = c.opp(); val s = c.setup; val home = c.isHome(); val wk = c.week().kind
        // Ταινία αγώνα
        val bh = 130f
        ui.panel(r.x + 3f, r.top - bh - 5f, r.w, bh, Assets.SHADOW)
        ui.cover(if (home && !s.neutral && !c.exiled()) a.stadiums[c.stadium] else a.stadiums[3], r.x, r.top - bh, r.w, bh, Color(0.5f, 0.5f, 0.55f, 1f))
        ui.fill(r.x, r.top - bh, r.w, bh, Color(0.04f, 0.05f, 0.12f, 0.55f))
        ui.fill(r.x, r.top - 6f, r.w, 6f, kindColor(wk))
        val hn = if (home) "Πουθεναϊκός FC" else o.name; val an = if (home) o.name else "Πουθεναϊκός FC"
        pcChip(this, if (home) Teams.OURS else o.id, r.x + 30f, r.top - 96f, 56f)
        ui.text(hn, r.x + 72f, r.top - 40f, a.fBig, Assets.TEXT, r.w / 2f - 120f)
        ui.text("εναντίον", r.x, r.top - 50f, a.fSmall, Assets.MUTED, r.w, Align.center)
        ui.text(an, r.x + r.w / 2f + 60f, r.top - 40f, a.fBig, Assets.TEXT, r.w / 2f - 130f, Align.right)
        pcChip(this, if (home) o.id else Teams.OURS, r.right - 60f, r.top - 96f, 56f)
        ui.text(c.weekLabel(), r.x, r.top - 92f, a.fSmall, kindColor(wk), r.w, Align.center)
        val top = r.top - bh - 28f

        // Αριστερά: αποφάσεις
        val lw = r.w * 0.55f
        var t = top
        if (s.neutral) {
            t = pcSection(this, "Γήπεδο", r.x, t, lw)
            ui.text("Ο αγώνας γίνεται σε ουδέτερο γήπεδο. Κανένα εισιτήριο, κανένα ταξίδι για να διαλέξεις.", r.x, t, a.fBody, Assets.TEXT, lw, Align.left, true); t -= 90f
        } else if (home && c.closedDoors > 0) {
            t = pcSection(this, "Εισιτήριο", r.x, t, lw)
            ui.text("Κεκλεισμένων των θυρών: καθόλου κόσμος, καθόλου έσοδα, καθόλου πλεονέκτημα κερκίδας.", r.x, t, a.fBody, Assets.ORANGE, lw, Align.left, true); t -= 90f
        } else if (home) {
            t = pcSection(this, "Εισιτήριο", r.x, t, lw)
            val prices = if (wk == WeekKind.EURO) listOf(15, 25, 40, 60) else listOf(5, 10, 15, 25)
            val bw = (lw - 36f) / 4f
            for ((i, p) in prices.withIndex()) {
                val x = r.x + i * (bw + 12f)
                if (ui.button("$p €", x, t - 76f, bw, 76f, if (s.ticketPrice == p) Assets.RED else Assets.CARD2, f = a.fMid, tip = "Πλήκτρο ${i + 1}") || ui.key(Input.Keys.NUM_1 + i)) s.ticketPrice = p
            }
            t -= 96f
            val att = c.attendance()
            ui.text("Αναμενόμενοι θεατές: $att από ${c.capacity()} · Έσοδα περίπου ${Career.eur(att * s.ticketPrice * (if (c.exiled()) 3 else 10) / 10)}", r.x, t, a.fBody, Assets.TEXT, lw, Align.left, true)
            t -= 40f
            val warn = when {
                c.exiled() -> "Το γήπεδο δεν περνάει για Ευρώπη: παίζουμε σε άλλη πόλη, με το 30% των εσόδων και χωρίς έδρα."
                s.ticketPrice >= 25 && wk != WeekKind.EURO -> "Οι οπαδοί θα γκρινιάξουν για την ακρίβεια."
                else -> ""
            }
            if (warn.isNotEmpty()) { t -= ui.text(warn, r.x, t, a.fSmall, Assets.ORANGE, lw, Align.left, true) + 14f }
            t -= 16f
        } else {
            t = pcSection(this, "Ταξίδι", r.x, t, lw)
            for ((i, tr) in Travel.values().withIndex()) {
                val desc = when (tr) {
                    Travel.BUS -> "Δωρεάν, αλλά οι παίκτες φτάνουν πιασμένοι"
                    Travel.FLIGHT -> "${Career.eur(tr.cost)} · κανονικά"
                    Travel.CHARTER -> "${Career.eur(tr.cost)} · ξεκούραστοι και με ηθικό"
                }
                val can = c.money >= tr.cost || tr.cost == 0
                if ((ui.button("${tr.label}: $desc", r.x, t - 64f, lw, 64f, if (s.travel == tr) Assets.RED else Assets.CARD2, can, a.fBody, tip = "Πλήκτρο ${i + 1}") || ui.key(Input.Keys.NUM_1 + i)) && can) s.travel = tr
                t -= 76f
            }
            t -= 14f
        }
        t = pcSection(this, "Πριμ νίκης στους παίκτες", r.x, t, lw)
        val bonuses = listOf(0 to "Τίποτα", 15_000 to "15.000 €", 40_000 to "40.000 €")
        val bw = (lw - 24f) / 3f
        for ((i, b) in bonuses.withIndex()) {
            val x = r.x + i * (bw + 12f)
            if (ui.button(b.second, x, t - 70f, bw, 70f, if (s.winBonus == b.first) Assets.RED else Assets.CARD2, c.money >= b.first, tip = "Πληρώνεται μόνο αν κερδίσετε. Πιάνει περισσότερο απέναντι σε μεγάλες ομάδες.")) s.winBonus = b.first
        }
        t -= 90f
        ui.text("Η πρόβλεψη δεξιά αλλάζει αμέσως με κάθε επιλογή σου.", r.x, t, a.fSmall, Assets.MUTED, lw)

        // Δεξιά: πρόβλεψη και σκάουτινγκ
        val rx = r.x + lw + 30f; val rw = r.w - lw - 30f
        var rt = pcSection(this, "Η πρόβλεψη του «Νηφάλιου»", rx, top, rw)
        val (w, d, l) = odds()
        for ((label, v, col) in listOf(Triple("Νίκη", w, Assets.GREEN), Triple("Ισοπαλία", d, Assets.ORANGE), Triple("Ήττα", l, Assets.RED))) {
            ui.text(label, rx, rt, a.fBody, Assets.TEXT, 140f)
            ui.panel(rx + 150f, rt - 28f, rw - 240f, 26f, Assets.BG)
            val fw = (rw - 246f) * v
            if (fw > 6f) ui.panel(rx + 153f, rt - 25f, fw, 20f, col)
            ui.text("${(v * 100).toInt()}%", rx + rw - 80f, rt, a.fBold, col, 80f, Align.right)
            rt -= 46f
        }
        val deal = when { s.sold -> "Ο αγώνας είναι «πουλημένος»: οι παίκτες ξέρουν τι να κάνουν."; s.soldDraw -> "Συμφωνημένη ισοπαλία."; s.fixedWin -> "Στημένο: αν ο αντίπαλος κρατήσει τον λόγο του, η νίκη είναι σίγουρη."; else -> "" }
        if (deal.isNotEmpty()) { ui.text(deal, rx, rt, a.fSmall, Assets.GOLD, rw, Align.left, true); rt -= 40f }
        rt -= 14f
        rt = pcSection(this, "Φάκελος αντιπάλου", rx, rt, rw)
        val us = c.squadStrength()
        ui.text("Δύναμη: ${o.strength}% (εμείς $us%)", rx, rt, a.fBody, Assets.TEXT, rw); rt -= 38f
        ui.text(if (o.foreign) "Ξένη ομάδα. Εδώ τα «κόλπα» δεν πιάνουν εύκολα." else "Πρόεδρος: ${o.president}", rx, rt, a.fSmall, Assets.MUTED, rw); rt -= 34f
        if (!o.foreign && o.id < 16) {
            val tr = c.teams[o.id]
            ui.text("${c.position(o.id)}η θέση · ${tr.pts} βαθμοί · γκολ ${tr.gf}-${tr.ga}", rx, rt, a.fSmall, Assets.MUTED, rw); rt -= 34f
            if (tr.form.isNotEmpty()) { pcForm(this, tr.form, rx, rt - 28f); rt -= 44f }
        }
        val stars = c.oppSquad().filter { it.available }.sortedByDescending { it.rating }.take(3)
        if (stars.isNotEmpty()) {
            ui.text("Προσοχή σε: " + stars.joinToString(", ") { it.name + " " + it.rating + "%" + (c.scorerTable[it.name]?.let { s -> " (${s.second} γκολ)" } ?: "") }, rx, rt, a.fSmall, Assets.ORANGE, rw, Align.left, true)
            rt -= ui.measure(stars.joinToString(", ") { it.name + " 00% (0 γκολ)" }, a.fSmall, rw, true) + 18f
        }
        val outUs = c.squad.filter { !it.available }
        if (outUs.isNotEmpty()) { ui.text("Λείπουν από εμάς: " + outUs.joinToString(", ") { it.name }, rx, rt, a.fSmall, Assets.RED, rw, Align.left, true); rt -= 40f }
        rt -= 6f
        val ref = c.referee()
        rt = pcSection(this, "Διαιτητής: ${ref.name}", rx, rt, rw)
        val honest = when { ref.honesty >= 0.7f -> "αδέκαστος, λένε"; ref.honesty >= 0.4f -> "«συζητήσιμος»"; else -> "γνωστός για το «καλό μάτι»" }
        val fear = when { ref.fear >= 0.6f -> "τρέμει τις φωνές"; ref.fear >= 0.3f -> "κάπως φοβιτσιάρης"; else -> "δεν μασάει" }
        ui.text("${if (ref.foreign) "Ξένος διαιτητής. " else ""}Φήμη: $honest, $fear.", rx, rt, a.fSmall, Assets.TEXT, rw, Align.left, true)
        ui.area(rx, rt - 60f, rw, 80f, "Οι φήμες βγαίνουν από τα καφενεία. Δεν είναι πάντα σωστές, αλλά συνήθως είναι.")
    }
}
