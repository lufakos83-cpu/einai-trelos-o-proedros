package gr.algominds.proedros.pc

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import kotlin.math.min
import gr.algominds.proedros.Assets
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.EuroComp
import gr.algominds.proedros.logic.Player
import gr.algominds.proedros.logic.Pos
import gr.algominds.proedros.logic.Sponsor
import gr.algominds.proedros.logic.Stadium
import gr.algominds.proedros.logic.Facility
import gr.algominds.proedros.logic.Foreign
import gr.algominds.proedros.logic.Stages
import gr.algominds.proedros.logic.Teams

private fun ratingCol(r: Int): Color = when { r >= 70 -> Assets.GREEN; r >= 50 -> Assets.GOLD; r >= 30 -> Assets.ORANGE; else -> Assets.RED }

private fun backTo(game: ProedrosGame) = if (game.career.preseasonPending) PcPreseasonScreen(game) else PcOfficeScreen(game)

// ======================= Ρόστερ =======================

class PcSquadScreen(game: ProedrosGame) : PcShell(game, 2) {
    private var sort = 0          // 0 θέση, 1 όνομα, 2 ηλικία, 3 δύναμη, 4 μισθός, 5 αξία
    private var desc = true
    private var sel: Player? = null

    override fun back() { game.go(backTo(game)) }

    override fun content(r: Rect, delta: Float) {
        val lw = r.w * 0.62f
        val best = c.lineup().toSet()
        var top = pcSection(this, "Ρόστερ (${c.squad.size} παίκτες)", r.x, r.top, lw)
        val mood = when { c.coachMood >= 70 -> "ευδιάθετος"; c.coachMood >= 45 -> "ήρεμος"; c.coachMood >= 25 -> "νευριασμένος"; else -> "έτοιμος να φύγει" }
        ui.text("Προπονητής ${c.coachName} ${c.coach}% (${c.coachTraitName}, $mood) · Δύναμη ${c.squadStrength()}% · Μισθοί ${Career.eur(c.wages())}/μήνα", r.x, top, a.fSmall, if (c.coachMood < 25) Assets.ORANGE else Assets.MUTED, lw)
        if (ui.button("Ακαδημία (${c.x.academy.size})", r.x + lw - 240f, r.top - 42f, 240f, 44f, Assets.GREEN, tip = "Τα παιδιά από το χωριό: προώθηση, πώληση, επένδυση")) ui.show(c.x.academyDialog())
        if (ui.button("Στελέχη (${c.staff.members.size}/4)", r.x + lw - 500f, r.top - 42f, 250f, 44f, Assets.GOLD.cpy().lerp(Assets.CARD, 0.35f), tip = "Αθλητικός διευθυντής, ακαδημία, οικονομικός, νομικός σύμβουλος")) ui.show(c.staff.dialog())
        ui.area(r.x, top - 30f, lw, 34f, "Την ενδεκάδα τη διαλέγει ο προπονητής. Εσύ μπορείς μόνο να «επιβάλεις» έναν παίκτη από το Γραφείο. Ο βολικός λέει εύκολα ναι, ο φιλόδοξος αν βγάζει νόημα, ο εγωιστής σπάνια. Η διάθεσή του επηρεάζει την απόδοση της ομάδας. Πορτοκαλί όνομα: το συμβόλαιο λήγει φέτος.")
        top -= 40f
        val cols = listOf("Θέση" to 90f, "Όνομα" to (lw - 600f), "Ηλικία" to 90f, "Δύναμη" to 190f, "Μισθός" to 110f, "Αξία" to 120f)
        var cx = r.x
        for ((i, col) in cols.withIndex()) {
            val active = sort == i
            val label = col.first + if (active) (if (desc) " ▼" else " ▲") else ""
            if (ui.hovering(cx, top - 34f, col.second, 36f)) ui.panel(cx, top - 34f, col.second - 6f, 36f, Assets.CARD)
            ui.text(label, cx + 10f, top - 6f, a.fSmall, if (active) Assets.GOLD else Assets.MUTED, col.second - 16f)
            if (ui.area(cx, top - 34f, col.second, 36f, "Ταξινόμηση")) { if (sort == i) desc = !desc else { sort = i; desc = i >= 3 } }
            cx += col.second
        }
        top -= 44f
        val list = when (sort) {
            0 -> c.squad.sortedWith(compareBy<Player>({ it.pos.ordinal }, { -it.rating }))
            1 -> c.squad.sortedBy { it.name }
            2 -> c.squad.sortedBy { it.age }
            3 -> c.squad.sortedBy { it.rating }
            4 -> c.squad.sortedBy { it.wage }
            else -> c.squad.sortedBy { it.value }
        }.let { if (desc && sort != 0 && sort != 1) it.reversed() else if (!desc && (sort == 0 || sort == 1)) it.reversed() else it }
        val rowH = 34f
        val visible = ((top - r.y - 10f) / rowH).toInt()
        val off = (scrolled((list.size - visible) * rowH, rowH) / rowH).toInt()
        for ((i, p) in list.drop(off).take(visible).withIndex()) {
            val y = top - rowH - i * rowH
            val inXI = p in best
            val hov = ui.hovering(r.x, y, lw, rowH)
            ui.panel(r.x, y + 2f, lw, rowH - 4f, if (sel === p) Assets.CARD3 else if (hov) Assets.CARD2 else if (inXI) Assets.CARD else Assets.BG)
            if (inXI) ui.fill(r.x, y + 6f, 4f, rowH - 12f, Assets.GREEN)
            val ty = y + rowH / 2f + 10f
            var x = r.x
            ui.text(p.pos.short, x + 14f, ty, a.fSmall, Assets.MUTED, 70f); x += cols[0].second
            val tag = when { p.injured > 0 -> "  (τραυμ. ${p.injured})"; p.banned > 0 -> "  (τιμωρ.)"; p.goals > 0 -> "  (${p.goals} γκ.)"; else -> "" }
            val expiring = p.contract <= 1 && p.name != "Φ. Σαπάκης"
            ui.text(p.name + tag, x + 10f, ty, if (inXI) a.fBold else a.fBody, if (!p.available) Assets.RED else if (expiring) Assets.ORANGE else Assets.TEXT, cols[1].second - 14f); x += cols[1].second
            ui.text("${p.age}", x, ty, a.fSmall, Assets.TEXT, 70f, Align.right); x += cols[2].second
            ui.panel(x + 10f, y + rowH / 2f - 7f, 120f, 14f, Assets.BG)
            ui.panel(x + 11f, y + rowH / 2f - 6f, 118f * p.rating / 100f + 2f, 12f, ratingCol(p.rating))
            ui.text("${p.rating}%", x + 134f, ty, a.fBold, ratingCol(p.rating), 50f, Align.right); x += cols[3].second
            ui.text(Career.eur(p.wage), x, ty, a.fSmall, Assets.TEXT, cols[4].second - 10f, Align.right); x += cols[4].second
            ui.text(Career.eur(p.value), x, ty, a.fSmall, Assets.TEXT, cols[5].second - 10f, Align.right)
            if (ui.area(r.x, y, lw, rowH)) { sel = p; a.play("click", 0.4f) }
        }
        if (list.size > visible) ui.text("Ροδέλα για κύλιση · ${off + 1}-${(off + visible).coerceAtMost(list.size)} από ${list.size}", r.x, r.y + 4f, a.fSmall, Assets.MUTED, lw, Align.right)

        // Δεξιά: ενδεκάδα και καρτέλα παίκτη
        val rx = r.x + lw + 26f; val rw = r.w - lw - 26f
        var rt = pcSection(this, "Η καλύτερη ενδεκάδα", rx, r.top, rw)
        val ph = 330f
        ui.panel(rx + 3f, rt - ph - 5f, rw, ph, Assets.SHADOW)
        ui.image(a.pitchTop, rx, rt - ph, rw, ph)
        val xi = c.lineup()
        val byPos = Pos.values().associateWith { pos -> xi.filter { it.pos == pos } }
        val colsX = mapOf(Pos.GK to 0.08f, Pos.DF to 0.3f, Pos.MF to 0.55f, Pos.FW to 0.8f)
        for ((pos, ps) in byPos) {
            val xx = rx + rw * (colsX[pos] ?: 0.5f)
            for ((k, p) in ps.withIndex()) {
                val yy = rt - ph + ph * (k + 1f) / (ps.size + 1f) + 8f
                ui.dot(xx, yy, 11f, if (pos == Pos.GK) Assets.GOLD else Color.valueOf("1c3f94"))
                ui.dot(xx, yy, 5f, Color.valueOf("a50044"))
                ui.text(p.name.substringAfter(' '), xx - rw * 0.12f, yy - 14f, a.fSmall, Assets.TEXT, rw * 0.24f, Align.center)
            }
        }
        rt -= ph + 24f
        val p = sel
        if (p == null) {
            ui.text("Κλικ σε παίκτη για λεπτομέρειες. Η ενδεκάδα βγαίνει μόνη της από τους 11 καλύτερους.", rx, rt, a.fSmall, Assets.MUTED, rw, Align.left, true)
        } else {
            ui.card(rx, r.y, rw, rt - r.y, Assets.CARD)
            var t = rt - 20f
            ui.text(p.name, rx + 22f, t, a.fMid, Assets.TEXT, rw - 44f); t -= 46f
            ui.text("${p.pos.short} · ${p.age} ετών · ${if (p in best) "βασικός" else "αναπληρωματικός"}", rx + 22f, t, a.fSmall, Assets.MUTED, rw - 44f); t -= 40f
            val st = when { p.injured > 0 -> "Τραυματίας για ${p.injured} εβδομάδες"; p.banned > 0 -> "Τιμωρημένος για ${p.banned} αγώνες"; else -> "Διαθέσιμος" } + " · Γκολ φέτος: ${p.goals}"
            ui.text(st, rx + 22f, t, a.fSmall, if (p.available) Assets.GREEN else Assets.RED, rw - 44f); t -= 36f
            ui.text("Δύναμη ${p.rating}% · Μισθός ${Career.eur(p.wage)}/μήνα · Αξία ${Career.eur(p.value)}", rx + 22f, t, a.fSmall, Assets.TEXT, rw - 44f, Align.left, true); t -= 60f
            ui.text("Συμβόλαιο ως: ${c.x.yearsText(p)}", rx + 22f, t, a.fSmall, if (p.contract <= 1 && p.name != "Φ. Σαπάκης") Assets.ORANGE else Assets.MUTED, rw - 44f); t -= 40f
            val open = c.transferWindow()
            val bw2 = (rw - 56f) / 2f
            if (ui.button("Ανανέωση", rx + 22f, r.y + 20f, bw2, 60f, Assets.BLUE, p.name != "Φ. Σαπάκης", tip = "Ο ατζέντης θα ζητήσει αύξηση και κάτι για την υπογραφή")) { ui.show(c.x.renewDialog(p)) }
            if (ui.button(if (open) "Πούλησέ τον" else "Κλειστή αγορά", rx + 34f + bw2, r.y + 20f, bw2, 60f, Assets.RED, open, tip = "Η μεταγραφική ανοίγει το καλοκαίρι και στις αγωνιστικές 15-16")) { ui.show(c.sellDialog(p)); sel = null }
        }
    }
}

