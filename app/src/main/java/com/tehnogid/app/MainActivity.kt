package com.tehnogid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TechnoGidApp() }
    }
}

private val tabs = listOf("Поиск", "ИИ", "Фишки", "Сравнить")
private val hints = listOf("Модель устройства", "Вопрос о технике", "Модель или функция", "Две модели")
private val samples = listOf(
    listOf("HONOR 200", "Nintendo Switch 2", "MacBook Air M3"),
    listOf("Как выбрать монитор для работы?", "Почему быстро садится батарея?"),
    listOf("Как снимать ночью на HONOR 200?", "Жесты на Android"),
    listOf("HONOR 200 и HONOR 400", "PS5 и Xbox Series X")
)
private val prompts = listOf(
    "Опиши характеристики, преимущества и недостатки модели. ",
    "",
    "Объясни полезные функции пошагово, укажи зависимость от версии системы. ",
    "Сравни эти устройства по ключевым различиям и подскажи, кому что подойдёт. "
)

private fun Modifier.glass(dark: Boolean, active: Boolean = false): Modifier {
    val shape = RoundedCornerShape(32.dp)
    val shine = Color.White
    val tint = if (dark) Color(0xFFABCBE2) else Color.White
    val opacity = if (active) {
        if (dark) .24f else .62f
    } else if (dark) .075f else .22f
    return clip(shape)
        .background(tint.copy(alpha = opacity))
        .background(Brush.verticalGradient(listOf(
            shine.copy(alpha = .14f), Color.Transparent, shine.copy(alpha = .045f)
        )))
        .border(1.dp, Brush.linearGradient(listOf(
            shine.copy(alpha = .94f), shine.copy(alpha = .12f),
            Color(0x22203345), shine.copy(alpha = .78f)
        )), shape)
}

@Composable
private fun Wallpaper(dark: Boolean) {
    val base = if (dark) Color(0xFF0D191E) else Color(0xFFE2ECEE)
    val line = if (dark) Color(0xFF82DCCF) else Color(0xFF1F696C)
    Canvas(Modifier.fillMaxSize().background(base)) {
        val w = size.width
        val h = size.height
        // Crisp contour lines stay visible through the translucent controls.
        repeat(30) { i ->
            val t = i / 29f
            val path = Path().apply {
                moveTo(-w * .1f, h * (.63f + t * .46f))
                cubicTo(w * .44f, h * (.82f + t * .34f),
                    w * .68f, h * (.08f + t * .72f),
                    w * 1.12f, h * (.34f + t * .56f))
            }
            drawPath(path, line.copy(alpha = if (i % 7 == 0) .24f else .115f),
                style = Stroke(width = .8.dp.toPx()))
        }
    }
}

