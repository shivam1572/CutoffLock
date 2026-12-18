package com.cutofflock.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.cutofflock.app.CutoffLockApp
import com.cutofflock.app.MainActivity
import com.cutofflock.app.R
import com.cutofflock.app.data.CutoffRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isStrictLocked: Boolean = false,
    val label: String = "Deep Focus",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val currentSectionIndex: Int = 0,
    val totalSections: Int = 1,
    val sectionsQueueMinutes: List<Int> = emptyList(),
    val sectionsQueueTitles: List<String> = emptyList(),
    val elapsedCompletedSeconds: Int = 0
)

class FocusTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private lateinit var repository: CutoffRepository

    override fun onCreate() {
        super.onCreate()
        repository = CutoffRepository(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Focus Session"
                val strict = intent.getBooleanExtra(EXTRA_STRICT, false)
                val secMins = intent.getIntArrayExtra(EXTRA_SECTION_MINS)?.toList() ?: listOf(25)
                val secTitles = intent.getStringArrayListExtra(EXTRA_SECTION_TITLES) ?: arrayListOf(label)
                startSession(label, strict, secMins, secTitles)
            }
            ACTION_PAUSE_RESUME -> togglePauseResume()
            ACTION_STOP -> {
                if (!_timerState.value.isStrictLocked) {
                    finishAndPersist(recordPartial = true)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startSession(
        label: String,
        strict: Boolean,
        sectionMins: List<Int>,
        sectionTitles: List<String>
    ) {
        val safeMins = if (sectionMins.isEmpty()) listOf(25) else sectionMins
        val firstSecs = safeMins.first().coerceAtLeast(1) * 60
        val currentLabel = sectionTitles.firstOrNull() ?: label

        _timerState.value = LiveTimerState(
            isRunning = true,
            isPaused = false,
            isStrictLocked = strict,
            label = currentLabel,
            totalSeconds = firstSecs,
            remainingSeconds = firstSecs,
            currentSectionIndex = 0,
            totalSections = safeMins.size,
            sectionsQueueMinutes = safeMins,
            sectionsQueueTitles = sectionTitles,
            elapsedCompletedSeconds = 0
        )

        val notif = buildNotification(currentLabel, firstSecs, false, strict)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notif, fgsType)

        startTickLoop()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (_timerState.value.isRunning) {
                delay(1000L)
                val st = _timerState.value
                if (st.isPaused) continue

                val nextRemaining = st.remainingSeconds - 1
                val nextElapsed = st.elapsedCompletedSeconds + 1

                if (nextRemaining > 0) {
                    _timerState.value = st.copy(
                        remainingSeconds = nextRemaining,
                        elapsedCompletedSeconds = nextElapsed
                    )
                    updateNotification(st.label, nextRemaining, false, st.isStrictLocked)
                } else {
                    val nextIdx = st.currentSectionIndex + 1
                    if (nextIdx < st.sectionsQueueMinutes.size) {
                        val nextSecs = st.sectionsQueueMinutes[nextIdx].coerceAtLeast(1) * 60
                        val nextTitle = st.sectionsQueueTitles.getOrElse(nextIdx) { "Section ${nextIdx + 1}" }
                        _timerState.value = st.copy(
                            label = nextTitle,
                            totalSeconds = nextSecs,
                            remainingSeconds = nextSecs,
                            currentSectionIndex = nextIdx,
                            elapsedCompletedSeconds = nextElapsed
                        )
                        updateNotification(nextTitle, nextSecs, false, st.isStrictLocked)
                    } else {
                        _timerState.value = st.copy(elapsedCompletedSeconds = nextElapsed, remainingSeconds = 0)
                        finishAndPersist(recordPartial = true)
                        break
                    }
                }
            }
        }
    }

    private fun togglePauseResume() {
        val st = _timerState.value
        if (!st.isRunning || st.isStrictLocked) return
        val newPaused = !st.isPaused
        _timerState.value = st.copy(isPaused = newPaused)
        updateNotification(st.label, st.remainingSeconds, newPaused, st.isStrictLocked)
    }

    private fun finishAndPersist(recordPartial: Boolean) {
        tickJob?.cancel()
        val elapsedMins = _timerState.value.elapsedCompletedSeconds / 60
        _timerState.value = LiveTimerState()
        if (recordPartial && elapsedMins > 0) {
            scope.launch(Dispatchers.IO) {
                repository.recordCompletedMinutes(elapsedMins)
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(
        label: String,
        remainingSeconds: Int,
        paused: Boolean,
        strict: Boolean
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val statusPrefix = when {
            strict -> "STRICT LOCK • "
            paused -> "PAUSED • "
            else -> ""
        }
        val builder = NotificationCompat.Builder(this, CutoffLockApp.TIMER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cutoff_logo)
            .setContentTitle("$statusPrefix$label")
            .setContentText("Remaining: ${formatSeconds(remainingSeconds)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)

        if (!strict) {
            val toggleIntent = PendingIntent.getService(
                this, 1,
                Intent(this, FocusTimerService::class.java).setAction(ACTION_PAUSE_RESUME),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, if (paused) "Resume" else "Pause", toggleIntent)
        }
        return builder.build()
    }

    private fun updateNotification(label: String, remainingSeconds: Int, paused: Boolean, strict: Boolean) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        mgr.notify(NOTIFICATION_ID, buildNotification(label, remainingSeconds, paused, strict))
    }

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 4101
        const val ACTION_START = "com.cutofflock.app.ACTION_START_TIMER"
        const val ACTION_PAUSE_RESUME = "com.cutofflock.app.ACTION_PAUSE_RESUME_TIMER"
        const val ACTION_STOP = "com.cutofflock.app.ACTION_STOP_TIMER"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_STRICT = "extra_strict"
        const val EXTRA_SECTION_MINS = "extra_section_mins"
        const val EXTRA_SECTION_TITLES = "extra_section_titles"

        private val _timerState = MutableStateFlow(LiveTimerState())
        val timerState: StateFlow<LiveTimerState> = _timerState.asStateFlow()

        fun start(
            context: Context,
            label: String,
            strictLocked: Boolean,
            sectionMinutes: List<Int>,
            sectionTitles: List<String> = listOf(label)
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_STRICT, strictLocked)
                putExtra(EXTRA_SECTION_MINS, sectionMinutes.toIntArray())
                putStringArrayListExtra(EXTRA_SECTION_TITLES, ArrayList(sectionTitles))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseOrResume(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).setAction(ACTION_PAUSE_RESUME))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).setAction(ACTION_STOP))
        }

        fun formatSeconds(totalSec: Int): String {
            val s = totalSec.coerceAtLeast(0)
            val hrs = s / 3600
            val mins = (s % 3600) / 60
            val secs = s % 60
            return if (hrs > 0) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
        }
    }
}