// ======================= Μεταγραφές =======================

class PcMarketScreen(game: ProedrosGame) : PcShell(game, 3) {
    /** 0 αγορά, 1 ανά ομάδα, 2 προπονητές. */
    private var tab = 0
    private var filter = -1
    private var tagFilter = 0
    private var team = 1
    private var teamScroll = 0f
    private var listScroll = 0f

    override fun back() { game.go(backTo(game)) }

    private fun tagCol(t: String) = when (t) { "Πρόταση προπονητή" -> Assets.GREEN; "Σκάουτερ" -> Assets.BLUE; "Όνειρο" -> Assets.GOLD; "Κουμπάρος" -> Assets.ORANGE; else -> Assets.CARD3 }

    override fun content(r: Rect, delta: Float) {
        val open = c.transferWindow()
        var top = pcSection(this, "Μεταγραφική αγορά", r.x, r.top, r.w)
        val tw = 180f
        val tabs = if (Teams.real) listOf("Αγορά", "Ανά ομάδα", "Προπονητές") else listOf("Αγορά", "Προπονητές")
        for ((i, l) in tabs.withIndex()) {
            val id = if (!Teams.real && i == 1) 2 else i
            if (ui.button(l, r.x + i * (tw + 12f), top - 56f, tw, 56f, if (tab == id) Assets.RED else Assets.CARD2)) { tab = id; listScroll = 0f }
        }
        ui.text("Ταμείο: ${Career.eur(c.money)} · Φήμη: ${c.reputation()} · Ρόστερ ${c.squad.size}/25", r.x, r.top, a.fBold, Assets.GOLD, r.w, Align.right)
        ui.area(r.right - 520f, r.top - 40f, 520f, 44f, "Φήμη συλλόγου: δείχνει ποιοι παίκτες δέχονται να έρθουν. Ανεβαίνει με τίτλους, κύπελλα, Ευρώπη, γήπεδο και VIP. Οι σταρ των μεγάλων ευρωπαϊκών ομάδων ζητούν πολύ υψηλή φήμη.")
        ui.text(if (open) "Η μεταγραφική είναι ανοιχτή" else "Κλειστή μέχρι το καλοκαίρι ή τις αγωνιστικές 15-16. Μπορείς να κοιτάς.", r.x, r.top - 32f, a.fSmall, if (open) Assets.GREEN else Assets.ORANGE, r.w, Align.right)
        top -= 72f
        when (tab) {
            0 -> market(r, top, open)
            1 -> browse(r, top, open)
            else -> coachesTab(r, top, open)
        }
    }

    private fun posButtons(x0: Float, y: Float): Float {
        var fx = x0
        for ((i, l) in listOf("Όλοι", "ΤΕΡ", "ΑΜΥ", "ΜΕΣ", "ΕΠΙ").withIndex()) {
            if (ui.button(l, fx, y, 84f, 44f, if (filter == i - 1) Assets.BLUE else Assets.CARD, f = a.fSmall)) { filter = i - 1; listScroll = 0f }
            fx += 90f
        }
        return fx
    }

