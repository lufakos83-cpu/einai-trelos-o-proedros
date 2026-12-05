package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Achievements
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.EuroComp
import gr.algominds.proedros.logic.Facility
import gr.algominds.proedros.logic.Foreign
import gr.algominds.proedros.logic.MarketPlayer
import gr.algominds.proedros.logic.Player
import gr.algominds.proedros.logic.Sponsor
import gr.algominds.proedros.logic.Stadium
import gr.algominds.proedros.logic.Stages
import gr.algominds.proedros.logic.TeamRec
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.pc.pcChip
import gr.algominds.proedros.pc.pcLineChart
import gr.algominds.proedros.pc.pcLineChartInv
import gr.algominds.proedros.pc.tColor

/** Βαθμολογία για στενή οθόνη. Επιστρέφει το νέο top. */
fun mTable(s: BaseScreen, table: List<TeamRec>, x: Float, top0: Float, w: Float): Float {
    val ui = s.ui; val a = s.a
    var top = top0
    ui.text("#", x, top, a.fSmall, Assets.MUTED, 36f, Align.right)
    ui.text("Ομάδα", x + 76f, top, a.fSmall, Assets.MUTED)
    ui.text("Αγ", x + w - 230f, top, a.fSmall, Assets.MUTED, 50f, Align.right)
    ui.text("Δ", x + w - 150f, top, a.fSmall, Assets.MUTED, 60f, Align.right)
    ui.text("Β", x + w - 66f, top, a.fSmall, Assets.MUTED, 56f, Align.right)
    top -= 36f
    val rowH = 50f
    for ((i, t) in table.withIndex()) {
        val pos = i + 1
        val ours = t.id == Teams.OURS
        val ry = top - rowH
        ui.panel(x, ry + 2f, w, rowH - 4f, if (ours) Assets.RED else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
        if (t.group > 0) {
            ui.fill(x, ry + 6f, 5f, rowH - 12f, when (t.group) { 1 -> Assets.GOLD; 2 -> Assets.BLUE; else -> Assets.MUTED })
            if (i > 0 && table[i - 1].group != t.group) ui.fill(x, top - 1f, w, 3f, Assets.GOLD)
        } else if (pos <= 5) ui.fill(x, ry + 6f, 5f, rowH - 12f, Assets.BLUE)
        if (pos >= Teams.N - 1) ui.fill(x, ry + 6f, 5f, rowH - 12f, Assets.ORANGE)
        val ty = ry + rowH / 2f + 11f
        val f = if (ours) a.fBold else a.fBody
        ui.text("$pos", x, ty, a.fSmall, Assets.TEXT, 36f, Align.right)
        pcChip(s, t.id, x + 48f, ry + 10f, rowH - 20f)
        ui.text(Teams.defs[t.id].short, x + 76f, ty, f, Assets.TEXT, w - 320f)
        // φόρμα ως τελείες
        var fx = x + w - 300f
        for (ch in t.form.takeLast(3)) { ui.dot(fx, ry + rowH / 2f, 6f, when (ch) { 'Ν' -> Assets.GREEN; 'Ι' -> Assets.ORANGE; else -> Assets.RED }); fx += 16f }
        ui.text("${t.played}", x + w - 230f, ty, a.fSmall, Assets.TEXT, 50f, Align.right)
        ui.text((if (t.gd > 0) "+" else "") + t.gd, x + w - 150f, ty, a.fSmall, Assets.TEXT, 60f, Align.right)
        ui.text("${t.pts}", x + w - 66f, ty, a.fBold, if (ours) Assets.TEXT else Assets.GOLD, 56f, Align.right)
        top -= rowH
    }
    top -= 10f
    val legend = if (table.any { it.group > 0 }) "Χρυσό: πλέι οφ τίτλου · Μπλε: πλέι οφ Ευρώπης · Γκρι: πλέι άουτ · Πορτοκαλί: υποβιβασμός"
    else "Μπλε: θέσεις Ευρώπης (1-5) · Πορτοκαλί: υποβιβασμός (${Teams.N - 1}-${Teams.N})"
    top -= ui.text(legend, x, top, a.fSmall, Assets.MUTED, w, Align.left, true) + 10f
    return top
}

// ======================= Ρόστερ =======================

class MSquadScreen(game: ProedrosGame, private val back: (() -> BaseScreen)? = null) : MShell(game, 1) {
    private var sort = 0
    override fun back() { game.go(back?.invoke() ?: MOfficeScreen(game)) }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        // προπονητής
        val mood = when { c.coachMood >= 70 -> "ευδιάθετος"; c.coachMood >= 45 -> "ήρεμος"; c.coachMood >= 25 -> "νευριασμένος"; else -> "έτοιμος να φύγει" }
        val ch = 190f
        ui.panel(x, top - ch, w, ch, Assets.CARD2)
        ui.text("Προπονητής", x + 20f, top - 14f, a.fSmall, Assets.MUTED)
        ui.text(c.coachName, x + 20f, top - 46f, a.fMid, Assets.TEXT, w - 180f)
        ui.text("${c.coach}%", x + w - 160f, top - 20f, a.fBig, ratingCol(c.coach), 140f, Align.right)
        ui.text("${c.coachTraitName.replaceFirstChar { it.uppercase() }} · $mood (${c.coachMood}/100)", x + 20f, top - 94f, a.fSmall, if (c.coachMood < 25) Assets.ORANGE else Assets.GOLD, w - 40f)
        ui.text("Την ενδεκάδα τη διαλέγει αυτός. Εσύ μπορείς μόνο να «επιβάλεις» έναν παίκτη από το Γραφείο.", x + 20f, top - 128f, a.fSmall, Assets.MUTED, w - 40f, Align.left, true)
        top -= ch + 18f
        top = para("Δύναμη ${c.squadStrength()}% · ${c.squad.size} παίκτες · Μισθοί ${Career.eur(c.wages())}/μήνα", x, top, w, Assets.TEXT) - 4f
        if (ui.button("Ακαδημία (${c.x.academy.size})", x, top - 80f, w / 2f - 6f, 80f, Assets.GREEN)) ui.show(c.x.academyDialog())
        if (ui.button("Στελέχη (${c.staff.members.size}/4)", x + w / 2f + 6f, top - 80f, w / 2f - 6f, 80f, Assets.GOLD.cpy().lerp(Assets.CARD, 0.35f))) ui.show(c.staff.dialog())
        top -= 96f
        top = tabsRow(listOf("Θέση", "Δύναμη", "Ηλικία", "Μισθός"), sort, x, top, w, 64f) { sort = it }
        val best = c.lineup().toSet()
        val list = when (sort) {
            0 -> c.squad.sortedWith(compareBy<Player>({ it.pos.ordinal }, { -it.rating }))
            1 -> c.squad.sortedByDescending { it.rating }
            2 -> c.squad.sortedBy { it.age }
            else -> c.squad.sortedByDescending { it.wage }
        }
        val rowH = 74f
        for (p in list) {
            val inXI = p in best
            ui.panel(x, top - rowH + 4f, w, rowH - 6f, if (inXI) Assets.CARD else Assets.BG)
            if (inXI) ui.fill(x, top - rowH + 12f, 5f, rowH - 22f, Assets.GREEN)
            ui.text(p.pos.short, x + 16f, top - 14f, a.fSmall, Assets.MUTED, 60f)
            val tag = when { p.injured > 0 -> " (τραυμ. ${p.injured})"; p.banned > 0 -> " (τιμωρ.)"; p.goals > 0 -> " (${p.goals} γκ.)"; else -> "" }
            ui.text(p.name + tag, x + 80f, top - 12f, if (inXI) a.fBold else a.fBody, if (!p.available) Assets.RED else Assets.TEXT, w - 200f)
            ui.text("${p.age} ετών · ${Career.eur(p.wage)}/μήνα" + if (p.contract <= 1 && p.name != "Φ. Σαπάκης") " · λήγει" else "", x + 80f, top - 44f, a.fSmall, if (p.contract <= 1 && p.name != "Φ. Σαπάκης") Assets.ORANGE else Assets.MUTED, w - 200f)
            ui.text("${p.rating}%", x + w - 120f, top - 14f, a.fMid, ratingCol(p.rating), 104f, Align.right)
            if (ui.area(x, top - rowH, w, rowH)) { a.play("click", 0.4f); ui.show(playerDialog(p, inXI)) }
            top -= rowH
        }
        return top - 10f
    }

    private fun playerDialog(p: Player, inXI: Boolean): Dialog {
        val st = when { p.injured > 0 -> "Τραυματίας για ${p.injured} εβδομάδες"; p.banned > 0 -> "Τιμωρημένος για ${p.banned} αγώνες"; else -> "Διαθέσιμος" }
        val open = c.transferWindow()
        return Dialog(p.name, "${p.pos.short} · ${p.age} ετών · ${if (inXI) "βασικός" else "αναπληρωματικός"}\n$st · Γκολ φέτος: ${p.goals}\n\nΔύναμη ${p.rating}%\nΜισθός ${Career.eur(p.wage)}/μήνα\nΑξία ${Career.eur(p.value)}\nΣυμβόλαιο ως: ${c.x.yearsText(p)}" +
            if (!open) "\n\nΗ μεταγραφική είναι κλειστή. Ανοίγει το καλοκαίρι και στις αγωνιστικές 15-16." else "",
            listOf(Choice("Ανανέωση συμβολαίου", p.name != "Φ. Σαπάκης") { c.x.renewDialog(p) }, Choice("Πούλησέ τον", open) { c.sellDialog(p) }, Choice("Πίσω") { null }))
    }
}

