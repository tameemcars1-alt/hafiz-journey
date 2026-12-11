package com.hafiz.journey.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.hafiz.journey.R
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** يرسم شهادة إتمام حفظ سورة كصورة ويفتح نافذة المشاركة (واتساب، طباعة، حفظ…) */
object Certificate {

    fun share(context: Context, surah: String, childName: String) {
        val file = render(context, surah, childName)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "مشاركة الشهادة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun render(context: Context, surah: String, childName: String): File {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FFFDF6"))

        val gold = Color.parseColor("#C98A12")
        val ink = Color.parseColor("#10332B")
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = gold }
        border.strokeWidth = 14f
        c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 48f, 48f, border)
        border.strokeWidth = 4f
        c.drawRoundRect(RectF(72f, 72f, w - 72f, h - 72f), 36f, 36f, border)

        // نجمة
        val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2B544") }
        c.drawPath(starPath(w / 2f, 270f, 110f, 48f), star)

        val bold: Typeface = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD

        var y = 440f
        y = drawCentered(c, "شهادة إتمام حفظ", 60f, gold, Typeface.DEFAULT_BOLD, w, y) + 40f
        y = drawCentered(c, "سورة $surah", 120f, ink, bold, w, y) + 50f
        y = drawCentered(c, "تُمنح للبطل", 50f, Color.parseColor("#4F665F"), Typeface.DEFAULT, w, y) + 10f
        y = drawCentered(c, childName.ifBlank { "الحافظ الصغير" }, 96f, ink, bold, w, y) + 50f
        y = drawCentered(c, "بارك الله فيك وجعلك من أهل القرآن", 46f, ink, Typeface.DEFAULT, w, y) + 60f
        drawCentered(
            c, LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd")),
            40f, Color.parseColor("#4F665F"), Typeface.DEFAULT, w, y,
        )
        drawCentered(c, "رحلة الحافظ", 40f, gold, Typeface.DEFAULT_BOLD, w, h - 170f)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, "certificate.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return out
    }

    /** يكتب نصاً في المنتصف ويرجع أسفل النص */
    private fun drawCentered(c: Canvas, text: String, size: Float, color: Int, tf: Typeface, w: Int, top: Float): Float {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = tf }
        val width = w - 200
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        c.save()
        c.translate(100f, top)
        layout.draw(c)
        c.restore()
        return top + layout.height
    }

    private fun starPath(cx: Float, cy: Float, outer: Float, inner: Float): android.graphics.Path {
        val path = android.graphics.Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outer else inner
            val a = Math.toRadians((-90 + i * 36).toDouble())
            val x = cx + (r * Math.cos(a)).toFloat()
            val y = cy + (r * Math.sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
