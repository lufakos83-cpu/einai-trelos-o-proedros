package gr.algominds.proedros.logic

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** Ένα παράθυρο απόφασης: τίτλος, κείμενο και επιλογές. Η επιλογή επιστρέφει το επόμενο παράθυρο ή null. */
class Choice(val label: String, val enabled: Boolean = true, val run: () -> Dialog?)
class Dialog(val title: String, val body: String, val choices: List<Choice>) {
    /** Καρικατούρα του αποστολέα (βλ. Faces), -1 χωρίς πρόσωπο. */
    var face = -1
    fun by(f: Int): Dialog { face = f; return this }
}

/** Ποιο πρόσωπο αντιστοιχεί σε ποιον: ίδιο σε PC και κινητό. */
object Faces {
    fun president(teamId: Int): Int = if (teamId >= 100) 14 + (teamId - 100) % 10 else (teamId - 1).mod(14)
    fun referee(i: Int): Int = 24 + i.mod(8)
    fun agent(key: String): Int = 32 + key.hashCode().mod(4)
    fun journalist(key: String): Int = 36 + key.hashCode().mod(4)
    fun coach(key: String): Int = 40 + key.hashCode().mod(4)
    const val KOUMPAROS = 44; const val SHARK = 45; const val JUDGE = 46; const val PRIEST = 47
    const val ANCHOR = 48; const val MAYOR = 49; const val GROUNDS = 50; const val FRIEND = 51
}

fun ok(title: String, body: String, label: String = "Εντάξει") = Dialog(title, body, listOf(Choice(label) { null }))

class TeamRec(val id: Int, var strength: Int) {
    var pts = 0; var w = 0; var d = 0; var l = 0; var gf = 0; var ga = 0
    /** Τα 5 τελευταία αποτελέσματα: Ν, Ι, Η. */
    var form = ""
    /** Όμιλος δεύτερης φάσης: 0 κανονική διάρκεια, 1 πλέι οφ τίτλου, 2 πλέι οφ Ευρώπης, 3 πλέι άουτ. */
    var group = 0
    val played get() = w + d + l
    fun addForm(ch: Char) { form = (form + ch).takeLast(5) }
    val gd get() = gf - ga
    fun reset() { pts = 0; w = 0; d = 0; l = 0; gf = 0; ga = 0; form = ""; group = 0 }
    fun copy() = TeamRec(id, strength).also { it.pts = pts; it.w = w; it.d = d; it.l = l; it.gf = gf; it.ga = ga; it.form = form; it.group = group }
}

class Fixture(val home: Int, val away: Int)
class Result(val home: Int, val away: Int, val hg: Int, val ag: Int)

enum class Travel(val label: String, val cost: Int, val effect: Int) {
    BUS("Πούλμαν", 0, -3), FLIGHT("Πτήση", 8_000, 0), CHARTER("Τσάρτερ", 25_000, 2)
}

enum class WeekKind { LEAGUE, CUP, EURO }
/** leg: 0 μονός αγώνας, 1 πρώτος αγώνας, 2 ρεβάνς (νοκ άουτ εντός-εκτός). */
class Week(val kind: WeekKind, val leagueRound: Int, val stage: Int, val leg: Int = 0)

enum class EuroComp(val title: String, val short: String, val join: Int, val win: Int, val advance: Int, val trophy: Int) {
    NONE("", "", 0, 0, 0, 0),
    CL("Κύπελλο Πρωταθλητριών", "Πρωταθλητριών", 1_200_000, 150_000, 400_000, 3_000_000),
    EL("Ευρωπαϊκό Κύπελλο", "Ευρωπαϊκό", 500_000, 80_000, 200_000, 1_500_000),
    ECL("Κύπελλο Παρηγοριάς", "Παρηγοριάς", 250_000, 40_000, 100_000, 700_000),
}

object Stages {
    val cup = listOf("Φάση των 16", "Προημιτελικός", "Ημιτελικός", "Τελικός")
    fun euro(s: Int): String = when (s) {
        0 -> "1ος προκριματικός"; 1 -> "2ος προκριματικός"
        in 2..9 -> "Φάση πρωταθλήματος, ${s - 1}η αγωνιστική"
        10 -> "Play-off"; 11 -> "Φάση των 16"; 12 -> "Προημιτελικός"; 13 -> "Ημιτελικός"; else -> "Τελικός"
    }
}

/** Ό,τι «κανονίστηκε» για τον επόμενο αγώνα. Μηδενίζεται κάθε εβδομάδα. */
class MatchSetup(var referee: Int, val oppId: Int, val home: Boolean, val neutral: Boolean = false) {
    var fixedWin = false
    var fixEaten = false
    /** Στήσιμο «με εγγυήσεις»: τα μισά πληρώνονται μετά τη νίκη, άρα ο αντίπαλος δεν έχει λόγο να τα «φάει». */
    var fixDeferred = 0
    var sold = false
    var soldDraw = false
    var refBought = false
    var oppBoughtRef = false
    var refReported = false
    var varBought = false
    var leak = false
    var winBonus = 0
    var travel = Travel.FLIGHT
    var ticketPrice = 10
    var hungover = false
    var askedFix = false
    var askedRef = false
    var askedVar = false
    var friendFavor = false
    /** Παίκτης που «επέβαλε» ο πρόεδρος: 0 τίποτα, 1 βασικός, 2 αλλαγή στο τελευταίο μισάωρο. */
    var forcedName = ""
    var forcedMode = 0
    var forcedActive = false
    var askedForce = false
    // Παρεμβάσεις (v1.5)
    /** Γρασίδι: 0 κανονικό, 1 λάσπη, 2 τσόχα. */
    var grass = 0
    var hotel = false
    var pressWar = false
    var thirdParty = -1
    var thirdRival = -1
    var foreignRef = false
    var ballboys = false
    var crowdSignal = false
    var lights = false
    /** Πλάνο από τη σύσκεψη: 0 κανένα, 1 επιθετικό, 2 αμυντικό, 3 αντιποδόσφαιρο. */
    var plan = 0
    var scouted = false
    /** Ψυχολογικός πόλεμος: 0 όχι, 1 έπιασε, 2 γύρισε μπούμερανγκ. */
    var psy = 0
    var blessed = false
    // Από τον αγώνα (για τα πρόστιμα μετά)
    var fourthFine = false
    var liveFine = false
    /** Αποχώρηση: 0 όχι, 1 δικαιώθηκε, 2 καταδικάστηκε. */
    var walkOff = 0
    /** Νοκ άουτ: 1 πρόκριση, -1 αποκλεισμός (από παράταση/πέναλτι στον ζωντανό αγώνα), 0 άγνωστο. */
    var koResult = 0
    var pens = ""
    var etPlayed = false
    var ballboysFired = false
    var crowdFired = false
    var lightsFired = false
}

class CourtCase(val charge: String, var evidence: Int, val prosecution: Boolean)

class GameOver(val title: String, val headline: String, val text: String, val good: Boolean = false)

class Post(val author: String, val text: String, val likes: Int)

class Question(val text: String, val answers: List<Pair<String, Int>>, val effects: List<() -> String>? = null)

class RoundReport(
    val label: String,
    val kind: WeekKind,
    val oppName: String,
    val home: Boolean,
    val us: Int,
    val them: Int,
    val extra: String,
    val papers: List<Headline>,
    val posts: List<Post>,
    val others: List<Result>,
    val ourResult: Result?,
    val notes: List<String>,
    val moneyLines: List<Pair<String, Int>>,
    val seasonEnd: SeasonEnd?,
    val gameOver: GameOver?,
    val table: List<TeamRec>,
    val interview: List<Question>?,
    val motm: String = "",
    val trophies: List<Trophy> = emptyList(),
)

/** Ένα τρόπαιο που μόλις κατακτήθηκε, με τις ανταμοιβές του για την οθόνη πανηγυρισμού. */
class Trophy(val kind: String, val title: String, val headline: String, val money: List<Pair<String, Int>>, val perks: List<String>)

class SeasonRecord(val season: Int, val position: Int, val cup: Boolean, val euro: String, val money: Int)

class SeasonEnd(val season: Int, val position: Int, val prize: Int, val text: String, val champion: Boolean, val lines: List<String>)

class MarketPlayer(val p: Player, val from: String, var shown: Int, var dodgy: Boolean, val bigClub: Boolean, val src: Int = -1, val tag: String = "") {
    val price get() = (p.value * (if (bigClub) 1.3f else 1f)).toInt() / 1000 * 1000
    /** Είναι σε δοκιμαστικό αυτή την εβδομάδα. */
    var trial = false
}

class CoachOffer(val name: String, val rating: Int, val trait: Int = 0) {
    val wage get() = rating * rating * 3
    val fee get() = rating * rating * 30
}

class Career(var rnd: Random = Random.Default) {
    // Πρόεδρος
    var name = "Πρόεδρος"
    var profession = Profession.SMUGGLER
    var temperament = Temperament.CALM
    var portrait = 0

    // Κατάσταση
    var money = 0
    var fans = 50
    var heat = 10
    var morale = 50
    var coach = 55
    var coachName = Coaches.names[0]
    /** Χαρακτήρας προπονητή: 0 φιλόδοξος, 1 βολικός, 2 εγωιστής. Διάθεση 0..100. */
    var coachTrait = 1
    var coachMood = 60
    /** Ζωντανή βαθμολογία της φάσης πρωταθλήματος στην Ευρώπη (36 ομάδες, 0 = εμείς). */
    val euroTable = mutableListOf<TeamRec>()
    val euroPlayed = mutableSetOf<Int>()
    /** Φήμες που επιβεβαίωσες: παίκτης -> αύξηση τιμής. */
    val hyped = mutableMapOf<String, Float>()
    /** Υποσχέσεις και φήμες από τις συνεντεύξεις, με συνέπειες αργότερα. */
    var promise = ""
    var promisedSigning = ""
    var promisedBig = false
    var boughtBig = false
    var flagSellRumor = ""
    var freeEntry = false
    var lastBribedRef = ""
    var fanPayCount = 0
    var negMonths = 0
    var season = 1
    var weekIdx = 0
    var weeksThisSeason = 0
    var seasonSeed = 1
    var movesLeft = 3
    var specialUsedThisSeason = false
    var prosecutions = 0
    var totalFixes = 0
    var totalBribes = 0
    var totalSold = 0
    var titles = 0
    var europe = 0
    var cups = 0
    var bestEuro = ""
    var squad: MutableList<Player> = Squad.initial()
    val teams = MutableList(Teams.N) { TeamRec(it, Teams.defs[it].baseStrength) }
    /** Ρόστερ των αντιπάλων του πρωταθλήματος (μόνο με πραγματικές ομάδες). */
    var rosters: MutableList<MutableList<Player>> = MutableList(Teams.N) { mutableListOf() }
    /** Παίκτες ευρωπαϊκών ομάδων που έχουμε ήδη αγοράσει. */
    val takenForeign = mutableSetOf<String>()
    /** Σκόρερ πρωταθλήματος: όνομα -> (ομάδα, γκολ). */
    val scorerTable = mutableMapOf<String, Pair<Int, Int>>()

    var stadium = 0
    var fac = IntArray(Facility.N)
    var sponsor = Sponsor.NONE
    var prepBonus = 0
    var preseasonPending = true
    var closedDoors = 0
    var pointsPenaltyNext = 0
    var relegations = 0
    var redStreak = 0
    val relations = IntArray(Teams.N)
    var alliance = false
    var candidate = false
    var difficulty = Difficulty.NORMAL
    /** Κέρδισες τις εκλογές της ομοσπονδίας: η καριέρα συνεχίζεται, με προνόμια. */
    var fedPresident = false
    var coefficient = 34f

    // Δάνεια
    var sharkLeft = 0
    var sharkWeekly = 0
    var sharkMissed = 0
    var bankLeft = 0
    var bankWeekly = 0
    var friendUsed = false
    var friendFavorAt = -1

    // Κύπελλο και Ευρώπη
    var cupAlive = true
    var cupNext = 0
    var euroComp = EuroComp.NONE
    var euroQual = false
    var euroAlive = false
    var euroNext = 0
    var euroPts = 0
    var euroRank = 0
    var euroSeasonPts = 0
    var nextEuro = EuroComp.NONE
    var nextEuroQual = false

    var pendingCourt: CourtCase? = null

    /** Ιστορικό: μία γραμμή ανά σεζόν και το ταμείο ανά εβδομάδα (τελευταίες 80). */
    val history = mutableListOf<SeasonRecord>()
    val moneyHist = mutableListOf<Int>()
    /** Γεγονότα για τα επιτεύγματα, μαζεύονται και αδειάζουν από την οθόνη. */
    val events = mutableListOf<String>()

    // Ανά εβδομάδα (δεν αποθηκεύονται)
    var setup = MatchSetup(0, 1, true)
    var pendingOffer: Dialog? = null
    var weekNotes = mutableListOf<String>()
    var weekLog = mutableListOf<Pair<String, Int>>()
    var market = mutableListOf<MarketPlayer>()
    var coachOffers = mutableListOf<CoachOffer>()
    var marketFor = -1
    var weeksSinceInterview = 0
    /** Σχέσεις με τον τύπο (0-100). Πέφτουν όταν δεν μιλάς ή όταν «ξεφεύγεις», ανεβαίνουν όταν απαντάς. */
    var media = 50
    /** Ερωτήσεις που έγιναν πρόσφατα (για να μην επαναλαμβάνονται). */
    val pressAsked = ArrayDeque<Int>()
    /** Τρόπαια της εβδομάδας που μόλις έκλεισε (για τον πανηγυρισμό). */
    val trophiesNow = mutableListOf<Trophy>()

    fun book(label: String, v: Int) { money += v; weekLog += label to v }

    /** Παρεμβάσεις, μνήμη προέδρων, ιστορίες, συμβόλαια, ακαδημία. */
    val x = Plus(this)
    /** Στελέχη: αθλητικός διευθυντής, ακαδημία, οικονομικός, νομικός. */
    val staff = StaffDept(this)
    /** Η καθημερινότητα του προέδρου (ημερολόγιο, email, επιχειρήσεις). */
    val daily = Daily(this)
    /** Ο τελευταίος αγώνας μας στο πρωτάθλημα (για ένσταση). */
    var lastLeague: Result? = null
    fun regRoundsPublic() = regRounds
    fun applyResultPublic(r: Result) = applyResult(r)
    /** Το επόμενο μήνυμα στο γραφείο: πρώτα η πρόταση της εβδομάδας, μετά οι ιστορίες. */
    fun message(): Dialog? = pendingOffer ?: x.inbox.firstOrNull()
    fun takeMessage(): Dialog? { val p = pendingOffer; if (p != null) { pendingOffer = null; offerTaken = true; return p }; return x.inbox.removeFirstOrNull() }
    fun dropMessages() { if (pendingOffer != null) offerTaken = true; pendingOffer = null; x.inbox.clear() }
    /** Το μήνυμα της εβδομάδας διαβάστηκε ή πετάχτηκε (για να μην «ξαναβγαίνει» μετά από φόρτωση). */
    var offerTaken = false

    // ---------- Νέα καριέρα ----------

    fun newGame(n: String, p: Profession, t: Temperament, portraitIdx: Int, seed: Int = Random.nextInt(1, 1_000_000), diff: Difficulty = Difficulty.NORMAL) {
        name = n.ifBlank { "Πρόεδρος" }
        profession = p; temperament = t; portrait = portraitIdx; difficulty = diff
        money = (p.startMoney * diff.money).toInt() / 1000 * 1000
        fans = (if (p == Profession.SHIPOWNER) 40 else 50) + diff.fans - 50
        heat = 10; morale = 50; coach = 55; coachName = Coaches.names[0]
        season = 1; seasonSeed = seed
        totalFixes = 0; totalBribes = 0; totalSold = 0; titles = 0; europe = 0; cups = 0; bestEuro = ""
        squad = Squad.initial()
        squad.forEach { it.contract = rnd.nextInt(1, 4) }
        x.reset(); lastLeague = null; staff.members.clear(); daily.reset((p.startMoney * 0.35f * diff.money).toInt() / 1000 * 1000)
        // Στο πραγματικό πρωτάθλημα οι αντίπαλοι είναι πιο δυνατοί: ο Πουθεναϊκός ξεκινάει με λίγο καλύτερο ρόστερ.
        if (Teams.real) squad.forEach { if (it.name != "Φ. Σαπάκης") it.rating += 8 }
        squad.forEach { if (it.name != "Φ. Σαπάκης") it.rating = (it.rating + diff.squad).coerceIn(10, 95) }
        teams.forEach { it.reset(); it.strength = Teams.defs[it.id].baseStrength }
        rosters = MutableList(Teams.N) { id -> Teams.rosters.getOrElse(id) { emptyList() }.map { it.copy() }.toMutableList() }
        takenForeign.clear(); scorerTable.clear()
        stadium = 0; fac = IntArray(Facility.N); media = 50; pressAsked.clear(); sponsor = Sponsor.NONE; relegations = 0; alliance = false; candidate = false; fedPresident = false; coefficient = 34f
        relations.fill(0)
        sharkLeft = 0; sharkWeekly = 0; sharkMissed = 0; bankLeft = 0; bankWeekly = 0; friendUsed = false; friendFavorAt = -1
        nextEuro = EuroComp.NONE; nextEuroQual = false
        pendingCourt = null
        history.clear(); moneyHist.clear(); events.clear()
        beginSeason()
    }

    /** Αρχή σεζόν: προετοιμασία, Ευρώπη, μηδενισμός πίνακα. */
    private fun beginSeason() {
        weekIdx = 0; weeksThisSeason = 0
        fanPayCount = 0; specialUsedThisSeason = false; prosecutions = 0; redStreak = 0
        prepBonus = 0; preseasonPending = true
        teams.forEach { it.reset() }
        scorerTable.clear(); squad.forEach { it.goals = 0; it.banned = 0 }
        refreshStrengths()
        if (pointsPenaltyNext > 0) { teams[Teams.OURS].pts -= pointsPenaltyNext; pointsPenaltyNext = 0 }
        cupAlive = true; cupNext = 0; cupWonThisSeason = false; cupLeg = 1; euroLeg = 1; cupTie.opp = -1; euroTie.opp = -1
        if (friendFavorAt >= 0) friendFavorAt = 3
        euroComp = nextEuro; euroQual = nextEuroQual; euroAlive = euroComp != EuroComp.NONE
        euroNext = if (euroQual) 0 else 2
        euroPts = 0; euroRank = 0; euroSeasonPts = 0
        euroTable.clear(); euroPlayed.clear(); hyped.clear()
        if (euroComp != EuroComp.NONE) europe++
        nextEuro = EuroComp.NONE; nextEuroQual = false
        // Ακαδημία: κάθε καλοκαίρι έρχονται παιδιά από το χωριό.
        val kids = x.intake()
        if (kids.isNotEmpty()) byeNotes += "Ακαδημία: ήρθαν ${kids.size} νέα παιδιά από το χωριό (${kids.joinToString()})."
        openMarket()
        daily.newSeason()
        skipToPlayable()
        startWeek()
    }

    private fun youth(): Player {
        val pos = Pos.values()[rnd.nextInt(1, 4)]
        return Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", pos, rnd.nextInt(25, 56), rnd.nextInt(17, 19))
    }

