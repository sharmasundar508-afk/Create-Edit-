package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val aspectRatioId: String,
    val audioTrackTitle: String?,
    val audioTrackUriString: String?,
    val audioVolume: Float,
    val audioLooping: Boolean,
    val lastPlayheadMs: Long = 0L,
    val selectedClipId: String? = null,
    val notes: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long,
    val bgmVolumeKeyframesData: String = "",
    val audioStartOffsetMs: Long = 0L,
    val autoEnhanceExport: Boolean = true,
    val studioPayloadJson: String = ""
)

@Entity(
    tableName = "clips",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class ClipEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val orderIndex: Int,
    val uriString: String,
    val displayName: String,
    val isImage: Boolean,
    val sourceDurationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val speed: Float,
    val volume: Float,
    val isMuted: Boolean,
    val fadeInEnabled: Boolean,
    val fadeOutEnabled: Boolean,
    val filterPresetId: String,
    val filterIntensity: Float,
    val effectPresetId: String,
    val chromaEnabled: Boolean,
    val chromaKeyColorId: String,
    val chromaSensitivity: Float,
    val chromaSmoothness: Float,
    val chromaBackdropHex: Long,
    val transitionOutPresetId: String = "none",
    val transitionOutDurationMs: Long = 600L,
    val volumeKeyframesData: String = "",
    val stabilizationEnabled: Boolean = false,
    val stabilizationPresetId: String = "balanced",
    val stabilizationStrength: Float = 0.72f,
    val stabilizationMaxCrop: Float = 0.10f,
    val stabilizationLockHorizon: Boolean = true,
    val stabilizationSamplesData: String = "",
    val stabilizationReductionPct: Int = 0,
    val transformKeyframesData: String = "",
    val chromaCustomColorHex: Long = 0xFF14D92A,
    val chromaSpillSuppression: Float = 0.35f,
    val transitionOutEasingId: String = "smooth",
    val transitionOutIntensity: Float = 1.0f,
    val transitionOutSoftness: Float = 0.06f
)

@Entity(
    tableName = "overlay_clips",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class OverlayClipEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val orderIndex: Int,
    val uriString: String,
    val displayName: String,
    val isImage: Boolean,
    val sourceDurationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val timelineStartMs: Long,
    val scale: Float,
    val positionX: Float,
    val positionY: Float,
    val opacity: Float,
    val cornerRadius: Float,
    val volume: Float,
    val isMuted: Boolean,
    val transformKeyframesData: String = ""
)

@Entity(
    tableName = "text_overlays",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class TextOverlayEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val orderIndex: Int,
    val text: String,
    val fontId: String,
    val fontSizeSp: Float,
    val textColorHex: Long,
    val outlineColorHex: Long,
    val outlineWidthDp: Float,
    val backgroundColorHex: Long,
    val positionX: Float,
    val positionY: Float,
    val startTimeMs: Long,
    val durationMs: Long,
    val entryAnimationId: String,
    val exitAnimationId: String,
    val animationDurationMs: Long
)

data class ProjectWithClips(
    @Embedded val project: ProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val clips: List<ClipEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val overlayClips: List<OverlayClipEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val textOverlays: List<TextOverlayEntity> = emptyList()
)
