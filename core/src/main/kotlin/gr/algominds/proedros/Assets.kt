package gr.algominds.proedros

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator

/** Γραμματοσειρές, εικόνες και ήχοι. Οι γραμματοσειρές φτιάχνονται στο πραγματικό μέγεθος της οθόνης για καθαρά γράμματα. */
class Assets {
    lateinit var fSmall: BitmapFont
    lateinit var fBody: BitmapFont
    lateinit var fBold: BitmapFont
    lateinit var fMid: BitmapFont
    lateinit var fBig: BitmapFont
    lateinit var fHuge: BitmapFont
    lateinit var fPaper: BitmapFont
    lateinit var fPaperSub: BitmapFont
    private val fonts = mutableListOf<BitmapFont>()

    lateinit var round: NinePatch
    lateinit var white: Texture
    lateinit var circle: Texture
    lateinit var badge: Texture
    lateinit var pitch: Texture
    lateinit var paper: Texture
    val portraits = mutableListOf<Texture>()
    /** Καρικατούρες: πρόεδροι, διαιτητές, ατζέντηδες κ.λπ. (βλ. logic/Faces). */
    val faces = mutableListOf<Texture>()
    val icons = mutableMapOf<String, Texture>()
    lateinit var shirt: Texture
    lateinit var pitchVert: Texture
    lateinit var halftone: Texture
    lateinit var burst: Texture
    /** Εικονίδιο για κάρτα κίνησης, από τον τίτλο της. */
    fun iconFor(title: String): Texture? = icons[when {
        title.startsWith("Στήσε") -> "fix"; title.startsWith("Διαιτητ") -> "ref"; title.startsWith("Χειριστ") -> "var"
        title.startsWith("Επίβαλε") -> "force"; title.startsWith("Οπαδ") -> "fans"; title.startsWith("Ομοσπ") || title.startsWith("Εκστρ") -> "fed"
        title.startsWith("Παρεμβ") -> "plot"; else -> "special" }]
    private val textures = mutableListOf<Texture>()

    private val sounds = mutableMapOf<String, Sound>()
    var crowd: Music? = null
    var soundOn = true

    private fun tex(path: String): Texture {
        val t = Texture(Gdx.files.internal(path))
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        textures += t
        return t
    }

    var fontScale = 1f
        private set
    lateinit var fTitle: BitmapFont

    /** Φτιάχνει (ή ξαναφτιάχνει) τις γραμματοσειρές για τη συγκεκριμένη κλίμακα οθόνης. */
    fun loadFonts(scale: Float) {
        fonts.forEach { it.dispose() }; fonts.clear()
        fontScale = scale
        val chars = StringBuilder(FreeTypeFontGenerator.DEFAULT_CHARS)
        for (c in 0x0370..0x03FF) chars.append(c.toChar())
        chars.append("«»€’‘“”–—…•·▶◀▲▼✓✗★●○✉♥⚽✚■")
        // Commissioner για το κείμενο, Sofia Sans Extra Condensed για τίτλους «πρωτοσέλιδου», GFS Didot για την εφημερίδα.
        val regular = FreeTypeFontGenerator(Gdx.files.internal("fonts/Body.ttf"))
        val bold = FreeTypeFontGenerator(Gdx.files.internal("fonts/BodyBold.ttf"))
        val serif = FreeTypeFontGenerator(Gdx.files.internal("fonts/Head.ttf"))
        val serifR = FreeTypeFontGenerator(Gdx.files.internal("fonts/Paper.ttf"))
        fun make(g: FreeTypeFontGenerator, size: Int): BitmapFont {
            val p = FreeTypeFontGenerator.FreeTypeFontParameter()
            p.size = (size * scale).toInt().coerceAtLeast(8)
            p.characters = chars.toString()
            p.minFilter = Texture.TextureFilter.Linear
            p.magFilter = Texture.TextureFilter.Linear
            val f = g.generateFont(p)
            f.getData().setScale(1f / scale)
            f.setUseIntegerPositions(false)
            fonts += f
            return f
        }
        val k = if (desktop) 0.82f else 1f
        fSmall = make(regular, (23 * k).toInt())
        fBody = make(regular, (27 * k).toInt())
        fBold = make(bold, (27 * k).toInt())
        fMid = make(serif, (40 * k).toInt())
        fBig = make(serif, (54 * k).toInt())
        fHuge = make(serif, (88 * k).toInt())
        fTitle = make(serif, (104 * k).toInt())
        fPaper = make(serif, (52 * k).toInt())
        fPaperSub = make(serifR, (27 * k).toInt())
        regular.dispose(); bold.dispose(); serif.dispose(); serifR.dispose()
    }

