package com.example.gigadisco

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

/** Giradischi hi-fi domestico anni '70 (orizzontale): plinto in noce, piatto con strobo, braccio e testina. */
class TurntableView(c: Context) : View(c) {
    var title = "Collego a Spotify..."
    var artist = ""
    var playing = false
    var art: Bitmap? = null
    var posMs = 0L; var posAt = 0L; var durMs = 0L; var speed = 1f   // posizione brano: guida la discesa del braccio
    var onPrev: () -> Unit = {}
    var onPlay: () -> Unit = {}
    var onNext: () -> Unit = {}

    private val sc = 2f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)   // sempre 100% opaca
    private val vig = Paint()
    private var buf: Bitmap? = null
    private var bc: Canvas? = null
    private var base: Bitmap? = null
    private var t = 0f
    private var angle = 0f
    private var spin = 0f
    private var arm = 0f
    private var armV = 0f
    private var rpm45 = false
    private var panelX = 0f
    private val keys = Array(5) { RectF() }
    private val path = Path()
    private val srcR = Rect(); private val srcA = Rect()
    private val dstR = RectF(); private val rf = RectF()
    private val rnd = Random(3)
    private val spA = FloatArray(14) { rnd.nextFloat() * 360f }       // pagliuzze di polvere sul disco
    private val spR = FloatArray(14) { 0.45f + rnd.nextFloat() * 0.5f }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        vig.shader = RadialGradient(w / 2f, h / 2f, max(w, h) * 0.65f,
            intArrayOf(Color.TRANSPARENT, Color.argb(170, 12, 5, 0)), null, Shader.TileMode.CLAMP)
    }

    private fun progress(): Float {
        if (durMs <= 0L) return 0f
        val cur = posMs + if (playing) ((SystemClock.elapsedRealtime() - posAt) * speed).toLong() else 0L
        return (cur.toFloat() / durMs).coerceIn(0f, 1f)
    }

    override fun onDraw(canvas: Canvas) {
        val bw = (width / sc).toInt(); val bh = (height / sc).toInt()
        if (bw <= 0 || bh <= 0) return
        if (buf?.width != bw || buf?.height != bh) {
            buf?.recycle(); buf = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888); bc = Canvas(buf!!)
            base?.recycle(); base = buildBase(bw, bh)
        }
        t += 0.016f
        spin += ((if (playing) (if (rpm45) 4.5f else 3.3f) else 0f) - spin) * 0.03f      // inerzia del piatto
        val flutter = 1f + 0.02f * sin(t * 5.3f) + 0.01f * sin(t * 13f)                  // wow & flutter
        angle = (angle + spin * flutter) % 360f
        armV += ((if (playing) 1f else 0f) - arm) * 0.018f; armV *= 0.84f; arm += armV   // molla: rimbalzo alla posa
        scene(bc!!, bw.toFloat(), bh.toFloat())

        val sn = min(1f, spin / 3.3f)
        val amp = 0.12f + 0.4f * sn
        val pop = if (Random.nextInt(400) == 0) Random.nextInt(-6, 6).toFloat() else 0f
        val gy = Random.nextInt(bh)
        var y = 0
        while (y < bh) {
            val off = sin(y * 0.03f + t * 3f) * amp + 0.3f * sn * sin(t * 61f) + if (abs(y - gy) < 10) pop else 0f  // + rombo del motore
            val y2 = min(y + 3, bh)
            srcR.set(0, y, bw, y2); dstR.set(off * sc, y * sc, (bw + off) * sc, y2 * sc)
            canvas.drawBitmap(buf!!, srcR, dstR, null)
            y += 3
        }
        val W = width.toFloat(); val H = height.toFloat()
        p.style = Paint.Style.FILL; p.shader = null
        p.color = Color.argb(20, 255, 150, 40); canvas.drawRect(0f, 0f, W, H, p)          // viraggio caldo
        p.color = Color.argb(22, 0, 0, 0)
        var ly = 0f; while (ly < H) { canvas.drawRect(0f, ly, W, ly + 1.5f, p); ly += 4f }
        val hy = (t * 45f) % (H + 160f) - 80f                                               // barra di ronzio che scorre
        p.color = Color.argb(14, 0, 0, 0); canvas.drawRect(0f, hy, W, hy + 70f, p)
        p.color = Color.argb(55, 255, 255, 255)
        repeat(50) { val x = Random.nextFloat() * W; val yy = Random.nextFloat() * H; canvas.drawRect(x, yy, x + 2.5f, yy + 2.5f, p) }
        if (Random.nextInt(3) == 0) {
            p.color = Color.argb(150, 255, 255, 255)
            val x = Random.nextFloat() * W; val yy = Random.nextFloat() * H; canvas.drawRect(x, yy, x + 4f, yy + 2f, p)
        }
        canvas.drawRect(0f, 0f, W, H, vig)
        postInvalidateOnAnimation()
    }

    private fun buildBase(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); val rn = Random(7)
        val wf = w.toFloat(); val hf = h.toFloat()
        p.shader = LinearGradient(0f, 0f, 0f, hf, Color.rgb(108, 58, 29), Color.rgb(70, 35, 16), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, wf, hf, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f
        repeat(260) {                                   // venature del legno (lungo il lato maggiore)
            val y = rn.nextFloat() * hf
            p.color = if (rn.nextBoolean()) Color.argb(rn.nextInt(12, 42), 28, 12, 5) else Color.argb(rn.nextInt(10, 30), 170, 105, 60)
            c.drawLine(0f, y, wf, y + rn.nextInt(-8, 8), p)
        }
        val i = hf * 0.05f; val top = RectF(i, i, wf - i, hf - i)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, hf, Color.rgb(38, 38, 40), Color.rgb(20, 20, 22), Shader.TileMode.CLAMP)
        c.drawRoundRect(top, 6f, 6f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.color = Color.argb(7, 255, 255, 255)           // alluminio spazzolato
        var yy = top.top; while (yy < top.bottom) { c.drawLine(top.left, yy, top.right, yy, p); yy += 3f }
        p.strokeWidth = 2f; p.color = Color.argb(70, 220, 200, 170); c.drawRoundRect(top, 6f, 6f, p)
        p.style = Paint.Style.FILL
        return b
    }

    private fun fit(s: String, maxW: Float): String {
        val n = p.breakText(s, true, maxW, null)
        return if (n < s.length) s.take(max(0, n - 1)) + "…" else s
    }

    private fun key(c: Canvas, r: RectF, label: String, lit: Boolean, ts: Float) {
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, Color.rgb(70, 70, 75), Color.rgb(16, 16, 18), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 8f, 8f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.rgb(110, 110, 116); c.drawRoundRect(r, 8f, 8f, p)
        p.style = Paint.Style.FILL
        p.color = if (lit) Color.rgb(255, 175, 60) else Color.rgb(200, 200, 205)
        p.textSize = ts; p.textAlign = Paint.Align.CENTER
        c.drawText(label, r.centerX(), r.centerY() + ts * 0.35f, p)
        p.textAlign = Paint.Align.LEFT
    }

    private fun scene(c: Canvas, w: Float, h: Float) {
        c.drawBitmap(base!!, 0f, 0f, null)
        val cx = h * 0.62f; val cy = h * 0.5f; val r = h * 0.40f; val rp = r * 1.09f
        panelX = cx + rp * 1.1f + h * 0.12f
        val panelR = w - h * 0.075f; val pw = panelR - panelX
        val s = min(pw * 0.075f, h * 0.06f)
        p.style = Paint.Style.FILL

        // targhetta
        p.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        p.color = Color.rgb(205, 195, 172); p.textSize = s * 1.5f; p.letterSpacing = 0.2f
        c.drawText("GIGADISCO", panelX, h * 0.15f, p)
        p.textSize = s * 0.7f; p.letterSpacing = 0.12f; p.color = Color.rgb(145, 135, 118)
        c.drawText("STEREO HI-FI · MODEL 7A", panelX, h * 0.21f, p)
        p.letterSpacing = 0f

        // piatto in metallo con strobo (lampada a 50 Hz che pulsa)
        p.color = Color.argb(110, 0, 0, 0); c.drawCircle(cx + 5f, cy + 7f, rp, p)
        p.shader = RadialGradient(cx, cy, rp, intArrayOf(Color.rgb(150, 150, 158), Color.rgb(72, 72, 80), Color.rgb(125, 125, 133)),
            floatArrayOf(0f, 0.9f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rp, p); p.shader = null
        p.color = Color.argb((175 + 80 * sin(t * 20f)).toInt().coerceIn(0, 255), 235, 230, 215)
        for (i in 0 until 60) {
            val a = (i * 6f + angle) * 0.0174533f; val rr = (r + rp) / 2f
            c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr, 1.6f, p)
        }

        // disco leggermente eccentrico, con solchi, riflessi fissi, polvere e graffi che girano
        val ar = angle * 0.0174533f; val ecc = 1.3f * min(1f, spin / 3.3f)
        val ex = cx + ecc * cos(ar); val ey = cy + ecc * sin(ar)
        p.color = Color.rgb(14, 14, 16); c.drawCircle(ex, ey, r, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.argb(38, 255, 255, 255)
        var rr = r * 0.45f; while (rr < r - 3f) { c.drawCircle(ex, ey, rr, p); rr += 3.5f }
        p.strokeWidth = 16f; p.color = Color.argb(26, 255, 255, 255)
        rf.set(ex - r * 0.72f, ey - r * 0.72f, ex + r * 0.72f, ey + r * 0.72f)
        c.drawArc(rf, 205f, 38f, false, p); c.drawArc(rf, 25f, 38f, false, p)
        p.strokeWidth = 1f; p.color = Color.argb(70, 255, 255, 255)
        rf.set(ex - r * 0.8f, ey - r * 0.8f, ex + r * 0.8f, ey + r * 0.8f); c.drawArc(rf, angle + 40f, 12f, false, p)
        rf.set(ex - r * 0.62f, ey - r * 0.62f, ex + r * 0.62f, ey + r * 0.62f); c.drawArc(rf, angle + 200f, 7f, false, p)
        p.style = Paint.Style.FILL; p.color = Color.argb(110, 255, 255, 255)
        for (i in spA.indices) {
            val a = (spA[i] + angle) * 0.0174533f
            c.drawCircle(ex + cos(a) * r * spR[i], ey + sin(a) * r * spR[i], 1.2f, p)
        }

        // etichetta: base opaca + copertina al 100% (pennello dedicato, niente trasparenza)
        val lr = r * 0.40f
        p.color = Color.rgb(205, 90, 35); c.drawCircle(ex, ey, lr, p)
        val a0 = art
        if (a0 != null) {
            val sq = min(a0.width, a0.height)
            srcA.set((a0.width - sq) / 2, (a0.height - sq) / 2, (a0.width + sq) / 2, (a0.height + sq) / 2)
            c.save(); path.reset(); path.addCircle(ex, ey, lr, Path.Direction.CW); c.clipPath(path)
            c.rotate(angle, ex, ey)
            rf.set(ex - lr, ey - lr, ex + lr, ey + lr); c.drawBitmap(a0, srcA, rf, bmp)
            c.restore()
        }
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.argb(120, 0, 0, 0); c.drawCircle(ex, ey, lr, p)
        p.style = Paint.Style.FILL; p.color = Color.rgb(210, 210, 215); c.drawCircle(ex, ey, 3.5f, p)
        if (playing && Random.nextInt(25) == 0) {                                          // scoppiettio
            val ang = Random.nextFloat() * 6.28f; val d = r * (0.5f + Random.nextFloat() * 0.45f)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.argb(130, 255, 255, 255)
            c.drawLine(cx + cos(ang) * d, cy + sin(ang) * d, cx + cos(ang) * d + 5f, cy + sin(ang) * d + 2f, p)
            p.style = Paint.Style.FILL
        }

        // braccio: a riposo fuori dal bordo, scende con rimbalzo e scivola verso il centro con l'avanzare del brano
        val px = cx + rp * 1.1f; val py = cy - rp * 0.85f
        val oX = cx + r * 0.925f; val oY = cy - r * 0.09f; val iX = cx + r * 0.42f; val iY = cy - r * 0.04f
        val aOut = atan2(oY - py, oX - px); val aIn = atan2(iY - py, iX - px)
        val len = (hypot(oX - px, oY - py) + hypot(iX - px, iY - py)) / 2f
        val aPlay = aOut + (aIn - aOut) * progress()
        val a = (aOut - 0.75f) + (aPlay - (aOut - 0.75f)) * arm + (if (playing) sin(t * 9f) * 0.0015f else 0f)
        val dx = cos(a); val dy = sin(a); val tx = px + dx * len; val ty = py + dy * len
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 5f; p.color = Color.argb(75, 0, 0, 0); c.drawLine(px + 7f, py + 9f, tx + 7f, ty + 9f, p)
        p.color = Color.rgb(208, 208, 215); c.drawLine(px, py, tx, ty, p)
        p.strokeWidth = 17f; p.color = Color.rgb(58, 58, 64); c.drawLine(px - dx * 16f, py - dy * 16f, px - dx * 40f, py - dy * 40f, p)
        p.strokeWidth = 9f; p.color = Color.rgb(24, 24, 27); c.drawLine(tx - dx * 14f, ty - dy * 14f, tx, ty, p)
        p.style = Paint.Style.FILL; p.strokeCap = Paint.Cap.BUTT
        p.color = Color.rgb(90, 90, 98); c.drawCircle(px, py, 22f, p)
        p.color = Color.rgb(195, 195, 202); c.drawCircle(px, py, 15f, p)
        p.color = Color.rgb(60, 60, 66); c.drawCircle(px, py, 6f, p)

        // riflesso del coperchio antipolvere
        path.reset(); path.moveTo(0f, 0f); path.lineTo(w * 0.55f, 0f); path.lineTo(w * 0.3f, h); path.lineTo(0f, h); path.close()
        p.color = Color.argb(14, 255, 255, 255); c.drawPath(path, p)

        // cartellino con titolo
        val card = RectF(panelX, h * 0.28f, panelR, h * 0.46f)
        p.color = Color.rgb(236, 224, 190); c.drawRect(card, p)
        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.color = Color.rgb(35, 22, 15); p.textSize = s * 1.1f
        c.drawText(fit(title.uppercase(), card.width() - 24f), card.left + 12f, card.top + card.height() * 0.46f, p)
        p.textSize = s * 0.8f; p.color = Color.rgb(105, 62, 40)
        c.drawText(fit(artist.uppercase(), card.width() - 24f), card.left + 12f, card.top + card.height() * 0.82f, p)

        // tasti
        val kg = pw * 0.03f; val kw = (pw - 3 * kg) / 4f
        val kl = arrayOf("<<", "33", "45", ">>")
        for (i in 0..3) {
            keys[i].set(panelX + i * (kw + kg), h * 0.54f, panelX + i * (kw + kg) + kw, h * 0.67f)
            key(c, keys[i], kl[i], (i == 1 && !rpm45) || (i == 2 && rpm45), s * 1.1f)
        }
        keys[4].set(panelX + pw * 0.1f, h * 0.74f, panelR - pw * 0.1f, h * 0.86f)
        key(c, keys[4], if (playing) "STOP" else "START", false, s * 1.1f)

        // spia
        if (playing) { p.color = Color.argb(70, 255, 150, 40); c.drawCircle(panelX + 10f, h * 0.935f, 13f, p) }
        p.color = if (playing) Color.rgb(255, 170, 50) else Color.rgb(90, 45, 15); c.drawCircle(panelX + 10f, h * 0.935f, 6f, p)
        p.color = Color.rgb(145, 135, 118); p.textSize = s * 0.7f; p.letterSpacing = 0.15f
        c.drawText("POWER", panelX + 30f, h * 0.945f, p); p.letterSpacing = 0f
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) {
            val x = e.x / sc; val y = e.y / sc
            when {
                keys[0].contains(x, y) -> onPrev()
                keys[1].contains(x, y) -> rpm45 = false
                keys[2].contains(x, y) -> rpm45 = true
                keys[3].contains(x, y) -> onNext()
                keys[4].contains(x, y) -> onPlay()
                x < panelX -> onPlay()                   // tocca disco o braccio: alza/abbassa la puntina
            }
        }
        return true
    }
}
