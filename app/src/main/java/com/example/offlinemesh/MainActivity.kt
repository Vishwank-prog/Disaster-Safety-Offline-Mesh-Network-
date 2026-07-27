package com.example.offlinemesh

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val scope = MainScope()
    private lateinit var sosButton: MaterialButton

    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            // TODO: check perms and handle denial
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(androidx.constraintlayout.widget.ConstraintLayout(this).apply {
            id = android.R.id.content
        })

        sosButton = MaterialButton(this).apply {
            text = "SOS — Send"
            setOnClickListener { onSendSos() }
        }
        setContentView(sosButton)

        requestPermissions.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
                // Add BLUETOOTH permissions depending on Android version if you target them
            )
        )

        // Start the mesh foreground service that handles discovery/advertising
        startService(Intent(this, MeshService::class.java))
    }

    private fun onSendSos() {
        scope.launch {
            MeshService.instance?.let { service ->
                val loc = LocationHelper.getLastKnownLocation(this@MainActivity)
                val msg = com.example.offlinemesh.models.SosMessage.createSos(
                    lat = loc?.latitude,
                    lon = loc?.longitude,
                    text = "I am in danger. Please help."
                )
                service.broadcastSos(msg)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
