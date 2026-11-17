package com.example.gigadisco

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

/** Giradischi hi-fi domestico anni '70: plinto in noce, piatto con strobo, braccio e testina. */
class TurntableView(c: Context) : View(c) {
    var title = "Collego a Spotify..."
    var artist = ""
    var playing = false
    var art: Bitmap? = null
    var onPrev: () -> Unit = {}
    var onPlay: () -> Unit = {}
    var onNext: () -> Unit = {}

    private val sc = 2f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vig = Paint()
    private var buf: Bitmap? = null
    private var bc: Canvas? = null
    private var base: Bitmap? = null
    private var t = 0f
    private var angle = 0f
    private var spin = 0f      // velocità attuale (inerzia del piatto)
    private var arm = 0f       // 0 = braccio a riposo, 1 = puntina sul disco
    private var rpm45 = false
    private val keys = Array(5) { RectF() }   // <<, 33, 45, >>, start/stop
    private val path = Path()
    private val srcR = Rect()
    private val dstR = RectF()

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        vig.shader = RadialGradient(w / 2f, h / 2f, h * 0.75f,
            intArrayOf(Color.TRANSPARENT, Color.argb(170, 12, 5, 0)), null, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val bw = (width / sc).toInt(); val bh = (height / sc).toInt()
        if (bw <= 0 || bh <= 0) return
        if (buf?.width != bw || buf?.height != bh) {
            buf?.recycle(); buf = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888); bc = Canvas(buf!!)
            base?.recycle(); base = buildBase(bw, bh)
        }
        t += 0.016f
        spin += ((if (playing) (if (rpm45) 4.5f else 3.3f) else 0f) - spin) * 0.03f
        angle = (angle + spin) % 360f
        arm += ((if (playing) 1f else 0f) - arm) * 0.05f
        scene(bc!!, bw.toFloat(), bh.toFloat())

