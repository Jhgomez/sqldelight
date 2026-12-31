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
import app.cash.sqldelight.SuspendingTransacter
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.TransacterBase
import app.cash.sqldelight.TransactionCallbacks
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.withContext

internal expect class OffsetQueryPagingSource<RowType : Any>(
  queryProvider: (limit: Int, offset: Int) -> Query<RowType>,
  countQuery: Query<Int>,
  transacter: TransacterBase,
  context: CoroutineContext,
  initialOffset: Int,
) : QueryPagingSource<Int, RowType> {
  internal val queryProvider: (limit: Int, offset: Int) -> Query<RowType>
  internal val countQuery: Query<Int>
  internal val transacter: TransacterBase
  internal val context: CoroutineContext
  internal val initialOffset: Int

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, RowType>
  override fun getRefreshKey(state: PagingState<Int, RowType>): Int?
}
