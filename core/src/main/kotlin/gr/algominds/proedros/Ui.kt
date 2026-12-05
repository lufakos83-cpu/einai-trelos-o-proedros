package gr.algominds.proedros

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.ExtendViewport
import gr.algominds.proedros.logic.Dialog

/**
 * Απλό «άμεσο» σύστημα διεπαφής: κάθε καρέ ζωγραφίζουμε τα πάντα και τα κουμπιά
 * ελέγχουν αν το τελευταίο άγγιγμα ή κλικ έπεσε πάνω τους. Υποστηρίζει hover, ροδέλα, πλήκτρα.
 */
class Ui(val a: Assets, minW: Float = 720f, minH: Float = 1280f, val desktop: Boolean = false) {
    val vp = ExtendViewport(minW, minH)
    val batch = SpriteBatch()
    private val layout = GlyphLayout()
    private val tmp = Vector2()
    private val tmpCol = Color()

    private var tapX = -1f
    private var tapY = -1f
    private var tapPending = false
    private var blockBase = false
    var hoverX = -1f
        private set
    var hoverY = -1f
        private set
    private var scroll = 0f
    private val keys = mutableSetOf<Int>()
    private val typed = StringBuilder()
    private var tooltip: String? = null

    var dialog: Dialog? = null
    var time = 0f

    private class Toast(val title: String, val text: String, var t: Float)
    private val toasts = mutableListOf<Toast>()

    val W get() = vp.getWorldWidth()
    val H get() = vp.getWorldHeight()

    private fun toWorld(sx: Int, sy: Int): Vector2 { tmp.set(sx.toFloat(), sy.toFloat()); vp.unproject(tmp); return tmp }
    fun onTap(sx: Int, sy: Int) { val v = toWorld(sx, sy); tapX = v.x; tapY = v.y; tapPending = true }
    fun onHover(sx: Int, sy: Int) { val v = toWorld(sx, sy); hoverX = v.x; hoverY = v.y }
    fun onScroll(amount: Float) { scroll += amount }
    private var drag = 0f
    fun onDrag(px: Float) { drag -= px }
    /** Κύλιση σε μονάδες κόσμου: ροδέλα (× step) και σύρσιμο με το δάχτυλο. Θετικό = προς τα κάτω στη λίστα. */
    fun takeScrollPx(step: Float = 60f): Float { val s = scroll * step - drag; scroll = 0f; drag = 0f; return s }
    /** Περιοχή όπου μετράνε τα αγγίγματα (για λίστες κάτω από σταθερές μπάρες). */
    var clipLo = -1e9f
    var clipHi = 1e9f
    fun clip(lo: Float, hi: Float) { clipLo = lo; clipHi = hi }
    fun unclip() { clipLo = -1e9f; clipHi = 1e9f }
    fun onKey(k: Int) { keys += k }
    fun onType(ch: Char) { typed.append(ch) }

    /** Ροδέλα του ποντικιού από το τελευταίο καρέ (θετικό = προς τα κάτω). */
    fun takeScroll(): Float { val s = scroll; scroll = 0f; return s }
    fun key(k: Int): Boolean = if (dialog == null && keys.contains(k)) { keys.remove(k); true } else false
    fun takeTyped(): String { val s = typed.toString(); typed.setLength(0); return s }

    fun begin(delta: Float) {
        time += delta
        vp.apply()
        batch.setProjectionMatrix(vp.getCamera().combined)
        batch.begin()
        blockBase = dialog != null
        tooltip = null
    }

    fun end(delta: Float = 0f) {
        drawDialog()
        drawTooltip()
        drawToasts(delta)
        if (fade > 0f) { fill(0f, 0f, W, H, tmpCol.set(0.02f, 0.02f, 0.05f, fade.coerceIn(0f, 1f))); fade -= delta * 4.5f }
        batch.end()
        tapPending = false
        unclip()
        keys.clear()
        typed.setLength(0)
        scroll = 0f
    }

    // ---------- Σχέδιο ----------

    fun fill(x: Float, y: Float, w: Float, h: Float, c: Color) {
        batch.setColor(c); batch.draw(a.white, x, y, w, h); batch.setColor(Color.WHITE)
    }

    /** Στρογγυλεμένο πλαίσιο. Τα μεγάλα παίρνουν περίγραμμα «μελανιού», όπως στα κόμικ. */
    fun panel(x: Float, y: Float, w: Float, h: Float, c: Color) {
        if (w >= 40f && h >= 30f && c.a > 0.5f) { batch.setColor(Assets.OUTLINE); a.round.draw(batch, x - 3f, y - 3f, w + 6f, h + 6f) }
        batch.setColor(c); a.round.draw(batch, x, y, w, h); batch.setColor(Color.WHITE)
    }