    // ---------- Πρόγραμμα ----------

    /** Πρόγραμμα: κυκλικό σύστημα. Με μονό αριθμό ομάδων, κάθε αγωνιστική μία ομάδα έχει ρεπό. */
    fun fixtures(): List<List<Fixture>> {
        val r = Random(seasonSeed)
        val slots = if (Teams.N % 2 == 0) Teams.N else Teams.N + 1
        val order = (0 until slots).shuffled(r).toMutableList()
        val first = mutableListOf<List<Fixture>>()
        for (k in 0 until slots - 1) {
            val list = mutableListOf<Fixture>()
            for (i in 0 until slots / 2) {
                val a = order[i]; val b = order[slots - 1 - i]
                if (a >= Teams.N || b >= Teams.N) continue
                list += if ((k + i) % 2 == 0) Fixture(a, b) else Fixture(b, a)
            }
            first += list
            val last = order.removeAt(slots - 1); order.add(1, last)
        }
        val second = first.map { rd -> rd.map { Fixture(it.away, it.home) } }
        return first + second + playoffFixtures()
    }

    /** Κυκλικό σύστημα για μια λίστα ομάδων (μονός γύρος, ρεπό αν είναι μονός αριθμός). */
    private fun roundRobin(ids: List<Int>, seed: Int): List<List<Fixture>> {
        val list = ids.shuffled(Random(seed)).toMutableList<Int?>()
        if (list.size % 2 == 1) list += null
        val n = list.size
        val rounds = mutableListOf<List<Fixture>>()
        for (k in 0 until n - 1) {
            val rd = mutableListOf<Fixture>()
            for (i in 0 until n / 2) {
                val a = list[i]; val b = list[n - 1 - i]
                if (a != null && b != null) rd += if ((k + i) % 2 == 0) Fixture(a, b) else Fixture(b, a)
            }
            rounds += rd
            val last = list.removeAt(n - 1); list.add(1, last)
        }
        return rounds
    }

    private fun playoffFixtures(): List<List<Fixture>> {
        val out = MutableList(poRounds) { mutableListOf<Fixture>() }
        if (!inPlayoffs()) return out
        for (g in 1..3) {
            val ids = teams.filter { it.group == g }.map { it.id }.sorted()
            if (ids.size < 2) continue
            val single = roundRobin(ids, seasonSeed + g)
            val rounds = if (g < 3 || ids.size <= 4) single + single.map { rd -> rd.map { Fixture(it.away, it.home) } } else single
            rounds.take(poRounds).forEachIndexed { i, rd -> out[i] += rd }
        }
        return out
    }

    /** Τέλος κανονικής διάρκειας: χωρισμός σε ομίλους. Στα πλέι οφ Ευρώπης οι βαθμοί μοιράζονται στη μέση. */
    private fun startPlayoffs() {
        val t = table()
        t.forEachIndexed { i, rec -> rec.group = when { i < 4 -> 1; i < 8 -> 2; else -> 3 } }
        teams.filter { it.group == 2 }.forEach { it.pts = (it.pts + 1) / 2 }
        val g = teams[Teams.OURS].group
        byeNotes += when (g) {
            1 -> "Πλέι οφ: τελείωσε η κανονική διάρκεια και ο Πουθεναϊκός είναι στους 4 που διεκδικούν τον τίτλο! Έξι τελικοί, όλοι οι βαθμοί μετράνε."
            2 -> "Πλέι οφ: ο Πουθεναϊκός παίζει στον όμιλο 5-8 για το εισιτήριο της Ευρώπης. Οι βαθμοί μοιράστηκαν στη μέση."
            else -> "Πλέι άουτ: ο Πουθεναϊκός παλεύει για την παραμονή. Οι δύο τελευταίοι υποβιβάζονται."
        }
    }

    private fun afterRound(round: Int) { if (round == regRounds) startPlayoffs() }

    /** Έχουμε αγώνα σε αυτή την αγωνιστική ή ρεπό; */
    fun weHaveMatch(round: Int): Boolean = (round > regRounds && !inPlayoffs()) || fixtures()[round - 1].any { it.home == Teams.OURS || it.away == Teams.OURS }

    /** Αγωνιστική με ρεπό: παίζουν μόνο οι άλλοι. */
    private fun playByeRound(round: Int) {
        val res = fixtures()[round - 1].map { simulate(it) }
        res.forEach { applyResult(it) }
        afterRound(round)
        byeNotes += "Ρεπό στην ${round}η αγωνιστική. " + res.joinToString(", ") { "${Teams.defs[it.home].short} ${it.hg}-${it.ag} ${Teams.defs[it.away].short}" } + "."
    }
    val byeNotes = mutableListOf<String>()

    /** Τα αποτελέσματα των άλλων γηπέδων υπολογίζονται πριν τη σέντρα, για να τα δείχνουμε ζωντανά. */
    var liveOthers: List<Result>? = null
    fun prepareLiveRound(): List<Result> {
        val w = week()
        if (w.kind != WeekKind.LEAGUE) return emptyList()
        liveOthers?.let { return it }
        x.boostTeam = setup.thirdParty
        val res = fixtures()[w.leagueRound - 1].filter { it.home != Teams.OURS && it.away != Teams.OURS }.map { simulate(it) }
        x.boostTeam = -1
        liveOthers = res
        return res
    }

    /** Όλες οι πιθανές εβδομάδες της σεζόν. Όσες δεν μας αφορούν παραλείπονται. */
    fun schedule(): List<Week> {
        cachedSchedule?.let { if (cachedFor == regRounds) return it }
        val w = mutableListOf<Week>()
        // Προκριματικά Ευρώπης: εντός-εκτός
        for (st in 0..1) { w += Week(WeekKind.EURO, 0, st, 1); w += Week(WeekKind.EURO, 0, st, 2) }
        // Κύπελλο: ο ημιτελικός είναι διπλός (μετά τις αγωνιστικές 20 και 21)
        val cupAfter = mapOf(8 to (0 to 0), 14 to (1 to 0), 20 to (2 to 1), 21 to (2 to 2), regRounds + 3 to (3 to 0))
        // Ευρώπη: φάση πρωταθλήματος μονοί αγώνες, νοκ άουτ εντός-εκτός, τελικός σε ουδέτερο γήπεδο
        val euroAfter = mapOf(2 to (2 to 0), 4 to (3 to 0), 6 to (4 to 0), 8 to (5 to 0), 10 to (6 to 0), 12 to (7 to 0), 14 to (8 to 0), 16 to (9 to 0),
            18 to (10 to 1), 19 to (10 to 2), 20 to (11 to 1), 21 to (11 to 2), 22 to (12 to 1), 23 to (12 to 2), 24 to (13 to 1), 25 to (13 to 2), 26 to (14 to 0))
        for (r in 1..totalRounds) {
            w += Week(WeekKind.LEAGUE, r, 0)
            cupAfter[r]?.let { w += Week(WeekKind.CUP, r, it.first, it.second) }
            euroAfter[r]?.let { w += Week(WeekKind.EURO, r, it.first, it.second) }
        }
        cachedSchedule = w; cachedFor = regRounds
        return w
    }
    private var cachedSchedule: List<Week>? = null
    private var cachedFor = -1

    /** Το ημερολόγιο της v1.8 (για να «μεταφραστούν» παλιές αποθηκεύσεις). */
    fun scheduleV1(): List<Week> {
        val w = mutableListOf<Week>()
        w += Week(WeekKind.EURO, 0, 0); w += Week(WeekKind.EURO, 0, 1)
        val cupAfter = mapOf(8 to 0, 14 to 1, 20 to 2, regRounds + 3 to 3)
        val euroAfter = mapOf(2 to 2, 4 to 3, 6 to 4, 8 to 5, 10 to 6, 12 to 7, 14 to 8, 16 to 9, 18 to 10, 20 to 11, 22 to 12, 24 to 13, 26 to 14)
        for (r in 1..totalRounds) {
            w += Week(WeekKind.LEAGUE, r, 0)
            cupAfter[r]?.let { w += Week(WeekKind.CUP, r, it) }
            euroAfter[r]?.let { w += Week(WeekKind.EURO, r, it) }
        }
        return w
    }

    // Διπλά νοκ άουτ: ποιο σκέλος περιμένουμε και πώς πήγε ο πρώτος αγώνας
    var cupLeg = 1
    var euroLeg = 1
    /** Ζευγάρι νοκ άουτ: αντίπαλος, αν ήμασταν γηπεδούχοι στον 1ο αγώνα, σκορ 1ου αγώνα. Ξεχωριστό για κύπελλο και Ευρώπη. */
    class Tie(var opp: Int = -1, var firstHome: Boolean = true, var us: Int = 0, var them: Int = 0)
    val cupTie = Tie()
    val euroTie = Tie()
    fun tieFor(w: Week) = if (w.kind == WeekKind.CUP) cupTie else euroTie

    /** Για τον αγώνα που παίζεται: (κρίνει πρόκριση; , γκολ μας από τον 1ο αγώνα, γκολ τους). */
    fun koInfo(): Triple<Boolean, Int, Int> {
        val w = week()
        if (w.kind == WeekKind.LEAGUE) return Triple(false, 0, 0)
        val knockout = !(w.kind == WeekKind.EURO && w.stage in 2..9)
        if (!knockout || w.leg == 1) return Triple(false, 0, 0)
        return if (w.leg == 2) Triple(true, tieFor(w).us, tieFor(w).them) else Triple(true, 0, 0)
    }

    fun week(): Week = schedule()[weekIdx]
    val round get() = schedule().take(weekIdx + 1).count { it.kind == WeekKind.LEAGUE }.coerceAtLeast(1)
    /** Κανονική διάρκεια: διπλός γύρος (με ρεπό αν οι ομάδες είναι μονός αριθμός). */
    val regRounds get() = if (Teams.N % 2 == 0) 2 * (Teams.N - 1) else 2 * Teams.N
    /** Δεύτερη φάση: πλέι οφ 1-4 και 5-8 (διπλοί αγώνες), πλέι άουτ για τους υπόλοιπους (μονός γύρος). */
    val poRounds = 7
    val totalRounds get() = regRounds + poRounds
    fun inPlayoffs() = teams.any { it.group > 0 }

    private fun playable(w: Week): Boolean = when (w.kind) {
        WeekKind.LEAGUE -> weHaveMatch(w.leagueRound)
        WeekKind.CUP -> cupAlive && w.stage == cupNext && (w.leg == 0 || w.leg == cupLeg)
        WeekKind.EURO -> euroAlive && w.stage == euroNext && (w.leg == 0 || w.leg == euroLeg)
    }

    private fun skipToPlayable() {
        val s = schedule()
        while (weekIdx < s.size && !playable(s[weekIdx])) {
            if (s[weekIdx].kind == WeekKind.LEAGUE) playByeRound(s[weekIdx].leagueRound)
            weekIdx++
        }
    }

    fun leagueLabel(r: Int): String {
        if (r <= regRounds) return "Αγωνιστική $r/$regRounds"
        val k = r - regRounds
        return when (teams[Teams.OURS].group) {
            1 -> "Πλέι οφ τίτλου · $k/6"
            2 -> "Πλέι οφ Ευρώπης · $k/6"
            else -> "Πλέι άουτ · $k/$poRounds"
        }
    }

    fun weekLabel(): String {
        val w = week()
        return when (w.kind) {
            WeekKind.LEAGUE -> leagueLabel(w.leagueRound)
            WeekKind.CUP -> "Κύπελλο · ${Stages.cup[w.stage]}" + legLabel(w)
            WeekKind.EURO -> "${euroComp.title} · ${Stages.euro(w.stage)}" + legLabel(w)
        }
    }

    private fun legLabel(w: Week): String = when (w.leg) { 1 -> " · 1ος αγώνας"; 2 -> " · ρεβάνς (1ος: ${tieFor(w).us}-${tieFor(w).them})"; else -> "" }

    fun transferWindow(): Boolean = preseasonPending || week().kind == WeekKind.LEAGUE && week().leagueRound in 15..16

    // ---------- Αντίπαλοι ----------

    fun oppInfo(id: Int): Opp {
        return if (id < 100) {
            val d = Teams.defs[id]
            Opp(id, d.name, d.short, d.nom, d.acc, d.gen, teams[id].strength + (if (alliance && id != Teams.OURS) 4 else 0), if (alliance) max(d.bigness, 2) else d.bigness, d.colorHex, false, d.president)
        } else {
            val f = Foreign.all[id - 100]
            val big = when (f.tier) { 0 -> 3; 1 -> 2; else -> 0 }
            Opp(id, f.name, f.name, f.nom, f.acc, f.gen, f.strength, big, f.colorHex, true, "πρόεδρος")
        }
    }

    fun opp(): Opp = oppInfo(setup.oppId)
    fun opponent(): Int = setup.oppId
    fun isHome(): Boolean = setup.home
    fun referee(): Referee = Referees.all[setup.referee]

    /** Στήνει τη φάση πρωταθλήματος: εμείς και 35 ομάδες ανάλογες με τη διοργάνωση. */
    private fun setupEuroTable() {
        euroTable.clear(); euroPlayed.clear()
        val want = when (euroComp) { EuroComp.CL -> listOf(0, 1); EuroComp.EL -> listOf(1, 2); else -> listOf(2, 1) }
        val ids = Foreign.all.indices.shuffled(rnd).sortedBy { want.indexOf(Foreign.all[it].tier).let { k -> if (k < 0) 9 else k } }
            .let { l -> if (euroComp == EuroComp.CL) l else l.sortedBy { if (Foreign.all[it].tier == 0) 1 else 0 } }
            .take(35)
        euroTable += TeamRec(Teams.OURS, 0)
        ids.forEach { euroTable += TeamRec(100 + it, Foreign.all[it].strength) }
    }

    fun euroSorted(): List<TeamRec> = euroTable.sortedWith(compareByDescending<TeamRec> { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf })
    fun euroRankNow(): Int = euroSorted().indexOfFirst { it.id == Teams.OURS } + 1

    /** Μια αγωνιστική της φάσης πρωταθλήματος: ο δικός μας αγώνας και οι υπόλοιποι 17. */
    private fun playEuroRound(oppId: Int, us: Int, them: Int) {
        val me = euroTable.firstOrNull { it.id == Teams.OURS } ?: return
        val op = euroTable.firstOrNull { it.id == oppId }
        fun rec(a: TeamRec, b: TeamRec?, ga: Int, gb: Int) {
            a.gf += ga; a.ga += gb
            when { ga > gb -> { a.w++; a.pts += 3; a.addForm('Ν') }; ga == gb -> { a.d++; a.pts++; a.addForm('Ι') }; else -> { a.l++; a.addForm('Η') } }
            if (b != null) { b.gf += gb; b.ga += ga; when { gb > ga -> { b.w++; b.pts += 3; b.addForm('Ν') }; gb == ga -> { b.d++; b.pts++; b.addForm('Ι') }; else -> { b.l++; b.addForm('Η') } } }
        }
        rec(me, op, us, them)
        val rest = euroTable.filter { it !== me && it !== op }.shuffled(rnd)
        for (i in 0 until rest.size - 1 step 2) {
            val a = rest[i]; val b = rest[i + 1]
            val la = min(4f, 1.3f * exp((a.strength - b.strength + 3) / 26f)); val lb = min(4f, 1.3f * exp((b.strength - a.strength) / 26f))
            rec(a, b, poisson(la), poisson(lb))
        }
    }

    private fun pickForeign(): Int {
        val w = week()
        if (w.stage in 2..9) {
            if (euroTable.isEmpty()) setupEuroTable()
            val pool = euroTable.filter { it.id != Teams.OURS && it.id !in euroPlayed }
            if (pool.isNotEmpty()) { val o = pool.random(rnd).id; euroPlayed += o; return o }
        }
        if (w.stage >= 10 && euroTable.isNotEmpty()) {
            val pool = euroSorted().filter { it.id != Teams.OURS }.take(if (w.stage >= 12) 10 else 24)
            return pool.random(rnd).id
        }
        val tiers: List<Int> = when (euroComp) {
            EuroComp.CL -> if (w.stage <= 1) listOf(2, 1) else if (w.stage <= 9) listOf(0, 0, 1, 1, 2) else listOf(0, 1)
            EuroComp.EL -> if (w.stage <= 1) listOf(2, 2, 1) else if (w.stage <= 9) listOf(1, 1, 2, 2) else listOf(1, 1, 2)
            else -> if (w.stage <= 1) listOf(2) else if (w.stage <= 9) listOf(2, 2, 1) else listOf(2, 1)
        }
        val t = tiers.random(rnd)
        val pool = Foreign.all.indices.filter { Foreign.all[it].tier == t }
        return 100 + pool.random(rnd)
    }

    // ---------- Δύναμη ----------

    fun lineup(): List<Player> {
        val best = squad.sortedWith(compareByDescending<Player> { it.available }.thenByDescending { it.rating }).take(11)
        if (!setup.forcedActive || setup.forcedName.isEmpty()) return best
        val f = squad.firstOrNull { it.name == setup.forcedName && it.available } ?: return best
        if (f in best) return best
        val out = best.filter { it.pos == f.pos }.minByOrNull { it.rating } ?: best.minByOrNull { it.rating }!!
        return best - out + f
    }

    val coachTraitName get() = when (coachTrait) { 0 -> "φιλόδοξος"; 1 -> "βολικός"; else -> "εγωιστής" }

    /** Ο πρόεδρος ζητάει από τον προπονητή να παίξει συγκεκριμένος παίκτης. */
    fun forceDialog(): Dialog = force0().also { if (it.face < 0) it.face = Faces.coach(coachName) }
    private fun force0(): Dialog {
        val xi = lineup().toSet()
        val cands = squad.filter { it.available && it !in xi && it.name != "Φ. Σαπάκης" }.sortedByDescending { it.rating }.take(5) +
            squad.filter { it.name == "Φ. Σαπάκης" && it.available }
        if (cands.isEmpty()) return ok("Επιβολή παίκτη", "Όλοι οι διαθέσιμοι παίκτες είναι ήδη βασικοί. Ο προπονητής σε κοιτάζει με απορία.")
        return Dialog("Επίβαλε παίκτη στον ${coachName}",
            "Ο προπονητής είναι ${coachTraitName}, με διάθεση ${coachMood}/100. Όσο πιο σημαντικός ο αγώνας και όσο πιο αδύναμος ο παίκτης, τόσο πιο δύσκολα θα πει «ναι».",
            cands.map { p -> Choice("${p.name} · ${p.pos.short} · ${p.rating}%") { forcePlayer(p) } } + Choice("Πίσω") { null })
    }

    private fun stakesHigh(): Boolean {
        val o = opp(); val w = week()
        return o.bigness >= 2 || o.id == Teams.DERBY || w.kind != WeekKind.LEAGUE || inPlayoffs() || round >= regRounds - 4
    }

