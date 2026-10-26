package com.fjb.ghostpace

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.fjb.ghostpace.audio.MusicPlayerManager
import com.fjb.ghostpace.data.repository.WorkoutRepository
import com.fjb.ghostpace.ui.GhostPaceApp
import com.fjb.ghostpace.ui.theme.GhostPaceTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: WorkoutRepository
    private lateinit var musicManager: MusicPlayerManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (locationGranted) {
            // Permissions ready for tracking
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = WorkoutRepository(applicationContext)
        musicManager = MusicPlayerManager(applicationContext)

        requestNeededPermissions()

        setContent {
            GhostPaceTheme {
                GhostPaceApp(
                    repository = repository,
                    musicManager = musicManager
                )
            }
        }
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val toRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (toRequest.isNotEmpty()) {
            permissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        musicManager.release()
    }
}
