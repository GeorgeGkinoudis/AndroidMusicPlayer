# Android Music Player

A simple music player Android application built with Kotlin utilizing RecyclerView, MediaPlayer, and standard Android UI components. This project demonstrates key Android development concepts including custom adapters, view binding, SeekBar/media progress synchronization, and dynamic list rendering.

---

## Core Functionality

- **Song List** – Browse a list of available songs
- **Song Details** – Displays song title and artist for each entry
- **In-row Controls** – Play and Pause song directly from the song list
- **Bottom Player Bar** – Persistent controls for play/pause, seek bar, and current/total time
- **Progress Bar** – Visual indicator synced with current playback location
- **Accessibility** – All UI controls have `contentDescription` set

---

## Technical Features

- Written in **Kotlin** for Android
- Uses **RecyclerView** for dynamic song listing
- **Custom Adapter** for song item view binding and control handling
- Utilizes **MediaPlayer API** to play and pause audio streams
- Real-time UI updates using SeekBar and Handler for progress
- **View types**: hidden views for media URLs and pause controls (per assignment requirements)
- Follows Material/standard UI patterns for Android
- Clean code with comments and modular structure

---

## Usage

**Running the App:**

1. Install on an Android device or emulator.
2. The main screen shows a list of songs.
3. **Play a song:** Tap the play button next to any track.
4. **Pause:** Tap the pause button in the row or in the bottom player bar.
5. **Seek:** Drag the progress bar to jump within a song.
6. **See time:** The current position and song length are shown in the bottom bar.

---

Built with 🎵 and a lot of ☕!
