package com.ay.briefyou.brief.ai

import com.ay.briefyou.infrastructure.preference.isOn
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.google.ai.edge.litertlm.ActivationDataType
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingMode
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.ay.briefyou.infrastructure.di.ApplicationScope
import org.jsoup.Jsoup
import timber.log.Timber

/** What the app knows about the on-device model file. */
sealed interface ModelState {
    data object Missing : ModelState

    /**
     * Copying a picked file in, or [downloading] it from Hugging Face ([waiting]: the connection
     * dropped and it will carry on by itself).
     */
    data class Importing(val progress: Float?, val downloading: Boolean = false, val waiting: Boolean = false) :
        ModelState

    data class Ready(val sizeBytes: Long) : ModelState

    data class ImportFailed(val message: String) : ModelState
}

/** One article fed into a group gist. */
data class GistItem(
    val articleId: String,
    val feedName: String,
    val title: String,
    val description: String,
)

/**
 * On-device article summaries and group gists with a Gemma model run through LiteRT-LM.
 *
 * Nothing leaves the phone: the user imports a `.litertlm` model file once (for example Gemma 4
 * E2B from the litert-community page on Hugging Face), it is copied into the app's private
 * storage, and everything runs locally. The engine is loaded on first use, on the GPU (falling
 * back to the CPU, which is then remembered so later loads don't try the GPU first), and unloaded
 * after a few idle minutes so the multi-gigabyte model doesn't stay in memory.
 * The instructions sent to the model are editable in Settings → AI model.
 */
