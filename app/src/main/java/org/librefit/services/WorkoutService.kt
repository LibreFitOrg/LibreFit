/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.librefit.enums.WorkoutServiceActions
import org.librefit.helpers.NotificationHelper
import kotlin.time.Duration.Companion.milliseconds

/**
 * A service that manages the stopwatch and the rest timer during a workout session.
 *
 * This service is designed to run in the foreground and it's used by
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel] to start, pause, and modify
 * a stopwatch and a rest timer.
 *
 * ## State Flows
 * - [timeElapsed]: A [StateFlow] that emits the total time elapsed in seconds.
 * - [isStopwatchPaused]: A [StateFlow] that indicates whether the stopwatch is currently paused.
 * - [restTime]: A [StateFlow] that emits the remaining time for the rest timer in seconds.
 *
 * ## Intent Extras
 * - [EXTRA_INITIAL_REST_TIME]: An integer extra that specifies the initial time for the rest timer.
 * - [EXTRA_ADD_TEN_SECONDS]: A boolean extra that indicates how to modify the rest timer. When
 *   `true` it adds ten seconds otherwise it subtracts.
 * - [EXTRA_IS_FOCUSED]: A boolean extra that indicates whether the workout is currently focused. When
 *   `false` the rest timer notification is sent.
 *
 * ## Actions
 * The service can handle the following actions:
 * - [WorkoutServiceActions.START_STOPWATCH]: Starts and resumes the stopwatch with [startStopwatch]
 * - [WorkoutServiceActions.PAUSE_STOPWATCH]: Pauses the stopwatch with [pauseStopwatch]
 * - [WorkoutServiceActions.START_REST_TIMER]: Starts the rest timer with the specified initial time with [startRestTimer]
 * - [WorkoutServiceActions.ADD_TEN_SECONDS_TO_REST_TIMER]: Adds ten seconds to rest timer with [modifyRestTimer].
 * - [WorkoutServiceActions.SUBTRACT_TEN_SECONDS_TO_REST_TIMER]: Subtract ten seconds to rest timer with [modifyRestTimer].
 * - [WorkoutServiceActions.WORKOUT_FOCUS]: Updates [isFocused] based on the focus state of [org.librefit.ui.screens.workout.WorkoutScreen].
 *
 * Stopping is not an action: `WorkoutServiceManager.stopService()` calls
 * `Context.stopService()`, and this service resets all timers in [onDestroy].
 * Only [WorkoutServiceActions.START_STOPWATCH] promotes to the foreground;
 * any other action arriving while the service is not foreground (i.e. it was
 * already stopped) is dropped and the fresh instance stops itself, so a stale
 * update can never resurrect an orphan foreground service.
 *
 * ## Lifecycle
 * - [onBind]: Returns null as this service is not bound to any component.
 * - [onStartCommand]: Handles incoming intents and performs the corresponding actions.
 *
 * ## Notifications
 * The service uses [NotificationHelper] to create and manage notifications.
 */

class WorkoutService : Service() {

    // A lifecycle-aware scope for the entire service
    // SupervisorJob ensures that if one child coroutine fails, it doesn't cancel the others.
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    companion object {
        private val _timeElapsed = MutableStateFlow(0)
        val timeElapsed: StateFlow<Int> = _timeElapsed

        private val _isStopwatchPaused = MutableStateFlow(false)
        val isStopwatchPaused: StateFlow<Boolean> = _isStopwatchPaused

        private val _restTime = MutableStateFlow(0)
        val restTime: StateFlow<Int> = _restTime

        const val EXTRA_INITIAL_REST_TIME = "EXTRA_INITIAL_REST_TIME"
        const val EXTRA_ADD_TEN_SECONDS = "EXTRA_ADD_TEN_SECONDS"
        const val EXTRA_IS_FOCUSED = "EXTRA_IS_FOCUSED"
        const val EXTRA_SET_ELAPSED_TIME = "EXTRA_SET_ELAPSED_TIME"
    }

    private var initialRestTime = 0
    private var isFocused = true

    /**
     * Whether this service is currently promoted to the foreground.
     *
     * Only [WorkoutServiceActions.START_STOPWATCH] — the single action sent via
     * `startForegroundService()` — promotes. Every other action is an update to
     * the already-running foreground service; if one arrives while this is
     * `false` the service was already stopped, and the update is dropped (see
     * [onStartCommand]) rather than resurrecting an orphan foreground service.
     */
    private var isForeground = false

