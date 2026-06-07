package com.example.vault

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "secured_files")
data class SecuredFile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val encryptedName: String, // x82a.enc etc
    val fileType: String,      // "photo" or "video"
    val originalDate: Long = System.currentTimeMillis()
)

@Dao
interface SecuredFileDao {
    @Query("SELECT * FROM secured_files ORDER BY originalDate DESC")
    fun getAllSecuredFiles(): Flow<List<SecuredFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecuredFile(securedFile: SecuredFile)

    @Delete
    suspend fun deleteSecuredFile(securedFile: SecuredFile)
}

@Database(entities = [SecuredFile::class], version = 1, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun securedFileDao(): SecuredFileDao
}
