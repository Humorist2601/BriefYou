package com.ay.briefyou.brief.feeds

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which feeds keep failing, and why. A sync reports every feed it could not read ([failed], with the
 * reason worked out by [classify]) and every feed it could ([succeeded]); a feed that has failed
 * [FLAG_AFTER] syncs in a row is *flagged* and shows up in [flagged], which the Feeds page marks and
 * the "Feeds with problems" sheet lists. Kept in SharedPreferences (feed id to one line), so it
 * survives the app being closed. A phone-only (local) account only: other accounts fetch feeds on a server.
 */
object FeedFailures {
    enum class Reason { NotFound, Blocked, LoginNeeded, Timeout, Unreachable, NotFeed, ServerError, Other }

    /** [code] is the HTTP status the site answered with (0 when it did not answer). */
    data class Failure(val reason: Reason, val code: Int, val firstAt: Long, val lastAt: Long, val count: Int)

    /** Failed syncs in a row before a feed is shown as having a problem: one bad moment stays quiet. */
    const val FLAG_AFTER = 3

    private const val PREFS = "feed_failures"

    private val all = HashMap<String, Failure>()
    private var loaded = false
    private val mutableFlagged = MutableStateFlow<Map<String, Failure>>(emptyMap())

    /** Feed id to its failure, for the feeds that have failed [FLAG_AFTER] syncs or more in a row. */
    val flagged: StateFlow<Map<String, Failure>> = mutableFlagged.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Reads what was remembered (once); the Feeds page calls this so the marks are there before any sync. */
    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        prefs(context).all.forEach { (id, value) ->
            val f = (value as? String)?.split('|') ?: return@forEach
            if (f.size < 5) return@forEach
            val reason = runCatching { Reason.valueOf(f[0]) }.getOrDefault(Reason.Other)
            all[id] = Failure(reason, f[1].toIntOrNull() ?: 0, f[2].toLongOrNull() ?: 0L, f[3].toLongOrNull() ?: 0L, f[4].toIntOrNull() ?: 1)
        }
        publish()
    }

    private fun publish() {
        mutableFlagged.value = all.filterValues { it.count >= FLAG_AFTER }
    }

    /** The feed could not be read. */
    @Synchronized
    fun failed(context: Context, feedId: String, reason: Reason, code: Int) {
        load(context)
        val now = System.currentTimeMillis()
        val old = all[feedId]
        val next =
            if (old == null) Failure(reason, code, now, now, 1)
            else old.copy(reason = reason, code = code, lastAt = now, count = old.count + 1)
        all[feedId] = next
        prefs(context).edit { putString(feedId, "${next.reason.name}|${next.code}|${next.firstAt}|${next.lastAt}|${next.count}") }
        publish()
    }

    /** The feed was read: it has no problem any more. */
    @Synchronized
    fun succeeded(context: Context, feedId: String) {
        load(context)
        if (all.remove(feedId) == null) return
        prefs(context).edit { remove(feedId) }
        publish()
    }

    /** Every feed that failed in its latest sync (flagged or not): what "retry" tries again. */
    @Synchronized
    fun failingIds(context: Context): Set<String> {
        load(context)
        return all.keys.toSet()
    }

    /** The feed was deleted. */
    fun forget(context: Context, feedId: String) = succeeded(context, feedId)

    /** The reason a feed could not be read, from the HTTP status the site answered with (0 = none) and what was thrown. */
    fun classify(error: Throwable, status: Int): Pair<Reason, Int> {
        when (status) {
            404, 410 -> return Reason.NotFound to status
            401 -> return Reason.LoginNeeded to status
            403, 451 -> return Reason.Blocked to status
            in 500..599 -> return Reason.ServerError to status
            in 400..499 -> return Reason.Other to status
        }
        var e: Throwable? = error
        while (e != null) {
            if (e is java.io.InterruptedIOException) return Reason.Timeout to 0
            if (e is java.net.UnknownHostException || e is java.net.ConnectException || e is java.net.NoRouteToHostException || e is javax.net.ssl.SSLException) {
                return Reason.Unreachable to 0
            }
            val name = e.javaClass.name
            if (name.startsWith("com.rometools") || name.startsWith("org.jdom") || name.startsWith("org.xml")) return Reason.NotFeed to 0
            e = e.cause?.takeIf { it !== e }
        }
        return Reason.Other to 0
    }
}