    private fun forcePlayer(p: Player): Dialog {
        movesLeft--; setup.askedForce = true
        val weakest = lineup().filter { it.pos == p.pos }.minByOrNull { it.rating } ?: lineup().minByOrNull { it.rating }!!
        val gap = (weakest.rating - p.rating).coerceAtLeast(0)
        var accept = when (coachTrait) { 1 -> 0.9f; 0 -> 0.55f; else -> 0.35f } - gap * 0.025f - (if (stakesHigh()) 0.2f else 0f) + (if (coach < 55) 0.1f else 0f) + (coachMood - 50) / 200f
        if (p.name == "Φ. Σαπάκης") accept -= 0.3f
        val r = rnd.nextFloat()
        coachMood = (coachMood - 6 - gap / 3).coerceIn(0, 100)
        setup.forcedName = p.name
        return when {
            r < accept -> {
                setup.forcedMode = 1
                ok("Βασικός ο ${p.name}", listOf(
                    "Ο ${coachName} σωπαίνει για πολλή ώρα. Μετά σβήνει ένα όνομα από τον πίνακα και γράφει «${p.name}». «Εσύ είσαι το αφεντικό.»",
                    "«Αν το λέτε εσείς, πρόεδρε...» Ο ${p.name} θα ξεκινήσει βασικός. Ο ${weakest.name} μαθαίνει ότι κάθεται και κλωτσάει μια μπάλα στο ταβάνι.",
                    "Ο προπονητής δέχεται χωρίς κουβέντα. Ο ${p.name} δεν πιστεύει στα αυτιά του και τηλεφωνεί στη μάνα του.",
                ).random(rnd) + if (gap >= 8) "\n\nΗ διαφορά από τον βασικό είναι μεγάλη. Αν χάσετε, ξέρεις ποιον θα κατηγορήσουν." else "")
            }
            r < accept + 0.25f -> {
                setup.forcedMode = 2
                ok("Συμβιβασμός", "«Βασικός όχι, πρόεδρε. Θα μπει στο τελευταίο μισάωρο.» Ο ${coachName} το λέει κοιτάζοντας το παράθυρο.")
            }
            coachTrait == 2 -> {
                setup.forcedName = ""; fans = max(0, fans - 3); heat += 3; coachMood = max(0, coachMood - 12)
                ok("Το έβγαλε στα κανάλια", "Ο ${coachName} δήλωσε στην τηλεόραση ότι «κάποιοι από τα γραφεία θέλουν να κάνουν τον προπονητή». Ο ${p.name} δεν θα παίξει και όλη η Ελλάδα ξέρει γιατί.")
            }
            coachMood < 25 -> {
                setup.forcedName = ""
                val old = coachName
                coach = 50; coachName = "Βοηθός προπονητή"; coachTrait = 1; coachMood = 60; morale = max(0, morale - 8)
                ok("ΠΑΡΑΙΤΗΣΗ!", "«Βρείτε άλλον να σας κάνει τα χατίρια!» Ο $old αφήνει τα κλειδιά στο γραφείο σου και φεύγει. Την ομάδα αναλαμβάνει προσωρινά ο βοηθός.")
            }
            else -> {
                setup.forcedName = ""; coachMood = max(0, coachMood - 10)
                ok("Άρνηση", "«Όσο είμαι εγώ εδώ, την ενδεκάδα τη φτιάχνω εγώ.» Ο ${coachName} κλείνει την πόρτα πίσω του λίγο πιο δυνατά απ' ό,τι χρειαζόταν.")
            }
        }
    }

    /** Ενημερώνει τη δύναμη των αντιπάλων από τα ρόστερ τους. */
    fun refreshStrengths() {
        if (!Teams.real) return
        for (id in 1 until Teams.N) if (rosters[id].isNotEmpty()) teams[id].strength = DataPack.strengthOf(rosters[id])
    }

    /** Γήρανση και εξέλιξη των παικτών των αντιπάλων, αποσύρσεις και νέοι από τις ακαδημίες. */
    private fun ageRosters() {
        for (id in 1 until Teams.N) {
            val r = rosters[id]
            for (p in r.toList()) {
                p.age++
                p.rating = (p.rating + when { p.age <= 23 -> rnd.nextInt(0, 5); p.age <= 29 -> rnd.nextInt(-2, 3); p.age <= 32 -> rnd.nextInt(-3, 2); else -> rnd.nextInt(-5, 1) }).coerceIn(30, 95)
                if (p.age >= 36 && rnd.nextBoolean()) r.remove(p)
            }
            while (r.size < 24) {
                val pos = Pos.values()[rnd.nextInt(4)]
                val base = Teams.defs[id].baseStrength
                r += Player("${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}", pos, (base - 12 + rnd.nextInt(0, 10)).coerceIn(35, 85), rnd.nextInt(18, 21))
            }
        }
        refreshStrengths()
    }

    /** Διαλέγει σκόρερ από ένα ρόστερ, με βάρος τη θέση και τη δύναμη. */
    fun pickFrom(list: List<Player>): Player? {
        val pool = list.filter { it.available }.sortedByDescending { it.rating }.take(14)
        if (pool.isEmpty()) return null
        val w = pool.map { p -> p to (when (p.pos) { Pos.FW -> 3f; Pos.MF -> 1.6f; Pos.DF -> 0.6f; Pos.GK -> 0.02f } * (5 + p.rating)) }
        var x = rnd.nextFloat() * w.sumOf { it.second.toDouble() }.toFloat()
        for ((p, wt) in w) { x -= wt; if (x <= 0) return p }
        return w.last().first
    }

    /** Το ρόστερ του αντιπάλου, αν το ξέρουμε. */
    fun oppSquad(id: Int = setup.oppId): List<Player> = if (id >= 100) Foreign.all[id - 100].squad.filter { it.name !in takenForeign } else rosters.getOrElse(id) { mutableListOf() }

    fun addGoal(name: String, team: Int) {
        val cur = scorerTable[name]
        scorerTable[name] = team to ((cur?.second ?: 0) + 1)
    }

    fun squadStrength(): Int {
        val avg = lineup().sumOf { it.rating } / 11f
        return (avg * 0.85f + coach * 0.15f + prepBonus).roundToInt()
    }

    fun table(): List<TeamRec> {
        teams[Teams.OURS].strength = squadStrength()
        return teams.sortedWith(compareBy<TeamRec> { it.group }.thenByDescending { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf }.thenBy { it.id })
    }

    fun position(id: Int = Teams.OURS): Int = table().indexOfFirst { it.id == id } + 1
    fun fanState(): Int = when { fans >= 65 -> 2; fans >= 35 -> 1; else -> 0 }
    fun wages(): Int = squad.sumOf { it.wage } + coach * coach * 3
    fun capacity(): Int = Stadium.capacity[stadium]
    fun exiled(): Boolean = week().kind == WeekKind.EURO && stadium < Stadium.UEFA_LEVEL

    // ---------- Εβδομάδα ----------

    fun startWeek() {
        movesLeft = 3; offerTaken = false
        pendingOffer = null
        weekNotes = mutableListOf()
        weekNotes.addAll(byeNotes); byeNotes.clear()
        weekLog = mutableListOf()
        val w = week()
        when (w.kind) {
            WeekKind.LEAGUE -> {
                val f = fixtures()[w.leagueRound - 1].first { it.home == Teams.OURS || it.away == Teams.OURS }
                val o = if (f.home == Teams.OURS) f.away else f.home
                setup = MatchSetup(rnd.nextInt(Referees.GREEK), o, f.home == Teams.OURS)
            }
            WeekKind.CUP -> {
                if (w.leg == 2 && cupTie.opp >= 0) setup = MatchSetup(rnd.nextInt(Referees.GREEK), cupTie.opp, !cupTie.firstHome)
                else {
                    val o = (1 until Teams.N).random(rnd)
                    setup = MatchSetup(rnd.nextInt(Referees.GREEK), o, if (w.stage == 3) false else rnd.nextBoolean(), w.stage == 3)
                }
            }
            WeekKind.EURO -> {
                val ref = Referees.GREEK + rnd.nextInt(Referees.all.size - Referees.GREEK)
                setup = if (w.leg == 2 && euroTie.opp >= 0) MatchSetup(ref, euroTie.opp, !euroTie.firstHome)
                        else MatchSetup(ref, pickForeign(), if (w.leg == 1) rnd.nextBoolean() else w.stage % 2 == 0, w.stage == 14)
            }
        }
        setup.travel = Travel.FLIGHT
        setup.ticketPrice = if (w.kind == WeekKind.EURO) 25 else 10
        if (friendFavorAt in 0..weeksThisSeason && !opp().foreign && !preseasonPending) {
            pendingOffer = friendFavorDialog(); friendFavorAt = -1
        } else generateOffer()
        if (transferWindow() && marketFor != season * 100 + (if (preseasonPending) 0 else 1)) openMarket()
        x.startWeek()
        daily.startWeek()
    }

    /** Μετά από φόρτωση: ίδιος αντίπαλος και διαιτητής με πριν, και το μήνυμα της εβδομάδας ξαναφτιάχνεται γι' αυτούς. */
    fun restoreSetup(ref: Int, oppId: Int, home: Boolean) {
        if (setup.referee == ref && setup.oppId == oppId && setup.home == home) return
        val old = setup
        setup = MatchSetup(ref.coerceIn(0, Referees.all.size - 1), oppId, home, old.neutral).also { it.travel = old.travel; it.ticketPrice = old.ticketPrice }
        if (pendingOffer != null) { pendingOffer = null; if (!preseasonPending) generateOffer() }
    }

    private fun generateOffer() {
        val o = opp()
        if (!o.foreign) {
            val oppPos = position(o.id)
            val needs = week().kind != WeekKind.LEAGUE || oppPos <= 5 || oppPos >= Teams.N - 3 || round >= 24
            if (needs && rnd.nextFloat() < 0.2f && o.bigness < 3) {
                val draw = week().kind == WeekKind.LEAGUE && rnd.nextFloat() < 0.35f
                val base = 90_000 + o.strength * 2_500
                val amount = roundK(base * (if (draw) 0.55f else 1f) * (0.8f + rnd.nextFloat() * 0.5f))
                pendingOffer = sellOfferDialog(o, amount, draw).by(Faces.president(o.id))
                return
            }
        }
        if (flagSellRumor.isNotEmpty()) { val n = flagSellRumor; flagSellRumor = ""; squad.firstOrNull { it.name == n }?.let { pendingOffer = Events.bidFor(this, it); return } }
        if (rnd.nextFloat() < 0.3f && !preseasonPending) { Events.random(this)?.let { pendingOffer = it; return } }
        if (rnd.nextFloat() < 0.09f && !referee().foreign) {
            val ref = referee()
            val price = roundK(25_000 * ref.greed * (0.8f + rnd.nextFloat() * 0.4f))
            pendingOffer = Dialog(
                "Επισκέπτης στο γραφείο",
                "Ο διαιτητής του αγώνα, ${ref.name}, «περνούσε από τη γειτονιά». Πίνει τον καφέ του και λέει ότι για ${eur(price)} «θα δει τον αγώνα με καλό μάτι».",
                listOf(
                    Choice("Πλήρωσε ${eur(price)}", money >= price) {
                        book("Καφές με τον διαιτητή", -price); setup.refBought = true; setup.askedRef = true; totalBribes++; heat += 4
                        ok("Συμφωνία", "Ο ${ref.name} τελειώνει τον καφέ του χαμογελώντας. «Καλή επιτυχία, πρόεδρε.»")
                    },
                    Choice("Ευχαριστώ, όχι") { null },
                )
            ).by(Faces.referee(setup.referee))
        }
    }

    private fun sellOfferDialog(o: Opp, amount: Int, draw: Boolean): Dialog {
        val what = if (draw) "ισοπαλία" else "να χάσετε"
        val share = roundK(amount * 0.4f)
        return Dialog(
            "Τηλεφώνημα από ${o.short}",
            "Ο πρόεδρος ${o.gen}, ο ${o.president}, σου προτείνει ${eur(amount)} για $what. Οι παίκτες σου θα θέλουν το μερίδιό τους (${eur(share)}).",
            listOf(
                Choice("Δέξου") {
                    book(if (draw) "Συμφωνημένη ισοπαλία" else "Πουλημένος αγώνας", amount - share)
                    if (draw) setup.soldDraw = true else setup.sold = true
                    totalSold++; heat += 6; rel(o.id, 15)
                    if (rnd.nextFloat() < 0.3f) setup.leak = true
                    var extra = ""
                    if (coach > 70 && !draw) { extra = "\n\nΟ προπονητής ${coachName} το έμαθε και παραιτήθηκε: «Δεν προπονώ σάπια ομάδα!» Αναλαμβάνει προσωρινά ο βοηθός."; coach = 50; coachName = "Βοηθός προπονητή" }
                    ok("Κανονίστηκε", "Μπήκαν ${eur(amount - share)} στο ταμείο. Οι παίκτες πήραν ${eur(share)} και υποσχέθηκαν «να μην κουραστούν».$extra")
                },
                Choice("Αρνήσου") { rel(o.id, -5); ok("Αρνήθηκες", "«Θα το μετανιώσεις, πρόεδρε», λέει και κλείνει το τηλέφωνο.") },
            )
        )
    }

    private fun friendFavorDialog(): Dialog = friendFavor0().by(Faces.FRIEND)
    private fun friendFavor0(): Dialog = Dialog(
        "Ο φίλος θέλει τη χάρη του",
        "Ο φίλος επιχειρηματίας που σου δάνεισε θυμήθηκε τη συμφωνία: «Αυτή την εβδομάδα θα χάσετε. Έχω ποντάρει. Μη με κάνεις να θυμώσω.»",
        listOf(
            Choice("Θα γίνει") { setup.sold = true; setup.friendFavor = true; totalSold++; heat += 4; ok("Χάρη", "Οι παίκτες ενημερώθηκαν. Δεν τους άρεσε, αλλά δεν τους ρώτησε κανείς.") },
            Choice("Δεν πουλάω την ομάδα") {
                heat += 25
                ok("Τα χάλασες", "«Θα το μετανιώσεις.» Την επόμενη μέρα ένας δημοσιογράφος παίρνει ανώνυμο φάκελο με τα «κατορθώματά» σου. Η θερμοκρασία εκτοξεύεται.")
            },
        )
    )

    fun rel(id: Int, d: Int) { if (id in 1 until Teams.N) relations[id] = (relations[id] + d).coerceIn(-100, 100) }
    fun relAll(d: Int) { for (i in 1 until Teams.N) rel(i, d) }

    // ---------- Κινήσεις γραφείου (3 ανά εβδομάδα) ----------

    fun fixWinDialog(): Dialog = fixWin0().also { if (it.face < 0 && !opp().foreign) it.face = Faces.president(opp().id) }
    private fun fixWin0(): Dialog {
        val o = opp()
        setup.askedFix = true
        movesLeft--
        val reasons = mutableListOf<String>()
        var refuse = when (o.bigness) { 3 -> 1f; 2 -> 0.75f; 1 -> 0.5f; else -> 0.1f }
        if (!o.foreign && week().kind == WeekKind.LEAGUE) {
            val oppPos = position(o.id); val ourPos = position()
            if (oppPos >= Teams.N - 3) { refuse = max(refuse, 0.8f); reasons += "παλεύουμε να μην πέσουμε" }
            if (abs(teams[o.id].pts - teams[Teams.OURS].pts) <= 3 && oppPos <= 6 && ourPos <= 6) { refuse = max(refuse, 0.9f); reasons += "παλεύουμε για τα ίδια" }
        }
        if (week().kind != WeekKind.LEAGUE && week().stage >= 2 && !o.foreign) { refuse = max(refuse, 0.6f); reasons += "θέλουμε κι εμείς το κύπελλο" }
        if (alliance && o.bigness < 3) { refuse = max(refuse, 0.85f); reasons += "όλοι οι πρόεδροι είπαν να μη σε βοηθήσει κανείς" }
        refuse -= relations.getOrElse(o.id) { 0 } / 400f
        refuse += x.fixRefuseExtra(o.id) + difficulty.refuse
        val favor = x.favorChoice(o)
        if (rnd.nextFloat() < refuse) {
            if (!o.foreign) rel(o.id, -3)
            val msg = when {
                o.foreign && o.bigness == 3 -> "Ο διερμηνέας μετέφρασε την πρόταση. Ο πρόεδρος ${o.gen} κάλεσε την ασφάλεια."
                o.foreign -> "Ο διερμηνέας κοκκίνισε και δεν μετέφρασε το τελευταίο κομμάτι. Η απάντηση πάντως ήταν «όχι»."
                o.bigness == 3 -> "Ο ${o.president} ${o.gen} γέλασε τόσο δυνατά που τον άκουσε όλη η γραμματεία. Μετά σου έκλεισε το τηλέφωνο."
                reasons.isNotEmpty() -> "«Τρελάθηκες, πρόεδρε; ${Greek.cap1(reasons.first())}.» Ο ${o.president} δεν δέχεται με τίποτα."
                else -> "«Η ομάδα μου δεν πουλιέται!», φωνάζει ο ${o.president}. Τουλάχιστον αυτή την εβδομάδα."
            }
            if (favor != null) return Dialog("Στήσε νίκη", msg + "\n\nΜόνο που ο ${o.president} σου χρωστάει μια χάρη. Και το ξέρει.", listOf(favor, Choice("Κρίμα") { null }))
            if (!setup.refBought && !o.foreign && rnd.nextFloat() < 0.35f) setup.oppBoughtRef = true
            if (x.grudge.getOrElse(o.id) { 0 } >= 2) return ok("Στήσε νίκη", "$msg\n\nΚαι μην ξεχνάς: σου κρατάει κακία από παλιά.", "Κρίμα")
            return ok("Στήσε νίκη", msg, "Κρίμα")
        }
        var price = 120_000 * Math.pow(o.strength / 50.0, 2.2).toFloat() * (0.85f + rnd.nextFloat() * 0.4f)
        if (o.bigness == 2) price *= 3f
        if (o.bigness == 1) price *= 1.6f
        if (o.foreign) price *= 1.8f
        if (alliance) price *= 2.5f
        if (week().kind != WeekKind.LEAGUE) price *= 1.4f
        price *= x.fixPriceMul(o.id)
        val p = roundK(price)
        val willEat = rnd.nextFloat() < (if (o.bigness >= 2) 0.1f else 0.05f)
        val warn = if (willEat && temperament == Temperament.PARANOID) "\n\nΚάτι δεν σου κάθεται καλά. Ο τόνος του είναι πολύ πρόθυμος..." else ""
        val who = if (o.foreign) "Ο πρόεδρος ${o.gen}, μέσω διερμηνέα," else "Ο ${o.president} ${o.gen}"
        val risk = if (o.bigness >= 2) 10 else 5
        val safe = roundK(price * 1.35f)
        val upfront = roundK(safe / 2f)
        return Dialog(
            "Στήσε νίκη",
            "$who ακούει, σωπαίνει και λέει: «${eur(p)} και δεν θα κουραστούμε».$warn\n\n" +
                "Αν πληρώσεις όλα τα λεφτά μπροστά, υπάρχει ένα ρίσκο (περίπου $risk%) να τα «φάει» και να παίξει κανονικά. Θα το καταλάβεις στη σέντρα.\n" +
                "Με εγγυήσεις δίνεις ${eur(upfront)} τώρα και ${eur(safe - upfront)} μετά τη νίκη. Ακριβότερο, αλλά η νίκη είναι σίγουρη.",
            listOfNotNull(
                favor,
                Choice("Με εγγυήσεις: ${eur(upfront)} τώρα + ${eur(safe - upfront)} μετά", money >= upfront) {
                    book("Στημένο (προκαταβολή)", -upfront); setup.fixedWin = true; setup.fixEaten = false; setup.fixDeferred = safe - upfront; totalFixes++; heat += 8; rel(o.id, 12)
                    ok("Συμφωνία με εγγυήσεις", "Τα υπόλοιπα ${eur(safe - upfront)} θα δοθούν μετά τη νίκη. Κανείς δεν τρώει λεφτά που δεν έχει πάρει ακόμα.")
                },
                Choice("Όλα μπροστά: ${eur(p)} (ρίσκο $risk%)", money >= p) {
                    book("Στημένο", -p); setup.fixedWin = true; setup.fixEaten = willEat; totalFixes++; heat += 8; rel(o.id, 12)
                    if (rnd.nextFloat() < 0.25f) setup.leak = true
                    ok("Κανονίστηκε", listOf(
                        "Τα λεφτά παραδόθηκαν σε σακούλα από σούπερ μάρκετ. «Καλό αγώνα», σου λέει.",
                        "Η συνάντηση έγινε σε ψαροταβέρνα. Το χαρτοφύλακας άλλαξε χέρια κάτω από το τραπέζι. Ο λογαριασμός ήρθε σε σένα.",
                        "«Οι δικοί μου θα είναι... κουρασμένοι», λέει και σφίγγει το χέρι σου λίγο παραπάνω.",
                    ).random(rnd) + "\n\nΑν κρατήσει τον λόγο του, η νίκη είναι σίγουρη.")
                },
                Choice("Άσ' το") { null },
            )
        )
    }

