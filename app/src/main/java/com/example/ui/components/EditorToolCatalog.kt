package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoStable
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.EditorTool
import java.util.Locale

enum class ToolCatalogCategory(val id: String, val label: String) {
    ALL("all", "All"),
    BASICS("basics", "Basics"),
    AUDIO_VOICE("audio", "Audio & Voice"),
    TEXT_CAPTIONS("text", "Text & Captions"),
    VISUAL_AI("visual", "Visual & AI"),
    COLOR_LOOKS("color", "Color & Looks"),
    PRO_VFX("vfx", "Pro VFX")
}

data class EditorToolMeta(
    val tool: EditorTool,
    val label: String,
    val subtitle: String,
    val category: ToolCatalogCategory,
    val keywords: List<String>,
    val icon: ImageVector,
    val requiresClips: Boolean,
    val requiresSelectedClip: Boolean
) {
    fun isEnabled(hasClips: Boolean, hasSelectedClip: Boolean): Boolean = when {
        requiresSelectedClip -> hasSelectedClip
        requiresClips -> hasClips
        else -> true
    }
}

/**
 * Unified, searchable catalog covering all 54 studio tools with clean Reels creator labels,
 * keyword aliases, and availability rules.
 */
object EditorToolCatalog {

    val allTools: List<EditorToolMeta> = listOf(
        // Basics
        EditorToolMeta(
            tool = EditorTool.SPLIT,
            label = "Split",
            subtitle = "Cut active clip at playhead",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("cut", "razor", "slice", "chop", "divide"),
            icon = Icons.Filled.ContentCut,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.TRIM,
            label = "Trim",
            subtitle = "Set precise start and end points",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("shorten", "in", "out", "duration", "crop time"),
            icon = Icons.Filled.Tune,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.SPEED,
            label = "Speed",
            subtitle = "Normal speed & smooth ramp curves",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("slowmo", "fast", "velocity", "ramp", "montage", "reels"),
            icon = Icons.Filled.Speed,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.CROP,
            label = "Crop & Rotate",
            subtitle = "Frame, zoom, flip, and straighten",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("transform", "rotate", "flip", "zoom", "frame", "reframe"),
            icon = Icons.Filled.Crop,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.TRANSITIONS,
            label = "Transitions",
            subtitle = "Crossfade, whip pan, glitch & wipes",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("fade", "wipe", "zoom", "cut", "glitch", "whip", "reel"),
            icon = Icons.Filled.CompareArrows,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.CANVAS,
            label = "Canvas",
            subtitle = "Aspect ratio & blur/color backdrop",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("9:16", "16:9", "background", "blur", "aspect", "reels"),
            icon = Icons.Filled.AspectRatio,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.PIP_OVERLAY,
            label = "Overlay (PiP)",
            subtitle = "Add B-roll, reaction, or extra video layer",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("pip", "picture in picture", "b-roll", "layer", "reaction"),
            icon = Icons.Filled.Layers,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.FREEZE,
            label = "Freeze Frame",
            subtitle = "Hold a still frame at playhead",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("pause", "still", "photo", "snapshot"),
            icon = Icons.Filled.AcUnit,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.OPACITY,
            label = "Opacity",
            subtitle = "Clip transparency & blend look",
            category = ToolCatalogCategory.BASICS,
            keywords = listOf("alpha", "transparent", "fade", "blend"),
            icon = Icons.Filled.Opacity,
            requiresClips = true,
            requiresSelectedClip = true
        ),

        // Audio & Voice
        EditorToolMeta(
            tool = EditorTool.AUDIO,
            label = "Audio Mixer",
            subtitle = "Music tracks, SFX & multi-track balance",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("music", "bgm", "sound", "song", "sfx", "mix"),
            icon = Icons.Filled.MusicNote,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.RECORD_VOICEOVER,
            label = "Voiceover",
            subtitle = "Mic recording with studio auto-master & ducking",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("mic", "record", "narration", "podcast", "duck", "noise"),
            icon = Icons.Filled.RecordVoiceOver,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.VOICE_STUDIO,
            label = "Voice Studio",
            subtitle = "Full pro vocal rack & mic enhancer",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("studio mic", "condenser", "eq", "compressor", "podcast"),
            icon = Icons.Filled.Mic,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.AUDIO_KEYFRAMES,
            label = "Vol Curve",
            subtitle = "Keyframe volume fades & BGM ducking",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("volume", "fade", "ducking", "envelope", "loudness"),
            icon = Icons.Filled.VolumeUp,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.BEATS,
            label = "Beat Sync",
            subtitle = "Auto-detect beats & snap cuts to music",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("rhythm", "bpm", "markers", "sync", "music cuts"),
            icon = Icons.Filled.GraphicEq,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.NOISE_REDUCE,
            label = "Reduce Noise",
            subtitle = "Clean fan hum, room hiss & wind",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("denoise", "clean", "hum", "background noise", "ac"),
            icon = Icons.Filled.NoiseAware,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.AUDIO_ISOLATION,
            label = "Isolate Voice",
            subtitle = "Boost speech clarity over crowd noise",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("vocal", "dialogue", "clarity", "speech", "extract"),
            icon = Icons.Filled.GraphicEq,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.VOICE_FX,
            label = "Voice FX",
            subtitle = "Studio pitch, deep, radio & echo presets",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("changer", "pitch", "deep", "robot", "reverb"),
            icon = Icons.Filled.RecordVoiceOver,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.TEN_BAND_EQ,
            label = "10-Band EQ",
            subtitle = "Sculpt bass, vocals & crisp treble",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("equalizer", "bass", "treble", "master", "hz"),
            icon = Icons.Filled.Tune,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.AUDIO_VISUALIZER,
            label = "Visualizer",
            subtitle = "Reactive music bars & spectrum overlay",
            category = ToolCatalogCategory.AUDIO_VOICE,
            keywords = listOf("waveform", "spectrum", "bars", "music video"),
            icon = Icons.Filled.GraphicEq,
            requiresClips = true,
            requiresSelectedClip = true
        ),

        // Text & Captions
        EditorToolMeta(
            tool = EditorTool.TEXT_OVERLAY,
            label = "Text",
            subtitle = "Styled titles, fonts & kinetic animation",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("title", "font", "heading", "hook", "words"),
            icon = Icons.Filled.Title,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.AUTO_CAPTIONS,
            label = "Auto Captions",
            subtitle = "Generate viral Reels subtitles from speech",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("subtitles", "hormozi", "srt", "hindi", "hinglish", "speech"),
            icon = Icons.Filled.ClosedCaption,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.TEXT_TO_SPEECH,
            label = "Text-to-Speech",
            subtitle = "Convert script into AI voiceover track",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("tts", "narrator", "ai voice", "read text"),
            icon = Icons.Filled.RecordVoiceOver,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.AUTO_LYRICS,
            label = "Auto Lyrics",
            subtitle = "Sync song lyrics cleanly on timeline",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("song", "karaoke", "music captions"),
            icon = Icons.Filled.MusicNote,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.STICKERS,
            label = "Stickers",
            subtitle = "Animated stickers, subscribe & GIFs",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("emoji", "gif", "subscribe", "like", "arrow"),
            icon = Icons.Filled.EmojiEmotions,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.DRAW,
            label = "Draw",
            subtitle = "Freehand neon pen, marker & highlights",
            category = ToolCatalogCategory.TEXT_CAPTIONS,
            keywords = listOf("pen", "sketch", "highlighter", "doodle", "annotate"),
            icon = Icons.Filled.Brush,
            requiresClips = true,
            requiresSelectedClip = false
        ),

        // Visual & AI
        EditorToolMeta(
            tool = EditorTool.CHROMA_KEY,
            label = "Chroma Key",
            subtitle = "Remove green or blue screen backgrounds",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("green screen", "blue screen", "eyedropper", "key out"),
            icon = Icons.Filled.Colorize,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.REMOVE_BG,
            label = "Remove BG",
            subtitle = "AI portrait cutout without green screen",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("cutout", "background", "person", "ai matte"),
            icon = Icons.Filled.PersonOff,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.AUTO_REFRAME,
            label = "Auto Reframe",
            subtitle = "Keep subject centered across 9:16 & 16:9",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("subject crop", "vertical", "shorts", "reels"),
            icon = Icons.Filled.CropFree,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.STABILIZE,
            label = "Stabilize",
            subtitle = "Smooth out shaky handheld footage",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("shake", "gimbal", "steady", "handheld"),
            icon = Icons.Filled.VideoStable,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.AI_STUDIO,
            label = "AI Studio",
            subtitle = "Generate AI B-roll, images & music",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("gemini", "generate", "b-roll", "ai image", "ai video"),
            icon = Icons.Filled.AutoAwesome,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.AI_ASSISTANT,
            label = "AI Assistant",
            subtitle = "Hooks, scripts, pacing & edit tips",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("chat", "script", "viral hook", "coach", "ideas"),
            icon = Icons.Filled.RecordVoiceOver,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.DIRECTOR_LAB,
            label = "Next-Gen Lab",
            subtitle = "Reels safe-zones, behind-subject & pro FX",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("safe zone", "depth", "beat reactive", "director"),
            icon = Icons.Filled.AutoAwesome,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.TELEPROMPTER_CAMERA,
            label = "Camera",
            subtitle = "Record video with scrolling teleprompter",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("shoot", "selfie", "teleprompter", "script camera"),
            icon = Icons.Filled.Videocam,
            requiresClips = false,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.RETOUCH,
            label = "Retouch",
            subtitle = "Clean skin tone & portrait polish",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("skin", "portrait", "smooth", "blemish"),
            icon = Icons.Filled.FaceRetouchingNatural,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.FACE_BEAUTY,
            label = "Face Beauty",
            subtitle = "Portrait lighting, soften & eye pop",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("glam", "portrait", "beauty", "face"),
            icon = Icons.Filled.FaceRetouchingNatural,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.COLLAGE_GRID,
            label = "Split Collage",
            subtitle = "Multi-panel split-screen layouts",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("grid", "split screen", "duet", "side by side"),
            icon = Icons.Filled.Layers,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.CLOUD_SYNC,
            label = "Cloud Sync",
            subtitle = "Backup drafts & browse shared looks",
            category = ToolCatalogCategory.VISUAL_AI,
            keywords = listOf("backup", "cloud", "sync", "templates"),
            icon = Icons.Filled.CloudUpload,
            requiresClips = false,
            requiresSelectedClip = false
        ),

        // Color & Looks
        EditorToolMeta(
            tool = EditorTool.FILTERS,
            label = "Filters",
            subtitle = "Cinematic LUTs & instant color moods",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("lut", "preset", "teal", "vintage", "film", "mood"),
            icon = Icons.Filled.FilterVintage,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.COLOR_GRADE,
            label = "Adjust",
            subtitle = "Exposure, contrast, saturation & .cube LUTs",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("brightness", "contrast", "saturation", "temperature", "histogram", "grade"),
            icon = Icons.Filled.Palette,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.ENHANCE,
            label = "Enhance",
            subtitle = "Auto HD clarity, sharpen & vivid boost",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("hd", "4k", "sharpen", "upscale", "clarity"),
            icon = Icons.Filled.AutoAwesome,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.ADJUSTMENT_LAYER,
            label = "Adj Layer",
            subtitle = "Apply color grade across multiple clips",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("global grade", "master color", "span", "lut layer"),
            icon = Icons.Filled.Layers,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.RELIGHT,
            label = "Relight",
            subtitle = "Add studio key light & rim glow",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("spotlight", "neon light", "studio glow", "brighten"),
            icon = Icons.Filled.WbSunny,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.STYLE,
            label = "Style",
            subtitle = "Comic, anime & stylized GPU looks",
            category = ToolCatalogCategory.COLOR_LOOKS,
            keywords = listOf("cartoon", "anime", "sketch", "art"),
            icon = Icons.Filled.Style,
            requiresClips = true,
            requiresSelectedClip = true
        ),

        // Pro VFX
        EditorToolMeta(
            tool = EditorTool.EFFECTS,
            label = "Effects",
            subtitle = "VFX overlays, VHS, shake & flash",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("vfx", "vhs", "glow", "flash", "shake", "glitch"),
            icon = Icons.Filled.AutoFixHigh,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.ANIMATION,
            label = "Animation",
            subtitle = "In, out & combo motion presets",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("intro", "outro", "slide", "bounce", "zoom"),
            icon = Icons.Filled.Animation,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.MASK,
            label = "Mask",
            subtitle = "Circle, split, rectangle & heart shapes",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("vignette", "feather", "split frame", "reveal"),
            icon = Icons.Filled.Vignette,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.KEYFRAMES,
            label = "Keyframes",
            subtitle = "Animate position, scale & rotation over time",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("motion", "diamond", "pan", "ken burns", "animate"),
            icon = Icons.Filled.Diamond,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.GRAPH_EDITOR,
            label = "Graph Curve",
            subtitle = "Custom cubic-bezier easing curves",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("bezier", "ease", "spline", "smooth"),
            icon = Icons.Filled.Speed,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.PARTICLE_VFX,
            label = "3D Particles",
            subtitle = "Sparks, snow, confetti & floating embers",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("confetti", "embers", "snow", "sparkles", "rain"),
            icon = Icons.Filled.AutoAwesome,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.TRANSFORM_3D,
            label = "3D Studio",
            subtitle = "3D camera tilt, props & perspective",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("fov", "perspective", "obj", "prop", "gizmo"),
            icon = Icons.Filled.ViewInAr,
            requiresClips = true,
            requiresSelectedClip = false
        ),
        EditorToolMeta(
            tool = EditorTool.MOTION_BLUR,
            label = "Motion Blur",
            subtitle = "Smooth optical shutter blur on fast edits",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("shutter", "velocity blur", "smooth", "speed"),
            icon = Icons.Filled.BlurOn,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.OBJECT_TRACK,
            label = "Obj Track",
            subtitle = "Pin text or stickers to moving objects",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("follow", "anchor", "motion tracking"),
            icon = Icons.Filled.GpsFixed,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.CAMERA_TRACKING,
            label = "Cam Track",
            subtitle = "Dynamic punch-in & subject follow camera",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("face track", "zoom follow", "reticle"),
            icon = Icons.Filled.CenterFocusStrong,
            requiresClips = true,
            requiresSelectedClip = true
        ),
        EditorToolMeta(
            tool = EditorTool.COMPOUND_CLIP,
            label = "Compound",
            subtitle = "Group multiple clips into one nested block",
            category = ToolCatalogCategory.PRO_VFX,
            keywords = listOf("nest", "group", "merge", "precomp"),
            icon = Icons.Filled.FolderCopy,
            requiresClips = true,
            requiresSelectedClip = false
        )
    )

