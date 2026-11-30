package com.soft.koyar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.Log
import android.widget.RemoteViews
import com.soft.koyar.R
import com.soft.koyar.data.model.BikeState
import com.soft.koyar.data.model.ConnectionState
import com.soft.koyar.data.repository.BikeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 4x1 "Dynamic Island" Android Home Screen Launcher AppWidget Provider.
 * Displays real-time bike speed when unlocked, or last alarm info when locked.
 * Supports interactive Bluetooth reconnection and Lock/Unlock commands via PendingIntents.
 */
class BikeAppWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "BikeAppWidgetProvider"
        const val ACTION_WIDGET_RECONNECT = "com.soft.koyar.ACTION_WIDGET_RECONNECT"
        const val ACTION_WIDGET_TOGGLE_LOCK = "com.soft.koyar.ACTION_WIDGET_TOGGLE_LOCK"

        /**
         * Updates all active launcher instances of the 4x1 Dynamic Island widget.
         */
        fun updateAllWidgets(
            context: Context,
            connectionState: ConnectionState,
            bikeState: BikeState
        ) {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            val componentName = ComponentName(context, BikeAppWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName) ?: return

            if (appWidgetIds.isEmpty()) return

            val views = RemoteViews(context.packageName, R.layout.widget_bike_dynamic_island)

            // 1. Setup Bluetooth PendingIntent for reconnection
            val reconnectIntent = Intent(context, BikeAppWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_RECONNECT
            }
            val reconnectPendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                reconnectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_bluetooth, reconnectPendingIntent)

            // 2. Setup Lock Toggle PendingIntent for lock/unlock action
            val toggleLockIntent = Intent(context, BikeAppWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE_LOCK
            }
            val toggleLockPendingIntent = PendingIntent.getBroadcast(
                context,
                102,
                toggleLockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_lock_toggle, toggleLockPendingIntent)

            // 3. Update Bluetooth status text
            val btStatusText = when (connectionState) {
                is ConnectionState.Connected -> "BLE"
                is ConnectionState.Connecting -> "SYNC..."
                else -> "RETRY"
            }
            views.setTextViewText(R.id.widget_tv_bluetooth_status, btStatusText)

            // 4. Update Center info text: live speed when unlocked, last alarm info when locked
            val centerText = if (bikeState.isLocked) {
                val alarmStr = bikeState.lastAlarm.trim()
                if (alarmStr.isBlank() || alarmStr.equals("None", ignoreCase = true) || alarmStr.equals("SECURE", ignoreCase = true)) {
                    "LAST ALARM: SECURE"
                } else if (alarmStr.startsWith("LAST ALARM:", ignoreCase = true) || alarmStr.startsWith("ALARM:", ignoreCase = true)) {
                    alarmStr.uppercase(Locale.ROOT)
                } else {
                    "LAST ALARM: ${alarmStr.uppercase(Locale.ROOT)}"
                }
            } else {
                String.format(Locale.US, "%.1f KM/H", bikeState.speed)
            }
            views.setTextViewText(R.id.widget_tv_center_info, centerText)

            // 5. Update Right Lock toggle button UI state
            if (bikeState.isLocked) {
                views.setTextViewText(R.id.widget_tv_lock_status, "LOCKED")
                views.setImageViewResource(R.id.widget_ic_lock, R.drawable.ic_widget_lock_black)
                views.setInt(R.id.widget_btn_lock_toggle, "setBackgroundResource", R.drawable.widget_lock_btn_active_bg)
                views.setTextColor(R.id.widget_tv_lock_status, Color.BLACK)
            } else {
                views.setTextViewText(R.id.widget_tv_lock_status, "UNLOCKED")
                views.setImageViewResource(R.id.widget_ic_lock, R.drawable.ic_widget_unlock_white)
                views.setInt(R.id.widget_btn_lock_toggle, "setBackgroundResource", R.drawable.widget_lock_btn_inactive_bg)
                views.setTextColor(R.id.widget_tv_lock_status, Color.WHITE)
            }

            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val repo = BikeRepository(context)
        updateAllWidgets(context, repo.connectionState.value, repo.bikeState.value)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_WIDGET_RECONNECT -> {
                Log.d(TAG, "Reçu ACTION_WIDGET_RECONNECT depuis le widget home screen")
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = BikeRepository(context)
                        repo.connectSavedMac()
                    } catch (e: Exception) {
                        Log.e(TAG, "Erreur reconnexion via widget: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_WIDGET_TOGGLE_LOCK -> {
                Log.d(TAG, "Reçu ACTION_WIDGET_TOGGLE_LOCK depuis le widget home screen")
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = BikeRepository(context)
                        val currentState = repo.bikeState.value
                        if (currentState.isLocked) {
                            repo.sendUnlock()
                        } else {
                            repo.sendLock()
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Erreur bascule verrouillage via widget: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
