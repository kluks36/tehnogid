package com.tehnogid.app

import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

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
    var searchText by remember { mutableStateOf("") }
    var searchUrl by remember { mutableStateOf("") }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("ТехноГид") }
                )
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {

                Text(
                    text = "Найди любую технику",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    label = { Text("Например, HONOR 200") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        searchUrl =
                            "https://www.google.com/search?q=" +
                            Uri.encode("${searchText} характеристики цена")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = searchText.isNotBlank()
                ) {
                    Text("Найти технику")
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (searchUrl.isNotEmpty()) {
                    key(searchUrl) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize(),
                            factory = { context ->
                                WebView(context).apply {
                                    settings.javaScriptEnabled = true
                                    webViewClient = WebViewClient()
                                    loadUrl(searchUrl)
                                }
                            }
                        )
                    }
                } else {
                    Text(
                        text = "Введи название смартфона, ноутбука, телевизора или любой другой техники.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}