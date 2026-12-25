package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    @Transaction
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAllProjectsWithClips(): Flow<List<ProjectWithClips>>

    @Transaction
    @Query(
        "SELECT * FROM projects WHERE title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%' ORDER BY updatedAtMs DESC"
    )
    fun searchProjectsWithClips(query: String): Flow<List<ProjectWithClips>>

    @Transaction
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getMostRecentProjectWithClips(): ProjectWithClips?

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectWithClips(projectId: String): ProjectWithClips?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun getProjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClips(clips: List<ClipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverlayClips(overlays: List<OverlayClipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextOverlays(textOverlays: List<TextOverlayEntity>)

    @Query(
        "UPDATE projects SET lastPlayheadMs = :playheadMs, selectedClipId = :selectedClipId, updatedAtMs = :updatedAtMs WHERE id = :projectId"
    )
    suspend fun updateResumeState(
        projectId: String,
        playheadMs: Long,
        selectedClipId: String?,
        updatedAtMs: Long
    )

    @Query("DELETE FROM clips WHERE projectId = :projectId")
    suspend fun deleteClipsForProject(projectId: String)

    @Query("DELETE FROM overlay_clips WHERE projectId = :projectId")
    suspend fun deleteOverlayClipsForProject(projectId: String)

    @Query("DELETE FROM text_overlays WHERE projectId = :projectId")
    suspend fun deleteTextOverlaysForProject(projectId: String)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Transaction
    suspend fun saveProjectSnapshot(
        project: ProjectEntity,
        clips: List<ClipEntity>,
        overlays: List<OverlayClipEntity> = emptyList(),
        textOverlays: List<TextOverlayEntity> = emptyList()
    ) {
        upsertProject(project)
        deleteClipsForProject(project.id)
        deleteOverlayClipsForProject(project.id)
        deleteTextOverlaysForProject(project.id)
        if (clips.isNotEmpty()) {
            insertClips(clips)
        }
        if (overlays.isNotEmpty()) {
            insertOverlayClips(overlays)
        }
        if (textOverlays.isNotEmpty()) {
            insertTextOverlays(textOverlays)
        }
    }
}