    /** Κάρτα με σκληρή σκιά κόμικ. */
    fun card(x: Float, y: Float, w: Float, h: Float, c: Color = Assets.CARD) {
        batch.setColor(Assets.HARD); a.round.draw(batch, x + 5f, y - 7f, w + 2f, h + 2f); batch.setColor(Color.WHITE)
        panel(x, y, w, h, c)
    }

    /** Πορτρέτο-καρικατούρα σε κύκλο με περίγραμμα. */
    fun face(i: Int, cx: Float, cy: Float, r: Float, bg: Color = Assets.CARD3, ring: Color = Assets.GOLD) {
        if (i < 0 || i >= a.faces.size) return
        dot(cx, cy, r + 5f, Assets.OUTLINE); dot(cx, cy, r + 2f, ring); dot(cx, cy, r - 2f, bg)
        image(a.faces[i], cx - r, cy - r, r * 2f, r * 2f)
    }

    /** Φανέλα παίκτη στο χρώμα της ομάδας (με σκιά). */
    fun shirt(cx: Float, cy: Float, size: Float, c: Color) {
        val w = size; val h = size * 0.88f
        batch.setColor(0f, 0f, 0f, 0.35f); batch.draw(a.shirt, cx - w / 2f + 3f, cy - h / 2f - 4f, w, h)
        batch.setColor(c); batch.draw(a.shirt, cx - w / 2f, cy - h / 2f, w, h); batch.setColor(Color.WHITE)
    }

    /** Δαχτυλίδι (κύκλος από κουκκίδες), π.χ. γύρω από τον παίκτη με την μπάλα. */
    fun ring(cx: Float, cy: Float, r: Float, c: Color) {
        for (k in 0 until 18) { val an = k / 18f * 6.2832f + time * 2f; dot(cx + kotlin.math.cos(an) * r, cy + kotlin.math.sin(an) * r * 0.5f, 2.2f, c) }
    }

    /** «Κύμα πίεσης»: μια μπάρα ανά λεπτό, πάνω για εμάς, κάτω για αυτούς. */
    fun momentumWave(x: Float, y: Float, w: Float, h: Float, hist: FloatArray, upto: Int, ourCol: Color, theirCol: Color) {
        panel(x, y, w, h, Assets.CARD)
        val mid = y + h / 2f
        fill(x + 6f, mid - 0.5f, w - 12f, 1f, Assets.MUTED)
        val n = 95; val bw = (w - 12f) / n
        for (i in 1..minOf(upto, n - 1)) {
            val v = hist[i]; val hh = kotlin.math.abs(v) * (h / 2f - 4f)
            if (hh < 1f) continue
            if (v > 0f) fill(x + 6f + i * bw, mid, bw * 0.8f, hh, ourCol) else fill(x + 6f + i * bw, mid - hh, bw * 0.8f, hh, theirCol)
        }
        fill(x + 6f + 45 * bw, y + 3f, 1.5f, h - 6f, Assets.TEXT)
    }

    /** Μπάλα με περίγραμμα. */
    fun ball(cx: Float, cy: Float, r: Float) {
        dot(cx + 2f, cy - 3f, r, Assets.SHADOW); dot(cx, cy, r + 2f, Assets.OUTLINE); dot(cx, cy, r, Color.WHITE)
        dot(cx - r * 0.3f, cy + r * 0.25f, r * 0.35f, Assets.OUTLINE)
    }

    /** «Έκρηξη» κόμικ πίσω από μεγάλες στιγμές (γκολ, τρόπαια). */
    fun burst(cx: Float, cy: Float, size: Float, alpha: Float = 1f) {
        batch.setColor(1f, 1f, 1f, alpha); batch.draw(a.burst, cx - size / 2f, cy - size / 2f, size, size); batch.setColor(Color.WHITE)
    }

    /** Μοτίβο κουκκίδων (halftone) σε όλη την οθόνη, πολύ αχνό. */
    fun backdrop(alpha: Float = 0.045f) {
        val t = a.halftone
        batch.setColor(1f, 1f, 1f, alpha)
        batch.draw(t, 0f, 0f, W, H, 0f, H / 64f, W / 64f, 0f)
        batch.setColor(Color.WHITE)
    }

    private var lastDialog: Dialog? = null
    private var popT = 1f
    private fun backdropRect(x: Float, y: Float, w: Float, h: Float) {
        batch.setColor(1f, 1f, 1f, 0.04f); batch.draw(a.halftone, x + 6f, y + 6f, w - 12f, h - 12f, 0f, (h - 12f) / 64f, (w - 12f) / 64f, 0f); batch.setColor(Color.WHITE)
    }

