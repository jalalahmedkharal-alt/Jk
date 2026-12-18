package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class CategoryWithChannels(
    @Embedded val category: CategoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "categoryId"
    )
    val channels: List<ChannelLinkEntity>
)

@Dao
interface CategoryDao {
    @Transaction
    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun observeCategoriesWithChannels(): Flow<List<CategoryWithChannels>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long)
}

@Dao
interface ChannelLinkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelLinkEntity): Long

    @Query("UPDATE channel_links SET isSelected = :isSelected WHERE id = :channelId")
    suspend fun updateSelection(channelId: Long, isSelected: Boolean)

    @Query("UPDATE channel_links SET isSelected = :isSelected")
    suspend fun updateAllSelection(isSelected: Boolean)

    @Query("UPDATE channel_links SET topicNote = :topicNote WHERE id = :channelId")
    suspend fun updateTopicNote(channelId: Long, topicNote: String)

    @Query("DELETE FROM channel_links WHERE id = :channelId")
    suspend fun deleteChannelById(channelId: Long)
}

@Dao
interface GeneratedHistoryDao {
    @Query("SELECT * FROM generated_history ORDER BY createdAt DESC")
    fun observeHistory(): Flow<List<GeneratedHistoryEntity>>

    @Query("SELECT title FROM generated_history ORDER BY createdAt DESC LIMIT 100")
    suspend fun getRecentTitles(): List<String>

    @Query("SELECT normalizedTitle FROM generated_history")
    suspend fun getAllNormalizedTitles(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GeneratedHistoryEntity>)

    @Query("DELETE FROM generated_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM generated_history")
    suspend fun clearAll()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}