// ======================= Μεταγραφές =======================

class MMarketScreen(game: ProedrosGame, private val back: (() -> BaseScreen)? = null) : MShell(game, 2) {
    private var tab = 0
    private var filter = -1
    private var tagFilter = 0
    private var team = -1
    override fun back() { if (tab == 1 && team >= 0) { team = -1; resetScroll() } else game.go(back?.invoke() ?: MOfficeScreen(game)) }

    private fun tagCol(t: String) = when (t) { "Πρόταση προπονητή" -> Assets.GREEN; "Σκάουτερ" -> Assets.BLUE; "Όνειρο" -> Assets.GOLD; "Κουμπάρος" -> Assets.ORANGE; else -> Assets.CARD3 }

    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val open = c.transferWindow()
        ui.text("Φήμη ${c.reputation()} · Ρόστερ ${c.squad.size}/25", x, top, a.fBold, Assets.GOLD, w)
        top -= 38f
        top = para(if (open) "Η μεταγραφική είναι ανοιχτή." else "Κλειστή μέχρι το καλοκαίρι ή τις αγωνιστικές 15-16. Μπορείς να κοιτάς.", x, top, w, if (open) Assets.GREEN else Assets.ORANGE)
        top = tabsRow(listOf("Αγορά", "Ανά ομάδα", "Προπονητές"), tab, x, top, w) { tab = it; team = -1; resetScroll() }
        return when (tab) {
            0 -> market(x, top, w, open)
            1 -> if (team < 0) teams(x, top, w) else roster(x, top, w, open)
            else -> coaches(x, top, w, open)
        }
    }

    private fun posRow(x: Float, top: Float, w: Float): Float {
        val labels = listOf("Όλοι", "ΤΕΡ", "ΑΜΥ", "ΜΕΣ", "ΕΠΙ")
        val bw = (w - 4 * 8f) / 5f
        for ((i, l) in labels.withIndex()) if (ui.button(l, x + i * (bw + 8f), top - 60f, bw, 60f, if (filter == i - 1) Assets.BLUE else Assets.CARD, f = a.fSmall)) filter = i - 1
        return top - 72f
    }

    private fun market(x: Float, top0: Float, w: Float, open: Boolean): Float {
        var top = posRow(x, top0, w)
        val tags = listOf("Όλες οι πηγές", "Πρόταση προπονητή", "Σκάουτερ", "Όνειρο", "Κουμπάρος")
        var fx = x
        for ((i, l) in tags.withIndex()) {
            val bw = ui.measure(l, a.fSmall) + 30f
            if (fx + bw > x + w) { fx = x; top -= 66f }
            if (ui.button(l, fx, top - 58f, bw, 58f, if (tagFilter == i) (if (i == 0) Assets.BLUE else tagCol(l)) else Assets.CARD, f = a.fSmall)) tagFilter = i
            fx += bw + 8f
        }
        top -= 74f
        val list = c.market.filter { (filter < 0 || it.p.pos.ordinal == filter) && (tagFilter == 0 || it.tag == tags[tagFilter]) }
            .sortedWith(compareBy<MarketPlayer> { when (it.tag) { "Πρόταση προπονητή" -> 0; "Όνειρο" -> 1; "Σκάουτερ" -> 2; "" -> 3; else -> 4 } }.thenByDescending { it.shown })
        if (list.isEmpty()) return para("Δεν έμεινε κανείς ενδιαφέρων εδώ. Δοκίμασε την καρτέλα «Ανά ομάδα».", x, top, w, Assets.MUTED, a.fBody)
        val ch = 172f
        for (m in list) {
            ui.panel(x, top - ch + 6f, w, ch - 10f, if (!open) Assets.DISABLED else Assets.CARD)
            ui.fill(x, top - ch + 18f, 5f, ch - 34f, if (m.tag.isNotEmpty()) tagCol(m.tag) else if (m.bigClub) Assets.GOLD else Assets.BLUE)
            ui.text("${m.p.pos.short}  ${m.p.name}", x + 20f, top - 14f, a.fBold, Assets.TEXT, w - 160f)
            ui.text("${m.from} · ${m.p.age} ετών", x + 20f, top - 48f, a.fSmall, Assets.MUTED, w - 160f)
            val price = if (m.dodgy) m.shown * m.shown * 45 else (m.price * (1f + (c.hyped[m.p.name] ?: 0f))).toInt()
            ui.text("${Career.eur(price)} · μισθός ${Career.eur(Player(m.p.name, m.p.pos, m.shown, m.p.age).wage)}", x + 20f, top - 80f, a.fSmall, Assets.TEXT, w - 40f)
            ui.text("${m.shown}%", x + w - 130f, top - 14f, a.fBig, ratingCol(m.shown), 112f, Align.right)
            if (m.tag.isNotEmpty()) {
                val tw = ui.measure(m.tag, a.fSmall) + 20f
                ui.panel(x + 20f, top - ch + 18f, tw, 32f, tagCol(m.tag))
                ui.text(m.tag, x + 30f, top - ch + 44f, a.fSmall, if (m.tag == "Όνειρο") Assets.INK else Assets.TEXT)
            }
            if (ui.area(x, top - ch, w, ch) && open) ui.show(c.buyDialog(m))
            top -= ch
        }
        return top
    }

    private fun teams(x: Float, top0: Float, w: Float): Float {
        var top = para("Διάλεξε ομάδα για να δεις όλο το ρόστερ της και να κάνεις πρόταση σε όποιον θέλεις.", x, top0, w, Assets.MUTED)
        val ids = (1 until Teams.N).toList() + Foreign.all.indices.map { 100 + it }
        var greek = true
        top = section("Ελλάδα", x, top, w)
        for (id in ids) {
            if (id >= 100 && greek) { greek = false; top -= 10f; top = section("Ευρώπη", x, top, w) }
            val nm = if (id >= 100) Foreign.all[id - 100].name else Teams.defs[id].name
            val st = if (id >= 100) Foreign.all[id - 100].strength else c.teams.first { it.id == id }.strength
            ui.panel(x, top - 68f, w, 62f, Assets.CARD)
            ui.dot(x + 28f, top - 37f, 10f, tColor(id))
            ui.text(nm, x + 52f, top - 18f, a.fBody, Assets.TEXT, w - 200f)
            ui.text("$st%", x + w - 120f, top - 18f, a.fBold, ratingCol(st), 100f, Align.right)
            if (ui.area(x, top - 68f, w, 62f)) { team = id; resetScroll(); a.play("click", 0.4f) }
            top -= 70f
        }
        return top
    }

    private fun roster(x: Float, top0: Float, w: Float, open: Boolean): Float {
        var top = top0
        val nm = if (team >= 100) Foreign.all[team - 100].name else Teams.defs[team].name
        if (ui.button("◀ Όλες οι ομάδες", x, top - 64f, 320f, 64f, Assets.CARD2, f = a.fSmall)) { team = -1; resetScroll(); return top }
        top -= 82f
        ui.dot(x + 14f, top - 22f, 12f, tColor(team))
        ui.text(nm, x + 40f, top, a.fMid, Assets.TEXT, w - 40f)
        top -= 56f
        top = posRow(x, top, w)
        val squad = (if (team >= 100) Foreign.all[team - 100].squad.filter { it.name !in c.takenForeign } else c.rosters.getOrNull(team) ?: emptyList())
            .filter { filter < 0 || it.pos.ordinal == filter }.sortedWith(compareBy<Player> { it.pos.ordinal }.thenByDescending { it.rating })
        val rowH = 84f
        for ((i, p) in squad.withIndex()) {
            ui.panel(x, top - rowH + 4f, w, rowH - 6f, if (i % 2 == 0) Assets.CARD else Assets.CARD2)
            ui.text(p.pos.short, x + 16f, top - 14f, a.fSmall, Assets.MUTED, 60f)
            ui.text(p.name + (if (p.injured > 0) " (τραυμ.)" else ""), x + 80f, top - 12f, a.fBody, Assets.TEXT, w - 210f)
            val v = (p.value * (if (team >= 100 || Teams.defs[team].bigness >= 3) 1.3f else 1f) * (1f + (c.hyped[p.name] ?: 0f))).toInt()
            ui.text("${p.age} ετών · ${Career.eur(v)} · ${Career.eur(p.wage)}/μ.", x + 80f, top - 48f, a.fSmall, Assets.MUTED, w - 210f)
            ui.text("${p.rating}%", x + w - 120f, top - 16f, a.fMid, ratingCol(p.rating), 104f, Align.right)
            if (ui.area(x, top - rowH, w, rowH)) { if (open) ui.show(c.offerFor(p, team)) else ui.show(okDialog("Κλειστή μεταγραφική", "Η μεταγραφική ανοίγει το καλοκαίρι και στις αγωνιστικές 15-16.")) }
            top -= rowH
        }
        return top
    }

    private fun coaches(x: Float, top0: Float, w: Float, open: Boolean): Float {
        var top = top0
        ui.panel(x, top - 150f, w, 150f, Assets.CARD2)
        ui.text("Τωρινός προπονητής", x + 20f, top - 14f, a.fSmall, Assets.MUTED)
        ui.text("${c.coachName} · ${c.coachTraitName}", x + 20f, top - 46f, a.fBold, Assets.TEXT, w - 180f)
        ui.text("${Career.eur(c.coach * c.coach * 3)}/μήνα · διάθεση ${c.coachMood}/100", x + 20f, top - 90f, a.fSmall, Assets.MUTED, w - 40f)
        ui.text("${c.coach}%", x + w - 160f, top - 20f, a.fBig, ratingCol(c.coach), 140f, Align.right)
        top -= 170f
        val traitDesc = listOf("Φιλόδοξος: θέλει να κερδίζει, δέχεται παρεμβάσεις μόνο όταν βγάζουν νόημα.", "Βολικός: λέει «ναι» σχεδόν σε όλα. Μην περιμένεις θαύματα.", "Εγωιστής: η ενδεκάδα είναι δική του. Αν τον πιέσεις, μπορεί να μιλήσει στα κανάλια.")
        if (c.coachOffers.isEmpty()) return para("Δεν υπάρχουν διαθέσιμοι προπονητές αυτή τη στιγμή.", x, top, w, Assets.MUTED, a.fBody)
        for (o in c.coachOffers) {
            val dh = ui.measure(traitDesc[o.trait.coerceIn(0, 2)], a.fSmall, w - 40f, true)
            val h = 130f + dh
            ui.panel(x, top - h, w, h, if (!open) Assets.DISABLED else Assets.CARD)
            ui.text(o.name, x + 20f, top - 16f, a.fBold, Assets.TEXT, w - 180f)
            ui.text("${o.rating}%", x + w - 160f, top - 14f, a.fBig, ratingCol(o.rating), 140f, Align.right)
            ui.text(traitDesc[o.trait.coerceIn(0, 2)], x + 20f, top - 56f, a.fSmall, Assets.MUTED, w - 40f, Align.left, true)
            ui.text("${Career.eur(o.wage)}/μήνα · υπογραφή ${Career.eur(o.fee)}", x + 20f, top - h + 40f, a.fSmall, Assets.TEXT, w - 40f)
            if (ui.area(x, top - h, w, h) && open) ui.show(c.coachDialog(o))
            top -= h + 12f
        }
        return top
    }
}