    /** Σβήσιμο από μαύρο στην αλλαγή οθόνης. */
    var fade = 0f

    fun image(t: Texture, x: Float, y: Float, w: Float, h: Float, tint: Color = Color.WHITE) {
        batch.setColor(tint); batch.draw(t, x, y, w, h); batch.setColor(Color.WHITE)
    }

    /** Εικόνα που καλύπτει το ορθογώνιο κρατώντας τις αναλογίες (περικοπή στο κέντρο). */
    fun cover(t: Texture, x: Float, y: Float, w: Float, h: Float, tint: Color = Color.WHITE) {
        val tr = t.getWidth().toFloat() / t.getHeight(); val r = w / h
        // Περικοπή με συντεταγμένες υφής, ώστε να μη βγαίνει έξω από το ορθογώνιο.
        var u = 0f; var u2 = 1f; var vt = 0f; var vb = 1f
        if (tr > r) { val f = r / tr; u = (1f - f) / 2f; u2 = 1f - u } else { val f = tr / r; vt = (1f - f) / 2f; vb = 1f - vt }
        batch.setColor(tint); batch.draw(t, x, y, w, h, u, vb, u2, vt); batch.setColor(Color.WHITE)
    }

    fun dot(cx: Float, cy: Float, r: Float, c: Color) = image(a.circle, cx - r, cy - r, r * 2, r * 2, c)

    fun text(s: String, x: Float, yTop: Float, f: BitmapFont = a.fBody, c: Color = Assets.TEXT, width: Float = 0f, align: Int = Align.left, wrap: Boolean = false): Float {
        layout.setText(f, s, c, width, align, wrap)
        f.draw(batch, layout, x, yTop)
        return layout.height
    }

    fun measure(s: String, f: BitmapFont, width: Float = 0f, wrap: Boolean = false): Float {
        layout.setText(f, s, Assets.TEXT, width, Align.left, wrap)
        return if (wrap) layout.height else layout.width
    }

    fun centered(s: String, yTop: Float, f: BitmapFont = a.fBody, c: Color = Assets.TEXT, margin: Float = 40f): Float =
        text(s, margin, yTop, f, c, W - margin * 2, Align.center, true)

    // ---------- Αλληλεπίδραση ----------

    fun hovering(x: Float, y: Float, w: Float, h: Float): Boolean = desktop && dialog == null && hoverX in x..(x + w) && hoverY in y..(y + h)

    private fun hit(x: Float, y: Float, w: Float, h: Float, base: Boolean): Boolean {
        if (!tapPending || (base && blockBase)) return false
        if (base && (tapY < clipLo || tapY > clipHi)) return false
        if (tapX in x..(x + w) && tapY in y..(y + h)) { tapPending = false; return true }
        return false
    }

    fun area(x: Float, y: Float, w: Float, h: Float, tip: String? = null): Boolean {
        if (tip != null && hovering(x, y, w, h)) tooltip = tip
        return hit(x, y, w, h, true)
    }

    fun button(label: String, x: Float, y: Float, w: Float, h: Float, c: Color = Assets.BLUE, enabled: Boolean = true, f: BitmapFont = a.fBold, base: Boolean = true, tip: String? = null): Boolean {
        val hov = enabled && (if (base) hovering(x, y, w, h) else desktop && hoverX in x..(x + w) && hoverY in y..(y + h))
        if (tip != null && desktop && hoverX in x..(x + w) && hoverY in y..(y + h) && (base.not() || dialog == null)) tooltip = tip
        val col = if (!enabled) Assets.DISABLED else if (hov) tmpCol.set(c).lerp(Color.WHITE, 0.16f) else c
        val lift = if (hov) 3f else 0f
        if (enabled) { batch.setColor(Assets.HARD); a.round.draw(batch, x + 3f, y - 6f, w, h); batch.setColor(Color.WHITE) }
        panel(x, y + lift, w, h, col)
        // λάμψη στο πάνω μισό, για «γυαλιστερό» κουμπί
        if (enabled && h >= 40f) { batch.setColor(1f, 1f, 1f, 0.07f); a.round.draw(batch, x + 4f, y + lift + h * 0.5f, w - 8f, h * 0.46f); batch.setColor(Color.WHITE) }
        layout.setText(f, label, if (enabled) Assets.TEXT else Assets.MUTED, w - 24f, Align.center, true)
        f.draw(batch, layout, x + 12f, y + lift + h / 2f + layout.height / 2f)
        val clicked = hit(x, y, w, h, base)
        if (clicked && enabled) { a.play("click", 0.5f); return true }
        return false
    }

    // ---------- Παράθυρα, tooltips, ειδοποιήσεις ----------

    fun show(d: Dialog?) { dialog = d }

