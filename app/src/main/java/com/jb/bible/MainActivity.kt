package com.jb.bible

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

private val Navy = Color(0xFF101D35)
private val Gold = Color(0xFFE8C875)
private val books = listOf("Genesis","Exodus","Leviticus","Numbers","Deuteronomy","Joshua","Judges","Ruth","1 Samuel","2 Samuel","1 Kings","2 Kings","1 Chronicles","2 Chronicles","Ezra","Nehemiah","Esther","Job","Psalms","Proverbs","Ecclesiastes","Song of Solomon","Isaiah","Jeremiah","Lamentations","Ezekiel","Daniel","Hosea","Joel","Amos","Obadiah","Jonah","Micah","Nahum","Habakkuk","Zephaniah","Haggai","Zechariah","Malachi","Matthew","Mark","Luke","John","Acts","Romans","1 Corinthians","2 Corinthians","Galatians","Ephesians","Philippians","Colossians","1 Thessalonians","2 Thessalonians","1 Timothy","2 Timothy","Titus","Philemon","Hebrews","James","1 Peter","2 Peter","1 John","2 John","3 John","Jude","Revelation")
data class VerseLine(val number: Int, val text: String)
data class ChapterText(val number: Int, val verses: List<VerseLine>)
data class BookText(val name: String, val chapters: List<ChapterText>)
data class VerseRef(val book: String, val chapter: Int, val verse: Int, val text: String, val translation: String) {
    val key: String get() = "$book|$chapter|$verse|$translation"
    val label: String get() = "$book $chapter:$verse ($translation)"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JBTheme { BibleApp() } }
    }
}

@Composable
fun JBTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, onPrimary = Navy, secondary = Gold, background = Navy, surface = Color(0xFF172640), onSurface = Color.White), content = content)
}