// ======================= Βαθμολογία =======================

class MTableScreen(game: ProedrosGame) : MShell(game, 3) {
    private var tab = 0
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = tabsRow(listOf("Πρωτάθλημα", "Σκόρερ"), tab, x, top0, w) { tab = it; resetScroll() }
        if (tab == 0) {
            top = section("Βαθμολογία · " + (if (c.inPlayoffs()) "δεύτερη φάση" else "${c.week().leagueRound.coerceAtLeast(0)}/${c.regRounds}"), x, top, w)
            return mTable(this, c.table(), x, top, w)
        }
        top = section("Σκόρερ", x, top, w)
        if (c.scorerTable.isEmpty()) return para("Δεν έχει μπει γκολ ακόμα.", x, top, w, Assets.MUTED, a.fBody)
        for ((i, e) in c.scorerTable.entries.sortedByDescending { it.value.second }.take(25).withIndex()) {
            val ours = e.value.first == Teams.OURS
            ui.panel(x, top - 52f, w, 50f, if (ours) Assets.RED else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
            ui.text("${i + 1}", x, top - 12f, a.fSmall, Assets.MUTED, 36f, Align.right)
            pcChip(this, e.value.first, x + 48f, top - 44f, 30f)
            ui.text(e.key, x + 76f, top - 12f, if (ours) a.fBold else a.fBody, Assets.TEXT, w - 220f)
            ui.text(Teams.defs[e.value.first].short, x + w - 300f, top - 14f, a.fSmall, Assets.MUTED, 210f, Align.right)
            ui.text("${e.value.second}", x + w - 70f, top - 12f, a.fBold, Assets.GOLD, 56f, Align.right)
            top -= 54f
        }
        return top
    }
}

