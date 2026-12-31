/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.services

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.RunWith
import org.librefit.enums.WorkoutServiceActions
import org.librefit.services.WorkoutService.Companion.EXTRA_IS_FOCUSED
import org.librefit.services.WorkoutService.Companion.EXTRA_SET_ELAPSED_TIME
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Instrumented regression tests for the foreground-service resurrection policy.
 *
 * `WorkoutServiceManager.startStopwatch()` is the only `startForegroundService()`
 * entry point, so only `START_STOPWATCH` may promote the service. An update
 * action (`WORKOUT_FOCUS`, `SET_ELAPSED_TIME`, ...) delivered to a stopped
 * service must be dropped instead of resurrecting an orphan foreground service.
 * Stopping goes through `Context.stopService()`, so stopping a service that is
 * not running must be a harmless no-op rather than a fresh start.
 */
@RunWith(AndroidJUnit4::class)
class WorkoutServiceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @BeforeTest
    fun setUp() {
        context.stopService(Intent(context, WorkoutService::class.java))
        instrumentation.waitForIdleSync()
    }

    @AfterTest
    fun tearDown() {
        context.stopService(Intent(context, WorkoutService::class.java))
        instrumentation.waitForIdleSync()
    }

    @Suppress("DEPRECATION")
    private fun isWorkoutServiceRunning(): Boolean {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        return activityManager.getRunningServices(Int.MAX_VALUE)
            .any { it.service == ComponentName(context, WorkoutService::class.java) }
    }

    private fun serviceIntent(action: WorkoutServiceActions): Intent =
        Intent(context, WorkoutService::class.java).apply { this.action = action.string }

    @Test
    fun startStopwatchPromotesAndStartsStopwatch() {
        context.startService(serviceIntent(WorkoutServiceActions.START_STOPWATCH))
        instrumentation.waitForIdleSync()

        assertTrue(isWorkoutServiceRunning())
        assertFalse(WorkoutService.isStopwatchPaused.value)
    }

    @Test
    fun workOutFocusDeliveredToStoppedServiceDoesNotResurrectIt() {
        val intent = serviceIntent(WorkoutServiceActions.WORKOUT_FOCUS)
            .putExtra(EXTRA_IS_FOCUSED, false)

        context.startService(intent)
        instrumentation.waitForIdleSync()

        assertFalse(isWorkoutServiceRunning())
    }

    @Test
    fun setElapsedTimeDeliveredToStoppedServiceDoesNotResurrectItOrChangeElapsedTime() {
        val intent = serviceIntent(WorkoutServiceActions.SET_ELAPSED_TIME)
            .putExtra(EXTRA_SET_ELAPSED_TIME, 30)
        val elapsedBefore = WorkoutService.timeElapsed.value

        context.startService(intent)
        instrumentation.waitForIdleSync()

        assertFalse(isWorkoutServiceRunning())
        assertEquals(elapsedBefore, WorkoutService.timeElapsed.value)
    }

    @Test
    fun stopServiceOnServiceThatIsNotRunningIsNoOp() {
        val manager = WorkoutServiceManager(context)

        // Neither call may crash, and neither may (re)start the service.
        manager.stopService()
        manager.stopService()
        instrumentation.waitForIdleSync()

        assertFalse(isWorkoutServiceRunning())
    }

    @Test
    fun stopServiceAfterStartRemovesServiceAndResetsTimers() {
        val manager = WorkoutServiceManager(context)

        context.startService(serviceIntent(WorkoutServiceActions.START_STOPWATCH))
        instrumentation.waitForIdleSync()
        assertTrue(isWorkoutServiceRunning())

        manager.stopService()
        instrumentation.waitForIdleSync()

        assertFalse(isWorkoutServiceRunning())
        assertEquals(0, WorkoutService.timeElapsed.value)
        assertEquals(0, WorkoutService.restTime.value)
    }

    @Test
    fun managerStartThenUpdateKeepsServiceRunning() {
        // START via the manager, then an update: the update must be accepted
        // by the running foreground service, not dropped as a stale update.
        val manager = WorkoutServiceManager(context)

        manager.startStopwatch()
        manager.updateFocus(isFocused = true)
        instrumentation.waitForIdleSync()

        assertTrue(isWorkoutServiceRunning())
    }
}
