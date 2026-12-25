package com.example.media

import com.example.model.AspectRatioOption
import com.example.model.ColorFilterPreset
import com.example.model.ColorLutPreset
import com.example.model.StudioProject
import com.example.model.ToneCurveValues
import com.example.model.TransitionPreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.roundToInt

/**
 * Pure JVM-testable Project Interchange Engine supporting:
 * 1. Final Cut Pro X XML v1.10 (.fcpxml) export for DaVinci Resolve / Premiere / FCP round-tripping
 * 2. Compact shareable VN/CapCut-style Template Edit Codes (CE1:...) preserving LUTs, Curves,
 *    Transitions, Aspect Ratio, Audio Loudness, and Clip Speeds.
 */
object ProjectInterchangeEngine {

    data class DecodedTemplateSpec(
        val title: String,
        val aspectRatio: AspectRatioOption,
        val filterPreset: ColorFilterPreset,
        val lutPreset: ColorLutPreset,
        val transitionPreset: TransitionPreset,
        val transitionDurationMs: Long,
        val loudnessStandard: LoudnessTargetStandard,
        val masterCurve: ToneCurveValues,
        val redCurve: ToneCurveValues,
        val greenCurve: ToneCurveValues,
        val blueCurve: ToneCurveValues,
        val clipSpeeds: List<Float>
    )

    fun generateFcpxml(project: StudioProject): String {
        val (w, h) = when (project.aspectRatio) {
            AspectRatioOption.RATIO_9_16 -> 1080 to 1920
            AspectRatioOption.RATIO_1_1 -> 1080 to 1080
            AspectRatioOption.RATIO_4_5 -> 1080 to 1350
            AspectRatioOption.RATIO_21_9 -> 2520 to 1080
            else -> 1920 to 1080
        }
        val totalFrames = ((project.totalDurationMs.coerceAtLeast(1000L) * 30L) / 1000L).coerceAtLeast(30L)
        val sb = StringBuilder(2048)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<!DOCTYPE fcpxml>\n")
        sb.append("<fcpxml version=\"1.10\">\n")
        sb.append("  <resources>\n")
        sb.append("    <format id=\"r1\" name=\"FFVideoFormat${h}p30\" frameDuration=\"100/3000s\" width=\"$w\" height=\"$h\" colorSpace=\"1-1-1 (Rec. 709)\"/>\n")
        project.clips.forEachIndexed { idx, clip ->
            val assetId = "r${idx + 2}"
            val safeName = escapeXml(clip.displayName)
            val safeUri = escapeXml(clip.uriString)
            val srcDurS = toRationalSeconds(clip.sourceDurationMs)
            sb.append("    <asset id=\"$assetId\" name=\"$safeName\" src=\"$safeUri\" start=\"0s\" duration=\"$srcDurS\" hasVideo=\"1\" hasAudio=\"${if (clip.isImage || clip.isMuted) 0 else 1}\" format=\"r1\"/>\n")
        }
        if (!project.audioTrackUriString.isNullOrBlank()) {
            val bgmId = "r${project.clips.size + 2}"
            sb.append("    <asset id=\"$bgmId\" name=\"${escapeXml(project.audioTrackTitle ?: "BGM")}\" src=\"${escapeXml(project.audioTrackUriString)}\" start=\"0s\" duration=\"${toRationalSeconds(project.totalDurationMs)}\" hasVideo=\"0\" hasAudio=\"1\"/>\n")
        }
        sb.append("    <effect id=\"eff_tr\" name=\"Create Edit Transition\" uid=\".../Transitions.localized/Dissolves.localized/Cross Dissolve.motn\"/>\n")
        sb.append("  </resources>\n")
        sb.append("  <library>\n")
        sb.append("    <event name=\"Create Edit Export\">\n")
        sb.append("      <project name=\"${escapeXml(project.title)}\">\n")
        sb.append("        <sequence format=\"r1\" duration=\"${totalFrames * 100}/3000s\" tcStart=\"0s\" tcFormat=\"NDF\">\n")
        sb.append("          <spine>\n")
        var offsetMs = 0L
        project.clips.forEachIndexed { idx, clip ->
            val assetId = "r${idx + 2}"
            val editedDurMs = clip.editedDurationMs.coerceAtLeast(250L)
            sb.append(
                "            <asset-clip ref=\"$assetId\" offset=\"${toRationalSeconds(offsetMs)}\" name=\"${escapeXml(clip.displayName)}\" start=\"${toRationalSeconds(clip.trimStartMs)}\" duration=\"${toRationalSeconds(editedDurMs)}\">\n"
            )
            if (idx < project.clips.lastIndex && clip.transitionOut.isActive) {
                val trDur = clip.transitionOut.durationMs.coerceIn(200L, editedDurMs)
                sb.append("              <transition name=\"${escapeXml(clip.transitionOut.preset.displayName)}\" offset=\"${toRationalSeconds((editedDurMs - trDur / 2).coerceAtLeast(0L))}\" duration=\"${toRationalSeconds(trDur)}\">\n")
                sb.append("                <filter-video ref=\"eff_tr\" name=\"Transition\"/>\n")
                sb.append("              </transition>\n")
            }
            sb.append("            </asset-clip>\n")
            offsetMs += editedDurMs
        }
        sb.append("          </spine>\n")
        if (!project.audioTrackUriString.isNullOrBlank()) {
            val bgmId = "r${project.clips.size + 2}"
            sb.append("          <audio-role-source>\n")
            sb.append("            <asset-clip ref=\"$bgmId\" lane=\"-1\" offset=\"${toRationalSeconds(project.audioStartOffsetMs)}\" duration=\"${toRationalSeconds(project.totalDurationMs)}\"/>\n")
            sb.append("          </audio-role-source>\n")
        }
        sb.append("        </sequence>\n")
        sb.append("      </project>\n")
        sb.append("    </event>\n")
        sb.append("  </library>\n")
        sb.append("</fcpxml>\n")
        return sb.toString()
    }

