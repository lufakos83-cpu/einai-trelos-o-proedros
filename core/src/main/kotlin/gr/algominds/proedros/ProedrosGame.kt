package gr.algominds.proedros

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.utils.ScreenUtils
import gr.algominds.proedros.logic.Achievements
import gr.algominds.proedros.logic.Career
import gr.algominds.proedros.logic.DataPack
import gr.algominds.proedros.logic.Teams
import gr.algominds.proedros.logic.GameOver
import gr.algominds.proedros.logic.SaveCodec
import gr.algominds.proedros.pc.PcMenuScreen
import gr.algominds.proedros.m.MMenuScreen

class ProedrosGame(val desktop: Boolean = false) : Game() {
    lateinit var assets: Assets
    lateinit var ui: Ui
    var career = Career()
    private var downX = 0
    private var downY = 0
    private var lastDragY = 0
    var current: BaseScreen? = null
        private set
    /** Θέση αποθήκευσης (μόνο στο PC υπάρχουν τρεις). */
    var slot = 0

    val baseW get() = if (desktop) 1600f else 720f

    override fun create() {
        gr.algominds.proedros.logic.Daily.on = desktop
        val realPack = Gdx.files.internal("data/greece_2026.txt").exists()
        if (desktop && realPack) {
            // Ιδιωτική έκδοση PC: πραγματικές ομάδες της σεζόν (τα αρχεία δεν δημοσιεύονται).
            DataPack.apply(Gdx.files.internal("data/greece_2026.txt").readString("UTF-8"), Gdx.files.internal("data/europe_2026.txt").readString("UTF-8"))
        } else {
            // Δημόσια έκδοση και κινητό: ίδιοι μηχανισμοί, φανταστικές ομάδες και παίκτες.
            DataPack.apply(Gdx.files.internal("data/greece_fic.txt").readString("UTF-8"), Gdx.files.internal("data/europe_fic.txt").readString("UTF-8"))
            DataPack.fictionalPack = true
        }
        career = Career()
        assets = Assets()
        assets.load(Gdx.graphics.getBackBufferWidth() / baseW, desktop)
        ui = Ui(assets, baseW, if (desktop) 900f else 1280f, desktop)
        assets.soundOn = prefs().getBoolean("sound", true)
        assets.volume = prefs().getString("volume", "1.0").toFloatOrNull() ?: 1f
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.setInputProcessor(object : InputAdapter() {
            override fun touchDown(x: Int, y: Int, p: Int, b: Int): Boolean { downX = x; downY = y; lastDragY = y; ui.onHover(x, y); return true }
            override fun touchUp(x: Int, y: Int, p: Int, b: Int): Boolean {
                val slop = Gdx.graphics.getWidth() / (if (desktop) 60 else 25)
                if (kotlin.math.abs(x - downX) < slop && kotlin.math.abs(y - downY) < slop) ui.onTap(x, y)
                return true
            }
            override fun touchDragged(x: Int, y: Int, p: Int): Boolean {
                ui.onHover(x, y)
                // Σύρσιμο με το δάχτυλο: κύλιση λιστών (στο κινητό).
                if (!desktop) { ui.onDrag((lastDragY - y) * ui.H / Gdx.graphics.getHeight().coerceAtLeast(1)); lastDragY = y }
                return true
            }
            override fun mouseMoved(x: Int, y: Int): Boolean { ui.onHover(x, y); return true }
            override fun scrolled(ax: Float, ay: Float): Boolean { ui.onScroll(ay); return true }
            override fun keyTyped(ch: Char): Boolean { ui.onType(ch); return true }
            override fun keyDown(k: Int): Boolean {
                if (k == Input.Keys.BACK || k == Input.Keys.ESCAPE) {
                    if (ui.dialog != null) {
                        // Κλείνει μόνο όταν υπάρχει ουδέτερη επιλογή που απλώς κλείνει.
                        val d = ui.dialog!!
                        if (d.choices.size == 1 || d.choices.last().label.let { it == "Πίσω" || it.startsWith("Άσ") || it.startsWith("Όχι") || it == "Φεύγω" }) ui.dialog = null
                    } else current?.back()
                    return true
                }
                if (k == Input.Keys.F11 && desktop) { toggleFullscreen(); return true }
                ui.onKey(k)
                return false
            }
        })
        if (desktop) assets.musicOn(true)
        go(if (desktop) PcMenuScreen(this) else MMenuScreen(this))
    }

