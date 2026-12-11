package dev.PLACEHOLDER.app.data.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** A bounded monotonic-clock cache. A waiter owns no producer job. */
internal class PageCache<K, V>(
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
    private val capacity: Int = 16,
    private val ttlMillis: Long = 120_000,
) {
    private data class Entry<V>(val value: V, val created: Long)
    data class Measurements(
        val hits: Long,
        val coldLoads: Long,
        val sharedWaits: Long,
        val coldNanos: Long,
        val hitNanos: Long,
    )
    private var hits = 0L
    private var coldLoads = 0L
    private var sharedWaits = 0L
    private var coldNanos = 0L
    private var hitNanos = 0L
    fun measurements() = synchronized(this) {
        Measurements(hits, coldLoads, sharedWaits, coldNanos, hitNanos)
    }
    private val values = LinkedHashMap<K, Entry<V>>(16, .75f, true)
    private val pending = mutableMapOf<K, CompletableDeferred<V>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    suspend fun get(key: K, refresh: Boolean = false, loader: suspend () -> V): V {
        val started = System.nanoTime()
        var launch = false
        val deferred = synchronized(this) {
            values[key]?.takeUnless { refresh }?.let {
                if (now() - it.created <
                    ttlMillis
                ) {
                    hits++
                    hitNanos += System.nanoTime() - started
                    return it.value
                } else {
                    values.remove(key)
                }
            }
            pending[key]?.also { sharedWaits++ }
                ?: CompletableDeferred<V>().also {
                    pending[key] = it
                    launch = true
                    coldLoads++
                }
        }
        if (launch) {
            scope.launch {
                try {
                    val result = loader()
                    synchronized(this@PageCache) {
                        coldNanos += System.nanoTime() - started
                        values[key] = Entry(result, now())
                        while (values.size > capacity) values.remove(values.keys.first())
                        pending.remove(key)
                    }
                    deferred.complete(result)
                } catch (error: Throwable) {
                    synchronized(this@PageCache) { pending.remove(key) }
                    // A producer deadline is a source failure, not cancellation of its waiters.
                    deferred.completeExceptionally(if (error is kotlinx.coroutines.TimeoutCancellationException)
                        java.io.IOException("Source request timed out", error) else error)
                }
            }
        }
        return deferred.await()
    }
}
