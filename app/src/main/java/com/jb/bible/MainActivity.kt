package com.jb.bible

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101D35)
private val Gold = Color(0xFFE8C875)
private val Cream = Color(0xFFF7F4EC)
private val books = listOf(
    "Genesis","Exodus","Leviticus","Numbers","Deuteronomy","Joshua","Judges","Ruth",
    "1 Samuel","2 Samuel","1 Kings","2 Kings","1 Chronicles","2 Chronicles","Ezra","Nehemiah",
    "Esther","Job","Psalms","Proverbs","Ecclesiastes","Song of Solomon","Isaiah","Jeremiah",
    "Lamentations","Ezekiel","Daniel","Hosea","Joel","Amos","Obadiah","Jonah","Micah","Nahum",
    "Habakkuk","Zephaniah","Haggai","Zechariah","Malachi","Matthew","Mark","Luke","John",
    "Acts","Romans","1 Corinthians","2 Corinthians","Galatians","Ephesians","Philippians",
    "Colossians","1 Thessalonians","2 Thessalonians","1 Timothy","2 Timothy","Titus","Philemon",
    "Hebrews","James","1 Peter","2 Peter","1 John","2 John","3 John","Jude","Revelation"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JBTheme { BibleApp() } }
    }
}

@Composable
fun JBTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold, onPrimary = Navy, secondary = Gold,
            background = Navy, surface = Color(0xFF172640),
            onBackground = Color.White, onSurface = Color.White
        ),
        content = content
    )
}

@Composable
fun BibleApp() {
    var tab by remember { mutableStateOf("Home") }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    var translation by remember { mutableStateOf("KJV") }
    var search by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0B1528), contentColor = Gold) {
                listOf("Home", "Read", "Saved", "Prayer").forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item; selectedBook = null },
                        icon = {
                            Icon(
                                when(item) {
                                    "Home" -> Icons.Default.Home
                                    "Read" -> Icons.Default.MenuBook
                                    "Saved" -> Icons.Default.Bookmark
                                    else -> Icons.Default.Favorite
                                }, contentDescription = item
                            )
                        },
                        label = { Text(item) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold, selectedTextColor = Gold,
                            indicatorColor = Color(0xFF263957),
                            unselectedIconColor = Color.LightGray,
                            unselectedTextColor = Color.LightGray
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("JB", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("BIBLE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text("A JB Creation", color = Color.LightGray, fontSize = 11.sp)
                }
                Surface(color = Color(0xFF263957), shape = RoundedCornerShape(50)) {
                    Text("✦  $translation", color = Gold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                }
            }

            when (tab) {
                "Home" -> HomeScreen(onRead = { tab = "Read" })
                "Read" -> {
                    if (selectedBook == null) {
                        Text("Choose a book", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = search, onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search books") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true
                        )
                        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("KJV","WEB").forEach { v ->
                                FilterChip(selected = translation == v, onClick = { translation = v }, label = { Text(v) })
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(books.filter { it.contains(search, true) }) { book ->
                                Surface(
                                    color = Color(0xFF172640), shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { selectedBook = book }
                                ) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MenuBook, null, tint = Gold)
                                        Spacer(Modifier.width(12.dp))
                                        Text(book, color = Color.White, modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ChevronRight, null, tint = Gold)
                                    }
                                }
                            }
                        }
                    } else {
                        Text("‹  All books", color = Gold, modifier = Modifier.clickable { selectedBook = null })
                        Spacer(Modifier.height(16.dp))
                        Text(selectedBook!!, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Chapter 1  •  $translation", color = Gold)
                        Spacer(Modifier.height(20.dp))
                        Text("Your scripture reader is being prepared. The complete offline Bible text will be added in the next development stage.", color = Color.LightGray, lineHeight = 25.sp)
                    }
                }
                "Saved" -> EmptyScreen("Your saved verses will appear here.", Icons.Default.Bookmark)
                else -> EmptyScreen("Create and keep your personal prayer list here.", Icons.Default.Favorite)
            }
        }
    }
}

@Composable
fun HomeScreen(onRead: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Welcome to your Bible", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("A quiet place to read, reflect and grow in faith.", color = Color.LightGray)
        Surface(color = Color(0xFF1D3150), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("VERSE OF THE DAY", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("“The LORD is my shepherd; I shall not want.”", color = Color.White, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text("Psalm 23:1 • KJV", color = Gold)
            }
        }
        Button(onClick = onRead, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy)) {
            Icon(Icons.Default.MenuBook, null)
            Spacer(Modifier.width(8.dp))
            Text("Start reading", fontWeight = FontWeight.Bold)
        }
        Text("YOUR JOURNEY", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeTile("66", "Books", Modifier.weight(1f))
            HomeTile("KJV + WEB", "Translations", Modifier.weight(1f))
        }
        Text("Made with faith  •  JB", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
fun HomeTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color(0xFF172640), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(value, color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(label, color = Color.LightGray, fontSize = 12.sp)
        }
    }
}

@Composable
fun EmptyScreen(message: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Gold, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(14.dp))
        Text(message, color = Color.LightGray)
    }
}