    fun bribeRefDialog(): Dialog = bribeRef0().also { if (it.face < 0) it.face = Faces.referee(setup.referee) }
    private fun bribeRef0(): Dialog {
        val ref = referee(); val o = opp()
        setup.askedRef = true
        movesLeft--
        if (o.bigness >= 2 && !ref.foreign && rnd.nextFloat() < ref.fear * (if (alliance) 1.4f else 1f)) {
            return ok("Δωροδοκία διαιτητή", "«Με ${o.acc}; Τρελάθηκες, πρόεδρε; Θέλεις να χάσω τη δουλειά μου;» Ο ${ref.name} φεύγει τρέχοντας.", "Κρίμα")
        }
        val lawyer = if (profession == Profession.LAWYER) 0.5f else 1f
        if (rnd.nextFloat() < ref.honesty) {
            val reportChance = ref.honesty * 0.6f * temperament.reportMult * lawyer
            if (rnd.nextFloat() < reportChance) {
                heat += 15; setup.refReported = true
                addCase("Απόπειρα δωροδοκίας διαιτητή", 50)
                return ok("ΚΑΤΑΓΓΕΛΙΑ!", "Ο ${ref.name} όχι μόνο αρνήθηκε, αλλά σε κατήγγειλε. Η υπόθεση πάει στα δικαστήρια και όλα τα κανάλια μιλάνε για σένα.", "Ωχ")
            }
            return ok("Δωροδοκία διαιτητή", if (ref.foreign) "Ο ${ref.name} σε κοιτάει σαν να είσαι εξωγήινος. «Sorry, I don't understand.» Μάλλον καταλαβαίνει μια χαρά." else "Ο ${ref.name} σε κοιτάει αυστηρά: «Κάνω πως δεν άκουσα τίποτα.»")
        }
        var price = 40_000f * ref.greed * (1f + o.strength / 100f) * (0.85f + rnd.nextFloat() * 0.3f)
        val already = !ref.foreign && (setup.oppBoughtRef || rnd.nextFloat() < 0.25f)
        val text: String
        if (already) {
            price *= 2f; setup.oppBoughtRef = true
            text = "«Με έχει πληρώσει ήδη ${o.nom}, πρόεδρε. Αλλά για ${eur(roundK(price))} είμαι όλος δικός σου.»"
        } else {
            text = if (ref.foreign) "Ο ${ref.name} κοιτάει γύρω του: «In my country we call this... consulting. ${eur(roundK(price))}.»"
            else "Ο ${ref.name} κοιτάει γύρω του και ψιθυρίζει: «${eur(roundK(price))} και θα δω τον αγώνα με καλό μάτι.»"
        }
        val p = roundK(price)
        return Dialog(
            "Δωροδοκία διαιτητή", text,
            listOf(
                Choice("Όλα μπροστά: ${eur(p)}", money >= p) {
                    book("Φάκελος στον διαιτητή", -p); setup.refBought = true; lastBribedRef = ref.name; setup.oppBoughtRef = false; totalBribes++; heat += 5
                    if (rnd.nextFloat() < 0.2f) setup.leak = true
                    ok("Κανονίστηκε", "Ο φάκελος άλλαξε χέρια στο πάρκινγκ. Ο διαιτητής σού κλείνει το μάτι.")
                },
                Choice("Άσ' το") { null },
            )
        )
    }

    fun bribeVarDialog(): Dialog {
        setup.askedVar = true
        val p = roundK(25_000f * (if (referee().foreign) 2.5f else 1f))
        return Dialog(
            "Ο χειριστής του VAR",
            "Στην Κάμερα Τηλεοπτικής Ανασκόπησης δουλεύει ο ανιψιός ενός γνωστού σου. Για ${eur(p)}, στις αμφίβολες φάσεις «η κάμερα θα πιάνει τη σωστή γωνία». Τα τηλεφωνήματα όμως καταγράφονται...",
            listOf(
                Choice("Όλα μπροστά: ${eur(p)}", money >= p) {
                    movesLeft--; book("Χειριστής VAR", -p); setup.varBought = true; heat += 4; totalBribes++
                    if (rnd.nextFloat() < 0.15f) { setup.leak = true; addCase("Τηλεφωνήματα στο VAR", 40) }
                    ok("Κανονίστηκε", "«Θα δω ό,τι πρέπει να δω», λέει ο ανιψιός.")
                },
                Choice("Άσ' το") { null },
            )
        )
    }

    fun fanPayCost(): Int {
        var c = 20_000f * (1f + 0.25f * fanPayCount)
        if (temperament == Temperament.FOLKSY) c *= 0.7f
        return roundK(c)
    }

    fun payFansDialog(): Dialog {
        val c = fanPayCost()
        return Dialog(
            "Πλήρωσε τους οπαδούς",
            "Οι αρχηγοί της κερκίδας ζητούν ${eur(c)} για «πανό, καπνογόνα και καλή διάθεση». Κάθε φορά ζητούν περισσότερα.",
            listOf(
                Choice("Πλήρωσε ${eur(c)}", money >= c) {
                    movesLeft--; book("Οπαδοί", -c); fanPayCount++; fans = min(100, fans + 20)
                    ok("Η κερκίδα χαμογελά", "«Πρόεδρε, είσαι μεγάλος!» Η διάθεση των οπαδών ανέβηκε.")
                },
                Choice("Άσ' το") { null },
            )
        )
    }

    fun specialAvailable(): Boolean = !(profession == Profession.MP && specialUsedThisSeason)

    fun specialDialog(): Dialog {
        movesLeft--
        val text = when (profession) {
            Profession.SMUGGLER -> { book("Φορτίο", 150_000); heat += 12; "Ένα ακόμα βυτιοφόρο «χάθηκε» στον δρόμο. +150.000 € στο ταμείο, αλλά η θερμοκρασία ανέβηκε." }
            Profession.NIGHTCLUB -> {
                book("Βραδιά για την ομάδα", 90_000); morale = min(100, morale + 10)
                if (rnd.nextFloat() < 0.35f) { setup.hungover = true; "Βραδιά για την ομάδα μέχρι τις 6 το πρωί! +90.000 € και καλή διάθεση. Κάποιοι όμως θα παίξουν με πονοκέφαλο." }
                else "Βραδιά για την ομάδα με λαϊκό τραγουδιστή. +90.000 € και οι παίκτες χορεύουν ακόμα."
            }
            Profession.CONTRACTOR -> { book("Δημόσιο έργο", 100_000); heat += 7; "Η διαπλάτυνση ενός δρόμου που δεν υπάρχει μόλις εγκρίθηκε. +100.000 €." }
            Profession.SHIPOWNER -> { book("Κρουαζιέρα", -40_000); morale = min(100, morale + 18); "Κρουαζιέρα στα νησιά για όλη την ομάδα. -40.000 €, το ηθικό στα ύψη." }
            Profession.LAWYER -> { book("Μήνυση", -10_000); heat = max(0, heat - 12); "Μήνυση στον δημοσιογράφο που «γράφει ψέματα». Όλοι κάνουν λίγο πίσω. -10.000 €." }
            Profession.MP -> {
                specialUsedThisSeason = true; heat = max(0, heat - 30)
                pendingCourt?.let { it.evidence -= 30 }
                "Ένα τηλέφωνο «εκεί που πρέπει». Ξαφνικά κανείς δεν θυμάται τίποτα."
            }
        }
        return ok(profession.actionName, text)
    }

    // ---------- Καμπάνια για την ομοσπονδία ----------

    fun canDeclare(): Boolean = !candidate && !fedPresident && season >= 2
    fun declareDialog(): Dialog = Dialog(
        "Υποψηφιότητα για την ομοσπονδία",
        "Οι εκλογές γίνονται στο τέλος της σεζόν. Ψηφίζουν οι ${Teams.N - 1} πρόεδροι του πρωταθλήματος και χρειάζεσαι ${Teams.majority} ψήφους. Η κατάθεση υποψηφιότητας και η «εκστρατεία» κοστίζουν 150.000 €.",
        listOf(
            Choice("Κατέβαινω υποψήφιος", money >= 150_000) { book("Υποψηφιότητα", -150_000); candidate = true; ok("Υποψήφιος!", "Τα κανάλια παίζουν τη δήλωσή σου όλη μέρα: «Ήρθε η ώρα να καθαρίσει το ποδόσφαιρο!» Κάποιοι γέλασαν πολύ.") },
            Choice("Όχι ακόμα") { null },
        )
    )

    fun votes(): Int = (1 until Teams.N).count { relations[it] >= 10 }

    fun campaignDialog(): Dialog = campaign0().by(Faces.MAYOR)
    private fun campaign0(): Dialog = Dialog(
        "Εκστρατεία",
        "Ψήφοι που μοιάζουν σίγουροι: ${votes()} από ${Teams.N - 1}. Χρειάζεσαι ${Teams.majority}. Κάθε ενέργεια είναι μία κίνηση της εβδομάδας.",
        listOf(
            Choice("Τραπέζι σε δύο προέδρους (50.000 €)", movesLeft > 0 && money >= 50_000) {
                movesLeft--; book("Τραπέζι σε προέδρους", -50_000)
                val picks = (1 until Teams.N).shuffled(rnd).take(2); picks.forEach { rel(it, 15) }
                ok("Γλέντι", "Αρνάκι, κρασί και υποσχέσεις με ${picks.joinToString(" και ") { Teams.defs[it].acc }}. Σε συμπαθούν περισσότερο.")
            },
            Choice("Υπόσχεση για «δίκαιες» διαιτησίες", movesLeft > 0) {
                movesLeft--; relAll(6); heat += 5
                ok("Υποσχέσεις", "Όλοι οι πρόεδροι άκουσαν κάτι που τους άρεσε. Κανείς δεν το πίστεψε, αλλά όλοι χαμογέλασαν.")
            },
            Choice("Βαλίτσα σε έναν πρόεδρο (150.000 €)", movesLeft > 0 && money >= 150_000) {
                movesLeft--; book("Βαλίτσα", -150_000); heat += 8
                val t = (1 until Teams.N).minByOrNull { abs(relations[it] - 5) } ?: 1
                rel(t, 45)
                ok("Βαλίτσα", "Ο ${Teams.defs[t].president} ${Teams.defs[t].gen} άνοιξε τη βαλίτσα και θυμήθηκε ξαφνικά ότι σε εκτιμά βαθιά.")
            },
            Choice("Πίσω") { null },
        )
    )

    // ---------- Οικονομικά: δάνεια, γήπεδο, χορηγός ----------

    fun sharkDialog(): Dialog = shark0().by(Faces.SHARK)
    private fun shark0(): Dialog {
        if (sharkLeft > 0) return ok("Ο Τοκογλύφος", "«Πρώτα ξεπληρώνεις, μετά ξαναμιλάμε.» Χρωστάς ακόμα ${eur(sharkLeft)}, ${eur(sharkWeekly)} την εβδομάδα.")
        val amounts = listOf(100_000, 250_000, 500_000, 1_000_000)
        return Dialog(
            "Ο Τοκογλύφος",
            "Σε ένα καφενείο με κλειστά παραθυρόφυλλα, ο Τοκογλύφος σε κερνάει καφέ. Επιστρέφεις 140% σε 10 εβδομαδιαίες δόσεις. Αν χάσεις δόση, έρχονται «επίσκεψη». Αν χάσεις δεύτερη, δεν ξαναέρχεσαι στο καφενείο.",
            amounts.map { a ->
                Choice("Δανείσου ${eur(a)}") {
                    book("Τοκογλύφος", a); sharkLeft = (a * 1.4f).toInt(); sharkWeekly = sharkLeft / 10; sharkMissed = 0
                    ok("Συμφωνία", "Τα λεφτά ήρθαν σε σακούλα από φούρνο. «Κάθε εβδομάδα ${eur(sharkWeekly)}. Μην το ξεχάσεις.»")
                }
            } + Choice("Φεύγω") { null }
        )
    }

    fun bankDialog(): Dialog {
        if (bankLeft > 0) return ok("Τράπεζα", "Έχεις ήδη δάνειο. Υπόλοιπο ${eur(bankLeft)}, δόση ${eur(bankWeekly)} την εβδομάδα.")
        if (heat >= 60 || pendingCourt != null) return ok("Τράπεζα", "«Λυπούμαστε, η πιστοληπτική σας ικανότητα... πώς να το πούμε... διαβάζουμε εφημερίδες.»")
        val max = roundK((money.coerceAtLeast(0) * 0.3f + 300_000f).coerceAtMost(800_000f))
        return Dialog(
            "Τράπεζα",
            "Η τράπεζα δανείζει έως ${eur(max)} με τόκο 10%, σε 20 εβδομαδιαίες δόσεις. Οι δόσεις κόβονται αυτόματα, ακόμα κι αν το ταμείο βγει μείον.",
            listOf(
                Choice("Δανείσου ${eur(max)}") {
                    book("Δάνειο τράπεζας", max); bankLeft = (max * 1.1f).toInt(); bankWeekly = bankLeft / 20
                    ok("Εγκρίθηκε", "Ο διευθυντής υπέγραψε κοιτώντας το ταβάνι. Δόση ${eur(bankWeekly)} την εβδομάδα.")
                },
                Choice("Όχι") { null },
            )
        )
    }

    fun friendDialog(): Dialog = friend0().by(Faces.FRIEND)
    private fun friend0(): Dialog {
        if (friendUsed) return ok("Φίλος επιχειρηματίας", "«Σου έκανα ήδη τη χάρη. Τώρα περιμένω τη δική σου.»")
        return Dialog(
            "Φίλος επιχειρηματίας",
            "Ένας «φίλος» σου δίνει 300.000 € χωρίς τόκο. «Κάποια στιγμή θα σου ζητήσω μια μικρή χάρη. Τίποτα σπουδαίο.»",
            listOf(
                Choice("Πάρε τα λεφτά") {
                    book("Δάνειο φίλου", 300_000); friendUsed = true; friendFavorAt = weeksThisSeason + rnd.nextInt(5, 11)
                    ok("Φιλία", "Κάποια στιγμή θα χτυπήσει το τηλέφωνο.")
                },
                Choice("Όχι, ευχαριστώ") { null },
            )
        )
    }

    fun upgradeCost(): Int {
        val c = Stadium.upgradeCost[stadium]
        return if (profession == Profession.CONTRACTOR) (c * 0.7f).toInt() else c
    }

    fun upgradeDialog(): Dialog {
        if (stadium >= Stadium.names.size - 1) return ok("Γήπεδο", "Η «Πουθενά Αρίνα» είναι πια ό,τι καλύτερο στον κάμπο. Ως και θερμαινόμενες καρέκλες έχει.")
        val c = upgradeCost()
        return Dialog(
            "Αναβάθμιση γηπέδου",
            "${Stadium.upgradeDesc[stadium]}\n\nΚόστος: ${eur(c)}${if (profession == Profession.CONTRACTOR) " (με έκπτωση εργολάβου)" else ""}.",
            listOf(
                Choice("Χτίσ' το", money >= c) {
                    book("Αναβάθμιση γηπέδου", -c); stadium++; fans = min(100, fans + 8)
                    ok("Εγκαίνια!", "Ο δήμαρχος έκοψε κορδέλα, ο παπάς έκανε αγιασμό. Νέο όνομα: ${Stadium.names[stadium]}.")
                },
                Choice("Όχι τώρα") { null },
            )
        )
    }

    fun facCost(i: Int): Int {
        val c = Facility.base[i] * (fac[i] + 1) * (1 + stadium / 3)
        return if (profession == Profession.CONTRACTOR) (c * 0.7f).toInt() else c
    }

    fun facUpkeep(): Int = fac.sum() * 1_500

    fun facDialog(i: Int): Dialog {
        if (fac[i] >= Facility.MAX) return ok(Facility.names[i], "Ήδη στο τέρμα: ${Facility.levels[i][fac[i]]}.")
        val cost = facCost(i)
        val extra = if (i == 5) "\n\nΠροσοχή: από το δεύτερο επίπεδο, κάθε εντός έδρας αγώνας έχει πιθανότητα για πρόστιμο." else ""
        return Dialog(
            Facility.names[i],
            "${Facility.effect[i]}\n\nΑπό «${Facility.levels[i][fac[i]]}» σε «${Facility.levels[i][fac[i] + 1]}».\nΚόστος: ${eur(cost)}, συντήρηση +1.500 € την εβδομάδα.$extra",
            listOf(
                Choice("Κάν' το", money >= cost) {
                    book(Facility.names[i], -cost); fac[i]++
                    if (i == 5) { heat += 1 }
                    ok("Έγινε", when (i) {
                        0 -> "Ο επιστάτης κουρεύει με ψαλίδι. Οι αντίπαλοι θα γλιστράνε."
                        1 -> "Άναψαν οι προβολείς και η τηλεόραση ζήτησε το επόμενο εντός έδρας για τις 21:30."
                        2 -> "Ο πρώτος VIP πελάτης ήταν ο δήμαρχος. Δεν πλήρωσε, αλλά είπε σε πολλούς."
                        3 -> "Η κούπα με τη φάτσα σου έγινε ανάρπαστη. Κυρίως για πλάκα, αλλά πληρώνουν."
                        4 -> "Ο νέος γιατρός ορκίστηκε ότι «σε μια εβδομάδα τον γυρίζω». Θα δούμε."
                        else -> "Ο υδραυλικός ρώτησε «σίγουρα θέλετε να το χαλάσω;». Σίγουρα."
                    })
                },
                Choice("Όχι τώρα") { null },
            )
        )
    }

    // ---------- Προετοιμασία σεζόν ----------