    private val byTool: Map<EditorTool, EditorToolMeta> = allTools.associateBy { it.tool }
    private val byId: Map<String, EditorToolMeta> = allTools.associateBy { it.tool.name }

    fun find(tool: EditorTool): EditorToolMeta? = byTool[tool]

    fun findById(id: String): EditorToolMeta? = byId[id]

    fun resolveIds(ids: List<String>): List<EditorToolMeta> =
        ids.mapNotNull { byId[it] }

    fun searchTools(
        query: String,
        category: ToolCatalogCategory = ToolCatalogCategory.ALL
    ): List<EditorToolMeta> {
        val q = query.trim().lowercase(Locale.ROOT)
        val filteredByCategory = if (category == ToolCatalogCategory.ALL) {
            allTools
        } else {
            allTools.filter { it.category == category }
        }
        if (q.isEmpty()) return filteredByCategory
        return filteredByCategory
            .mapNotNull { meta ->
                val labelLow = meta.label.lowercase(Locale.ROOT)
                val subLow = meta.subtitle.lowercase(Locale.ROOT)
                val score = when {
                    labelLow == q -> 100
                    labelLow.startsWith(q) -> 80
                    labelLow.contains(q) -> 60
                    meta.keywords.any { it.lowercase(Locale.ROOT).startsWith(q) } -> 50
                    meta.keywords.any { it.lowercase(Locale.ROOT).contains(q) } -> 40
                    subLow.contains(q) -> 20
                    else -> 0
                }
                if (score > 0) meta to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
