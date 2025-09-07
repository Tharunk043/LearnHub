package com.example.firebasetest

data class Playlist(
    val id: String = "",
    val title: String = "",
    val genre: String = "",
    val url: String = "",
    val thumbnailUrl: String = "",
    var videoIds: List<String> = listOf() // will hold all video IDs of the playlist
)
