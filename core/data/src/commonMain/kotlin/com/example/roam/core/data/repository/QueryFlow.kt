package com.example.roam.core.data.repository

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Emits the results now and whenever they change. SQLDelight re-runs a query after any write to
 * its tables, so unchanged results are filtered out. Comparing and mapping rows happens on
 * [context] too: collectors are usually on the main thread, and a journal can be long.
 */
internal fun <Row : Any, T> Query<Row>.observeList(context: CoroutineContext, map: (Row) -> T): Flow<List<T>> =
    asFlow().mapToList(context).distinctUntilChanged().map { rows -> rows.map(map) }.flowOn(context)
