
package com.tehnogid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TechnoGidApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnoGidApp() {
    var searchText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("ТехноГид")
                }
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Инструкции для любой техники",
                    fontSize = 23.sp
                )
            }

            item {
                Text(
                    text = "Найдите инструкцию для своего устройства",
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            item {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Название или модель техники")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Button(
                    onClick = {
                        // Подключим поиск на следующем этапе
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Найти инструкцию")
                }
            }

            item {
                Text(
                    text = "Категории техники",
                    fontSize = 20.sp
                )
            }

            item {
                CategoryItem("🏠 Бытовая техника")
            }

            item {
                CategoryItem("🔧 Электроинструменты")
            }

            item {
                CategoryItem("🚜 Спецтехника")
            }

            item {
                CategoryItem("🚗 Автотехника")
            }

            item {
                CategoryItem("⚙️ Промышленное оборудование")
            }

            item {
                Text(
                    text = "ТехноГид — ваш помощник в работе с техникой",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun CategoryItem(title: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(18.dp),
            fontSize = 17.sp
        )
    }
}