    private fun market(r: Rect, top0: Float, open: Boolean) {
        var top = top0
        var fx = posButtons(r.x, top - 44f) + 24f
        val tags = listOf("Όλες οι πηγές", "Πρόταση προπονητή", "Σκάουτερ", "Όνειρο", "Κουμπάρος")
        if (Teams.real) for ((i, l) in tags.withIndex()) {
            val w = ui.measure(l, a.fSmall) + 30f
            if (fx + w > r.right) break
            if (ui.button(l, fx, top - 44f, w, 44f, if (tagFilter == i) tagCol(l).let { if (i == 0) Assets.BLUE else it } else Assets.CARD, f = a.fSmall)) { tagFilter = i; listScroll = 0f }
            fx += w + 8f
        }
        top -= 62f
        val list = c.market.filter { (filter < 0 || it.p.pos.ordinal == filter) && (tagFilter == 0 || it.tag == tags[tagFilter]) }
            .sortedWith(compareBy<gr.algominds.proedros.logic.MarketPlayer> { when (it.tag) { "Πρόταση προπονητή" -> 0; "Όνειρο" -> 1; "Σκάουτερ" -> 2; "" -> 3; else -> 4 } }.thenByDescending { it.shown })
        if (list.isEmpty()) { ui.text("Δεν έμεινε κανείς ενδιαφέρων εδώ. Δοκίμασε την καρτέλα «Ανά ομάδα».", r.x, top, a.fBody, Assets.MUTED); return }
        val cw = (r.w - 16f) / 2f; val ch = 96f
        val rows = (list.size + 1) / 2
        val avail = top - r.y
        val maxS = rows * (ch + 10f) - avail
        listScroll = (listScroll + ui.takeScroll() * 60f).coerceIn(0f, maxS.coerceAtLeast(0f))
        for ((i, m) in list.withIndex()) {
            val x = r.x + (i % 2) * (cw + 16f); val y = top - ch - (i / 2) * (ch + 10f) + listScroll
            if (y > top - ch + 1f || y < r.y) continue
            val hov = open && ui.hovering(x, y, cw, ch)
            ui.card(x, y, cw, ch, if (!open) Assets.DISABLED else if (hov) Assets.CARD2 else Assets.CARD)
            ui.fill(x, y + 12f, 5f, ch - 24f, if (m.tag.isNotEmpty()) tagCol(m.tag) else if (m.bigClub) Assets.GOLD else Assets.BLUE)
            ui.text("${m.p.pos.short}  ${m.p.name}", x + 22f, y + ch - 14f, a.fBold, Assets.TEXT, cw - 200f)
            ui.text("${m.from} · ${if (m.p.age > 0) "${m.p.age} ετών" else "ηλικία ;"}", x + 22f, y + ch - 46f, a.fSmall, Assets.MUTED, cw - 200f)
            val price = if (m.dodgy) m.shown * m.shown * 45 else (m.price * (1f + (c.hyped[m.p.name] ?: 0f))).toInt()
            ui.text("${Career.eur(price)} · μισθός ${Career.eur(Player(m.p.name, m.p.pos, m.shown, m.p.age).wage)}", x + 22f, y + 32f, a.fSmall, Assets.TEXT, cw - 200f)
            ui.text("${m.shown}%", x + cw - 120f, y + ch - 14f, a.fBig, ratingCol(m.shown), 100f, Align.right)
            if (m.tag.isNotEmpty()) {
                val tw = ui.measure(m.tag, a.fSmall) + 20f
                ui.panel(x + cw - tw - 16f, y + 12f, tw, 30f, tagCol(m.tag))
                ui.text(m.tag, x + cw - tw - 6f, y + 36f, a.fSmall, if (m.tag == "Όνειρο") Assets.INK else Assets.TEXT)
            }
            val tip = when {
                m.dodgy -> "Τον φέρνει ο «κουμπάρος». Τα βίντεο είναι εντυπωσιακά. Πολύ εντυπωσιακά."
                m.tag == "Πρόταση προπονητή" -> "Ο ${c.coachName} τον θέλει για θέση που μας λείπει. Αν έρθει, ο προπονητής θα χαρεί."
                m.src >= 100 && m.p.rating > c.reputation() + 8 -> "Σταρ από το εξωτερικό: μάλλον δεν θα θέλει να έρθει με τη σημερινή φήμη του συλλόγου."
                m.bigClub -> "Από μεγάλη ομάδα: ακριβότερος, και ίσως δεν τον δίνουν."
                else -> null
            }
            if (ui.area(x, y, cw, ch, tip) && open) ui.show(c.buyDialog(m))
        }
        if (maxS > 0f) ui.text("Ροδέλα για περισσότερους (${list.size})", r.x, r.y - 6f, a.fSmall, Assets.MUTED, r.w, Align.right)
    }

