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
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ModelItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ModelDao {
  @Query("SELECT * FROM models ORDER BY isFavorite DESC, isFree DESC, displayName ASC")
  fun observeAll(): Flow<List<ModelItem>>

  @Query("SELECT * FROM models WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ModelItem?

  @Query("SELECT COUNT(*) FROM models")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(models: List<ModelItem>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(model: ModelItem)

  @Update
  suspend fun update(model: ModelItem)

  @Query("DELETE FROM models WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("UPDATE models SET isEnabledInConfig = :enabled WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean)

  @Query("UPDATE models SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: String, favorite: Boolean)
}

@Dao
interface ChatDao {
  @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
  fun observeSessions(): Flow<List<ChatSession>>

  @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
  fun observeMessages(sessionId: String): Flow<List<ChatMessage>>

  @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND isError = 0 ORDER BY createdAt ASC")
  suspend fun getValidMessages(sessionId: String): List<ChatMessage>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSession(session: ChatSession)

  @Query("UPDATE chat_sessions SET title = :title, modelId = :modelId, updatedAt = :updatedAt WHERE id = :sessionId")
  suspend fun updateSessionMeta(sessionId: String, title: String, modelId: String, updatedAt: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: ChatMessage)

  @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
  suspend fun clearMessages(sessionId: String)

  @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
  suspend fun deleteSession(sessionId: String)
}

@Dao
interface SettingsDao {
  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  fun observe(): Flow<AppSettings?>

  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  suspend fun get(): AppSettings?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(settings: AppSettings)
}

@Database(
  entities = [ModelItem::class, ChatSession::class, ChatMessage::class, AppSettings::class],
  version = 1,
  exportSchema = false,
)
abstract class FreeAILolDatabase : RoomDatabase() {
  abstract fun modelDao(): ModelDao
  abstract fun chatDao(): ChatDao
  abstract fun settingsDao(): SettingsDao

  companion object {
    @Volatile private var INSTANCE: FreeAILolDatabase? = null

    fun getInstance(context: Context): FreeAILolDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                FreeAILolDatabase::class.java,
                "freeailol.db",
              )
              .fallbackToDestructiveMigration(true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
