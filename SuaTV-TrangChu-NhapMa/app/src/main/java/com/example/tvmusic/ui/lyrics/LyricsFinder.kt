package com.example.tvmusic.ui.lyrics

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

@HiltViewModel
class LyricsViewModel @Inject constructor(private val client: OkHttpClient, val store: LyricsStore) : ViewModel() {
    var hits by mutableStateOf<List<LyricsHit>>(emptyList()); private set
    var index by mutableIntStateOf(0); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    private var trackId: String? = null
    private var job: Job? = null
    var keyword by mutableStateOf("")

    fun search(track: Track, force: Boolean = false) {
        if (!force && track.id == trackId) return
        if (track.id != trackId) keyword = cleanTitle(track.title)
        trackId = track.id
        job?.cancel()
        hits = emptyList(); index = 0; message = null; busy = true
        job = viewModelScope.launch {
            val words = keyword.trim().ifBlank { cleanTitle(track.title) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    // Tên dạng "Ca sĩ - Tên bài": nếu tìm cả cụm không ra thì thử riêng từng phần
                    (listOf(words) + words.split(" - ").reversed()).distinct().filter { it.isNotBlank() }
                        .asSequence().map { query(track, it) }.firstOrNull { it.isNotEmpty() }.orEmpty()
                }
            }
            ensureActive()
            busy = false
            hits = result.getOrDefault(emptyList())
            message = if (result.isFailure) "Lỗi tìm lời: ${result.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName }}" else if (hits.isEmpty()) "Chưa tìm thấy. Hãy sửa lại tên bài rồi bấm Tìm." else null
        }
    }

    /** Tên file thường có số thứ tự, đuôi và chú thích trong ngoặc: bỏ đi trước khi tìm. */
    private fun cleanTitle(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFC)
        .replace(Regex("\\.(mp3|flac|wav|m4a|aac|ogg|opus|wma|ape)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("^(0\\d\\s+|\\d{1,3}\\s*[._-]\\s*)"), "")
        .replace(Regex("[\\[(][^\\])]*[\\])]"), " ").replace('_', ' ').trim()

    private fun query(track: Track, words: String): List<LyricsHit> {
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
            val wanted = (track.durationMs / 1000).toInt()
            return list.sortedWith(compareBy<LyricsHit> { !it.synced }.thenBy { if (wanted > 0) abs(it.seconds - wanted) else 0 }).take(5)
        }
    }

    fun next() { if (hits.isNotEmpty()) index = (index + 1) % hits.size }
    fun skip() { hits = emptyList(); message = "Đã bỏ qua." }
    fun saveLocal(track: Track) { hits.getOrNull(index)?.let { store.put(track.id, it.text) } }

    fun upload(track: Track, onDone: (String) -> Unit) {
        val hit = hits.getOrNull(index) ?: return
        busy = true
        viewModelScope.launch {
            val status = runCatching {
                withContext(Dispatchers.IO) {
                    val body = JSONObject().put("secret", store.secret).put("fileId", track.id.replace(Regex("^gdrive_(file_)?"), ""))
                        .put("lyrics", hit.text).toString().toRequestBody("application/json".toMediaType())
                    client.newCall(Request.Builder().url(store.scriptUrl).post(body).build()).execute().use {
                        JSONObject(it.body!!.string())
                    }
                }
            }.fold({ if (it.optBoolean("ok")) null else it.optString("status") }, { "network" })
            busy = false
            if (status == null) {
                store.put(track.id, hit.text); onDone("Đã lưu lời vào thư mục bài hát")
            } else {
                message = "Chưa lưu được lên Drive ($status)."; onDone(message!!)
            }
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
fun LyricsFinder(track: Track?, viewModel: LyricsViewModel = hiltViewModel()) {
    if (track == null) return
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf(viewModel.store.scriptUrl) }
    var secret by remember { mutableStateOf(viewModel.store.secret) }
    LaunchedEffect(track.id) { viewModel.search(track) }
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
        Action("Tìm") { viewModel.search(track, force = true) }
        if (viewModel.busy) Text("Đang xử lý…", color = TvColors.TextSecondary)
        viewModel.message?.let { Text(it, color = TvColors.TextSecondary) }
        if (hit != null && !viewModel.busy) {
            Text("Tìm thấy: ${hit.title} · ${hit.artist}", color = TvColors.Primary)
            Text(hit.text.lineSequence().take(4).joinToString("\n"), color = TvColors.FocusWhite)
            Action("Tải và lưu") {
                if (viewModel.store.scriptUrl.isBlank()) editing = true
                else viewModel.upload(track) { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
            }
            Action("Chỉ lưu trên máy") { viewModel.saveLocal(track) }
            Action("Bản khác (${viewModel.index + 1}/${viewModel.hits.size})") { viewModel.next() }
            Action("Bỏ qua") { viewModel.skip() }
        }
        Action("Cài đặt lưu") { editing = true }
    }
}