    class Prep(val title: String, val cost: Int, val bonus: Int, val morale: Int, val text: String)
    val preps = listOf(
        Prep("«Μάγκες, δεν έχω φράγκο»", 0, -2, -12, "Προετοιμασία στο γήπεδο με τα χαλίκια. Οι παίκτες γκρινιάζουν."),
        Prep("Ορεινό χωριό", 30_000, 0, 0, "Τσίπουρο, κοψίδι και λίγο τρέξιμο στα βουνά."),
        Prep("Ξενοδοχείο στη Χαλκιδική", 90_000, 2, 5, "Θάλασσα, γυμναστήριο και φιλικό με ομάδα της Γ' Εθνικής."),
        Prep("Αυστριακές Άλπεις", 220_000, 4, 10, "Χόρτο σαν χαλί και φιλικό με ξένη ομάδα. Οι παίκτες νιώθουν σταρ."),
    )

    /** Έκλεισε η μεταγραφική: κράτησες τις υποσχέσεις σου στις συνεντεύξεις; */
    fun checkPromises(): List<String> {
        val out = mutableListOf<String>()
        if (promisedSigning.isNotEmpty()) {
            if (squad.none { it.name == promisedSigning }) { fans = max(0, fans - 7); out += "Η μεταγραφική έκλεισε χωρίς τον $promisedSigning που «θα έπαιρνες». Οι οπαδοί κρέμασαν πανό: «ΠΡΟΕΔΡΕ, ΠΟΥ ΕΙΝΑΙ;»" }
            else { fans = min(100, fans + 4); out += "Υποσχέθηκες τον $promisedSigning και τον έφερες. Η κερκίδα σε εμπιστεύεται περισσότερο." }
            promisedSigning = ""
        }
        if (promisedBig) {
            if (!boughtBig) { fans = max(0, fans - 6); out += "Το «μεγάλο όνομα» που υποσχέθηκες δεν ήρθε ποτέ. Η κερκίδα το φωνάζει ρυθμικά." }
            else out += "Το μεγάλο όνομα ήρθε, όπως είπες. Μπράβο, πρόεδρε."
            promisedBig = false
        }
        boughtBig = false
        return out
    }

    fun choosePrep(i: Int, s: Sponsor) {
        weekNotes.addAll(checkPromises())
        val p = preps[i]
        if (p.cost > 0) money -= p.cost
        prepBonus = p.bonus; morale = (morale + p.morale).coerceIn(0, 100)
        sponsor = s
        preseasonPending = false
    }

    // ---------- Μεταγραφές ----------

    /** Φήμη του συλλόγου: πόσο ψηλά μπορούμε να «ψωνίσουμε». */
    fun reputation(): Int = 60 + titles * 6 + cups * 2 + stadium * 2 + europe * 2 + fac[2] + fac[0] / 2 +
        (when (euroComp) { EuroComp.CL -> 8; EuroComp.EL -> 4; EuroComp.ECL -> 2; else -> 0 }) + (if (position() <= 3 && round > 5) 3 else 0)

    private val refusedThisWindow = mutableSetOf<String>()

    /** Ο προπονητής προτείνει για τις αδύναμες θέσεις, οι σκάουτερ ψάχνουν στο εξωτερικό, ο κουμπάρος φέρνει «ευκαιρίες». */
    private fun realMarket() {
        val need = Pos.values().sortedBy { pos -> squad.filter { it.pos == pos && it.available }.sortedByDescending { it.rating }.take(when (pos) { Pos.GK -> 1; Pos.DF -> 4; Pos.MF -> 4; Pos.FW -> 2 }).map { it.rating }.average().takeIf { !it.isNaN() } ?: 0.0 }
        val xiMin = lineup().minOf { it.rating }
        val greek = (1 until Teams.N).flatMap { id -> rosters[id].filter { it.available && it.rating >= 48 }.map { id to it } }.shuffled(rnd)
        val reach = reputation() + 12
        fun add(id: Int, p: Player, tag: String) {
            if (market.any { it.p === p }) return
            val from = if (id >= 100) Foreign.all[id - 100].name else Teams.defs[id].short
            val big = if (id >= 100) true else Teams.defs[id].bigness >= 3
            market += MarketPlayer(p, from, p.rating, false, big, id, tag)
        }
        // Προτάσεις προπονητή: παίκτες για τις δύο πιο αδύναμες θέσεις, καλύτεροι από τον χειρότερο βασικό.
        for (pos in need.take(2)) greek.filter { it.second.pos == pos && it.second.rating > xiMin - 2 && it.second.rating <= reach + 4 }.take(3).forEach { add(it.first, it.second, "Πρόταση προπονητή") }
        // Ελληνική αγορά γενικά.
        var n = 0
        for ((id, p) in greek) { if (n >= 12) break; if (Teams.defs[id].bigness >= 3 && rnd.nextFloat() < 0.5f) continue; add(id, p, ""); n++ }
        // Σκάουτερ στο εξωτερικό.
        val eu = Foreign.all.indices.filter { Foreign.all[it].tier <= 1 }.flatMap { i -> Foreign.all[i].squad.filter { it.name !in takenForeign }.map { i to it } }.shuffled(rnd)
        eu.filter { it.second.rating <= reach + 6 }.take(8).forEach { (i, p) -> add(100 + i, p, "Σκάουτερ") }
        eu.filter { it.second.rating >= 85 }.take(2).forEach { (i, p) -> add(100 + i, p, "Όνειρο") }
        // Ο «κουμπάρος» φέρνει πάντα δύο άγνωστους.
        repeat(2) {
            val pos = Pos.values()[rnd.nextInt(1, 4)]
            val rating = rnd.nextInt(40, 66)
            market += MarketPlayer(Player("${NamePool.foreignFirst.random(rnd)} ${NamePool.foreignLast.random(rnd)}", pos, rating, rnd.nextInt(20, 32)), "Ελεύθερος (εξωτερικό)", min(90, rating + rnd.nextInt(15, 30)), true, false, -1, "Κουμπάρος")
        }
    }

    /** Προσφορά για οποιονδήποτε παίκτη από τον κατάλογο ομάδων. */
    fun offerFor(p: Player, src: Int): Dialog = buyDialog(market.firstOrNull { it.p === p }
        ?: MarketPlayer(p, if (src >= 100) Foreign.all[src - 100].name else Teams.defs[src].short, p.rating, false, if (src >= 100) true else Teams.defs[src].bigness >= 3, src))

    fun openMarket() {
        marketFor = season * 100 + (if (preseasonPending) 0 else 1)
        market.clear(); refusedThisWindow.clear()
        if (Teams.real) {
            realMarket()
            coachOffers.clear()
            Coaches.names.filter { it != coachName }.shuffled(rnd).take(3).forEach { n -> coachOffers += CoachOffer(n, rnd.nextInt(45, 88), rnd.nextInt(3)) }
            return
        }
        repeat(10) {
            val pos = Pos.values()[when (rnd.nextInt(10)) { 0 -> 0; in 1..3 -> 1; in 4..6 -> 2; else -> 3 }]
            val big = rnd.nextFloat() < 0.25f
            val foreign = !big && rnd.nextFloat() < 0.3f
            val rating = if (big) rnd.nextInt(70, 89) else rnd.nextInt(40, 76)
            val age = rnd.nextInt(18, 34)
            val name = if (foreign) "${NamePool.foreignFirst.random(rnd)} ${NamePool.foreignLast.random(rnd)}" else "${NamePool.first.random(rnd)} ${NamePool.last.random(rnd)}"
            val from = when {
                big -> Teams.defs[rnd.nextInt(1, 5)].short
                foreign -> "Ελεύθερος (εξωτερικό)"
                rnd.nextBoolean() -> Teams.defs[rnd.nextInt(5, 16)].short
                else -> "Ελεύθερος"
            }
            val dodgy = !big && rnd.nextFloat() < 0.2f
            val shown = if (dodgy) min(90, rating + rnd.nextInt(15, 30)) else rating
            market += MarketPlayer(Player(name, pos, rating, age), from, shown, dodgy, big)
        }
        coachOffers.clear()
        Coaches.names.filter { it != coachName }.shuffled(rnd).take(3).forEach { n -> coachOffers += CoachOffer(n, rnd.nextInt(45, 88), rnd.nextInt(3)) }
    }

    fun buyDialog(m: MarketPlayer): Dialog {
        if (squad.size >= 25) return ok("Γεμάτο ρόστερ", "Έχεις ήδη 25 παίκτες. Πούλησε κάποιον πρώτα.")
        if (m.p.name in refusedThisWindow) return ok(m.p.name, "Σου το είπαν ήδη: δεν ενδιαφέρεται. Ξαναδοκίμασε στην επόμενη μεταγραφική.")
        if (Teams.real && !m.dodgy) {
            val gap = m.p.rating - reputation()
            val noChance = when {
                m.src >= 100 && gap > 14 -> true
                m.src >= 100 && gap > 8 -> rnd.nextFloat() < 0.6f
                m.src in 1 until Teams.N && Teams.defs[m.src].bigness >= 3 && m.p.rating >= 74 -> rnd.nextFloat() < 0.5f
                else -> false
            }
            if (noChance) {
                refusedThisWindow += m.p.name
                val t = if (m.src >= 100) listOf(
                    "Ο ατζέντης του ${m.p.name} γέλασε τόσο που του έπεσε το κινητό. «Πουθεναϊκός; Είναι ομάδα ή εστιατόριο;»",
                    "«Ο πελάτης μου παίζει για τίτλους, όχι για πανηγύρια», λέει ο ατζέντης. Ξαναέλα όταν παίξεις στο Πρωταθλητριών.",
                    "Ο ${m.p.name} έψαξε την Άνω Ψαροκόστενα στον χάρτη. Δεν τη βρήκε. Συζήτηση τέλος.",
                ).random(rnd) else listOf(
                    "${Greek.cap1(Teams.defs[m.src].nom)} δεν πουλάει βασικούς σε «χωριάτες». Το είπαν και στα κανάλια.",
                    "Ο ${Teams.defs[m.src].president} ${Teams.defs[m.src].gen} σού έκλεισε το τηλέφωνο πριν πεις το ποσό.",
                ).random(rnd)
                return ok("Άρνηση", t + "\n\nΦήμη συλλόγου: ${reputation()}. Κάθε τίτλος, κάθε ευρωπαϊκή πορεία και κάθε αναβάθμιση γηπέδου την ανεβάζουν.")
            }
        }
        if (m.dodgy && !m.trial && staff.spotsDodgy()) { m.shown = m.p.rating; m.dodgy = false; weekNotes += "Ο αθλητικός διευθυντής ξεσκέπασε τον κουμπάρο: ο ${m.p.name} είναι ${m.p.rating}%." }
        val base = if (m.dodgy) (m.shown * m.shown * 45) else (m.price * (1f + (hyped[m.p.name] ?: 0f)) * x.clubPriceMul(m.src) * staff.buyMul()).toInt()
        val via = (if (m.dodgy) "\n\nΤη μεταγραφή τη φέρνει ο «κουμπάρος», που ορκίζεται ότι ο παίκτης «σκίζει»." else "") + (if (!m.dodgy) x.clubPriceNote(m.src) else "")
        val warn = if (m.dodgy && temperament == Temperament.PARANOID) "\n\nΚάτι δεν σου κάθεται καλά με αυτά τα βίντεο από το YouTube..." else ""
        val wage = Player(m.p.name, m.p.pos, m.shown, m.p.age).wage
        fun offer(frac: Float, chance: Float): Choice {
            val price = roundK(base * frac)
            return Choice("Πρόταση ${eur(price)}", money >= price) {
                if (rnd.nextFloat() < chance) {
                    // Η ομάδα δέχτηκε. Μπορεί να εμφανιστεί και άλλος αγοραστής, μετά μιλάει ο ατζέντης.
                    if (!m.dodgy && m.p.rating >= 58 && rnd.nextFloat() < 0.35f) x.auctionDialog(m, price, 0, 0)
                    else x.agentTalk(m, price)
                } else ok("Απόρριψη", "«Με αυτά τα λεφτά παίρνεις μόνο τα παπούτσια του.»")
            }
        }
        return Dialog(
            "${m.p.name} (${m.p.pos.short}, ${m.p.age} ετών)",
            "Ομάδα: ${m.from}\nΔύναμη: ${m.shown}%${if (m.trial) " (στη δοκιμή)" else ""}\nΜισθός: ${eur(wage)} τον μήνα\nΖητούμενη τιμή: ${eur(roundK(base.toFloat()))}$via$warn",
            listOf(offer(0.8f, 0.35f), offer(1f, 0.75f), offer(1.25f, 1f), Choice("Άλλοι τρόποι…") { x.otherWaysDialog(m, base) }, Choice("Πίσω") { null })
        )
    }

    /** Ολοκλήρωση μεταγραφής: λεφτά, ρόστερ, ορατότητα. */
    fun completeSigning(m: MarketPlayer, fee: Int, wageMul: Float = 1f, commission: Int = 0, loanFrom: Int = -1): Dialog {
        daily.signings++
        if (fee > 0) book(if (loanFrom >= 0) "Δανεισμός ${m.p.name}" else "Μεταγραφή ${m.p.name}", -fee)
        if (m.dodgy) book("Προμήθεια κουμπάρου", -roundK(fee * 0.15f))
        if (commission > 0) book("Προμήθεια ατζέντη", -commission)
        m.p.contract = if (loanFrom >= 0) 1 else 3; m.p.wageMul = wageMul; m.p.loanFrom = loanFrom
        squad += m.p; market.remove(m); hyped.remove(m.p.name)
        if (loanFrom < 0 && (m.p.rating >= 72 || m.p.rating >= reputation())) boughtBig = true
        if (m.src in 1 until Teams.N) { rosters[m.src].remove(m.p); refreshStrengths() }
        if (m.src >= 100) takenForeign += m.p.name
        val after = if (m.dodgy) "\n\nΣτην πρώτη προπόνηση φάνηκε ότι η πραγματική του αξία είναι ${m.p.rating}%. Ο κουμπάρος δεν σηκώνει τηλέφωνο." else ""
        val loan = if (loanFrom >= 0) "\n\nΕίναι δανεικός ως το καλοκαίρι. Μετά επιστρέφει στην ομάδα του." else ""
        return ok("Υπέγραψε!", "Ο ${m.p.name} φωτογραφήθηκε με την κυανέρυθρη φανέλα και ένα κασκόλ.$after$loan")
    }

    fun sellDialog(p: Player): Dialog {
        if (squad.size <= 16) return ok("Λίγοι παίκτες", "Χρειάζεσαι τουλάχιστον 16 παίκτες στο ρόστερ.")
        if (p.loanFrom >= 0) return ok("Δανεικός", "Ο ${p.name} είναι δανεικός. Δεν μπορείς να πουλήσεις παίκτη που δεν είναι δικός σου. Ακόμα κι εσύ.")
        if (p.name == "Φ. Σαπάκης") return ok("Ο Σαπάκης", "Κανείς δεν τον θέλει. Ούτε δωρεάν. Ούτε αν πληρώσουμε εμείς. Ο Σαπάκης μένει για πάντα.")
        val offer = roundK(p.value * (0.5f + rnd.nextFloat() * 0.4f) * staff.sellMul())
        val buyerId = rnd.nextInt(1, Teams.N)
        val buyer = Teams.defs[buyerId]
        return Dialog(
            "Πώληση ${p.name}",
            "${Greek.cap1(buyer.nom)} προσφέρει ${eur(offer)} για τον ${p.name} (${p.rating}%, ${p.age} ετών).",
            listOf(
                Choice("Πούλα") { book("Πώληση ${p.name}", offer); squad.remove(p); if (Teams.real) { rosters[buyerId] += p; refreshStrengths() }; fans = max(0, fans - if (p.rating >= 60) 5 else 0); ok("Πουλήθηκε", "Ο ${p.name} έφυγε για ${buyer.acc}. Οι οπαδοί κάτι μουρμουρίζουν.") },
                Choice("Δανεισμός ως το καλοκαίρι") { x.loanOut(p) },
                Choice("Όχι") { null },
            )
        )
    }

    fun coachDialog(o: CoachOffer): Dialog = coach0(o).also { if (it.face < 0) it.face = Faces.coach(o.name) }
    private fun coach0(o: CoachOffer): Dialog {
        val comp = coach * coach * 3 * 3
        return Dialog(
            "Προπονητής ${o.name}",
            "Ικανότητα: ${o.rating}%\nΧαρακτήρας: ${when (o.trait) { 0 -> "φιλόδοξος (θέλει νίκες, αντιδρά στις παρεμβάσεις)"; 1 -> "βολικός (κάνει ό,τι του πεις)"; else -> "εγωιστής (ό,τι δεν του αρέσει το λέει στα κανάλια)" }}\nΜισθός: ${eur(o.wage)} τον μήνα\nΥπογραφή: ${eur(o.fee)}\nΑποζημίωση στον ${coachName}: ${eur(comp)}${if (o.rating > 70) "\n\nΠροσοχή: πάνω από 70% έχει «φιλότιμο». Αν πουλήσεις αγώνα, φεύγει." else ""}",
            listOf(
                Choice("Πρόσλαβέ τον", money >= o.fee + comp) {
                    book("Υπογραφή προπονητή", -o.fee); book("Αποζημίωση προπονητή", -comp)
                    coach = o.rating; coachName = o.name; coachTrait = o.trait; coachMood = 70; coachOffers.remove(o)
                    ok("Νέος προπονητής", "Ο ${o.name} στην πρώτη του συνέντευξη: «Ήρθα για να πάρουμε τα πάντα.» Ο προηγούμενος ήρθε για τον ίδιο λόγο.")
                },
                Choice("Πίσω") { null },
            )
        )
    }

    // ---------- Αγώνας ----------

    fun matchStrengths(secondHalfBoost: Int = 0, refBias: Int = 0): Pair<Float, Float> {
        val o = opp()
        var us = squadStrength().toFloat() + (morale - 50) / 8f + secondHalfBoost
        var them = o.strength.toFloat() + (if (o.foreign) 0f else difficulty.opp)
        if (setup.neutral) {
            // ουδέτερο γήπεδο
        } else if (isHome() && !exiled()) {
            us += 3f + stadium + (fans - 50) / 25f + fac[0] * 0.7f
            them -= fac[5] * 0.8f
        } else if (isHome()) {
            us += 1f
        } else {
            them += 4f; us += setup.travel.effect
        }
        if (setup.winBonus > 0) us += (if (setup.winBonus >= 40_000) 5f else 2f) * (if (them >= 75) 1.5f else 1f)
        if (setup.hungover) us -= 5f
        if (setup.fixedWin && !setup.fixEaten) them -= 6f
        if (setup.sold) us -= 8f
        if (setup.refBought) { us += if (referee().foreign) 6f else 10f; them -= 5f }
        if (setup.oppBoughtRef && !setup.refBought && !(fedPresident && !referee().foreign)) them += 8f
        if (temperament == Temperament.FOLKSY) us += 1f
        if (fedPresident && !referee().foreign) us += 2f
        if (setup.scouted) us += 1f
        if (setup.blessed) us += 1f
        if (setup.psy == 1) them -= 2f else if (setup.psy == 2) them += 2f
        if (isHome() && !setup.neutral && closedDoors == 0 && attendance() > capacity() * 0.85f) us += 1.5f
        us += (coachMood - 50) / 25f
        us += refBias
        return x.strengthMods(us, them)
    }