    private fun browse(r: Rect, top0: Float, open: Boolean) {
        val lw = 300f
        val ids = (1 until Teams.N).toList() + Foreign.all.indices.map { 100 + it }
        val rowH = 40f
        val listTop = top0
        val avail = listTop - r.y
        val inList = ui.hoverX in r.x..(r.x + lw)
        val sc = ui.takeScroll()
        if (inList) teamScroll = (teamScroll + sc * 60f).coerceIn(0f, (ids.size * rowH + 60f - avail).coerceAtLeast(0f))
        else listScroll = (listScroll + sc * 60f).coerceAtLeast(0f)
        ui.card(r.x, r.y, lw, avail, Assets.CARD)
        var y = listTop - 10f + teamScroll
        var lastGreek = true
        for (id in ids) {
            if (id >= 100 && lastGreek) {
                lastGreek = false
                if (y < listTop && y > r.y + 20f) ui.text("ΕΥΡΩΠΗ", r.x + 16f, y - 8f, a.fSmall, Assets.MUTED)
                y -= 34f
            }
            val ry = y - rowH
            if (ry < listTop - rowH && ry > r.y) {
                val sel = id == team
                if (sel) ui.panel(r.x + 6f, ry, lw - 12f, rowH - 4f, Assets.CARD3)
                ui.dot(r.x + 22f, ry + rowH / 2f - 2f, 7f, tColor(id))
                val nm = if (id >= 100) Foreign.all[id - 100].name else Teams.defs[id].name
                ui.text(nm, r.x + 38f, ry + rowH - 8f, if (sel) a.fBold else a.fSmall, if (sel) Assets.TEXT else Assets.MUTED, lw - 52f)
                if (ui.area(r.x, ry, lw, rowH - 2f)) { team = id; listScroll = 0f }
            }
            y -= rowH
        }
        // Ρόστερ
        val rx = r.x + lw + 20f; val rw = r.w - lw - 20f
        val squad = (if (team >= 100) Foreign.all[team - 100].squad.filter { it.name !in c.takenForeign } else c.rosters.getOrNull(team) ?: emptyList())
            .filter { filter < 0 || it.pos.ordinal == filter }.sortedWith(compareBy<Player> { it.pos.ordinal }.thenByDescending { it.rating })
        val nm = if (team >= 100) Foreign.all[team - 100].name else Teams.defs[team].name
        ui.text(nm, rx, top0, a.fMid, Assets.TEXT, rw * 0.5f)
        posButtons(rx + rw - 5 * 90f, top0 - 44f)
        val st = if (team >= 100) Foreign.all[team - 100].strength else c.teams.first { it.id == team }.strength
        ui.text("Δύναμη ${st}% · ${squad.size} παίκτες", rx, top0 - 40f, a.fSmall, Assets.MUTED, rw * 0.5f)
        var t = top0 - 70f
        ui.text("ΘΕΣΗ   ΠΑΙΚΤΗΣ", rx + 12f, t, a.fSmall, Assets.MUTED)
        ui.text("ΗΛΙΚΙΑ        ΑΞΙΑ        ΜΙΣΘΟΣ      ΔΥΝ.", rx, t, a.fSmall, Assets.MUTED, rw - 12f, Align.right)
        t -= 30f
        val rh = 42f
        val maxS = squad.size * rh - (t - r.y)
        listScroll = listScroll.coerceIn(0f, maxS.coerceAtLeast(0f))
        for ((i, p) in squad.withIndex()) {
            val yy = t - (i + 1) * rh + listScroll
            if (yy > t - rh + 1f || yy < r.y) continue
            val hov = ui.hovering(rx, yy, rw, rh - 4f)
            ui.panel(rx, yy, rw, rh - 4f, if (hov && open) Assets.CARD3 else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
            ui.text(p.pos.short, rx + 12f, yy + rh - 12f, a.fSmall, Assets.MUTED, 60f)
            ui.text(p.name + (if (p.injured > 0) "  (τραυμ.)" else ""), rx + 80f, yy + rh - 12f, a.fBody, Assets.TEXT, rw * 0.45f)
            val val0 = (p.value * (if (team >= 100 || Teams.defs[team].bigness >= 3) 1.3f else 1f) * (1f + (c.hyped[p.name] ?: 0f))).toInt()
            ui.text(if (p.age > 0) "${p.age}" else "-", rx + rw - 440f, yy + rh - 12f, a.fSmall, Assets.TEXT, 60f, Align.right)
            ui.text(Career.eur(val0), rx + rw - 340f, yy + rh - 12f, a.fSmall, Assets.TEXT, 130f, Align.right)
            ui.text(Career.eur(p.wage), rx + rw - 200f, yy + rh - 12f, a.fSmall, Assets.MUTED, 110f, Align.right)
            ui.text("${p.rating}%", rx + rw - 80f, yy + rh - 10f, a.fBold, ratingCol(p.rating), 68f, Align.right)
            if (ui.area(rx, yy, rw, rh - 4f, if (open) "Κάνε πρόταση για τον ${p.name}" else "Η μεταγραφική είναι κλειστή") && open) ui.show(c.offerFor(p, team))
        }
    }

    private fun coachesTab(r: Rect, top0: Float, open: Boolean) {
        var top = top0
        ui.card(r.x, top - 110f, r.w, 110f, Assets.CARD2)
        ui.text("Τωρινός προπονητής", r.x + 24f, top - 18f, a.fSmall, Assets.MUTED)
        ui.text("${c.coachName} · ${c.coachTraitName}", r.x + 24f, top - 48f, a.fMid, Assets.TEXT, r.w - 300f)
        ui.text("${Career.eur(c.coach * c.coach * 3)}/μήνα · διάθεση ${c.coachMood}/100", r.x + 24f, top - 84f, a.fSmall, Assets.MUTED)
        ui.text("${c.coach}%", r.x + r.w - 220f, top - 24f, a.fBig, ratingCol(c.coach), 196f, Align.right)
        top -= 140f
        val cw = (r.w - 32f) / 3f; val ch = 240f
        val traitDesc = listOf("Φιλόδοξος: θέλει να κερδίζει, δέχεται παρεμβάσεις μόνο όταν βγάζουν νόημα.", "Βολικός: λέει «ναι» σχεδόν σε όλα. Μην περιμένεις θαύματα.", "Εγωιστής: η ενδεκάδα είναι δική του. Αν τον πιέσεις, μπορεί να μιλήσει στα κανάλια.")
        for ((i, o) in c.coachOffers.withIndex()) {
            val x = r.x + i * (cw + 16f); val y = top - ch
            val hov = open && ui.hovering(x, y, cw, ch)
            ui.card(x, y, cw, ch, if (!open) Assets.DISABLED else if (hov) Assets.CARD2 else Assets.CARD)
            ui.text(o.name, x + 22f, y + ch - 20f, a.fBold, Assets.TEXT, cw - 44f)
            ui.text("${o.rating}%", x + 22f, y + ch - 56f, a.fHuge, ratingCol(o.rating), cw - 44f)
            ui.text(traitDesc[o.trait.coerceIn(0, 2)], x + 22f, y + 116f, a.fSmall, Assets.MUTED, cw - 44f, Align.left, true)
            ui.text("${Career.eur(o.wage)}/μήνα · υπογραφή ${Career.eur(o.fee)}", x + 22f, y + 34f, a.fSmall, Assets.TEXT, cw - 44f)
            if (ui.area(x, y, cw, ch, if (o.rating > 70) "Πάνω από 70%: έχει φιλότιμο. Αν πουλήσεις αγώνα, φεύγει." else null) && open) ui.show(c.coachDialog(o))
        }
        if (c.coachOffers.isEmpty()) ui.text("Δεν υπάρχουν διαθέσιμοι προπονητές αυτή τη στιγμή.", r.x, top, a.fBody, Assets.MUTED)
    }
}

// ======================= Οικονομικά =======================

class PcFinanceScreen(game: ProedrosGame) : PcShell(game, 4) {
    override fun content(r: Rect, delta: Float) {
        val lw = r.w * 0.5f
        var top = pcSection(this, "Ταμείο", r.x, r.top, lw)
        val rows = listOf(
            Triple("Ταμείο", Career.eur(c.money), if (c.money < 0) Assets.RED else Assets.GOLD),
            Triple("Μισθοί / μήνα", Career.eur(c.wages()), Assets.TEXT),
            Triple("Εισόδημα προέδρου / μήνα", Career.eur(c.profession.monthly), Assets.TEXT),
            Triple("Χορηγός", if (c.sponsor == Sponsor.NONE) "κανένας" else "${Career.eur(c.sponsor.perSeason)}/σεζόν", Assets.TEXT),
            Triple("Τοκογλύφος", if (c.sharkLeft > 0) "${Career.eur(c.sharkLeft)} (${Career.eur(c.sharkWeekly)}/εβδ.)" else "τίποτα", if (c.sharkLeft > 0) Assets.RED else Assets.MUTED),
            Triple("Τράπεζα", if (c.bankLeft > 0) "${Career.eur(c.bankLeft)} (${Career.eur(c.bankWeekly)}/εβδ.)" else "τίποτα", Assets.MUTED),
        )
        val ch = rows.size * 42f + 24f
        ui.card(r.x, top - ch, lw, ch, Assets.CARD)
        var t = top - 18f
        if (c.sponsor != Sponsor.NONE) ui.area(r.x, top - 18f - 3 * 42f - 30f, lw, 40f, c.sponsor.title + ". " + c.sponsor.desc)
        for ((l, v, col) in rows) { ui.text(l, r.x + 22f, t, a.fBody, Assets.MUTED, lw * 0.45f); ui.text(v, r.x + lw * 0.42f, t, a.fBold, col, lw * 0.58f - 22f, Align.right); t -= 42f }
        top -= ch + 26f
        top = pcSection(this, "Πορεία ταμείου", r.x, top, lw)
        pcLineChart(this, r.x, r.y + 120f, lw, top - r.y - 130f, c.moneyHist, Assets.GOLD)
        ui.text("Δάνεια", r.x, r.y + 104f, a.fBold, Assets.GOLD)
        val bw = (lw - 24f) / 3f
        if (ui.button("Τράπεζα", r.x, r.y, bw, 70f, Assets.CARD2, tip = "Χαμηλός τόκος, αλλά η τράπεζα δεν δίνει σε όποιον να 'ναι.")) ui.show(c.bankDialog())
        if (ui.button("Φίλος", r.x + bw + 12f, r.y, bw, 70f, Assets.CARD2, tip = "Ένας φίλος επιχειρηματίας. Μία φορά. Θα θυμάται τη χάρη.")) ui.show(c.friendDialog())
        if (ui.button("Τοκογλύφος", r.x + (bw + 12f) * 2, r.y, bw, 70f, Assets.RED, tip = "Λεφτά αμέσως. Αν δεν πληρώσεις τη δόση, έρχονται να σε βρουν.")) ui.show(c.sharkDialog())

        // Γήπεδο
        val rx = r.x + lw + 30f; val rw = r.w - lw - 30f
        var rt = pcSection(this, "Γήπεδο", rx, r.top, rw)
        val ih = 260f
        ui.panel(rx + 3f, rt - ih - 5f, rw, ih, Assets.SHADOW)
        ui.cover(a.stadiums[c.stadium], rx, rt - ih, rw, ih)
        ui.fill(rx, rt - ih, rw, 56f, Color(0f, 0f, 0f, 0.55f))
        ui.text(Stadium.names[c.stadium], rx + 18f, rt - ih + 40f, a.fBold, Assets.TEXT, rw - 36f)
        rt -= ih + 20f
        ui.text("${c.capacity()} θέσεις · ${if (c.stadium >= Stadium.UEFA_LEVEL) "περνάει για Ευρώπη" else "ΔΕΝ περνάει για Ευρώπη"} · Επίπεδο ${c.stadium + 1}/5", rx, rt, a.fBody, if (c.stadium >= Stadium.UEFA_LEVEL) Assets.TEXT else Assets.ORANGE, rw); rt -= 40f
        // βαθμίδες
        val sw = (rw - 4 * 8f) / 5f
        for (i in 0..4) {
            val col = if (i <= c.stadium) Assets.GREEN else if (i == c.stadium + 1) Assets.GOLD else Assets.CARD2
            ui.panel(rx + i * (sw + 8f), rt - 16f, sw, 16f, col)
        }
        rt -= 40f
        ui.text("Τα έσοδα από εισιτήρια, τηλεοπτικά βραδινών αγώνων, VIP και μπουτίκ γράφονται σε κάθε εντός έδρας αγώνα. Συντήρηση εγκαταστάσεων: ${Career.eur(c.facUpkeep())} την εβδομάδα.", rx, rt, a.fSmall, Assets.MUTED, rw, Align.left, true)
        if (ui.button("Γήπεδο και εγκαταστάσεις ▶", rx, r.y, rw, 70f, Assets.BLUE)) game.go(PcStadiumScreen(game))
    }
}

// ======================= Γήπεδο =======================

class PcStadiumScreen(game: ProedrosGame) : PcShell(game, 6) {
    override fun content(r: Rect, delta: Float) {
        val lw = r.w * 0.36f
        var rt = pcSection(this, "Γήπεδο", r.x, r.top, lw)
        val ih = 230f
        ui.panel(r.x + 3f, rt - ih - 5f, lw, ih, Assets.SHADOW)
        ui.cover(a.stadiums[c.stadium], r.x, rt - ih, lw, ih)
        ui.fill(r.x, rt - ih, lw, 56f, Color(0f, 0f, 0f, 0.55f))
        ui.text(Stadium.names[c.stadium], r.x + 18f, rt - ih + 40f, if (ui.measure(Stadium.names[c.stadium], a.fBold) > lw - 36f) a.fSmall else a.fBold, Assets.TEXT, lw - 36f)
        rt -= ih + 20f
        ui.text("${c.capacity()} θέσεις · ${if (c.stadium >= Stadium.UEFA_LEVEL) "περνάει για Ευρώπη" else "ΔΕΝ περνάει για Ευρώπη"}", r.x, rt, a.fBody, if (c.stadium >= Stadium.UEFA_LEVEL) Assets.TEXT else Assets.ORANGE, lw); rt -= 38f
        val sw = (lw - 4 * 8f) / 5f
        for (i in 0..4) {
            val col = if (i <= c.stadium) Assets.GREEN else if (i == c.stadium + 1) Assets.GOLD else Assets.CARD2
            ui.panel(r.x + i * (sw + 8f), rt - 16f, sw, 16f, col)
        }
        rt -= 40f
        val canUp = c.stadium < Stadium.names.size - 1
        if (canUp) {
            ui.text("Επόμενο: ${Stadium.names[c.stadium + 1]} · ${Stadium.capacity[c.stadium + 1]} θέσεις", r.x, rt, a.fSmall, Assets.MUTED, lw, Align.left, true); rt -= 54f
            ui.text("${Stadium.upgradeDesc[c.stadium]} Έδρα πιο δυνατή, περισσότερα εισιτήρια${if (c.stadium + 1 == Stadium.UEFA_LEVEL) ", και ΠΕΡΝΑΕΙ για Ευρώπη" else ""}.", r.x, rt, a.fSmall, Assets.TEXT, lw, Align.left, true)
        } else ui.text("Ό,τι καλύτερο υπάρχει στον κάμπο. Και λίγο παραπέρα.", r.x, rt, a.fSmall, Assets.MUTED, lw, Align.left, true)
        if (ui.button(if (canUp) "Μεγάλη αναβάθμιση · ${Career.eur(c.upgradeCost())}" else "Το γήπεδο είναι στο τέρμα", r.x, r.y, lw, 70f, Assets.BLUE, canUp)) ui.show(c.upgradeDialog())

        // Εγκαταστάσεις
        val fx = r.x + lw + 30f; val fw = r.w - lw - 30f
        val ft = pcSection(this, "Εγκαταστάσεις · συντήρηση ${Career.eur(c.facUpkeep())}/εβδ.", fx, r.top, fw)
        val gap = 16f
        val cw = (fw - gap) / 2f
        val chh = (ft - r.y - gap * 2) / 3f
        for (i in 0 until Facility.N) {
            val cx = fx + (i % 2) * (cw + gap)
            val cy = ft - (i / 2 + 1) * chh - (i / 2) * gap
            val lvl = c.fac[i]
            ui.card(cx, cy, cw, chh, if (i == 5) Color(0.25f, 0.12f, 0.16f, 1f) else Assets.CARD)
            ui.text(Facility.names[i], cx + 18f, cy + chh - 16f, if (ui.measure(Facility.names[i], a.fBold) > cw - 150f) a.fBody else a.fBold, Assets.TEXT, cw - 140f)
            for (k in 0 until Facility.MAX) ui.panel(cx + cw - 16f - (Facility.MAX - k) * 34f, cy + chh - 34f, 28f, 12f, if (k < lvl) Assets.GREEN else Assets.CARD3)
            val now = if (lvl == 0) "" else " · " + when (i) {
                0 -> "+${"%.1f".format(lvl * 0.7f)} στην έδρα"
                1 -> "+${Career.eur(lvl * 7_000)}/εντός"
                2 -> "+${Career.eur(lvl * 11_000)}/εντός, φήμη +$lvl"
                3 -> "+${lvl * 45}% πωλήσεις"
                4 -> "-$lvl εβδ. τραυματισμοί"
                else -> "-${"%.1f".format(lvl * 0.8f)} στον αντίπαλο"
            }
            ui.text(Facility.levels[i][lvl] + now, cx + 18f, cy + chh - 50f, a.fSmall, if (lvl > 0) Assets.GOLD else Assets.MUTED, cw - 36f)
            ui.text(Facility.effect[i], cx + 18f, cy + chh - 82f, a.fSmall, Assets.MUTED, cw - 36f, Align.left, true)
            val can = lvl < Facility.MAX
            if (ui.button(if (can) "${Facility.levels[i][lvl + 1]} · ${Career.eur(c.facCost(i))}" else "Στο τέρμα", cx + 14f, cy + 10f, cw - 28f, 44f, if (i == 5) Assets.RED else Assets.CARD2, can && c.money >= c.facCost(i), f = a.fSmall)) ui.show(c.facDialog(i))
        }
    }
}

// ======================= Διοργανώσεις =======================

class PcCompetitionsScreen(game: ProedrosGame) : PcShell(game, 7) {
    private var euroView = false