// ======================= Άλλα =======================

class MMoreScreen(game: ProedrosGame) : MShell(game, 4) {
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val items = listOf(
            Triple("Γήπεδο και εγκαταστάσεις", Stadium.names[c.stadium], { game.go(MStadiumScreen(game)) }),
            Triple("Οικονομικά", "Ταμείο ${Career.eur(c.money)} · δάνεια", { game.go(MFinanceScreen(game)) }),
            Triple("Κύπελλο και Ευρώπη", if (c.euroComp == EuroComp.NONE) "Κύπελλο, βαθμολογία χώρας" else c.euroComp.title, { game.go(MCompetitionsScreen(game)) }),
            Triple("Ομοσπονδία", if (c.candidate) "Υποψήφιος · ψήφοι ${c.votes()}/${Teams.N - 1}" else "Πρόεδροι και εκλογές", { game.go(MFederationScreen(game)) }),
            Triple("Ιστορικό και τρόπαια", "${c.titles} πρωταθλήματα · ${c.cups} κύπελλα", { game.go(MHistoryScreen(game)) }),
            Triple("Επιτεύγματα", "${game.unlocked().size}/${Achievements.all.size}", { game.go(MAchievementsScreen(game) { MMoreScreen(game) }) }),
            Triple("Ρυθμίσεις", "Ήχος, ένταση, σημειώσεις", { game.go(MSettingsScreen(game) { MMoreScreen(game) }) }),
            Triple("Αρχικό μενού", "Η καριέρα αποθηκεύεται αυτόματα", { game.save(); game.go(MMenuScreen(game)) }),
        )
        for ((title, sub, run) in items) {
            ui.panel(x, top - 112f, w, 104f, Assets.CARD)
            ui.text(title, x + 24f, top - 18f, a.fBold, Assets.TEXT, w - 90f)
            ui.text(sub, x + 24f, top - 58f, a.fSmall, Assets.MUTED, w - 90f)
            ui.text("▶", x + w - 60f, top - 34f, a.fMid, Assets.MUTED, 40f)
            if (ui.area(x, top - 112f, w, 104f)) { a.play("click", 0.4f); run() }
            top -= 116f
        }
        return top
    }
}

