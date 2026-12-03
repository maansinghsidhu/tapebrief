package io.appfactory.tapebrief.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.lang.ref.WeakReference

@Dao
interface TapeDao {
    @Query("SELECT * FROM tapes ORDER BY createdAtMillis DESC")
    fun observeTapes(): Flow<List<TapeEntity>>

    @Query("SELECT * FROM tapes WHERE id = :id")
    fun observeTape(id: Long): Flow<TapeEntity?>

    @Query("SELECT * FROM tapes WHERE id = :id")
    suspend fun tape(id: Long): TapeEntity?

    @Query("SELECT * FROM tapes ORDER BY createdAtMillis DESC")
    suspend fun allTapes(): List<TapeEntity>

    @Query("SELECT * FROM tapes WHERE status = :status")
    suspend fun tapesWithStatus(status: String): List<TapeEntity>

    @Query("SELECT * FROM tapes WHERE demoKey = :key LIMIT 1")
    suspend fun tapeByDemoKey(key: String): TapeEntity?

    @Insert
    suspend fun insertTape(tape: TapeEntity): Long

    @Upsert
    suspend fun upsertTape(tape: TapeEntity)

    @Query("UPDATE tapes SET status = :status, note = :note WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, note: String?)

    @Query("UPDATE tapes SET title = :title WHERE id = :id")
    suspend fun rename(id: Long, title: String)

    @Query("UPDATE tapes SET durationMs = :durationMs, waveformCsv = :waveformCsv WHERE id = :id")
    suspend fun updateProgress(id: Long, durationMs: Long, waveformCsv: String)

    @Query("DELETE FROM tapes WHERE id = :id")
    suspend fun deleteTape(id: Long)

    @Query("SELECT * FROM segments WHERE tapeId = :tapeId ORDER BY startMs")
    fun observeSegments(tapeId: Long): Flow<List<SegmentEntity>>

    @Query("SELECT * FROM segments WHERE tapeId = :tapeId ORDER BY startMs")
    suspend fun segments(tapeId: Long): List<SegmentEntity>

    @Query("SELECT * FROM segments ORDER BY tapeId, startMs")
    suspend fun allSegments(): List<SegmentEntity>

    @Insert
    suspend fun insertSegments(segments: List<SegmentEntity>)

    @Query("DELETE FROM segments WHERE tapeId = :tapeId")
    suspend fun deleteSegments(tapeId: Long)

    @Transaction
    suspend fun replaceSegments(tapeId: Long, segments: List<SegmentEntity>) {
        deleteSegments(tapeId)
        insertSegments(segments)
    }

    @Query(
        """
        SELECT s.id AS segmentId, s.tapeId AS tapeId, s.startMs AS startMs, s.text AS text, t.title AS tapeTitle
        FROM segments_fts f
        JOIN segments s ON s.id = f.rowid
        JOIN tapes t ON t.id = s.tapeId
        WHERE segments_fts MATCH :query
        ORDER BY t.createdAtMillis DESC, s.startMs
        LIMIT 60
        """,
    )
    suspend fun search(query: String): List<SegmentHit>

    @Query("SELECT * FROM bookmarks WHERE tapeId = :tapeId ORDER BY positionMs")
    fun observeBookmarks(tapeId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE tapeId = :tapeId ORDER BY positionMs")
    suspend fun bookmarks(tapeId: Long): List<BookmarkEntity>

    @Insert
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM briefs WHERE tapeId = :tapeId")
    fun observeBrief(tapeId: Long): Flow<BriefEntity?>

    @Query("SELECT * FROM briefs WHERE tapeId = :tapeId")
    suspend fun brief(tapeId: Long): BriefEntity?

    @Upsert
    suspend fun upsertBrief(brief: BriefEntity)

    @Query(
        """
        SELECT t.id AS id, t.title AS title, t.durationMs AS durationMs, t.status AS status,
            b.pendingActions AS pendingActions
        FROM tapes t LEFT JOIN briefs b ON b.tapeId = t.id
        ORDER BY t.createdAtMillis DESC LIMIT :limit
        """,
    )
    suspend fun widgetRows(limit: Int): List<WidgetTapeRow>

    @Query("SELECT COALESCE(SUM(pendingActions), 0) FROM briefs")
    suspend fun pendingActionCount(): Int
}

@Database(
    entities = [
        TapeEntity::class,
        SegmentEntity::class,
        SegmentFtsEntity::class,
        BookmarkEntity::class,
        BriefEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TapeDatabase : RoomDatabase() {
    abstract fun tapeDao(): TapeDao

    companion object {
        @Volatile private var instance: TapeDatabase? = null

        @Volatile private var contextRef: WeakReference<Context>? = null

        fun getInstance(context: Context): TapeDatabase {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && contextRef?.get() === appCtx) {
                return existing
            }
            return synchronized(this) {
                val cur = instance
                if (cur != null && contextRef?.get() === appCtx) {
                    cur
                } else {
                    if (cur != null) {
                        runCatching { cur.close() }
                    }
                    Room
                        .databaseBuilder(appCtx, TapeDatabase::class.java, "tapebrief.db")
                        .build()
                        .also {
                            instance = it
                            contextRef = WeakReference(appCtx)
                        }
                }
            }
        }

        fun inMemory(context: Context): TapeDatabase = Room
            .inMemoryDatabaseBuilder(context.applicationContext, TapeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }
}