    fun encodeTemplateShareCode(project: StudioProject): String {
        val leadClip = project.clips.firstOrNull()
        val cg = leadClip?.colorGrading
        val tr = leadClip?.transitionOut
        val root = JSONObject().apply {
            put("v", 1)
            put("t", project.title.take(40))
            put("ar", project.aspectRatio.id)
            put("flt", (leadClip?.filterPreset ?: ColorFilterPreset.ORIGINAL).id)
            put("lut", (cg?.lutPreset ?: ColorLutPreset.NONE).id)
            put("tr", (tr?.preset ?: TransitionPreset.NONE).id)
            put("trD", tr?.durationMs ?: 600L)
            put("lufs", project.loudnessStandard.name)
            put("cm", encodeCurve(cg?.masterCurve ?: ToneCurveValues()))
            put("cr", encodeCurve(cg?.redCurve ?: ToneCurveValues()))
            put("cg", encodeCurve(cg?.greenCurve ?: ToneCurveValues()))
            put("cb", encodeCurve(cg?.blueCurve ?: ToneCurveValues()))
            put("spd", JSONArray().apply {
                project.clips.take(12).forEach { put(it.speed.toDouble()) }
            })
        }
        val rawBytes = root.toString().toByteArray(Charsets.UTF_8)
        val compressed = ByteArrayOutputStream().use { baos ->
            GZIPOutputStream(baos).use { gz -> gz.write(rawBytes) }
            baos.toByteArray()
        }
        return "CE1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
    }

    fun decodeTemplateShareCode(code: String): DecodedTemplateSpec? {
        val trimmed = code.trim()
        if (!trimmed.startsWith("CE1:")) return null
        return runCatching {
            val payload = Base64.getUrlDecoder().decode(trimmed.removePrefix("CE1:"))
            val jsonStr = GZIPInputStream(ByteArrayInputStream(payload)).bufferedReader(Charsets.UTF_8).readText()
            val obj = JSONObject(jsonStr)
            val spdArr = obj.optJSONArray("spd")
            val speeds = buildList {
                if (spdArr != null) {
                    for (i in 0 until spdArr.length()) {
                        add(spdArr.optDouble(i, 1.0).toFloat().coerceIn(0.25f, 4.0f))
                    }
                }
            }
            DecodedTemplateSpec(
                title = obj.optString("t", "Imported Template"),
                aspectRatio = AspectRatioOption.entries.find { it.id == obj.optString("ar") }
                    ?: AspectRatioOption.ORIGINAL,
                filterPreset = ColorFilterPreset.entries.find { it.id == obj.optString("flt") }
                    ?: ColorFilterPreset.ORIGINAL,
                lutPreset = ColorLutPreset.entries.find { it.id == obj.optString("lut") }
                    ?: ColorLutPreset.NONE,
                transitionPreset = TransitionPreset.entries.find { it.id == obj.optString("tr") }
                    ?: TransitionPreset.NONE,
                transitionDurationMs = obj.optLong("trD", 600L).coerceIn(200L, 2500L),
                loudnessStandard = LoudnessTargetStandard.entries.find { it.name == obj.optString("lufs") }
                    ?: LoudnessTargetStandard.OFF,
                masterCurve = decodeCurve(obj.optJSONArray("cm")),
                redCurve = decodeCurve(obj.optJSONArray("cr")),
                greenCurve = decodeCurve(obj.optJSONArray("cg")),
                blueCurve = decodeCurve(obj.optJSONArray("cb")),
                clipSpeeds = speeds
            )
        }.getOrNull()
    }

    private fun encodeCurve(c: ToneCurveValues): JSONArray = JSONArray().apply {
        put(c.y0.toDouble()); put(c.y1.toDouble()); put(c.y2.toDouble()); put(c.y3.toDouble()); put(c.y4.toDouble())
    }

    private fun decodeCurve(arr: JSONArray?): ToneCurveValues {
        if (arr == null || arr.length() < 5) return ToneCurveValues()
        return ToneCurveValues(
            y0 = arr.optDouble(0, 0.0).toFloat().coerceIn(0f, 1f),
            y1 = arr.optDouble(1, 0.25).toFloat().coerceIn(0f, 1f),
            y2 = arr.optDouble(2, 0.50).toFloat().coerceIn(0f, 1f),
            y3 = arr.optDouble(3, 0.75).toFloat().coerceIn(0f, 1f),
            y4 = arr.optDouble(4, 1.0).toFloat().coerceIn(0f, 1f)
        )
    }

    private fun toRationalSeconds(ms: Long): String {
        val frames = ((ms.coerceAtLeast(0L) * 30.0) / 1000.0).roundToInt().coerceAtLeast(0)
        return "${frames * 100}/3000s"
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