// ======================= Οικονομικά =======================

class MFinanceScreen(game: ProedrosGame) : MShell(game, 4) {
    override fun back() { game.go(MMoreScreen(game)) }
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = section("Ταμείο", x, top0, w)
        val rows = listOf(
            Triple("Ταμείο", Career.eur(c.money), if (c.money < 0) Assets.RED else Assets.GOLD),
            Triple("Μισθοί / μήνα", Career.eur(c.wages()), Assets.TEXT),
            Triple("Εισόδημα προέδρου / μήνα", Career.eur(c.profession.monthly), Assets.TEXT),
            Triple("Χορηγός", if (c.sponsor == Sponsor.NONE) "κανένας" else "${Career.eur(c.sponsor.perSeason)}/σεζόν", Assets.TEXT),
            Triple("Συντήρηση εγκαταστάσεων", "${Career.eur(c.facUpkeep())}/εβδ.", Assets.TEXT),
            Triple("Τοκογλύφος", if (c.sharkLeft > 0) "${Career.eur(c.sharkLeft)} (${Career.eur(c.sharkWeekly)}/εβδ.)" else "τίποτα", if (c.sharkLeft > 0) Assets.RED else Assets.MUTED),
            Triple("Τράπεζα", if (c.bankLeft > 0) "${Career.eur(c.bankLeft)} (${Career.eur(c.bankWeekly)}/εβδ.)" else "τίποτα", Assets.MUTED),
        )
        val ch = rows.size * 50f + 20f
        ui.panel(x, top - ch, w, ch, Assets.CARD)
        var t = top - 16f
        for ((l, v, col) in rows) { ui.text(l, x + 20f, t, a.fSmall, Assets.MUTED, w * 0.5f); ui.text(v, x + w * 0.45f, t, a.fBold, col, w * 0.55f - 20f, Align.right); t -= 50f }
        top -= ch + 24f
        if (c.sponsor != Sponsor.NONE) top = para("${c.sponsor.title}: ${c.sponsor.desc}", x, top, w, Assets.MUTED) - 6f
        top = section("Πορεία ταμείου", x, top, w)
        pcLineChart(this, x, top - 300f, w, 300f, c.moneyHist, Assets.GOLD)
        top -= 324f
        top = section("Δάνεια", x, top, w)
        val opts = listOf(
            Triple("Τράπεζα", "Χαμηλός τόκος, αλλά η τράπεζα δεν δίνει σε όποιον να 'ναι.", Assets.CARD2) to { ui.show(c.bankDialog()) },
            Triple("Φίλος", "Ένας φίλος επιχειρηματίας. Μία φορά. Θα θυμάται τη χάρη.", Assets.CARD2) to { ui.show(c.friendDialog()) },
            Triple("Τοκογλύφος", "Λεφτά αμέσως. Αν δεν πληρώσεις τη δόση, έρχονται να σε βρουν.", Assets.RED) to { ui.show(c.sharkDialog()) },
        )
        for ((info, run) in opts) {
            val dh = ui.measure(info.second, a.fSmall, w - 40f, true)
            val h = 64f + dh
            ui.panel(x, top - h, w, h, info.third)
            ui.text(info.first, x + 20f, top - 14f, a.fBold, Assets.TEXT, w - 40f)
            ui.text(info.second, x + 20f, top - 50f, a.fSmall, Assets.TEXT, w - 40f, Align.left, true)
            if (ui.area(x, top - h, w, h)) { a.play("click", 0.4f); run() }
            top -= h + 12f
        }
        top -= 8f
        if (ui.button("Γήπεδο και εγκαταστάσεις ▶", x, top - 88f, w, 88f, Assets.BLUE)) game.go(MStadiumScreen(game))
        return top - 100f
    }
}

// ======================= Γήπεδο =======================

class MStadiumScreen(game: ProedrosGame) : MShell(game, 4) {
    override fun back() { game.go(MMoreScreen(game)) }
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = top0
        val ih = 280f
        ui.cover(a.stadiums[c.stadium], x, top - ih, w, ih)
        ui.fill(x, top - ih, w, 58f, Color(0f, 0f, 0f, 0.6f))
        ui.text(Stadium.names[c.stadium], x + 16f, top - ih + 42f, if (ui.measure(Stadium.names[c.stadium], a.fBold) > w - 32f) a.fSmall else a.fBold, Assets.TEXT, w - 32f)
        top -= ih + 20f
        ui.text("${c.capacity()} θέσεις · ${if (c.stadium >= Stadium.UEFA_LEVEL) "περνάει για Ευρώπη" else "ΔΕΝ περνάει για Ευρώπη"}", x, top, a.fBody, if (c.stadium >= Stadium.UEFA_LEVEL) Assets.TEXT else Assets.ORANGE, w)
        top -= 44f
        val sw = (w - 4 * 8f) / 5f
        for (i in 0..4) ui.panel(x + i * (sw + 8f), top - 16f, sw, 16f, if (i <= c.stadium) Assets.GREEN else if (i == c.stadium + 1) Assets.GOLD else Assets.CARD2)
        top -= 40f
        val canUp = c.stadium < Stadium.names.size - 1
        if (canUp) {
            top = para("Επόμενο: ${Stadium.names[c.stadium + 1]} · ${Stadium.capacity[c.stadium + 1]} θέσεις", x, top, w, Assets.MUTED)
            top = para("${Stadium.upgradeDesc[c.stadium]} Έδρα πιο δυνατή, περισσότερα εισιτήρια${if (c.stadium + 1 == Stadium.UEFA_LEVEL) ", και ΠΕΡΝΑΕΙ για Ευρώπη" else ""}.", x, top, w)
        } else top = para("Ό,τι καλύτερο υπάρχει στον κάμπο. Και λίγο παραπέρα.", x, top, w, Assets.MUTED)
        if (ui.button(if (canUp) "Μεγάλη αναβάθμιση · ${Career.eur(c.upgradeCost())}" else "Το γήπεδο είναι στο τέρμα", x, top - 90f, w, 90f, Assets.BLUE, canUp)) ui.show(c.upgradeDialog())
        top -= 116f

