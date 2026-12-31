/*
 * Copyright (C) 2016 Square, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package app.cash.sqldelight.paging3

import androidx.paging.PagingState
import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterBase
import kotlin.coroutines.CoroutineContext

internal expect class KeyedQueryPagingSource<Key : Any, RowType : Any>(
  queryProvider: (beginInclusive: Key, endExclusive: Key?) -> Query<RowType>,
  pageBoundariesProvider: (anchor: Key?, limit: Long) -> Query<Key>,
  transacter: TransacterBase,
  context: CoroutineContext,
) : QueryPagingSource<Key, RowType> {

  internal val queryProvider: (beginInclusive: Key, endExclusive: Key?) -> Query<RowType>
  internal val pageBoundariesProvider: (anchor: Key?, limit: Long) -> Query<Key>
  internal val transacter: TransacterBase
  internal val context: CoroutineContext

  internal var pageBoundaries: List<Key>?
  override val jumpingSupported: Boolean

  override fun getRefreshKey(state: PagingState<Key, RowType>): Key?

  override suspend fun load(params: LoadParams<Key>): LoadResult<Key, RowType>
}
