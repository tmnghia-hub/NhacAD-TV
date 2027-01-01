package com.example.tvmusic.ui.lyrics

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.Icons
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import java.util.Locale
import com.example.tvmusic.ui.screens.search.normalizeVietnamese
import com.example.tvmusic.player.PlaybackConnection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.data.local.LyricsStore
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvColors
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

data class LyricsHit(val title: String, val artist: String, val seconds: Int, val text: String, val synced: Boolean)

private val timeTag = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")

private fun tagMs(m: MatchResult): Long =
    (m.groupValues[1].toLong() * 60 + m.groupValues[2].toLong()) * 1000 + m.groupValues[3].padEnd(3, '0').toLong()

/** Lời có mốc cuối vượt quá độ dài bài thì chắc chắn không phải của bản nhạc này. */
private fun overruns(text: String, durationMs: Long): Boolean =
    durationMs > 0 && (timeTag.findAll(text).maxOfOrNull(::tagMs) ?: 0L) > durationMs + 8_000

/** Dời toàn bộ mốc thời gian để lời chạy sớm hơn (âm) hoặc trễ hơn (dương). */
private fun shift(text: String, deltaMs: Long): String = timeTag.replace(text) {
    val t = (tagMs(it) + deltaMs).coerceAtLeast(0)
    String.format(Locale.US, "[%02d:%02d.%02d]", t / 60_000, t / 1000 % 60, t % 1000 / 10)
}

private fun plain(value: String) = normalizeVietnamese(value).filter { it.isLetterOrDigit() }

/** Dấu tạm ngăn câu gốc và câu dịch trong một dòng LRC; bộ đọc LRC đổi lại thành xuống dòng. */
const val BILINGUAL_BREAK = "\u001F"

private val vietnameseOnly = Regex("[ăâđêôơưạảấầẩẫậắằẳẵặẹẻẽếềểễệỉịọỏốồổỗộớờởỡợụủứừửữựỳỵỷỹ]", RegexOption.IGNORE_CASE)
private fun looksVietnamese(text: String) = vietnameseOnly.findAll(text).take(5).count() >= 5

/** Tách một dòng thành (phần mốc thời gian, câu chữ). Dòng thông tin kiểu [ar:...] trả về câu rỗng. */
private fun splitLine(line: String): Pair<String, String> {
    var end = 0
    while (true) {
        val m = timeTag.find(line, end)
        if (m == null || line.substring(end, m.range.first).isNotBlank()) break
        end = m.range.last + 1
    }
    val words = line.substring(end).trim()
    return line.substring(0, end) to if (end == 0 && words.startsWith("[")) "" else words
}

/** Ghép lời gốc với bản dịch theo chế độ đang chọn. */
private fun merge(original: String, translated: String, mode: Int): String {
    if (mode == 0) return original
    if (mode == 1) return translated
    val source = original.lines().map(::splitLine).filter { it.second.isNotEmpty() }
    val target = translated.lines().map(::splitLine).filter { it.second.isNotEmpty() }
    if (source.size != target.size) return translated
    val timed = source.any { it.first.isNotEmpty() }
    val separator = if (timed) BILINGUAL_BREAK else "\n"
    return source.indices.joinToString(if (timed) "\n" else "\n\n") { i ->
        source[i].first + source[i].second + separator + target[i].second
    }
}

