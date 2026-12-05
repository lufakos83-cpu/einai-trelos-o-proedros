package gr.algominds.proedros

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Το «ζωντανό» γήπεδο του αγώνα, κοινό για PC (οριζόντιο) και κινητό (κάθετο).
 *
 * Συντεταγμένες: x κατά μήκος (0 = η δική μας εστία, 1 = η δική τους), y κατά πλάτος (0..1).
 * Η οθόνη του αγώνα λέει ΤΙ γίνεται (επίθεση, σουτ, γκολ). Εδώ αποφασίζεται ΠΩΣ φαίνεται:
 * κινήσεις παικτών, πορεία και ύψος της μπάλας, βουτιά τερματοφύλακα, πανηγυρισμός,
 * επιστροφή στη σέντρα, κερκίδες, καιρός.
 */
class PitchView(private val rnd: Random, private val homeUs: Boolean) {
    private enum class Phase { PLAY, SHOT, CELEBRATE, RESET, PEN }

    private val formation = listOf(
        0.05f to 0.5f,
        0.22f to 0.15f, 0.2f to 0.38f, 0.2f to 0.62f, 0.22f to 0.85f,
        0.42f to 0.12f, 0.4f to 0.38f, 0.4f to 0.62f, 0.42f to 0.88f,
        0.58f to 0.4f, 0.6f to 0.6f,
    )
    /** Θέσεις στη σέντρα: όλοι στο μισό τους, οι δύο επιθετικοί στον κύκλο. */
    private val kickoff = listOf(
        0.05f to 0.5f,
        0.2f to 0.15f, 0.18f to 0.38f, 0.18f to 0.62f, 0.2f to 0.85f,
        0.34f to 0.14f, 0.33f to 0.38f, 0.33f to 0.62f, 0.34f to 0.86f,
        0.47f to 0.44f, 0.49f to 0.56f,
    )
    val us = Array(11) { floatArrayOf(formation[it].first, formation[it].second) }
    val them = Array(11) { floatArrayOf(1f - formation[it].first, formation[it].second) }

    var bx = 0.5f; private set
    var by = 0.5f; private set
    /** Ύψος της μπάλας (0 στο έδαφος). */
    private var bz = 0f
    private var tx = 0.5f; private var ty = 0.5f
    var attackUs = true; private set

