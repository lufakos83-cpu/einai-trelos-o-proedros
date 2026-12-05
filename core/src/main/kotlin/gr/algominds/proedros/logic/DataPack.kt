package gr.algominds.proedros.logic

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Φορτώνει τις πραγματικές ομάδες και τα ρόστερ από τα αρχεία κειμένου του φακέλου assets/data.
 * Ο Πουθεναϊκός είναι πάντα η ομάδα 0. Οι πρόεδροι μένουν φανταστικά παρατσούκλια.
 */
object DataPack {

    /** Δύναμη ομάδας: ο μέσος όρος των 11 καλύτερων. */
    fun strengthOf(squad: List<Player>): Int {
        val best = squad.filter { it.available }.sortedByDescending { it.rating }.take(11)
        if (best.isEmpty()) return 50
        return (best.sumOf { it.rating } / best.size.toFloat()).roundToInt()
    }

    private fun pos(s: String) = when (s.trim()) { "GK" -> Pos.GK; "DF" -> Pos.DF; "MF" -> Pos.MF; else -> Pos.FW }

    /** Σταθερή «τυχαία» ηλικία όταν η πηγή δεν τη δίνει. */
    private fun ageFor(name: String, p: Pos): Int = 21 + abs(name.hashCode() % 11) + (if (p == Pos.GK) 2 else 0)

    private fun player(line: String): Player? {
        val p = line.split('|')
        if (p.size < 4) return null
        val ps = pos(p[0])
        val age = p[2].trim().toIntOrNull() ?: ageFor(p[1], ps)
        return Player(p[1].trim(), ps, p[3].trim().toInt(), age.coerceIn(16, 42))
    }

    /** Αν το πακέτο είναι φανταστικό (έκδοση κινητού): αλλάζουν οι προειδοποιήσεις. */
    var fictionalPack = false

    /** Εφαρμόζει τα πακέτα. greece: ελληνικό πρωτάθλημα, europe: ευρωπαϊκές ομάδες. */
    fun apply(greece: String, europe: String) {
        val defs = mutableListOf(Teams.fictional[0])
        var derby = -1
        val rosters = mutableListOf<List<Player>>(emptyList())
        var cur: MutableList<Player>? = null
        var head: List<String>? = null
        fun closeTeam() {
            val h = head ?: return
            if (h.getOrNull(9) == "1") derby = defs.size
            val sq = cur ?: mutableListOf()
            val str = strengthOf(sq)
            defs += TeamDef(h[1], h[2], str, h[7].toInt(), h[8], h[6], h[3], h[4], h[5])
            rosters += sq.toList()
            head = null; cur = null
        }
        for (raw in greece.lines()) {
            val l = raw.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            if (l.startsWith("@TEAM")) { closeTeam(); head = l.split('|'); cur = mutableListOf(); continue }
            player(l)?.let { cur?.add(it) }
        }
        closeTeam()

        // Ευρώπη: οι πραγματικές ομάδες ως κορυφαίες και καλές, οι μικρές μένουν φανταστικές.
        val foreign = mutableListOf<ForeignDef>()
        var fh: List<String>? = null
        var fs = mutableListOf<Player>()
        fun closeClub() {
            val h = fh ?: return
            val n = h[1]
            if (h[0] == "@CLUBX") {
                // φανταστική ομάδα με έτοιμη κλίση: όνομα|ονομαστική|αιτιατική|γενική|χρώμα|κατηγορία
                foreign += ForeignDef(n, strengthOf(fs), h[6].toInt(), h[5], h[2], h[3], h[4], fs.toList())
                fh = null; fs = mutableListOf(); return
            }
            val masc = h[2] == "m"
            val (nom, acc, gen) = if (masc) Triple("ο $n", "τον $n", "του $n") else Triple("η $n", "την $n", "της $n")
            foreign += ForeignDef(n, strengthOf(fs), h[4].toInt(), h[3], nom, acc, gen, fs.toList())
            fh = null; fs = mutableListOf()
        }
        for (raw in europe.lines()) {
            val l = raw.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            if (l.startsWith("@CLUB")) { closeClub(); fh = l.split('|'); continue }
            player(l)?.let { fs.add(it) }
        }
        closeClub()
        foreign += Foreign.fictional().filter { it.tier == 2 }

        Teams.defs = defs
        Teams.rosters = rosters
        Teams.DERBY = if (derby > 0) derby else defs.indexOfFirst { it.short == "Βόλος" }.takeIf { it > 0 } ?: 1
        Teams.real = true
        Foreign.all = foreign
    }

    /** Επιστροφή στη φανταστική έκδοση (κινητό). */
    fun reset() {
        Teams.defs = Teams.fictional; Teams.rosters = emptyList(); Teams.DERBY = 8; Teams.real = false
        Foreign.all = Foreign.fictional()
    }
}