/** Lời để hiển thị: gốc, tiếng Việt hoặc song ngữ. */
@Composable
fun displayedLyrics(track: Track?, original: String?, viewModel: LyricsViewModel = hiltViewModel()): String? {
    val translations by viewModel.store.vi.collectAsStateWithLifecycle()
    val mode by viewModel.store.mode.collectAsStateWithLifecycle()
    val translated = translations[track?.id]
    return remember(original, translated, mode) {
        if (original == null || translated == null) original else merge(original, translated, mode)
    }
}

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val client: OkHttpClient,
    val store: LyricsStore,
    private val connection: PlaybackConnection
) : ViewModel() {
    var hits by mutableStateOf<List<LyricsHit>>(emptyList()); private set
    var index by mutableIntStateOf(0); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    var keyword by mutableStateOf("")
    val progress = connection.progress
    private var trackId: String? = null
    private var job: Job? = null
    private val checked = mutableSetOf<String>()

    /** [auto]: gặp kết quả khớp tên và thời lượng thì lưu luôn. [replacing]: đang thay lời cũ. */
    fun search(track: Track, force: Boolean = false, auto: Boolean = true, replacing: Boolean = false) {
        if (!force && track.id == trackId) return
        if (track.id != trackId) keyword = cleanTitle(track.title)
        trackId = track.id
        job?.cancel()
        hits = emptyList(); index = 0; message = null; busy = true
        job = viewModelScope.launch {
            // Bài Drive chỉ biết thời lượng sau khi trình phát nạp xong
            var tries = 0
            while (connection.progress.value.durationMs <= 0 && tries++ < 20) delay(250)
            val duration = connection.progress.value.durationMs
            val words = keyword.trim().ifBlank { cleanTitle(track.title) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    // Tên dạng "Ca sĩ - Tên bài": tìm cả cụm không ra thì thử riêng từng phần
                    (listOf(words) + words.split(" - ").reversed()).distinct().filter { it.isNotBlank() }
                        .asSequence().map { query(it, duration) }.firstOrNull { it.isNotEmpty() }.orEmpty()
                }
            }
            ensureActive()
            busy = false
            hits = result.getOrDefault(emptyList())
            message = if (result.isFailure) "Lỗi tìm lời: ${result.exceptionOrNull()?.message}"
            else if (hits.isEmpty()) "Chưa tìm thấy. Hãy sửa lại tên bài rồi bấm Tìm." else null

            val parts = words.split(" - ").map(::plain) + plain(words)
            val exact = hits.indexOfFirst {
                duration > 0 && abs(it.seconds - duration / 1000) <= 3 && plain(it.title) in parts && !overruns(it.text, duration)
            }
            if (auto && exact >= 0) { index = exact; save(track, replacing) }
        }
    }

    /** Lời đang dùng dài hơn bài: tự tìm bản khớp để thay, mỗi bài một lần. */
    fun fixIfWrong(track: Track, text: String, durationMs: Long) {
        if (overruns(text, durationMs) && checked.add(track.id)) search(track, force = true, replacing = true)
    }

    private fun cleanTitle(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFC)
        .replace(Regex("\\.(mp3|flac|wav|m4a|aac|ogg|opus|wma|ape)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("^(0\\d\\s+|\\d{1,3}\\s*[._-]\\s*)"), "")
        .replace(Regex("[\\[(][^\\])]*[\\])]"), " ").replace('_', ' ').trim()

    private fun query(words: String, durationMs: Long): List<LyricsHit> {
        val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder().addQueryParameter("q", words).build()
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            check(response.isSuccessful) { "máy chủ trả mã ${response.code}" }
            val array = JSONArray(response.body!!.string())
            val list = (0 until array.length()).mapNotNull { i ->
                val o = array.getJSONObject(i)
                val synced = if (o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")
                val text = synced.ifBlank { if (o.isNull("plainLyrics")) "" else o.optString("plainLyrics") }
                if (text.isBlank()) null
                else LyricsHit(o.optString("trackName"), o.optString("artistName"), o.optInt("duration"), text, synced.isNotBlank())
            }
            val wanted = (durationMs / 1000).toInt()
            return list.sortedWith(compareBy<LyricsHit> { !it.synced }.thenBy { if (wanted > 0) abs(it.seconds - wanted) else 0 }).take(5)
        }
    }

    fun next() { if (hits.isNotEmpty()) index = (index + 1) % hits.size }

    /** Lưu trên máy (hiện ngay), rồi đẩy lên Drive nếu đã cài đặt script. */
    fun save(track: Track, replacing: Boolean = false) {
        val hit = hits.getOrNull(index) ?: return
        keep(track.id, hit.text, replacing)
        message = "Đã lưu lời: ${hit.title} · ${hit.artist}"
    }

    fun adjust(track: Track, text: String, deltaMs: Long) = keep(track.id, shift(text, deltaMs), replacing = true)

    private fun keep(id: String, text: String, replacing: Boolean) {
        store.put(id, text, replacing)
        if (store.scriptUrl.isNotBlank()) viewModelScope.launch {
            upload(id, text)?.let { message = "Đã lưu trên máy, chưa lên được Drive ($it)." }
        }
    }

    private val autoTried = mutableSetOf<String>()

    /** Tự dịch mỗi bài tiếng nước ngoài một lần, khi đã cài script. */
    fun autoTranslate(track: Track, lyrics: String) {
        if (busy || !store.autoTranslate || store.scriptUrl.isBlank()) return
        if (looksVietnamese(lyrics) || track.id in store.vi.value || !autoTried.add(track.id)) return
        translate(track, lyrics, force = false)
    }

    /** Chỉ gửi câu chữ đi dịch; mốc thời gian được giữ lại trong máy rồi ghép vào, nên luôn khớp nhạc. */
    fun translate(track: Track, original: String, force: Boolean) {
        if (busy) return
        if (store.scriptUrl.isBlank()) { message = "Hãy cài địa chỉ script và mã bí mật trước (Lời sai bài > Cài đặt lưu)."; return }
        busy = true; message = "Đang dịch, có thể mất đến một phút…"
        viewModelScope.launch {
            val lines = original.lines().map(::splitLine).filter { it.second.isNotEmpty() }
            val fileId = track.id.replace(Regex("^gdrive_(file_)?"), "")
            val slow = client.newBuilder().readTimeout(120, TimeUnit.SECONDS).callTimeout(150, TimeUnit.SECONDS).build()
            suspend fun call(body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
                val request = Request.Builder().url(store.scriptUrl)
                    .post(body.put("secret", store.secret).toString().toRequestBody("application/json".toMediaType())).build()
                slow.newCall(request).execute().use { JSONObject(it.body!!.string()) }
            }
            message = runCatching {
                val reply = call(
                    JSONObject().put("action", "translate").put("fileId", fileId).put("force", force)
                        .put("title", track.title).put("artist", track.artist).put("lines", JSONArray(lines.map { it.second }))
                )
                when (reply.optString("status")) {
                    "cached" -> { store.putTranslation(track.id, reply.getString("text")); "Đã lấy bản dịch có sẵn trên Drive." }
                    "already_vi" -> "Lời này đã là tiếng Việt."
                    "translated" -> {
                        val out = reply.getJSONArray("lines")
                        check(out.length() == lines.size) { "bản dịch thiếu dòng" }
                        val text = lines.indices.joinToString("\n") { lines[it].first + out.getString(it) }
                        store.putTranslation(track.id, text)
                        val saved = call(JSONObject().put("fileId", fileId).put("lyrics", text).put("suffix", "vi").put("overwrite", true))
                        if (saved.optBoolean("ok")) "Đã dịch và lưu lên Drive." else "Đã dịch, chưa lưu được lên Drive."
                    }
                    else -> "Chưa dịch được (${reply.optString("status")})."
                }
            }.getOrElse { "Chưa dịch được: ${it.message}" }
            busy = false
        }
    }

    /** Trả về null nếu thành công, ngược lại là mã lỗi. */
    private suspend fun upload(id: String, text: String): String? = runCatching {
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("secret", store.secret).put("fileId", id.replace(Regex("^gdrive_(file_)?"), ""))
                .put("lyrics", text).put("overwrite", store.needsOverwrite(id)).toString().toRequestBody("application/json".toMediaType())
            client.newCall(Request.Builder().url(store.scriptUrl).post(body).build()).execute().use { JSONObject(it.body!!.string()) }
        }
    }.fold({ if (it.optBoolean("ok")) null else it.optString("status") }, { "network" }).also { if (it == null) store.markUploaded(id) }

    fun pushPending() {
        if (busy) return
        busy = true
        viewModelScope.launch {
            var done = 0
            var error: String? = null
            for (id in store.pending()) {
                val text = store.saved.value[id] ?: continue
                error = upload(id, text)
                if (error == null) done++ else if (error == "network" || error == "unauthorized") break
            }
            busy = false
            message = "Đã đẩy $done bài lên Drive." + (error?.let { " Lỗi: $it" } ?: "")
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = onClick, modifier = Modifier.onFocusChanged { focused = it.isFocused },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) TvColors.FocusWhite else TvColors.Primary)
    ) { Text(label, color = TvColors.FocusWhite) }
}

