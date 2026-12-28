package com.proset.app

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.proset.app.data.local.ProSetDatabase
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.DietRepository
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.generator.RoutineGenerator
import com.proset.app.platform.CoachVoice
import com.proset.app.platform.RestCue
import com.proset.app.platform.notify.NotificationHelper
import com.proset.app.platform.work.ReminderScheduler

class ProSetApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        ReminderScheduler.sync(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            if (Build.VERSION.SDK_INT >= 28) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .crossfade(true)
        .build()

    companion object {
        @Volatile
        var instance: ProSetApplication? = null
            private set
    }
}

class AppContainer(app: Application) {
    private val database = ProSetDatabase.create(app)
    val preferences = UserPreferencesRepository(app)
    val workoutRepository = WorkoutRepository(
        dao = database.workoutDao(),
        prefs = preferences,
        generator = RoutineGenerator()
    )
    val dietRepository = DietRepository(database.userDietDao())
    val backup = com.proset.app.data.backup.LocalVault(database, preferences)
    val restCue = RestCue(app)
    val coachVoice = CoachVoice(app)
}
