package com.proset.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.ProSetApplication
import com.proset.app.data.backup.LocalVault
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.DietRepository
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.platform.CoachLines
import com.proset.app.platform.CoachVoice
import com.proset.app.platform.RestCue
import com.proset.app.platform.work.ReminderScheduler
import com.proset.app.platform.work.RestTimerWorker
import com.proset.app.platform.work.WaterReminderWorker
import com.proset.app.platform.work.WorkoutReminderWorker
import com.proset.app.widget.WidgetBridge
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUi(
    val config: RoutineConfig? = null,
    val sound: String = "spark",
    val voiceCoach: Boolean = true,
    val proximity: Boolean = true,
    val oledBlack: Boolean = true,
    val waterReminder: Boolean = true,
    val workoutReminder: Boolean = true,
    val restAlert: Boolean = true,
    val waterGlassMl: Int = 250,
    val askFeel: Boolean = true,
    val workoutHour: Int = 17,
    val workoutMinute: Int = 30
) {
    val workoutRemindLabel: String get() = "%02d:%02d".format(workoutHour, workoutMinute)
}

class SettingsViewModel(
    private val preferences: UserPreferencesRepository,
    private val workouts: WorkoutRepository,
    private val diet: DietRepository,
    private val restCue: RestCue,
    private val coachVoice: CoachVoice,
    private val vault: LocalVault
) : ViewModel() {
    val ui: StateFlow<SettingsUi> = combine(
        combine(
            preferences.config,
            preferences.soundCue,
            preferences.voiceCoach,
            preferences.proximityEnabled,
            preferences.oledBlack
        ) { config, sound, voice, prox, oled ->
            SettingsUi(config, sound, voice, prox, oled)
        },
        preferences.notificationPrefs,
        preferences.waterGlassMl,
        preferences.askFeelEnabled,
        preferences.workoutRemindAt
    ) { base, notes, glass, askFeel, at ->
        base.copy(
            waterReminder = notes.waterReminder,
            workoutReminder = notes.workoutReminder,
            restAlert = notes.restAlert,
            waterGlassMl = glass,
            askFeel = askFeel,
            workoutHour = at.hour,
            workoutMinute = at.minute
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUi())

    fun setAutoRest(enabled: Boolean) {
        viewModelScope.launch { preferences.updateAutoRest(enabled) }
    }

    fun setAutoFichaSwap(enabled: Boolean) {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val locked = if (!enabled) {
                MesoCycle.blockIndex(workouts.clocked(config.copy(autoFichaSwap = true)))
            } else 0
            preferences.updateAutoFichaSwap(enabled, locked)
            val next = preferences.currentConfig() ?: return@launch
            workouts.refreshTodayIfIdle(next)
        }
    }

    fun setVoiceCoach(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateVoiceCoach(enabled)
            if (enabled) coachVoice.speak(CoachLines.sample())
            else coachVoice.stop()
        }
    }

    fun setProximity(enabled: Boolean) {
        viewModelScope.launch { preferences.updateProximity(enabled) }
    }

    fun setAskFeel(enabled: Boolean) {
        viewModelScope.launch { preferences.updateAskFeel(enabled) }
    }

    fun setOledBlack(enabled: Boolean) {
        viewModelScope.launch { preferences.updateOledBlack(enabled) }
    }

    fun setWaterReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateWaterReminder(enabled)
            val ctx = ProSetApplication.instance ?: return@launch
            if (enabled) WaterReminderWorker.schedule(ctx) else WaterReminderWorker.cancel(ctx)
        }
    }

    fun setWaterGlass(ml: Int) {
        viewModelScope.launch { preferences.updateWaterGlass(ml) }
    }

    fun setNutrition(enabled: Boolean) {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val next = config.copy(nutritionEnabled = enabled)
            preferences.save(next)
            if (enabled) diet.persistFrom(next)
            WidgetBridge.refresh()
        }
    }

    fun setWorkoutReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateWorkoutReminder(enabled)
            val ctx = ProSetApplication.instance ?: return@launch
            if (enabled) WorkoutReminderWorker.schedule(ctx, preferences.workoutRemindTime()) else WorkoutReminderWorker.cancel(ctx)
        }
    }

    fun setWorkoutRemindAt(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.updateWorkoutRemindAt(hour, minute)
            val ctx = ProSetApplication.instance ?: return@launch
            if (preferences.workoutReminderEnabled()) {
                WorkoutReminderWorker.schedule(ctx, preferences.workoutRemindTime())
            }
        }
    }

    fun setRestAlert(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateRestAlert(enabled)
            if (!enabled) {
                val ctx = ProSetApplication.instance ?: return@launch
                RestTimerWorker.cancel(ctx)
            }
        }
    }

    fun setSound(style: String) {
        viewModelScope.launch {
            preferences.updateSoundCue(style)
            restCue.preview(style)
        }
    }

    fun reset(onDone: () -> Unit) {
        viewModelScope.launch {
            ProSetApplication.instance?.let { ReminderScheduler.cancelAll(it) }
            workouts.clearHistory()
            diet.clearAll()
            preferences.clear()
            WidgetBridge.refresh()
            onDone()
        }
    }

    private val _backupNotice = MutableStateFlow<String?>(null)
    val backupNotice: StateFlow<String?> = _backupNotice

    fun ackBackupNotice() {
        _backupNotice.value = null
    }

    fun shareBackup(context: Context) {
        viewModelScope.launch {
            runCatching { vault.share(context) }
                .onFailure { _backupNotice.value = "Não consegui guardar a cópia. Tenta de novo." }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching { vault.importUri(context, uri) }.getOrDefault(false)
            if (!ok) {
                _backupNotice.value = "Esse arquivo não é do ProSet."
                return@launch
            }
            preferences.currentConfig()?.let { workouts.ensureTodaySession() }
            WidgetBridge.refresh()
            ProSetApplication.instance?.let { ReminderScheduler.sync(it) }
            _backupNotice.value = "Cópia restaurada. Substituiu tudo o que estava neste aparelho."
        }
    }
}