    fun toast(title: String, text: String) { toasts += Toast(title, text, 4.5f); a.play("cash", 0.6f) }

    private fun drawTooltip() {
        val t = tooltip ?: return
        val w = (measure(t, a.fSmall) + 28f).coerceAtMost(460f)
        val h = measure(t, a.fSmall, w - 28f, true) + 24f
        var x = hoverX + 18f; var y = hoverY - h - 12f
        if (x + w > W - 8f) x = W - w - 8f
        if (y < 8f) y = hoverY + 24f
        panel(x, y, w, h, Assets.TOOLTIP)
        text(t, x + 14f, y + h - 12f, a.fSmall, Assets.TEXT, w - 28f, Align.left, true)
    }

    private fun drawToasts(delta: Float) {
        // Στο PC οι ειδοποιήσεις ανεβαίνουν από κάτω δεξιά, για να μην κρύβουν την πάνω μπάρα.
        var y = if (desktop) 120f else H - 20f
        val w = if (desktop) 480f else W - 40f
        for (t in toasts.toList()) {
            t.t -= delta
            if (t.t <= 0f) { toasts.remove(t); continue }
            val th = measure("★ " + t.title, a.fBold, w - 40f, true)
            val h = 34f + th + 12f + measure(t.text, a.fSmall, w - 40f, true)
            val x = W - w - 20f
            val by = if (desktop) y else y - h
            panel(x + 3f, by - 5f, w, h, Assets.SHADOW)
            panel(x, by, w, h, Assets.TOAST)
            fill(x, by + 10f, 6f, h - 20f, Assets.GOLD)
            text("★ " + t.title, x + 22f, by + h - 14f, a.fBold, Assets.GOLD, w - 40f, Align.left, true)
            text(t.text, x + 22f, by + h - 26f - th, a.fSmall, Assets.TEXT, w - 40f, Align.left, true)
            if (desktop) y += h + 12f else y -= h + 12f
        }
    }

    private fun drawDialog() {
        val d = dialog ?: return
        fill(0f, 0f, W, H, Assets.DIM)
        val w = if (desktop) 760f else W - 60f
        val x = (W - w) / 2f
        if (d !== lastDialog) { lastDialog = d; popT = 0f }
        popT = (popT + 1f / 60f * 5f).coerceAtMost(1f)
        val hasFace = d.face >= 0 && d.face < a.faces.size
        val fr = if (desktop) 64f else 74f
        val titleW = w - 60f - (if (hasFace) fr * 2f + 20f else 0f)
        val bodyH = measure(d.body, a.fBody, w - 60f, true)
        val titleH = maxOf(measure(d.title, a.fMid, titleW, true), if (hasFace) fr * 2f - 30f else 0f)
        val btnH = if (desktop) 74f else 92f; val gap = 14f
        val h = 40f + titleH + 26f + bodyH + 34f + d.choices.size * (btnH + gap) + 14f
        val ease = 1f - (1f - popT) * (1f - popT)
        val y = (H - h) / 2f - (1f - ease) * 40f
        batch.setColor(Assets.HARD); a.round.draw(batch, x + 8f, y - 10f, w, h); batch.setColor(Color.WHITE)
        panel(x, y, w, h, Assets.CARD)
        backdropRect(x, y, w, h)
        fill(x + 30f, y + h - 10f, w - 60f, 6f, Assets.RED)
        var top = y + h - 40f
        if (hasFace) face(d.face, x + 30f + fr, top - fr + 16f, fr)
        text(d.title, x + 30f + (if (hasFace) fr * 2f + 20f else 0f), top - (if (hasFace) 10f else 0f), a.fMid, Assets.GOLD, titleW, Align.left, true)
        top -= titleH + 26f
        text(d.body, x + 30f, top, a.fBody, Assets.TEXT, w - 60f, Align.left, true)
        top -= bodyH + 34f
        for ((i, ch) in d.choices.withIndex()) {
            val by = top - btnH
            val col = if (i == 0) Assets.RED else Assets.CARD2
            val label = if (desktop && d.choices.size > 1) "${i + 1}.  ${ch.label}" else ch.label
            var pressed = button(label, x + 30f, by, w - 60f, btnH, col, ch.enabled, a.fBold, base = false)
            if (!pressed && ch.enabled && (keys.contains(com.badlogic.gdx.Input.Keys.NUM_1 + i) || (d.choices.size == 1 && (keys.contains(com.badlogic.gdx.Input.Keys.ENTER) || keys.contains(com.badlogic.gdx.Input.Keys.SPACE))))) { pressed = true; a.play("click", 0.5f) }
            if (pressed) { keys.clear(); dialog = ch.run(); break }
            top -= btnH + gap
        }
        tapPending = false
    }
}
