package com.example.data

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
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "APP", "FOLDER", "WIDGET"
    val page: Int,
    val orderIndex: Int,
    val isDock: Boolean = false,
    val packageName: String? = null,
    val activityName: String? = null,
    val folderTitle: String? = null,
    val folderAppsSerialized: String? = null,
    val appWidgetId: Int? = null,
    val spanX: Int = 4,
    val spanY: Int = 2
) {
    fun toDomain(): HomeItem? = when (type) {
        "APP" -> {
            val pkg = packageName ?: return null
            val act = activityName ?: return null
            HomeItem.AppShortcut(
                id = id,
                page = page,
                orderIndex = orderIndex,
                isDock = isDock,
                packageName = pkg,
                activityName = act
            )
        }
        "FOLDER" -> {
            val apps = folderAppsSerialized
                ?.split("|")
                ?.mapNotNull { AppComponentKey.deserialize(it) }
                ?: emptyList()
            HomeItem.Folder(
                id = id,
                page = page,
                orderIndex = orderIndex,
                title = folderTitle ?: "Folder",
                apps = apps
            )
        }
        "WIDGET" -> {
            val wId = appWidgetId ?: return null
            HomeItem.Widget(
                id = id,
                page = page,
                orderIndex = orderIndex,
                appWidgetId = wId,
                spanX = spanX,
                spanY = spanY
            )
        }
        else -> null
    }

    companion object {
        fun fromDomain(item: HomeItem): HomeItemEntity = when (item) {
            is HomeItem.AppShortcut -> HomeItemEntity(
                id = item.id,
                type = "APP",
                page = item.page,
                orderIndex = item.orderIndex,
                isDock = item.isDock,
                packageName = item.packageName,
                activityName = item.activityName
            )
            is HomeItem.Folder -> HomeItemEntity(
                id = item.id,
                type = "FOLDER",
                page = item.page,
                orderIndex = item.orderIndex,
                isDock = false,
                folderTitle = item.title,
                folderAppsSerialized = item.apps.joinToString("|") { it.serialize() }
            )
            is HomeItem.Widget -> HomeItemEntity(
                id = item.id,
                type = "WIDGET",
                page = item.page,
                orderIndex = item.orderIndex,
                isDock = false,
                appWidgetId = item.appWidgetId,
                spanX = item.spanX,
                spanY = item.spanY
            )
        }
    }
}

@Entity(tableName = "recent_apps")
data class RecentAppEntity(
    @PrimaryKey val componentSerialized: String,
    val lastLaunchedMillis: Long
)

@Dao
interface HomeLayoutDao {
    @Query("SELECT * FROM home_items ORDER BY isDock ASC, page ASC, orderIndex ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT COUNT(*) FROM home_items")
    suspend fun countItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<HomeItemEntity>)

    @Update
    suspend fun updateItem(item: HomeItemEntity)

    @Update
    suspend fun updateItems(items: List<HomeItemEntity>)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM home_items")
    suspend fun clearAllHomeItems()

    @Transaction
    suspend fun replaceAllHomeItems(items: List<HomeItemEntity>) {
        clearAllHomeItems()
        insertItems(items)
    }

    @Query("SELECT * FROM recent_apps ORDER BY lastLaunchedMillis DESC LIMIT 12")
    fun observeRecentApps(): Flow<List<RecentAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordRecentApp(entity: RecentAppEntity)

    @Query("DELETE FROM recent_apps WHERE componentSerialized LIKE :packagePrefix")
    suspend fun removeRecentForPackage(packagePrefix: String)
}

@Database(
    entities = [HomeItemEntity::class, RecentAppEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun homeLayoutDao(): HomeLayoutDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        fun getInstance(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "best_ios_launcher.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class LauncherLayoutRepository(private val dao: HomeLayoutDao) {

    val homeItems: Flow<List<HomeItem>> = dao.observeHomeItems().map { list ->
        list.mapNotNull { it.toDomain() }
    }

    val recentApps: Flow<List<AppComponentKey>> = dao.observeRecentApps().map { list ->
        list.mapNotNull { AppComponentKey.deserialize(it.componentSerialized) }
    }

    suspend fun isInitialized(): Boolean = dao.countItems() > 0

    suspend fun insertItem(item: HomeItem): Long = dao.insertItem(HomeItemEntity.fromDomain(item))

    suspend fun insertAll(items: List<HomeItem>) {
        dao.insertItems(items.map { HomeItemEntity.fromDomain(it) })
    }

    suspend fun updateItem(item: HomeItem) {
        dao.updateItem(HomeItemEntity.fromDomain(item))
    }

    suspend fun updateItems(items: List<HomeItem>) {
        dao.updateItems(items.map { HomeItemEntity.fromDomain(it) })
    }

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAllHomeItems()

    suspend fun replaceAll(items: List<HomeItem>) {
        dao.replaceAllHomeItems(items.map { HomeItemEntity.fromDomain(it) })
    }

    suspend fun recordLaunch(key: AppComponentKey) {
        dao.recordRecentApp(
            RecentAppEntity(
                componentSerialized = key.serialize(),
                lastLaunchedMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeRecentForPackage(packageName: String) {
        dao.removeRecentForPackage("$packageName/%")
    }
}
