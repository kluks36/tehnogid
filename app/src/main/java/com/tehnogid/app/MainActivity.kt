package com.tehnogid.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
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

        setContent {
            TechnoGidApp()
        }
    }
}

private val tabs = listOf(
    "Поиск",
    "ИИ",
    "Фишки",
    "Сравнить"
)

private val hints = listOf(
    "Название устройства",
    "Задай вопрос",
    "Модель устройства",
    "Две модели техники"
)

private val prompts = listOf(
    "Расскажи основные характеристики, плюсы и минусы устройства: ",
    "",
    "Расскажи о полезных и скрытых функциях. Дай пошаговые инструкции для: ",
    "Сравни эти устройства и объясни, какое лучше выбрать: "
)

private val examples = listOf(
    listOf(
        "HONOR 200",
        "iPhone 16 Pro",
        "PlayStation 5"
    ),
    listOf(
        "Как выбрать смартфон?",
        "Почему телефон нагревается?",
        "Как улучшить качество фотографий?"
    ),
    listOf(
        "HONOR 200",
        "Samsung Galaxy S25",
        "Полезные функции Android"
    ),
    listOf(
        "HONOR 200 и HONOR 400",
        "iPhone 16 и Samsung Galaxy S25"
    )
)

private val LocalStyle = compositionLocalOf { 0 }
private val styleNames = listOf("Стекло", "Китайские акценты", "Традиционный Китай", "Китайский киберпанк")

@Composable
private fun Modifier.glass(
    dark: Boolean,
    active: Boolean = false
): Modifier {
    val style = LocalStyle.current
    val tint = when(style) { 1 -> Color(0xFFE8C17B); 2 -> Color(0xFFD5A64B); 3 -> Color(0xFFFF514B); else -> Color.White }
    val shape = RoundedCornerShape(if (style == 3) 14.dp else 30.dp)

    val opacity = when {
        dark && active -> 0.22f
        dark -> 0.08f
        active -> 0.65f
        else -> 0.34f
    }

    return this
        .clip(shape)
        .background(
            tint.copy(alpha = opacity)
        )
        .background(
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.12f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.04f)
                )
            )
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    tint.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.45f)
                )
            ),
            shape
        )
}

