package com.example.shortvideoapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage

data class VideoPost(
    val id: Int,
    val author: String,
    val handle: String,
    val caption: String,
    val videoUrl: String,
    val thumbnailUrl: String,
    var likes: Int,
    var liked: Boolean = false,
    var following: Boolean = false,
    val comments: MutableList<String> = mutableListOf(
        "Это круто!",
        "Смотри снова",
        "Добавь продолжение"
    )
)

object DemoData {
    val posts = mutableStateListOf(
        VideoPost(
            1, "Alex Morgan", "@alexm", "Город просыпается",
            "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny.mp4",
            "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=900",
            12840
        ),
        VideoPost(
            2, "Maya Studio", "@mayastudio", "Минимализм в кадре",
            "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny.mp4",
            "https://images.unsplash.com/photo-1497366754035-f200968a6e72?w=900",
            8321
        ),
        VideoPost(
            3, "Road Trip", "@roadtrip", "Дорога без конца",
            "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny.mp4",
            "https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?w=900",
            24190
        )
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFFF2D55),
                    background = Color(0xFF090909),
                    surface = Color(0xFF171717)
                )
            ) {
                ShortVideoApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortVideoApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPostId by remember { mutableIntStateOf(DemoData.posts.first().id) }
    var commentsOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            DemoData.posts.add(
                0,
                VideoPost(
                    id = 1000 + DemoData.posts.size,
                    author = "Вы",
                    handle = "@you",
                    caption = "Мое новое видео",
                    videoUrl = it.toString(),
                    thumbnailUrl = "",
                    likes = 0
                )
            )
            selectedTab = 0
        }
    }

    Scaffold(
        containerColor = Color.Black,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF111111)) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Лента") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Search, null) },
                    label = { Text("Поиск") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    icon = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                null,
                                tint = Color.Black,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    },
                    label = {}
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("Профиль") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> FeedScreen(
                    onComments = { id ->
                        selectedPostId = id
                        commentsOpen = true
                    }
                )
                1 -> SearchScreen()
                2 -> ProfileScreen()
            }
        }
    }

    if (commentsOpen) {
        ModalBottomSheet(
            onDismissRequest = { commentsOpen = false },
            sheetState = sheetState,
            containerColor = Color(0xFF181818)
        ) {
            CommentsSheet(
                post = DemoData.posts.first { it.id == selectedPostId },
                onClose = { commentsOpen = false }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeedScreen(onComments: (Int) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { DemoData.posts.size })
    VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
        val post = DemoData.posts[page]
        VideoPostScreen(post = post, onComments = onComments)
    }
}

@Composable
fun VideoPostScreen(post: VideoPost, onComments: (Int) -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember(post.id) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(post.videoUrl))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(post.id) {
        onDispose { exoPlayer.release() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (post.thumbnailUrl.isNotEmpty()) {
            AsyncImage(
                model = post.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    player = exoPlayer
                    useController = false
                    setKeepContentOnPlayerReset(true)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.12f))
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Подписки", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(24.dp))
            Text("Для вас", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 96.dp, bottom = 28.dp)
        ) {
            Text(post.handle, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(post.caption, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDDDDDD),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Person, null, tint = Color(0xFF555555), modifier = Modifier.padding(10.dp))
                }
                if (!post.following) {
                    IconButton(
                        onClick = { post.following = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 8.dp)
                            .size(24.dp)
                            .background(Color(0xFFFF2D55), CircleShape)
                    ) {
                        Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            ActionButton(
                icon = if (post.liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                text = formatCount(post.likes),
                tint = if (post.liked) Color(0xFFFF2D55) else Color.White
            ) { post.liked = !post.liked; post.likes += if (post.liked) 1 else -1 }
            Spacer(Modifier.height(18.dp))
            ActionButton(Icons.Default.ChatBubbleOutline, "${post.comments.size}", Color.White) {
                onComments(post.id)
            }
            Spacer(Modifier.height(18.dp))
            ActionButton(Icons.Default.Share, "Поделиться", Color.White) {}
        }
    }
}

@Composable
fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(34.dp))
        }
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
fun SearchScreen() {
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        if (query.isBlank()) DemoData.posts
        else DemoData.posts.filter {
            it.author.contains(query, true) ||
                it.handle.contains(query, true) ||
                it.caption.contains(query, true)
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).padding(16.dp)) {
        Text("Поиск", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            placeholder = { Text("Пользователи или видео") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            singleLine = true
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results) { post ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF171717))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = post.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(post.author, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(post.handle, color = Color(0xFFAAAAAA), fontSize = 13.sp)
                        Text(post.caption, color = Color.White, fontSize = 13.sp)
                    }
                    IconButton(onClick = { post.following = !post.following }) {
                        Icon(
                            if (post.following) Icons.Default.Check else Icons.Default.PersonAdd,
                            null,
                            tint = if (post.following) Color(0xFFAAAAAA) else Color(0xFFFF2D55)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen() {
    var following by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Surface(shape = CircleShape, color = Color(0xFF333333), modifier = Modifier.size(96.dp)) {
            Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.padding(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("@you", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            ProfileStat("${DemoData.posts.size}", "Видео")
            ProfileStat("18", "Подписчики")
            ProfileStat("42", "Подписки")
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { following = !following },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (following) Color(0xFF333333) else Color(0xFFFF2D55)
            )
        ) {
            Text(if (following) "Подписаны" else "Редактировать профиль")
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Icon(Icons.Default.GridView, null, tint = Color.White)
            Icon(Icons.Default.FavoriteBorder, null, tint = Color(0xFF777777))
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val chunks = DemoData.posts.chunked(3)
            items(chunks) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEach { post ->
                        AsyncImage(
                            model = post.thumbnailUrl.ifEmpty { null },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.72f)
                                .background(Color(0xFF222222))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, color = Color(0xFFAAAAAA), fontSize = 12.sp)
    }
}

@Composable
fun CommentsSheet(post: VideoPost, onClose: () -> Unit) {
    var comment by remember { mutableStateOf("") }
    Column(Modifier.fillMaxHeight(0.72f).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${post.comments.size} комментариев", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(post.comments) { text ->
                Row(verticalAlignment = Alignment.Top) {
                    Surface(shape = CircleShape, color = Color(0xFF555555), modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.padding(8.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("@viewer", color = Color(0xFFAAAAAA), fontSize = 12.sp)
                        Text(text, color = Color.White)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Комментарий") },
                shape = RoundedCornerShape(24.dp),
                singleLine = true
            )
            IconButton(
                onClick = {
                    if (comment.isNotBlank()) {
                        post.comments.add(comment.trim())
                        comment = ""
                    }
                }
            ) {
                Icon(Icons.Default.Send, null, tint = Color(0xFFFF2D55))
            }
        }
    }
}

private fun formatCount(value: Int): String =
    when {
        value >= 1_000_000 -> "${value / 1_000_000}.${(value % 1_000_000) / 100_000}M"
        value >= 1_000 -> "${value / 1_000}.${(value % 1_000) / 100}K"
        else -> value.toString()
    }
