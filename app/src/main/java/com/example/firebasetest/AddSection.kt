package com.example.firebasetest

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.database.FirebaseDatabase
import java.io.InputStream
import java.util.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSection() {
    val context = LocalContext.current
    val playlistsRef = FirebaseDatabase.getInstance().getReference("playlists")
    val documentsRef = FirebaseDatabase.getInstance().getReference("documents")

    var selectedOption by remember { mutableStateOf("Playlist") }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }

    // File picker launcher
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        selectedFileUri = uri
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Add Data") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(20.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Radio Buttons
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedOption == "Playlist",
                    onClick = { selectedOption = "Playlist" }
                )
                Text("Playlist", modifier = Modifier.padding(end = 16.dp))

                RadioButton(
                    selected = selectedOption == "Document",
                    onClick = { selectedOption = "Document" }
                )
                Text("Document")
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedOption == "Playlist") {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Playlist Genre") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = playlistUrl,
                    onValueChange = { playlistUrl = it },
                    label = { Text("YouTube Playlist URL") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Upload button
                Button(
                    onClick = { launcher.launch("*/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedFileUri?.lastPathSegment ?: "Upload Document")
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Document Genre") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (isSaving) return@Button
                    if (title.isBlank() || genre.isBlank() ||
                        (selectedOption == "Playlist" && playlistUrl.isBlank()) ||
                        (selectedOption == "Document" && (description.isBlank() || selectedFileUri == null))
                    ) {
                        Toast.makeText(context, "Fill all fields / select a file", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSaving = true

                    if (selectedOption == "Playlist") {
                        val playlistId = UUID.randomUUID().toString()
                        val playlist = Playlist(
                            id = playlistId,
                            title = title,
                            genre = genre,
                            url = playlistUrl,
                            thumbnailUrl = ""
                        )
                        playlistsRef.child(playlistId)
                            .setValue(playlist)
                            .addOnSuccessListener {
                                Toast.makeText(context, "✅ Playlist saved!", Toast.LENGTH_SHORT).show()
                                title = ""
                                genre = ""
                                playlistUrl = ""
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                            .addOnCompleteListener { isSaving = false }
                    } else {
                        val fileUri = selectedFileUri!!
                        val base64String = uriToBase64(context, fileUri)
                        if (base64String == null) {
                            Toast.makeText(context, "❌ Failed to read file", Toast.LENGTH_SHORT).show()
                            isSaving = false
                            return@Button
                        }

                        val documentId = UUID.randomUUID().toString()
                        val documentData = mapOf(
                            "title" to title,
                            "genre" to genre,
                            "description" to description,
                            "fileBase64" to base64String,
                            "fileName" to fileUri.lastPathSegment
                        )

                        documentsRef.child(documentId)
                            .setValue(documentData)
                            .addOnSuccessListener {
                                Toast.makeText(context, "✅ Document saved!", Toast.LENGTH_SHORT).show()
                                title = ""
                                genre = ""
                                description = ""
                                selectedFileUri = null
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "❌ DB Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                            .addOnCompleteListener { isSaving = false }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        }
    }
}

// Helper: Convert Uri content to Base64
fun uriToBase64(context: Context, uri: Uri): String? {
    return try {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val bytes = inputStream?.readBytes()
        inputStream?.close()
        if (bytes != null) Base64.encodeToString(bytes, Base64.DEFAULT) else null
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
