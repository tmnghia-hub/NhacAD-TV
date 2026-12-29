package com.example.tvmusic.ui.lyrics

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import com.example.tvmusic.data.local.LyricsStore
import com.example.tvmusic.ui.theme.TvColors
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/**
 * Trang nhập cấu hình chạy tạm trong mạng Wi-Fi nhà: điện thoại mở địa chỉ hiện trên TV rồi dán vào.
 * Chỉ chạy khi đang mở khung này, cần mã PIN, và tự khoá sau 5 lần sai.
 */
private class SetupServer(private val store: LyricsStore, private val onSaved: () -> Unit) {
    val pin = (100_000..999_999).random().toString()
    private var server: ServerSocket? = null
    private var wrongPins = 0

    fun start(): String? = runCatching {
        val ip = NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .first { it is Inet4Address && it.isSiteLocalAddress }.hostAddress
        val socket = runCatching { ServerSocket(8765) }.getOrElse { ServerSocket(0) }
        server = socket
        thread(isDaemon = true) {
            while (!socket.isClosed) runCatching { socket.accept().use(::handle) }
        }
        "http://$ip:${socket.localPort}"
    }.getOrNull()

    fun stop() { runCatching { server?.close() } }

    private fun handle(client: Socket) {
        client.soTimeout = 5_000
        val reader = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val post = reader.readLine()?.startsWith("POST") == true
        var length = 0
        while (true) {
            val line = reader.readLine()
            if (line.isNullOrEmpty()) break
            if (line.startsWith("Content-Length:", ignoreCase = true)) length = line.substringAfter(':').trim().toIntOrNull() ?: 0
        }
        var note = ""
        var saved = false
        if (post && length in 1..4000) {
            val chars = CharArray(length)
            var read = 0
            while (read < length) {
                val n = reader.read(chars, read, length - read)
                if (n < 0) break
                read += n
            }
            val form = String(chars, 0, read).split('&').associate {
                it.substringBefore('=') to URLDecoder.decode(it.substringAfter('=', ""), "UTF-8").trim()
            }
            val url = form["url"].orEmpty()
            val secret = form["secret"].orEmpty()
            note = when {
                form["pin"] != pin -> { if (++wrongPins >= 5) stop(); "Sai mã PIN." }
                !url.startsWith("https://script.google.com/") || secret.length < 24 -> "Địa chỉ hoặc mã bí mật chưa đúng."
                else -> { store.setConfig(url, secret); saved = true; "Đã gửi sang TV." }
            }
        }
        val page = """<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1">
<style>body{font:18px sans-serif;padding:16px}input,button{width:100%;box-sizing:border-box;padding:14px;margin:6px 0;font:inherit}</style>
<h3>Cài đặt lưu lời cho TV</h3><p>$note</p><form method=post>
<input name=pin inputmode=numeric placeholder="Mã PIN trên TV"><input name=url placeholder="Địa chỉ /exec"><input name=secret placeholder="Mã bí mật"><button>Gửi sang TV</button></form>"""
        val body = page.toByteArray()
        client.getOutputStream().apply {
            write("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
            write(body)
            flush()
        }
        if (saved) onSaved()
    }
}

@Composable
fun PhoneSetup(store: LyricsStore) {
    var done by remember { mutableStateOf(false) }
    val server = remember { SetupServer(store) { done = true } }
    val address = remember { server.start() }
    DisposableEffect(Unit) { onDispose { server.stop() } }
    when {
        done -> Text("✓ Đã nhận cài đặt. Bấm Đóng.", color = TvColors.Primary, fontSize = 20.sp)
        address == null -> Text("Không tìm thấy địa chỉ mạng. Hãy kiểm tra Wi-Fi.", color = TvColors.FocusWhite)
        else -> Text("Trên điện thoại cùng Wi-Fi, mở trình duyệt vào:\n$address\nMã PIN: ${server.pin}", color = TvColors.FocusWhite, fontSize = 20.sp)
    }
}