    var desktop = false
    lateinit var office: Texture
    lateinit var court: Texture
    lateinit var studio: Texture
    lateinit var pitchTop: Texture
    val stadiums = mutableListOf<Texture>()
    var music: Music? = null
    var volume = 1f

    fun load(scale: Float, desktop: Boolean) {
        this.desktop = desktop
        loadFonts(scale)
        round = NinePatch(tex("img/round.png"), 22, 22, 22, 22)
        white = tex("img/white.png")
        circle = tex("img/circle.png")
        badge = tex("img/badge.png")
        pitch = tex("img/pitch.png")
        paper = tex("img/paper.png")
        for (i in 0 until 6) portraits += tex("img/portrait$i.png")
        for (i in 0 until FACES) faces += tex("img/faces/f$i.png")
        for (n in listOf("fix", "ref", "var", "force", "fans", "special", "fed", "plot", "phone", "paper")) icons[n] = tex("img/icons/$n.png")
        shirt = tex("img/shirt.png"); halftone = tex("img/halftone.png"); burst = tex("img/burst.png")
        halftone.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
        run {
            office = tex("img/office.png")
            court = tex("img/court.png")
            studio = tex("img/studio.png")
            pitchTop = tex("img/pitch_top.png")
            pitchVert = tex("img/pitch_vert.png")
            for (i in 0 until 5) stadiums += tex("img/stadium$i.png")
        }

        for (s in listOf("click", "whistle", "goal", "boo", "cash", "paper") + listOf("ooh", "roar", "applause", "drum", "chant")) {
            sounds[s] = Gdx.audio.newSound(Gdx.files.internal("sfx/$s.wav"))
        }
        crowd = Gdx.audio.newMusic(Gdx.files.internal("sfx/crowd.wav")).also { it.setLooping(true); it.setVolume(0.35f) }
        music = Gdx.audio.newMusic(Gdx.files.internal("sfx/theme.wav")).also { it.setLooping(true); it.setVolume(0.3f) }
    }

    fun musicOn(on: Boolean) {
        val m = music ?: return
        if (on && soundOn) { m.setVolume(0.3f * volume); if (!m.isPlaying()) m.play() } else m.stop()
    }

    fun play(name: String, vol: Float = 0.8f) {
        if (soundOn) sounds[name]?.play(vol * volume)
    }

    /** Ένταση κερκίδας κατά τον αγώνα (0..1): ανεβαίνει στις φάσεις. */
    fun crowdLevel(v: Float) { val m = crowd ?: return; if (soundOn && m.isPlaying()) m.setVolume((0.2f + 0.6f * v.coerceIn(0f, 1f)) * volume) }

    fun crowdOn(on: Boolean) {
        val m = crowd ?: return
        if (on && soundOn) { m.setVolume(0.35f * volume); if (!m.isPlaying()) m.play() } else m.stop()
    }

    fun dispose() {
        fonts.forEach { it.dispose() }
        textures.forEach { it.dispose() }
        sounds.values.forEach { it.dispose() }
        crowd?.dispose()
        music?.dispose()
    }

    companion object {
        const val FACES = 52
        // Παλέτα «γελοιογραφίας»: σκούρο μελάνι, χαρτί, έντονα κόκκινα και κίτρινα.
        val BG: Color = Color.valueOf("151a2b")
        val CARD: Color = Color.valueOf("232b45")
        val CARD2: Color = Color.valueOf("2d3858")
        val BLUE: Color = Color.valueOf("2f6bff")
        val RED: Color = Color.valueOf("e0262f")
        val GOLD: Color = Color.valueOf("ffc61a")
        val GREEN: Color = Color.valueOf("23a858")
        val ORANGE: Color = Color.valueOf("ff8a1f")
        val TEXT: Color = Color.valueOf("fbf6ea")
        val MUTED: Color = Color.valueOf("b3bbd0")
        /** Περίγραμμα «μελανιού» και σκληρή σκιά κόμικ. */
        val OUTLINE: Color = Color.valueOf("07080d")
        val HARD: Color = Color(0.03f, 0.03f, 0.06f, 0.9f)
        val INK: Color = Color.valueOf("1b1b1b")
        val PAPER: Color = Color.valueOf("f3ead7")
        val DIM: Color = Color(0f, 0f, 0f, 0.65f)
        val DISABLED: Color = Color.valueOf("3a4560")
        val SHADOW: Color = Color(0f, 0f, 0f, 0.35f)
        val TOOLTIP: Color = Color.valueOf("0a0f1e")
        val TOAST: Color = Color.valueOf("1b2440")
        val SIDEBAR: Color = Color.valueOf("0b1226")
        val CARD3: Color = Color.valueOf("3b4b80")
    }
}
