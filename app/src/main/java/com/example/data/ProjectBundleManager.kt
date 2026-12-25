package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.model.AspectRatioOption
import com.example.model.StudioProject
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExportedProjectBundle(
    val zipFile: File,
    val shareUri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val bundledMediaCount: Int
)

/**
 * Self-contained shareable `.zip` project bundle exporter & importer.
 * Packages `manifest.json`, `project.json`, and all local/content media assets
 * (clips, overlays, voiceovers, BGM, custom stickers, custom fonts, .cube LUTs, logos)
 * using Play-Policy-compliant `FileProvider` URIs and `OpenDocument` restore.
 */
object ProjectBundleManager {

    private const val BUNDLE_FORMAT_V1 = "create_edit_bundle_v1"
    private const val BUNDLE_URI_PREFIX = "bundle://media/"

    /**
     * Pure JVM-testable collector returning all unique external/local media URIs & file paths
     * referenced by [project], excluding built-in `android.resource://` and web URLs.
     */
    fun collectReferencedUris(project: StudioProject): List<String> {
        val uris = LinkedHashSet<String>()
        fun addIfBundleable(raw: String?) {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return
            if (trimmed.startsWith("android.resource://", ignoreCase = true)) return
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) return
            uris.add(trimmed)
        }

        addIfBundleable(project.audioTrackUriString)
        project.clips.forEach { clip ->
            addIfBundleable(clip.uriString)
            addIfBundleable(clip.reversedUriString)
            addIfBundleable(clip.colorGrading.customCubeLut?.cubeFilePath)
        }
        project.overlayClips.forEach { ov ->
            addIfBundleable(ov.uriString)
            addIfBundleable(ov.colorGrading.customCubeLut?.cubeFilePath)
        }
        project.stickerOverlays.forEach { st ->
            addIfBundleable(st.customImageUriString)
        }
        project.extraAudioTracks.forEach { track ->
            addIfBundleable(track.uriString)
        }
        project.customFonts.forEach { font ->
            addIfBundleable(font.filePath)
        }
        addIfBundleable(project.brandWatermark.logoUriString)
        project.models3D.forEach { model ->
            addIfBundleable(model.objUriString)
        }
        return uris.toList()
    }

    /**
     * Pure JVM-testable URI & file-path rewriter across all media/font/LUT fields of [project].
     */
    fun rewriteProjectUris(
        project: StudioProject,
        uriMap: Map<String, String>
    ): StudioProject {
        if (uriMap.isEmpty()) return project
        fun mapUri(raw: String?): String? {
            val key = raw?.trim().orEmpty()
            if (key.isEmpty()) return raw
            return uriMap[key] ?: raw
        }
        fun mapNonNullUri(raw: String): String {
            val key = raw.trim()
            return uriMap[key] ?: raw
        }

        val updatedClips = project.clips.map { clip ->
            val updatedCube = clip.colorGrading.customCubeLut?.let { cube ->
                val mappedPath = mapUri(cube.cubeFilePath)
                if (mappedPath != cube.cubeFilePath) cube.copy(cubeFilePath = mappedPath) else cube
            }
            val updatedGrade = if (updatedCube != clip.colorGrading.customCubeLut) {
                clip.colorGrading.copy(customCubeLut = updatedCube)
            } else clip.colorGrading
            clip.copy(
                uriString = mapNonNullUri(clip.uriString),
                reversedUriString = mapUri(clip.reversedUriString),
                proxyUriString = null,
                colorGrading = updatedGrade
            )
        }

        val updatedOverlays = project.overlayClips.map { ov ->
            val updatedCube = ov.colorGrading.customCubeLut?.let { cube ->
                val mappedPath = mapUri(cube.cubeFilePath)
                if (mappedPath != cube.cubeFilePath) cube.copy(cubeFilePath = mappedPath) else cube
            }
            val updatedGrade = if (updatedCube != ov.colorGrading.customCubeLut) {
                ov.colorGrading.copy(customCubeLut = updatedCube)
            } else ov.colorGrading
            ov.copy(
                uriString = mapNonNullUri(ov.uriString),
                colorGrading = updatedGrade
            )
        }

        val updatedStickers = project.stickerOverlays.map { st ->
            st.copy(customImageUriString = mapUri(st.customImageUriString))
        }

        val updatedExtraTracks = project.extraAudioTracks.map { tr ->
            tr.copy(uriString = mapNonNullUri(tr.uriString))
        }

        val updatedFonts = project.customFonts.map { f ->
            f.copy(filePath = mapNonNullUri(f.filePath))
        }

        val updatedWatermark = project.brandWatermark.copy(
            logoUriString = mapUri(project.brandWatermark.logoUriString)
        )

        val updatedModels3D = project.models3D.map { m ->
            m.copy(objUriString = mapUri(m.objUriString))
        }

        return project.copy(
            audioTrackUriString = mapUri(project.audioTrackUriString),
            clips = updatedClips,
            overlayClips = updatedOverlays,
            stickerOverlays = updatedStickers,
            extraAudioTracks = updatedExtraTracks,
            customFonts = updatedFonts,
            brandWatermark = updatedWatermark,
            models3D = updatedModels3D
        )
    }

    fun exportProjectBundle(
        context: Context,
        project: StudioProject
    ): Result<ExportedProjectBundle> = runCatching {
        val bundleDir = File(context.cacheDir, "project_bundles").apply { mkdirs() }
        val safeTitle = project.title
            .trim()
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "CreateEdit_Project" }
            .take(40)
        val fileName = "${safeTitle}_${System.currentTimeMillis()}.zip"
        val outZipFile = File(bundleDir, fileName)

        val referencedUris = collectReferencedUris(project)
        val uriToBundleRef = LinkedHashMap<String, String>()
        val tempAssetFiles = mutableListOf<Pair<String, File>>()
        val stagingDir = File(context.cacheDir, "bundle_stage_${UUID.randomUUID()}").apply { mkdirs() }

        try {
            referencedUris.forEachIndexed { idx, rawUri ->
                val ext = inferExtension(context.contentResolver, rawUri)
                val entryName = "media_${idx + 1}${if (ext.isNotEmpty()) ".$ext" else ""}"
                val stagedFile = File(stagingDir, entryName)
                if (copyUriOrPathToFile(context, rawUri, stagedFile) && stagedFile.length() > 0L) {
                    val zipEntryPath = "media/$entryName"
                    uriToBundleRef[rawUri] = "$BUNDLE_URI_PREFIX$entryName"
                    tempAssetFiles.add(zipEntryPath to stagedFile)
                }
            }

            val rewritten = rewriteProjectUris(project, uriToBundleRef)
            val payloadJson = TimelinePayloadSerializer.encode(rewritten)
            val projectWrapper = JSONObject().apply {
                put("id", rewritten.id)
                put("title", rewritten.title)
                put("notes", rewritten.notes)
                put("aspectRatioId", rewritten.aspectRatio.id)
                if (!rewritten.audioTrackTitle.isNullOrBlank()) {
                    put("audioTrackTitle", rewritten.audioTrackTitle)
                }
                put("audioVolume", rewritten.audioVolume.toDouble())
                put("audioStartOffsetMs", rewritten.audioStartOffsetMs)
                put("autoEnhanceExport", rewritten.autoEnhanceExport)
                put("lastPlayheadMs", rewritten.lastPlayheadMs)
                put("payload", JSONObject(payloadJson.ifBlank { "{}" }))
            }
            val manifest = JSONObject().apply {
                put("format", BUNDLE_FORMAT_V1)
                put("projectTitle", project.title)
                put("mediaCount", tempAssetFiles.size)
                put("exportedAtMs", System.currentTimeMillis())
            }

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outZipFile))).use { zos ->
                writeTextEntry(zos, "manifest.json", manifest.toString(2))
                writeTextEntry(zos, "project.json", projectWrapper.toString())
                val buffer = ByteArray(16 * 1024)
                tempAssetFiles.forEach { (zipPath, assetFile) ->
                    zos.putNextEntry(ZipEntry(zipPath))
                    BufferedInputStream(FileInputStream(assetFile)).use { bis ->
                        while (true) {
                            val read = bis.read(buffer)
                            if (read <= 0) break
                            zos.write(buffer, 0, read)
                        }
                    }
                    zos.closeEntry()
                }
            }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outZipFile
            )
            ExportedProjectBundle(
                zipFile = outZipFile,
                shareUri = shareUri,
                fileName = fileName,
                sizeBytes = outZipFile.length(),
                bundledMediaCount = tempAssetFiles.size
            )
        } finally {
            runCatching { stagingDir.deleteRecursively() }
        }
    }

    fun importProjectBundle(
        context: Context,
        zipUri: Uri
    ): Result<StudioProject> = runCatching {
        val newProjectId = UUID.randomUUID().toString()
        val targetRoot = File(context.filesDir, "imported_bundles/$newProjectId").apply { mkdirs() }
        val mediaOutDir = File(targetRoot, "media").apply { mkdirs() }
        val baseCanonical = targetRoot.canonicalPath + File.separator

        var manifestJson: String? = null
        var projectJsonText: String? = null
        val extractedMediaMap = LinkedHashMap<String, File>()

        val rawStream = context.contentResolver.openInputStream(zipUri)
            ?: throw IllegalStateException("Unable to read selected backup .zip file.")

        rawStream.use { input ->
            ZipInputStream(BufferedInputStream(input)).use { zis ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val entryName = entry.name.trimStart('/')
                    if (entry.isDirectory || entryName.isBlank()) {
                        zis.closeEntry()
                        continue
                    }
                    // Strict Zip-Slip traversal protection
                    val resolved = File(targetRoot, entryName)
                    if (!resolved.canonicalPath.startsWith(baseCanonical)) {
                        throw SecurityException("Unsafe zip entry rejected: $entryName")
                    }

                    when {
                        entryName == "manifest.json" -> {
                            manifestJson = readBoundedUtf8(zis, maxBytes = 2 * 1024 * 1024)
                        }
                        entryName == "project.json" -> {
                            projectJsonText = readBoundedUtf8(zis, maxBytes = 16 * 1024 * 1024)
                        }
                        entryName.startsWith("media/") -> {
                            val assetName = File(entryName).name
                            val outFile = File(mediaOutDir, assetName)
                            FileOutputStream(outFile).use { fos ->
                                while (true) {
                                    val read = zis.read(buffer)
                                    if (read <= 0) break
                                    fos.write(buffer, 0, read)
                                }
                            }
                            extractedMediaMap["$BUNDLE_URI_PREFIX$assetName"] = outFile
                        }
                    }
                    zis.closeEntry()
                }
            }
        }

        val projText = projectJsonText
            ?: throw IllegalArgumentException("Invalid Create Edit backup: missing project.json.")
        val safeManifest = manifestJson
        if (!safeManifest.isNullOrBlank()) {
            val fmt = runCatching { JSONObject(safeManifest).optString("format") }.getOrDefault("")
            if (fmt.isNotBlank() && fmt != BUNDLE_FORMAT_V1) {
                throw IllegalArgumentException("Unsupported project bundle format: $fmt")
            }
        }

        val root = JSONObject(projText)
        val payloadObj = root.optJSONObject("payload") ?: JSONObject()
        val decoded = TimelinePayloadSerializer.decode(newProjectId, payloadObj.toString())
            ?: throw IllegalArgumentException("Project timeline payload could not be decoded.")

        val aspectRatio = AspectRatioOption.entries.find { it.id == root.optString("aspectRatioId") }
            ?: AspectRatioOption.ORIGINAL
        val now = System.currentTimeMillis()
        val importedTitle = root.optString("title", "Imported Project")
            .trim()
            .ifBlank { "Imported Project" }

        val rawProject = StudioProject(
            id = newProjectId,
            title = importedTitle,
            aspectRatio = aspectRatio,
            audioTrackTitle = root.optString("audioTrackTitle", "").takeIf { it.isNotBlank() },
            audioTrackUriString = decoded.audioTrackUriString,
            audioVolume = root.optDouble("audioVolume", 0.75).toFloat().coerceIn(0f, 1.5f),
            audioLooping = decoded.audioLooping,
            audioStartOffsetMs = root.optLong("audioStartOffsetMs", 0L).coerceAtLeast(0L),
            autoEnhanceExport = root.optBoolean("autoEnhanceExport", true),
            bgmVolumeKeyframes = decoded.bgmVolumeKeyframes,
            clips = decoded.clips.mapIndexed { idx, c ->
                c.copy(id = UUID.randomUUID().toString(), projectId = newProjectId, orderIndex = idx)
            },
            overlayClips = decoded.overlayClips.mapIndexed { idx, ov ->
                ov.copy(id = UUID.randomUUID().toString(), projectId = newProjectId, orderIndex = idx)
            },
            textOverlays = decoded.textOverlays.mapIndexed { idx, tx ->
                tx.copy(id = UUID.randomUUID().toString(), projectId = newProjectId, orderIndex = idx)
            },
            effectClips = decoded.effectClips.mapIndexed { idx, fx ->
                fx.copy(id = UUID.randomUUID().toString(), orderIndex = idx)
            },
            stickerOverlays = decoded.stickerOverlays.mapIndexed { idx, st ->
                st.copy(id = UUID.randomUUID().toString(), orderIndex = idx)
            },
            nullObjects = decoded.nullObjects,
            adjustmentLayers = decoded.adjustmentLayers,
            compoundGroups = decoded.compoundGroups,
            extraAudioTracks = decoded.extraAudioTracks.mapIndexed { idx, tr ->
                tr.copy(id = UUID.randomUUID().toString(), orderIndex = idx)
            },
            customFonts = decoded.customFonts,
            coverFrameTimeMs = decoded.coverFrameTimeMs,
            coverTitleText = decoded.coverTitleText,
            brandWatermark = decoded.brandWatermark,
            vectorShapes = decoded.vectorShapes,
            camera3D = decoded.camera3D,
            models3D = decoded.models3D.map { it.copy(id = UUID.randomUUID().toString()) },
            lastPlayheadMs = root.optLong("lastPlayheadMs", 0L).coerceAtLeast(0L),
            notes = root.optString("notes", ""),
            createdAtMs = now,
            updatedAtMs = now
        )

        // Rewrite bundle://media/* references: file:/// URI for media/LUTs, absolutePath for CustomFonts
        val fontKeys = rawProject.customFonts.map { it.filePath }.toSet()
        val remap = LinkedHashMap<String, String>()
        extractedMediaMap.forEach { (bundleRef, localFile) ->
            val targetStr = if (bundleRef in fontKeys) {
                localFile.absolutePath
            } else {
                Uri.fromFile(localFile).toString()
            }
            remap[bundleRef] = targetStr
        }
        val remapped = rewriteProjectUris(rawProject, remap)
        remapped.copy(selectedClipId = remapped.clips.firstOrNull()?.id)
    }

    private fun writeTextEntry(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun readBoundedUtf8(zis: ZipInputStream, maxBytes: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw SecurityException("Zip metadata entry exceeds allowed size limit ($maxBytes bytes).")
            }
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun inferExtension(resolver: ContentResolver, rawUri: String): String {
        val parsed = runCatching { Uri.parse(rawUri) }.getOrNull()
        val pathSeg = parsed?.lastPathSegment ?: rawUri
        val dotExt = pathSeg.substringAfterLast('.', "").lowercase(Locale.US)
        if (dotExt.length in 2..5 && dotExt.all { it.isLetterOrDigit() }) {
            return dotExt
        }
        if (parsed != null && parsed.scheme == ContentResolver.SCHEME_CONTENT) {
            val mime = resolver.getType(parsed)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            if (!ext.isNullOrBlank()) return ext.lowercase(Locale.US)
        }
        return ""
    }

    private fun copyUriOrPathToFile(context: Context, rawUri: String, destFile: File): Boolean {
        return runCatching {
            val uri = Uri.parse(rawUri)
            val stream = when (uri.scheme) {
                null, "", "file" -> {
                    val filePath = uri.path ?: rawUri
                    val src = File(filePath)
                    if (!src.exists() || !src.isFile) return false
                    FileInputStream(src)
                }
                else -> context.contentResolver.openInputStream(uri) ?: return false
            }
            stream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
            true
        }.getOrDefault(false)
    }
}
