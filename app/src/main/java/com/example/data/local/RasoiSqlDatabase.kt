package com.example.data.local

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
import com.example.data.DailyMenuItem
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "ai_chat_messages")
data class AiChatMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val persona: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "analyzed_documents")
data class AnalyzedDocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val documentType: String,
    val summary: String,
    val extractedHighlights: String,
    val actionItems: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_dishes")
data class CachedDishIndexEntity(
    @PrimaryKey val dishId: String,
    val kitchenId: String,
    val kitchenName: String,
    val name: String,
    val category: String,
    val dietaryTag: String,
    val priceRupees: Int,
    val caloriesKcal: Int,
    val proteinGrams: Int,
    val inStock: Boolean,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface RasoiSqlDao {
    @Query("SELECT * FROM ai_chat_messages WHERE userId = :userId AND persona = :persona ORDER BY timestampMillis ASC")
    fun observeChatMessages(userId: String, persona: String): Flow<List<AiChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: AiChatMessageEntity)

    @Query("DELETE FROM ai_chat_messages WHERE userId = :userId AND persona = :persona")
    suspend fun clearChatMessages(userId: String, persona: String)

    @Query("SELECT * FROM analyzed_documents WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 20")
    fun observeAnalyzedDocuments(userId: String): Flow<List<AnalyzedDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalyzedDocument(doc: AnalyzedDocumentEntity)

    @Query("DELETE FROM analyzed_documents WHERE id = :docId")
    suspend fun deleteAnalyzedDocument(docId: String)

    @Query("SELECT * FROM cached_dishes ORDER BY priceRupees ASC")
    fun observeCachedDishes(): Flow<List<CachedDishIndexEntity>>

    @Query(
        "SELECT * FROM cached_dishes " +
            "WHERE inStock = 1 " +
            "AND priceRupees <= :maxPriceRupees " +
            "AND proteinGrams >= :minProteinGrams " +
            "AND (:query = '' OR name LIKE '%' || :query || '%' OR kitchenName LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR dietaryTag LIKE '%' || :query || '%') " +
            "ORDER BY proteinGrams DESC, priceRupees ASC"
    )
    fun queryCachedDishes(
        query: String,
        maxPriceRupees: Int,
        minProteinGrams: Int
    ): Flow<List<CachedDishIndexEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedDishes(dishes: List<CachedDishIndexEntity>)

    @Query("DELETE FROM cached_dishes")
    suspend fun clearCachedDishes()

    @Query("SELECT COUNT(*) FROM cached_dishes")
    fun observeCachedDishCount(): Flow<Int>
}

@Database(
    entities = [
        AiChatMessageEntity::class,
        AnalyzedDocumentEntity::class,
        CachedDishIndexEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RasoiSqlDatabase : RoomDatabase() {
    abstract fun rasoiSqlDao(): RasoiSqlDao

    companion object {
        @Volatile
        private var INSTANCE: RasoiSqlDatabase? = null

        fun getInstance(context: Context): RasoiSqlDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RasoiSqlDatabase::class.java,
                    "apnirasoi_local_sql.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class RasoiSqlRepository(private val dao: RasoiSqlDao) {

    fun observeChatMessages(userId: String, persona: String): Flow<List<AiChatMessageEntity>> =
        dao.observeChatMessages(userId, persona)

    suspend fun saveChatMessage(
        id: String,
        userId: String,
        persona: String,
        isUser: Boolean,
        text: String
    ) {
        dao.insertChatMessage(
            AiChatMessageEntity(
                id = id,
                userId = userId,
                persona = persona,
                isUser = isUser,
                text = text,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearChat(userId: String, persona: String) =
        dao.clearChatMessages(userId, persona)

    fun observeAnalyzedDocuments(userId: String): Flow<List<AnalyzedDocumentEntity>> =
        dao.observeAnalyzedDocuments(userId)

    suspend fun saveAnalyzedDocument(entity: AnalyzedDocumentEntity) =
        dao.insertAnalyzedDocument(entity)

    suspend fun deleteAnalyzedDocument(docId: String) =
        dao.deleteAnalyzedDocument(docId)

    fun observeCachedDishes(): Flow<List<CachedDishIndexEntity>> =
        dao.observeCachedDishes()

    fun observeCachedDishCount(): Flow<Int> =
        dao.observeCachedDishCount()

    fun queryCachedDishes(
        query: String,
        maxPriceRupees: Int,
        minProteinGrams: Int
    ): Flow<List<CachedDishIndexEntity>> =
        dao.queryCachedDishes(query, maxPriceRupees, minProteinGrams)

    suspend fun syncMenuToLocalSql(menuItems: List<DailyMenuItem>) {
        if (menuItems.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = menuItems.map { item ->
            CachedDishIndexEntity(
                dishId = item.id.ifBlank { "${item.kitchenId}_${item.name}" },
                kitchenId = item.kitchenId,
                kitchenName = item.kitchenName,
                name = item.name,
                category = item.category,
                dietaryTag = item.dietaryEnum.label,
                priceRupees = (item.effectivePriceCents / 100L).toInt(),
                caloriesKcal = item.caloriesKcal.toInt(),
                proteinGrams = item.proteinGrams.toInt(),
                inStock = item.inStock,
                syncedAtMillis = now
            )
        }
        dao.clearCachedDishes()
        dao.upsertCachedDishes(entities)
    }
}
