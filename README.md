# Yogi Zen 🪷

<img src="icon_preview.png" width="120" align="right" />

**Calm in your pocket.** Breathing, nature sounds, a mala, guided yoga, and a five-pillar growth system with a journal, all under a night-sky
design. No ads, no account, works offline, and everything stays on your phone.

## 🌬️ Breathe
* A glowing orb grows as you breathe in and shrinks as you breathe out, easing in and out smoothly.
* 5 patterns:
  * 😌 Relax 4-7-8
  * ⬛ Box 4-4-4-4
  * 💓 Balance 5-5
  * ⚡ Energy 4-2
  * 🌙 Deep calm 4-2-8-2
* Sessions of 1, 3, 5, 10 or 15 minutes.
* Eyes-closed mode: a high bell means breathe in, a low bell means breathe out, and a soft vibration marks each phase.

## 🎧 Sounds: the surprise
**Every sound is made live by maths. There are no audio files in the app.**
* 9 sounds: 🌧️ Rain, 🌊 Ocean, 🍃 Wind, 🔥 Campfire, 🦗 Crickets, 💧 Stream, 🌫️ Deep (brown) noise, 🕉️ Om drone
  (136.1 Hz with harmonics), and 🔔 Singing bowl.
  * The building blocks are white, pink and brown noise, filters, slow waves and ringing sine tones.
  * Over 22,000 samples are calculated every second, so the sound never loops.
* Mix any of them, with a volume slider each.
* 7 ready mixes: 🌧️ Rainy night, 🏖️ Beach, 🛕 Temple, 🏕️ Campfire, 🏔️ Himalaya, 🎯 Deep focus, 😴 Sleep.
* Keeps playing with the screen off, with a Stop button in the notification.
* **Sleep timer** (15 min to 2 h) with a gentle 30-second fade-out.

## 📿 Mala
* 108 beads plus the pink guru bead. Counted beads glow gold, and a bell rings when you complete a round.
* Count by tapping, or with the **volume keys**, so your eyes can stay closed.
* Mantras: ॐ, ॐ नमः शिवाय, ॐ मणि पद्मे हूँ, हरे कृष्ण, ॐ गं गणपतये नमः, राम, and gratitude.
* Shows today's and all-time counts. Your place on the beads is remembered.

## 🧘 Flow: spoken, guided routines
The phone's own voice reads each step and a bell marks each change, so you can just listen and move.
* ☀️ **Surya Namaskar**: the 12 poses with their Sanskrit names, 1–12 rounds.
* 🌅 Morning stretch (6 min) · 💺 Desk break (4 min) · 👀 Eye relax (2½ min) · 🌙 Wind-down body scan for sleep
* 🔔 **Meditation timer**: 5–45 minutes, with an optional bell every 1, 5 or 10 minutes.
* Pause, skip or stop at any time. The routine pauses if you leave the tab.

## 🌱 Grow: the five pillars of a well-developed life
Motivation fades, but small daily actions build a person. Grow turns five life goals into **3 tiny actions a day per
pillar**: one core habit, plus two that change every day so it never gets boring.

| Pillar | Goal | Daily core habit |
|---|---|---|
| 💪 **Physical** | good sleep · healthy food · enough exercise | 😴 Sleep 7–8 h, in bed before 11 |
| 🧠 **Mental** | creativity · knowledge · rational thinking | 📚 Read or learn for 20 min |
| 🕉️ **Spiritual** | present moment · calm Buddha mind · grounded | 🌬️ 5 min of stillness (Breathe / Mala / Flow) |
| 🤝 **Relational** | win friends · understand people | ❤️ Make someone feel genuinely valued |
| 💰 **Financial** | earn · save · invest · no money worry | 🧾 Write down everything you spend |

* **My why**: your own reason for each pillar, shown every day. Tap it to edit. This is the anchor when motivation
  fades.
* **Balance wheel**: a pentagon of the last 7 days that shows your strongest pillar and the one that needs love.
* **Growth levels**: every action = 10 XP, from 🌰 Seed through 🌱 🌿 🪴 🌳 🌲 to ✨ **Bodhi tree**.
* A 🔥 streak per pillar, and a bell when a pillar is complete for the day.
* ⏰ **Morning nudge** (optional): a notification with one tiny step for your weakest pillar.
* Also on this tab: a daily affirmation, your practice numbers, a mood face per day, 3 good things, a note, a 30-day
  mood map and earlier days.

## Building
Put this folder in its own GitHub repository. **Actions** then builds **YogiZen.apk** and publishes it as Release `vNN`.
* Package `com.yogi.zen`, so it installs next to Yogi TV, AMMA and Yogi One.
* Signed with `yogizen.p12` (the same key as the others), so updates install over the old version.
* Kotlin, Android 5.0+. The only libraries are AndroidX core and appcompat; all sound is synthesized in `Synth.kt`.