        top = section("Εγκαταστάσεις · ${Career.eur(c.facUpkeep())}/εβδ.", x, top, w)
        for (i in 0 until Facility.N) {
            val lvl = c.fac[i]
            val eh = ui.measure(Facility.effect[i], a.fSmall, w - 40f, true)
            val h = 190f + eh
            ui.panel(x, top - h, w, h, if (i == 5) Color(0.25f, 0.12f, 0.16f, 1f) else Assets.CARD)
            ui.text(Facility.names[i], x + 20f, top - 16f, a.fBold, Assets.TEXT, w - 160f)
            for (k in 0 until Facility.MAX) ui.panel(x + w - 20f - (Facility.MAX - k) * 40f, top - 40f, 32f, 14f, if (k < lvl) Assets.GREEN else Assets.CARD3)
            val now = if (lvl == 0) "" else " · " + when (i) {
                0 -> "+${"%.1f".format(lvl * 0.7f)} στην έδρα"
                1 -> "+${Career.eur(lvl * 7_000)}/εντός"
                2 -> "+${Career.eur(lvl * 11_000)}/εντός, φήμη +$lvl"
                3 -> "+${lvl * 45}% πωλήσεις"
                4 -> "-$lvl εβδ. τραυματισμοί"
                else -> "-${"%.1f".format(lvl * 0.8f)} στον αντίπαλο"
            }
            ui.text(Facility.levels[i][lvl] + now, x + 20f, top - 54f, a.fSmall, if (lvl > 0) Assets.GOLD else Assets.MUTED, w - 40f)
            ui.text(Facility.effect[i], x + 20f, top - 90f, a.fSmall, Assets.MUTED, w - 40f, Align.left, true)
            val can = lvl < Facility.MAX
            if (ui.button(if (can) "${Facility.levels[i][lvl + 1]} · ${Career.eur(c.facCost(i))}" else "Στο τέρμα", x + 16f, top - h + 14f, w - 32f, 70f, if (i == 5) Assets.RED else Assets.CARD2, can && c.money >= c.facCost(i), a.fBody)) ui.show(c.facDialog(i))
            top -= h + 14f
        }
        return top
    }
}

// ======================= Διοργανώσεις =======================

class MCompetitionsScreen(game: ProedrosGame) : MShell(game, 4) {
    private var euroView = false
    override fun back() { if (euroView) { euroView = false; resetScroll() } else game.go(MMoreScreen(game)) }

    override fun content(x: Float, top0: Float, w: Float): Float {
        if (euroView && c.euroTable.isNotEmpty()) return euroTable(x, top0, w)
        var top = section("Κύπελλο", x, top0, w)
        for ((i, s) in Stages.cup.withIndex()) {
            val done = c.cupWonThisSeason || i < c.cupNext
            val now = c.cupAlive && i == c.cupNext
            val col = when { done -> Assets.GREEN; now -> Assets.GOLD; !c.cupAlive -> Assets.DISABLED; else -> Assets.CARD2 }
            ui.panel(x, top - 62f, w, 58f, if (now) Assets.CARD3 else Assets.CARD)
            ui.dot(x + 28f, top - 33f, 11f, col)
            ui.text(s, x + 54f, top - 16f, a.fBold, Assets.TEXT, w - 260f)
            ui.text(when { done -> "πέρασε ✓"; now -> "επόμενος"; !c.cupAlive && i == c.cupNext -> "αποκλεισμός"; else -> "" }, x + w - 220f, top - 18f, a.fSmall, col, 200f, Align.right)
            top -= 66f
        }
        top = para(when {
            c.cupWonThisSeason -> "Κυπελλούχοι! Το τρόπαιο είναι στο γραφείο, δίπλα στο κομπολόι."
            c.cupAlive -> "Φάση των 16 μετά την 8η, προημιτελικοί μετά τη 14η, ημιτελικοί μετά την 20ή αγωνιστική, και ο τελικός στη δεύτερη φάση."
            else -> "Αποκλειστήκαμε. Του χρόνου πάλι."
        } + " Κύπελλα καριέρας: ${c.cups}.", x, top - 6f, w, Assets.MUTED) - 10f

        top = section(if (c.euroComp == EuroComp.NONE) "Ευρώπη" else c.euroComp.title, x, top, w)
        if (c.euroComp == EuroComp.NONE) {
            top = para("Φέτος δεν παίζουμε στην Ευρώπη. Οι πέντε πρώτοι του πρωταθλήματος και ο κυπελλούχος παίρνουν θέσεις.", x, top, w, f = a.fBody)
        } else {
            val path = listOf(0 to "Προκριματικά", 2 to "Φάση πρωταθλήματος", 10 to "Play-off", 11 to "Φάση των 16", 12 to "Προημιτελικός", 13 to "Ημιτελικός", 14 to "Τελικός")
            for ((st, label) in path) {
                if (st == 0 && !c.euroQual) continue
                val endSt = when (st) { 0 -> 1; 2 -> 9; else -> st }
                val done = c.euroNext > endSt
                val now = c.euroAlive && c.euroNext in st..endSt
                val col = when { done -> Assets.GREEN; now -> Assets.GOLD; !c.euroAlive -> Assets.DISABLED; else -> Assets.CARD2 }
                ui.panel(x, top - 58f, w, 54f, if (now) Assets.CARD3 else Assets.CARD)
                ui.dot(x + 28f, top - 31f, 10f, col)
                ui.text(label, x + 54f, top - 14f, a.fBody, Assets.TEXT, w - 260f)
                ui.text(if (now && st == 2) "${c.euroNext - 1}η αγ. · ${c.euroPts} β." else if (done) "✓" else "", x + w - 220f, top - 16f, a.fSmall, col, 200f, Align.right)
                top -= 62f
            }
            top = para(if (c.euroAlive) "Επόμενος: ${Stages.euro(c.euroNext)}." else "Η πορεία μας τελείωσε.${if (c.euroRank > 0) " Θέση στη φάση πρωταθλήματος: ${c.euroRank}η." else ""}", x, top - 4f, w)
            if (c.euroTable.isNotEmpty()) {
                val rk = c.euroSorted().indexOfFirst { it.id == Teams.OURS } + 1
                if (ui.button("Βαθμολογία φάσης · ${rk}η θέση ▶", x, top - 84f, w, 84f, Assets.BLUE)) { euroView = true; resetScroll() }
                top -= 100f
            }
            top = para("Έπαθλα: συμμετοχή ${Career.eur(c.euroComp.join)}, νίκη ${Career.eur(c.euroComp.win)}, πρόκριση ${Career.eur(c.euroComp.advance)}, τρόπαιο ${Career.eur(c.euroComp.trophy)}.", x, top, w, Assets.MUTED)
        }
        if (c.stadium < Stadium.UEFA_LEVEL) top = para("Προσοχή: το γήπεδο δεν περνάει για Ευρώπη. Οι ευρωπαϊκοί «εντός» γίνονται σε άλλη πόλη.", x, top, w, Assets.ORANGE)
        top -= 10f
        top = section("Βαθμολογία χώρας", x, top, w)
        val spots = when { c.coefficient >= 30f -> 5; c.coefficient >= 24f -> 4; else -> 3 }
        ui.panel(x, top - 30f, w, 26f, Assets.BG)
        ui.panel(x + 3f, top - 27f, (w - 6f) * (c.coefficient / 45f).coerceIn(0f, 1f), 20f, if (spots == 5) Assets.GREEN else if (spots == 4) Assets.ORANGE else Assets.RED)
        for (th in listOf(24f, 30f)) ui.fill(x + w * th / 45f, top - 36f, 2f, 38f, Assets.TEXT)
        top -= 54f
        return para("${"%.1f".format(c.coefficient)} βαθμοί · θέσεις στην Ευρώπη: $spots. Κάτω από 30 χάνουμε θέση, κάτω από 24 άλλη μία. Κάθε ελληνική νίκη στην Ευρώπη ανεβάζει τη χώρα.", x, top, w)
    }

