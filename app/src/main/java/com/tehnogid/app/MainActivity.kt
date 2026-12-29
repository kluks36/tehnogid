package com.tehnogid.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TechnoGidApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnoGidApp() {

    var section by remember { mutableStateOf("Поиск") }
    var question by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme()
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("ТехноГид") },
                    actions = {
                        TextButton(
                            onClick = { showSettings = true }
                        ) {
                            Text("Настройки")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf(
                        "Поиск" to "🔍",
                        "ИИ" to "🤖",
                        "Фишки" to "💡",
                        "Сравнение" to "⚖️"
                    ).forEach { (name, emoji) ->
                        NavigationBarItem(
                            selected = section == name,
                            onClick = {
                                if (!loading) {
                                    section = name
                                    question = ""
                                    answer = ""
                                }
                            },
                            icon = { Text(emoji) },
                            label = { Text(name) }
                        )
                    }
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                Text(
                    text = when (section) {
                        "Поиск" -> "Найди любую технику"
                        "ИИ" -> "ИИ-консультант"
                        "Фишки" -> "Фишки и секреты"
                        else -> "Сравнение техники"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    when (section) {
                        "Поиск" -> "Узнай характеристики и особенности устройства"
                        "ИИ" -> "Задай любой вопрос о технике"
                        "Фишки" -> "Открой полезные и скрытые функции"
                        else -> "Узнай, какое устройство лучше"
                    }
                )

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = {
                        Text(
                            when (section) {
                                "Поиск" -> "Название техники"
                                "ИИ" -> "Твой вопрос"
                                "Фишки" -> "Модель устройства"
                                else -> "Два устройства"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    enabled = !loading
                )

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = question.isNotBlank() && !loading,
                    onClick = {
                        if (password.isBlank()) {
                            showSettings = true
                        } else {
                            loading = true
                            answer = ""

                            val prompt = when (section) {
                                "Поиск" ->
                                    "Расскажи о технике: $question. Укажи характеристики, плюсы и минусы. Не выдумывай актуальные цены."
                                "Фишки" ->
                                    "Расскажи о полезных настройках и скрытых функциях устройства $question. Дай пошаговые инструкции."
                                "Сравнение" ->
                                    "Подробно сравни устройства: $question. Объясни преимущества и недостатки каждого."
                                else -> question
                            }

                            askServer(
                                prompt,
                                password
                            ) { result ->
                                answer = result
                                loading = false
                            }
                        }
                    }
                ) {
                    Text(
                        when (section) {
                            "Поиск" -> "Найти технику"
                            "ИИ" -> "Спросить ИИ"
                            "Фишки" -> "Найти фишки"
                            else -> "Сравнить"
                        }
                    )
                }

                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("ИИ готовит ответ...")
                }

                if (answer.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                "Ответ ТехноГида",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(answer)
                        }
                    }
                }

                Text(
                    "Ответы ИИ могут содержать ошибки.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (showSettings) {
            AlertDialog(
                onDismissRequest = {
                    showSettings = false
                },
                title = {
                    Text("Подключение к серверу")
                },
                text = {
                    Column {
                        Text("Введи пароль APP_ACCESS_TOKEN из Cloudflare.")
                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Пароль доступа") },
                            visualTransformation =
                                PasswordVisualTransformation(),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showSettings = false
                        }
                    ) {
                        Text("Готово")
                    }
                }
            )
        }
    }
}

fun askServer(
    question: String,
    password: String,
    onResult: (String) -> Unit
) {
    thread {
        var connection: HttpURLConnection? = null

        val result = try {
            val url = URL(
                "https://tehnogid-api.ilyatitov815.workers.dev/"
            )

            val conn =
                url.openConnection() as HttpURLConnection

            connection = conn

            conn.requestMethod = "POST"
            conn.connectTimeout = 30000
            conn.readTimeout = 90000
            conn.doOutput = true

            conn.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            conn.setRequestProperty(
                "Authorization",
                "Bearer ${password.trim()}"
            )

            val body = JSONObject()
                .put("question", question)
                .toString()

            conn.outputStream.use {
                it.write(body.toByteArray(Charsets.UTF_8))
            }

            val status = conn.responseCode

            val stream = if (status in 200..299) {
                conn.inputStream
            } else {
                conn.errorStream
            }

            val response = stream
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: ""

            if (status == 401) {
                "Неверный пароль доступа. Проверь настройки."
            } else if (status !in 200..299) {
                "Ошибка сервера: $status\n$response"
            } else {
                val json = JSONObject(response)

                val keys = listOf(
                    "answer",
                    "text",
                    "result",
                    "response"
                )

                keys.map { json.optString(it) }
                    .firstOrNull {
                        it.isNotBlank() && it != "null"
                    }
                    ?: response
            }

        } catch (e: Exception) {
            "Ошибка подключения: ${e.message}"
        } finally {
            connection?.disconnect()
        }

        Handler(Looper.getMainLooper()).post {
            onResult(result)
        }
    }
}