package com.darkbook.player

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private lateinit var title: TextView
    private lateinit var time: TextView
    private lateinit var seek: SeekBar
    private lateinit var playButton: Button
    private val prefs by lazy { getSharedPreferences("darkbook", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private val executor: Executor = Executors.newSingleThreadExecutor()

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString("last_uri", it.toString()).apply()
            startPlayback(it, true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        connectController()
    }

    private fun buildUi() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 48, 28, 24)
            setBackgroundColor(0xFF101014.toInt())
        }
        title = TextView(this).apply {
            text = "DarkBook"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Tu reproductor de audiolibros"
            textSize = 14f
            setTextColor(0xFFAAA6B8.toInt())
            setPadding(0, 6, 0, 32)
        }
        val open = makeButton("ABRIR AUDIOLIBRO") { picker.launch(arrayOf("audio/*", "video/mp4", "video/*")) }
        val resume = makeButton("REANUDAR ÚLTIMO") {
            val saved = prefs.getString("last_uri", null)
            if (saved != null) startPlayback(Uri.parse(saved), false)
            else title.text = "Primero abre un audiolibro"
        }
        time = TextView(this).apply {
            text = "00:00:00 / 00:00:00"
            textSize = 14f
            setTextColor(0xFFD8D3E8.toInt())
            setPadding(0, 30, 0, 8)
        }
        seek = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(0xFFAA96FF.toInt())
            thumbTintList = android.content.res.ColorStateList.valueOf(0xFFAA96FF.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) controller?.let { c ->
                        val d = c.duration
                        if (d > 0) c.seekTo((d * p / 1000).toLong())
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(makeButton("−30 s") { controller?.let { it.seekTo((it.currentPosition - 30_000).coerceAtLeast(0)) } }, LinearLayout.LayoutParams(0, -2, 1f))
        playButton = makeButton("REPRODUCIR") { togglePlayback() }
        controls.addView(playButton, LinearLayout.LayoutParams(0, -2, 1.3f))
        controls.addView(makeButton("+30 s") { controller?.let { it.seekTo(it.currentPosition + 30_000) } }, LinearLayout.LayoutParams(0, -2, 1f))
        val stop = makeButton("DETENER") {
            controller?.let { it.pause(); it.stop() }
            title.text = "DarkBook"
            updateTime()
        }
        layout.addView(title); layout.addView(subtitle); layout.addView(open); layout.addView(resume)
        layout.addView(time); layout.addView(seek); layout.addView(controls); layout.addView(stop)
        setContentView(layout)
        handler.post(updateRunnable)
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setTextColor(0xFFFFFFFF.toInt())
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF302A43.toInt()))
        setOnClickListener { action() }
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                controller?.let { c ->
                    if (c.mediaItemCount > 0) title.text = c.mediaMetadata.title ?: "Audiolibro"
                    updateTime()
                }
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startPlayback(uri: Uri, autoplay: Boolean) {
        val c = controller
        if (c == null) {
            handler.postDelayed({ startPlayback(uri, autoplay) }, 400)
            return
        }
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Audiolibro"
        c.setMediaItem(MediaItem.fromUri(uri))
        c.prepare()
        if (autoplay) c.play()
        title.text = name
        val savedPosition = prefs.getLong("position_${uri}", 0L)
        if (!autoplay && savedPosition > 0) c.seekTo(savedPosition)
    }

    private fun togglePlayback() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    private fun updateTime() {
        val c = controller ?: return
        val pos = c.currentPosition.coerceAtLeast(0)
        val dur = c.duration.takeIf { it > 0 } ?: 0L
        time.text = "${format(pos)} / ${format(dur)}"
        if (dur > 0) seek.progress = ((pos * 1000 / dur).toInt()).coerceIn(0, 1000)
        playButton.text = if (c.isPlaying) "PAUSAR" else "REPRODUCIR"
    }

    private fun format(ms: Long): String {
        val sec = ms / 1000
        return "%02d:%02d:%02d".format(sec / 3600, (sec / 60) % 60, sec % 60)
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            controller?.let { c ->
                updateTime()
                c.currentMediaItem?.localConfiguration?.uri?.let { uri ->
                    prefs.edit().putLong("position_${uri}", c.currentPosition.coerceAtLeast(0)).apply()
                }
            }
            handler.postDelayed(this, 3000)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(updateRunnable)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}
