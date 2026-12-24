package com.adhanislamic.app.alarm

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.core.Prayer
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Joue l'adhan au premier plan, pour qu'Android ne l'interrompe pas. */
class AdhanService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager by lazy { getSystemService(AudioManager::class.java) }
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            // Un appel entrant prend la main : l'adhan s'arrête.
            .setOnAudioFocusChangeListener { if (it < 0) finish() }
            .build()
    }
    private lateinit var wakeLock: PowerManager.WakeLock
    private var player: MediaPlayer? = null
    private var prayer: Prayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "adhan:playback")
            .apply { setReferenceCounted(false) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finish()
            return START_NOT_STICKY
        }
        prayer = Prayer.entries.find { it.name == intent?.getStringExtra(EXTRA_PRAYER) }
        ServiceCompat.startForeground(
            this, Notifications.PRAYER_ID, Notifications.playing(this, prayer),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        wakeLock.acquire(MAX_DURATION.toMillis())
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::finish, MAX_DURATION.toMillis())
        audioManager.requestAudioFocus(focusRequest)
        playing.value = true
        playFirst(AdhanSound.candidates(this))
        return START_NOT_STICKY
    }

    /** Essaie chaque son dans l'ordre : le fichier choisi peut avoir été supprimé. */
    private fun playFirst(sounds: List<Uri>) {
        releasePlayer()
        val sound = sounds.firstOrNull() ?: return finish()
        val next = MediaPlayer()
        player = next
        next.setAudioAttributes(attributes)
        next.setOnPreparedListener { it.start() }
        next.setOnCompletionListener { finish() }
        next.setOnErrorListener { _, what, extra ->
            Log.w(TAG, "Lecture impossible ($what, $extra)")
            handler.post { if (player === next) playFirst(sounds.drop(1)) }
            true
        }
        try {
            next.setDataSource(this, sound)
            next.prepareAsync()
        } catch (e: Exception) {
            // Fichier supprimé, accès retiré ou stockage encore verrouillé après un redémarrage.
            Log.w(TAG, "Son inaccessible", e)
            playFirst(sounds.drop(1))
        }
    }

    @SuppressLint("MissingPermission") // Sans autorisation, Android ignore l'appel.
    private fun finish() {
        val wasPlaying = playing.value
        releaseAll()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Un essai ne laisse pas de trace ; une vraie prière reste annoncée.
        if (wasPlaying && prayer != null) {
            NotificationManagerCompat.from(this)
                .notify(Notifications.PRAYER_ID, Notifications.finished(this, prayer))
        }
        stopSelf()
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }

    private fun releaseAll() {
        handler.removeCallbacksAndMessages(null)
        releasePlayer()
        audioManager.abandonAudioFocusRequest(focusRequest)
        if (wakeLock.isHeld) wakeLock.release()
        playing.value = false
    }

    override fun onDestroy() {
        releaseAll()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AdhanService"
        private const val ACTION_STOP = "com.adhanislamic.app.STOP"
        private const val EXTRA_PRAYER = "prayer"
        private val MAX_DURATION: Duration = Duration.ofMinutes(8)

        private val playing = MutableStateFlow(false)
        val isPlaying: StateFlow<Boolean> = playing.asStateFlow()

        /** Joue l'adhan de [prayer], ou un essai si elle est `null`. */
        fun play(context: Context, prayer: Prayer?) {
            val intent = Intent(context, AdhanService::class.java).putExtra(EXTRA_PRAYER, prayer?.name)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: IllegalStateException) {
                // Sans alarme exacte, Android peut refuser le service : au moins, annoncer la prière.
                Log.w(TAG, "Service refusé", e)
                Notifications.announce(context, prayer)
            }
        }

        fun stop(context: Context) {
            if (isPlaying.value) context.startService(stopIntent(context))
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, AdhanService::class.java).setAction(ACTION_STOP)
    }
}

object AdhanSound {
    /** Enregistrement livré avec l'application, dès qu'un fichier `res/raw/adhan` sera fourni. */
    @SuppressLint("DiscouragedApi")
    fun builtIn(context: Context): Uri? =
        context.resources.getIdentifier("adhan", "raw", context.packageName)
            .takeIf { it != 0 }
            ?.let { "android.resource://${context.packageName}/$it".toUri() }

    fun candidates(context: Context): List<Uri> = listOfNotNull(
        (context.applicationContext as AdhanApp).settings.settings.value.soundUri?.toUri(),
        builtIn(context),
        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM),
        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE),
    )
}
