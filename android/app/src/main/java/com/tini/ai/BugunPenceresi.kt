package com.tini.ai

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.format.DateTimeFormatter

/** Ana ekrandaki pencere: bugünün, akşam altıdan sonra yarının dersleri, sınavları, randevuları ve hatırlatıcıları. */
class BugunPenceresi : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, nolar: IntArray) = nolar.forEach { m.updateAppWidget(it, gorunum(c)) }

    companion object {
        private fun ad(c: Context) = ComponentName(c, BugunPenceresi::class.java)

        fun yenile(c: Context) {
            val m = AppWidgetManager.getInstance(c) ?: return
            val nolar = m.getAppWidgetIds(ad(c)) ?: return
            if (nolar.isNotEmpty()) m.updateAppWidget(nolar, gorunum(c))
        }

        /** Ana ekrana eklemeyi önerir; ana ekran uygulaması bilmiyorsa false. */
        fun ekle(c: Context): Boolean = AppWidgetManager.getInstance(c)?.let { it.isRequestPinAppWidgetSupported && it.requestPinAppWidget(ad(c), null, null) } == true

        internal fun gorunum(c: Context): RemoteViews {
            val (gun, isler) = c.tini.okul.ozet()
            // Akşam yarının işleri gösterilir ama hedefler yine bugünündür.
            val l = isler + c.tini.gunluk.hedefler().map { (ad, yazi, _) -> "Bugünkü hedef, ${ad.lowercase(TR)}: $yazi" }
            fun ac(no: Int, nere: String) = PendingIntent.getActivity(
                c, no, Intent(c, AnaEkran::class.java).putExtra("nere", nere).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(c.packageName, R.layout.bugun).apply {
                setTextViewText(R.id.gun, gun.format(DateTimeFormatter.ofPattern("d MMMM EEEE", TR)))
                setTextViewText(R.id.isler, if (l.isEmpty()) c.getString(R.string.bos_gun) else l.joinToString("\n") { it.replaceFirstChar { h -> h.titlecase(TR) } })
                setOnClickPendingIntent(R.id.pencere, ac(4, "sohbet"))
                setOnClickPendingIntent(R.id.konus, ac(5, "konus"))
            }
        }
    }
}
