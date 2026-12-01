package io.appfactory.tapebrief.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tapes")
data class TapeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String,
    val status: String,
    val createdAtMillis: Long,
    val durationMs: Long,
    val audioPath: String?,
    val chunkDir: String?,
    val isDemo: Boolean = false,
    val waveformCsv: String = "",
    val engineLabel: String? = null,
    val note: String? = null,
    val demoKey: String? = null,
)

@Entity(
    tableName = "segments",
    foreignKeys = [
        ForeignKey(
            entity = TapeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tapeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tapeId")],
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tapeId: Long,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/** Full-text index over transcript segments (Room external-content FTS table). */
@Fts4(contentEntity = SegmentEntity::class)
@Entity(tableName = "segments_fts")
data class SegmentFtsEntity(val text: String)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = TapeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tapeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tapeId")],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tapeId: Long,
    val positionMs: Long,
    val label: String,
)

@Entity(
    tableName = "briefs",
    foreignKeys = [
        ForeignKey(
            entity = TapeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tapeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BriefEntity(
    @PrimaryKey val tapeId: Long,
    val json: String,
    val generatedAtMillis: Long,
    val pendingActions: Int,
)

/** Search hit joined with its tape for the library search results. */
data class SegmentHit(
    val segmentId: Long,
    val tapeId: Long,
    val startMs: Long,
    val text: String,
    val tapeTitle: String,
)

/** Lightweight projection for the Glance widget. */
data class WidgetTapeRow(
    val id: Long,
    val title: String,
    val durationMs: Long,
    val status: String,
    val pendingActions: Int?,
)