    private var phase = Phase.PLAY
    private var pt = 0f
    private var phaseLen = 1f
    // σουτ
    private var sx0 = 0f; private var sy0 = 0f
    private var shotX = 1f; private var shotY = 0.5f
    private var shotOurs = true
    private var shotKind = 0
    private var dive = 0f
    // πανηγυρισμός
    private var celOurs = true
    private var scorer = 9
    private var cornerY = 0.05f
    private var kickoffUs = true
    // εφέ
    private var netShakeUs = 0f
    private var netShakeThem = 0f
    private var postFlash = 0f
    private var postX = 0f; private var postY = 0f
    private val trail = ArrayDeque<FloatArray>()
    /** «Ενθουσιασμός» κερκίδας, 0..1. */
    var crowdHype = 0.3f
    /** Καπνογόνα (σύνθημα, γκολ μας). */
    var flares = 0f
    /** Καιρός: 0 καθαρός, 1 βροχή, 2 χιόνι. Βράδυ με προβολείς ή μέρα. */
    val weather = rnd.nextInt(10).let { if (it < 7) 0 else if (it < 9) 1 else 2 }
    val night = rnd.nextBoolean()
    private val drops = Array(80) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.8f) }
    private val fanSeed = Array(260) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()) }

    // ---------------- Εντολές από την οθόνη ----------------

    /** Κανονικό παιχνίδι: η μπάλα πηγαίνει κάπου στο γήπεδο. */
    fun roam(ours: Boolean, x: Float, y: Float) {
        if (phase != Phase.PLAY) return
        attackUs = ours; tx = x; ty = y
    }

    /** Επίθεση που θα τελειώσει σε σουτ (η οθόνη θα καλέσει shot() μετά). */
    fun build(ours: Boolean, y: Float) {
        if (phase != Phase.PLAY) finishReset()
        attackUs = ours
        tx = if (ours) 0.82f + rnd.nextFloat() * 0.06f else 0.18f - rnd.nextFloat() * 0.06f
        ty = y
        crowdHype = (crowdHype + 0.25f).coerceAtMost(1f)
    }

    /** Σουτ: 0 γκολ, 1 δοκάρι, 2 απόκρουση, 3 άουτ. len: πόσο κρατάει όλη η φάση (για το γκολ, μαζί με πανηγυρισμό και σέντρα). */
    fun shot(ours: Boolean, kind: Int, len: Float) {
        shotOurs = ours; shotKind = kind
        sx0 = bx; sy0 = by
        val gx = if (ours) 1f else 0f
        when (kind) {
            0 -> { shotX = if (ours) 1.015f else -0.015f; shotY = 0.44f + rnd.nextFloat() * 0.12f }
            1 -> { shotX = gx; shotY = if (rnd.nextBoolean()) 0.4f else 0.6f; postX = shotX; postY = shotY }
            2 -> { shotX = if (ours) 0.965f else 0.035f; shotY = 0.42f + rnd.nextFloat() * 0.16f }
            else -> { shotX = if (ours) 1.03f else -0.03f; shotY = if (rnd.nextBoolean()) 0.3f else 0.7f }
        }
        dive = 0f
        phase = Phase.SHOT; pt = 0f; phaseLen = 0.45f
        celLen = len
        crowdHype = 1f
    }
    private var celLen = 3f

    // ---------------- Πέναλτι ----------------
    private var penMode = false
    private var penOurs = true
    private val penTarget = Array(22) { floatArrayOf(0.5f, 0.5f) }

    /** Στήσιμο για εκτέλεση: όλοι στον κύκλο, ο εκτελεστής στην άσπρη βούλα, ο τερματοφύλακας στη γραμμή (δεξιά εστία). */
    fun penaltySetup(oursKick: Boolean) {
        penMode = true; penOurs = oursKick
        for (i in 0 until 11) {
            penTarget[i][0] = 0.47f; penTarget[i][1] = 0.3f + i * 0.04f
            penTarget[11 + i][0] = 0.53f; penTarget[11 + i][1] = 0.3f + i * 0.04f
        }
        // εκτελεστής
        val k = if (oursKick) 9 else 11 + 9
        penTarget[k][0] = 0.865f; penTarget[k][1] = 0.5f
        // τερματοφύλακας της άλλης ομάδας στη δεξιά εστία, ο δικός της στη ζώνη του κέντρου
        val gk = if (oursKick) 11 else 0
        penTarget[gk][0] = 0.985f; penTarget[gk][1] = 0.5f
        val other = if (oursKick) 0 else 11
        penTarget[other][0] = 0.6f; penTarget[other][1] = 0.82f
        bx = 0.885f; by = 0.5f; bz = 0f
        phase = Phase.PEN; pt = 0f
    }

    /** Η εκτέλεση: 0 γκολ, 1 απόκρουση, 2 δοκάρι, 3 άουτ. Πάντα προς τη δεξιά εστία. */
    fun penShot(kind: Int) {
        shotOurs = true; shotKind = kind
        sx0 = 0.885f; sy0 = 0.5f
        shotY = when (kind) { 0 -> if (rnd.nextBoolean()) 0.43f else 0.57f; 1 -> 0.42f + rnd.nextFloat() * 0.16f; 2 -> if (rnd.nextBoolean()) 0.4f else 0.6f; else -> if (rnd.nextBoolean()) 0.36f else 0.64f }
        shotX = when (kind) { 0 -> 1.015f; 1 -> 0.975f; 2 -> 1f; else -> 1.04f }
        if (kind == 2) { postX = shotX; postY = shotY }
        phase = Phase.SHOT; pt = 0f; phaseLen = 0.4f
        crowdHype = 1f
    }

    /** Ημίχρονο, τέλος: όλοι στις θέσεις τους. */
    fun reset(kickUs: Boolean = true) {
        penMode = false
        kickoffUs = kickUs
        phase = Phase.RESET; pt = 0f; phaseLen = 1.2f
    }

    // ---------------- Ενημέρωση ----------------

    fun update(dt: Float, buildLen: Float = 1f) {
        pt += dt
        netShakeUs = (netShakeUs - dt * 1.5f).coerceAtLeast(0f)
        netShakeThem = (netShakeThem - dt * 1.5f).coerceAtLeast(0f)
        postFlash = (postFlash - dt * 2f).coerceAtLeast(0f)
        flares = (flares - dt * 0.12f).coerceAtLeast(0f)
        crowdHype += (0.3f - crowdHype) * min(1f, dt * 0.6f)
        when (phase) {
            Phase.PLAY -> play(dt, 2.5f / buildLen.coerceAtLeast(0.4f) * (if (abs(tx - 0.5f) > 0.3f) 1.2f else 1f))
            Phase.SHOT -> shotStep()
            Phase.CELEBRATE -> celebrate(dt)
            Phase.RESET -> resetStep(dt)
            Phase.PEN -> penStep(dt)
        }
        // ίχνος μπάλας όταν τρέχει
        trail.addLast(floatArrayOf(bx, by, bz))
        while (trail.size > 9) trail.removeFirst()
        for (d in drops) { d[1] -= dt * (if (weather == 2) 0.12f else 1.4f) * d[2]; d[0] += dt * (if (weather == 2) 0.03f * sin(pt + d[2] * 9f) else 0.08f); if (d[1] < 0f) { d[1] = 1f; d[0] = rnd.nextFloat() } }
    }

    private fun play(dt: Float, speed: Float) {
        val k = min(1f, dt * speed)
        bx += (tx - bx) * k; by += (ty - by) * k
        bz += (0f - bz) * k
        moveTeams(k, formation, chase = true)
    }

    private fun penStep(dt: Float) {
        val k = min(1f, dt * 4f)
        for (i in 0 until 11) {
            us[i][0] += (penTarget[i][0] - us[i][0]) * k; us[i][1] += (penTarget[i][1] - us[i][1]) * k
            them[i][0] += (penTarget[11 + i][0] - them[i][0]) * k; them[i][1] += (penTarget[11 + i][1] - them[i][1]) * k
        }
    }

    private fun shotStep() {
        val p = (pt / phaseLen).coerceAtMost(1f)
        val e = 1f - (1f - p) * (1f - p)
        bx = sx0 + (shotX - sx0) * e; by = sy0 + (shotY - sy0) * e
        bz = sin(p * PI.toFloat()) * (if (shotKind == 3) 0.7f else 0.45f)
        // ο τερματοφύλακας βουτάει προς την μπάλα
        dive = min(1f, p * 1.6f)
        val keeper = if (penMode) (if (penOurs) them[0] else us[0]) else if (shotOurs) them[0] else us[0]
        val ky = 0.5f + (shotY - 0.5f) * dive * (if (shotKind == 0) 0.7f else 1f)
        keeper[1] = ky
        if (p >= 1f && penMode) {
            if (shotKind == 0) netShakeThem = 1f
            if (shotKind == 2) postFlash = 1f
            if (shotKind == 0 && penOurs) flares = 1f
            phase = Phase.PEN; pt = 0f
            return
        }
        if (p >= 1f) {
            when (shotKind) {
                0 -> {
                    if (shotOurs) netShakeThem = 1f else netShakeUs = 1f
                    celOurs = shotOurs
                    val team = if (shotOurs) us else them
                    scorer = (9 until 11).minByOrNull { dist(team[it], sx0, sy0) } ?: 9
                    cornerY = if (shotY < 0.5f) 0.05f else 0.95f
                    if (shotOurs) flares = 1f
                    phase = Phase.CELEBRATE; pt = 0f; phaseLen = celLen * 0.55f
                }
                1 -> { postFlash = 1f; tx = if (shotOurs) 0.8f else 0.2f; ty = 0.5f + (shotY - 0.5f) * 0.6f; phase = Phase.PLAY; pt = 0f }
                2 -> { tx = if (shotOurs) 0.62f else 0.38f; ty = 0.3f + rnd.nextFloat() * 0.4f; attackUs = !shotOurs; phase = Phase.PLAY; pt = 0f }
                else -> { tx = if (shotOurs) 0.95f else 0.05f; ty = 0.5f; attackUs = !shotOurs; phase = Phase.PLAY; pt = 0f }
            }
        }
    }

    private fun celebrate(dt: Float) {
        val k = min(1f, dt * 3f)
        val team = if (celOurs) us else them
        val other = if (celOurs) them else us
        val cx = if (celOurs) 0.96f else 0.04f
        // ο σκόρερ τρέχει στο κόρνερ, οι υπόλοιποι πάνε πάνω του
        team[scorer][0] += (cx - team[scorer][0]) * k; team[scorer][1] += (cornerY - team[scorer][1]) * k
        for (i in 1 until 11) if (i != scorer) {
            val ang = i * 0.9f + pt * 2f
            val r = 0.035f + (i % 3) * 0.015f
            team[i][0] += (team[scorer][0] - (if (celOurs) 1 else -1) * (0.04f + r) + cos(ang) * 0.01f - team[i][0]) * k * 0.6f
            team[i][1] += (team[scorer][1] + sin(ang) * r * (if (cornerY < 0.5f) 1f else -1f) + (if (cornerY < 0.5f) 0.04f else -0.04f) - team[i][1]) * k * 0.6f
        }
        // οι άλλοι γυρίζουν σκυφτοί στο μισό τους
        for (i in 0 until 11) {
            val (fx, fy) = kickoff[i]
            val gx = if (celOurs) 1f - fx else fx
            other[i][0] += (gx - other[i][0]) * k * 0.25f; other[i][1] += (fy - other[i][1]) * k * 0.25f
        }
        bz += (0f - bz) * k
        if (pt >= phaseLen) { kickoffUs = !celOurs; phase = Phase.RESET; pt = 0f; phaseLen = celLen * 0.45f }
    }

    private fun resetStep(dt: Float) {
        val k = min(1f, dt * 3.2f)
        // η μπάλα επιστρέφει στη σέντρα
        bx += (0.5f - bx) * k; by += (0.5f - by) * k; bz += (0f - bz) * k
        for (i in 0 until 11) {
            val (fx, fy) = kickoff[i]
            us[i][0] += (fx - us[i][0]) * k; us[i][1] += (fy - us[i][1]) * k
            them[i][0] += (1f - fx - them[i][0]) * k; them[i][1] += (fy - them[i][1]) * k
        }
        if (pt >= phaseLen) finishReset()
    }

    private fun finishReset() {
        bx = 0.5f; by = 0.5f; bz = 0f
        attackUs = kickoffUs
        // η σέντρα: πάσα πίσω
        tx = if (kickoffUs) 0.4f else 0.6f; ty = 0.5f + (rnd.nextFloat() - 0.5f) * 0.3f
        phase = Phase.PLAY; pt = 0f
    }

    private fun moveTeams(k: Float, base: List<Pair<Float, Float>>, chase: Boolean) {
        val t = pt + 100f
        for (i in 0 until 11) {
            val (fx, fy) = base[i]
            val gk = i == 0
            val shift = if (gk) 0.04f else 0.32f
            val pull = if (gk) 0.1f else 0.22f
            var ux = fx + (bx - 0.5f) * shift + (if (attackUs) 0.06f else -0.03f)
            var uy = fy + (by - fy) * pull + sin(t * 1.3f + i) * 0.012f
            var ox = 1f - fx + (bx - 0.5f) * shift + (if (attackUs) 0.03f else -0.06f)
            var oy = fy + (by - fy) * pull + cos(t * 1.1f + i * 1.7f) * 0.012f
            if (gk) { ux = ux.coerceIn(0.02f, 0.12f); ox = ox.coerceIn(0.88f, 0.98f); uy = uy.coerceIn(0.38f, 0.62f); oy = oy.coerceIn(0.38f, 0.62f) }
            us[i][0] += (ux.coerceIn(0.02f, 0.98f) - us[i][0]) * k * 0.8f
            us[i][1] += (uy.coerceIn(0.04f, 0.96f) - us[i][1]) * k * 0.8f
            them[i][0] += (ox.coerceIn(0.02f, 0.98f) - them[i][0]) * k * 0.8f
            them[i][1] += (oy.coerceIn(0.04f, 0.96f) - them[i][1]) * k * 0.8f
        }
        if (!chase) return
        // ο πιο κοντινός της ομάδας που επιτίθεται «κουβαλάει» την μπάλα, ο πιο κοντινός αντίπαλος πιέζει
        val team = if (attackUs) us else them
        val def = if (attackUs) them else us
        val best = (1 until 11).minByOrNull { dist(team[it], bx, by) } ?: 1
        team[best][0] += (bx - 0.012f * (if (attackUs) 1 else -1) - team[best][0]) * k * 1.4f
        team[best][1] += (by - team[best][1]) * k * 1.4f
        carrier = best
        val press = (1 until 11).minByOrNull { dist(def[it], bx, by) } ?: 1
        def[press][0] += (bx + 0.03f * (if (attackUs) 1 else -1) - def[press][0]) * k * 0.9f
        def[press][1] += (by - def[press][1]) * k * 0.9f
    }
    private var carrier = 9

    private fun dist(p: FloatArray, x: Float, y: Float): Float { val dx = p[0] - x; val dy = p[1] - y; return sqrt(dx * dx + dy * dy) }

    // ---------------- Σχέδιο ----------------

    /**
     * Σχεδιάζει κερκίδες, γήπεδο, εστίες, παίκτες, μπάλα, καιρό.
     * vertical: στο κινητό η μεγάλη πλευρά είναι κάθετη και η δική μας εστία κάτω.
     */
    fun draw(ui: Ui, a: Assets, x: Float, y: Float, w: Float, h: Float, vertical: Boolean, ourCol: Color, theirCol: Color, dim: Boolean, time: Float) {
        // κερκίδες στις μεγάλες πλευρές
        val band = if (vertical) w * 0.07f else h * 0.08f
        val px = if (vertical) x + band else x
        val py = if (vertical) y else y + band
        val pw = if (vertical) w - band * 2f else w
        val ph = if (vertical) h else h - band * 2f
        drawStands(ui, x, y, w, h, band, vertical, ourCol, theirCol, time)
        ui.panel(px + 4f, py - 6f, pw, ph, Assets.SHADOW)
        ui.image(if (vertical) a.pitchVert else a.pitchTop, px, py, pw, ph)
        if (night) ui.fill(px, py, pw, ph, tmp.set(0.02f, 0.03f, 0.1f, 0.18f))
        // περιθώρια ως τις γραμμές του γηπέδου (από την εικόνα): 1,4% στο μήκος, 4,6% στο πλάτος
        val len = if (vertical) ph else pw; val wid = if (vertical) pw else ph
        val mL = len * 0.014f; val mW = wid * 0.046f
        fun sx(nx: Float, ny: Float) = if (vertical) px + mW + ny * (pw - 2 * mW) else px + mL + nx * (pw - 2 * mL)
        fun sy(nx: Float, ny: Float) = if (vertical) py + mL + nx * (ph - 2 * mL) else py + mW + ny * (ph - 2 * mW)
        val unit = if (vertical) pw / 60f else ph / 60f
        // εστίες με δίχτυ που «κουνιέται»
        drawGoal(ui, sx(0f, 0.5f), sy(0f, 0.5f), unit, vertical, true, netShakeUs, time)
        drawGoal(ui, sx(1f, 0.5f), sy(1f, 0.5f), unit, vertical, false, netShakeThem, time)
        // λάμψη δοκαριού
        if (postFlash > 0f) ui.burst(sx(postX, postY), sy(postX, postY), unit * 10f * postFlash, postFlash)
        val size = unit * 3.4f
        // παίκτες: πρώτα αυτοί που είναι «πιο πάνω» στην οθόνη
        for (i in 0 until 11) ui.shirt(sx(them[i][0], them[i][1]), sy(them[i][0], them[i][1]), size, if (i == 0) tmp2.set(0.25f, 0.25f, 0.25f, 1f) else theirCol)
        for (i in 0 until 11) ui.shirt(sx(us[i][0], us[i][1]), sy(us[i][0], us[i][1]), size, if (i == 0) Assets.GOLD else ourCol)
        // δαχτυλίδι στον παίκτη με την μπάλα
        if (phase == Phase.PLAY) {
            val team = if (attackUs) us else them
            val p = team[carrier]
            ui.ring(sx(p[0], p[1]), sy(p[0], p[1]) - size * 0.5f, size * 0.42f, Assets.GOLD)
        }
        // ίχνος και μπάλα με ύψος
        val br = unit * 0.75f
        var k = 0
        for (t in trail) { k++; val al = k / trail.size.toFloat() * 0.25f; if (phase == Phase.SHOT) ui.dot(sx(t[0], t[1]), sy(t[0], t[1]) + t[2] * unit * 6f, br * 0.8f, tmp.set(1f, 1f, 1f, al)) }
        val gx = sx(bx, by); val gy = sy(bx, by)
        ui.dot(gx + 2f, gy - 2f, br * (1f - bz * 0.4f), tmp.set(0f, 0f, 0f, 0.35f))
        ui.ball(gx, gy + bz * unit * 6f, br * (1f + bz * 0.5f))
        // καιρός
        if (weather == 1) for (d in drops) { val dx = px + d[0] * pw; val dy = py + d[1] * ph; ui.fill(dx, dy, 2f, 14f * d[2], tmp.set(0.75f, 0.85f, 1f, 0.35f)) }
        if (weather == 2) for (d in drops) ui.dot(px + d[0] * pw, py + d[1] * ph, 2.5f * d[2], tmp.set(1f, 1f, 1f, 0.7f))
        if (night) for (cx in listOf(px, px + pw)) for (cy in listOf(py, py + ph)) ui.dot(cx, cy, unit * 14f, tmp.set(1f, 0.97f, 0.8f, 0.05f))
        if (dim) ui.fill(x, y, w, h, tmp.set(0f, 0f, 0f, 0.35f))
    }

    private fun drawGoal(ui: Ui, cx: Float, cy: Float, unit: Float, vertical: Boolean, ours: Boolean, shake: Float, time: Float) {
        val gw = unit * 8f; val gd = unit * 2.2f
        val wob = sin(time * 40f) * shake * unit * 0.6f
        val dir = if (ours) -1f else 1f
        if (vertical) {
            val x0 = cx - gw / 2f; val y0 = if (ours) cy - gd - wob else cy + wob
            ui.fill(x0, y0, gw, gd, tmp.set(1f, 1f, 1f, 0.18f))
            var i = 0f; while (i <= gw) { ui.fill(x0 + i, y0, 1.5f, gd, tmp.set(1f, 1f, 1f, 0.35f)); i += unit }
            ui.fill(x0 - 2f, cy - 2f, gw + 4f, 4f, Color.WHITE)
        } else {
            val y0 = cy - gw / 2f; val x0 = if (ours) cx - gd - wob else cx + wob
            ui.fill(x0, y0, gd, gw, tmp.set(1f, 1f, 1f, 0.18f))
            var i = 0f; while (i <= gw) { ui.fill(x0, y0 + i, gd, 1.5f, tmp.set(1f, 1f, 1f, 0.35f)); i += unit }
            ui.fill(cx - 2f, y0 - 2f, 4f, gw + 4f, Color.WHITE)
        }
        @Suppress("UNUSED_VARIABLE") val d = dir
    }

    /** Κερκίδες: κουκκίδες-οπαδοί που χοροπηδάνε, καπνογόνα όταν «ανάβει» το γήπεδο. */
    private fun drawStands(ui: Ui, x: Float, y: Float, w: Float, h: Float, band: Float, vertical: Boolean, ourCol: Color, theirCol: Color, time: Float) {
        val dark = tmp.set(0.09f, 0.1f, 0.16f, 1f)
        if (vertical) { ui.fill(x, y, band, h, dark); ui.fill(x + w - band, y, band, h, dark) }
        else { ui.fill(x, y, w, band, dark); ui.fill(x, y + h - band, w, band, dark) }
        val hype = crowdHype
        for ((i, f) in fanSeed.withIndex()) {
            val side = i % 2
            val along = f[0]
            val depth = f[1]
            // οι φιλοξενούμενοι στη μία γωνία της κερκίδας
            val away = (along > 0.82f && side == 1)
            val col = if (away == homeUs) theirCol else ourCol
            val jump = (sin(time * (6f + f[2] * 4f) + i) * 0.5f + 0.5f) * hype * band * 0.18f
            val r = band * 0.1f
            val fx: Float; val fy: Float
            if (vertical) { fx = (if (side == 0) x + band * (0.2f + depth * 0.6f) else x + w - band * (0.2f + depth * 0.6f)); fy = y + along * h + jump }
            else { fx = x + along * w; fy = (if (side == 0) y + band * (0.2f + depth * 0.6f) else y + h - band * (0.2f + depth * 0.6f)) + jump }
            ui.dot(fx, fy, r, if (f[2] < 0.35f) tmp2.set(0.95f, 0.92f, 0.85f, 1f) else col)
        }
        if (flares > 0f) {
            for (k in 0 until 6) {
                val along = 0.1f + k * 0.16f
                val puff = (sin(time * 2f + k) * 0.5f + 0.5f)
                val fx = if (vertical) x + band * 0.5f else x + along * w
                val fy = if (vertical) y + along * h else y + band * 0.5f
                ui.dot(fx, fy, band * (0.35f + puff * 0.25f), tmp.set(1f, 0.25f, 0.1f, 0.45f * flares))
                ui.dot(fx + band * 0.4f, fy + band * 0.5f, band * (0.6f + puff * 0.3f), tmp.set(0.8f, 0.8f, 0.8f, 0.18f * flares))
            }
        }
    }

    private val tmp = Color()
    private val tmp2 = Color()
}