@Singleton
class GemmaSummarizer
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val appScope: CoroutineScope,
    private val settingsProvider: com.ay.briefyou.infrastructure.preference.SettingsProvider,
) {
    private val modelFile = File(context.filesDir, "models/summary-model.litertlm")
    private val prefs = context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)
    private val engineLock = Mutex()
    private val generationLock = Mutex()
    @Volatile private var engine: Engine? = null
    private var unloadJob: Job? = null
    private var importJob: Job? = null
    private val activeUses = AtomicInteger(0)
    /** An answer the model didn't stop in time; completes when it finally does. */
    @Volatile private var stuck: CompletableDeferred<Unit>? = null

    /** The working limit the loaded model was given (see [PromptBudget]). */
    @Volatile private var contextTokens = PromptBudget.CONTEXT_TOKENS

    /** What the loaded model runs on, for the stutter log. */
    @Volatile private var chip = ""

    private val _modelState = MutableStateFlow(currentFileState())
    val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    private val _articlePrompt =
        MutableStateFlow(prefs.getString(KEY_ARTICLE_PROMPT, null) ?: DEFAULT_ARTICLE_PROMPT)
    val articlePrompt: StateFlow<String> = _articlePrompt.asStateFlow()

    private val _gistPrompt =
        MutableStateFlow(prefs.getString(KEY_GIST_PROMPT, null) ?: DEFAULT_GIST_PROMPT)
    val gistPrompt: StateFlow<String> = _gistPrompt.asStateFlow()

    private val _cardPrompt =
        MutableStateFlow(prefs.getString(KEY_CARD_PROMPT, null) ?: DEFAULT_CARD_PROMPT)
    val cardPrompt: StateFlow<String> = _cardPrompt.asStateFlow()

    fun hasModel(): Boolean = modelFile.isFile && modelFile.length() > 0

    fun setArticlePrompt(value: String?) {
        val v = value?.takeIf { it.isNotBlank() }
        prefs.edit { if (v == null) remove(KEY_ARTICLE_PROMPT) else putString(KEY_ARTICLE_PROMPT, v) }
        _articlePrompt.value = v ?: DEFAULT_ARTICLE_PROMPT
    }

    fun setGistPrompt(value: String?) {
        val v = value?.takeIf { it.isNotBlank() }
        prefs.edit { if (v == null) remove(KEY_GIST_PROMPT) else putString(KEY_GIST_PROMPT, v) }
        _gistPrompt.value = v ?: DEFAULT_GIST_PROMPT
    }

    fun setCardPrompt(value: String?) {
        val v = value?.takeIf { it.isNotBlank() }
        prefs.edit { if (v == null) remove(KEY_CARD_PROMPT) else putString(KEY_CARD_PROMPT, v) }
        _cardPrompt.value = v ?: DEFAULT_CARD_PROMPT
    }

    fun customCardPrompt(): String? = prefs.getString(KEY_CARD_PROMPT, null)

    /** The instructions the user wrote, for a backup; null where the default is used. */
    fun customArticlePrompt(): String? = prefs.getString(KEY_ARTICLE_PROMPT, null)

    fun customGistPrompt(): String? = prefs.getString(KEY_GIST_PROMPT, null)

    /**
     * Copies the picked model into private storage. Runs in the app scope, so leaving the screen
     * doesn't cancel it; progress is published on [modelState].
     */
    fun importModel(uri: Uri) {
        if (importJob?.isActive == true) return
        _modelState.value = ModelState.Importing(null)
        importJob =
            appScope.launch(Dispatchers.IO) {
                val tmp = File(modelFile.parentFile, "import.tmp")
                try {
                    unload(force = true)
                    val total =
                        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
                            ?.takeIf { it > 0 }
                    modelFile.parentFile?.mkdirs()
                    val input =
                        context.contentResolver.openInputStream(uri)
                            ?: error("Could not open the selected file")
                    input.use { src ->
                        tmp.outputStream().use { dst ->
                            val buf = ByteArray(1 shl 20)
                            var copied = 0L
                            var lastReported = 0L
                            while (true) {
                                val n = src.read(buf)
                                if (n < 0) break
                                dst.write(buf, 0, n)
                                copied += n
                                if (copied - lastReported > (16 shl 20)) {
                                    lastReported = copied
                                    _modelState.value =
                                        ModelState.Importing(total?.let { copied.toFloat() / it })
                                }
                            }
                        }
                    }
                    modelFile.delete()
                    if (!tmp.renameTo(modelFile)) error("Could not save the model")
                    _modelState.value = currentFileState()
                } catch (e: CancellationException) {
                    _modelState.value = currentFileState()
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "model import failed")
                    _modelState.value =
                        ModelState.ImportFailed(e.message ?: e.javaClass.simpleName)
                } finally {
                    tmp.delete()
                }
            }
    }

    /** Downloads the model in the background (see [ModelDownload]); progress is on [modelState]. */
    fun startDownload() {
        if (importJob?.isActive == true) return
        _modelState.value = ModelState.Importing(null, downloading = true)
        ModelDownload.start(context)
    }

    fun cancelDownload() {
        ModelDownload.cancel(context)
        _modelState.value = currentFileState()
    }

    private var downloadWatch: Job? = null

    /** Shows a download that's still running from before (the app was closed meanwhile). */
    fun watchDownload() {
        if (downloadWatch?.isActive == true) return
        downloadWatch =
            appScope.launch {
                ModelDownload.running(context).collect { running ->
                    val now = _modelState.value
                    if (running && !(now is ModelState.Importing && now.downloading)) {
                        _modelState.value = ModelState.Importing(null, downloading = true)
                    }
                }
            }
    }

    internal fun onDownload(progress: Float?, waiting: Boolean = false) {
        _modelState.value = ModelState.Importing(progress, downloading = true, waiting = waiting)
    }

    internal fun onDownloadFailed(message: String) {
        _modelState.value = ModelState.ImportFailed(message)
    }

    /** Moves the downloaded file into place (the same folder, so no second copy). */
    internal suspend fun installDownloaded(part: File) {
        unload(force = true)
        // The working model stays until the new one is in place.
        val old = File(modelFile.path + ".old")
        if (modelFile.exists()) {
            old.delete()
            modelFile.renameTo(old)
        }
        if (!part.renameTo(modelFile)) {
            if (old.exists()) old.renameTo(modelFile)
            error("Could not save the model")
        }
        old.delete()
        _modelState.value = currentFileState()
    }

    fun deleteModel() {
        appScope.launch(Dispatchers.IO) {
            importJob?.cancel()
            unload(force = true)
            modelFile.delete()
            _modelState.value = ModelState.Missing
        }
    }

    /** An article's title and text within [tokens] (see [PromptBudget.trim]). */
    private fun articleText(title: String?, html: String, tokens: Int): String {
        val heading = if (title.isNullOrBlank()) "" else "Title: $title\n\n"
        return heading + PromptBudget.trim(htmlToText(html), tokens - PromptBudget.estimate(heading))
    }

    /** Streams a summary of one article. Each emission is the full text generated so far. */
    fun summarize(title: String?, html: String): Flow<String> =
        generate(SUMMARY_ROLE, checkNumbers = true, after = articlePrompt.value) { articleText(title, html, it) }

    /**
     * Streams a very short summary for a Triage card: 3 bullet points of one short sentence each,
     * so it fits on the card. Each emission is the full text generated so far.
     */
    fun summarizeForCard(title: String?, html: String): Flow<String> =
        generate(SUMMARY_ROLE, checkNumbers = true, after = cardPrompt.value) { articleText(title, html, it) }

    /**
     * Streams an answer to a question about one article, from the article only (with the last
     * few questions and answers, so follow-up questions make sense).
     */
    fun ask(
        title: String?,
        html: String,
        history: List<Pair<String, String>>,
        question: String,
    ): Flow<String> {
        val asked = conversationSoFar(history, question)
        return generate(ASK_PROMPT) { room ->
            val heading = if (title.isNullOrBlank()) "" else "Title: $title\n\n"
            val left = room - PromptBudget.estimate(heading + asked) - 8
            heading + "Article:\n" + PromptBudget.trim(htmlToText(html), left) + "\n\n" + asked
        }
    }

    /** The last few questions and answers, then the new question. */
    private fun conversationSoFar(history: List<Pair<String, String>>, question: String): String = buildString {
        for ((q, a) in history.takeLast(3)) {
            append("Question: ").append(q.take(300)).append('\n')
            append("Answer: ").append(a.take(600)).append("\n\n")
        }
        append("Question: ").append(question.take(500))
    }

    /** Streams an answer to a question about a list's articles (the gist sheet). */
    fun askGist(
        groupName: String?,
        items: List<GistItem>,
        history: List<Pair<String, String>>,
        question: String,
    ): Flow<String> {
        val asked = conversationSoFar(history, question)
        return generate(ASK_GIST_PROMPT) { room ->
            val list =
                PromptBudget.gist(
                    "Articles:\n" + gistHeading(groupName),
                    items,
                    room - PromptBudget.estimate(asked) - 8,
                )
            list.text + "\n\n" + asked
        }
    }

    /**
     * Streams a translation of numbered paragraphs ("[1] text", one per line) into [language]
     * (its English name), with the same numbers. Each emission is the full text so far.
     */
    fun translate(language: String, numbered: String): Flow<String> =
        generate(
            "You translate text for a news reader app. The user sends paragraphs, each starting with " +
                "a number in square brackets. Translate every paragraph into $language and reply with " +
                "the same numbers in square brackets, one paragraph after each number, in the same " +
                "order. Keep names, numbers and quotes accurate. If a paragraph is already in " +
                "$language, repeat it as it is. Some paragraphs contain numbered tags such as <1>words</1>. " +
                "Keep every tag pair exactly as written, around the words that translate the tagged " +
                "words, and never explain the tags. Do not add notes, explanations or anything else.",
        ) {
            numbered // translated text is never shortened (it comes in small batches)
        }

    /**
     * Streams a gist of many articles (for example everything in a group). [onFit] is told which
     * of [items] the model is given, before it starts.
     */
    fun gist(groupName: String?, items: List<GistItem>, onFit: (List<GistItem>) -> Unit): Flow<String> {
        // Kept for the stutter log.
        var stories: List<List<GistItem>> = emptyList()
        var sentCount = 0
        var last = ""
        val own = gistPrompt.value
        val instructions = if (own == DEFAULT_GIST_PROMPT && items.size < SHORT_LIST) SHORT_GIST_PROMPT else own
        return generate(GIST_ROLE, checkNumbers = true, after = instructions) { room ->
            val ordered = GistStories.order(items)
            val split =
                if (ALSO_LIST in instructions) GistStories.split(ordered) else GistStories.Split(ordered, emptyList())
            val also = if (split.also.isEmpty()) null else PromptBudget.stories("\n$ALSO_LIST:\n", split.also, room / 4)
            val list =
                PromptBudget.stories(
                    "Articles:\n" + gistHeading(groupName),
                    split.main,
                    room - (also?.let { PromptBudget.estimate(it.text) } ?: 0),
                )
            val sent = list.items + also?.items.orEmpty()
            onFit(sent)
            stories = ordered
            sentCount = sent.size
            list.text + also?.text.orEmpty()
        }
            .map { text ->
                last = text
                GistStories.tidy(text, done = false)
            }
            .filter { it.isNotEmpty() }
            .onCompletion { failed ->
                if (failed != null || last.isEmpty()) return@onCompletion
                // An "Also" story a theme already told goes once the gist is written.
                val single = GistStories.withoutRepeats(GistStories.tidy(last), stories)
                emit(single)
                if (com.ay.briefyou.brief.perf.PerfLog.enabled) {
                    log(
                        "AI gist: $sentCount of ${items.size} articles sent, as ${stories.size} stories; " +
                            "it tells of numbers ${GistStories.told(single, stories).joinToString()} in the list (roughly)"
                    )
                }
            }
            .flowOn(Dispatchers.Default) // none of this on the thread that draws
    }

    private fun gistHeading(groupName: String?): String =
        if (groupName.isNullOrBlank()) "" else "Group: $groupName\n\n"

    /**
     * For the stutter log (Nightly): how long an answer took — the wait for its first words (the
     * model reading the text in, plus loading it when it wasn't loaded) and how fast it then wrote
     * — so speeds can be compared, for example with and without speculative decoding.
     */
    private fun logTiming(startedAt: Long, firstAt: Long, chars: Int, checked: NumberCheck.Result?, estimated: Int, used: Int?) {
        if (firstAt == 0L || !com.ay.briefyou.brief.perf.PerfLog.enabled) return
        val now = android.os.SystemClock.elapsedRealtime()
        val writing = (now - firstAt).coerceAtLeast(1)
        val numbers =
            when {
                checked == null -> ""
                checked.suspect.isEmpty() -> "; every number found in the text"
                else ->
                    "; sentences removed for a wrong number: ${checked.removed}" +
                        (if (checked.removed == 0) " (kept: nothing else was left)" else "") +
                        checked.suspect.take(3).joinToString("") { " «" + it.take(160) + "»" }
            }
        log(
            "AI answer: first words after ${firstAt - startedAt} ms, then ${chars * 1000 / writing} characters/s " +
                "($chars characters in ${writing} ms); tokens: input estimated $estimated, " +
                "in context with the answer ${used ?: "unknown"}, limit $contextTokens, on the $chip" +
                numbers + "; " + memory()
        )
    }

    private fun log(line: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post { com.ay.briefyou.brief.perf.PerfLog.action(line) }
    }

    /** For the stutter log: what the app uses (graphics memory apart) and what the phone has left. */
    private fun memory(): String =
        runCatching {
                val app = android.os.Debug.MemoryInfo().also { android.os.Debug.getMemoryInfo(it) }
                val phone =
                    android.app.ActivityManager.MemoryInfo().also {
                        context.getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(it)
                    }
                val graphics = app.getMemoryStat("summary.graphics")?.toIntOrNull()?.let { it / 1024 }
                "memory: app ${app.totalPss / 1024} MB (graphics ${graphics ?: "unknown"} MB), " +
                    "phone has ${phone.availMem / 1_048_576} MB free" + if (phone.lowMemory) ", LOW" else ""
            }
            .getOrDefault("memory: unknown")

    /** The library's two ways of saying the text doesn't fit. */
    private fun isTooLong(t: Throwable): Boolean =
        t.message.orEmpty().let { "too long" in it || "Not enough space" in it }

    /**
     * Runs one request. Requests run one at a time (the engine has one conversation at a time).
     *
     * Stopping it (cancelling the collector) is done carefully: the model keeps working on its own
     * thread, so the conversation is first told to stop, and only deleted once the model says it
     * has stopped. Deleting it while the model still works on it crashes the app.
     *
     * [userText] builds the request's text for the room there is. Should the model still find it
     * too long (the estimate was off), it is built again smaller.
     */
    private fun generate(
        systemPrompt: String,
        checkNumbers: Boolean = false,
        /**
         * Instructions that go after the text: a small model loses track of them when a long text
         * stands between them and its answer.
         */
        after: String = "",
        userText: (room: Int) -> String,
    ): Flow<String> =
        flow {
                generationLock.withLock {
                    // An earlier answer the model didn't stop in time: wait (a little) for it to
                    // finish before starting another, instead of starting alongside it, which
                    // could hang. Still busy: say so, rather than loading forever.
                    stuck?.let { busy ->
                        withTimeoutOrNull(STOP_TIMEOUT_MS) { busy.await() }
                            ?: throw IllegalStateException(
                                "The model is still finishing the last answer. Try again in a moment."
                            )
                    }
                    val sb = StringBuilder()
                    val startedAt = android.os.SystemClock.elapsedRealtime()
                    var firstAt = 0L
                    val engine = acquireEngine()
                    var stillRunning = false
                    try {
                        // Stopped while the model was loading: don't start.
                        currentCoroutineContext().ensureActive()
                        val shares = listOf(1.0, 0.7, 0.4)
                        for ((attempt, share) in shares.withIndex()) {
                            val room = PromptBudget.room(contextTokens, systemPrompt + after)
                            val given = userText((room * share).toInt())
                            val text = if (after.isEmpty()) given else given.trimEnd() + "\n\n" + after
                            var tooLong = false
                            val conversation =
                                engine.createConversation(
                                    ConversationConfig(
                                        systemInstruction = Contents.of(systemPrompt),
                                        samplerConfig =
                                            SamplerConfig(topK = 40, topP = 0.95, temperature = 0.3),
                                    )
                                )
                            val chunks = Channel<String>(Channel.UNLIMITED)
                            val finished = CompletableDeferred<Unit>()
                            try {
                                conversation.sendMessageAsync(
                                    Contents.of(text),
                                    object : MessageCallback {
                                        override fun onMessage(message: Message) {
                                            chunks.trySend(message.toString())
                                        }

                                        override fun onDone() {
                                            chunks.close()
                                            finished.complete(Unit)
                                        }

                                        override fun onError(throwable: Throwable) {
                                            chunks.close(throwable)
                                            finished.complete(Unit)
                                        }
                                    },
                                )
                                // Never waits forever: if the model goes quiet (nothing at all, or
                                // nothing more for a while), the request ends with an error and a
                                // chance to try again, instead of a spinner that never stops.
                                var first = true
                                while (true) {
                                    val next =
                                        withTimeoutOrNull(if (first) FIRST_CHUNK_TIMEOUT_MS else NEXT_CHUNK_TIMEOUT_MS) {
                                            chunks.receiveCatching()
                                        } ?: throw IllegalStateException("The model stopped answering. Try again.")
                                    if (next.isClosed) {
                                        next.exceptionOrNull()?.let { throw it }
                                        break
                                    }
                                    if (first) firstAt = android.os.SystemClock.elapsedRealtime()
                                    first = false
                                    sb.append(next.getOrThrow())
                                    emit(sb.toString().trim())
                                }
                                val checked =
                                    if (checkNumbers) NumberCheck.clean(sb.toString().trim(), given) else null
                                if (checked != null && checked.removed > 0) emit(checked.text)
                                logTiming(
                                    startedAt,
                                    firstAt,
                                    sb.length,
                                    checked,
                                    PromptBudget.estimate(systemPrompt) + PromptBudget.estimate(text),
                                    runCatching { conversation.getTokenCount() }.getOrNull(),
                                )
                            } catch (t: Throwable) {
                                if (t is CancellationException || sb.isNotEmpty() || attempt == shares.lastIndex || !isTooLong(t)) throw t
                                Timber.w(t, "text too long for the model, trying a shorter one")
                                tooLong = true
                                finished.complete(Unit) // refused outright: nothing is left running
                            } finally {
                                if (!finished.isCompleted) {
                                    runCatching { conversation.cancelProcess() }
                                        .onFailure { Timber.w(it, "could not stop the model") }
                                    withContext(NonCancellable) {
                                        withTimeoutOrNull(STOP_TIMEOUT_MS) { finished.await() }
                                    }
                                }
                                if (finished.isCompleted) {
                                    runCatching { conversation.close() }
                                } else {
                                    // The model never said it stopped. Leaving the conversation (and
                                    // the engine) alone is better than crashing; it's closed, and the
                                    // engine released, once the model does say so. Until then the next
                                    // request waits for it (see above).
                                    Timber.w("model did not stop in time; keeping the engine loaded")
                                    stillRunning = true
                                    stuck = finished
                                    appScope.launch {
                                        finished.await()
                                        runCatching { conversation.close() }
                                        if (stuck === finished) stuck = null
                                        if (activeUses.decrementAndGet() == 0) scheduleUnload()
                                    }
                                }
                            }
                            if (!tooLong || stillRunning) break
                        }
                    } finally {
                        if (!stillRunning && activeUses.decrementAndGet() == 0) scheduleUnload()
                    }
                }
            }
            .flowOn(Dispatchers.Default)

    /**
     * Brief You is on screen: the model loads in the background a moment later (after the app's
     * start-up animations), so every AI feature answers without waiting for it — Google's own
     * advice for LiteRT-LM, whose loading can take up to 10 seconds. Only when the phone can
     * afford it: not in battery saver, with battery to spare (or charging) and enough free
     * memory, and only when Prepare the model at start is on; otherwise it loads on first use. It stays loaded while the app is open.
     */
    fun onAppForeground() {
        inForeground = true
        unloadJob?.cancel()
        warmJob?.cancel()
        warmJob =
            appScope.launch(Dispatchers.Default) {
                delay(WARM_UP_DELAY_MS)
                // Settings → AI settings → Prepare the model at start: off, it loads on first use.
                if (!settingsProvider.settings.isOn(com.ay.briefyou.infrastructure.preference.BriefSwitch.PrepareAiModel)) return@launch
                if (engine != null || !hasModel() || !canAfford()) return@launch
                try {
                    acquireEngine()
                    // Left the app while it loaded: unload later as usual.
                    if (activeUses.decrementAndGet() == 0 && !inForeground) scheduleUnload()
                } catch (t: Throwable) {
                    Timber.w(t, "AI warm-up failed")
                }
            }
    }

    /** Brief You left the screen: the model unloads a few minutes later unless it's in use. */
    fun onAppBackground() {
        inForeground = false
        warmJob?.cancel()
        if (activeUses.get() == 0) scheduleUnload()
    }

    @Volatile private var inForeground = false
    private var warmJob: Job? = null

    private fun canAfford(): Boolean =
        runCatching {
                val power = context.getSystemService(android.os.PowerManager::class.java)
                if (power?.isPowerSaveMode == true) return false
                val battery = context.getSystemService(android.os.BatteryManager::class.java)
                val level = battery?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
                if (level in 0 until MIN_BATTERY && battery?.isCharging != true) return false
                val activity = context.getSystemService(android.app.ActivityManager::class.java)
                val memory = android.app.ActivityManager.MemoryInfo().also { activity?.getMemoryInfo(it) }
                !memory.lowMemory && memory.availMem > modelFile.length() + MEMORY_MARGIN_BYTES
            }
            .getOrDefault(false)

    private suspend fun acquireEngine(): Engine {
        engineLock.withLock {
            unloadJob?.cancel()
            engine?.let {
                activeUses.incrementAndGet()
                return it
            }
            check(hasModel()) { "No model imported. Add one in Settings → AI model." }
            val cacheDir = File(context.cacheDir, "litertlm").apply { mkdirs() }.absolutePath
            fun loadWith(backend: Backend, speculative: Boolean, limit: Int, precise: Boolean) =
                Engine(
                        EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = backend,
                            cacheDir = cacheDir,
                            maxNumTokens = limit,
                            // The GPU's usual 16-bit maths garbles copied numbers once a request
                            // passes about 2,000 tokens (LiteRT-LM issues 2249, 3913, 4001);
                            // 32-bit keeps them right, at some cost in speed and memory.
                            activationDataType = if (precise) ActivationDataType.FLOAT32 else null,
                            // Speculative decoding: the model file's small draft model guesses a
                            // few words ahead and the model checks them together, so answers are
                            // written faster (Google: ~1.2× on the CPU, ~1.8× on the GPU for
                            // summaries), same quality. Adaptive: the library uses it only while
                            // it helps. Model files from before May 2026 have no draft model.
                            speculativeDecodingConfig =
                                if (speculative) SpeculativeDecodingConfig(SpeculativeDecodingMode.ADAPTIVE) else null,
                        )
                    )
                    .also { it.initialize() }

            // With speculative decoding when the model file has a draft model; without when it
            // can't (an older file), rather than not loading at all.
            fun load(backend: Backend, limit: Int, precise: Boolean): Engine {
                val loaded =
                    try {
                        loadWith(backend, speculative = true, limit, precise)
                    } catch (t: Throwable) {
                        Timber.w(t, "speculative decoding unavailable, loading without it")
                        loadWith(backend, speculative = false, limit, precise)
                    }
                contextTokens = limit
                chip =
                    when {
                        backend !is Backend.GPU -> "processor"
                        precise -> "graphics chip (32-bit)"
                        else -> "graphics chip (16-bit)"
                    }
                return loaded
            }
            // The larger limit first; a phone that can't take it gets the smaller one.
            fun loadSized(backend: Backend, precise: Boolean = false): Engine =
                try {
                    load(backend, PromptBudget.CONTEXT_TOKENS, precise)
                } catch (t: Throwable) {
                    Timber.w(t, "could not load with the larger limit")
                    load(backend, PromptBudget.SMALL_CONTEXT_TOKENS, precise)
                }
            // The GPU with 32-bit maths; as it was before on a phone that can't load it that way.
            // A load that never came back (a crash inside the library, or the app closed while it
            // loaded) leaves its mark. Once can be you leaving the app; after two in a row, 32-bit
            // isn't tried again for a while.
            fun loadGpu(): Engine {
                val last = prefs.getLong(KEY_PRECISE_STARTED_AT, 0L)
                val recent = last > 0 && System.currentTimeMillis() - last < GPU_RETRY_AFTER_MS
                val unfinished = if (recent) prefs.getInt(KEY_PRECISE_UNFINISHED, 0) else 0
                fun mark(count: Int) =
                    prefs.edit(commit = true) {
                        putLong(KEY_PRECISE_STARTED_AT, System.currentTimeMillis())
                        putInt(KEY_PRECISE_UNFINISHED, count)
                    }
                if (unfinished < MAX_UNFINISHED) {
                    mark(unfinished + 1)
                    try {
                        return loadSized(Backend.GPU(), precise = true).also { mark(0) }
                    } catch (t: Throwable) {
                        Timber.w(t, "could not load the GPU with 32-bit maths")
                        mark(MAX_UNFINISHED) // it said no: don't ask at every load
                    }
                }
                return loadSized(Backend.GPU())
            }
            // When the GPU failed before, go straight to the CPU instead of trying the GPU again
            // first, which takes a while to fail. The GPU is tried again after a month, in case an
            // update made it work.
            val failedAt = prefs.getLong(KEY_GPU_FAILED_AT, 0L)
            val gpuFailed = failedAt > 0 && System.currentTimeMillis() - failedAt < GPU_RETRY_AFTER_MS
            val loadingFrom = android.os.SystemClock.elapsedRealtime()
            val created =
                if (gpuFailed) {
                    loadSized(Backend.CPU())
                } else {
                    try {
                        loadGpu()
                    } catch (t: Throwable) {
                        Timber.w(t, "GPU backend failed, falling back to CPU")
                        prefs.edit { putLong(KEY_GPU_FAILED_AT, System.currentTimeMillis()) }
                        loadSized(Backend.CPU())
                    }
                }
            if (com.ay.briefyou.brief.perf.PerfLog.enabled) {
                val took = android.os.SystemClock.elapsedRealtime() - loadingFrom
                log("AI model loaded in $took ms on the $chip, limit $contextTokens; ${memory()}")
            }
            engine = created
            activeUses.incrementAndGet()
            return created
        }
    }

    private fun scheduleUnload() {
        unloadJob?.cancel()
        unloadJob =
            appScope.launch {
                delay(IDLE_UNLOAD_MS)
                unload()
            }
    }

    private suspend fun unload(force: Boolean = false) {
        // Forced (a new model, or deleting it): wait for an answer being written to finish first,
        // so the engine isn't closed under it.
        if (force) generationLock.withLock { closeEngine(force = true) } else closeEngine(force = false)
    }

    private suspend fun closeEngine(force: Boolean) =
        engineLock.withLock {
            // Kept while the app is open; unloaded a few minutes after you leave it.
            if (!force && (activeUses.get() > 0 || inForeground)) return@withLock
            engine?.close()
            engine = null
        }

    private fun currentFileState(): ModelState =
        if (hasModel()) ModelState.Ready(modelFile.length()) else ModelState.Missing

    private fun htmlToText(html: String): String =
        Jsoup.parse(html).apply { select("script, style, figure, img").remove() }.text()

    companion object {
        const val MODEL_PAGE = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm"

        private const val KEY_ARTICLE_PROMPT = "article_prompt"
        private const val KEY_CARD_PROMPT = "card_prompt"
        /** After the app opens, before the model starts loading (after start-up animations). */
        private const val WARM_UP_DELAY_MS = 2_500L
        private const val GPU_RETRY_AFTER_MS = 30L * 24 * 60 * 60 * 1000
        private const val MIN_BATTERY = 20
        /** Free memory needed on top of the model's size before loading it ahead. */
        private const val MEMORY_MARGIN_BYTES = 1_500_000_000L
        private const val KEY_GIST_PROMPT = "gist_prompt"
        /** The app version in which the GPU failed to load the model. */
        private const val KEY_GPU_FAILED_AT = "gpu_failed_at"
        /** When the GPU last started loading with 32-bit maths, and how many loads in a row never finished. */
        private const val KEY_PRECISE_STARTED_AT = "gpu_32bit_started_at"
        private const val KEY_PRECISE_UNFINISHED = "gpu_32bit_unfinished"
        private const val MAX_UNFINISHED = 2
        private const val IDLE_UNLOAD_MS = 3 * 60 * 1000L
        private const val STOP_TIMEOUT_MS = 15_000L
        /** How long the model may think before its first word (a long article on a slow phone). */
        private const val FIRST_CHUNK_TIMEOUT_MS = 180_000L
        /** How long it may go quiet once it has started writing. */
        private const val NEXT_CHUNK_TIMEOUT_MS = 60_000L

        private const val ASK_PROMPT =
            "You answer a reader's questions about a news article. Use the article first. You " +
                "may also use general knowledge to explain terms, give background or answer " +
                "related questions; when part of your answer is not from the article, say so " +
                "briefly. Answer in 1 to 4 short sentences, in the same language as the question."

        private const val ASK_GIST_PROMPT =
            "You answer a reader's questions about a list of news articles (titles and short " +
                "descriptions). Use the list first, and mention which articles you mean. You may " +
                "also use general knowledge for background; when part of your answer is not from " +
                "the list, say so briefly. Answer in 1 to 4 short sentences, in the same language " +
                "as the question."

        const val DEFAULT_CARD_PROMPT =
            "Reply with exactly 3 bullet points starting with \"• \", each one short " +
                "sentence of at most 18 words with the key facts (what happened, who, the " +
                "most important detail). Write in the same language as the article. Do not " +
                "add facts that are not in the article and do not add any preamble or closing" +
                " line. Keep who did it and to whom as the article has it, and keep plans, " +
                "claims and forecasts as plans, claims and forecasts. Copy numbers exactly."

        const val DEFAULT_ARTICLE_PROMPT =
            "Reply with exactly 3 short bullet points starting with \"• \", each at most 22" +
                " words, that capture the key facts, then one line starting with \"Why it " +
                "matters:\" of at most 25 words. Keep who did it and to whom as the article " +
                "has it, and keep plans, claims and forecasts as plans, claims and forecasts." +
                " Copy numbers exactly, each with the date or year the article gives it. " +
                "Write in the same language as the article. Do not add facts that are not in " +
                "the article and do not add any preamble."

        /** The heading of the stories the app picks for the "Also" line; the instructions name it. */
        private const val ALSO_LIST = "Also list"

        private const val SUMMARY_ROLE = "You summarize articles for a news reader app."

        private const val GIST_ROLE = "You write short gists for a news reader app."

        /** Fewer articles than this get the shorter gist. */
        private const val SHORT_LIST = 15

        const val DEFAULT_GIST_PROMPT =
            "Write the gist of these articles in at most 110 words: 4 paragraphs with an " +
                "empty line between them.\n" +
                "Paragraphs 1 to 3, biggest news first: a theme of one or two words, a colon, " +
                "then 2 sentences. Each sentence reports a different article from the list: " +
                "who did what, and where.\n" +
                "Paragraph 4: the word \"Also\", a colon, then each of the 4 stories under " +
                "\"Also list\" in at most 9 words each, separated by semicolons.\n" +
                "The first sentence after the colon is already news, never a remark about the " +
                "theme. Keep who did it and to whom as the article has it, and keep plans and " +
                "forecasts as plans and forecasts. Only use facts from the list, copy numbers " +
                "exactly, and write in the language the articles use. No preamble, no bold."

        private const val SHORT_GIST_PROMPT =
            "Write the gist of these articles in at most 60 words: 2 paragraphs with an " +
                "empty line between them.\n" +
                "Each paragraph, biggest news first: a theme of one or two words, a colon, then" +
                " 2 sentences. Each sentence reports a different article from the list: who did" +
                " what, and where.\n" +
                "The first sentence after the colon is already news, never a remark about the " +
                "theme. Keep who did it and to whom as the article has it, and keep plans and " +
                "forecasts as plans and forecasts. Only use facts from the list, copy numbers " +
                "exactly, and write in the language the articles use. No preamble, no bold."
    }
}
