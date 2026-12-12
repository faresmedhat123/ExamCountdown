package com.examcountdown.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val examEpochDay: Long,
    val difficulty: Int = 3,
    val colorArgb: Int = 0xFF5B5BD6.toInt(),
    val createdAt: Long = System.currentTimeMillis(),
    val examTime: String? = null,
    val classSchedule: String? = null,
    val additionalInfo: String? = null
)

@Entity(
    tableName = "topics",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId")]
)
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val estimatedHours: Double,
    val orderIndex: Int,
    val isDone: Boolean = false,
    val actualHours: Double? = null,
    val aiSummary: String? = null,
    val aiQuestions: String? = null,
    val summaryUpdatedAt: Long? = null
)

@Entity(
    tableName = "study_tasks",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    ), ForeignKey(
        entity = TopicEntity::class,
        parentColumns = ["id"],
        childColumns = ["topicId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId"), Index("topicId"), Index("dateEpochDay")]
)
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val topicId: Long,
    val dateEpochDay: Long,
    val plannedHours: Double,
    val status: String = "PENDING",
    val actualHours: Double? = null,
    val completedAt: Long? = null
)

@Entity(
    tableName = "lecture_slots",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId"), Index("dayOfWeek")]
)
data class LectureSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val dayOfWeek: Int,
    val startMinute: Int,
    val endMinute: Int,
    val title: String = "Class"
)

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY examEpochDay")
    fun observeAll(): Flow<List<SubjectEntity>>
    @Query("SELECT * FROM subjects ORDER BY examEpochDay")
    suspend fun getAll(): List<SubjectEntity>
    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun get(id: Long): SubjectEntity?
    @Insert
    suspend fun insert(subject: SubjectEntity): Long
    @Update
    suspend fun update(subject: SubjectEntity)
    @Delete
    suspend fun delete(subject: SubjectEntity)
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY subjectId, orderIndex")
    fun observeAll(): Flow<List<TopicEntity>>
    @Query("SELECT * FROM topics ORDER BY subjectId, orderIndex")
    suspend fun getAll(): List<TopicEntity>
    @Query("SELECT * FROM topics WHERE subjectId = :subjectId ORDER BY orderIndex")
    suspend fun forSubject(subjectId: Long): List<TopicEntity>
    @Query("SELECT * FROM topics WHERE id = :id")
    suspend fun get(id: Long): TopicEntity?
    @Insert
    suspend fun insert(topic: TopicEntity): Long
    @Update
    suspend fun update(topic: TopicEntity)
    @Delete
    suspend fun delete(topic: TopicEntity)
}

@Dao
interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks ORDER BY dateEpochDay")
    fun observeAll(): Flow<List<StudyTaskEntity>>
    @Query("SELECT * FROM study_tasks ORDER BY dateEpochDay")
    suspend fun getAll(): List<StudyTaskEntity>
    @Query("SELECT * FROM study_tasks WHERE dateEpochDay = :day ORDER BY id")
    fun forDay(day: Long): Flow<List<StudyTaskEntity>>
    @Query("DELETE FROM study_tasks WHERE dateEpochDay >= :today AND status = 'PENDING'")
    suspend fun deleteFuturePending(today: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tasks: List<StudyTaskEntity>)
    @Insert
    suspend fun insert(task: StudyTaskEntity): Long
    @Update
    suspend fun update(task: StudyTaskEntity)
    @Query("UPDATE study_tasks SET status = 'MISSED' WHERE dateEpochDay < :today AND status IN ('PENDING', 'RESCHEDULED')")
    suspend fun markPastPendingMissed(today: Long): Int
    @Query("SELECT * FROM study_tasks WHERE id = :id")
    suspend fun get(id: Long): StudyTaskEntity?
}

@Dao
interface LectureSlotDao {
    @Query("SELECT * FROM lecture_slots ORDER BY dayOfWeek, startMinute")
    fun observeAll(): Flow<List<LectureSlotEntity>>
    @Query("SELECT * FROM lecture_slots ORDER BY dayOfWeek, startMinute")
    suspend fun getAll(): List<LectureSlotEntity>
    @Insert
    suspend fun insert(slot: LectureSlotEntity): Long
    @Query("DELETE FROM lecture_slots WHERE subjectId = :subjectId")
    suspend fun deleteForSubject(subjectId: Long)
}

@Database(
    entities = [SubjectEntity::class, TopicEntity::class, StudyTaskEntity::class, LectureSlotEntity::class],
    version = 3,
    exportSchema = true
)
abstract class ExamDatabase : RoomDatabase() {
    abstract fun subjects(): SubjectDao
    abstract fun topics(): TopicDao
    abstract fun tasks(): StudyTaskDao
    abstract fun lectureSlots(): LectureSlotDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE subjects ADD COLUMN examTime TEXT")
                database.execSQL("ALTER TABLE subjects ADD COLUMN classSchedule TEXT")
                database.execSQL("ALTER TABLE subjects ADD COLUMN additionalInfo TEXT")
            }
        }
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS lecture_slots (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, dayOfWeek INTEGER NOT NULL, startMinute INTEGER NOT NULL, endMinute INTEGER NOT NULL, title TEXT NOT NULL, FOREIGN KEY(subjectId) REFERENCES subjects(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_lecture_slots_subjectId ON lecture_slots(subjectId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_lecture_slots_dayOfWeek ON lecture_slots(dayOfWeek)")
            }
        }
    }
}
