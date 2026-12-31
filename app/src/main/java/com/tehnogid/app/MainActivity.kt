package com.tehnogid.app

import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    "Две модели техники",
    "Устройство и проблема",
    "Модель, цена и задачи"
)

private val prompts = listOf(
    "Расскажи основные характеристики, плюсы и минусы устройства: ",
    "",
    "Расскажи о полезных и скрытых функциях. Дай пошаговые инструкции для: ",
    "Сравни эти устройства и объясни, какое лучше выбрать: ",
    "Диагностика техники: уточни симптомы, предложи безопасные обратимые проверки по шагам, предупреди о рисках и когда нужен сервис. Не предлагай опасный ремонт. Устройство и проблема: ",
    "Оцени покупку по цене, задачам, плюсам, минусам, альтернативам и сроку поддержки. Не выдумывай цены, ссылки или проверенные источники; явно укажи, что требует проверки. Запрос: "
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
    ),
    listOf("Телефон не заряжается", "Ноутбук не включается"),
    listOf("HONOR 200 за 25000 рублей", "Samsung Galaxy S22 б/у")
)

private val LocalGlassOpacity = compositionLocalOf { 1f }
private val LocalStyle = compositionLocalOf { 0 }
private val styleNames = listOf("Стекло", "Китайские акценты", "Традиционный Китай", "Китайский киберпанк")
private val themeWallpapers = listOf(0, R.drawable.theme_accents, R.drawable.theme_traditional, R.drawable.theme_cyberpunk)

