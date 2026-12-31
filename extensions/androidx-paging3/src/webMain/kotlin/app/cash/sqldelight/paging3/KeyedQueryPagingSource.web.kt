package app.cash.sqldelight.paging3

import androidx.paging.PagingState
import app.cash.sqldelight.Query
import app.cash.sqldelight.SuspendingTransacter
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.TransacterBase
import app.cash.sqldelight.TransactionCallbacks
import app.cash.sqldelight.async.coroutines.awaitAsList
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.withContext

internal actual class KeyedQueryPagingSource<Key : Any, RowType : Any> actual constructor(
    queryProvider: (beginInclusive: Key, endExclusive: Key?) -> Query<RowType>,
    pageBoundariesProvider: (anchor: Key?, limit: Long) -> Query<Key>,
    transacter: TransacterBase,
    context: CoroutineContext
) : QueryPagingSource<Key, RowType>() {
  internal actual val queryProvider: (beginInclusive: Key, endExclusive: Key?) -> Query<RowType> = queryProvider
  internal actual val pageBoundariesProvider: (anchor: Key?, limit: Long) -> Query<Key> = pageBoundariesProvider
  internal actual val transacter: TransacterBase = transacter
  internal actual val context: CoroutineContext = context

  internal actual var pageBoundaries: List<Key>? = null
  actual override val jumpingSupported: Boolean get() = false

  actual override fun getRefreshKey(state: PagingState<Key, RowType>): Key? {
    val boundaries = pageBoundaries ?: return null
    val last = state.pages.lastOrNull() ?: return null
    val keyIndexFromNext = last.nextKey?.let { boundaries.indexOf(it) - 1 }
    val keyIndexFromPrev = last.prevKey?.let { boundaries.indexOf(it) + 1 }
    val keyIndex = keyIndexFromNext ?: keyIndexFromPrev ?: return null

    return boundaries.getOrNull(keyIndex)
  }

  actual override suspend fun load(params: LoadParams<Key>): LoadResult<Key, RowType> {
    return withContext(context) {
      try {
        val getPagingSourceLoadResult: suspend TransactionCallbacks.() -> LoadResult<Key, RowType> = {

          val boundaries = pageBoundaries
            ?: pageBoundariesProvider(params.key, params.loadSize.toLong())
              .awaitAsList()
              .also { pageBoundaries = it }

          if (boundaries.isEmpty()) {
            @Suppress("UNCHECKED_CAST")
            currentQuery = pageBoundariesProvider(params.key, params.loadSize.toLong()) as Query<RowType>

            LoadResult.Page(
              data = emptyList(),
              prevKey = null,
              nextKey = null,
            )
          } else {
            val key = params.key ?: boundaries.first()

            require(key in boundaries)

            val keyIndex = boundaries.indexOf(key)
            val previousKey = boundaries.getOrNull(keyIndex - 1)
            val nextKey = boundaries.getOrNull(keyIndex + 1)

            val results = queryProvider(key, nextKey)
              .also { currentQuery = it }
              .awaitAsList()

            LoadResult.Page(
              data = results,
              prevKey = previousKey,
              nextKey = nextKey,
            )
          }
        }
        when (transacter) {
          is Transacter -> error("Web targets need asynchronous execution, set generateAsync to true")
          is SuspendingTransacter -> transacter.transactionWithResult(bodyWithReturn = getPagingSourceLoadResult)
        }
      } catch (e: Exception) {
        if (e is IllegalArgumentException) throw e
        LoadResult.Error(e)
      }
    }
  }
}
