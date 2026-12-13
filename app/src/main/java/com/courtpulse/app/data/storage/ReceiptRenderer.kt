package com.courtpulse.app.data.storage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.io.ByteArrayOutputStream

/** Draws a booking receipt as a PNG (user content: it goes to Download/CourtPulse). */
object ReceiptRenderer {
    data class Receipt(
        val title: String,
        val codeLabel: String,
        val code: String,
        val rows: List<Pair<String, String>>,
        val footer: String,
        val rtl: Boolean,
    )

    private const val W = 1080
    private const val H = 1700
    private const val PAD = 96f
    private val BG = 0xFF0B1210.toInt()
    private val CARD = 0xFF141E1A.toInt()
    private val PRIMARY = 0xFF4ADE80.toInt()
    private val ON = 0xFFE7F1EB.toInt()
    private val MUTED = 0xFF9DB0A6.toInt()
    private val DIVIDER = 0xFF2A3833.toInt()

    /** null if drawing fails (e.g. out of memory): the caller reports it, the app doesn't crash. */
    fun renderPng(r: Receipt): ByteArray? = try {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        try {
            draw(Canvas(bmp), r)
            val out = ByteArrayOutputStream()
            if (bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) out.toByteArray() else null
        } finally {
            bmp.recycle()
        }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    private fun draw(c: Canvas, r: Receipt) {
        c.drawColor(BG)
        val card = RectF(PAD / 2, PAD / 2, W - PAD / 2, H - PAD / 2)
        c.drawRoundRect(card, 48f, 48f, fill(CARD))
        c.drawRoundRect(card, 48f, 48f, fill(PRIMARY).apply { style = Paint.Style.STROKE; strokeWidth = 4f; alpha = 110 })

        val startX = if (r.rtl) W - PAD else PAD
        val align = if (r.rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val maxW = W - 2 * PAD
        var y = 200f

        val title = text(56f, ON, align, bold = true)
        c.drawText(fit(r.title, title, maxW), startX, y, title)
        y += 150f
        val codeLabel = text(40f, MUTED, Paint.Align.CENTER)
        c.drawText(fit(r.codeLabel, codeLabel, maxW), W / 2f, y, codeLabel)
        y += 190f
        val code = text(160f, PRIMARY, Paint.Align.CENTER, bold = true, mono = true).apply { letterSpacing = 0.08f }
        c.drawText(r.code, W / 2f, y, code)
        y += 90f
        c.drawLine(PAD, y, W - PAD, y, fill(DIVIDER).apply { strokeWidth = 3f })

        val label = text(38f, MUTED, align)
        val value = text(48f, ON, align, bold = true)
        for ((l, v) in r.rows) {
            y += 100f
            c.drawText(fit(l, label, maxW), startX, y, label)
            y += 64f
            c.drawText(fit(v, value, maxW), startX, y, value)
        }
        val footer = text(38f, MUTED, Paint.Align.CENTER)
        c.drawText(fit(r.footer, footer, maxW), W / 2f, H - PAD - 40f, footer)
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun text(size: Float, color: Int, align: Paint.Align, bold: Boolean = false, mono: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            textAlign = align
            typeface = Typeface.create(if (mono) Typeface.MONOSPACE else Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    /** Cuts a too-long value with an ellipsis instead of drawing past the card. */
    private fun fit(s: String, p: Paint, maxW: Float): String {
        if (p.measureText(s) <= maxW) return s
        var t = s
        while (t.isNotEmpty() && p.measureText("$t…") > maxW) t = t.dropLast(1)
        return "$t…"
    }
}
