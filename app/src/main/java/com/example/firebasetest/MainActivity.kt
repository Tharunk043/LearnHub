@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.firebasetest
import com.example.firebasetest.Playlist
import com.example.firebasetest.LearnSection

import android.graphics.BitmapFactory
import android.util.Base64

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.text.format.DateFormat
import java.util.Date


import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await


data class UserProfile(
    val username: String = "",
    val profileImageUrl: String = ""
)
data class Message(
    val senderId: String = "",
    val senderName: String = "",
    val senderImage: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
class MainActivity : ComponentActivity() {
    private val auth = FirebaseAuth.getInstance()
    private var showSplash by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            if (showSplash) {
                ModernSplashScreen {
                    showSplash = false
                }
            } else {
                var isLoggedIn by remember { mutableStateOf(auth.currentUser != null) }
                // Use nullable Boolean to handle "loading" state
                var hasProfile by remember { mutableStateOf<Boolean?>(null) }

                // Check profile after login or registration
                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) {
                        val uid = auth.currentUser?.uid ?: return@LaunchedEffect
                        val snapshot = FirebaseDatabase.getInstance()
                            .getReference("users")
                            .child(uid)
                            .get()
                            .await() // requires kotlinx-coroutines-play-services
                        hasProfile = snapshot.exists()
                    } else {
                        hasProfile = null
                    }
                }

                when {
                    !isLoggedIn -> LoginScreen(
                        onLoginSuccess = { isLoggedIn = true },
                        onRegisterSuccess = { isLoggedIn = true }
                    )
                    hasProfile == false -> ProfileSetupScreen { hasProfile = true }
                    hasProfile == true -> ChatHomeScreen(onLogout = {
                        auth.signOut()
                        isLoggedIn = false
                        hasProfile = null})
                    else -> {
                        // Optional: Loading spinner while checking profile
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModernSplashScreen(onTimeout: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()

    // Rotation animation
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    // Scale animation (bouncing effect)
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "App Logo",
            modifier = Modifier
                .size(150.dp)
                .graphicsLayer(
                    rotationZ = rotation,
                    scaleX = scale,
                    scaleY = scale
                )
        )
    }

    // Navigate after a delay
    LaunchedEffect(Unit) {
        delay(3000) // Show splash for 3 seconds
        onTimeout()
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isLoginMode by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isLoginMode) "Login" else "Register",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(visible = isLoginMode) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(60.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    AnimatedVisibility(visible = !isLoginMode) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(60.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            isLoading = true
                            if (isLoginMode) {
                                auth.signInWithEmailAndPassword(email, password)
                                    .addOnSuccessListener {
                                        isLoading = false
                                        onLoginSuccess()
                                    }
                                    .addOnFailureListener { exception ->
                                        isLoading = false
                                        val message = when (exception) {
                                            is FirebaseAuthInvalidUserException,
                                            is FirebaseAuthInvalidCredentialsException -> "Invalid credentials"
                                            else -> "Login failed: ${exception.message}"
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                            } else {
                                auth.createUserWithEmailAndPassword(email, password)
                                    .addOnSuccessListener {
                                        isLoading = false
                                        onRegisterSuccess()
                                    }
                                    .addOnFailureListener {
                                        isLoading = false
                                        Toast.makeText(
                                            context,
                                            "Register failed: ${it.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Please wait…")
                        } else {
                            Text(if (isLoginMode) "Login" else "Register")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(onClick = { isLoginMode = !isLoginMode }) {
                        Text(
                            if (isLoginMode)
                                "Don't have an account? Register"
                            else
                                "Already have an account? Login"
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun ProfileSetupScreen(onProfileSaved: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val userId = auth.currentUser?.uid ?: return
    val context = LocalContext.current

    var username by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        imageUri = uri
        uri?.let { Toast.makeText(context, "Image selected", Toast.LENGTH_SHORT).show() }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Setup Profile") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(20.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (imageUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(imageUri),
                    contentDescription = "Profile",
                    modifier = Modifier.size(120.dp).clip(CircleShape)
                )
            } else {
                Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(120.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { imagePickerLauncher.launch("image/*") }) { Text("Choose Picture") }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = username, onValueChange = { username = it },
                label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = {
                if (username.isBlank()) {
                    Toast.makeText(context, "Enter a username", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (imageUri == null) {
                    Toast.makeText(context, "Pick a profile image", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (isUploading) return@Button
                isUploading = true

                try {
                    // Convert image to Base64
                    val inputStream = context.contentResolver.openInputStream(imageUri!!)!!
                    val bytes = inputStream.readBytes()
                    val base64Image = android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT)

                    // Save profile to Realtime Database
                    val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)
                    val profile = UserProfile(username, base64Image)
                    userRef.setValue(profile)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Profile saved", Toast.LENGTH_SHORT).show()
                            onProfileSaved()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "DB save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                        .addOnCompleteListener { isUploading = false }

                } catch (e: Exception) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    isUploading = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isUploading) "Uploading..." else "Save Profile")
            }
        }
    }
}


@Composable
fun ChatHomeScreen(onLogout: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val uid = auth.currentUser?.uid ?: return
    val db = FirebaseDatabase.getInstance().getReference("chat_messages")
    val usersRef = FirebaseDatabase.getInstance().getReference("users")
    val context = LocalContext.current

    var messages by remember { mutableStateOf(listOf<Message>()) }
    var newMessage by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Learn", "Add", "Discuss")

    // Fetch chat messages
    DisposableEffect(uid) {
        if (uid.isNotEmpty()) {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<Message>()
                    for (child in snapshot.children) {
                        child.getValue(Message::class.java)?.let { list.add(it) }
                    }
                    messages = list
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(context, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }

            db.addValueEventListener(listener)

            onDispose {
                db.removeEventListener(listener) // cleanup when composable leaves composition
            }
        } else {
            onDispose { /* nothing to cleanup if uid is empty */ }
        }
    }



    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Circular profile image
                        val userProfileUrl = remember { mutableStateOf("") }
                        val userName = remember { mutableStateOf("Guest") }
                        val bitmapProfile = remember { mutableStateOf<android.graphics.Bitmap?>(null) }

                        LaunchedEffect(Unit) {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@LaunchedEffect
                            FirebaseDatabase.getInstance().getReference("users").child(uid)
                                .get().addOnSuccessListener { snap ->
                                    snap.getValue(UserProfile::class.java)?.let { profile ->
                                        userName.value = profile.username
                                        if (profile.profileImageUrl.isNotEmpty()) {
                                            // Decode Base64 to bitmap
                                            val bytes = android.util.Base64.decode(profile.profileImageUrl, android.util.Base64.DEFAULT)
                                            bitmapProfile.value = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        }
                                    }
                                }
                        }

                        if (bitmapProfile.value != null) {
                            Image(
                                bitmap = bitmapProfile.value!!.asImageBitmap(),
                                contentDescription = "Profile",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = "Profile",
                                modifier = Modifier.size(50.dp)
                            )
                        }

                        // Fetch user profile from DB
                        LaunchedEffect(Unit) {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@LaunchedEffect
                            FirebaseDatabase.getInstance().getReference("users").child(uid)
                                .get().addOnSuccessListener { snap ->
                                    snap.getValue(UserProfile::class.java)?.let { profile ->
                                        userName.value = profile.username
                                        userProfileUrl.value = profile.profileImageUrl
                                    }
                                }
                        }

                        if (userProfileUrl.value.isNotEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(userProfileUrl.value),
                                contentDescription = "Profile",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = "Profile",
                                modifier = Modifier.size(50.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Display user name
                        Text(
                            text ="Hello! "+ userName.value,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        FirebaseAuth.getInstance().signOut()
                        Toast.makeText(context, "Logout successful", Toast.LENGTH_SHORT).show()
                        onLogout()
                    }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Sign Out")
                    }
                }

            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    if (index == 1) {
                        // Special "Add" button (big circle with color)
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(title) },
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(75.dp) // bigger circle
                                        .clip(CircleShape)
                                        .background(Color(0xFF6200EE)), // purple background, change if you want
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_add),
                                        contentDescription = "Add",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp) // icon size inside circle
                                    )
                                }
                            }
                        )
                    } else {
                        // Normal icons
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(title) },
                            icon = {
                                Icon(
                                    painter = painterResource(
                                        id = if (index == 0) R.drawable.ic_learn else R.drawable.ic_discuss
                                    ),
                                    contentDescription = title,
                                    modifier = Modifier.size(28.dp) // normal icon size
                                )
                            }
                        )
                    }
                }
            }
        }


    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (selectedTab) {

                0 -> {
                    // Call LearnSection directly; it will handle fetching playlists and showing the player internally
                    LearnSection(apiKey = "AIzaSyBMPJc5I1UYnP9V7Vjo6uL9m_b_sdqooec")
                }

                1 -> {
                    // Add screen placeholder
                    AddSection()
                }

                2 -> {
                    // Discuss (chat) screen
                        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                        DynamicChatScreen(uid = uid)

                }
            }
        }
    }
}
@Composable
fun DynamicChatScreen(uid: String) {
    val db = FirebaseDatabase.getInstance().getReference("chat_messages")
    val usersRef = FirebaseDatabase.getInstance().getReference("users")

    var messages by remember { mutableStateOf(listOf<Message>()) }
    var newMessage by remember { mutableStateOf("") }
    val context = LocalContext.current

    // ✅ Fetch messages in real-time
    DisposableEffect(Unit) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Message>()
                for (child in snapshot.children) {
                    child.getValue(Message::class.java)?.let { list.add(it) }
                }
                // ✅ Only sort locally, do not update DB
                messages = list.sortedBy { it.timestamp }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }
        db.addValueEventListener(listener)
        onDispose { db.removeEventListener(listener) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discussion Room") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // ✅ Chat messages
            LazyColumn(
                modifier = Modifier.weight(1f),
                reverseLayout = false
            ) {
                items(messages) { msg ->
                    ChatBubble(message = msg, isOwnMessage = msg.senderId == uid)
                }
            }

            // ✅ Input area with styled send button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMessage,
                    onValueChange = { newMessage = it },
                    placeholder = { Text("Type a message...") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        if (newMessage.isNotBlank()) {
                            usersRef.child(uid).get().addOnSuccessListener { snap ->
                                val user = snap.getValue(UserProfile::class.java)
                                val message = Message(
                                    senderId = uid,
                                    senderName = user?.username ?: "Unknown",
                                    senderImage = user?.profileImageUrl ?: "",
                                    text = newMessage,
                                    timestamp = System.currentTimeMillis()
                                )
                                db.push().setValue(message) // ✅ add only, no overwrite
                                newMessage = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .size(56.dp) // 🔥 Bigger button
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_send),
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp) // 🔥 Bigger icon inside
                    )
                }
            }
        }
    }
}