    private val notificationHelper: NotificationHelper by inject()

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        stopwatchJob?.cancel()
        restTimerJob?.cancel()
        _timeElapsed.update { 0 }
        _restTime.update { 0 }
        initialRestTime = 0
        isForeground = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = WorkoutServiceActions.entries.find { it.string == intent?.action }
            ?: WorkoutServiceActions.START_STOPWATCH
        // Only START promotes: it is the sole action sent via
        // `startForegroundService()`, and the system throws
        // `ForegroundServiceDidNotStartInTimeException` if such a start is not
        // followed by `startForeground()` (this includes the START_STICKY
        // null-intent redelivery above, which defaults to START_STOPWATCH).
        // Updates must not promote: they are meant for the already-running
        // foreground service, so one arriving while not foreground targets an
        // already-stopped service. Drop it and stop this fresh instance
        // instead of resurrecting an orphan foreground service nobody owns.
        if (action == WorkoutServiceActions.START_STOPWATCH) {
            promoteToForeground()
        } else if (!isForeground) {
            stopSelf(startId)
            return START_STICKY
        }
        when (action) {
            WorkoutServiceActions.START_STOPWATCH -> startStopwatch()

            WorkoutServiceActions.PAUSE_STOPWATCH -> pauseStopwatch()
            WorkoutServiceActions.START_REST_TIMER -> {
                val initialRestTime = intent?.getIntExtra(EXTRA_INITIAL_REST_TIME, 0) ?: 0

                restTimerJob?.cancel()
                this.initialRestTime = initialRestTime
                _restTime.update { initialRestTime }

                startRestTimer()
            }

            WorkoutServiceActions.ADD_TEN_SECONDS_TO_REST_TIMER -> {
                modifyRestTimer(true)
            }

            WorkoutServiceActions.SUBTRACT_TEN_SECONDS_TO_REST_TIMER -> {
                modifyRestTimer(false)
            }

            WorkoutServiceActions.WORKOUT_FOCUS -> {
                isFocused = intent?.getBooleanExtra(EXTRA_IS_FOCUSED, true) != false
            }

            WorkoutServiceActions.SET_ELAPSED_TIME -> {
                _timeElapsed.update {
                    it + (intent?.getIntExtra(EXTRA_SET_ELAPSED_TIME, 0) ?: 0)
                }
            }
        }

        return START_STICKY
    }

    /**
     * Promotes this service to the foreground with the ongoing-workout
     * notification. The type matches the manifest declaration
     * (`foregroundServiceType="dataSync"`).
     */
    private fun promoteToForeground() {
        ServiceCompat.startForeground(
            this,
            NotificationHelper.WORKOUT_NOTIFICATION_ID,
            notificationHelper.createWorkoutNotification(),
            // FOREGROUND_SERVICE_TYPE_DATA_SYNC requires API 29; type is
            // inferred from the manifest on older versions.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
        isForeground = true
    }


    private var stopwatchJob: Job? = null

    private fun startStopwatch() {

        _isStopwatchPaused.update { false }

        stopwatchJob?.cancel()

        stopwatchJob = serviceScope.launch {
            while (true) {
                delay(1000.milliseconds)

                if (!isStopwatchPaused.value) {
                    _timeElapsed.update {
                        // TODO: use a more accurate calculation
                        it + 1
                    }
                }

                if (isFocused) {
                    notificationHelper.cancelTimerIsOverNotification()
                }

                notificationHelper.notifyOngoingWorkout(
                    timeElapsed.value,
                    isStopwatchPaused.value,
                    restTime.value,
                    initialRestTime
                )
            }
        }
    }

    private fun pauseStopwatch() {
        _isStopwatchPaused.update { true }
        notificationHelper.notifyOngoingWorkout(timeElapsed.value, isStopwatchPaused.value)
    }


    private var restTimerJob: Job? = null

    private fun startRestTimer() {
        restTimerJob = serviceScope.launch {
            while (restTime.value > 0) {
                delay(1000.milliseconds)
                _restTime.update { (it - 1).coerceAtLeast(0) }
            }
            if (!isFocused) {
                notificationHelper.notifyTimerIsOver()
            }

            initialRestTime = 0
        }
    }

    private fun modifyRestTimer(addTenSeconds: Boolean) {
        _restTime.update { currentRestTime ->
            if (addTenSeconds) {
                currentRestTime + 10
            } else {
                if (currentRestTime > 10) {
                    currentRestTime - 10
                } else {
                    0
                }
            }.coerceAtLeast(0)
        }
    }
}