    private fun euroTable(x: Float, top0: Float, w: Float): Float {
        var top = top0
        if (ui.button("◀ Πίσω", x, top - 64f, 220f, 64f, Assets.CARD2, f = a.fSmall)) { euroView = false; resetScroll(); return top }
        top -= 84f
        top = section("${c.euroComp.short} · φάση πρωταθλήματος", x, top, w)
        ui.text("#", x, top, a.fSmall, Assets.MUTED, 36f, Align.right)
        ui.text("Αγ   Γκολ     Β", x, top, a.fSmall, Assets.MUTED, w - 10f, Align.right)
        top -= 34f
        for ((i, t) in c.euroSorted().withIndex()) {
            val ours = t.id == Teams.OURS
            val pos = i + 1
            ui.panel(x, top - 48f, w, 46f, if (ours) Assets.RED else if (i % 2 == 0) Assets.CARD else Assets.CARD2)
            ui.fill(x, top - 44f, 5f, 38f, when { pos <= 8 -> Assets.GREEN; pos <= 24 -> Assets.GOLD; else -> Assets.MUTED })
            ui.text("$pos", x, top - 12f, a.fSmall, Assets.TEXT, 36f, Align.right)
            ui.dot(x + 56f, top - 25f, 7f, tColor(t.id))
            val nm = if (ours) "Πουθεναϊκός FC" else if (t.id >= 100) Foreign.all[t.id - 100].name else Teams.defs[t.id].name
            ui.text(nm, x + 72f, top - 12f, if (ours) a.fBold else a.fSmall, Assets.TEXT, w - 290f)
            ui.text("${t.played}", x + w - 210f, top - 12f, a.fSmall, Assets.TEXT, 40f, Align.right)
            ui.text("${t.gf}-${t.ga}", x + w - 160f, top - 12f, a.fSmall, Assets.TEXT, 80f, Align.right)
            ui.text("${t.pts}", x + w - 56f, top - 10f, a.fBold, if (ours) Assets.TEXT else Assets.GOLD, 46f, Align.right)
            top -= 50f
        }
        return para("1-8: κατευθείαν στους 16 · 9-24: play-off · 25-36: αποκλεισμός", x, top - 10f, w, Assets.MUTED)
    }
}

// ======================= Ομοσπονδία =======================

class MFederationScreen(game: ProedrosGame) : MShell(game, 4) {
    override fun back() { game.go(MMoreScreen(game)) }
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = section("Ομοσπονδία", x, top0, w)
        val v = c.votes()
        ui.text("$v/${Teams.N - 1}", x, top, a.fHuge, if (v >= Teams.majority) Assets.GREEN else Assets.GOLD, w)
        ui.text("ψήφοι · χρειάζεσαι ${Teams.majority}", x + 260f, top - 30f, a.fSmall, Assets.MUTED, w - 260f)
        top -= 96f
        val status = when {
            c.fedPresident -> "ΕΙΣΑΙ ΚΑΙ ΠΡΟΕΔΡΟΣ ΤΗΣ ΟΜΟΣΠΟΝΔΙΑΣ. Οι Έλληνες διαιτητές ξέρουν ποιος τους ορίζει και κανένας αντίπαλος δεν τολμά να τους «δει». Η δικαιοσύνη όμως σε παρακολουθεί πιο στενά."
            c.candidate -> "Είσαι υποψήφιος. Οι εκλογές γίνονται στο τέλος της σεζόν."
            c.season < 2 -> "Από τη 2η σεζόν μπορείς να κατέβεις υποψήφιος για την προεδρία της ομοσπονδίας."
            else -> "Μπορείς να κατέβεις υποψήφιος. Οι εκλογές γίνονται στο τέλος της σεζόν."
        } + if (c.alliance) " Η ΜΕΓΑΛΗ ΣΥΜΜΑΧΙΑ είναι ενεργή: όλοι οι πρόεδροι είναι εναντίον σου." else ""
        top = para(status, x, top, w, if (c.alliance) Assets.ORANGE else Assets.TEXT, a.fBody)
        if (c.canDeclare()) {
            if (ui.button("Κατέβα υποψήφιος", x, top - 88f, w, 88f, Assets.GOLD.cpy().lerp(Assets.RED, 0.3f))) ui.show(c.declareDialog())
            top -= 104f
        } else if (c.candidate) {
            if (ui.button("Εκστρατεία (κοστίζει κίνηση)", x, top - 88f, w, 88f, Assets.RED, c.movesLeft > 0)) ui.show(c.campaignDialog())
            top -= 104f
        }
        top = para("Οι σχέσεις ανεβαίνουν με «χάρες» και εκστρατεία, πέφτουν όταν τους στήνεις αγώνες ή τους «κλέβεις» παίκτες.", x, top, w, Assets.MUTED) - 6f
        for (id in (1 until Teams.N).sortedByDescending { c.relations[it] }) {
            val rel = c.relations[id]
            ui.panel(x, top - 96f, w, 90f, Assets.CARD)
            pcChip(this, id, x + 16f, top - 80f, 58f)
            ui.text(Teams.defs[id].president, x + 60f, top - 14f, a.fBold, Assets.TEXT, w - 200f)
            ui.text(Teams.defs[id].short, x + 60f, top - 46f, a.fSmall, Assets.MUTED, w - 200f)
            val col = when { rel >= 10 -> Assets.GREEN; rel >= -10 -> Assets.ORANGE; else -> Assets.RED }
            ui.text(when { rel >= 10 -> "Ναι"; rel >= -10 -> "Ίσως"; else -> "Όχι" }, x + w - 120f, top - 14f, a.fBold, col, 100f, Align.right)
            val bx = x + 60f; val bw = w - 80f
            ui.panel(bx, top - 84f, bw, 12f, Assets.BG)
            val mid = bx + bw / 2f
            val len = bw / 2f * (kotlin.math.abs(rel) / 100f)
            if (rel >= 0) ui.fill(mid, top - 82f, len, 8f, col) else ui.fill(mid - len, top - 82f, len, 8f, col)
            ui.fill(mid, top - 86f, 2f, 16f, Assets.MUTED)
            val mem = c.x.memoryLine(id)
            if (mem.isNotEmpty() || c.x.memo[id].isNotEmpty()) {
                val t = listOf(mem, c.x.memo[id].lastOrNull() ?: "").filter { it.isNotEmpty() }.joinToString("\n")
                val th = ui.measure(t, a.fSmall, w - 40f, true)
                ui.panel(x, top - 100f - th - 16f, w, th + 18f, Assets.BG)
                ui.text(t, x + 20f, top - 108f, a.fSmall, if (c.x.grudge[id] > 0) Assets.ORANGE else Assets.GREEN, w - 40f, Align.left, true)
                top -= th + 24f
            }
            top -= 98f
        }
        return top
    }
}

