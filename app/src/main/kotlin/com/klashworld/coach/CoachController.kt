package com.klashworld.coach

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object CoachController {
    private val _status = MutableStateFlow(CoachStatus.STOPPED)
    val status: StateFlow<CoachStatus> = _status

    private val _screen = MutableStateFlow(ScreenType.UNKNOWN)
    val screen: StateFlow<ScreenType> = _screen

    private val _message = MutableStateFlow(
        CoachMessage(
            title = "KLASH COACH",
            body = "Ready. Open your lineup or press Volume Up + Down.",
            source = DataSource.UNKNOWN,
            speak = false
        )
    )
    val message: StateFlow<CoachMessage> = _message

    private var ttsEnabled: Boolean = true
    private var voiceCoach: VoiceCoach? = null
    private var overlayManager: OverlayManager? = null
    private var apiClient: TacticalApiClient? = null
    private val coachScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var lastDirectiveAtMs: Long = 0L
    private val cooldownMs: Long = 8_000L

    fun attach(context: Context, overlay: OverlayManager, voice: VoiceCoach) {
        overlayManager = overlay
        voiceCoach = voice
        voice.setEnabled(ttsEnabled)
        setStatus(CoachStatus.ACTIVE)
    }

    fun attachApiClient(client: TacticalApiClient) {
        apiClient = client
    }

    fun setTtsEnabled(enabled: Boolean) {
        ttsEnabled = enabled
        voiceCoach?.setEnabled(enabled)
    }

    fun onVolumeComboTriggered(context: Context) {
        when (_status.value) {
            CoachStatus.STOPPED -> {
                overlayManager?.show(context)
                setStatus(CoachStatus.ACTIVE)
                pushMessage(
                    CoachMessage(
                        title = "Activated",
                        body = "KLASH COACH MINI is active. Open your squad lineup.",
                        source = DataSource.UNKNOWN
                    )
                )
            }
            CoachStatus.PAUSED -> resume()
            else -> pause()
        }
    }

    fun pause() {
        setStatus(CoachStatus.PAUSED)
        pushMessage(CoachMessage("Paused", "Observation paused.", speak = false))
    }

    fun resume() {
        setStatus(CoachStatus.WATCHING)
        pushMessage(CoachMessage("Resumed", "Watching screen again.", speak = false))
    }

    fun stop(reason: String = "Stopped.") {
        setStatus(CoachStatus.STOPPED)
        pushMessage(CoachMessage("Stopped", reason, speak = false))
    }

    fun onCaptureLost() {
        setStatus(CoachStatus.STOPPED)
        pushMessage(
            CoachMessage(
                title = "Capture Stopped",
                body = "Screen capture stopped. Not analysing gameplay.",
                source = DataSource.UNKNOWN
            )
        )
    }

    fun onScreenDetected(screenType: ScreenType) {
        if (_status.value == CoachStatus.PAUSED || _status.value == CoachStatus.STOPPED) return
        _screen.value = screenType
        setStatus(CoachStatus.WATCHING)

        when (screenType) {
            ScreenType.SQUAD_MGMT -> pushDirective(
                "Squad Check",
                "Show Starting XI, then Substitutes and Reserves.",
                DataSource.OBSERVED_OCR
            )
            ScreenType.IN_MATCH -> requestAiDirective(
                "Live Match",
                "Match started in Dream League Soccer. Give opening tactical focus.",
                "Match detected. Analysing both teams and spacing.",
                DataSource.OBSERVED_OCR
            )
            else -> Unit
        }
    }

    fun pushDirective(title: String, body: String, source: DataSource) {
        val now = System.currentTimeMillis()
        if (now - lastDirectiveAtMs < cooldownMs) return
        lastDirectiveAtMs = now
        setStatus(CoachStatus.ANALYSING)
        pushMessage(CoachMessage(title, body, source, speak = true))
        setStatus(CoachStatus.WATCHING)
    }

    fun requestAiDirective(title: String, contextSnapshot: String, fallbackBody: String, source: DataSource) {
        val now = System.currentTimeMillis()
        if (now - lastDirectiveAtMs < cooldownMs) return
        lastDirectiveAtMs = now
        setStatus(CoachStatus.ANALYSING)

        val client = apiClient
        if (client == null || !client.hasApiKey()) {
            pushMessage(CoachMessage(title, fallbackBody, source, speak = true))
            setStatus(CoachStatus.WATCHING)
            return
        }

        coachScope.launch {
            val reply = client.askCoach(contextSnapshot, fallbackBody)
            pushMessage(CoachMessage(title, reply, source, speak = true))
            if (_status.value != CoachStatus.PAUSED && _status.value != CoachStatus.STOPPED) {
                setStatus(CoachStatus.WATCHING)
            }
        }
    }

    private fun pushMessage(msg: CoachMessage) {
        _message.value = msg
        overlayManager?.render(msg, _status.value)
        if (msg.speak) {
            voiceCoach?.speak(msg.body)
        }
    }

    private fun setStatus(next: CoachStatus) {
        _status.value = next
        overlayManager?.render(_message.value, next)
    }
}
