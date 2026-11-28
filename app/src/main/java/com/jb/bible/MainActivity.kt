package com.jb.bible

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import org.json.JSONObject

private val Navy = Color(0xFF101D35)
private val Gold = Color(0xFFE8C875)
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

data class VerseLine(val number: Int, val text: String)
data class ChapterText(val number: Int, val verses: List<VerseLine>)
data class BookText(val name: String, val chapters: List<ChapterText>)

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
        ), content = content
    )
}

@Composable
fun BibleApp() {
    var tab by remember { mutableStateOf("Home") }
    var translation by remember { mutableStateOf("KJV") }
    var search by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableStateOf<Int?>(null) }
    var bible by remember { mutableStateOf<List<BookText>>(emptyList()) }
    var loadError by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(translation) {
        try {
            val file = if (translation == "KJV") "kjv.json" else "web.json"
            val json = context.assets.open(file).bufferedReader().use { it.readText() }
            val root = JSONObject(json)
            val bookArray = root.optJSONArray("books") ?: org.json.JSONArray()
            val parsed = mutableListOf<BookText>()
            for (i in 0 until bookArray.length()) {
                val b = bookArray.getJSONObject(i)
                val name = b.optString("englishName", b.optString("book"))
                val chapterArray = b.optJSONArray("chapters") ?: org.json.JSONArray()
                val chapters = mutableListOf<ChapterText>()
                for (j in 0 until chapterArray.length()) {
                    val c = chapterArray.getJSONObject(j)
                    val chapterNumber = c.optInt("chapter", j + 1)
                    val verseArray = c.optJSONArray("verses") ?: org.json.JSONArray()
                    val verses = mutableListOf<VerseLine>()
                    for (k in 0 until verseArray.length()) {
                        val v = verseArray.getJSONObject(k)
                        verses.add(VerseLine(v.optInt("number", k + 1), v.optString("text")) )
                    }
                    chapters.add(ChapterText(chapterNumber, verses))
                }
                parsed.add(BookText(name, chapters))
            }
            bible = parsed
            loadError = parsed.isEmpty()
        } catch (_: Exception) {
            bible = emptyList()
            loadError = true
        }
    }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0B1528), contentColor = Gold) {
                listOf("Home", "Read", "Saved", "Prayer").forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item; selectedBook = null; selectedChapter = null },
                        icon = {
                            Icon(when(item) {
                                "Home" -> Icons.Default.Home
                                "Read" -> Icons.Default.MenuBook
                                "Saved" -> Icons.Default.Bookmark
                                else -> Icons.Default.Favorite
                            }, contentDescription = item)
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
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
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
                "Home" -> HomeScreen(onRead = { tab = "Read" }, translation = translation, onTranslation = { translation = it })
                "Read" -> {
                    if (selectedBook == null) {
                        Text("Read the Bible", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Complete Old and New Testament • Offline", color = Color.LightGray, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search books") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
                        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("KJV","WEB").forEach { v ->
                                FilterChip(selected = translation == v, onClick = { translation = v }, label = { Text(v) })
                            }
                        }
                        if (loadError) Text("Bible text could not be loaded. Please rebuild the app.", color = Color(0xFFFF8A80))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items((if (bible.isNotEmpty()) bible.map { it.name } else books).filter { it.contains(search, true) }) { book ->
                                Surface(color = Color(0xFF172640), shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { selectedBook = book }) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MenuBook, null, tint = Gold)
                                        Spacer(Modifier.width(12.dp))
                                        Text(book, color = Color.White, modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ChevronRight, null, tint = Gold)
                                    }
                                }
                            }
                        }
                    } else if (selectedChapter == null) {
                        Text("‹  All books", color = Gold, modifier = Modifier.clickable { selectedBook = null })
                        Spacer(Modifier.height(12.dp))
                        Text(selectedBook!!, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Choose a chapter", color = Color.LightGray)
                        val book = bible.firstOrNull { it.name == selectedBook }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(book?.chapters ?: emptyList()) { chapter ->
                                Surface(color = Color(0xFF172640), shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { selectedChapter = chapter.number }) {
                                    Text("Chapter ${chapter.number}", color = Color.White, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                    } else {
                        val chapter = bible.firstOrNull { it.name == selectedBook }?.chapters?.firstOrNull { it.number == selectedChapter }
                        Text("‹  ${selectedBook}", color = Gold, modifier = Modifier.clickable { selectedChapter = null })
                        Text("Chapter ${selectedChapter}  •  $translation", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(chapter?.verses ?: emptyList()) { verse ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text("${verse.number}", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                                    Text(verse.text, color = Color.White, fontSize = 17.sp, lineHeight = 27.sp)
                                }
                            }
                        }
                    }
                }
                "Saved" -> EmptyScreen("Your bookmarked verses will appear here in the next update.", Icons.Default.Bookmark)
                else -> EmptyScreen("Your personal prayer journal is coming next.", Icons.Default.Favorite)
            }
        }
    }
}

@Composable
fun HomeScreen(onRead: () -> Unit, translation: String, onTranslation: (String) -> Unit) {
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
            Icon(Icons.Default.MenuBook, null); Spacer(Modifier.width(8.dp)); Text("Start reading", fontWeight = FontWeight.Bold)
        }
        Text("SELECT YOUR TRANSLATION", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("KJV","WEB").forEach { v -> FilterChip(selected = translation == v, onClick = { onTranslation(v) }, label = { Text(v) }) }
        }
        Text("66 books • 1,189 chapters • Offline scripture", color = Color.LightGray, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text("Made with faith  •  JB", color = Color.LightGray, fontSize = 12.sp)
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
