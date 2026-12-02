package pk.wantuch.spacebook.ui.practice.testprep

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "tp_question_attempts")
data class TpQuestionAttempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mcqId: String,
    val questionType: String = "mcq", // mcq, short, long, tf, fill, match, word_meaning
    val track: String,
    val subject: String,
    val attemptNumber: Int = 1,
    val selectedAnswer: Int? = null,
    val correctAnswer: Int,
    val isCorrect: Boolean,
    val durationMs: Long = 4000L,
    val attemptDate: String, // YYYY-MM-DD
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "feed_posts_local")
data class FeedPostEntity(
    @PrimaryKey val id: Long,
    val author: String,
    val body: String,
    val kind: String = "stats",
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val isLiked: Boolean = false,
    val createdAt: String
)

@Dao
interface TestPrepDao {
    @Insert
    suspend fun recordAttempt(attempt: TpQuestionAttempt)

    @Query("SELECT COUNT(*) FROM tp_question_attempts")
    fun countTotalAttempts(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tp_question_attempts WHERE attemptDate = :today")
    fun countTodayAttempts(today: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM tp_question_attempts WHERE isCorrect = 1")
    fun countCorrectAttempts(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT mcqId) FROM tp_question_attempts")
    fun countUniqueAttempted(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tp_question_attempts WHERE attemptNumber = 1 AND isCorrect = 1")
    fun countFirstAttemptCorrect(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tp_question_attempts WHERE attemptNumber = 1")
    fun countFirstAttempts(): Flow<Int>

    @Query("SELECT * FROM tp_question_attempts ORDER BY timestamp DESC")
    suspend fun getAllAttempts(): List<TpQuestionAttempt>

    /** the answers of one test (track, any letter case) given since [since], for the readiness score's weak subjects */
    @Query("SELECT * FROM tp_question_attempts WHERE LOWER(track) = LOWER(:track) AND timestamp >= :since")
    suspend fun attemptsSince(track: String, since: Long): List<TpQuestionAttempt>

    // Feed
    @Query("SELECT * FROM feed_posts_local ORDER BY id DESC")
    fun observeFeed(): Flow<List<FeedPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<FeedPostEntity>)

    @Query("UPDATE feed_posts_local SET isLiked = :liked, likeCount = likeCount + :delta WHERE id = :id")
    suspend fun toggleLike(id: Long, liked: Boolean, delta: Int)
}

@Database(entities = [TpQuestionAttempt::class, FeedPostEntity::class], version = 2, exportSchema = false)
abstract class TestPrepDatabase : RoomDatabase() {
    abstract fun testPrepDao(): TestPrepDao

    companion object {
        @Volatile
        private var INSTANCE: TestPrepDatabase? = null

        fun getInstance(context: Context): TestPrepDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TestPrepDatabase::class.java,
                    "testprep_offline_v2.db"
                ).fallbackToDestructiveMigration().build().also { db ->
                    INSTANCE = db
                    // Seed sample feed posts if empty
                    CoroutineScope(Dispatchers.IO).launch {
                        db.testPrepDao().insertPosts(
                            listOf(
                                FeedPostEntity(
                                    id = 1L,
                                    author = "Ali Khan",
                                    body = "Studied 20 questions in PST Practice today with 90% accuracy! Consistency is key. 🎯",
                                    kind = "stats",
                                    likeCount = 6,
                                    commentCount = 2,
                                    isLiked = false,
                                    createdAt = "Today, 10:30 AM"
                                ),
                                FeedPostEntity(
                                    id = 2L,
                                    author = "Sara Ahmed",
                                    body = "💡 Biology Class 9 Question: What organelle is called the powerhouse of the cell? Answer: Mitochondria.",
                                    kind = "question",
                                    likeCount = 12,
                                    commentCount = 4,
                                    isLiked = true,
                                    createdAt = "Today, 8:15 AM"
                                ),
                                FeedPostEntity(
                                    id = 3L,
                                    author = "Usman Tariq",
                                    body = "Completed 100 questions of Mathematics syllabus today! ETEA cadre practice is going strong. 📐✨",
                                    kind = "stats",
                                    likeCount = 9,
                                    commentCount = 1,
                                    isLiked = false,
                                    createdAt = "Yesterday"
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}
