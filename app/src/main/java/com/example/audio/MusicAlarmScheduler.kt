package com.example.audio

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.RetumberoApp
import com.example.model.MusicAlarmConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

const val EXTRA_ALARM_RING = "extra_alarm_ring"
private const val ALARM_REQUEST_CODE = 7710

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? RetumberoApp ?: return
        app.container.musicAlarmScheduler.onAlarmFired()
    }
}

class MusicAlarmScheduler(
    private val context: Context,
    private val playbackController: PlaybackController,
    private val mediaStoreRepository: com.example.data.MediaStoreRepository,
    private val preferencesRepository: com.example.data.PreferencesRepository,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private var rampJob: Job? = null

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(config: MusicAlarmConfig): Long? {
        val pending = buildAlarmPendingIntent()
        alarmManager.cancel(pending)
        if (!config.enabled) return null

        val triggerMs = computeNextTriggerMillis(config) ?: return null
        if (canScheduleExact()) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
        }
        return triggerMs
    }

    fun cancelAlarm() {
        alarmManager.cancel(buildAlarmPendingIntent())
    }

    fun onAlarmFired() {
        _isRinging.value = true
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_ALARM_RING, true)
        }
        runCatching { context.startActivity(launchIntent) }

        scope.launch {
            val cfg = preferencesRepository.alarmConfigFlow.first()
            val rawTracks = mediaStoreRepository.loadAllRawTracks(com.example.model.SortOption.TITLE)
            val overrides = preferencesRepository.metadataOverridesFlow.first()
            val hidden = preferencesRepository.hiddenFoldersFlow.first()
            val tracks = mediaStoreRepository.applyOverridesAndFilter(rawTracks, overrides, hidden)

            if (tracks.isNotEmpty()) {
                val idx = cfg.trackId?.let { tid ->
                    tracks.indexOfFirst { it.id == tid }.takeIf { it >= 0 }
                } ?: 0
                if (cfg.fadeInVolume) {
                    playbackController.setVolumeFraction(0.15f)
                }
                playbackController.playTrackList(tracks, idx)

                if (cfg.fadeInVolume) {
                    rampJob?.cancel()
                    rampJob = scope.launch {
                        for (step in 2..8) {
                            delay(2500L)
                            if (!isActive || !_isRinging.value) break
                            playbackController.setVolumeFraction(step * 0.1f)
                        }
                    }
                }
            }
            // Schedule next matching day automatically
            if (cfg.enabled) {
                scheduleAlarm(cfg)
            }
        }
    }

    fun stopRinging() {
        rampJob?.cancel()
        _isRinging.value = false
        playbackController.pauseIfPlaying()
    }

    fun snoozeMinutes(minutes: Int = 5) {
        rampJob?.cancel()
        _isRinging.value = false
        playbackController.pauseIfPlaying()
        val triggerMs = System.currentTimeMillis() + minutes * 60_000L
        val pending = buildAlarmPendingIntent()
        if (canScheduleExact()) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
        }
    }

    fun computeNextTriggerMillis(config: MusicAlarmConfig): Long? {
        val anyDay = config.daysEnabled.any { it }
        val days = if (anyDay) config.daysEnabled else List(7) { true }
        val now = Calendar.getInstance()

        for (offset in 0..7) {
            val candidate = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, config.hour.coerceIn(0, 23))
                set(Calendar.MINUTE, config.minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis <= now.timeInMillis + 1500L) continue
            val mondayBasedIndex = when (candidate.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6 // Sunday
            }
            if (days.getOrElse(mondayBasedIndex) { false }) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags)
    }
}