    fun toggleFullscreen() {
        if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1600, 900)
        else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode())
    }

    override fun resize(width: Int, height: Int) {
        super.resize(width, height)
        if (desktop && width > 0) {
            val s = Gdx.graphics.getBackBufferWidth() / baseW
            val vs = minOf(s, Gdx.graphics.getBackBufferHeight() / 900f)
            if (kotlin.math.abs(vs - assets.fontScale) / assets.fontScale > 0.12f) assets.loadFonts(vs)
        }
    }

    fun go(s: BaseScreen) {
        ui.dialog = null
        if (current != null) ui.fade = 0.55f
        current = s
        setScreen(s)
    }

    fun prefs() = Gdx.app.getPreferences("trelos_proedros")

    private fun saveKey(i: Int = slot) = (if (Teams.real) "real_" else "") + (if (i == 0) "save" else "save$i")
    fun hasSave(i: Int = slot): Boolean = prefs().contains(saveKey(i))
    fun saveSummary(i: Int): String? {
        val t = prefs().getString(saveKey(i), "")
        if (t.isEmpty()) return null
        val c = Career()
        return if (SaveCodec.decode(t, c)) "${c.name} · ${c.profession.title} · Σεζόν ${c.season} · ${c.position()}η θέση" else null
    }

    fun save() { prefs().putString(saveKey(), SaveCodec.encode(career)).flush() }

    fun load(i: Int = slot): Boolean {
        val c = Career()
        return if (SaveCodec.decode(prefs().getString(saveKey(i), ""), c)) { career = c; slot = i; true } else false
    }

    fun clearSave() { val p = prefs(); p.remove(saveKey()); p.flush() }

    fun setSound(on: Boolean) {
        assets.soundOn = on
        prefs().putBoolean("sound", on).flush()
        if (!on) { assets.crowdOn(false); assets.musicOn(false) } else if (desktop) assets.musicOn(true)
    }

    fun setVolume(v: Float) {
        assets.volume = v.coerceIn(0f, 1f)
        prefs().putString("volume", assets.volume.toString()).flush()
        if (desktop) assets.musicOn(assets.soundOn)
    }

    // ---------- Επιτεύγματα και ρεκόρ ----------

    fun unlocked(): Set<String> = prefs().getString("ach", "").split(',').filter { it.isNotEmpty() }.toSet()

    fun checkAchievements(over: GameOver? = null) {
        val got = Achievements.check(career, unlocked(), over)
        if (got.isEmpty()) return
        prefs().putString("ach", (unlocked() + got.map { it.id }).joinToString(",")).flush()
        got.forEach { ui.toast("Επίτευγμα: ${it.title}", it.desc) }
    }

    /** Πίνακας τιμής: οι 10 καλύτερες καριέρες. */
    fun hallOfFame(): List<List<String>> = prefs().getString("hof", "").split('\n').filter { it.isNotBlank() }.map { it.split('|') }

    fun recordCareer(over: GameOver) {
        val c = career
        val line = listOf(c.name, c.profession.title, c.season.toString(), c.titles.toString(), c.cups.toString(), c.careerScore().toString(), over.title).joinToString("|")
        val all = (hallOfFame().map { it.joinToString("|") } + line).sortedByDescending { it.split('|').getOrNull(5)?.toIntOrNull() ?: 0 }.take(10)
        prefs().putString("hof", all.joinToString("\n")).flush()
    }

    override fun dispose() {
        super.dispose()
        assets.dispose()
    }
}

/** Βάση για όλες τις οθόνες: καθαρίζει, ζωγραφίζει και χειρίζεται το «πίσω». */
abstract class BaseScreen(val game: ProedrosGame) : ScreenAdapter() {
    val ui get() = game.ui
    val a get() = game.assets
    val c get() = game.career

    abstract fun draw(delta: Float)
    open fun back() {}
    /** Οθόνες γραφείου και διαχείρισης: αποθηκεύουν μόλις κλείσει ένας διάλογος (π.χ. πρόσληψη προπονητή). */
    open val autosave: Boolean get() = false
    private var hadDialog = false

    override fun render(delta: Float) {
        val bg = Assets.BG
        ScreenUtils.clear(bg.r, bg.g, bg.b, 1f)
        ui.begin(delta)
        ui.backdrop()
        draw(delta)
        ui.end(delta)
        val has = ui.dialog != null
        if (hadDialog && !has && autosave && game.current === this) runCatching { game.save() }
        hadDialog = has
    }

    override fun resize(width: Int, height: Int) {
        ui.vp.update(width, height, true)
    }
}