@Composable
fun BibleApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jb_bible", 0) }
    var tab by remember { mutableStateOf("Home") }
    var translation by remember { mutableStateOf(prefs.getString("translation", "KJV") ?: "KJV") }
    var search by remember { mutableStateOf("") }
    var verseSearch by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableStateOf<Int?>(null) }
    var bible by remember { mutableStateOf<List<BookText>>(emptyList()) }
    var loadError by remember { mutableStateOf(false) }
    var lightTheme by remember { mutableStateOf(prefs.getBoolean("light", false)) }
    var fontSize by remember { mutableFloatStateOf(prefs.getFloat("font", 18f)) }
    val bookmarks = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet()) } }
    val highlights = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("highlights", emptySet()) ?: emptySet()) } }
    val notes = remember { mutableStateMapOf<String, String>().apply {
        runCatching { JSONObject(prefs.getString("notes", "{}") ?: "{}") }.getOrNull()?.let { o -> o.keys().forEach { k -> put(k, o.optString(k)) } }
    } }
    val prayers = remember { mutableStateListOf<String>().apply {
        runCatching { JSONArray(prefs.getString("prayers", "[]") ?: "[]") }.getOrNull()?.let { a -> for (i in 0 until a.length()) add(a.optString(i)) }
    } }
    val doneDays = remember { mutableStateListOf<Int>().apply { addAll((prefs.getStringSet("done", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }) } }
    var prayerDraft by remember { mutableStateOf("") }
    var selectedVerse by remember { mutableStateOf<VerseRef?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var noteDialog by remember { mutableStateOf(false) }
    var lastBook by remember { mutableStateOf(prefs.getString("lastBook", "") ?: "") }
    var lastChapter by remember { mutableIntStateOf(prefs.getInt("lastChapter", 1)) }
    val completedChapters = remember { mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet("readChapters", emptySet()) ?: emptySet())
    } }

    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) runCatching {
            val backup = JSONObject()
            prefs.all.forEach { (key, value) ->
                when (value) {
                    is Set<*> -> backup.put(key, JSONArray(value.filterIsInstance<String>()))
                    is Int, is Long, is Float, is Boolean, is String -> backup.put(key, value)
                }
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(backup.toString(2)) }
            Toast.makeText(context, "Backup saved", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Could not save backup", Toast.LENGTH_LONG).show()
        }
    }
    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) runCatching {
            val json = JSONObject(context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Empty backup"))
            val editor = prefs.edit().clear()
            json.keys().forEach { key ->
                when (val value = json.get(key)) {
                    is JSONArray -> editor.putStringSet(key, (0 until value.length()).map { value.getString(it) }.toSet())
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Number -> editor.putFloat(key, value.toFloat())
                    is String -> editor.putString(key, value)
                }
            }
            editor.apply()
            Toast.makeText(context, "Backup restored. Reopen JB Bible to refresh your saved data.", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "That backup could not be read", Toast.LENGTH_LONG).show()
        }
    }

    fun save() {
        prefs.edit().putString("translation", translation).putStringSet("bookmarks", bookmarks.toSet())
            .putStringSet("highlights", highlights.toSet())
            .putString("notes", JSONObject().apply { notes.forEach { (k,v) -> put(k,v) } }.toString())
            .putString("prayers", JSONArray(prayers).toString())
            .putStringSet("done", doneDays.map { it.toString() }.toSet())
            .putBoolean("light", lightTheme).putFloat("font", fontSize)\n            .putString("lastBook", lastBook).putInt("lastChapter", lastChapter)\n            .putStringSet("readChapters", completedChapters.toSet()).apply()
    }

    LaunchedEffect(translation) {
        try {
            val file = if (translation == "KJV") "kjv.json" else "web.json"
            val root = JSONObject(context.assets.open(file).bufferedReader().use { it.readText() })
            val arr = root.optJSONArray("books") ?: JSONArray()
            bible = (0 until arr.length()).map { i ->
                val b = arr.getJSONObject(i)
                val ca = b.optJSONArray("chapters") ?: JSONArray()
                BookText(b.optString("englishName", b.optString("book")), (0 until ca.length()).map { j ->
                    val c = ca.getJSONObject(j)
                    val va = c.optJSONArray("verses") ?: JSONArray()
                    ChapterText(c.optInt("chapter", j + 1), (0 until va.length()).map { k ->
                        val v = va.getJSONObject(k); VerseLine(v.optInt("number", k + 1), v.optString("text"))
                    })
                })
            }
            loadError = bible.isEmpty()
        } catch (_: Exception) { bible = emptyList(); loadError = true }
    }
    val allVerses = remember(bible, translation) { bible.flatMap { b -> b.chapters.flatMap { c -> c.verses.map { VerseRef(b.name,c.number,it.number,it.text,translation) } } } }
    val daily = allVerses.getOrNull(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % allVerses.size.coerceAtLeast(1))

    fun share(ref: VerseRef) {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "“${ref.text}”\n${ref.label}\nJB Bible • A JB Creation") }
        context.startActivity(Intent.createChooser(intent, "Share Bible verse"))
    }

    Scaffold(containerColor = if (lightTheme) Color(0xFFF7F3E9) else Navy,
        bottomBar = {
            NavigationBar(containerColor = if (lightTheme) Color(0xFFECE5D6) else Color(0xFF0B1528)) {
                listOf("Home","Read","Saved","Prayer","More").forEach { item ->
                    NavigationBarItem(selected = tab == item, onClick = { tab = item; selectedBook = null; selectedChapter = null },
                        icon = { Icon(when(item) { "Home" -> Icons.Default.Home; "Read" -> Icons.Default.MenuBook; "Saved" -> Icons.Default.Bookmark; "Prayer" -> Icons.Default.Favorite; else -> Icons.Default.MoreHoriz }, null) }, label = { Text(item) })
                }
            }
        }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("JB", color = Gold, fontWeight = FontWeight.Bold); Text("BIBLE", color = if (lightTheme) Navy else Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold); Text("A JB Creation", color = Color.Gray, fontSize = 11.sp) }
                Text(translation, color = Gold, fontWeight = FontWeight.Bold)
            }
            when (tab) {
                "Home" -> {
                    Text("Welcome to your Bible", color = if (lightTheme) Navy else Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("A quiet place to read, reflect and grow.", color = Color.Gray)
                    Spacer(Modifier.height(14.dp))
                    Surface(color = if (lightTheme) Color(0xFFECE5D6) else Color(0xFF1D3150), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("VERSE OF THE DAY", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(daily?.text ?: "The LORD is my shepherd; I shall not want.", color = if (lightTheme) Navy else Color.White, fontSize = 21.sp)
                            Text(daily?.label ?: "Psalm 23:1 (KJV)", color = Gold)
                            daily?.let { TextButton(onClick = { selectedVerse = it }) { Text("Save or share verse") } }
                        }
                    }
                    Button(onClick = { tab = "Read" }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text("Start reading") }
                    if (lastBook.isNotBlank()) {
                        OutlinedButton(onClick = {
                            selectedBook = lastBook
                            selectedChapter = lastChapter
                            tab = "Read"
                        }, modifier = Modifier.fillMaxWidth()) { Text("Continue: $lastBook $lastChapter") }
                    }
                    val totalChapters = bible.sumOf { it.chapters.size }.coerceAtLeast(1)
                    Text("Reading progress: ${completedChapters.size}/$totalChapters chapters completed", color = Gold, modifier = Modifier.padding(top = 8.dp))
                    LinearProgressIndicator(
                        progress = { (completedChapters.size.toFloat() / totalChapters).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                    Text("SELECT TRANSLATION", color = Gold, modifier = Modifier.padding(top = 10.dp))
                    Row { listOf("KJV","WEB").forEach { v -> FilterChip(selected = translation == v, onClick = { translation = v; save() }, label = { Text(v) }) } }
                    Text("66 books • Offline Bible • JB Creation", color = Color.Gray, fontSize = 12.sp)
                }
                "Read" -> {
                    if (selectedBook == null) {
                        Text("Read the Bible", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), placeholder = { Text("Find a book") }, singleLine = true)
                        if (loadError) Text("Bible text failed to load. Rebuild the app.", color = Color.Red)
                        LazyColumn { items((if (bible.isEmpty()) books else bible.map { it.name }).filter { it.contains(search,true) }) { name -> Tile(name) { selectedBook = name } } }
                    } else if (selectedChapter == null) {
                        TextButton(onClick = { selectedBook = null }) { Text("← All books") }
                        Text(selectedBook!!, color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        LazyColumn { items(bible.firstOrNull { it.name == selectedBook }?.chapters ?: emptyList()) { c -> Tile("Chapter ${c.number}${if ("$selectedBook|${c.number}" in completedChapters) "  ✓ Read" else ""}") { selectedChapter = c.number; lastBook = selectedBook!!; lastChapter = c.number; save() } } }
                    } else {
                        TextButton(onClick = { selectedChapter = null }) { Text("← ${selectedBook}") }
                        Text("$selectedBook $selectedChapter • $translation", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val chapterKey = "$selectedBook|$selectedChapter"
                            Text(if (chapterKey in completedChapters) "Chapter completed" else "Mark this chapter as read", color = Gold, modifier = Modifier.weight(1f))
                            Checkbox(checked = chapterKey in completedChapters, onCheckedChange = { checked ->
                                if (checked) completedChapters.add(chapterKey) else completedChapters.remove(chapterKey)
                                save()
                            })
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(bible.firstOrNull { it.name == selectedBook }?.chapters?.firstOrNull { it.number == selectedChapter }?.verses ?: emptyList()) { v ->
                                val ref = VerseRef(selectedBook!!, selectedChapter!!, v.number, v.text, translation)
                                Surface(color = if (ref.key in highlights) Color(0xFF594B24) else Color.Transparent, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().clickable { selectedVerse = ref }) {
                                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
                                        Text("${v.number}", color = Gold, modifier = Modifier.width(30.dp), fontWeight = FontWeight.Bold)
                                        Text(v.text, color = if (lightTheme) Navy else Color.White, fontSize = fontSize.sp, lineHeight = (fontSize * 1.5f).sp)
                                    }
                                }
                            }
                        }
                        Text("Tap a verse for study tools.", color = Color.Gray, fontSize = 11.sp)
                    }
                }
                "Saved" -> {
                    Text("Saved verses & notes", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    val saved = allVerses.filter { it.key in bookmarks || it.key in highlights || notes.containsKey(it.key) }
                    if (saved.isEmpty()) Text("Tap any verse while reading to bookmark, highlight or add a note.", color = Color.Gray)
                    LazyColumn { items(saved) { ref ->
                        Column(Modifier.fillMaxWidth().clickable { selectedVerse = ref }.padding(vertical = 9.dp)) {
                            Text(ref.label, color = Gold, fontWeight = FontWeight.Bold); Text(ref.text, color = if (lightTheme) Navy else Color.White)
                            if (ref.key in bookmarks) Text("★ Bookmarked", color = Gold, fontSize = 11.sp)
                            if (ref.key in highlights) Text("Highlighted", color = Gold, fontSize = 11.sp)
                            notes[ref.key]?.let { Text("Note: $it", color = Color.Gray) }; Divider()
                        }
                    } }
                }
                "Prayer" -> {
                    Text("Prayer journal", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(prayerDraft, { prayerDraft = it }, Modifier.fillMaxWidth(), placeholder = { Text("Write a prayer or reflection...") }, minLines = 3)
                    Button(onClick = { if (prayerDraft.isNotBlank()) { prayers.add(0, prayerDraft.trim()); prayerDraft = ""; save() } }, modifier = Modifier.fillMaxWidth()) { Text("Save prayer") }
                    LazyColumn { items(prayers) { p -> Tile(p) {} } }
                }
                "More" -> {
                    Text("More tools", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Tile("Search every verse") { tab = "Search" }
                    Tile("30-day reading plan") { tab = "Plan" }
                    Tile("Appearance and font size") { tab = "Settings" }
                    Tile("Export backup") { exportBackup.launch("jb-bible-backup.json") }
                    Tile("Restore backup") { importBackup.launch(arrayOf("application/json", "text/*")) }
                    Tile("Share JB Bible") { share(VerseRef("JB Bible",1,1,"Discover the Bible with JB Bible.",translation)) }
                }
                "Search" -> {
                    Text("Search all scriptures", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(verseSearch, { verseSearch = it }, Modifier.fillMaxWidth(), placeholder = { Text("Enter a word or phrase") })
                    val results = if (verseSearch.length >= 2) allVerses.filter { it.text.contains(verseSearch,true) }.take(120) else emptyList()
                    Text("${results.size}${if (results.size == 120) "+" else ""} results", color = Color.Gray)
                    LazyColumn { items(results) { ref -> Column(Modifier.fillMaxWidth().clickable { selectedVerse = ref }.padding(vertical = 8.dp)) { Text(ref.label, color = Gold); Text(ref.text, color = if (lightTheme) Navy else Color.White); Divider() } } }
                }
                "Plan" -> {
                    Text("30-day Bible reading plan", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Mark each day complete as you read.", color = Color.Gray)
                    LazyColumn { items((1..30).toList()) { day ->
                        Row(Modifier.fillMaxWidth().clickable { if (day in doneDays) doneDays.remove(day) else doneDays.add(day); save() }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(day in doneDays, { checked -> if (checked) doneDays.add(day) else doneDays.remove(day); save() })
                            Text("Day $day • ${if (day <= 10) "Psalms" else if (day <= 20) "Proverbs" else "John"}", color = if (lightTheme) Navy else Color.White)
                        }
                    } }
                    Text("${doneDays.size}/30 days completed", color = Gold)
                }
                "Settings" -> {
                    Text("Appearance & reading", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Light theme", color = if (lightTheme) Navy else Color.White, modifier = Modifier.weight(1f)); Switch(lightTheme, { lightTheme = it; save() }) }
                    Text("Scripture font size: ${fontSize.toInt()} sp", color = if (lightTheme) Navy else Color.White)
                    Slider(value = fontSize, onValueChange = { fontSize = it }, onValueChangeFinished = { save() }, valueRange = 14f..28f)
                    Text("Your saved items and journal stay on this device.", color = Color.Gray)
                }
            }
        }
    }

    selectedVerse?.let { ref ->
        AlertDialog(onDismissRequest = { selectedVerse = null }, title = { Text(ref.label) }, text = { Column {
            Text(ref.text)
            notes[ref.key]?.let { Text("Your note: $it", color = Color.Gray) }
        } }, confirmButton = {
            TextButton(onClick = { if (ref.key in bookmarks) bookmarks.remove(ref.key) else bookmarks.add(ref.key); save() }) { Text(if (ref.key in bookmarks) "Remove bookmark" else "Bookmark") }
        }, dismissButton = {
            Row {
                TextButton(onClick = { if (ref.key in highlights) highlights.remove(ref.key) else highlights.add(ref.key); save(); selectedVerse = null }) { Text(if (ref.key in highlights) "Unhighlight" else "Highlight") }
                TextButton(onClick = { noteDraft = notes[ref.key] ?: ""; noteDialog = true }) { Text("Note") }
                TextButton(onClick = { share(ref); selectedVerse = null }) { Text("Share") }
            }
        })
    }
    if (noteDialog && selectedVerse != null) AlertDialog(onDismissRequest = { noteDialog = false }, title = { Text("Add a note") },
        text = { OutlinedTextField(noteDraft, { noteDraft = it }, placeholder = { Text("Write your note") }, minLines = 3) },
        confirmButton = { TextButton(onClick = { val key = selectedVerse!!.key; if (noteDraft.isBlank()) notes.remove(key) else notes[key] = noteDraft.trim(); save(); noteDialog = false; selectedVerse = null }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { noteDialog = false }) { Text("Cancel") } })
}

@Composable
fun Tile(label: String, onClick: () -> Unit) {
    Surface(color = Color(0xFF172640), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() }) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = Gold)
        }
    }
}