@Composable
fun LyricsFinder(track: Track?, replacing: Boolean = false, viewModel: LyricsViewModel = hiltViewModel()) {
    if (track == null) return
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf(viewModel.store.scriptUrl) }
    var secret by remember { mutableStateOf(viewModel.store.secret) }
    LaunchedEffect(track.id) { viewModel.search(track, force = replacing, auto = !replacing, replacing = replacing) }
    val hit = viewModel.hits.getOrNull(viewModel.index)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editing) {
            Text("Cài đặt lưu lời lên Drive", color = TvColors.FocusWhite)
            var pairing by remember { mutableStateOf(false) }
            Action("Nhập bằng điện thoại (nên dùng cho TV)") { pairing = true }
            if (pairing) PhoneSetup(viewModel.store)
            OutlinedTextField(url, { url = it }, label = { Text("Địa chỉ /exec") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(secret, { secret = it }, label = { Text("Mã bí mật") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Action("Lưu cài đặt") {
                if (url.trim().startsWith("https://script.google.com/")) { viewModel.store.setConfig(url, secret); editing = false }
                else Toast.makeText(context, "Địa chỉ phải bắt đầu bằng https://script.google.com/", Toast.LENGTH_LONG).show()
            }
            Action("Đóng") { url = viewModel.store.scriptUrl; secret = viewModel.store.secret; editing = false }
            return@Column
        }
        OutlinedTextField(viewModel.keyword, { viewModel.keyword = it }, label = { Text("Tên bài cần tìm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Action("Tìm") { viewModel.search(track, force = true, auto = false) }
        if (viewModel.busy) Text("Đang xử lý…", color = TvColors.TextSecondary)
        viewModel.message?.let { Text(it, color = TvColors.TextSecondary) }
        if (hit != null && !viewModel.busy) {
            Text("Tìm thấy: ${hit.title} · ${hit.artist}", color = TvColors.Primary)
            Text(hit.text.lineSequence().take(4).joinToString("\n"), color = TvColors.FocusWhite)
            Action("Lưu lời này") { viewModel.save(track, replacing) }
            Action("Bản khác (${viewModel.index + 1}/${viewModel.hits.size})") { viewModel.next() }
        }
        val pending = viewModel.store.pending().size
        if (pending > 0 && viewModel.store.scriptUrl.isNotBlank()) Action("Đẩy $pending lời lên Drive") { viewModel.pushPending() }
        Action("Cài đặt lưu") { editing = true }
    }
}

/** Nút "Sửa lời" khi bài đã có lời: chỉnh sớm/trễ, tìm lời khác, đẩy lên Drive. Tự thay lời rõ ràng sai. */
@Composable
fun LyricsTools(track: Track?, lyrics: String?, viewModel: LyricsViewModel = hiltViewModel()) {
    if (track == null || lyrics.isNullOrBlank()) return
    val playback by viewModel.progress.collectAsStateWithLifecycle()
    val duration = playback.durationMs
    var open by remember(track.id) { mutableStateOf(false) }
    var searching by remember(track.id) { mutableStateOf(false) }
    LaunchedEffect(track.id, duration) { viewModel.fixIfWrong(track, lyrics, duration) }

    Action(if (overruns(lyrics, duration)) "Lời không khớp · Sửa" else "Sửa lời") { open = true; searching = false }
    if (open) Dialog(onDismissRequest = { open = false }) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.85f).background(TvColors.SurfaceElevated, RoundedCornerShape(24.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (searching) {
                Box(Modifier.weight(1f)) { LyricsFinder(track, replacing = true, viewModel = viewModel) }
            } else {
                if (timeTag.containsMatchIn(lyrics)) {
                    Text("Lời chạy lệch nhạc? Bấm nhiều lần đến khi khớp.", color = TvColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Action("Lời sớm hơn 0,5s") { viewModel.adjust(track, lyrics, -500) }
                        Action("Lời trễ hơn 0,5s") { viewModel.adjust(track, lyrics, 500) }
                    }
                }
                if (!looksVietnamese(lyrics)) {
                    val translations by viewModel.store.vi.collectAsStateWithLifecycle()
                    val mode by viewModel.store.mode.collectAsStateWithLifecycle()
                    val done = track.id in translations
                    Action(if (done) "Dịch lại" else "Dịch sang tiếng Việt") { viewModel.translate(track, lyrics, force = done) }
                    if (done) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Gốc", "Việt", "Song ngữ").forEachIndexed { i, name ->
                            Action(if (mode == i) "✓ $name" else name) { viewModel.store.setMode(i) }
                        }
                    }
                }
                Action("Lời sai bài, tìm lại") { searching = true }
                val pending = viewModel.store.pending().size
                if (pending > 0 && viewModel.store.scriptUrl.isNotBlank()) Action("Đẩy $pending lời lên Drive") { viewModel.pushPending() }
                if (viewModel.busy) Text("Đang xử lý…", color = TvColors.TextSecondary)
                viewModel.message?.let { Text(it, color = TvColors.Primary) }
            }
            Action("Đóng") { open = false }
        }
    }
}

/** Nút dịch ở hàng phím chức năng; đồng thời kích hoạt tự dịch khi màn Đang phát mở. */
@Composable
fun TranslateButton(track: Track?, lyrics: String?, viewModel: LyricsViewModel = hiltViewModel()) {
    if (track == null || lyrics.isNullOrBlank() || looksVietnamese(lyrics)) return
    val translations by viewModel.store.vi.collectAsStateWithLifecycle()
    val mode by viewModel.store.mode.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(viewModel.store.autoTranslate) }
    var focused by remember { mutableStateOf(false) }
    val done = track.id in translations
    LaunchedEffect(track.id, lyrics, viewModel.busy, auto) { viewModel.autoTranslate(track, lyrics) }

    IconButton(
        onClick = { open = true },
        modifier = Modifier.onFocusChanged { focused = it.isFocused }
            .background(if (focused) TvColors.FocusWhite else Color.Transparent, RoundedCornerShape(50))
    ) {
        Icon(
            Icons.Rounded.Translate, "Dịch lời",
            tint = if (focused) TvColors.FocusContentDark else if (done && mode != 0) TvColors.Primary else TvColors.TextSecondary
        )
    }
    if (open) Dialog(onDismissRequest = { open = false }) {
        Column(
            Modifier.fillMaxWidth().background(TvColors.SurfaceElevated, RoundedCornerShape(24.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Dịch lời bài hát", color = TvColors.Primary)
            if (done) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Gốc", "Việt", "Song ngữ").forEachIndexed { i, name ->
                    Action(if (mode == i) "✓ $name" else name) { viewModel.store.setMode(i) }
                }
            }
            Action(if (done) "Dịch lại" else "Dịch ngay") { viewModel.translate(track, lyrics, force = done) }
            Action(if (auto) "✓ Tự động dịch" else "Tự động dịch: tắt") { auto = !auto; viewModel.store.autoTranslate = auto }
            viewModel.message?.let { Text(it, color = TvColors.TextSecondary) }
            Action("Đóng") { open = false }
        }
    }
}
