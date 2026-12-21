package com.misgastos.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.content.res.Configuration
import com.misgastos.app.R
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.core.Totals
import com.misgastos.app.data.Repo
import com.misgastos.app.ui.MainActivity
import com.misgastos.app.ui.QuickAddActivity
import java.time.LocalDate

/** Widget de pantalla de inicio: saldo del mes, entró/salió, últimos movimientos y registro rápido. */
class MisGastosWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        Repo.init(context)
        Repo.applyDue(context)
        appWidgetIds.forEach { manager.updateAppWidget(it, build(context, manager, it)) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        Repo.init(context)
        manager.updateAppWidget(appWidgetId, build(context, manager, appWidgetId))
    }

    companion object {
        /** Vuelve a dibujar todos los widgets colocados. Se llama tras cada cambio de datos. */
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, MisGastosWidget::class.java))
            if (ids.isEmpty()) return
            Repo.init(app)
            ids.forEach { manager.updateAppWidget(it, build(app, manager, it)) }
        }

        private fun build(context: Context, manager: AppWidgetManager, id: Int): RemoteViews {
            val today = LocalDate.now()
            val all = Repo.movements.value
            val thisMonth = all.filter { it.date.year == today.year && it.date.monthValue == today.monthValue }
            val income = Totals.income(thisMonth)
            val expense = Totals.expense(thisMonth)
            val balance = income - expense

            val c = colorsFor(context)
            val white = c.ink
            val rose = c.alert
            val mint = c.income

            val views = RemoteViews(context.packageName, R.layout.widget)
            views.setInt(R.id.w_root, "setBackgroundResource", c.background)
            views.setInt(R.id.w_add, "setBackgroundResource", c.pill)
            views.setTextColor(R.id.w_add, c.onAccent)
            views.setTextColor(R.id.w_title, c.soft)
            views.setTextColor(R.id.w_in, c.income)
            views.setTextColor(R.id.w_out, c.ink)
            views.setTextColor(R.id.w_empty, c.soft)
            views.setTextViewText(
                R.id.w_title,
                context.getString(R.string.widget_title, Fechas.mesCapitalizado(today.monthValue)),
            )
            views.setTextViewText(R.id.w_balance, Money.format(balance))
            views.setTextColor(R.id.w_balance, if (balance < 0) rose else white)
            views.setTextViewText(
                R.id.w_in,
                context.getString(R.string.widget_in, (if (income > 0) "+ " else "") + Money.format(income)),
            )
            views.setTextViewText(
                R.id.w_out,
                context.getString(R.string.widget_out, (if (expense > 0) "− " else "") + Money.format(expense)),
            )

            // Cuántas filas caben según el alto actual del widget.
            val minHeightDp = manager.getAppWidgetOptions(id)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
            val maxRows = ((minHeightDp - 120) / 40).coerceIn(1, 6)

            val latest = all
                .sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.ts })
                .take(maxRows)

            views.removeAllViews(R.id.w_rows)
            latest.forEach { m ->
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                row.setTextViewText(R.id.r_name, m.title)
                row.setTextViewText(R.id.r_cat, "${m.category.label} · ${Fechas.diaMes(m.date)}")
                row.setTextViewText(R.id.r_amount, m.signedAmount)
                row.setTextColor(R.id.r_amount, if (m.type == MovType.IN) mint else white)
                row.setTextColor(R.id.r_name, c.ink)
                row.setTextColor(R.id.r_cat, c.soft)
                views.addView(R.id.w_rows, row)
            }
            views.setViewVisibility(R.id.w_empty, if (latest.isEmpty()) View.VISIBLE else View.GONE)

            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                flags,
            )
            val add = PendingIntent.getActivity(
                context, 1,
                Intent(context, QuickAddActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                flags,
            )
            views.setOnClickPendingIntent(R.id.w_root, open)
            views.setOnClickPendingIntent(R.id.w_add, add)
            return views
        }

        /** Colores Océano del widget, según el tema elegido en la app. */
        private class WidgetColors(
            val background: Int, val pill: Int,
            val ink: Int, val soft: Int, val income: Int, val alert: Int, val onAccent: Int,
        )

        private fun colorsFor(context: Context): WidgetColors {
            val dark = when (Repo.config.value.theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            }
            return if (dark) {
                WidgetColors(
                    R.drawable.widget_bg, R.drawable.widget_pill,
                    0xFFF2F6FC.toInt(), 0xFF9FB0C8.toInt(), 0xFF7EE0A1.toInt(), 0xFFFF8A7A.toInt(), 0xFF062421.toInt(),
                )
            } else {
                WidgetColors(
                    R.drawable.widget_bg_light, R.drawable.widget_pill_light,
                    0xFF0D1624.toInt(), 0xFF5B6B82.toInt(), 0xFF15803D.toInt(), 0xFFDC2626.toInt(), 0xFFFFFFFF.toInt(),
                )
            }
        }
    }
}
