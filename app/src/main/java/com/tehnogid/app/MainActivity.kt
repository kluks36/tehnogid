package com.tehnogid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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

    val categories = listOf(
        "Смартфоны",
        "Ноутбуки",
        "Телевизоры",
        "Планшеты",
        "Наушники",
        "Умные часы"
    )

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("ТехноГид") }
                )
            }
        ) { padding ->

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                item {
                    Text(
                        text = "Найди свою технику",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                item {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        label = { Text("Поиск техники") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Text(
                        text = "Категории",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(categories.filter {
                    it.contains(searchText, ignoreCase = true) ||
                    searchText.isBlank()
                }) { category ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = category,
                            modifier = Modifier.padding(20.dp),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}