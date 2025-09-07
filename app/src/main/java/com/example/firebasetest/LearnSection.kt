package com.example.firebasetest

import kotlinx.coroutines.withContext
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.firebasetest.Playlist

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.database.*
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.io.encoding.Base64

data class Document(
    val title: String = "",
    val genre: String = "",
    val description: String = "",
    val fileBase64: String = "",
    val fileName: String = ""
)


// --- Main Composable ---
@Composable
fun LearnSection(apiKey: String) {
    val db = FirebaseDatabase.getInstance().getReference("playlists")
    var playlists by remember { mutableStateOf(listOf<Playlist>()) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var playlistVideos by remember { mutableStateOf(listOf<Video>()) }
    var currentVideoId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var documents by remember { mutableStateOf(listOf<Document>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Playlists") }
    val dbDocuments = FirebaseDatabase.getInstance().getReference("documents")

    // Fetch playlists from Firebase
    LaunchedEffect(Unit) {
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                playlists = snapshot.children.mapNotNull { it.getValue(Playlist::class.java) }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
        dbDocuments.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                documents = snapshot.children.mapNotNull { it.getValue(Document::class.java) }
            }

            override fun onCancelled(error: DatabaseError) {}
        })

    }
    Column(modifier = Modifier.fillMaxSize()) {

        // Dropdown to select Playlists or Documents
        var expanded by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(55.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { expanded = true },
                    modifier = Modifier.size(55.dp) // keeps icon clickable
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_filter),
                        contentDescription = "Filter",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Optional: search bar can go here next to filter
            OutlinedTextField(
                value = searchQuery,  // <-- use state here
                onValueChange = { searchQuery = it },  // <-- update state on typing
                placeholder = { Text("Search") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                singleLine = true
            )


            // Dropdown anchored to the Box
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Playlists") },
                    onClick = {
                        selectedTab = "Playlists"
                        expanded = false
                        selectedPlaylist = null
                    }
                )
                DropdownMenuItem(
                    text = { Text("Documents") },
                    onClick = {
                        selectedTab = "Documents"
                        expanded = false
                    }
                )
            }
        }
        val filteredPlaylists = playlists.filter {
            it.title.contains(searchQuery, ignoreCase = true)
        }

        val filteredDocuments = documents.filter { doc ->
            doc.title.contains(searchQuery, ignoreCase = true) ||
                    doc.genre.contains(searchQuery, ignoreCase = true) ||
                    doc.description.contains(searchQuery, ignoreCase = true)
        }


        Spacer(modifier = Modifier.height(8.dp))

        if (selectedTab == "Playlists") {
            if (selectedPlaylist == null) {
                // Show Playlist Grid
                // Show Playlist Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredPlaylists) { playlist ->
                        PlaylistCard(playlist, apiKey) {
                            selectedPlaylist = playlist
                        }
                    }
                }

            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    currentVideoId?.let { videoId ->
                        YoutubeNormalPlayer(videoId = videoId)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(playlistVideos) { video ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { currentVideoId = video.videoId }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(video.thumbnailUrl),
                                    contentDescription = video.title,
                                    modifier = Modifier
                                        .size(120.dp)
                                        .padding(end = 8.dp)
                                )
                                Text(text = video.title ?: "No Title", fontSize = 16.sp)
                            }
                            Divider()
                        }
                    }

                    LaunchedEffect(selectedPlaylist) {
                        selectedPlaylist?.url?.let { url ->
                            playlistVideos = fetchPlaylistVideosWithThumbnails(url, apiKey)
                            if (playlistVideos.isNotEmpty())
                                currentVideoId = playlistVideos.first().videoId
                        }
                    }
                }
            }
        } else {
            // --- Show Only Documents List ---
            // Show Documents List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredDocuments) { doc ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openDocument(context, doc) },
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Title: ${doc.title}", fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Genre: ${doc.genre}", fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Description: ${doc.description}", fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "File Name: ${doc.fileName}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

        }
    }
}