@Composable
private fun ThemeWallpaper(style: Int, modifier: Modifier = Modifier) {
    if (style == 0) return
    Image(
        painter = painterResource(themeWallpapers[style]),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun SearchGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val w = size.width
        drawCircle(color, w * .30f, Offset(w * .40f, w * .40f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        drawLine(color, Offset(w * .63f, w * .63f),
            Offset(w * .90f, w * .90f), 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun Modifier.glass(
    dark: Boolean,
    active: Boolean = false
): Modifier {
    val style = LocalStyle.current
    val strength = LocalGlassOpacity.current
    val tint = when(style) { 1 -> Color(0xFFE8C17B); 2 -> Color(0xFFD5A64B); 3 -> Color(0xFFFF514B); else -> Color.White }
    val shape = RoundedCornerShape(if (style >= 2) 12.dp else 30.dp)
    if (style != 0) {
        val base = when (style) {
            1 -> Color(0xFF202226)
            2 -> Color(0xFF340807)
            else -> Color(0xFF121925)
        }
        val highlight = when (style) {
            1 -> Color(0xFF574932)
            2 -> Color(0xFFAF1F14)
            else -> Color(0xFF9D1825)
        }
        return this.clip(shape)
            .background(Brush.verticalGradient(if (active)
                listOf(highlight.copy(alpha = strength), base.copy(alpha = strength), highlight.copy(alpha = .8f * strength))
                else listOf(base.copy(alpha = .96f * strength), base.copy(alpha = .88f * strength))))
            .border(if (active) 1.5.dp else 1.dp,
                Brush.linearGradient(listOf(tint, if (style == 3 && !active) Color(0xFF72D8DC) else tint.copy(alpha = .45f), tint)), shape)
    }

    val opacity = when {
        dark && active -> 0.22f
        dark -> 0.08f
        active -> 0.65f
        else -> 0.34f
    }

    return this
        .clip(shape)
        .background(
            tint.copy(alpha = opacity * strength)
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
    var strength by remember { mutableFloatStateOf(prefs.getFloat("glass", 1f).coerceIn(.35f, 1f)) }
    var wallpaperVersion by remember { mutableIntStateOf(0) }
    val wallpaperFile = remember(context) { java.io.File(context.filesDir, "wallpaper.jpg") }
    val wallpaper by produceState<android.graphics.Bitmap?>(null, wallpaperVersion) {
        value = withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(wallpaperFile.path) }
    }
    val wallpaperScope = rememberCoroutineScope()
    var wallpaperError by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) wallpaperScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
                    require(opts.outWidth > 0 && opts.outHeight > 0)
                    var sample = 1
                    while (maxOf(opts.outWidth, opts.outHeight) / sample > 2048) sample *= 2
                    val bitmap = context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                    } ?: error("image")
                    val temp = java.io.File(context.filesDir, "wallpaper.tmp")
                    temp.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)) }
                    check(temp.renameTo(wallpaperFile))
                }
                wallpaperVersion++
                wallpaperError = ""
            } catch (e: Exception) { if (e is CancellationException) throw e; wallpaperError = "Не удалось открыть изображение." }
        }
    }
    val dark = isSystemInDarkTheme() || style != 0 || wallpaper != null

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
        mutableStateListOf("", "", "", "", "", "")
    }

    val answers = remember {
        mutableStateListOf("", "", "", "", "", "")
    }

    val loading = remember {
        mutableStateListOf(
            false, false, false, false, false, false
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
            LocalStyle provides style,
            LocalGlassOpacity provides strength
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().background(background)) {
                if (style != 0 || wallpaper != null) {
                    val image = wallpaper
                    if (image != null) Image(image.asImageBitmap(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    else ThemeWallpaper(style, Modifier.matchParentSize())
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .20f),
                        .30f to Color.Black.copy(alpha = .25f),
                        .55f to Color.Black.copy(alpha = .12f),
                        1f to Color.Black.copy(alpha = .52f)
                    )))
                }
                val headerTop = if (style == 0) 0.dp else (maxHeight * .11f).coerceIn(24.dp, 100.dp)
                val headerGap = if (style == 0) 0.dp else (maxHeight * .075f).coerceIn(10.dp, 58.dp)
                Column(
                    Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)
                ) {
                if (style == 0) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("ТехноГид", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { resumeTab = -1; settings = true }) { Text("Настройки") }
                    }
                } else {
                    Spacer(Modifier.height(headerTop))
                    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                        Text("ТехноГид", fontSize = 32.sp, fontWeight = FontWeight.Bold,
                            color = if (style == 2) accent else ink,
                            fontFamily = if (style == 2) androidx.compose.ui.text.font.FontFamily.Serif else androidx.compose.ui.text.font.FontFamily.Default,
                            modifier = Modifier.padding(horizontal = 48.dp).then(if (style >= 2) Modifier.glass(dark).padding(horizontal = 12.dp, vertical = 7.dp) else Modifier),
                            maxLines = 1)
                        Box(Modifier.align(Alignment.CenterEnd).size(44.dp).glass(dark)
                            .semantics { contentDescription = "Настройки" }.clickable { resumeTab = -1; settings = true },
                            contentAlignment = Alignment.Center) {
                            Text("⚙", fontSize = 26.sp, color = accent)
                        }
                    }
                    Spacer(Modifier.height(headerGap))
                }
                key(tab) {
                    val appear = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { appear.animateTo(1f, tween(180)) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer { alpha = appear.value }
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
                                3 -> "Сравнение"
                                4 -> "Помоги мне"
                                else -> "Стоит ли покупать?"
                            },
                            fontSize = if (style == 0) 23.sp else 28.sp,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = if (style == 0) androidx.compose.ui.text.style.TextAlign.Start else androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (tab == 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { tab = 4 }) { Text("Помоги мне") }
                                TextButton(onClick = { tab = 5 }) { Text("Стоит ли покупать?") }
                            }
                            var showDevice by remember { mutableStateOf(false) }
                            TextButton(onClick = { showDevice = true }) { Text("Моё устройство") }
                            if (showDevice) {
                                val model = android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                                val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                                val memory = android.app.ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
                                val storage = android.os.StatFs(android.os.Environment.getDataDirectory().path)
                                val battery = context.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager
                                val charge = battery.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
                                fun gib(bytes: Long) = String.format(java.util.Locale.getDefault(), "%.1f ГиБ", bytes / 1073741824.0)
                                AlertDialog(
                                    onDismissRequest = { showDevice = false },
                                    title = { Text("Моё устройство") },
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(model)
                                            Text("Android " + android.os.Build.VERSION.RELEASE)
                                            Text("Оперативная память: " + gib(memory.totalMem))
                                            Text("Доступно ОЗУ: " + gib(memory.availMem))
                                            Text("Раздел данных: " + gib(storage.totalBytes))
                                            Text("Свободно: " + gib(storage.availableBytes))
                                            Text("Заряд: " + if (charge in 0..100) "$charge%" else "нет данных")
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            showDevice = false
                                            questions[0] = model + " — инструкция по использованию"
                                            answers[0] = ""
                                            send(0)
                                        }, enabled = !loading[0]) { Text("Найти инструкцию") }
                                    },
                                    dismissButton = { TextButton(onClick = { showDevice = false }) { Text("Закрыть") } }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glass(dark)
                                .padding(horizontal = 10.dp, vertical = if (style == 0) 7.dp else 16.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            if (style != 0) SearchGlyph(ink.copy(alpha = .85f))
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
                                                if (style != 0 && tab == 0) "Название техники" else hints[tab],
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

                            if (style == 0) Box(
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
                                if (loading[tab]) CircularProgressIndicator(Modifier.size(24.dp), color = ink, strokeWidth = 2.dp)
                                else Text(if (tab == 0) "Найти технику  →" else "Отправить  →", color = if (style == 3) ink else accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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

                        if (tab == 5) {
                            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                            TextButton(onClick = { uriHandler.openUri("https://www.google.com/search?q=" + java.net.URLEncoder.encode(questions[tab] + " official specifications independent review", "UTF-8")) }, enabled = questions[tab].isNotBlank()) { Text("Проверить характеристики и обзоры") }
                            Text("Оценка ИИ не заменяет проверку актуальных цен и источников.", fontSize = 12.sp)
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
                        targetValue = cell * (if (tab >= 4) 0 else tab),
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
                            .height(if (style == 0) 52.dp else 62.dp)
                            .glass(dark, true)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        tabs.forEachIndexed { index, name ->

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (style == 0) 52.dp else 62.dp)
                                    .clip(
                                        RoundedCornerShape(28.dp)
                                    )
                                    .clickable {
                                        focus.clearFocus()
                                        tab = index
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    val iconColor = if (index == tab || (index == 0 && tab >= 4)) accent else ink
                                    if (style != 0) {
                                        if (index == 0) SearchGlyph(iconColor)
                                        else Text(listOf("", "▣", "ϟ", "⚖")[index], color = iconColor, fontSize = 24.sp, lineHeight = 24.sp)
                                    }
                                    Text(if (style != 0 && index == 3) "Сравнение" else name,
                                        fontSize = if (style == 0) 13.sp else 11.sp,
                                        maxLines = 1, color = iconColor,
                                        fontWeight = if (index == tab) FontWeight.Bold else FontWeight.Normal)
                                    if (style != 0 && index == tab) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(Modifier.width(30.dp).height(2.dp).background(accent, RoundedCornerShape(2.dp)))
                                    }
                                }
                            }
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
                        Text("Прозрачность стекла: " + ((1f - strength) * 100).toInt() + "%")
                        Slider(value = strength, onValueChange = { strength = it }, valueRange = .35f..1f,
                            onValueChangeFinished = { prefs.edit().putFloat("glass", strength).apply() })
                        TextButton(onClick = { picker.launch("image/*") }) { Text("Обои из галереи") }
                        TextButton(onClick = { wallpaperFile.delete(); wallpaperVersion++; wallpaperError = "" }) { Text("Вернуть фон темы") }
                        if (wallpaperError.isNotEmpty()) Text(wallpaperError)
                        styleNames.forEachIndexed { index, name ->
                            Row(Modifier.fillMaxWidth().clickable { style = index; prefs.edit().putInt("style", index).apply() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = style == index, onClick = { style = index; prefs.edit().putInt("style", index).apply() })
                                Text(name, Modifier.weight(1f))
                                if (index == 0) Box(Modifier.size(36.dp, 46.dp).background(Color(0xFFBFCFE1), RoundedCornerShape(6.dp)))
                                else ThemeWallpaper(index, Modifier.size(36.dp, 46.dp).clip(RoundedCornerShape(6.dp)))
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