    private fun euroTableView(r: Rect) {
        val top = pcSection(this, "${c.euroComp.title} · φάση πρωταθλήματος", r.x, r.top, r.w)
        if (ui.button("◀ Πίσω", r.right - 160f, r.top - 50f, 160f, 48f, Assets.CARD2, f = a.fSmall) || ui.key(com.badlogic.gdx.Input.Keys.ESCAPE)) euroView = false
        val rows = c.euroSorted()
        val half = (rows.size + 1) / 2
        val cw = (r.w - 24f) / 2f
        val rowH = min(36f, (top - r.y - 70f) / half)
        for ((i, t) in rows.withIndex()) {
            val col = i / half
            val x = r.x + col * (cw + 24f)
            val y = top - 30f - (i % half + 1) * rowH
            if (i % half == 0) {
                ui.text("#", x + 4f, top - 4f, a.fSmall, Assets.MUTED, 36f, Align.right)
                ui.text("Ομάδα", x + 70f, top - 4f, a.fSmall, Assets.MUTED)
                ui.text("Αγ     Γκολ      Β", x, top - 4f, a.fSmall, Assets.MUTED, cw - 14f, Align.right)
            }
            val ours = t.id == Teams.OURS
            val pos = i + 1
            ui.panel(x, y + 2f, cw, rowH - 4f, if (ours) Assets.RED else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
            ui.fill(x, y + 5f, 5f, rowH - 10f, when { pos <= 8 -> Assets.GREEN; pos <= 24 -> Assets.GOLD; else -> Assets.MUTED })
            val ty = y + rowH / 2f + 10f
            ui.text("$pos", x + 4f, ty, a.fSmall, Assets.TEXT, 36f, Align.right)
            ui.dot(x + 56f, y + rowH / 2f, 6f, tColor(t.id))
            val nm = if (t.id == Teams.OURS) "Πουθεναϊκός FC" else if (t.id >= 100) Foreign.all[t.id - 100].name else Teams.defs[t.id].name
            ui.text(nm, x + 70f, ty, if (ours) a.fBold else a.fSmall, Assets.TEXT, cw - 260f)
            ui.text("${t.played}", x + cw - 190f, ty, a.fSmall, Assets.TEXT, 40f, Align.right)
            ui.text("${t.gf}-${t.ga}", x + cw - 140f, ty, a.fSmall, Assets.TEXT, 70f, Align.right)
            ui.text("${t.pts}", x + cw - 60f, ty, a.fBold, if (ours) Assets.TEXT else Assets.GOLD, 46f, Align.right)
        }
        ui.text("1-8: κατευθείαν στους 16 · 9-24: play-off · 25-36: αποκλεισμός", r.x, r.y + 22f, a.fSmall, Assets.MUTED, r.w, Align.center)
    }

    override fun content(r: Rect, delta: Float) {
        if (euroView && c.euroTable.isNotEmpty()) { euroTableView(r); return }
        val cw = (r.w - 30f) / 2f
        // Κύπελλο
        var t = pcSection(this, "Κύπελλο", r.x, r.top, cw)
        val stages = Stages.cup
        for ((i, s) in stages.withIndex()) {
            val done = c.cupWonThisSeason || i < c.cupNext
            val now = c.cupAlive && i == c.cupNext
            val col = when { done -> Assets.GREEN; now -> Assets.GOLD; !c.cupAlive -> Assets.DISABLED; else -> Assets.CARD2 }
            ui.card(r.x, t - 62f, cw, 62f, if (now) Assets.CARD3 else Assets.CARD)
            ui.dot(r.x + 30f, t - 31f, 12f, col)
            ui.text(s, r.x + 58f, t - 18f, a.fBold, Assets.TEXT, cw - 200f)
            ui.text(when { done -> "πέρασε ✓"; now -> "επόμενος"; !c.cupAlive && i == c.cupNext -> "αποκλεισμός"; else -> "" }, r.x + cw - 200f, t - 20f, a.fSmall, col, 180f, Align.right)
            t -= 74f
        }
        ui.text(when {
            c.cupWonThisSeason -> "Κυπελλούχοι! Το τρόπαιο είναι στο γραφείο, δίπλα στο κομπολόι."
            c.cupAlive -> "Φάση των 16 μετά την 8η, προημιτελικοί μετά τη 14η, ημιτελικοί μετά την 20ή, τελικός μετά την 33η αγωνιστική."
            else -> "Αποκλειστήκαμε. Του χρόνου πάλι."
        } + " Κύπελλα καριέρας: ${c.cups}.", r.x, t, a.fSmall, Assets.MUTED, cw, Align.left, true)
        t -= 100f

        // Βαθμολογία χώρας
        t = pcSection(this, "Βαθμολογία χώρας", r.x, t, cw)
        val spots = when { c.coefficient >= 30f -> 5; c.coefficient >= 24f -> 4; else -> 3 }
        ui.panel(r.x, t - 30f, cw, 26f, Assets.BG)
        val frac = (c.coefficient / 45f).coerceIn(0f, 1f)
        ui.panel(r.x + 3f, t - 27f, (cw - 6f) * frac, 20f, if (spots == 5) Assets.GREEN else if (spots == 4) Assets.ORANGE else Assets.RED)
        for (th in listOf(24f, 30f)) ui.fill(r.x + cw * th / 45f, t - 36f, 2f, 38f, Assets.TEXT)
        t -= 50f
        ui.text("${"%.1f".format(c.coefficient)} βαθμοί · θέσεις στην Ευρώπη: $spots. Κάτω από 30 χάνουμε θέση, κάτω από 24 άλλη μία.", r.x, t, a.fSmall, Assets.TEXT, cw, Align.left, true)
        ui.area(r.x, t - 40f, cw, 100f, "Κάθε νίκη ελληνικής ομάδας στην Ευρώπη ανεβάζει τη χώρα. Κάθε αποκλεισμός τη ρίχνει.")

        // Ευρώπη
        val rx = r.x + cw + 30f
        var rt = pcSection(this, if (c.euroComp == EuroComp.NONE) "Ευρώπη" else c.euroComp.title, rx, r.top, cw)
        if (c.euroComp == EuroComp.NONE) {
            ui.text("Φέτος δεν παίζουμε στην Ευρώπη. Οι πέντε πρώτοι του πρωταθλήματος και ο κυπελλούχος παίρνουν θέσεις.", rx, rt, a.fBody, Assets.TEXT, cw, Align.left, true); rt -= 110f
        } else {
            val path = listOf(0 to "Προκριματικά", 2 to "Φάση πρωταθλήματος (8 αγώνες)", 10 to "Play-off", 11 to "Φάση των 16", 12 to "Προημιτελικός", 13 to "Ημιτελικός", 14 to "Τελικός")
            for ((st, label) in path) {
                if (st == 0 && !c.euroQual) continue
                val endSt = when (st) { 0 -> 1; 2 -> 9; else -> st }
                val done = c.euroNext > endSt || (!c.euroAlive && c.euroNext > endSt)
                val now = c.euroAlive && c.euroNext in st..endSt
                val col = when { done -> Assets.GREEN; now -> Assets.GOLD; !c.euroAlive -> Assets.DISABLED; else -> Assets.CARD2 }
                ui.card(rx, rt - 50f, cw, 50f, if (now) Assets.CARD3 else Assets.CARD)
                ui.dot(rx + 28f, rt - 25f, 10f, col)
                ui.text(label, rx + 52f, rt - 13f, a.fBody, Assets.TEXT, cw - 220f)
                val info = if (now && st == 2) "${c.euroNext - 1}η αγ. · ${c.euroPts} β." else if (done) "✓" else ""
                ui.text(info, rx + cw - 220f, rt - 15f, a.fSmall, col, 200f, Align.right)
                rt -= 58f
            }
            ui.text(if (c.euroAlive) "Επόμενος: ${Stages.euro(c.euroNext)}." else "Η πορεία μας τελείωσε.${if (c.euroRank > 0) " Θέση στη φάση πρωταθλήματος: ${c.euroRank}η." else ""}", rx, rt, a.fSmall, Assets.TEXT, cw, Align.left, true); rt -= 40f
            if (c.euroTable.isNotEmpty()) {
                val rk = c.euroSorted().indexOfFirst { it.id == Teams.OURS } + 1
                if (ui.button("Βαθμολογία φάσης · ${rk}η θέση ▶", rx, rt - 54f, cw, 54f, Assets.BLUE)) euroView = true
                rt -= 70f
            }
            ui.text("Έπαθλα: συμμετοχή ${Career.eur(c.euroComp.join)}, νίκη ${Career.eur(c.euroComp.win)}, πρόκριση ${Career.eur(c.euroComp.advance)}, τρόπαιο ${Career.eur(c.euroComp.trophy)}.", rx, rt, a.fSmall, Assets.MUTED, cw, Align.left, true); rt -= 60f
        }
        if (c.stadium < Stadium.UEFA_LEVEL) ui.text("Προσοχή: το γήπεδο δεν περνάει για Ευρώπη. Οι ευρωπαϊκοί «εντός» γίνονται σε άλλη πόλη.", rx, r.y + 50f, a.fSmall, Assets.ORANGE, cw, Align.left, true)
    }
}

// ======================= Βαθμολογία =======================

class PcTableScreen(game: ProedrosGame) : PcShell(game, 8) {
    override fun content(r: Rect, delta: Float) {
        val tw = if (c.scorerTable.isEmpty()) r.w else r.w * 0.68f
        val t = pcSection(this, "Βαθμολογία · " + (if (c.inPlayoffs()) "δεύτερη φάση" else "${c.week().leagueRound.coerceAtLeast(0)}/${c.regRounds}"), r.x, r.top, tw)
        pcTable(this, c.table(), r.x, t, tw, t - r.y - 30f)
        if (c.scorerTable.isNotEmpty()) {
            val sx = r.x + tw + 24f; val sw = r.w - tw - 24f
            var st = pcSection(this, "Σκόρερ", sx, r.top, sw)
            for ((i, e) in c.scorerTable.entries.sortedByDescending { it.value.second }.take(15).withIndex()) {
                val ours = e.value.first == Teams.OURS
                if (ours) ui.panel(sx, st - 36f, sw, 40f, Assets.RED) else if (i % 2 == 0) ui.panel(sx, st - 36f, sw, 40f, Assets.CARD)
                ui.text("${i + 1}", sx + 8f, st - 8f, a.fSmall, Assets.MUTED, 30f, Align.right)
                pcChip(this, e.value.first, sx + 46f, st - 30f, 26f)
                ui.text(e.key, sx + 70f, st - 8f, if (ours) a.fBold else a.fSmall, Assets.TEXT, sw - 130f)
                ui.text("${e.value.second}", sx + sw - 50f, st - 6f, a.fBold, Assets.GOLD, 40f, Align.right)
                st -= 42f
            }
        }
    }
}

// ======================= Ομοσπονδία =======================

class PcFederationScreen(game: ProedrosGame) : PcShell(game, 9) {
    override fun content(r: Rect, delta: Float) {
        var top = pcSection(this, "Ομοσπονδία", r.x, r.top, r.w)
        val status = when {
            c.fedPresident -> "ΕΙΣΑΙ ΚΑΙ ΠΡΟΕΔΡΟΣ ΤΗΣ ΟΜΟΣΠΟΝΔΙΑΣ. Οι Έλληνες διαιτητές ξέρουν ποιος τους ορίζει και κανένας αντίπαλος δεν τολμά να τους «δει». Η δικαιοσύνη όμως σε παρακολουθεί πιο στενά."
            c.candidate -> "Είσαι υποψήφιος. Οι εκλογές γίνονται στο τέλος της σεζόν. Χρειάζεσαι ${Teams.majority} από τους ${Teams.N - 1} ψήφους."
            c.season < 2 -> "Από τη 2η σεζόν μπορείς να κατέβεις υποψήφιος για την προεδρία της ομοσπονδίας."
            else -> "Μπορείς να κατέβεις υποψήφιος. Οι εκλογές γίνονται στο τέλος της σεζόν."
        } + if (c.alliance) " Η ΜΕΓΑΛΗ ΣΥΜΜΑΧΙΑ είναι ενεργή: όλοι οι πρόεδροι είναι εναντίον σου." else ""
        ui.text(status, r.x, top, a.fBody, if (c.alliance) Assets.ORANGE else Assets.TEXT, r.w - 340f, Align.left, true)
        val v = c.votes()
        ui.text("Ψήφοι", r.right - 300f, top + 46f, a.fSmall, Assets.MUTED, 300f, Align.right)
        ui.text("$v/${Teams.N - 1}", r.right - 300f, top + 16f, a.fHuge, if (v >= Teams.majority) Assets.GREEN else Assets.GOLD, 300f, Align.right)
        top -= 90f
        val cw = (r.w - 32f) / 3f; val ch = 92f
        for ((i, id) in (1 until Teams.N).sortedByDescending { c.relations[it] }.withIndex()) {
            val x = r.x + (i % 3) * (cw + 16f); val y = top - ch - (i / 3) * (ch + 10f)
            val rel = c.relations[id]
            ui.card(x, y, cw, ch, Assets.CARD)
            pcChip(this, id, x + 16f, y + 18f, ch - 36f)
            ui.text(Teams.defs[id].president, x + 62f, y + ch - 14f, a.fBold, Assets.TEXT, cw - 170f)
            ui.text(Teams.defs[id].short, x + 62f, y + ch - 46f, a.fSmall, Assets.MUTED, cw - 170f)
            val col = when { rel >= 10 -> Assets.GREEN; rel >= -10 -> Assets.ORANGE; else -> Assets.RED }
            ui.text(when { rel >= 10 -> "Ναι"; rel >= -10 -> "Ίσως"; else -> "Όχι" }, x + cw - 110f, y + ch - 14f, a.fBold, col, 94f, Align.right)
            // μπάρα -100..100
            val bx = x + 62f; val bw = cw - 82f
            ui.panel(bx, y + 12f, bw, 12f, Assets.BG)
            val mid = bx + bw / 2f
            val len = bw / 2f * (kotlin.math.abs(rel) / 100f)
            if (rel >= 0) ui.fill(mid, y + 14f, len, 8f, col) else ui.fill(mid - len, y + 14f, len, 8f, col)
            ui.fill(mid, y + 10f, 2f, 16f, Assets.MUTED)
            val mem = c.x.memoryLine(id)
            if (mem.isNotEmpty()) ui.text(if (c.x.grudge[id] > 0) "⚔" else "♥", x + cw - 40f, y + ch - 50f, a.fBold, if (c.x.grudge[id] > 0) Assets.RED else Assets.GREEN, 24f, Align.right)
            ui.area(x, y, cw, ch, "Σχέση: $rel.\n" + c.x.memoryText(id))
        }
        if (c.canDeclare()) {
            if (ui.button("Κατέβα υποψήφιος", r.right - 420f, r.y, 420f, 70f, Assets.GOLD.cpy().lerp(Assets.RED, 0.3f))) ui.show(c.declareDialog())
        } else if (c.candidate) {
            if (ui.button("Εκστρατεία (κοστίζει κίνηση)", r.right - 420f, r.y, 420f, 70f, Assets.RED, c.movesLeft > 0)) ui.show(c.campaignDialog())
        }
    }
}

// ======================= Ιστορικό =======================

class PcHistoryScreen(game: ProedrosGame) : PcShell(game, 10) {
    override fun content(r: Rect, delta: Float) {
        val lw = r.w * 0.55f
        var top = pcSection(this, "Σεζόν προς σεζόν", r.x, r.top, lw)
        val hist = c.history
        if (hist.isEmpty()) {
            ui.text("Η πρώτη σεζόν δεν έχει τελειώσει ακόμα. Εδώ θα γράφεται η ιστορία σου, καλή ή κακή.", r.x, top, a.fBody, Assets.MUTED, lw, Align.left, true)
            top -= 80f
        } else {
            val cols = listOf("Σεζόν" to 90f, "Θέση" to 90f, "Κύπελλο" to 170f, "Ευρώπη" to (lw - 530f), "Ταμείο" to 180f)
            var cx = r.x
            for ((l, w) in cols) { ui.text(l, cx + 10f, top, a.fSmall, Assets.MUTED, w - 20f); cx += w }
            top -= 34f
            for (s in hist.takeLast(10)) {
                ui.panel(r.x, top - 40f, lw, 38f, if (s.position == 1) Assets.CARD3 else Assets.CARD)
                cx = r.x
                val vals = listOf("${s.season}", "${s.position}η", if (s.cup) "Κυπελλούχος" else "", s.euro.ifEmpty { "" }, Career.eur(s.money))
                for ((k, v) in vals.withIndex()) { ui.text(v, cx + 10f, top - 10f, if (k == 3) a.fSmall else if (k == 1 && s.position == 1) a.fBold else a.fBody, if (k == 1 && s.position <= 5) Assets.GOLD else Assets.TEXT, cols[k].second - 20f); cx += cols[k].second }
                top -= 44f
            }
            top -= 20f
            if (hist.size >= 2) {
                ui.text("Θέση ανά σεζόν", r.x, top, a.fSmall, Assets.MUTED); top -= 30f
                pcLineChartInv(this, r.x, (top - 220f).coerceAtLeast(r.y), lw, 220f.coerceAtMost(top - r.y), hist.map { it.position })
            }
        }
        // Τρόπαια
        val rx = r.x + lw + 30f; val rw = r.w - lw - 30f
        var rt = pcSection(this, "Η τροπαιοθήκη", rx, r.top, rw)
        val sh = 210f
        ui.card(rx, rt - sh, rw, sh, Color(0.16f, 0.11f, 0.08f, 1f))
        for (k in 0..1) ui.fill(rx + 16f, rt - sh + 20f + k * 92f, rw - 32f, 8f, Color(0.4f, 0.27f, 0.15f, 1f))
        val trophies = List(c.titles) { 0 } + List(c.cups) { 1 } + (if (c.bestEuro.startsWith("ΚΑΤΑΚΤΗΣΗ")) listOf(2) else emptyList())
        if (trophies.isEmpty()) ui.text("Άδεια. Ο ξυλουργός ρωτάει αν τελικά θα τη χρειαστούμε.", rx + 24f, rt - 60f, a.fSmall, Assets.MUTED, rw - 48f, Align.center, true)
        for ((i, tr) in trophies.take(16).withIndex()) {
            val shelf = i / 8; val pos = i % 8
            val x = rx + 34f + pos * ((rw - 68f) / 8f); val y = rt - sh + 28f + (1 - shelf) * 92f
            val col = when (tr) { 0 -> Assets.GOLD; 1 -> Color(0.78f, 0.8f, 0.85f, 1f); else -> Color(0.95f, 0.75f, 0.35f, 1f) }
            ui.panel(x + 8f, y, 30f, 10f, Color(0.3f, 0.2f, 0.1f, 1f))
            ui.panel(x + 18f, y + 8f, 10f, 16f, col)
            ui.panel(x + 4f, y + 22f, 38f, 34f, col)
            ui.dot(x + 4f, y + 44f, 7f, col); ui.dot(x + 42f, y + 44f, 7f, col)
        }
        rt -= sh + 24f
        rt = pcSection(this, "Ρεκόρ καριέρας", rx, rt, rw)
        for (l in listOf(
            "Πρωταθλήματα: ${c.titles} · Κύπελλα: ${c.cups}",
            "Συμμετοχές στην Ευρώπη: ${c.europe} · Καλύτερη: ${c.bestEuro.ifEmpty { "καμία" }}",
            "Στημένα: ${c.totalFixes} · Φάκελοι: ${c.totalBribes} · Πουλημένα: ${c.totalSold}",
            "Διώξεις: ${c.prosecutions} · Αναδιαρθρώσεις: ${c.relegations}",
            "Βαθμολογία καριέρας: ${c.careerScore()}",
        )) { rt -= ui.text(l, rx, rt, a.fBody, Assets.TEXT, rw, Align.left, true) + 12f }
        if (c.moneyHist.size >= 2 && rt > r.y + 140f) {
            ui.text("Ταμείο (τελευταίες εβδομάδες)", rx, rt, a.fSmall, Assets.MUTED); rt -= 30f
            val hh = (rt - r.y).coerceAtMost(200f)
            pcLineChart(this, rx, rt - hh, rw, hh, c.moneyHist, Assets.GOLD)
        }
    }
}
