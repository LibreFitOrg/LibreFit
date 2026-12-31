/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.services

import android.content.Context
import android.content.Intent
import org.librefit.enums.WorkoutServiceActions
import org.librefit.services.WorkoutService.Companion.EXTRA_INITIAL_REST_TIME
import org.librefit.services.WorkoutService.Companion.EXTRA_IS_FOCUSED
import org.librefit.services.WorkoutService.Companion.EXTRA_SET_ELAPSED_TIME

/**
 * Sends commands to [WorkoutService].
 *
 * Only [startStopwatch] uses [Context.startForegroundService]: it is the single
 * call that (re)launches the service as a foreground service, and
 * [WorkoutService] promotes itself via `startForeground()` only when handling
 * that action. Every other command is an update to the already-running
 * foreground service and therefore uses [Context.startService]; updates
 * delivered to a stopped service are dropped by [WorkoutService] instead of
 * resurrecting (and promoting) an orphan foreground service. Using
 * `startForegroundService()` for an update delivered to a stopped service
 * would start the system foreground-service deadline without a following
 * `startForeground()` call in most branches, crashing with
 * `ForegroundServiceDidNotStartInTimeException`.
 *
 * [stopService] uses [Context.stopService] rather than a stop action sent via
 * `startService()`: stopping an already-stopped service is then a no-op
 * instead of creating a fresh service instance just to stop it, and it cannot
 * hit background-start restrictions when called from a backgrounded process.
 * The service resets its timers and removes its notification in `onDestroy()`.
 *
 * A fresh [Intent] is built per call: sharing one mutable intent would let
 * action/extras from one command bleed into the next.
 */
class WorkoutServiceManager(
    private val context: Context,
) {

    private fun serviceIntent(
        action: WorkoutServiceActions,
        configure: Intent.() -> Unit = {},
    ): Intent = Intent(context, WorkoutService::class.java).apply {
        this.action = action.string
        configure()
    }

    fun startStopwatch() {
        context.startForegroundService(serviceIntent(WorkoutServiceActions.START_STOPWATCH))
    }

    fun pauseStopwatch() {
        context.startService(serviceIntent(WorkoutServiceActions.PAUSE_STOPWATCH))
    }

    fun updateFocus(isFocused: Boolean) {
        context.startService(
            serviceIntent(WorkoutServiceActions.WORKOUT_FOCUS) {
                putExtra(EXTRA_IS_FOCUSED, isFocused)
            }
        )
    }

    fun startRestTimer(initialValue: Int) {
        context.startService(
            serviceIntent(WorkoutServiceActions.START_REST_TIMER) {
                putExtra(EXTRA_INITIAL_REST_TIME, initialValue)
            }
        )
    }

    fun modifyRestTime(addTenSeconds: Boolean) {
        val action = if (addTenSeconds) {
            WorkoutServiceActions.ADD_TEN_SECONDS_TO_REST_TIMER
        } else {
            WorkoutServiceActions.SUBTRACT_TEN_SECONDS_TO_REST_TIMER
        }
        context.startService(serviceIntent(action))
    }

    fun setInitialTimeElapsed(seconds: Int) {
        context.startService(
            serviceIntent(WorkoutServiceActions.SET_ELAPSED_TIME) {
                putExtra(EXTRA_SET_ELAPSED_TIME, seconds)
            }
        )
    }

    fun stopService() {
        context.stopService(Intent(context, WorkoutService::class.java))
    }
}