// --- Playlist Card ---
@Composable
fun PlaylistCard(playlist: Playlist, apiKey: String, onClick: () -> Unit) {
    var thumbnailUrl by remember { mutableStateOf("") }

    // Fetch first video thumbnail
    LaunchedEffect(playlist.url) {
        if (playlist.url.isNotEmpty()) {
            thumbnailUrl = fetchFirstVideoThumbnail(playlist.url, apiKey)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column {
            if (thumbnailUrl.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(thumbnailUrl),
                    contentDescription = playlist.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Loading thumbnail...")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playlist.title,
                fontSize = 20.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

// --- YouTube Player Composable ---
@Composable
fun YoutubeNormalPlayer(videoId: String) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<YouTubePlayer?>(null) }

    AndroidView(factory = {
        YouTubePlayerView(context).apply {
            addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                override fun onReady(youTubePlayer: YouTubePlayer) {
                    player = youTubePlayer
                    youTubePlayer.loadVideo(videoId, 0f)
                }
            })
        }
    }, update = {
        player?.loadVideo(videoId, 0f)
    }, modifier = Modifier
        .fillMaxWidth()
        .height(240.dp))
}

// --- Data Classes ---
data class Video(val videoId: String, val title: String?, val thumbnailUrl: String)

// --- YouTube API Helpers ---
suspend fun fetchPlaylistVideosWithThumbnails(playlistUrl: String, apiKey: String): List<Video> {
    return withContext(Dispatchers.IO) {
        val videos = mutableListOf<Video>()
        try {
            val playlistId = playlistUrl.substringAfter("list=").substringBefore("&")
            val client = OkHttpClient()
            var nextPageToken: String? = null
            do {
                val url =
                    "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet&playlistId=$playlistId&maxResults=50&pageToken=${nextPageToken ?: ""}&key=$apiKey"
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: break
                val json = JSONObject(body)
                val items = json.getJSONArray("items")
                for (i in 0 until items.length()) {
                    val snippet = items.getJSONObject(i).getJSONObject("snippet")
                    val videoId = snippet.getJSONObject("resourceId").getString("videoId")
                    val title = snippet.getString("title")
                    val thumbnailUrl = snippet.getJSONObject("thumbnails")
                        .getJSONObject("high")
                        .getString("url")
                    videos.add(Video(videoId, title, thumbnailUrl))
                }
                nextPageToken = json.optString("nextPageToken", null)
            } while (!nextPageToken.isNullOrEmpty())
        } catch (e: Exception) {
            e.printStackTrace()
        }
        videos
    }
}

suspend fun fetchFirstVideoThumbnail(playlistUrl: String, apiKey: String): String {
    return withContext(Dispatchers.IO) {
        try {
            // Extract playlist ID from URL
            val playlistId = playlistUrl.substringAfter("list=").substringBefore("&")
            val client = OkHttpClient()

            // YouTube Data API request to get the first video in playlist
            val url =
                "https://www.googleapis.com/youtube/v3/playlistItems?" +
                        "part=snippet&playlistId=$playlistId&maxResults=1&key=$apiKey"

            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext ""

            val json = JSONObject(body)
            val items = json.getJSONArray("items")
            if (items.length() == 0) return@withContext ""

            val snippet = items.getJSONObject(0).getJSONObject("snippet")
            val videoId = snippet.getJSONObject("resourceId").getString("videoId")

            // Construct thumbnail URL
            return@withContext "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext ""
        }
    }
}
@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
fun openDocument(context: Context, doc: Document) {
    try {
        // Decode Base64 to bytes
        val fileBytes = android.util.Base64.decode(doc.fileBase64, android.util.Base64.DEFAULT)

        // Create temp file
        val tempFile = File(context.cacheDir, doc.fileName)
        FileOutputStream(tempFile).use { it.write(fileBytes) }

        // Get URI using FileProvider
        val uri: Uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".provider",
            tempFile
        )

        // Open intent
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Failed to open document", Toast.LENGTH_SHORT).show()
    }
}
