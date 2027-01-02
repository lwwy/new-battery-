package app.marlboroadvance.mpvex.database.repository

import app.marlboroadvance.mpvex.database.dao.OperaTitleMarkDao
import app.marlboroadvance.mpvex.database.entities.OperaTitleMarkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** In-memory mirror of the opera title marks, shared by the browser and the player. */
class OperaTitleMarkRepository(
  private val dao: OperaTitleMarkDao,
) {
  private val _markedNames = MutableStateFlow<Set<String>>(emptySet())
  val markedNames: StateFlow<Set<String>> = _markedNames.asStateFlow()

  suspend fun refresh() =
    withContext(Dispatchers.IO) {
      _markedNames.value = dao.getAllMarkedNames().toSet()
    }

  fun isMarked(displayName: String): Boolean = displayName in _markedNames.value

  suspend fun mark(displayNames: Collection<String>) =
    withContext(Dispatchers.IO) {
      if (displayNames.isEmpty()) return@withContext
      val now = System.currentTimeMillis()
      dao.insertAll(displayNames.map { OperaTitleMarkEntity(it, now) })
      _markedNames.value = dao.getAllMarkedNames().toSet()
    }

  suspend fun unmark(displayNames: Collection<String>) =
    withContext(Dispatchers.IO) {
      if (displayNames.isEmpty()) return@withContext
      dao.deleteByNames(displayNames.toList())
      _markedNames.value = dao.getAllMarkedNames().toSet()
    }

  suspend fun clearAll() =
    withContext(Dispatchers.IO) {
      dao.clearAll()
      _markedNames.value = emptySet()
    }
}
