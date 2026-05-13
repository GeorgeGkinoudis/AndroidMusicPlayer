package com.example.webmusicplayer

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

class SongAdapter(
    private val onSongStarted: (duration: Int) -> Unit,
    private val onSongCompleted: () -> Unit
) : RecyclerView.Adapter<SongAdapter.SongViewHolder>() {

    private val songs = mutableListOf<Song>()
    var mediaPlayer: MediaPlayer? = null
    var currentPosition = -1
    var isPreparing = false // <-- Add this line

    var onSongPaused: () -> Unit = {}

    fun setSongs(newSongs: List<Song>) {
        val diff = DiffUtil.calculateDiff(SongDiffCallback(songs, newSongs))
        songs.clear()
        songs.addAll(newSongs)
        diff.dispatchUpdatesTo(this)
    }

    fun notifyCurrentChanged() {
        if (currentPosition >= 0) notifyItemChanged(currentPosition)
    }

    override fun getItemCount() = songs.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song, parent, false)
        return SongViewHolder(view)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = songs[position]
        holder.tvTitle.text  = song.title
        holder.tvArtist.text = song.artist
        holder.tvUrl.text    = song.url

        // Determine if row is playing or preparing
        val isActive = position == currentPosition && (mediaPlayer?.isPlaying == true || isPreparing)

        holder.btnPlay.visibility  = if (isActive) View.GONE  else View.VISIBLE
        holder.btnPause.visibility = if (isActive) View.VISIBLE else View.GONE

        holder.btnPlay.setOnClickListener {
            if (position == currentPosition && mediaPlayer != null) {
                mediaPlayer!!.start()
                onSongStarted(mediaPlayer!!.duration)
                notifyItemChanged(position)
            } else {
                playSong(position)
                notifyItemChanged(position) // Instantly update UI for smooth effect!
            }
        }

        holder.btnPause.setOnClickListener {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer!!.pause()
                onSongPaused()
                notifyItemChanged(position)
            }
        }
    }

    fun playSong(position: Int) {
        if (position >= songs.size) return

        val oldPos = currentPosition
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        currentPosition = -1
        if (oldPos >= 0) notifyItemChanged(oldPos)

        currentPosition = position
        isPreparing = true // Set preparing state
        notifyItemChanged(currentPosition) // update new row immediately

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            try {
                setDataSource(songs[position].url)
                prepareAsync()
            } catch (e: Exception) {
                e.printStackTrace()
                isPreparing = false // reset if failed
                notifyItemChanged(currentPosition)
            }

            setOnPreparedListener { mp ->
                isPreparing = false
                mp.start()
                onSongStarted(mp.duration)
                notifyItemChanged(currentPosition) // Make sure state is correct!
            }

            setOnCompletionListener {
                val done = this@SongAdapter.currentPosition
                isPreparing = false
                this@SongAdapter.currentPosition = -1
                notifyItemChanged(done)
                onSongCompleted()
                playSong(done + 1)
            }
        }
    }

    class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle:  TextView    = itemView.findViewById(R.id.tvTitle)
        val tvArtist: TextView    = itemView.findViewById(R.id.tvArtist)
        val tvUrl:    TextView    = itemView.findViewById(R.id.tvUrl)
        val btnPlay:  ImageButton = itemView.findViewById(R.id.btnPlay)
        val btnPause: ImageButton = itemView.findViewById(R.id.btnPause)
    }

    class SongDiffCallback(
        private val old: List<Song>,
        private val new: List<Song>
    ) : DiffUtil.Callback() {
        override fun getOldListSize() = old.size
        override fun getNewListSize() = new.size
        override fun areItemsTheSame(o: Int, n: Int)    = old[o].url == new[n].url
        override fun areContentsTheSame(o: Int, n: Int) = old[o] == new[n]
    }
}