@Composable
private fun Dock(dark: Boolean, selected: Int, choose: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().glass(dark).padding(5.dp)) {
        val cell = maxWidth / 4
        val x by animateDpAsState(cell * selected,
            animationSpec = spring(dampingRatio = .82f, stiffness = 420f), label = "tab")
        Box(Modifier.matchParentSize()) {
            Box(Modifier.offset(x = x).width(cell).fillMaxHeight().glass(dark, true))
        }
        Row(Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, name ->
                Box(Modifier.weight(1f).heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .selectable(selected == index, role = Role.Tab) { choose(index) },
                    contentAlignment = Alignment.Center) {
                    Text(name, fontSize = 13.sp,
                        fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun TechnoGidApp() {
    val dark = isSystemInDarkTheme()
    val ink = if (dark) Color(0xFFF1FAFA) else Color(0xFF112A30)
    val accent = if (dark) Color(0xFF99F0DA) else Color(0xFF005F55)
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val queries = remember { mutableStateListOf("", "", "", "") }
    val replies = remember { mutableStateListOf("", "", "", "") }
    val pending = remember { mutableStateListOf(false, false, false, false) }
    var tab by remember { mutableIntStateOf(0) }
    var token by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(false) }
    var resumeTab by remember { mutableIntStateOf(-1) }

    fun send(index: Int) {
        val query = queries[index].trim()
        if (query.isEmpty() || pending[index]) return
        focus.clearFocus()
        if (token.isBlank()) {
            resumeTab = index
            settings = true
            return
        }
        val secret = token
        replies[index] = ""
        pending[index] = true
        scope.launch {
            try {
                replies[index] = withContext(Dispatchers.IO) {
                    askServer(prompts[index] + query, secret)
                }
            } finally {
                pending[index] = false
            }
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = accent)
        else lightColorScheme(primary = accent)) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            Box(Modifier.fillMaxSize()) {
                Wallpaper(dark)
                Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("ТехноГид", fontSize = 27.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { resumeTab = -1; settings = true }) {
                            Text("Настройки")
                        }
                    }
                    key(tab) {
                        Column(Modifier.weight(1f).fillMaxWidth()
                            .verticalScroll(rememberScrollState()).padding(vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(Modifier.fillMaxWidth().glass(dark).padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                BasicTextField(
                                    value = queries[tab],
                                    onValueChange = {
                                        if (it.length <= 1800) {
                                            queries[tab] = it
                                            replies[tab] = ""
                                        }
                                    },
                                    enabled = !pending[tab],
                                    maxLines = 5,
                                    cursorBrush = SolidColor(accent),
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink),
                                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp)
                                        .semantics { contentDescription = hints[tab] },
                                    decorationBox = { input ->
                                        Box {
                                            if (queries[tab].isEmpty())
                                                Text(hints[tab], color = ink.copy(alpha = .7f))
                                            input()
                                        }
                                    }
                                )
                                val ready = queries[tab].isNotBlank() && !pending[tab]
                                Box(Modifier.size(48.dp).glass(dark, ready)
                                    .semantics { contentDescription = "Отправить" }
                                    .clickable(enabled = ready, role = Role.Button) { send(tab) },
                                    contentAlignment = Alignment.Center) {
                                    if (pending[tab]) CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    else Text("↑", fontSize = 25.sp,
                                        color = if (ready) accent else ink.copy(alpha = .45f))
                                }
                            }
                            if (replies[tab].isNotEmpty()) {
                                SelectionContainer {
                                    Text(replies[tab], Modifier.fillMaxWidth()
                                        .glass(dark, true).padding(20.dp), lineHeight = 24.sp)
                                }
                                Text("ИИ может ошибаться. Проверь важные характеристики.",
                                    fontSize = 13.sp, color = ink.copy(alpha = .75f))
                            } else if (!pending[tab] && queries[tab].isBlank()) {
                                Column {
                                    samples[tab].forEach { sample ->
                                        Row(Modifier.fillMaxWidth().clickable { queries[tab] = sample }
                                            .padding(horizontal = 12.dp, vertical = 15.dp)) {
                                            Text(sample, Modifier.weight(1f))
                                            Text("↖", color = accent)
                                        }
                                        HorizontalDivider(color = ink.copy(alpha = .1f))
                                    }
                                }
                            }
                        }
                    }
                    Dock(dark, tab) { focus.clearFocus(); tab = it }
                }
            }
        }
        if (settings) {
            var draft by remember { mutableStateOf(token) }
            AlertDialog(
                onDismissRequest = { settings = false },
                title = { Text("Доступ к серверу") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Введи APP_ACCESS_TOKEN из Cloudflare. Пароль хранится в памяти до пересоздания экрана.")
                        OutlinedTextField(value = draft, onValueChange = { draft = it },
                            singleLine = true, label = { Text("Пароль доступа") },
                            visualTransformation = PasswordVisualTransformation())
                    }
                },
                dismissButton = {
                    TextButton(onClick = { settings = false }) { Text("Отмена") }
                },
                confirmButton = {
                    TextButton(enabled = draft.isNotBlank(), onClick = {
                        token = draft.trim()
                        settings = false
                        if (resumeTab >= 0) send(resumeTab)
                        resumeTab = -1
                    }) { Text(if (resumeTab >= 0) "Отправить" else "Готово") }
                }
            )
        }
    }
}

private fun askServer(question: String, token: String): String {
    var connection: HttpURLConnection? = null
    return try {
        val conn = URL("https://tehnogid-api.ilyatitov815.workers.dev/")
            .openConnection() as HttpURLConnection
        connection = conn
        conn.requestMethod = "POST"
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 30000
        conn.readTimeout = 90000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.setRequestProperty("Authorization", "Bearer $token")
        val payload = JSONObject().put("question", question).toString()
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        when (val status = conn.responseCode) {
            401, 403 -> "Проверь пароль в настройках."
            429 -> "Достигнут лимит запросов. Попробуй позже."
            in 200..299 -> {
                val json = JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                listOf("answer", "text", "result", "response")
                    .map { json.optString(it) }
                    .firstOrNull { it.isNotBlank() && it != "null" }
                    ?: "Сервер не вернул текст ответа."
            }
            else -> "Ошибка сервера ($status). Повтори запрос позже."
        }
    } catch (e: Exception) {
        "Не удалось получить ответ. Проверь подключение и повтори запрос."
    } finally {
        connection?.disconnect()
    }
}