@Composable
fun ChatBubble(message: Message, isOwnMessage: Boolean) {
    val bubbleColor = if (isOwnMessage) MaterialTheme.colorScheme.primary else Color(0xFFEAEAEA)
    val textColor = if (isOwnMessage) Color.White else Color.Black
    val formattedTime = DateFormat.format("hh:mm a", message.timestamp).toString()

    // ✅ Decode Base64 profile image
    val imageBitmap = remember(message.senderImage) {
        try {
            if (message.senderImage.isNotEmpty()) {
                val imageBytes = Base64.decode(message.senderImage, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)?.asImageBitmap()
            } else null
        } catch (e: Exception) {
            null
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        // ✅ Profile image on LEFT for others
        if (!isOwnMessage) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.person),
                    contentDescription = "Default Profile",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        // ✅ Chat bubble content
        Column(
            modifier = Modifier
                .padding(6.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(bubbleColor)
                .padding(10.dp)
        ) {
            if (!isOwnMessage) {
                Text(
                    message.senderName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }
            Text(message.text, color = textColor, fontSize = 15.sp)
            Text(
                formattedTime,
                fontSize = 10.sp,
                color = if (isOwnMessage) Color.White.copy(0.7f) else Color.Gray,
                modifier = Modifier.align(Alignment.End)
            )
        }

        // ✅ Profile image on RIGHT for own messages
        if (isOwnMessage) {
            Spacer(modifier = Modifier.width(6.dp))
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.person),
                    contentDescription = "Default Profile",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

