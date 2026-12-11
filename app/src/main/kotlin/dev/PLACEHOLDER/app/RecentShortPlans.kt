package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.PlaybackPlan

private const val SHORT_PLAN_TTL_MS = 10 * 60_000L
private const val SHORT_PLAN_CAPACITY = 4

internal fun isShortPlanFresh(startedAt: Long, now: Long): Boolean =
    now - startedAt in 0L until SHORT_PLAN_TTL_MS

internal class RecentShortPlans(private val now: () -> Long) {
    private val plans = LinkedHashMap<String, Pair<Long, PlaybackPlan>>(4, .75f, true)

    operator fun get(id: String): PlaybackPlan? {
        val (startedAt, plan) = plans[id] ?: return null
        if (isShortPlanFresh(startedAt, now())) return plan
        plans.remove(id)
        return null
    }

    fun put(id: String, plan: PlaybackPlan) {
        plans[id] = now() to plan
        if (plans.size > SHORT_PLAN_CAPACITY) plans.remove(plans.keys.first())
    }

    fun retain(ids: Set<String>) { plans.keys.retainAll(ids) }

    fun remove(id: String) {
        plans.remove(id)
    }
}
