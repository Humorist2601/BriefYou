package com.ay.briefyou.brief.kagi

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Opens a Kagi News story's address from within an article: in the app when it has it, else on Kagi's site. */
val LocalOpenKagiStory = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * The topics whose version of a Kagi News story was merged into another's row, by the article that
 * stayed: the "+ Pakistan" on its row. Kept from the filters' log (see BriefFilters), so an Undo takes it
 * away. Brief You.
 */
object KagiMerged {
    private const val PREFS = "brief_kagi_merged"
    private const val KEY = "topics"

    private var byArticle by mutableStateOf<Map<String, List<String>>>(emptyMap())

    fun start(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()).orEmpty()
            if (byArticle.isEmpty()) byArticle = read(saved)
        }
    }

    /** [merged]: the staying article's id and the topic merged into it. */
    fun save(context: Context, merged: List<Pair<String, String>>) {
        val set = merged.mapTo(HashSet()) { (id, topic) -> "$id\n$topic" }
        byArticle = read(set)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putStringSet(KEY, set) }
    }

    private fun read(set: Set<String>): Map<String, List<String>> =
        set.groupBy({ it.substringBefore('\n') }, { it.substringAfter('\n') }).mapValues { it.value.sorted() }

    /** "+ Pakistan", or "+ 2 topics"; null for any other article. */
    fun label(articleId: String): String? {
        val topics = byArticle[articleId] ?: return null
        return if (topics.size == 1) "+ ${topics[0]}" else "+ ${topics.size} topics"
    }
}

/** The label on a row that stands for more than one topic's story. */
@Composable
fun KagiMergedLabel(label: String?) {
    if (label == null) return
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier.padding(start = 6.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
