package com.grafik.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.collection.IntSet
import androidx.collection.intSetOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlin.reflect.KClass

private const val TAG = "WidgetPreview"

/**
 * Publishes generated widget previews (Android 15+ / API 35) so the widget picker renders the
 * real Glance layout (via each receiver's `providePreview`) instead of falling back to the static
 * `previewImage` vector.
 *
 * Previews are generated and pushed during app launch, when the app has data. The call is guarded
 * per provider so that we only publish if the provider does not already have generated previews.
 * `setWidgetPreviews` is rate-limited (~2 calls/hour), so we must not re-publish on every launch.
 */
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
suspend fun publishWidgetPreviews(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    val homeCategories = intSetOf(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)

    publish(manager, context, DayWidgetReceiver::class, homeCategories)
    publish(manager, context, WeekWidgetReceiver::class, homeCategories)
    publish(manager, context, MonthWidgetReceiver::class, homeCategories)
    publish(manager, context, ShiftWidgetReceiver::class, homeCategories)
    publish(manager, context, HandoffWidgetReceiver::class, homeCategories)
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private suspend fun publish(
    manager: GlanceAppWidgetManager,
    context: Context,
    receiver: KClass<out GlanceAppWidgetReceiver>,
    categories: IntSet,
) {
    if (!needsPreview(context, receiver.java)) return

    val result = manager.setWidgetPreviews(receiver, categories)
    if (result != GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
        Log.w(TAG, "Rate-limited while publishing preview for ${receiver.simpleName}")
    } else {
        Log.i(TAG, "Published generated preview for ${receiver.simpleName}")
    }
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private fun needsPreview(context: Context, receiver: Class<out GlanceAppWidgetReceiver>): Boolean {
    val component = ComponentName(context, receiver)
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val info = appWidgetManager.installedProviders.firstOrNull { it.provider == component }
        ?: return true
    // generatedPreviewCategories == 0 means no generated preview has been published yet.
    return info.generatedPreviewCategories == 0
}
