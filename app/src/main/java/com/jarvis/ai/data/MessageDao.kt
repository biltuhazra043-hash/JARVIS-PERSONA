package com.jarvis.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MessageDao {

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("SELECT * FROM messages ORDER BY id DESC LIMIT :limit")
    suspend fun recent(limit: Int = 30): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY id DESC")
    suspend fun all(): List<MessageEntity>

    @Query("DELETE FROM messages")
    suspend fun clear()
}
