package app.marlboroadvance.mpvex.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.marlboroadvance.mpvex.database.entities.OperaTitleMarkEntity

@Dao
interface OperaTitleMarkDao {
  @Query("SELECT displayName FROM opera_title_mark")
  suspend fun getAllMarkedNames(): List<String>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAll(marks: List<OperaTitleMarkEntity>)

  @Query("DELETE FROM opera_title_mark WHERE displayName IN (:displayNames)")
  suspend fun deleteByNames(displayNames: List<String>)

  @Query("DELETE FROM opera_title_mark")
  suspend fun clearAll()
}
