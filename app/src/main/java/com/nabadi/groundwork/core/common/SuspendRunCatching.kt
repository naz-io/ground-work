package com.nabadi.groundwork.core.common

import kotlin.coroutines.cancellation.CancellationException

/**
 * A coroutine-safe version of [kotlin.runCatching].
 *
 * Wraps execution of [block] in a [Result], returning [Result.success] on success or
 * [Result.failure] for any caught [Exception].
 *
 * Unlike [kotlin.runCatching], this rethrows [CancellationException] so coroutine
 * cancellation is preserved, and catches [Exception] rather than [Throwable] so severe
 * errors like [OutOfMemoryError] are not swallowed.
 *
 * @param block The lambda or suspend block to execute.
 * @return A [Result] containing the success value or failure exception.
 * @throws CancellationException if the enclosing coroutine was cancelled.
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (exception: Exception) {
        Result.failure(exception)
    }
