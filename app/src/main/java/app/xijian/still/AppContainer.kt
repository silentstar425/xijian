package app.xijian.still

import android.content.Context
import app.xijian.still.data.local.AppDatabase
import app.xijian.still.data.prefs.SettingsRepository
import app.xijian.still.data.backup.BackupRepository
import app.xijian.still.data.repo.FocusRepository
import app.xijian.still.domain.AmbientController
import app.xijian.still.domain.ChimePlayer
import app.xijian.still.domain.TimerController

class AppContainer(context: Context) {
    private val app = context.applicationContext
    val database: AppDatabase = AppDatabase.create(app)
    val settings: SettingsRepository = SettingsRepository(app)
    val repository: FocusRepository = FocusRepository(database)
    val backup: BackupRepository = BackupRepository(app, database, settings)
    val ambient: AmbientController = AmbientController(app, settings)
    val chimes: ChimePlayer = ChimePlayer(app)
    val timer: TimerController = TimerController(app, settings, repository, ambient, chimes)
}
