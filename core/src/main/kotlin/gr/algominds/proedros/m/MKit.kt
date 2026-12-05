package gr.algominds.proedros.m

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import gr.algominds.proedros.Assets
import gr.algominds.proedros.BaseScreen
import gr.algominds.proedros.ProedrosGame
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.Choice
import gr.algominds.proedros.logic.Dialog
import gr.algominds.proedros.logic.Greek
import gr.algominds.proedros.pc.fanCol
import gr.algominds.proedros.pc.heatCol
import gr.algominds.proedros.pc.shortWeek

const val DISCLAIMER_SERIOUS = "Το παιχνίδι είναι έργο μυθοπλασίας και σάτιρας. Όλα τα πρόσωπα, οι ομάδες, οι παίκτες, οι οργανισμοί και τα γεγονότα είναι φανταστικά. Οποιαδήποτε ομοιότητα με πραγματικά πρόσωπα, συλλόγους ή γεγονότα είναι εντελώς τυχαία."
const val DISCLAIMER_REAL = "Η έκδοση PC χρησιμοποιεί τα ονόματα πραγματικών ομάδων και παικτών μόνο για προσωπική ψυχαγωγία, χωρίς καμία σχέση ή άδεια από αυτούς. Οι πρόεδροι, οι διαιτητές, οι συμφωνίες, οι δωροδοκίες, τα σκάνδαλα και όλα τα γεγονότα του παιχνιδιού είναι φανταστικά και δεν αφορούν κανένα πραγματικό πρόσωπο ή σύλλογο. Το παιχνίδι δεν προορίζεται για δημόσια διανομή."
/** Υπογραφή του δημιουργού: φαίνεται στο αρχικό μενού και στα «Σχετικά». */
const val CREDIT = "Ιδέα και δημιουργία: Κωνσταντίνος Κίτρου · AlgoMinds"
const val CREDIT_SITE = "algominds.gr"
const val CREATOR_NAME = "Κωνσταντίνος Κίτρου"

/** Λίγα λόγια για τον δημιουργό (οθόνη «Ο δημιουργός»). */
val CREATOR_BIO = listOf(
    "Ο Κωνσταντίνος Κίτρου είναι εκπαιδευτικός Πληροφορικής, ερευνητής και επαγγελματίας στην ανάλυση δεδομένων, με βάση την Πάτρα.",
    "Διδάσκει από το 2010 προγραμματισμό (Python, C, C++, Java, SQL), ανάλυση δεδομένων και πληροφοριακά συστήματα, από μαθητές που γράφουν την πρώτη τους γραμμή κώδικα μέχρι επαγγελματίες που προετοιμάζονται για διεθνείς πιστοποιήσεις. Μέσα από την AlgoMinds (algominds.gr), επίσημο Academic Partner του Python Institute, προετοιμάζει υποψηφίους για τις πιστοποιήσεις Python (PCEP, PCAP, PCPP). Διδάσκει επίσης στο City Unity College της Πάτρας και στο ΙΕΚ ΔΕΛΤΑ 360.",
    "Η διδακτορική του διατριβή στο Πανεπιστήμιο Πατρών, με τίτλο «Μεθοδολογίες μηχανικής μάθησης και προγνωστικής μοντελοποίησης σε περιβάλλοντα περιορισμένης διαθεσιμότητας δεδομένων», βρίσκεται στο τελικό στάδιο, λίγο πριν από τη δημόσια υποστήριξή της.",
    "Το «Είναι τρελός ο πρόεδρος» γεννήθηκε από την αγάπη του για ένα κλασικό ελληνικό ποδοσφαιρικό παιχνίδι του 1997, που έπαιζε έφηβος στον υπολογιστή. Ήθελε να το ξαναζήσει, με χιούμορ και με όλη την «παράγκα» του σήμερα.",
)

const val DISCLAIMER_FUN = "Αν κάτι σας θυμίζει το ελληνικό ποδόσφαιρο, είναι εντελώς συμπτωματικό. Στην Ελλάδα δεν στήνονται αγώνες. Έτσι μας είπαν."

/** Ο δημιουργός: σύντομο βιογραφικό και σύνδεσμος. */
class MCreatorScreen(game: ProedrosGame, private val onBack: () -> BaseScreen) : BaseScreen(game) {
    override fun back() { game.go(onBack()) }