@Composable
fun TechnoGidApp() {

    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("appearance", 0) }
    var style by remember { mutableIntStateOf(prefs.getInt("style", 0).coerceIn(0, 3)) }
    val dark = isSystemInDarkTheme() || style != 0

    val background = if (style == 2) Color(0xFF321917) else if (style == 3) Color(0xFF090F23) else if (dark) {
        Color(0xFF101214)
    } else {
        Color(0xFFE9EDF2)
    }

    val ink = if (dark) {
        Color(0xFFF7F8FA)
    } else {
        Color(0xFF18212C)
    }

    val accent = if (style == 1) { Color(0xFFE8C17B) } else if (style == 2) Color(0xFFFFD17A) else if (style == 3) Color(0xFFFF514B) else if (dark) {
        Color(0xFF9AC6FF)
    } else {
        Color(0xFF1764C0)
    }

    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var tab by remember {
        mutableIntStateOf(0)
    }

    var token by remember {
        mutableStateOf("")
    }

    var settings by remember {
        mutableStateOf(false)
    }

    var resumeTab by remember {
        mutableIntStateOf(-1)
    }

    val questions = remember {
        mutableStateListOf("", "", "", "")
    }

    val answers = remember {
        mutableStateListOf("", "", "", "")
    }

    val loading = remember {
        mutableStateListOf(
            false, false, false, false
        )
    }

    val cache = remember {
        linkedMapOf<String, Pair<Long, String>>()
    }

    fun send(index: Int) {

        val question = questions[index].trim()

        if (question.isEmpty() || loading[index]) {
            return
        }

        focus.clearFocus()

        if (token.isBlank()) {
            resumeTab = index
            settings = true
            return
        }

        val prompt = prompts[index] + question
        val cached = cache[prompt]

        if (
            cached != null &&
            SystemClock.elapsedRealtime() -
            cached.first < 300000L
        ) {
            answers[index] = cached.second
            return
        }

        val password = token

        answers[index] = ""
        loading[index] = true

        scope.launch {
            try {
                answers[index] = withContext(
                    Dispatchers.IO
                ) {
                    askServer(
                        prompt,
                        password
                    ) { text, complete ->

                        withContext(Dispatchers.Main) {
                            answers[index] = text

                            if (complete && password == token) {
                                if (cache.size >= 16) {
                                    cache.remove(
                                        cache.keys.first()
                                    )
                                }

                                cache[prompt] =
                                    SystemClock.elapsedRealtime() to text
                            }
                        }
                    }
                }
            } finally {
                loading[index] = false
            }
        }
    }

    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(primary = accent)
        } else {
            lightColorScheme(primary = accent)
        }
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalStyle provides style
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (style == 0) Brush.verticalGradient(listOf(background, background)) else Brush.verticalGradient(when(style) { 1 -> listOf(Color(0xFF111316), Color(0xFF292B30), Color(0xFF101114)); 2 -> listOf(Color(0xFF180505), Color(0xFF500D0A), Color(0xFF160505)); else -> listOf(Color(0xFF080F1C), Color(0xFF25202D), Color(0xFF080F1C)) }))
                    .safeDrawingPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Text(
                        "ТехноГид",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = {
                            resumeTab = -1
                            settings = true
                        }
                    ) {
                        Text("Настройки")
                    }
                }

                if (style != 0) {
                    Canvas(Modifier.fillMaxWidth().height(if (style == 1) 32.dp else 78.dp)) {
                        val w = size.width; val h = size.height
                        if (style == 3) {
                            for (i in 0..12) {
                                val x = i * w / 13f; val top = h * (0.12f + (i % 4) * 0.12f)
                                drawRect(accent.copy(alpha = 0.15f), Offset(x, top), androidx.compose.ui.geometry.Size(w / 18f, h - top))
                                drawLine(Color(0xFFFF4BCB), Offset(x, top), Offset(x + w / 18f, top), 2.dp.toPx())
                            }
                        }
                        val roof = Path().apply { moveTo(w * .12f, h * .72f); quadraticBezierTo(w * .30f, h * .78f, w * .50f, h * .22f); quadraticBezierTo(w * .70f, h * .78f, w * .88f, h * .72f) }
                        drawPath(roof, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                        drawLine(accent, Offset(w * .25f, h * .82f), Offset(w * .75f, h * .82f), 2.dp.toPx())
                        if (style != 3) for (x in listOf(w * .18f, w * .82f)) drawCircle(Color(0xFFE34D42), h * .10f, Offset(x, h * .90f))
                    }
                }
                key(tab) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(
                                rememberScrollState()
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(16.dp)
                    ) {

                        Text(
                            text = when (tab) {
                                0 -> if (style == 0) "Поиск техники" else "Найди любую технику"
                                1 -> "ИИ-помощник"
                                2 -> "Фишки и секреты"
                                else -> "Сравнение"
                            },
                            fontSize = if (style == 0) 23.sp else 28.sp,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = if (style == 0) androidx.compose.ui.text.style.TextAlign.Start else androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glass(dark)
                                .padding(7.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            BasicTextField(
                                value = questions[tab],
                                onValueChange = {
                                    if (it.length <= 1800) {
                                        questions[tab] = it
                                        answers[tab] = ""
                                    }
                                },
                                enabled = !loading[tab],
                                maxLines = 5,
                                textStyle = MaterialTheme
                                    .typography.bodyLarge
                                    .copy(color = ink),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 14.dp),
                                decorationBox = { input ->
                                    Box {
                                        if (questions[tab].isBlank()) {
                                            Text(
                                                hints[tab],
                                                color = ink.copy(
                                                    alpha = 0.6f
                                                )
                                            )
                                        }

                                        input()
                                    }
                                }
                            )

                            val ready =
                                questions[tab].isNotBlank() &&
                                !loading[tab]

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .glass(dark, ready)
                                    .clickable(enabled = ready) {
                                        send(tab)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (loading[tab]) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(21.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        "↑",
                                        fontSize = 27.sp,
                                        color = if (ready) {
                                            accent
                                        } else {
                                            ink.copy(alpha = 0.45f)
                                        }
                                    )
                                }
                            }
                        }

                        if (style != 0) {
                            Box(Modifier.fillMaxWidth().height(52.dp).glass(dark, true).clickable(enabled = questions[tab].isNotBlank() && !loading[tab]) { send(tab) }, contentAlignment = Alignment.Center) {
                                Text(if (tab == 0) "Найти технику  →" else "Отправить  →", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (
                            loading[tab] &&
                            answers[tab].isEmpty()
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                "Готовлю ответ…",
                                color = ink.copy(alpha = 0.7f)
                            )
                        }

                        if (answers[tab].isNotEmpty()) {

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glass(dark)
                                    .padding(20.dp)
                            ) {
                                SelectionContainer {
                                    Text(
                                        answers[tab],
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp
                                    )
                                }

                                if (loading[tab]) {
                                    Spacer(Modifier.height(12.dp))

                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Text(
                                "ИИ может ошибаться.",
                                fontSize = 12.sp,
                                color = ink.copy(alpha = 0.6f)
                            )
                        }

                        if (
                            style == 0 && !loading[tab] &&
                            questions[tab].isBlank()
                        ) {

                            examples[tab].forEach { example ->

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            questions[tab] = example
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        example,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        "↖",
                                        color = accent
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .glass(dark)
                        .padding(5.dp)
                ) {

                    val cell = maxWidth / 4

                    val position by animateDpAsState(
                        targetValue = cell * tab,
                        animationSpec = spring(
                            dampingRatio = 0.8f,
                            stiffness = 400f
                        ),
                        label = "navigation"
                    )

                    Box(
                        modifier = Modifier
                            .offset(x = position)
                            .width(cell)
                            .height(52.dp)
                            .glass(dark, true)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        tabs.forEachIndexed { index, name ->

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(
                                        RoundedCornerShape(28.dp)
                                    )
                                    .clickable {
                                        focus.clearFocus()
                                        tab = index
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    name,
                                    fontSize = 13.sp,
                                    color = if (index == tab) {
                                        accent
                                    } else {
                                        ink
                                    },
                                    fontWeight = if (index == tab) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (settings) {

            var draft by remember {
                mutableStateOf(token)
            }

            AlertDialog(
                onDismissRequest = {
                    settings = false
                },
                title = {
                    Text("Настройки")
                },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("Оформление", fontWeight = FontWeight.Bold)
                        styleNames.forEachIndexed { index, name ->
                            Row(Modifier.fillMaxWidth().clickable { style = index; prefs.edit().putInt("style", index).apply() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = style == index, onClick = { style = index; prefs.edit().putInt("style", index).apply() })
                                Text(name, Modifier.weight(1f))
                                Box(Modifier.size(32.dp, 22.dp).background(listOf(Color(0xFFBFCFE1), Color(0xFFBD5144), Color(0xFFD5A64B), Color(0xFF26E6F2))[index], RoundedCornerShape(6.dp)))
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text(
                            "Введи пароль APP_ACCESS_TOKEN из Cloudflare."
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            singleLine = true,
                            label = {
                                Text("Пароль доступа")
                            },
                            visualTransformation =
                                PasswordVisualTransformation(),
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = true,
                        onClick = {
                            if (token != draft.trim()) {
                                cache.clear()
                            }

                            token = draft.trim()
                            settings = false

                            if (resumeTab >= 0 && token.isNotBlank()) {
                                send(resumeTab)
                            }

                            resumeTab = -1
                        }
                    ) {
                        Text("Готово")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            settings = false
                        }
                    ) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

private suspend fun askServer(
    question: String,
    token: String,
    update: suspend (String, Boolean) -> Unit
): String {

    val result = StringBuilder()

    var connection: HttpURLConnection? = null

    return try {

        val conn = URL(
            "https://tehnogid-api.ilyatitov815.workers.dev/"
        ).openConnection() as HttpURLConnection

        connection = conn

        conn.requestMethod = "POST"
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 15000
        conn.readTimeout = 45000
        conn.doOutput = true

        conn.setRequestProperty(
            "Content-Type",
            "application/json; charset=utf-8"
        )

        conn.setRequestProperty(
            "Authorization",
            "Bearer $token"
        )

        conn.setRequestProperty(
            "Accept-Encoding",
            "identity"
        )

        val payload = JSONObject()
            .put("question", question)
            .put("stream", true)
            .toString()

        conn.outputStream.use {
            it.write(
                payload.toByteArray(Charsets.UTF_8)
            )
        }

        when (val status = conn.responseCode) {

            401, 403 ->
                "Неверный пароль. Проверь настройки."

            429 ->
                "Лимит запросов исчерпан. Попробуй позже."

            in 200..299 -> {

                val reader = conn.inputStream
                    .bufferedReader(Charsets.UTF_8)

                if (
                    conn.contentType.orEmpty()
                        .contains("text/event-stream", true)
                ) {

                    var finish = ""

                    reader.use {
                        while (true) {

                            currentCoroutineContext()
                                .ensureActive()

                            val line = it.readLine() ?: break

                            if (!line.startsWith("data:")) {
                                continue
                            }

                            val data = line.substring(5).trim()

                            if (data == "[DONE]") break

                            if (data.isEmpty()) continue

                            val event = JSONObject(data)

                            if (event.has("error")) {
                                throw java.io.IOException()
                            }

                            val candidate = event
                                .optJSONArray("candidates")
                                ?.optJSONObject(0)
                                ?: continue

                            finish = candidate.optString(
                                "finishReason",
                                finish
                            )

                            val parts = candidate
                                .optJSONObject("content")
                                ?.optJSONArray("parts")
                                ?: continue

                            val previous = result.length

                            for (i in 0 until parts.length()) {

                                val part = parts.optJSONObject(i)
                                    ?: continue

                                if (!part.optBoolean("thought")) {
                                    result.append(
                                        part.optString("text", "")
                                    )
                                }
                            }

                            if (result.length > previous) {
                                update(
                                    result.toString(),
                                    false
                                )
                            }
                        }
                    }

                    val text = result.toString().trim()

                    when {
                        text.isBlank() ->
                            "Ответ не получен."

                        finish == "STOP" -> {
                            update(text, true)
                            text
                        }

                        finish == "MAX_TOKENS" ->
                            text + "\n\nОтвет сокращён по лимиту."

                        else ->
                            text + "\n\nОтвет получен не полностью."
                    }

                } else {

                    val json = JSONObject(
                        reader.use { it.readText() }
                    )

                    json.optString("answer")
                        .ifBlank {
                            "Сервер не вернул ответ."
                        }
                }
            }

            else ->
                "Ошибка сервера: $status. Попробуй позже."
        }

    } catch (e: CancellationException) {
        throw e

    } catch (e: Exception) {

        if (result.isNotEmpty()) {
            result.toString() +
                "\n\nСоединение прервано."
        } else {
            "Ошибка подключения. Проверь интернет."
        }

    } finally {
        connection?.disconnect()
    }
}