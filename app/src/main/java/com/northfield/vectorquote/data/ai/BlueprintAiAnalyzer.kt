package com.northfield.vectorquote.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.vectorquote.domain.AiBlueprintEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream

class BlueprintAiAnalyzer(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun analyzeDrawing(
        imageUri: Uri?,
        rfqTextNotes: String,
    ): AiBlueprintEstimate = withContext(Dispatchers.IO) {
        val bitmap = imageUri?.let { loadScaledBitmap(it) }
        val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

        if (hasFirebase) {
            val remote = runCatching { callGeminiFlash(bitmap, rfqTextNotes) }.getOrNull()
            if (remote != null) return@withContext remote
        }

        buildDeterministicFallback(rfqTextNotes, hasBitmap = bitmap != null)
    }

    private suspend fun callGeminiFlash(
        bitmap: Bitmap?,
        rfqNotes: String,
    ): AiBlueprintEstimate? {
        val model = Firebase.ai.generativeModel("gemini-2.5-flash")
        val prompt = """
            You are a CNC/laser/plasma fabrication quoting engineer.
            Analyze the shop sketch, engineering drawing, or RFQ notes below and return ONLY valid JSON
            matching this exact schema (no markdown fences):
            {
              "partName": "string",
              "widthMm": number,
              "heightMm": number,
              "estimatedPerimeterMm": number,
              "holeCount": integer,
              "materialGrade": "string",
              "thicknessMm": number,
              "recommendedProcess": "CO2 Laser | Fiber Laser | CNC Router | CNC Plasma",
              "toleranceNotes": "string",
              "confidenceLabel": "High | Medium | Rough"
            }
            RFQ Notes: $rfqNotes
        """.trimIndent()

        val response = if (bitmap != null) {
            model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                },
            )
        } else {
            model.generateContent(prompt)
        }

        val rawText = response.text?.trim() ?: return null
        val cleanedJson = extractJsonObject(rawText) ?: return null
        return runCatching {
            json.decodeFromString<AiBlueprintEstimate>(cleanedJson).copy(isOfflinePreview = false)
        }.getOrNull()
    }

    private fun extractJsonObject(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return raw.substring(start, end + 1)
    }

    internal fun buildDeterministicFallback(
        rfqNotes: String,
        hasBitmap: Boolean,
    ): AiBlueprintEstimate {
        val normalized = rfqNotes.lowercase()
        val dimMatch = Regex("(\\d{2,4})\\s*[xX*]\\s*(\\d{2,4})").find(rfqNotes)
        val w = dimMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 160.0
        val h = dimMatch?.groupValues?.getOrNull(2)?.toDoubleOrNull() ?: 110.0
        val holes = Regex("(\\d{1,2})\\s*(?:hole|holes|bore|m6|m8)").find(normalized)
            ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 4
        val material = when {
            normalized.contains("alum") || normalized.contains("6061") -> "Aluminum 6061-T6"
            normalized.contains("stainless") || normalized.contains("304") -> "Stainless 304"
            normalized.contains("birch") || normalized.contains("ply") -> "Baltic Birch Plywood"
            normalized.contains("acrylic") -> "Cast Acrylic"
            else -> "Mild Steel A36"
        }
        val process = when {
            normalized.contains("plasma") -> "CNC Plasma"
            normalized.contains("router") || normalized.contains("birch") -> "CNC Router"
            normalized.contains("fiber") || normalized.contains("steel") -> "Fiber Laser"
            else -> "CO2 Laser"
        }
        val perimeter = 2.0 * (w + h) + (holes * 25.13)
        return AiBlueprintEstimate(
            partName = if (hasBitmap) {
                "Sketch_Estimate_${w.toInt()}x${h.toInt()}"
            } else {
                "RFQ_Part_${w.toInt()}x${h.toInt()}"
            },
            widthMm = w,
            heightMm = h,
            estimatedPerimeterMm = perimeter,
            holeCount = holes,
            materialGrade = material,
            thicknessMm = 3.0,
            recommendedProcess = process,
            toleranceNotes = "Offline shop estimator preview (+/- 0.25 mm general laser/CNC tolerance)",
            confidenceLabel = if (hasBitmap) "Medium" else "Rough",
            isOfflinePreview = true,
        )
    }

    private fun loadScaledBitmap(uri: Uri): Bitmap? {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                val maxBytes = 8 * 1024 * 1024
                var read = stream.read(buf)
                while (read > 0 && total < maxBytes) {
                    val toWrite = minOf(read, maxBytes - total)
                    out.write(buf, 0, toWrite)
                    total += toWrite
                    read = stream.read(buf)
                }
                out.toByteArray()
            } ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
            var sample = 1
            while (opts.outWidth / sample > 1280 || opts.outHeight / sample > 1280) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        }.getOrNull()
    }
}