    fun goalRates(secondHalfBoost: Int = 0, refBias: Int = 0): Pair<Float, Float> {
        val (us, them) = matchStrengths(secondHalfBoost, refBias)
        var a = min(4.5f, 1.3f * exp((us - them) / 26f))
        var b = min(4.5f, 1.3f * exp((them - us) / 26f))
        if (setup.soldDraw) { a *= 0.3f; b *= 0.3f }
        when (setup.plan) { 1 -> { a *= 1.2f; b *= 1.15f }; 2 -> { a *= 0.8f; b *= 0.75f }; 3 -> { a *= 0.7f; b *= 0.6f } }
        return a / 90f to b / 90f
    }

    fun pickOurScorer(): String {
        if (rnd.nextFloat() < 0.03f && squad.any { it.name == "Φ. Σαπάκης" }) return "Φ. Σαπάκης"
        val w = lineup().map { p -> p to (when (p.pos) { Pos.FW -> 3f; Pos.MF -> 1.6f; Pos.DF -> 0.6f; Pos.GK -> 0.02f } * (5 + p.rating)) }
        var x = rnd.nextFloat() * w.sumOf { it.second.toDouble() }.toFloat()
        for ((p, wt) in w) { x -= wt; if (x <= 0) return p.name }
        return w.last().first.name
    }

    fun pickOppScorer(): String {
        pickFrom(oppSquad())?.let { return it.name }
        if (opp().foreign) return NamePool.foreignLast.random(rnd)
        val s = Squad.opponentSurnames
        return s[(setup.oppId * 7 + rnd.nextInt(6) * 3) % s.size]
    }

    /** Αποδυτήρια διαιτητή στο ημίχρονο: επιστρέφει (επίδραση, κείμενο). */
    fun halftimeRef(kind: Int, losingOrDraw: Boolean): Pair<Int, String> {
        val r = referee()
        val crazy = temperament == Temperament.CRAZY
        return when (kind) {
            0 -> { // απειλή
                if (r.foreign) { addCase("Απειλές κατά διαιτητή", 45); heat += 10; -3 to "Ο ${r.name} κάλεσε την ασφάλεια της ευρωπαϊκής ομοσπονδίας. Η αναφορά του θα είναι... γλαφυρή." }
                else if (rnd.nextFloat() < r.fear * (if (crazy) 1.3f else 1f)) (if (losingOrDraw) 6 else 3) to "Ο ${r.name} χλώμιασε. «Εντάξει, πρόεδρε, εντάξει...» Το δεύτερο ημίχρονο θα είναι αλλιώτικο."
                else if (rnd.nextFloat() < r.honesty) { addCase("Απειλές κατά διαιτητή", 40); heat += 10; -4 to "«Αυτό θα το γράψω στην έκθεση!» Ο ${r.name} βγαίνει θυμωμένος. Και θα σφυρίζει θυμωμένος." }
                else 1 to "Ο ${r.name} σηκώνει τους ώμους. «Δεν φοβάμαι, πρόεδρε. Αλλά θα το σκεφτώ.»"
            }
            1 -> { // υπονοούμενο για χρήματα
                val p = roundK(20_000f * r.greed)
                if (rnd.nextFloat() < r.honesty) { if (rnd.nextFloat() < 0.5f) { addCase("Απόπειρα δωροδοκίας διαιτητή", 45); heat += 12 }; -3 to "«Τι υπονοείτε, κύριε;» Ο ${r.name} σημειώνει κάτι στο μπλοκάκι του." }
                else if (money >= p) { book("Δώρο στον διαιτητή", -p); heat += 5; 7 to "Ο ${r.name} κοιτάει το παλιό του αυτοκίνητο από το παράθυρο και χαμογελάει. Πήρε ${eur(p)} για «καινούργια λάστιχα»." }
                else 0 to "Ο ${r.name} περίμενε κάτι πιο... συγκεκριμένο. Το ταμείο όμως δεν φτάνει."
            }
            2 -> 2 to "Του λες ότι είναι ο καλύτερος διαιτητής της Ευρώπης. Ο ${r.name} κοκκινίζει. «Κάνω απλώς τη δουλειά μου.»"
            else -> 0 to "Του κλείνεις το μάτι και φεύγεις. Δεν κατάλαβε κανείς τι εννοούσες. Ούτε εσύ."
        }
    }

    /** Αμφίβολο πέναλτι. Επιστρέφει (δόθηκε, κείμενο). */
    fun penaltyMoment(forUs: Boolean, callVar: Boolean): Pair<Boolean, String> {
        var chance = 0.5f
        val text: String
        if (callVar) {
            val c = 20_000
            book("Τηλεφώνημα στο VAR", -c); heat += 5
            chance = if (setup.varBought) 0.95f else 0.7f
            if (rnd.nextFloat() < 0.12f) { setup.leak = true; addCase("Τηλεφωνήματα στο VAR", 45) }
            val good = rnd.nextFloat() < chance
            val given = if (forUs) good else !good
            text = if (good) "Ο χειριστής «βρήκε» τη γωνία που έπρεπε. " + (if (forUs) "Πέναλτι υπέρ μας!" else "Το πέναλτι ακυρώνεται!") else "Ο χειριστής ήταν σε διάλειμμα για τσιγάρο. " + (if (forUs) "Δεν δίνεται." else "Πέναλτι κατά μας.")
            return given to text
        }
        if (setup.varBought) chance = 0.8f
        val good = rnd.nextFloat() < chance
        val given = if (forUs) good else !good
        text = if (given) (if (forUs) "Ο διαιτητής δείχνει την άσπρη βούλα!" else "Ο διαιτητής δίνει πέναλτι κατά μας.") else (if (forUs) "Ο διαιτητής λέει «συνεχίστε»." else "Τίποτα δεν δόθηκε. Η αντίπαλη κερκίδα βράζει.")
        return given to text
    }

    // ---------- Δικαστήριο ----------

    fun addCase(charge: String, evidence: Int, prosecution: Boolean = false) {
        val c = pendingCourt
        val lq = staff.q(StaffRole.LAWYER)
        if (c == null) pendingCourt = CourtCase(charge, ((evidence * difficulty.court).toInt() - lq * 4).coerceAtLeast(10), prosecution)
        else { c.evidence += 10 - lq }
    }

    val courtQuestions = listOf(
        Question("Πού βρισκόσασταν το βράδυ πριν από τον αγώνα;", listOf("Στο σπίτι, με την οικογένειά μου, με μάρτυρες." to 12, "Δεν θυμάμαι, ήταν πολλά τα τσίπουρα." to 0, "Σε ένα πάρκινγκ, αλλά για άλλη δουλειά." to -12)),
        Question("Τι περιείχε η σακούλα του σούπερ μάρκετ που παραδώσατε;", listOf("Ψώνια για το γηροκομείο του χωριού." to 12, "Φρούτα. Πολλά φρούτα." to 0, "Ό,τι περιέχουν όλες οι σακούλες στο ποδόσφαιρο." to -12)),
        Question("Πώς εξηγείτε τα τηλεφωνήματα με τον διαιτητή;", listOf("Είμαστε κουμπάροι, μιλάμε για τα βαφτίσια." to 12, "Λάθος αριθμός. Πολλές φορές." to 0, "Του έλεγα για τον καιρό. Και για το πέναλτι." to -12)),
        Question("Γιατί ο λογαριασμός του συλλόγου έχει «χαμένα» 300.000 €;", listOf("Πήγαν σε υποδομές. Υπάρχουν τιμολόγια." to 12, "Τα έφαγε ο λογιστής." to 0, "Ποια 300.000; Εγώ ξέρω για 500.000." to -12)),
        Question("Ο μάρτυρας λέει ότι σας άκουσε να λέτε «κανονίστηκε». Τι εννοούσατε;", listOf("Το τραπέζι στην ταβέρνα για τα γενέθλια της μάνας μου." to 12, "Το ραντεβού στον οδοντίατρο." to 0, "Ε, τι να εννοούσα, κύριε πρόεδρε;" to -12)),
        Question("Γνωρίζετε τον κατηγορούμενο Β' της υπόθεσης;", listOf("Μόνο από την τηλεόραση." to 12, "Τον έχω δει σε κάνα πανηγύρι." to 0, "Βέβαια, τον βάφτισα." to -12)),
        Question("Πώς σχολιάζετε τις ηχογραφήσεις;", listOf("Είναι προϊόν μοντάζ. Θα το αποδείξουμε." to 12, "Η φωνή μου μοιάζει με πολλές φωνές." to 0, "Ναι, εγώ είμαι, αλλά ήμουν εκνευρισμένος." to -12)),
    )

    fun courtSet(): List<Question> = Talk.court(this)

    /** Παλιό API (τεστ): lawyer 0 μόνος, 1 φθηνός, 2 ακριβός. */
    fun resolveCourt(lawyer: Int, answersScore: Int): Pair<String, GameOver?> {
        val defense = when (lawyer) { 0 -> if (profession == Profession.LAWYER) 18 else 0; 1 -> 8; else -> 22 }
        return resolveTrial(when (lawyer) { 1 -> 30_000; 2 -> 150_000; else -> 0 }, defense + answersScore)
    }

    /** Νέο δικαστήριο: points = ό,τι μάζεψε η υπεράσπιση σε όλες τις φάσεις. partial = παραδοχή των μικρών (ούτε αθώωση ούτε βαριά ποινή). */
    fun resolveTrial(lawyerCost: Int, points: Int, partial: Boolean = false): Pair<String, GameOver?> {
        val case = pendingCourt ?: return "Δεν υπάρχει υπόθεση." to null
        pendingCourt = null
        var score = case.evidence - points + rnd.nextInt(-10, 11)
        if (partial) score = score.coerceIn(25, 59)
        if (lawyerCost > 0) money -= lawyerCost
        val verdict: String
        var over: GameOver? = null
        when {
            score < 25 -> { events += "acquitted"; verdict = "ΑΘΩΟΣ! Το δικαστήριο δεν βρήκε επαρκή στοιχεία. Βγαίνεις από τη δικαστική αίθουσα και δηλώνεις: «Νίκησε η αλήθεια!»"; heat = max(0, heat - 15); fans = min(100, fans + 5) }
            score < 45 -> { val f = fine(50_000); money -= f; verdict = "Ένοχος με ελαφρυντικά. Πρόστιμο ${eur(f)}. Ο δικαστής σε κοίταξε σαν να λέει «την επόμενη φορά»." }
            score < 60 -> { val f = fine(120_000); money -= f; closedDoors += 1; verdict = "Ένοχος. Πρόστιμο ${eur(f)} και ένας αγώνας κεκλεισμένων των θυρών. Οι βαθμοί σώθηκαν." }
            score < 72 -> { val f = fine(80_000); money -= f; teams[Teams.OURS].pts -= 3; verdict = "Ένοχος. Πρόστιμο ${eur(f)} και αφαίρεση 3 βαθμών." }
            score < 85 && !case.prosecution -> { teams[Teams.OURS].pts -= 6; closedDoors += 2; verdict = "Βαριά ποινή: αφαίρεση 6 βαθμών και 2 αγώνες κεκλεισμένων των θυρών." }
            case.prosecution && score >= 80 -> {
                verdict = "Ένοχος για όλα."
                over = GameOver("Φυλακή", "ΧΕΙΡΟΠΕΔΕΣ ΣΤΟΝ ΠΡΟΕΔΡΟ!", "Το δικαστήριο σε έκρινε ένοχο για «εγκληματική οργάνωση με αντικείμενο το ποδόσφαιρο». Η καριέρα σου συνεχίζεται... στη φυλακή.")
            }
            else -> { teams[Teams.OURS].pts -= 9; nextEuro = EuroComp.NONE; euroAlive = false; verdict = "Πολύ βαριά ποινή: αφαίρεση 9 βαθμών και αποκλεισμός από την Ευρώπη. Οι οπαδοί κλαίνε." }
        }
        if (lawyerCost > 0) weekNotes += "Αμοιβή δικηγόρου: ${eur(lawyerCost)}"
        return verdict to over
    }

    // ---------- Συνέντευξη ----------

    private val interviewPool = listOf(
        Question("Πρόεδρε, πώς σχολιάζετε τη διαιτησία;", listOf(
            "«Ο διαιτητής έκανε τη δουλειά του. Συγχαρητήρια σε όλους.»" to 0,
            "«Μας κλέβουν μέρα μεσημέρι και όλοι κάνουν πως δεν βλέπουν!»" to 1,
            "«Υπάρχει κέντρο. Ξέρω ονόματα. Θα τα πω όταν έρθει η ώρα.»" to 2,
            "Βγάζεις το μικρόφωνο και φεύγεις." to 3)),
        Question("Ακούγεται ότι ο αγώνας ήταν στημένος. Τι απαντάτε;", listOf(
            "«Σεβόμαστε τη δικαιοσύνη. Δεν έχουμε τίποτα να κρύψουμε.»" to 0,
            "«Αυτά τα γράφουν οι φυλλάδες των αντιπάλων. Ντροπή τους!»" to 1,
            "«Οι μόνοι που στήνουν αγώνες είναι αυτοί που μας κατηγορούν!»" to 2,
            "«Επόμενη ερώτηση.» Καμία επόμενη ερώτηση δεν απαντιέται." to 3)),
        Question("Ποιος είναι ο στόχος σας φέτος;", listOf(
            "«Βήμα βήμα. Πρώτα η παραμονή, μετά βλέπουμε.»" to 0,
            "«Πρωτάθλημα! Και όποιος δεν το πιστεύει, να φύγει από το γήπεδο!»" to 1,
            "«Θα πάρουμε ό,τι μας αφήσουν τα γραφεία να πάρουμε.»" to 2,
            "Χαμογελάς μυστηριωδώς και φεύγεις." to 3)),
        Question("Τι θα πείτε στους οπαδούς σας;", listOf(
            "«Σας ευχαριστούμε. Είστε η ψυχή της ομάδας.»" to 0,
            "«Όποιος δεν είναι μαζί μας, είναι απέναντί μας!»" to 1,
            "«Να είναι έτοιμοι. Κάποιοι δεν θέλουν να υπάρχει ο Πουθεναϊκός.»" to 2,
            "Σηκώνεις το κασκόλ και φωνάζεις «ΠΑΝΘΗΡΕΣ!»" to 3)),
        Question("Τι έχετε να πείτε για τους μεγάλους της πρωτεύουσας;", listOf(
            "«Τους σεβόμαστε. Είναι μεγάλοι σύλλογοι.»" to 0,
            "«Χωρίς τα γραφεία, δεν θα έπαιρναν ούτε κόρνερ.»" to 1,
            "«Έχω φάκελο για όλους. Και φωτογραφίες.»" to 2,
            "«Ποιοι μεγάλοι;»" to 3)),
    )

    fun interviewQuestions(): List<Question> = (interviewPool + Texts.interviews).shuffled(rnd).take(3).map { q -> Question(q.text, q.answers.shuffled(rnd)) }

    /** style: 0 διπλωματικό, 1 επίθεση, 2 συνωμοσιολογία, 3 αποχώρηση. */
    /** Ανταμοιβές τροπαίου: μπόνους χορηγού, οπαδοί, ηθικό, προπονητής, φήμη στους προέδρους. */
    private fun trophyRewards(kind: String, title: String, headline: String, prizes: List<Pair<String, Int>>, sponsorBonus: Int, fanUp: Int, moraleUp: Int, lines: MutableList<Pair<String, Int>>?): Trophy {
        val money2 = prizes.toMutableList()
        val bonusLabel = if (sponsor == Sponsor.NONE) "Δωρεά τοπικών επιχειρηματιών" else "Μπόνους χορηγού (${sponsor.title})"
        money += sponsorBonus; money2 += bonusLabel to sponsorBonus
        lines?.add(bonusLabel to sponsorBonus)
        fans = min(100, fans + fanUp); morale = min(100, morale + moraleUp); coachMood = min(100, coachMood + 15)
        relAll(2)
        val perks = listOf(
            "Οπαδοί +$fanUp: η κερκίδα θα είναι γεμάτη για εβδομάδες",
            "Ηθικό αποδυτηρίων +$moraleUp",
            "Ο προπονητής ${coachName} πετάει από χαρά (διάθεση +15)",
            "Φήμη συλλόγου: ${reputation()} (ανεβαίνει με κάθε τρόπαιο, άρα έρχονται καλύτεροι παίκτες)",
        ) + when (kind) {
            "cup" -> listOf("Θέση στο Ευρωπαϊκό Κύπελλο της επόμενης σεζόν")
            "title" -> listOf("Θέση στο Κύπελλο Πρωταθλητριών της επόμενης σεζόν")
            else -> listOf("Η βαθμολογία της χώρας εκτοξεύεται")
        }
        return Trophy(kind, title, headline, money2, perks)
    }

    /** Η φιέστα μετά το τρόπαιο. */
    fun celebrate(option: Int): String = when (option) {
        0 -> { val cst = 40_000; book("Φιέστα με ανοιχτό λεωφορείο", -cst); fans = min(100, fans + 10); morale = min(100, morale + 5)
            "Το λεωφορείο έκανε τρεις φορές τον γύρο του χωριού. Ο παπάς χτύπησε τις καμπάνες χωρίς να τον ρωτήσει κανείς. (${eur(cst)}, οπαδοί +10)" }
        1 -> { val cst = if (profession == Profession.NIGHTCLUB) 0 else 25_000; book("Πάρτι τίτλου", -cst); morale = min(100, morale + 10); coachMood = min(100, coachMood + 5)
            "Πάρτι μέχρι το πρωί${if (cst == 0) " στο δικό σου μαγαζί, δωρεάν" else " (${eur(cst)})"}. Οι παίκτες σε αγαπούν. Η προπόνηση της Δευτέρας ακυρώθηκε. (ηθικό +10)" }
        2 -> { relAll(3); heat = max(0, heat - 3); media = min(100, media + 5)
            "Το τρόπαιο πήγε στη βιτρίνα του συλλόγου, με μια λιτή ανακοίνωση. Οι άλλοι πρόεδροι σε βλέπουν πια σαν «σοβαρό άνθρωπο». (σχέσεις +3, τύπος +5)" }
        else -> { fans = min(100, fans + 15); relAll(-6); heat += 4; media = max(0, media - 5)
            val f = if (rnd.nextFloat() < 0.5f) fine(20_000) else 0; money -= f
            "Πήγες το τρόπαιο βόλτα έξω από τα γραφεία των αντιπάλων, με κόρνες και καπνογόνα. Η κερκίδα παραληρεί. Οι άλλοι πρόεδροι όχι.${if (f > 0) " Πρόστιμο ${eur(f)}." else ""} (οπαδοί +15, σχέσεις -6)" }
    }

    /** Ο πρόεδρος δεν μιλάει στον τύπο. */
    fun skipPress(won: Boolean, lost: Boolean, trophy: Boolean): String {
        media = max(0, media - if (trophy) 6 else 4)
        return when {
            trophy -> { fans = max(0, fans - 3); "Ούτε όταν σήκωσες τρόπαιο δεν μίλησες; Οι δημοσιογράφοι το σημείωσαν. Οι οπαδοί λίγο παραξενεύτηκαν. (τύπος -6)" }
            lost -> { fans = max(0, fans - 2); "«Ο πρόεδρος κρύβεται», γράφουν. Η κερκίδα δεν το εκτίμησε. (τύπος -4, οπαδοί -2)" }
            won -> "Έφυγες χαμογελαστός χωρίς δήλωση. Το μυστήριο σου πάει. (τύπος -4)"
            else -> { heat = max(0, heat - 1); "Καμία δήλωση. Τουλάχιστον δεν είπες κάτι που θα σου κοστίσει. (τύπος -4)" }
        }
    }