// ======================= Ιστορικό =======================

class MHistoryScreen(game: ProedrosGame) : MShell(game, 4) {
    override fun back() { game.go(MMoreScreen(game)) }
    override fun content(x: Float, top0: Float, w: Float): Float {
        var top = section("Η τροπαιοθήκη", x, top0, w)
        val sh = 210f
        ui.panel(x, top - sh, w, sh, Color(0.16f, 0.11f, 0.08f, 1f))
        for (k in 0..1) ui.fill(x + 16f, top - sh + 20f + k * 92f, w - 32f, 8f, Color(0.4f, 0.27f, 0.15f, 1f))
        val trophies = List(c.titles) { 0 } + List(c.cups) { 1 } + (if (c.bestEuro.startsWith("ΚΑΤΑΚΤΗΣΗ")) listOf(2) else emptyList())
        if (trophies.isEmpty()) ui.text("Άδεια. Ο ξυλουργός ρωτάει αν τελικά θα τη χρειαστούμε.", x + 24f, top - 60f, a.fSmall, Assets.MUTED, w - 48f, Align.center, true)
        for ((i, tr) in trophies.take(16).withIndex()) {
            val shelf = i / 8; val p = i % 8
            val tx = x + 26f + p * ((w - 52f) / 8f); val ty = top - sh + 28f + (1 - shelf) * 92f
            val col = when (tr) { 0 -> Assets.GOLD; 1 -> Color(0.78f, 0.8f, 0.85f, 1f); else -> Color(0.95f, 0.75f, 0.35f, 1f) }
            ui.panel(tx + 6f, ty, 28f, 10f, Color(0.3f, 0.2f, 0.1f, 1f))
            ui.panel(tx + 15f, ty + 8f, 10f, 16f, col)
            ui.panel(tx + 2f, ty + 22f, 36f, 32f, col)
        }
        top -= sh + 24f
        top = section("Σεζόν προς σεζόν", x, top, w)
        val hist = c.history
        if (hist.isEmpty()) top = para("Η πρώτη σεζόν δεν έχει τελειώσει ακόμα. Εδώ θα γράφεται η ιστορία σου, καλή ή κακή.", x, top, w, Assets.MUTED, a.fBody)
        for (s in hist.takeLast(12)) {
            ui.panel(x, top - 70f, w, 64f, if (s.position == 1) Assets.CARD3 else Assets.CARD)
            ui.text("Σεζόν ${s.season}", x + 16f, top - 12f, a.fSmall, Assets.MUTED, 160f)
            ui.text("${s.position}η", x + 180f, top - 10f, a.fBold, if (s.position <= 5) Assets.GOLD else Assets.TEXT, 80f)
            ui.text(listOf(if (s.cup) "Κυπελλούχος" else "", s.euro).filter { it.isNotEmpty() }.joinToString(" · "), x + 16f, top - 42f, a.fSmall, Assets.TEXT, w - 260f)
            ui.text(Career.eur(s.money), x + w - 240f, top - 12f, a.fSmall, Assets.TEXT, 224f, Align.right)
            top -= 72f
        }
        if (hist.size >= 2) { pcLineChartInv(this, x, top - 260f, w, 250f, hist.map { it.position }); top -= 276f }
        top = section("Ρεκόρ καριέρας", x, top - 6f, w)
        for (l in listOf(
            "Πρωταθλήματα: ${c.titles} · Κύπελλα: ${c.cups}",
            "Συμμετοχές στην Ευρώπη: ${c.europe} · Καλύτερη: ${c.bestEuro.ifEmpty { "καμία" }}",
            "Στημένα: ${c.totalFixes} · Φάκελοι: ${c.totalBribes} · Πουλημένα: ${c.totalSold}",
            "Διώξεις: ${c.prosecutions} · Αναδιαρθρώσεις: ${c.relegations}",
            "Βαθμολογία καριέρας: ${c.careerScore()}",
        )) top = para(l, x, top, w, f = a.fBody, gap = 12f)
        return top
    }
}
