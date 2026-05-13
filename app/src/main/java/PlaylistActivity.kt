package com.example.webmusicplayer

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class PlaylistActivity : AppCompatActivity() {

    private lateinit var recyclerView:    RecyclerView
    private lateinit var seekBar:         SeekBar
    private lateinit var tvTime:          TextView
    private lateinit var btnPlayerPlay:   ImageButton
    private lateinit var btnPlayerPause:  ImageButton
    private lateinit var adapter:         SongAdapter

    private val seekHandler = Handler(Looper.getMainLooper())

    // ── Lifecycle ────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlist)

        // Bind views
        recyclerView   = findViewById(R.id.recyclerView)
        seekBar        = findViewById(R.id.seekBar)
        tvTime         = findViewById(R.id.tvTime)
        btnPlayerPlay  = findViewById(R.id.btnPlayerPlay)
        btnPlayerPause = findViewById(R.id.btnPlayerPause)

        // Build adapter
        adapter = SongAdapter(
            onSongStarted = { duration ->
                seekBar.max = duration
                showBarPause()          // bottom bar → pause icon
                startSeekBarUpdater()
            },
            onSongCompleted = {
                seekHandler.removeCallbacksAndMessages(null)
                seekBar.progress = 0
                tvTime.text = getString(R.string.default_time)
                showBarPlay()           // bottom bar → play icon
            }
        )

        // When user presses Pause on a ROW → sync bottom bar too
        adapter.onSongPaused = { showBarPlay() }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // SeekBar scrubbing
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) adapter.mediaPlayer?.seekTo(progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })

        // Bottom-bar Play button
        btnPlayerPlay.setOnClickListener {
            val mp = adapter.mediaPlayer ?: return@setOnClickListener
            mp.start()
            showBarPause()
            adapter.notifyCurrentChanged()
            startSeekBarUpdater()
        }

        // Bottom-bar Pause button
        btnPlayerPause.setOnClickListener {
            val mp = adapter.mediaPlayer ?: return@setOnClickListener
            if (mp.isPlaying) {
                mp.pause()
                showBarPlay()
                adapter.notifyCurrentChanged()
            }
        }

        fetchPlaylist()
    }

    override fun onDestroy() {
        super.onDestroy()
        seekHandler.removeCallbacksAndMessages(null)
        adapter.mediaPlayer?.release()
    }

    // ── Bottom-bar helpers ───────────────────────────────────────────────────

    private fun showBarPlay() {
        btnPlayerPlay.visibility  = View.VISIBLE
        btnPlayerPause.visibility = View.GONE
    }

    private fun showBarPause() {
        btnPlayerPlay.visibility  = View.GONE
        btnPlayerPause.visibility = View.VISIBLE
    }

    // ── SeekBar updater ──────────────────────────────────────────────────────

    private fun startSeekBarUpdater() {
        seekHandler.removeCallbacksAndMessages(null)
        seekHandler.post(object : Runnable {
            override fun run() {
                val mp = adapter.mediaPlayer
                if (mp != null && mp.isPlaying) {
                    seekBar.progress = mp.currentPosition
                    tvTime.text = getString(
                        R.string.time_format,
                        formatTime(mp.currentPosition),
                        formatTime(mp.duration)
                    )
                }
                seekHandler.postDelayed(this, 500)
            }
        })
    }

    private fun formatTime(millis: Int): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / 1000) / 60
        return "%02d:%02d".format(minutes, seconds)
    }

    // ── Network & XML ────────────────────────────────────────────────────────

    private fun fetchPlaylist() {
        Thread {
            try {
                val url  = URL("http://mad.mywork.gr/get_playlist.php?t=1546")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                val songs = parseXML(conn.inputStream)
                runOnUiThread {
                    if (songs.isEmpty()) {
                        Toast.makeText(this@PlaylistActivity, "Failed to fetch playlist. Invalid token or server error.", Toast.LENGTH_LONG).show()
                    } else {
                        adapter.setSongs(songs)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@PlaylistActivity, "Network error: Could not load playlist.", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun parseXML(inputStream: InputStream): List<Song> {
        val songs   = mutableListOf<Song>()
        var status = ""
        val factory = XmlPullParserFactory.newInstance()
        val parser  = factory.newPullParser()
        parser.setInput(inputStream, "utf-8")

        var title = ""; var artist = ""; var url = ""; var duration = ""
        var eventType = parser.eventType

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name
            when (eventType) {
                XmlPullParser.START_TAG -> when (tag) {
                    "status"   -> status   = parser.nextText()
                    "title"    -> title    = parser.nextText()
                    "artist"   -> artist   = parser.nextText()
                    "url"      -> url      = parser.nextText()
                    "duration" -> duration = parser.nextText()
                }
                XmlPullParser.END_TAG -> if (tag == "song") {
                    songs.add(Song(title, artist, url, duration))
                    title = ""; artist = ""; url = ""; duration = ""
                }
            }
            eventType = parser.next()
        }

        // Only return songs if status is 2-OK, otherwise return empty list.
        if (status != "2-OK") {
            return emptyList()
        }
        return songs
    }
}