    override fun draw(delta: Float) {
        val W = ui.W
        var top = mHeader("Ο δημιουργός", ::back)
        ui.image(a.badge, 24f, top - 150f, 150f, 150f)
        ui.text(CREATOR_NAME, 196f, top - 24f, if (ui.measure(CREATOR_NAME, a.fBig) > W - 220f) a.fMid else a.fBig, Assets.GOLD, W - 220f)
        ui.text("Ιδέα, σχεδιασμός και δημιουργία", 196f, top - 88f, a.fSmall, Assets.MUTED, W - 220f)
        ui.text("AlgoMinds · $CREDIT_SITE", 196f, top - 122f, a.fSmall, Assets.TEXT, W - 220f)
        top -= 190f
        val bf = if (ui.H < 1400f) a.fSmall else a.fBody
        for (p in CREATOR_BIO) top -= ui.text(p, 28f, top, bf, Assets.TEXT, W - 56f, Align.left, true) + 22f
        if (ui.button("Επίσκεψη στο $CREDIT_SITE", 24f, 150f, W - 48f, 96f, Assets.BLUE)) com.badlogic.gdx.Gdx.net.openURI("https://$CREDIT_SITE")
        if (ui.button("Πίσω", 24f, 36f, W - 48f, 96f, Assets.RED, f = a.fMid)) back()
    }
}

/** Ορθογώνιο περιεχομένου. */
class MRect(val x: Float, val y: Float, val w: Float, val h: Float) {
    val top get() = y + h
    val right get() = x + w
}

/**
 * Βάση των οθονών κινητού: πάνω μπάρα με τον πρόεδρο, κάτω καρτέλες, και στη μέση
 * περιεχόμενο που κυλάει με το δάχτυλο. Το περιεχόμενο ζωγραφίζεται πρώτο και οι μπάρες από πάνω.
 */
abstract class MShell(game: ProedrosGame, private val tab: Int) : BaseScreen(game) {
    override val autosave: Boolean get() = tab >= 0
    companion object {
        const val TOP = 168f
        const val TABS = 118f
        const val PAD = 20f
        val tabs = listOf("Γραφείο", "Ομάδα", "Αγορά", "Βαθμολ.", "Άλλα")
    }

    /** Ζωγραφίζει το περιεχόμενο ξεκινώντας από το top και επιστρέφει το χαμηλότερο y που έφτασε. */
    abstract fun content(x: Float, top: Float, w: Float): Float

    /** Σταθερό κουμπί πάνω από τις καρτέλες (π.χ. «Στον αγώνα»). */
    open fun action(): Pair<String, () -> Unit>? = null
    open fun actionColor(): Color = Assets.GREEN
    open val showTabs = true

    var scrollY = 0f
    private var contentH = 0f
    /** Επαναφορά κύλισης (π.χ. όταν αλλάζει καρτέλα μέσα στην οθόνη). */
    fun resetScroll() { scrollY = 0f }

    override fun back() { if (tab != 0) game.go(MOfficeScreen(game)) else game.go(MMenuScreen(game)) }

    override fun draw(delta: Float) {
        val W = ui.W; val H = ui.H
        ui.fill(0f, 0f, W, H, Assets.BG)
        val act = action()
        val bottom = (if (showTabs) TABS else 0f) + (if (act != null) 116f else 0f) + 8f
        val viewTop = H - TOP - 12f
        val view = viewTop - bottom
        scrollY = (scrollY + ui.takeScrollPx(70f)).coerceIn(0f, (contentH - view + 30f).coerceAtLeast(0f))
        ui.clip(bottom, viewTop)
        val start = viewTop - 8f + scrollY
        val end = content(PAD, start, W - PAD * 2)
        ui.unclip()
        contentH = start - end
        // σκιά κύλισης
        if (scrollY > 2f) ui.fill(0f, viewTop - 10f, W, 10f, Color(0f, 0f, 0f, 0.25f))
        if (contentH - view + 30f - scrollY > 4f) ui.fill(0f, bottom, W, 10f, Color(0f, 0f, 0f, 0.25f))
        // καλύμματα έξω από την περιοχή
        ui.fill(0f, viewTop, W, H - viewTop, Assets.BG)
        ui.fill(0f, 0f, W, bottom, Assets.BG)
        topBar()
        if (act != null) {
            if (ui.button(act.first, PAD, bottom - 112f, W - PAD * 2, 104f, actionColor(), f = a.fMid)) act.second()
        }
        if (showTabs) tabBar()
    }

    private fun topBar() {
        val W = ui.W; val H = ui.H
        val y = H - TOP
        ui.fill(0f, y, W, TOP, Assets.CARD)
        ui.fill(0f, y, W, 3f, Assets.RED)
        ui.image(a.portraits[c.portrait], 14f, y + TOP - 98f, 84f, 84f)
        ui.text(c.name, 110f, H - 14f, a.fBold, Assets.TEXT, W - 380f)
        ui.text("Σεζόν ${c.season} · ${c.position()}η · ${c.teams[0].pts} β.", 110f, H - 50f, a.fSmall, Assets.MUTED, W - 380f)
        ui.text(shortWeek(c), 110f, H - 80f, a.fSmall, Assets.MUTED, W - 380f)
        ui.text(Career.eur(c.money), W - 290f, H - 18f, a.fMid, if (c.money < 0) Assets.RED else Assets.GOLD, 274f, Align.right)
        ui.text("ταμείο", W - 290f, H - 60f, a.fSmall, Assets.MUTED, 274f, Align.right)
        // δείκτες
        val gw = (W - 28f - 2 * 16f) / 3f
        gauge(14f, y + 12f, gw, "Οπαδοί", c.fans, fanCol(c.fanState()))
        gauge(14f + gw + 16f, y + 12f, gw, "Θερμοκρασία", c.heat, heatCol(c.heat))
        gauge(14f + (gw + 16f) * 2, y + 12f, gw, "Ηθικό", c.morale, if (c.morale >= 55) Assets.GREEN else if (c.morale >= 35) Assets.ORANGE else Assets.RED)
    }

