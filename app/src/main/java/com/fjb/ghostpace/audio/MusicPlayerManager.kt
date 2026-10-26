package com.fjb.ghostpace.audio

import android.content.ContentUris
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioTrackItem(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri
)

class MusicPlayerManager(private val context: Context) {

    private val metronome = CadenceMetronome()
    private var mediaPlayer: MediaPlayer? = null

    private val _songs = MutableStateFlow<List<AudioTrackItem>>(emptyList())
    val songs: StateFlow<List<AudioTrackItem>> = _songs.asStateFlow()

    private val _currentTrackIndex = MutableStateFlow(-1)
    val currentTrackIndex: StateFlow<Int> = _currentTrackIndex.asStateFlow()

    private val _isPlayingMusic = MutableStateFlow(false)
    val isPlayingMusic: StateFlow<Boolean> = _isPlayingMusic.asStateFlow()

    private val _currentTitle = MutableStateFlow("Pista Neón Motivacional")
    val currentTitle: StateFlow<String> = _currentTitle.asStateFlow()

    private val _isMetronomeEnabled = MutableStateFlow(false)
    val isMetronomeEnabled: StateFlow<Boolean> = _isMetronomeEnabled.asStateFlow()

    private val _cadenceBpm = MutableStateFlow(170)
    val cadenceBpm: StateFlow<Int> = _cadenceBpm.asStateFlow()

    init {
        loadDeviceSongs()
    }

    fun loadDeviceSongs() {
        val songList = mutableListOf<AudioTrackItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        try {
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val title = it.getString(titleCol) ?: "Pista Desconocida"
                    val artist = it.getString(artistCol) ?: "Artista"
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    songList.add(AudioTrackItem(id, title, artist, uri))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        _songs.value = songList
    }

    fun playTrack(index: Int) {
        val list = _songs.value
        if (index !in list.indices) return

        _currentTrackIndex.value = index
        val track = list[index]
        _currentTitle.value = "${track.title} - ${track.artist}"

        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, track.uri)
                prepare()
                start()
                setOnCompletionListener {
                    nextTrack()
                }
            }
            _isPlayingMusic.value = true
        } catch (e: Exception) {
            e.printStackTrace()
            _isPlayingMusic.value = false
        }
    }

    fun togglePlayPause() {
        if (_songs.value.isEmpty()) {
            // Virtual motivator mode if device has no local mp3 files
            val newState = !_isPlayingMusic.value
            _isPlayingMusic.value = newState
            _currentTitle.value = if (newState) "GhostBeat: Sintetizador 170 BPM Activo" else "Música Pausada"
            return
        }

        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                _isPlayingMusic.value = false
            } else {
                player.start()
                _isPlayingMusic.value = true
            }
        } ?: run {
            if (_songs.value.isNotEmpty()) {
                playTrack(0)
            }
        }
    }

    fun nextTrack() {
        val list = _songs.value
        if (list.isEmpty()) return
        val next = (_currentTrackIndex.value + 1) % list.size
        playTrack(next)
    }

    fun prevTrack() {
        val list = _songs.value
        if (list.isEmpty()) return
        val prev = if (_currentTrackIndex.value - 1 < 0) list.size - 1 else _currentTrackIndex.value - 1
        playTrack(prev)
    }

    fun setCadenceBpm(bpm: Int) {
        _cadenceBpm.value = bpm.coerceIn(140, 200)
        if (_isMetronomeEnabled.value) {
            metronome.start(_cadenceBpm.value)
        }
    }

    fun toggleMetronome() {
        val newState = !_isMetronomeEnabled.value
        _isMetronomeEnabled.value = newState
        if (newState) {
            metronome.start(_cadenceBpm.value)
        } else {
            metronome.stop()
        }
    }

    fun release() {
        metronome.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        _isPlayingMusic.value = false
        _isMetronomeEnabled.value = false
    }
}