    /** Πώς χρωματίζει ο χαρακτήρας του προέδρου κάθε απάντηση. */
    fun pressAftermath(base: String): String {
        media = min(100, media + 1)
        val extra = when (temperament) {
            Temperament.CRAZY -> if (rnd.nextFloat() < 0.25f) { fans = min(100, fans + 2); media = max(0, media - 3)
                " " + listOf("Και κάπου εκεί, χωρίς να σε ρωτήσει κανείς, φώναξες «θα πάρουμε και το Μουντιάλ!».", "Στο τέλος πήρες το μικρόφωνο από τον δημοσιογράφο και τραγούδησες τον ύμνο της ομάδας.", "Πριν φύγεις, κλότσησες ένα μπουκάλι νερό. Έγινε viral.").random(rnd) + " (οπαδοί +2, τύπος -3)" } else ""
            Temperament.CALM -> { media = min(100, media + 1); if (rnd.nextFloat() < 0.3f) " Ο ήρεμος τόνος σου κερδίζει σιγά σιγά τους δημοσιογράφους." else "" }
            Temperament.PARANOID -> if (rnd.nextFloat() < 0.25f) { media = max(0, media - 2)
                " Στο τέλος ρώτησες τον δημοσιογράφο ποιος τον πληρώνει. Δεν απάντησε. Ύποπτο. (τύπος -2)" } else ""
            Temperament.FOLKSY -> if (rnd.nextFloat() < 0.3f) { fans = min(100, fans + 1)
                " " + listOf("Κέρασες καφέδες όλη την αίθουσα Τύπου.", "Είπες ένα ανέκδοτο για τον διαιτητή. Γέλασαν όλοι, ακόμα κι ο διαιτητής.", "Χαιρέτησες τη μάνα σου στην κάμερα.").random(rnd) + " (οπαδοί +1)" } else ""
        }
        return base + extra
    }

    fun mediaLabel(): String = when { media >= 70 -> "φιλικός"; media >= 40 -> "ουδέτερος"; media >= 20 -> "εχθρικός"; else -> "σε πόλεμο μαζί σου" }

    fun applyInterview(style: Int): String {
        var s = style
        var slip = ""
        if (temperament == Temperament.CRAZY && s == 0 && rnd.nextFloat() < 0.3f) { s = 1; slip = "Ξεκίνησες διπλωματικά, αλλά στη μέση... ξέφυγες. " }
        return slip + when (s) {
            0 -> { relAll(2); heat = max(0, heat - 2); "Οι άλλοι πρόεδροι εκτίμησαν την ψυχραιμία σου." }
            1 -> {
                fans = min(100, fans + 6); relAll(-5)
                if (rnd.nextFloat() < 0.35f) { val f = fine(15_000); money -= f; "Οι οπαδοί σε αποθεώνουν. Η επιτροπή όμως σού έριξε πρόστιμο ${eur(f)}." } else "Οι οπαδοί σε αποθεώνουν. Οι άλλοι πρόεδροι όχι."
            }
            2 -> { fans = min(100, fans + 4); heat = max(0, heat - 6); relAll(-3); "Όλα τα κανάλια ψάχνουν το «κέντρο». Για λίγο, κανείς δεν ψάχνει εσένα." }
            else -> { fans = min(100, fans + 2); "Το βίντεο με την αποχώρησή σου έγινε viral. Ακόμα το παίζουν." }
        }
    }

    // ---------- Social ----------

    fun presidentPost(kind: Int): String = when (kind) {
        0 -> { fans = min(100, fans + 5); rel(setup.oppId, -15); Texts.postMeme.random(rnd) }
        1 -> { fans = min(100, fans + 3); Texts.postThanks.random(rnd) }
        2 -> { fans = min(100, fans + 4); val f = fine(10_000); money -= f; Texts.postRef.random(rnd) + " (${eur(f)})" }
        else -> "Δεν ανέβασες τίποτα. Σοφή κίνηση."
    }

    // ---------- Τέλος εβδομάδας ----------

    fun finishWeek(ourGoals: Int, oppGoals: Int, scorers: List<String>, halftimePrim: Int, abandoned: Boolean = false, oppScorers: List<String> = emptyList(), motm: String = "", facts: MatchFacts = MatchFacts()): RoundReport {
        val w = week()
        val o = opp()
        val home = isHome()
        if (Daily.on) daily.matchPlayed(ourGoals, oppGoals)
        val notes = mutableListOf<String>()
        val lines = weekLog.toMutableList()
        var extra = ""
        var over: GameOver? = null

        // Τραυματισμοί και τιμωρίες μετράνε αντίστροφα κάθε εβδομάδα.
        for (p in squad) { if (p.injured > 0) p.injured--; if (p.banned > 0) p.banned-- }
        for (r in rosters) for (p in r) { if (p.injured > 0) p.injured-- }
        var win = ourGoals > oppGoals; val draw = ourGoals == oppGoals
        var others = listOf<Result>()
        var ourRes: Result? = null
        val label = weekLabel()

        when (w.kind) {
            WeekKind.LEAGUE -> {
                ourRes = if (home) Result(Teams.OURS, o.id, ourGoals, oppGoals) else Result(o.id, Teams.OURS, oppGoals, ourGoals)
                x.boostTeam = setup.thirdParty
                others = liveOthers ?: fixtures()[w.leagueRound - 1].filter { it.home != Teams.OURS && it.away != Teams.OURS }.map { simulate(it) }
                x.boostTeam = -1
                liveOthers = null; lastLeague = ourRes
                applyResult(ourRes); others.forEach { applyResult(it) }
                val before = inPlayoffs()
                afterRound(w.leagueRound)
                if (!before && inPlayoffs()) { notes += byeNotes; byeNotes.clear() }
                scorers.forEach { n -> addGoal(n, Teams.OURS); squad.firstOrNull { it.name == n }?.let { it.goals++ } }
                oppScorers.forEach { addGoal(it, o.id) }
                if (win) rel(o.id, if (o.bigness >= 2) -5 else -3) else if (!draw) rel(o.id, 2)
            }
            WeekKind.CUP, WeekKind.EURO -> {
                val knockout = !(w.kind == WeekKind.EURO && w.stage in 2..9)
                if (knockout && w.leg == 1) {
                    // Πρώτος αγώνας: τίποτα δεν κρίνεται ακόμα
                    tieFor(w).let { it.opp = o.id; it.firstHome = home; it.us = ourGoals; it.them = oppGoals }
                    if (w.kind == WeekKind.CUP) cupLeg = 2 else euroLeg = 2
                    extra = "Πρώτος αγώνας: $ourGoals-$oppGoals. Όλα κρίνονται στη ρεβάνς."
                    if (w.kind == WeekKind.EURO && w.stage >= 10) euroSeasonPts += if (ourGoals > oppGoals) 2 else if (ourGoals == oppGoals) 1 else 0
                } else {
                val aggUs = ourGoals + (if (w.leg == 2) tieFor(w).us else 0)
                val aggThem = oppGoals + (if (w.leg == 2) tieFor(w).them else 0)
                if (knockout) {
                    win = aggUs > aggThem
                    if (w.leg == 2) extra = "Σύνολο: $aggUs-$aggThem."
                    if (aggUs == aggThem) {
                        win = when (setup.koResult) { 1 -> true; -1 -> false; else -> { val (s1, s2) = matchStrengths(); rnd.nextFloat() < 0.5f + (s1 - s2) / 200f } }
                        extra = (extra + " " + (if (win) "Πρόκριση στα πέναλτι" else "Αποκλεισμός στα πέναλτι") + (if (setup.pens.isNotEmpty()) " (${setup.pens})" else "") + (if (win) "!" else "...")).trim()
                    } else if (setup.etPlayed) extra = (extra + " Κρίθηκε στην παράταση.").trim()
                    if (w.kind == WeekKind.CUP) cupLeg = 1 else euroLeg = 1
                    tieFor(w).opp = -1
                }
                if (w.kind == WeekKind.CUP) {
                    if (win) {
                        val prize = listOf(40_000, 80_000, 150_000, 400_000)[w.stage]
                        money += prize; lines += "Έπαθλο κυπέλλου" to prize
                        if (w.stage == 3) {
                            cups++; cupAlive = false; cupWonThisSeason = true; extra = (extra + " ΚΥΠΕΛΛΟΥΧΟΣ!").trim()
                            notes += "Ο Πουθεναϊκός σήκωσε το κύπελλο! Ο κυπελλούχος παίρνει θέση στο Ευρωπαϊκό Κύπελλο."
                            trophiesNow += trophyRewards("cup", "ΚΥΠΕΛΛΟΥΧΟΣ ΕΛΛΑΔΑΣ", "ΤΟ ΚΥΠΕΛΛΟ ΣΤΗΝ ΑΝΩ ΨΑΡΟΚΟΣΤΕΝΑ!", listOf("Έπαθλο τελικού" to prize), 250_000, 15, 15, lines)
                        }
                        else cupNext = w.stage + 1
                    } else cupAlive = false
                } else {
                    val c = euroComp
                    if (w.stage in 2..9) {
                        if (w.stage == 2) { money += c.join; lines += "Συμμετοχή: ${c.short}" to c.join }
                        if (win) { euroPts += 3; euroSeasonPts += 2; money += c.win; lines += "Έπαθλο νίκης" to c.win }
                        else if (draw) { euroPts += 1; euroSeasonPts += 1; money += c.win / 2; lines += "Έπαθλο ισοπαλίας" to c.win / 2 }
                        if (w.stage == 9) {
                            euroRank = if (euroTable.isNotEmpty()) { playEuroRound(o.id, ourGoals, oppGoals); euroRankNow() } else ((40 - euroPts * 2.1f).roundToInt()).coerceIn(1, 36)
                            when {
                                euroRank <= 8 -> { euroNext = 11; notes += "Τερματίσατε ${euroRank}οι στη φάση πρωταθλήματος: απευθείας στους 16!" }
                                euroRank <= 24 -> { euroNext = 10; notes += "Τερματίσατε ${euroRank}οι στη φάση πρωταθλήματος: play-off." }
                                else -> { euroAlive = false; notes += "Τερματίσατε ${euroRank}οι στη φάση πρωταθλήματος. Αποκλεισμός." }
                            }
                            bestEuro = "${c.short}: φάση πρωταθλήματος"
                        } else euroNext = w.stage + 1
                    } else {
                        if (win) {
                            euroSeasonPts += 2
                            if (w.stage == 14) {
                                money += c.trophy; lines += "ΤΡΟΠΑΙΟ: ${c.short}" to c.trophy
                                trophiesNow += trophyRewards("euro", "ΚΑΤΑΚΤΗΣΗ: ${c.title}", "Ο ΠΟΥΘΕΝΑΪΚΟΣ ΒΑΣΙΛΙΑΣ ΤΗΣ ΕΥΡΩΠΗΣ!", listOf("Έπαθλο κατάκτησης" to c.trophy), 1_000_000, 30, 25, lines)
                                euroAlive = false; extra = (extra + " ΚΑΤΑΚΤΗΣΑΜΕ ΤΗΝ ΕΥΡΩΠΗ!").trim(); bestEuro = "ΚΑΤΑΚΤΗΣΗ: ${c.title}"
                            } else {
                                if (w.stage >= 10) { money += c.advance; lines += "Πρόκριση: ${Stages.euro(w.stage)}" to c.advance; euroSeasonPts += 1 }
                                euroNext = if (w.stage == 1) 2 else w.stage + 1
                                if (w.stage >= 11) bestEuro = "${c.short}: ${Stages.euro(w.stage + 1)}"
                            }
                        } else {
                            euroAlive = false
                            if (w.stage <= 1 && c == EuroComp.CL) {
                                // Ο ηττημένος των προκριματικών του Πρωταθλητριών πέφτει στο Ευρωπαϊκό
                                euroComp = EuroComp.EL; euroAlive = true; euroNext = 2
                                notes += "Αποκλεισμός από τα προκριματικά. Παρηγοριά: συνεχίζουμε στο Ευρωπαϊκό Κύπελλο."
                            }
                        }
                    }
                }
                }
            }
        }

        if (w.kind == WeekKind.LEAGUE && w.leagueRound == 16) notes += checkPromises()
        x.afterMatch(ourGoals, oppGoals, facts, others, lines, notes)

        // Ο παίκτης που επέβαλε ο πρόεδρος: κρίνεται από το αποτέλεσμα.
        if (setup.forcedName.isNotEmpty() && setup.forcedMode > 0) {
            val fn = setup.forcedName
            val hero = scorers.contains(fn) || motm == fn
            when {
                hero -> { fans = min(100, fans + 5); coachMood = min(100, coachMood + 4); notes += "Ο $fn, που τον έβαλες εσύ, ${if (scorers.contains(fn)) "σκόραρε" else "ήταν ο καλύτερος του αγώνα"}! Στα καφενεία λένε ότι ο πρόεδρος «ξέρει από μπάλα»." }
                !win && !draw -> { fans = max(0, fans - 4); coachMood = max(0, coachMood - 4); notes += "Οι οπαδοί φωνάζουν ότι ο πρόεδρος «κάνει τον προπονητή». Ο $fn έπαιξε και χάσαμε. Το θυμούνται όλοι." }
                else -> notes += "Ο $fn έπαιξε, όπως ζήτησες. Ούτε καλός ούτε κακός. Ο προπονητής κρατάει σημειώσεις."
            }
        }
        coachMood = (coachMood + (if (win) 3 else if (draw) 1 else -2) + (60 - coachMood) / 10).coerceIn(0, 100)
        if (coachTrait == 0 && coachMood < 12 && !win && coachName != "Βοηθός προπονητή" && rnd.nextFloat() < 0.4f) {
            notes += "Ο ${coachName} παραιτήθηκε: «Δεν μπορώ να δουλέψω έτσι.» Αναλαμβάνει ο βοηθός."
            coach = 50; coachName = "Βοηθός προπονητή"; coachTrait = 1; coachMood = 60
        }

        // Ευρώπη: ζωντανή βαθμολογία της φάσης πρωταθλήματος.
        if (w.kind == WeekKind.EURO && w.stage in 2..8 && euroTable.isNotEmpty()) playEuroRound(o.id, ourGoals, oppGoals)

        // Εισπράξεις αγώνα
        if (home && !setup.neutral) {
            if (closedDoors > 0) {
                closedDoors--; notes += "Αγώνας κεκλεισμένων των θυρών. Μηδέν εισιτήρια."
            } else {
                val att = attendance()
                var rev = att * setup.ticketPrice
                if (freeEntry) { rev = 0; fans = min(100, fans + 4); freeEntry = false; notes += "Είσοδος δωρεάν, όπως υποσχέθηκες. Γεμάτη κερκίδα, άδειο ταμείο." }
                if (exiled()) { rev = (rev * 0.3f).toInt(); notes += "Το γήπεδο δεν περνάει τις ευρωπαϊκές προδιαγραφές. Παίξαμε «εξορία» σε άλλη πόλη και χάσαμε τα περισσότερα έσοδα." }
                if (temperament == Temperament.FOLKSY) rev = (rev * 0.9f).toInt()
                money += rev; lines += "Εισιτήρια ($att θεατές)" to rev
                val merch = (when (fanState()) { 2 -> 15_000; 1 -> 6_000; else -> 1_000 } * (1 + stadium / 2) * (1f + fac[3] * 0.45f)).toInt()
                money += merch; lines += "Φανέλες και κασκόλ" to merch
                if (fac[1] > 0) { val tv = fac[1] * 7_000; money += tv; lines += "Τηλεοπτικά βραδινού αγώνα" to tv }
                if (fac[2] > 0) { val vip = fac[2] * 11_000; money += vip; lines += "Διαρκή VIP" to vip }
                if (fac[5] >= 2 && rnd.nextFloat() < 0.06f * fac[5]) {
                    val f = fine(25_000 * fac[5]); money -= f; lines += "Πρόστιμο για τα αποδυτήρια" to -f; heat += 2
                    notes += "Ο παρατηρητής του αγώνα κατέγραψε «απαράδεκτες συνθήκες στα αποδυτήρια των φιλοξενούμενων». Πρόστιμο."
                }
                if (setup.ticketPrice >= 25 && w.kind != WeekKind.EURO) fans -= 3
            }
        } else if (setup.travel.cost > 0) {
            money -= setup.travel.cost; lines += "Ταξίδι (${setup.travel.label})" to -setup.travel.cost
        }
        if (win && setup.winBonus > 0) { money -= setup.winBonus; lines += "Πριμ νίκης" to -setup.winBonus }
        if (win && halftimePrim > 0) { money -= halftimePrim; lines += "Πριμ ημιχρόνου" to -halftimePrim }

        // Εγκατάλειψη αγώνα
        if (abandoned) {
            val f = fine(100_000); money -= f; lines += "Πρόστιμο για επεισόδια" to -f
            closedDoors += 2; heat += 5
            notes += "Ο αγώνας διακόπηκε οριστικά. Χάνεται 0-3, πρόστιμο και 2 αγώνες κεκλεισμένων των θυρών."
        }

        // Οπαδοί και ηθικό
        val big = o.bigness >= 2
        when {
            win -> { fans += ((if (big) 14 else 8) * temperament.fanGainMult).roundToInt(); morale += 6 }
            draw -> fans -= 1
            else -> { fans -= ((if (home) 8 else 5) * temperament.fanLossMult).roundToInt(); morale -= 6 }
        }
        if (setup.friendFavor) morale -= 8
        if (temperament == Temperament.PARANOID) morale -= 1
        if (!win && !draw && home && fanState() == 0 && closedDoors == 0) {
            val dmg = roundK(30_000f + rnd.nextFloat() * 50_000f)
            money -= dmg; lines += "Ζημιές από τους οπαδούς" to -dmg
            notes += "Οι οπαδοί, στο κόκκινο, έσπασαν καθίσματα και την πόρτα των αποδυτηρίων."
        }
        morale += (50 - morale) / 5; fans += (48 - fans) / 6
        fans = fans.coerceIn(0, 100); morale = morale.coerceIn(0, 100)

        // Διαρροές
        if (setup.leak) {
            heat += 7; notes += "Κάτι διέρρευσε στον Τύπο. Η θερμοκρασία ανεβαίνει."
            if (heat >= 60) addCase("Στημένο παιχνίδι", heat - 20)
        }
        if (sponsor == Sponsor.SHADY) heat += 2

        if (temperament == Temperament.CRAZY && rnd.nextFloat() < 0.12f) {
            val fi = fine(15_000); money -= fi; lines += "Πρόστιμο για δηλώσεις" to -fi
            notes += "Στη μικτή ζώνη είπες ότι «το πρωτάθλημα το κανονίζουν από τα γραφεία». Πρόστιμο ${eur(fi)}."
        }

        // Δάνεια
        if (sharkLeft > 0) {
            val pay = min(sharkWeekly, sharkLeft)
            if (money >= pay) { money -= pay; sharkLeft -= pay; lines += "Δόση τοκογλύφου" to -pay; if (sharkLeft == 0) notes += "Ξεπλήρωσες τον Τοκογλύφο. Σου έστειλε ένα κουτί γλυκά." }
            else {
                sharkMissed++
                if (sharkMissed >= 2) over = GameOver("Ο Τοκογλύφος", "ΜΥΣΤΗΡΙΟ ΣΤΟΝ ΚΑΜΠΟ: ΑΓΝΟΕΙΤΑΙ Ο ΠΡΟΕΔΡΟΣ", "Η δεύτερη χαμένη δόση ήταν και η τελευταία. Οι άνθρωποι του Τοκογλύφου σε πήραν «για μια βόλτα». Βρέθηκες μήνες μετά, να βόσκεις πρόβατα σε ένα νησάκι χωρίς σήμα. Τουλάχιστον ηρέμησες.")
                else { sharkLeft = (sharkLeft * 1.2f).toInt(); val v = roundK(40_000f); money -= v; lines += "«Επίσκεψη» του Τοκογλύφου" to -v; notes += "ΧΑΣΕΣ ΔΟΣΗ! Οι άνθρωποι του Τοκογλύφου έσπασαν το γραφείο σου και ανέβασαν το χρέος 20%. Την επόμενη φορά δεν θα είναι τόσο ευγενικοί." }
            }
        }
        if (bankLeft > 0) { val pay = min(bankWeekly, bankLeft); money -= pay; bankLeft -= pay; lines += "Δόση τράπεζας" to -pay }

        // Μήνας
        weeksThisSeason++
        if (over == null && weeksThisSeason % 4 == 0) {
            val wg = wages()
            val pos = position()
            val tv = when { pos <= 4 -> 70_000; pos <= 10 -> 45_000; else -> 30_000 }
            val inc = (profession.monthly * difficulty.income).toInt()
            if (Daily.on) { money += daily.monthly(inc, lines, notes) + tv - wg }
            else { money += inc + tv - wg; lines += "Εισόδημα προέδρου" to inc }
            lines += "Τηλεοπτικά" to tv
            lines += "Μισθοί" to -wg
            if (facUpkeep() > 0) { val up = facUpkeep() * 4; money -= up; lines += "Συντήρηση εγκαταστάσεων" to -up }
            staff.monthly(lines, notes)
            if (x.academyUpkeep() > 0) { val up = x.academyUpkeep() * 4; money -= up; lines += "Ακαδημία" to -up }
            if (sponsor != Sponsor.NONE) {
                if (sponsor == Sponsor.COOP && rnd.nextFloat() < 0.25f) notes += "Δεν βγήκαν οι επιδοτήσεις. Ο συνεταιρισμός δεν πλήρωσε αυτόν τον μήνα."
                else { val sp = sponsor.perSeason / 9; money += sp; lines += "Χορηγός" to sp }
            }
            if (money < 0) {
                negMonths++
                notes += if (negMonths >= 2) "Δεύτερος μήνας με αρνητικό ταμείο." else "ΠΡΟΣΟΧΗ: το ταμείο είναι αρνητικό. Αν μείνει έτσι και τον επόμενο μήνα, η ομοσπονδία κόβει την άδεια."
                if (negMonths >= 2) over = GameOver("Χρεοκοπία", "ΤΕΛΟΣ ΕΠΟΧΗΣ: ΛΟΥΚΕΤΟ ΣΤΟΝ ΠΟΥΘΕΝΑΪΚΟ", "Η ομοσπονδία δεν έδωσε άδεια συμμετοχής. Οι παίκτες πήραν τα παπούτσια τους και η «Πουθενά Αρίνα» έγινε ξανά χωράφι.")
            } else negMonths = 0
        }

        // Θερμοκρασία (ο πρόεδρος της ομοσπονδίας είναι πιο «εκτεθειμένος»)
        heat = max(0, heat - ((if (fedPresident) 2 else 4) + difficulty.heatDecay).coerceAtLeast(1))
        if (over == null && heat >= 100) {
            prosecutions++
            if (prosecutions >= 3) over = GameOver("Φυλακή", "ΧΕΙΡΟΠΕΔΕΣ ΣΤΟΝ ΠΡΟΕΔΡΟ!", "Τρίτη δίωξη μέσα στη σεζόν. Ο εισαγγελέας ήρθε με τρία περιπολικά στην «Πουθενά Αρίνα». Η καριέρα σου συνεχίζεται... στη φυλακή.")
            else {
                pendingCourt = CourtCase("Εγκληματική οργάνωση στο ποδόσφαιρο", 70, true)
                notes += "ΔΙΩΞΗ! Ο εισαγγελέας σε παραπέμπει σε δίκη για «εγκληματική οργάνωση». Αν σε καταδικάσουν, πας φυλακή. Τρίτη δίωξη στη σεζόν σημαίνει φυλακή χωρίς δίκη."
                heat = 55
            }
        } else if (heat >= 60 && rnd.nextFloat() < (heat - 50) / 120f && pendingCourt == null) {
            addCase("Οικονομικός έλεγχος και παράγκα", heat - 15)
            notes += "ΕΡΕΥΝΑ! Η επιτροπή ηθικής σε παραπέμπει στα δικαστήρια."
            heat = max(0, heat - 15)
        }

        // Κερκίδα στο κόκκινο
        if (fans < 15) redStreak++ else redStreak = 0
        if (redStreak in listOf(5, 8)) notes += "Οι οπαδοί είναι έξαλλοι εδώ και $redStreak εβδομάδες. Στις 10, σε διώχνουν. Πλήρωσε τους αρχηγούς ή φέρε νίκες."
        if (over == null && redStreak >= 10) over = GameOver("Οι οπαδοί", "Η ΚΕΡΚΙΔΑ ΑΠΟΦΑΣΙΣΕ: «ΠΡΟΕΔΡΕ, ΦΥΓΕ!»", "Δέκα εβδομάδες με την κερκίδα έξαλλη. Οι οπαδοί έκλεισαν με τρακτέρ την είσοδο του γραφείου σου. Παραιτήθηκες «για προσωπικούς λόγους».")

        val headlines = Newspaper.make(this, ourGoals, oppGoals, scorers, extra)
        val posts = Social.posts(this, ourGoals, oppGoals, scorers)

        // Τέλος σεζόν
        var se: SeasonEnd? = null
        val last = weekIdx >= schedule().size - 1 || schedule().drop(weekIdx + 1).none { it.kind == WeekKind.LEAGUE && weHaveMatch(it.leagueRound) }
        if (over == null && last) {
            // Οι αγωνιστικές με ρεπό στο τέλος παίζονται πριν κλείσει η σεζόν.
            schedule().drop(weekIdx + 1).filter { it.kind == WeekKind.LEAGUE }.forEach { playByeRound(it.leagueRound) }
            byeNotes.clear()
        }
        if (over == null && last) {
            val r = endSeason()
            se = r.first; over = r.second
        }

        // Στημένο με εγγυήσεις: τα υπόλοιπα πληρώνονται μόνο μετά τη νίκη.
        if (setup.fixDeferred > 0 && ourGoals > oppGoals) { money -= setup.fixDeferred; lines += "Στημένο (υπόλοιπο συμφωνίας)" to -setup.fixDeferred; setup.fixDeferred = 0 }

        // Συνέντευξη (μετά το τέλος σεζόν, ώστε να ξέρει και για τίτλο)
        weeksSinceInterview++
        val wantsInterview = big || o.id == Teams.DERBY || setup.refReported || setup.leak || w.kind != WeekKind.LEAGUE && w.stage >= 2 || weeksSinceInterview >= 4 || trophiesNow.isNotEmpty()
        val interview = if (over == null && (wantsInterview || facts.penalty >= 0 || facts.ourReds.isNotEmpty() || setup.forcedMode > 0 || rnd.nextFloat() < 0.4f)) { weeksSinceInterview = 0; Talk.interview(this, ourGoals, oppGoals, scorers, motm, facts) } else null

        moneyHist += money; if (moneyHist.size > 80) moneyHist.removeAt(0)
        if (win && o.bigness >= 2) events += "beat_big"
        if (scorers.contains("Φ. Σαπάκης")) events += "sapakis"
        if (ourGoals - oppGoals >= 5) events += "thrash"
        if (w.kind == WeekKind.EURO && win) events += "euro_win"
        if (extra.contains("ΚΥΠΕΛΛΟΥΧΟΣ")) events += "cup"
        if (extra.contains("ΚΑΤΑΚΤΗΣΑΜΕ")) events += "euro_trophy"
        if (abandoned) events += "abandoned"
        val snap = table().map { it.copy() }
        val report = RoundReport(label, w.kind, o.name, home, ourGoals, oppGoals, extra, headlines, posts, others, ourRes,
            notes + weekNotes, lines, se, over, snap, interview, motm, trophiesNow.toList())
        trophiesNow.clear()
        if (over == null) {
            if (se != null) { season++; seasonSeed = rnd.nextInt(1, 1_000_000); beginSeason() }
            else { weekIdx++; skipToPlayable(); startWeek(); if (Daily.on) daily.pendingReport = daily.morning() }
        }
        return report
    }