    private fun gauge(x: Float, y: Float, w: Float, label: String, v: Int, col: Color) {
        ui.text(label, x, y + 44f, a.fSmall, Assets.MUTED, w - 50f)
        ui.text("$v", x + w - 50f, y + 44f, a.fSmall, Assets.TEXT, 50f, Align.right)
        ui.panel(x, y, w, 16f, Assets.BG)
        val fw = (w - 4f) * (v.coerceIn(0, 100) / 100f)
        if (fw > 6f) ui.panel(x + 2f, y + 2f, fw, 12f, col)
    }

    private fun tabBar() {
        val W = ui.W
        ui.fill(0f, 0f, W, TABS, Assets.SIDEBAR)
        ui.fill(0f, TABS - 2f, W, 2f, Assets.CARD3)
        val tw = W / tabs.size
        for ((i, l) in tabs.withIndex()) {
            val x = i * tw
            val active = i == tab
            if (active) { ui.panel(x + 6f, 10f, tw - 12f, TABS - 22f, Assets.CARD2); ui.fill(x + 20f, TABS - 10f, tw - 40f, 5f, Assets.RED) }
            val badge = when (i) { 2 -> c.transferWindow(); 0 -> c.message() != null && tab != 0; else -> false }
            ui.text(l, x, TABS / 2f + 14f, if (active) a.fBold else a.fBody, if (active) Assets.TEXT else Assets.MUTED, tw, Align.center)
            if (badge) ui.dot(x + tw - 22f, TABS - 30f, 8f, if (i == 2) Assets.GREEN else Assets.RED)
            if (ui.area(x, 0f, tw, TABS) && !active) {
                a.play("click", 0.4f)
                game.go(when (i) {
                    0 -> MOfficeScreen(game)
                    1 -> MSquadScreen(game)
                    2 -> MMarketScreen(game)
                    3 -> MTableScreen(game)
                    else -> MMoreScreen(game)
                })
            }
        }
    }

    // ---------- βοηθητικά ----------

    /** Τίτλος ενότητας. Επιστρέφει το νέο top. */
    fun section(title: String, x: Float, top: Float, w: Float): Float {
        ui.text(Greek.caps(title), x, top, a.fBold, Assets.GOLD, w)
        ui.fill(x, top - 38f, 60f, 3f, Assets.RED)
        return top - 54f
    }

    /** Κείμενο με αναδίπλωση. Επιστρέφει το νέο top. */
    fun para(s: String, x: Float, top: Float, w: Float, col: Color = Assets.TEXT, f: com.badlogic.gdx.graphics.g2d.BitmapFont = a.fSmall, gap: Float = 14f): Float =
        top - ui.text(s, x, top, f, col, w, Align.left, true) - gap

    /** Καρτέλες επιλογής μέσα σε οθόνη. */
    fun tabsRow(labels: List<String>, sel: Int, x: Float, top: Float, w: Float, h: Float = 72f, onSel: (Int) -> Unit): Float {
        val bw = (w - (labels.size - 1) * 10f) / labels.size
        for ((i, l) in labels.withIndex()) {
            val f = if (ui.measure(l, a.fBold) > bw - 20f) a.fSmall else a.fBold
            if (ui.button(l, x + i * (bw + 10f), top - h, bw, h, if (i == sel) Assets.RED else Assets.CARD2, f = f)) onSel(i)
        }
        return top - h - 16f
    }
}

fun ratingCol(r: Int): Color = when { r >= 70 -> Assets.GREEN; r >= 50 -> Assets.GOLD; r >= 30 -> Assets.ORANGE; else -> Assets.RED }

fun okDialog(title: String, body: String) = Dialog(title, body, listOf(Choice("Εντάξει") { null }))

/** Απλή οθόνη πλήρους πλάτους χωρίς καρτέλες, με τίτλο και κουμπί «πίσω». */
fun BaseScreen.mHeader(title: String, onBack: (() -> Unit)?): Float {
    val H = ui.H; val W = ui.W
    ui.fill(0f, H - 120f, W, 120f, Assets.CARD)
    ui.fill(0f, H - 120f, W, 3f, Assets.RED)
    if (onBack != null && ui.button("◀", 14f, H - 106f, 92f, 92f, Assets.CARD2, f = a.fMid)) onBack()
    ui.text(title, if (onBack != null) 124f else 24f, H - 34f, a.fBig, Assets.TEXT, W - 150f)
    return H - 140f
}
