package com.beatverse.app.audio

import android.content.Context
import android.graphics.*
import com.beatverse.app.domain.model.BeatProject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.sin

object ShareCardExporter {
    fun exportCardPng(context: Context, project: BeatProject, producerName: String): Result<File> = runCatching {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palettes = listOf(
            intArrayOf(0xFF1A0E33.toInt(), 0xFF9D4EDD.toInt(), 0xFF00F5D4.toInt()),
            intArrayOf(0xFF280D08.toInt(), 0xFFFF6D00.toInt(), 0xFFFFBE0B.toInt()),
            intArrayOf(0xFF061B2E.toInt(), 0xFF00BBF9.toInt(), 0xFF00F5D4.toInt()),
            intArrayOf(0xFF240929.toInt(), 0xFFF72585.toInt(), 0xFF4CC9F0.toInt())
        )
        val cols = palettes[project.cover.paletteIndex % palettes.size]
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), cols[0], 0xFF090A10.toInt(), Shader.TileMode.CLAMP)
        })
        val artPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6f; color = cols[2]; alpha = 170 }
        for (r in 1..4) canvas.drawCircle(540f, 430f, r * 68f, artPaint)
        canvas.drawCircle(540f, 430f, 110f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(360f, 250f, 720f, 610f, cols[1], cols[2], Shader.TileMode.CLAMP)
        })
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cols[2]; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 32) {
            val x = 140f + i * 25.5f
            val h = 35f + abs(sin(i * 0.45 + project.bpm * 0.1)).toFloat() * 110f
            canvas.drawLine(x, 730f - h / 2f, x, 730f + h / 2f, barPaint)
        }
        canvas.drawText(project.cover.title.take(24), 540f, 865f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 66f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        canvas.drawText("${project.genre.title} • ${project.bpm} BPM • $producerName", 540f, 925f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cols[2]; textSize = 34f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        canvas.drawText("BEATVERSE ile üretildi • %100 Özgün CC0 Müzik", 540f, 1005f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9BA3C2.toInt(); textSize = 26f; textAlign = Paint.Align.CENTER
        })
        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val file = File(dir, "beatverse_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }
}