        // wow & flutter: leggera ondulazione, più marcata quando il piatto gira
        val amp = 0.15f + 0.5f * min(1f, spin / 3.3f)
        val pop = if (Random.nextInt(400) == 0) Random.nextInt(-6, 6).toFloat() else 0f
        val gy = Random.nextInt(bh)
        var y = 0
        while (y < bh) {
            val off = sin(y * 0.03f + t * 3f) * amp + if (abs(y - gy) < 10) pop else 0f
            val y2 = min(y + 3, bh)
            srcR.set(0, y, bw, y2); dstR.set(off * sc, y * sc, (bw + off) * sc, y2 * sc)
            canvas.drawBitmap(buf!!, srcR, dstR, null)
            y += 3
        }
        val W = width.toFloat(); val H = height.toFloat()
        p.style = Paint.Style.FILL; p.shader = null
        p.color = Color.argb(24, 255, 150, 40); canvas.drawRect(0f, 0f, W, H, p)      // viraggio caldo
        p.color = Color.argb(35, 0, 0, 0)
        var ly = 0f; while (ly < H) { canvas.drawRect(0f, ly, W, ly + 1.5f, p); ly += 4f }
        p.color = Color.argb(60, 255, 255, 255)                                         // grana
        repeat(40) { val x = Random.nextFloat() * W; val yy = Random.nextFloat() * H; canvas.drawRect(x, yy, x + 2.5f, yy + 2.5f, p) }
        if (Random.nextInt(3) == 0) {                                                   // polvere
            p.color = Color.argb(150, 255, 255, 255)
            val x = Random.nextFloat() * W; val yy = Random.nextFloat() * H; canvas.drawRect(x, yy, x + 4f, yy + 2f, p)
        }
        canvas.drawRect(0f, 0f, W, H, vig)
        postInvalidateOnAnimation()
    }

    private fun buildBase(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); val rnd = Random(7)
        val wf = w.toFloat(); val hf = h.toFloat()
        p.shader = LinearGradient(0f, 0f, wf, 0f, Color.rgb(104, 56, 28), Color.rgb(72, 36, 17), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, wf, hf, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f
        repeat(300) {                                   // venature del legno
            val x = rnd.nextFloat() * wf
            p.color = if (rnd.nextBoolean()) Color.argb(rnd.nextInt(12, 42), 28, 12, 5) else Color.argb(rnd.nextInt(10, 30), 170, 105, 60)
            c.drawLine(x, 0f, x + rnd.nextInt(-8, 8), hf, p)
        }
        val i = wf * 0.04f; val top = RectF(i, i, wf - i, hf - i)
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

    private fun key(c: Canvas, r: RectF, label: String, lit: Boolean, w: Float) {
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, Color.rgb(70, 70, 75), Color.rgb(16, 16, 18), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 8f, 8f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.rgb(110, 110, 116); c.drawRoundRect(r, 8f, 8f, p)
        p.style = Paint.Style.FILL
        p.color = if (lit) Color.rgb(255, 175, 60) else Color.rgb(200, 200, 205)
        p.textSize = w * 0.05f; p.textAlign = Paint.Align.CENTER
        c.drawText(label, r.centerX(), r.centerY() + p.textSize * 0.35f, p)
        p.textAlign = Paint.Align.LEFT
    }

    private fun scene(c: Canvas, w: Float, h: Float) {
        c.drawBitmap(base!!, 0f, 0f, null)
        val cx = w / 2f; val cy = h * 0.34f; val r = w * 0.36f; val rp = r * 1.09f
        p.style = Paint.Style.FILL

        // targhetta
        p.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        p.color = Color.rgb(205, 195, 172); p.textSize = w * 0.05f; p.letterSpacing = 0.2f
        c.drawText("GIGADISCO", w * 0.09f, h * 0.075f, p)
        p.textSize = w * 0.026f; p.letterSpacing = 0.12f; p.color = Color.rgb(145, 135, 118)
        c.drawText("STEREO HI-FI · MODEL 7A", w * 0.09f, h * 0.093f, p)
        p.letterSpacing = 0f

        // piatto in metallo con strobo
        p.color = Color.argb(110, 0, 0, 0); c.drawCircle(cx + 5f, cy + 7f, rp, p)
        p.shader = RadialGradient(cx, cy, rp, intArrayOf(Color.rgb(150, 150, 158), Color.rgb(72, 72, 80), Color.rgb(125, 125, 133)),
            floatArrayOf(0f, 0.9f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rp, p); p.shader = null
        p.color = Color.rgb(235, 230, 215)
        for (i in 0 until 60) {
            val a = Math.toRadians((i * 6f + angle).toDouble()); val rr = (r + rp) / 2f
            c.drawCircle(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat(), 1.6f, p)
        }

        // disco in vinile: solchi e riflessi fissi, etichetta che ruota
        p.color = Color.rgb(14, 14, 16); c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.argb(38, 255, 255, 255)
        var rr = r * 0.45f; while (rr < r - 3f) { c.drawCircle(cx, cy, rr, p); rr += 3.5f }
        p.strokeWidth = 16f; p.color = Color.argb(26, 255, 255, 255)
        val ov = RectF(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f)
        c.drawArc(ov, 205f, 38f, false, p); c.drawArc(ov, 25f, 38f, false, p)
        p.style = Paint.Style.FILL
        val lr = r * 0.38f
        c.save(); path.reset(); path.addCircle(cx, cy, lr, Path.Direction.CW); c.clipPath(path)
        c.rotate(angle, cx, cy)
        val a0 = art
        if (a0 != null) c.drawBitmap(a0, null, RectF(cx - lr, cy - lr, cx + lr, cy + lr), p)
        else { p.color = Color.rgb(205, 90, 35); c.drawCircle(cx, cy, lr, p) }
        c.restore()
        p.color = Color.rgb(210, 210, 215); c.drawCircle(cx, cy, 4f, p)
        if (playing && Random.nextInt(25) == 0) {                                   // scoppietto
            val ang = Random.nextFloat() * 6.28f; val d = r * (0.5f + Random.nextFloat() * 0.45f)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.argb(130, 255, 255, 255)
            c.drawLine(cx + cos(ang) * d, cy + sin(ang) * d, cx + cos(ang) * d + 5f, cy + sin(ang) * d + 2f, p)
            p.style = Paint.Style.FILL
        }

        // braccio: puntina sul disco quando suona, a riposo fuori dal bordo quando è fermo
        val px = cx + rp * 0.98f; val py = cy - rp * 0.9f
        val tx0 = cx + r * 0.45f; val ty0 = cy - r * 0.05f
        val aPlay = atan2(ty0 - py, tx0 - px); val len = hypot(tx0 - px, ty0 - py)
        val a = (aPlay - 0.75f) + 0.75f * arm + sin(t * 0.5f) * 0.004f * arm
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

        // riflesso del coperchio
        path.reset(); path.moveTo(0f, 0f); path.lineTo(w * 0.6f, 0f); path.lineTo(w * 0.2f, h * 0.62f); path.lineTo(0f, h * 0.62f); path.close()
        p.color = Color.argb(14, 255, 255, 255); c.drawPath(path, p)

        // cartellino con titolo
        val card = RectF(w * 0.10f, h * 0.585f, w * 0.90f, h * 0.675f)
        p.color = Color.rgb(236, 224, 190); c.drawRect(card, p)
        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.color = Color.rgb(35, 22, 15); p.textSize = w * 0.05f
        c.drawText(fit(title.uppercase(), card.width() - 28f), card.left + 14f, card.top + card.height() * 0.46f, p)
        p.textSize = w * 0.037f; p.color = Color.rgb(105, 62, 40)
        c.drawText(fit(artist.uppercase(), card.width() - 28f), card.left + 14f, card.top + card.height() * 0.82f, p)

        // tasti
        val kw = w * 0.19f; val kg = w * 0.03f; val kx0 = (w - 4 * kw - 3 * kg) / 2f
        val kl = arrayOf("<<", "33", "45", ">>")
        for (i in 0..3) {
            keys[i].set(kx0 + i * (kw + kg), h * 0.70f, kx0 + i * (kw + kg) + kw, h * 0.77f)
            key(c, keys[i], kl[i], (i == 1 && !rpm45) || (i == 2 && rpm45), w)
        }
        keys[4].set(w * 0.22f, h * 0.81f, w * 0.78f, h * 0.88f)
        key(c, keys[4], if (playing) "STOP" else "START", false, w)

        // spia
        if (playing) { p.color = Color.argb(70, 255, 150, 40); c.drawCircle(w * 0.12f, h * 0.935f, 13f, p) }
        p.color = if (playing) Color.rgb(255, 170, 50) else Color.rgb(90, 45, 15); c.drawCircle(w * 0.12f, h * 0.935f, 6f, p)
        p.color = Color.rgb(145, 135, 118); p.textSize = w * 0.03f; p.letterSpacing = 0.15f
        c.drawText("POWER", w * 0.17f, h * 0.94f, p); p.letterSpacing = 0f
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
                y < height / sc * 0.56f -> onPlay()      // tocca disco o braccio: alza/abbassa la puntina
            }
        }
        return true
    }
}
