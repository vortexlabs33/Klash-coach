package com.klashworld.coach

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.klashworld.coach.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var overlayManager: OverlayManager
    private lateinit var voiceCoach: VoiceCoach
    private lateinit var apiClient: TacticalApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        overlayManager = OverlayManager(this)
        voiceCoach = VoiceCoach(this)
        apiClient = TacticalApiClient(this)

        CoachController.attach(this, overlayManager, voiceCoach)
        if (apiClient.hasApiKey()) {
            CoachController.attachApiClient(apiClient)
        }

        val providers = ApiProvider.entries.map { it.label }
        binding.spProvider.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            providers
        )
        binding.spProvider.setSelection(
            ApiProvider.entries.indexOf(apiClient.getProvider()).coerceAtLeast(0)
        )
        binding.etApiKey.setText(apiClient.getApiKey())

        binding.btnSaveApiKey.setOnClickListener {
            val selectedProvider = ApiProvider.entries[binding.spProvider.selectedItemPosition]
            val key = binding.etApiKey.text.toString().trim()
            if (key.isEmpty()) {
                binding.tvStatus.text = "Status: Enter an API key first"
                return@setOnClickListener
            }
            apiClient.saveConfig(selectedProvider, key)
            CoachController.attachApiClient(apiClient)
            binding.tvStatus.text = "Status: AI key saved (${selectedProvider.label})"
        }

        binding.btnOverlayPerm.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        binding.btnAccessibilityPerm.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnStartCapture.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                overlayManager.show(this)
                startForegroundService(Intent(this, ScreenCaptureEngine::class.java))
                CoachController.onVolumeComboTriggered(this)
            } else {
                binding.tvStatus.text = "Status: Grant overlay permission first"
            }
        }

        binding.btnTogglePause.setOnClickListener {
            if (CoachController.status.value == CoachStatus.PAUSED) CoachController.resume()
            else CoachController.pause()
        }

        binding.btnStopAll.setOnClickListener {
            stopService(Intent(this, ScreenCaptureEngine::class.java))
            overlayManager.hide()
            CoachController.stop("Stopped from app.")
            binding.tvStatus.text = "Status: STOPPED"
        }

        binding.switchTts.setOnCheckedChangeListener { _, isChecked ->
            CoachController.setTtsEnabled(isChecked)
        }
    }

    override fun onDestroy() {
        voiceCoach.shutdown()
        super.onDestroy()
    }
}
