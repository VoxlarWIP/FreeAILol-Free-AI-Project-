package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.AiPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ModelItem
import com.example.data.model.WorkflowItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ModelDao {
  @Query("SELECT * FROM models ORDER BY isEnabledInConfig DESC, isFavorite DESC, isFree DESC, displayName ASC")
  fun observeAll(): Flow<List<ModelItem>>

  @Query("SELECT * FROM models")
  suspend fun getAllNow(): List<ModelItem>

  @Query("SELECT * FROM models WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ModelItem?

  @Query("SELECT COUNT(*) FROM models")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(models: List<ModelItem>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(model: ModelItem)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(models: List<ModelItem>)

  @Update
  suspend fun update(model: ModelItem)

  @Query("DELETE FROM models WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM models")
  suspend fun deleteAll()

  @Query("UPDATE models SET isEnabledInConfig = :enabled WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean)

  @Query("UPDATE models SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: String, favorite: Boolean)

  @Query("UPDATE models SET isEnabledInConfig = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
  suspend fun enableOnly(activeId: String)
}

@Dao
interface ChatDao {
  @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
  fun observeSessions(): Flow<List<ChatSession>>

  @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
  suspend fun getAllSessionsNow(): List<ChatSession>

  @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
  suspend fun getAllMessagesNow(): List<ChatMessage>

  @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
  fun observeMessages(sessionId: String): Flow<List<ChatMessage>>

  @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND isError = 0 ORDER BY createdAt ASC")
  suspend fun getValidMessages(sessionId: String): List<ChatMessage>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSession(session: ChatSession)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSessions(sessions: List<ChatSession>)

  @Query("UPDATE chat_sessions SET title = :title, modelId = :modelId, updatedAt = :updatedAt WHERE id = :sessionId")
  suspend fun updateSessionMeta(sessionId: String, title: String, modelId: String, updatedAt: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: ChatMessage)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessages(messages: List<ChatMessage>)

  @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
  suspend fun clearMessages(sessionId: String)

  @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
  suspend fun deleteSession(sessionId: String)

  @Query("DELETE FROM chat_messages")
  suspend fun deleteAllMessages()

  @Query("DELETE FROM chat_sessions")
  suspend fun deleteAllSessions()
}

@Dao
interface SettingsDao {
  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  fun observe(): Flow<AppSettings?>

  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  suspend fun get(): AppSettings?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(settings: AppSettings)

  @Query("DELETE FROM app_settings")
  suspend fun deleteAll()
}

@Dao
interface AiPreferencesDao {
  @Query("SELECT * FROM ai_preferences WHERE id = 1 LIMIT 1")
  fun observe(): Flow<AiPreferences?>

  @Query("SELECT * FROM ai_preferences WHERE id = 1 LIMIT 1")
  suspend fun get(): AiPreferences?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(prefs: AiPreferences)

  @Query("DELETE FROM ai_preferences")
  suspend fun deleteAll()
}

@Dao
interface WorkflowDao {
  @Query("SELECT * FROM workflows ORDER BY isBuiltIn DESC, createdAt ASC")
  fun observeAll(): Flow<List<WorkflowItem>>

  @Query("SELECT * FROM workflows")
  suspend fun getAllNow(): List<WorkflowItem>

  @Query("SELECT COUNT(*) FROM workflows")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(items: List<WorkflowItem>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: WorkflowItem)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<WorkflowItem>)

  @Query("UPDATE workflows SET lastRunAt = :timestamp WHERE id = :id")
  suspend fun updateLastRun(id: String, timestamp: Long)

  @Query("DELETE FROM workflows WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM workflows")
  suspend fun deleteAll()
}

@Database(
  entities = [
    ModelItem::class,
    ChatSession::class,
    ChatMessage::class,
    AppSettings::class,
    AiPreferences::class,
    WorkflowItem::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class FreeAILolDatabase : RoomDatabase() {
  abstract fun modelDao(): ModelDao
  abstract fun chatDao(): ChatDao
  abstract fun settingsDao(): SettingsDao
  abstract fun aiPreferencesDao(): AiPreferencesDao
  abstract fun workflowDao(): WorkflowDao

  companion object {
    @Volatile private var INSTANCE: FreeAILolDatabase? = null

    fun getInstance(context: Context): FreeAILolDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                FreeAILolDatabase::class.java,
                "com.fai.lol.db",
              )
              .fallbackToDestructiveMigration(true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