    fun attendance(): Int {
        val o = opp()
        var f = 0.30f + fans / 200f
        f += when { week().kind == WeekKind.EURO -> 0.5f; o.bigness >= 2 -> 0.30f; o.id == Teams.DERBY -> 0.25f; o.bigness == 1 -> 0.12f; week().kind == WeekKind.CUP -> 0.1f; else -> 0f }
        f -= setup.ticketPrice / (if (week().kind == WeekKind.EURO) 140f else 70f)
        return (capacity() * f.coerceIn(0.08f, 1f)).roundToInt()
    }

    private fun simulate(fx: Fixture): Result {
        val h = teams[fx.home].strength + 4f + (if (fx.home == x.boostTeam) 7f else 0f); val a = teams[fx.away].strength.toFloat() + (if (fx.away == x.boostTeam) 7f else 0f)
        val lh = min(4f, 1.3f * exp((h - a) / 26f)); val la = min(4f, 1.3f * exp((a - h) / 26f))
        val res = Result(fx.home, fx.away, poisson(lh), poisson(la))
        if (Teams.real) {
            repeat(res.hg) { pickFrom(rosters[fx.home])?.let { addGoal(it.name, fx.home) } }
            repeat(res.ag) { pickFrom(rosters[fx.away])?.let { addGoal(it.name, fx.away) } }
        }
        return res
    }

    private fun poisson(l: Float): Int {
        val lim = exp(-l.toDouble()); var k = 0; var p = 1.0
        do { k++; p *= rnd.nextDouble() } while (p > lim)
        return k - 1
    }

    private fun applyResult(r: Result) {
        val h = teams[r.home]; val a = teams[r.away]
        h.gf += r.hg; h.ga += r.ag; a.gf += r.ag; a.ga += r.hg
        when {
            r.hg > r.ag -> { h.w++; h.pts += 3; a.l++; h.addForm('Ν'); a.addForm('Η') }
            r.hg < r.ag -> { a.w++; a.pts += 3; h.l++; a.addForm('Ν'); h.addForm('Η') }
            else -> { h.d++; a.d++; h.pts++; a.pts++; h.addForm('Ι'); a.addForm('Ι') }
        }
    }

    private fun spots(): Int = when { coefficient >= 30f -> 5; coefficient >= 24f -> 4; else -> 3 }

    private fun endSeason(): Pair<SeasonEnd, GameOver?> {
        val pos = position()
        val lines = mutableListOf<String>()
        val prize = when (pos) {
            1 -> 1_500_000; 2 -> 700_000; 3 -> 550_000; 4 -> 420_000; 5 -> 320_000
            in 6..10 -> 150_000; in 11 until Teams.N - 1 -> 80_000; else -> 0
        }
        money += prize
        val champ = pos == 1
        when {
            promise == "title" && !champ -> { fans = max(0, fans - 15); lines += "Είχες υποσχεθεί τίτλο. Δεν ήρθε. Οι οπαδοί δεν το ξεχνούν." }
            promise == "title" && champ -> { fans = min(100, fans + 10); lines += "Υποσχέθηκες τίτλο και τον έφερες. Θρύλος." }
            promise == "stay" && pos >= Teams.N - 1 -> { fans = max(0, fans - 10); lines += "Είχες εγγυηθεί την παραμονή." }
            promise == "europe" && euroRank > 24 -> { fans = max(0, fans - 6); lines += "Η πρόκριση στην Ευρώπη που υποσχέθηκες δεν ήρθε." }
        }
        promise = ""
        if (champ) {
            titles++; events += "title"
            trophiesNow += trophyRewards("title", "ΠΡΩΤΑΘΛΗΤΗΣ ΕΛΛΑΔΑΣ", "ΠΡΩΤΑΘΛΗΤΗΣ! Ο ΚΑΜΠΟΣ ΣΤΗΝ ΚΟΡΥΦΗ!", listOf("Έπαθλο πρωταθλητή" to prize), 400_000, 20, 20, null)
        }
        history += SeasonRecord(season, pos, cupWonThisSeason, bestEuroThisSeason(), money)

        // Βαθμολογία χώρας
        coefficient = coefficient * 0.8f + euroSeasonPts * 0.6f + rnd.nextInt(5, 11)
        val sp = spots()
        lines += "Βαθμολογία χώρας: ${"%.1f".format(coefficient)} · θέσεις στην Ευρώπη: $sp"

        // Ευρώπη την επόμενη σεζόν
        val (comp, qual) = when {
            pos == 1 -> EuroComp.CL to (sp < 5)
            pos == 2 -> EuroComp.CL to true
            pos == 3 -> (if (sp >= 4) EuroComp.EL else EuroComp.ECL) to (sp < 5)
            pos <= sp -> EuroComp.ECL to true
            else -> EuroComp.NONE to false
        }
        nextEuro = comp; nextEuroQual = qual
        if (cupWonThisSeason && nextEuro != EuroComp.CL) { nextEuro = EuroComp.EL; nextEuroQual = sp < 5 }
        if (nextEuro != EuroComp.NONE) lines += "Του χρόνου: ${nextEuro.title}${if (nextEuroQual) " (από τα προκριματικά)" else ""}"

        var over: GameOver? = null
        // Υποβιβασμός
        if (pos >= Teams.N - 1) {
            relegations++
            if (relegations >= 2) over = GameOver("Υποβιβασμός", "ΠΙΣΩ ΣΤΑ ΧΩΡΑΦΙΑ!", "Δεύτερος υποβιβασμός. Αυτή τη φορά ούτε «αναδιάρθρωση» δεν σε σώζει. Οι οπαδοί σε περιμένουν έξω από το σπίτι σου με τρακτέρ.")
            else { pointsPenaltyNext = 6; lines += "Υποβιβαστήκατε... αλλά η ομοσπονδία αποφάσισε «αναδιάρθρωση» του πρωταθλήματος! Μένετε, με -6 βαθμούς την επόμενη σεζόν. Δεύτερη φορά δεν θα υπάρξει." }
        }

        // Εκλογές
        if (over == null && candidate) {
            val v = (1 until Teams.N).count { rnd.nextFloat() < 1f / (1f + exp(-(relations[it] - 10) / 12f)) }
            if (v >= Teams.majority) {
                candidate = false; fedPresident = true
                lines += "ΝΕΟΣ ΤΣΑΡΟΣ ΤΟΥ ΠΟΔΟΣΦΑΙΡΟΥ! Με $v ψήφους στις ${Teams.N - 1}, εκλέγεσαι πρόεδρος της Ομοσπονδίας και κρατάς και την ομάδα. Στον λόγο σου υποσχέθηκες «καθαρό ποδόσφαιρο». Στην αίθουσα δεν κρατιούνταν τα γέλια. Από εδώ και πέρα, εσύ ορίζεις τους διαιτητές."
            }
            else { candidate = false; relAll(-10); lines += "Εκλογές ομοσπονδίας: πήρες μόνο $v ψήφους στις ${Teams.N - 1}. Ηττήθηκες. Δοκίμασε ξανά." }
        }

        // Γήρανση, εξέλιξη, αποχωρήσεις
        val retired = mutableListOf<String>()
        for (p in squad.toList()) {
            if (p.name == "Φ. Σαπάκης") continue
            p.age++
            p.rating = (p.rating + when {
                p.age <= 23 -> rnd.nextInt(1, 7)
                p.age <= 29 -> rnd.nextInt(-2, 4)
                p.age <= 32 -> rnd.nextInt(-4, 2)
                else -> rnd.nextInt(-7, 0)
            }).coerceIn(15, 95)
            if (p.age >= 35 && rnd.nextBoolean() && squad.size > 16) { squad.remove(p); retired += p.name }
        }
        if (retired.isNotEmpty()) lines += "Αποσύρθηκαν: ${retired.joinToString()}. (Ο Σαπάκης δεν αποσύρεται ποτέ.)"
        x.seasonEnd(lines)
        if (Teams.real) ageRosters()
        else teams.forEach { if (it.id != Teams.OURS) it.strength = (Teams.defs[it.id].baseStrength + rnd.nextInt(-3, 4)).coerceIn(40, 92) }

        // Μεγάλη συμμαχία
        if (!alliance && titles >= 2) {
            alliance = true; relAll(-25)
            lines += "Η ΜΕΓΑΛΗ ΣΥΜΜΑΧΙΑ: όλοι οι πρόεδροι ενώθηκαν εναντίον σου. Τα στημένα θα είναι πια σχεδόν αδύνατα. Ο μόνος δρόμος προς τα πάνω: η ομοσπονδία."
        }

        val text = when {
            champ -> "ΠΡΩΤΑΘΛΗΤΗΣ! Η Άνω Ψαροκόστενα δεν έχει κοιμηθεί ακόμα. Έπαθλο ${eur(prize)}."
            pos <= 5 -> "Τερμάτισες ${pos}ος. Έπαθλο ${eur(prize)}."
            pos < Teams.N - 1 -> "Τερμάτισες ${pos}ος. Παραμονή στην κατηγορία και έπαθλο ${eur(prize)}."
            else -> "Τερμάτισες ${pos}ος."
        }
        return SeasonEnd(season, pos, prize, text, champ, lines) to over
    }

    var cupWonThisSeason = false

    fun fine(base: Int): Int = ((if (profession == Profession.LAWYER) base / 2 else base) * difficulty.fineMul * staff.fineMul()).toInt().let { if (it >= 1000) it / 1000 * 1000 else it }

    private fun bestEuroThisSeason(): String = if (euroComp == EuroComp.NONE) "" else if (bestEuro.isNotEmpty()) bestEuro else euroComp.short

    fun careerScore(): Int = titles * 100 + cups * 50 + europe * 30 + season * 10 - totalSold * 2

    companion object {
        fun roundK(v: Float): Int = ((v / 5000f).roundToInt() * 5000).coerceAtLeast(5000)
        fun eur(v: Int): String {
            val neg = v < 0; val s = abs(v).toString()
            val sb = StringBuilder()
            for (i in s.indices) { if (i > 0 && (s.length - i) % 3 == 0) sb.append('.'); sb.append(s[i]) }
            return (if (neg) "-" else "") + sb + " €"
        }
    }
}
