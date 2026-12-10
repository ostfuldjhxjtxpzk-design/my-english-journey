package com.mahmoud.englishjourney

import android.app.Application
import com.mahmoud.englishjourney.asr.AsrEngine
import com.mahmoud.englishjourney.asr.VoskAsrEngine
import com.mahmoud.englishjourney.data.Catalog
import com.mahmoud.englishjourney.data.CurriculumRepository
import com.mahmoud.englishjourney.data.MeiDatabase
import com.mahmoud.englishjourney.data.MeiRepository
import com.mahmoud.englishjourney.tutor.LiteRtTutorEngine

/** Manual wiring: one graph for the process, created once. */
class AppGraph(app: Application) {
    private val db = MeiDatabase(app)
    val repo = MeiRepository(db)
    val curriculum = CurriculumRepository(app)
    val catalog = Catalog(app)
    val engine = LiteRtTutorEngine(app)
    val asr: AsrEngine = VoskAsrEngine(app)
}

class MeiApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}
