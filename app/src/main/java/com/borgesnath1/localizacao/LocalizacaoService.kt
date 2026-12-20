package com.borgesnath1.localizacao

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.borgesnath1.LoginActivity
import com.borgesnath1.R
import com.borgesnath1.db.fb.FBLocalizacoes
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

// Serviço em primeiro plano: continua enviando a localização com o app em segundo plano
// (a notificação fixa é obrigatória no Android para isso)
class LocalizacaoService : Service() {
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val local = result.lastLocation ?: return
            val eventos = Compartilhamento.ativos(this@LocalizacaoService)
            if (eventos.isEmpty()) {
                stopSelf()
                return
            }
            FBLocalizacoes.enviar(
                eventos,
                Compartilhamento.nome(this@LocalizacaoService),
                LatLng(local.latitude, local.longitude)
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val permitido = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!permitido || Compartilhamento.ativos(this).isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICACAO_ID, criarNotificacao(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
            .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
            .build()
        fused.removeLocationUpdates(callback)
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        return START_STICKY
    }

    override fun onDestroy() {
        fused.removeLocationUpdates(callback)
        super.onDestroy()
    }

    private fun criarNotificacao(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CANAL_ID, "Localização ao vivo", NotificationManager.IMPORTANCE_LOW)
        )
        val abrirApp = PendingIntent.getActivity(
            this, 0, Intent(this, LoginActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val qtd = Compartilhamento.ativos(this).size
        return Notification.Builder(this, CANAL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Compartilhando sua localização")
            .setContentText(if (qtd == 1) "Com 1 encontro" else "Com $qtd encontros")
            .setContentIntent(abrirApp)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CANAL_ID = "localizacao"
        private const val NOTIFICACAO_ID = 1
        private const val INTERVALO_MS = 30_000L
    }
}
