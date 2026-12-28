package com.proset.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.proset.app.AppContainer
import com.proset.app.ui.history.HistoryViewModel
import com.proset.app.ui.nutrition.NutritionViewModel
import com.proset.app.ui.routine.RoutineViewModel
import com.proset.app.ui.settings.SettingsViewModel
import com.proset.app.ui.setup.SetupViewModel
import com.proset.app.ui.today.TodayViewModel

class AppViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(TodayViewModel::class.java) ->
                TodayViewModel(container.workoutRepository, container.dietRepository, container.preferences, container.restCue, container.coachVoice)
            modelClass.isAssignableFrom(SetupViewModel::class.java) ->
                SetupViewModel(container.workoutRepository, container.dietRepository, container.preferences)
            modelClass.isAssignableFrom(NutritionViewModel::class.java) ->
                NutritionViewModel(container.dietRepository, container.preferences, container.workoutRepository, container.restCue)
            modelClass.isAssignableFrom(RoutineViewModel::class.java) ->
                RoutineViewModel(container.preferences, container.workoutRepository)
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(container.workoutRepository, container.dietRepository, container.preferences)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container.preferences, container.workoutRepository, container.dietRepository, container.restCue, container.coachVoice, container.backup)
            else -> error("ViewModel não registrado: ${modelClass.name}")
        } as T
    }
}
