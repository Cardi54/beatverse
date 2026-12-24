package com.beatverse.app.data

import com.beatverse.app.domain.model.*
import kotlin.random.Random

object PresetLibrary {
    val unlockableThemes = listOf(
        UnlockableTheme("cyber_neon", "Siber Neon", 1, 0xFF9D4EDD, 0xFF3A86FF, 0xFF00F5D4),
        UnlockableTheme("sunset_synth", "Gün Batımı", 2, 0xFFFF6D00, 0xFFE63946, 0xFFFFBE0B),
        UnlockableTheme("arctic_pulse", "Kutup Turkuazı", 3, 0xFF00F5D4, 0xFF00BBF9, 0xFF9B5DE5),
        UnlockableTheme("obsidian_gold", "Obsidyen Altın", 4, 0xFFFF9E00, 0xFF7209B7, 0xFF4CC9F0)
    )

    val allPatches: List<SoundPatch> = MusicGenre.entries.flatMap { genre ->
        val g = genre.name.lowercase()
        val bf = when (genre) {
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> 49f
            MusicGenre.LO_FI, MusicGenre.HIP_HOP, MusicGenre.REGGAETON -> 55f
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC, MusicGenre.AFROBEAT -> 65f
            MusicGenre.SYNTHWAVE, MusicGenre.ANATOLIAN -> 58f
            MusicGenre.AMBIENT, MusicGenre.CINEMATIC -> 44f
            MusicGenre.EXPERIMENTAL -> 73f
        }
        val lf = bf * 4f

        val extra5: List<SoundPatch> = if (genre == MusicGenre.PHONK) {
            listOf(
                SoundPatch("${g}_bell1", "Phonk 808 Cowbell", genre, InstrumentRole.PLUCK, SynthType.COWBELL_808, 540f, 220f, 0.8f),
                SoundPatch("${g}_bell2", "Phonk Drift Bell", genre, InstrumentRole.PLUCK, SynthType.COWBELL_DRIFT, 620f, 280f, 0.85f),
                SoundPatch("${g}_bell3", "Phonk Dark FM Bell", genre, InstrumentRole.PLUCK, SynthType.BELL_FM_DARK, 392f, 360f, 0.6f),
                SoundPatch("${g}_bell4", "Phonk Chorus Bell", genre, InstrumentRole.PLUCK, SynthType.BELL_CHORUS, 523f, 440f, 0.7f),
                SoundPatch("${g}_bell5", "Phonk Metallic Arp", genre, InstrumentRole.PLUCK, SynthType.BELL_METALLIC_ARP, 784f, 260f, 0.9f)
            )
        } else {
            val bellType = if (genre in listOf(MusicGenre.TRAP, MusicGenre.DRILL)) SynthType.BELL_FM_DARK else SynthType.PLUCK_BELL
            val strType = if (genre == MusicGenre.ANATOLIAN) SynthType.OUD_PLUCK else if (genre == MusicGenre.AFROBEAT) SynthType.MARIMBA_FM else SynthType.PLUCK_GUITAR
            val keyType = if (genre in listOf(MusicGenre.LO_FI, MusicGenre.HIP_HOP)) SynthType.EP_RHODES else if (genre in listOf(MusicGenre.AMBIENT, MusicGenre.CINEMATIC)) SynthType.CHOIR_PAD else SynthType.SYNTH_SUPERSAW
            listOf(
                SoundPatch("${g}_lead1", "${genre.title} Keys/Choir", genre, InstrumentRole.SYNTH, keyType, lf, 540f, 0.65f),
                SoundPatch("${g}_lead2", if (genre == MusicGenre.ANATOLIAN) "Anatolian Ud" else if (genre == MusicGenre.AFROBEAT) "Afro Kalimba" else "${genre.title} Guitar", genre, InstrumentRole.PLUCK, strType, lf * 1.25f, 480f, 0.72f),
                SoundPatch("${g}_lead3", "${genre.title} Bell", genre, InstrumentRole.PLUCK, bellType, lf * 1.5f, 340f, 0.75f),
                SoundPatch("${g}_lead4", "${genre.title} Brass", genre, InstrumentRole.SYNTH, SynthType.BRASS_CINEMATIC, lf * 0.75f, 580f, 0.65f),
                SoundPatch("${g}_lead5", "${genre.title} Shimmer", genre, InstrumentRole.PLUCK, SynthType.BELL_CHORUS, lf * 2.0f, 420f, 0.8f)
            )
        }

        listOf(
            SoundPatch("${g}_kick", "${genre.title} Kick Punch", genre, InstrumentRole.KICK,
                if (genre in listOf(MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK)) SynthType.KICK_808 else SynthType.KICK_PUNCH,
                bf, if (genre in listOf(MusicGenre.TRAP, MusicGenre.PHONK)) 380f else 230f, 0.7f),
            SoundPatch("${g}_kick2", "${genre.title} Deep/Crunch Kick", genre, InstrumentRole.KICK,
                if (genre in listOf(MusicGenre.PHONK, MusicGenre.DRILL, MusicGenre.EXPERIMENTAL)) SynthType.KICK_DISTORTED else SynthType.KICK_SUB_DEEP,
                bf * 0.92f, 340f, 0.8f),
            SoundPatch("${g}_snare", "${genre.title} Snare", genre, InstrumentRole.SNARE,
                when (genre) { MusicGenre.ANATOLIAN -> SynthType.DARBUKA_TEK; MusicGenre.LO_FI, MusicGenre.AMBIENT -> SynthType.SNARE_LOFI; MusicGenre.TRAP, MusicGenre.PHONK, MusicGenre.DRILL -> SynthType.SNARE_TRAP; else -> SynthType.SNARE_CRISP },
                185f, 175f, 0.7f),
            SoundPatch("${g}_perc", if (genre == MusicGenre.ANATOLIAN) "Anatolian Darbuka Düm" else "${genre.title} Rimshot", genre, InstrumentRole.SNARE,
                if (genre == MusicGenre.ANATOLIAN) SynthType.DARBUKA_DUM else SynthType.RIMSHOT,
                if (genre == MusicGenre.ANATOLIAN) 115f else 480f, 160f, 0.75f),
            SoundPatch("${g}_hh", "${genre.title} Closed Hat", genre, InstrumentRole.HI_HAT, SynthType.HIHAT_CLOSED, 7200f, 65f, 0.8f),
            SoundPatch("${g}_hh2", "${genre.title} Open Hat", genre, InstrumentRole.HI_HAT, SynthType.HIHAT_OPEN, 6400f, 185f, 0.85f),
            SoundPatch("${g}_shaker", "${genre.title} Shaker", genre, InstrumentRole.HI_HAT, SynthType.SHAKER, 4800f, 110f, 0.7f),
            SoundPatch("${g}_clap", "${genre.title} Clap", genre, InstrumentRole.CLAP, SynthType.CLAP, 1200f, 190f, 0.7f),
            SoundPatch("${g}_bass", "${genre.title} Sub Bass", genre, InstrumentRole.BASS,
                if (genre in listOf(MusicGenre.DRILL, MusicGenre.PHONK, MusicGenre.SYNTHWAVE)) SynthType.BASS_REESE else SynthType.BASS_SUB,
                bf, 340f, 0.55f),
            SoundPatch("${g}_bass2", "${genre.title} Acid/Pluck Bass", genre, InstrumentRole.BASS,
                if (genre in listOf(MusicGenre.HOUSE, MusicGenre.ELECTRONIC)) SynthType.BASS_ACID else if (genre in listOf(MusicGenre.EXPERIMENTAL, MusicGenre.DRILL)) SynthType.BASS_FM_GROWLER else SynthType.BASS_PLUCK,
                bf * 1.25f, 290f, 0.78f),
            SoundPatch("${g}_synth", "${genre.title} Main Synth", genre, InstrumentRole.SYNTH,
                if (genre in listOf(MusicGenre.LO_FI, MusicGenre.AMBIENT)) SynthType.SYNTH_WARM else SynthType.SYNTH_SAW,
                lf, 450f, 0.65f),
            SoundPatch("${g}_fx", "${genre.title} Atmosfer", genre, InstrumentRole.FX,
                when (genre) { MusicGenre.LO_FI, MusicGenre.HIP_HOP -> SynthType.FX_VINYL; MusicGenre.CINEMATIC, MusicGenre.AMBIENT, MusicGenre.ANATOLIAN -> SynthType.FX_CINEMATIC; else -> SynthType.FX_RISER },
                330f, 650f, 0.5f)
        ) + extra5.take(5)
    }

    fun patchesForGenre(genre: MusicGenre): List<SoundPatch> = allPatches.filter { it.genre == genre }
    fun findPatch(id: String): SoundPatch = allPatches.find { it.id == id } ?: allPatches.first()

    fun composeSmartGroove(genre: MusicGenre, label: String, seed: Long = System.currentTimeMillis()): BeatPattern {
        val rng = Random(seed)
        val g = genre.name.lowercase()
        val kicks = when (genre) {
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC, MusicGenre.REGGAETON -> listOf(
                listOf(true,false,false,false, true,false,false,false, true,false,false,false, true,false,false,false),
                listOf(true,false,false,false, true,false,false,true, true,false,false,false, true,false,false,false)
            )
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> listOf(
                listOf(true,false,false,true, false,false,false,false, false,false,true,false, false,false,true,false),
                listOf(true,false,false,false, false,false,true,false, false,true,false,false, true,false,false,false)
            )
            MusicGenre.AFROBEAT, MusicGenre.ANATOLIAN -> listOf(
                listOf(true,false,false,true, false,false,true,false, true,false,false,false, false,true,false,false),
                listOf(true,false,false,false, false,false,true,false, false,false,true,false, true,false,false,false)
            )
            else -> listOf(
                listOf(true,false,false,false, false,false,true,false, true,false,false,false, false,false,false,false),
                listOf(true,false,false,true, false,false,false,false, true,false,true,false, false,false,false,false)
            )
        }.random(rng)

        val snares = when (genre) {
            MusicGenre.REGGAETON -> listOf(false,false,false,true, false,false,true,false, false,false,false,true, false,false,true,false)
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> listOf(false,false,false,false, false,false,false,false, true,false,false,false, false,false,false,false)
            else -> listOf(false,false,false,false, true,false,false,false, false,false,false,false, true,false,false, rng.nextBoolean())
        }

        val hats = when (genre) {
            MusicGenre.HOUSE, MusicGenre.SYNTHWAVE -> listOf(false,false,true,false, false,false,true,false, false,false,true,false, false,false,true,false)
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> listOf(
                listOf(true,true,true,false, true,false,true,true, true,false,true,true, true,false,true,false),
                listOf(true,false,true,true, true,true,true,false, true,false,true,true, false,true,true,true)
            ).random(rng)
            else -> listOf(true,false,true,false, true,false,true,false, true,false,true,false, true,false,true,false)
        }

        // Kick ile kilitlenen Bass çizgisi
        val bassSteps = kicks.mapIndexed { idx, k -> k || (idx in listOf(6, 10, 14) && rng.nextFloat() > 0.55f) }
        val clapSteps = List(16) { it == 12 || (genre == MusicGenre.HOUSE && it == 4) }

        // Soru-Cevap (Call & Response) uyumlu akor & melodi kalıpları
        val melTemplates = listOf(
            listOf(0,-1,4,-1, 6,-1,7,-1, 1,-1,5,-1, 8,-1,6,-1),
            listOf(0,-1,-1,7, -1,6,-1,-1, 2,-1,-1,8, -1,9,7,-1),
            listOf(0,4,-1,6, -1,7,8,-1, 3,7,-1,9, -1,8,6,-1),
            listOf(0,-1,5,6, 4,-1,-1,-1, 1,-1,7,8, 6,-1,5,-1)
        )
        val melody = melTemplates.random(rng)

        val genrePool = patchesForGenre(genre)
        val kickPatch = genrePool.filter { it.role == InstrumentRole.KICK }.random(rng).id
        val snarePatch = genrePool.filter { it.role == InstrumentRole.SNARE }.random(rng).id
        val hatPatch = genrePool.filter { it.role == InstrumentRole.HI_HAT }.random(rng).id
        val bassPatch = genrePool.filter { it.role == InstrumentRole.BASS }.random(rng).id
        val synthPatch = genrePool.filter { it.role == InstrumentRole.SYNTH }.random(rng).id
        val pluckPatch = genrePool.filter { it.role == InstrumentRole.PLUCK }.random(rng).id

        val tracks = listOf(
            TrackState(InstrumentRole.KICK, kickPatch, kicks, 0.9f),
            TrackState(InstrumentRole.SNARE, snarePatch, snares, 0.85f),
            TrackState(InstrumentRole.HI_HAT, hatPatch, hats, 0.65f),
            TrackState(InstrumentRole.CLAP, "${g}_clap", clapSteps, 0.72f),
            TrackState(InstrumentRole.BASS, bassPatch, bassSteps, 0.85f),
            TrackState(InstrumentRole.SYNTH, synthPatch, listOf(true,false,false,false, false,false,false,false, true,false,false,false, false,false,false,false), 0.62f),
            TrackState(InstrumentRole.PLUCK, pluckPatch, listOf(false,false,true,false, false,true,false,false, false,false,true,false, false,true,false,false), 0.72f),
            TrackState(InstrumentRole.FX, "${g}_fx", List(16) { it == 0 }, 0.5f)
        )
        return BeatPattern(label, tracks, melody)
    }

    fun createDefaultProject(genre: MusicGenre = MusicGenre.LO_FI, name: String = "${genre.title} Beat"): BeatProject {
        val pA = composeSmartGroove(genre, "A", genre.ordinal * 101L + 1)
        val pB = composeSmartGroove(genre, "B", genre.ordinal * 101L + 2)
        val pC = composeSmartGroove(genre, "C", genre.ordinal * 101L + 3)
        val pD = composeSmartGroove(genre, "D", genre.ordinal * 101L + 4)
        return BeatProject(
            name = name, genre = genre, bpm = genre.defaultBpm,
            patterns = listOf(pA, pB, pC, pD), activePatternIndex = 1, scaleMode = if (genre == MusicGenre.ANATOLIAN) ScaleMode.HICAZ else ScaleMode.MINOR,
            cover = CoverDesign(title = name, collection = genre.title, paletteIndex = genre.ordinal % 4)
        )
    }

    val playgroundPresets: List<PlaygroundPreset> = listOf(
        PlaygroundPreset("pg_drum_lofi", "Lo-Fi Boom Bap", MusicGenre.LO_FI, "Davul",
            mapOf(InstrumentRole.KICK to listOf(true,false,false,false,false,false,true,false,true,false,false,false,false,false,false,false),
                InstrumentRole.SNARE to listOf(false,false,false,false,true,false,false,false,false,false,false,false,true,false,false,false),
                InstrumentRole.HI_HAT to listOf(true,false,true,false,true,false,true,false,true,false,true,false,true,false,true,false),
                InstrumentRole.CLAP to List(16) { false }),
            mapOf(InstrumentRole.KICK to "lo_fi_kick", InstrumentRole.SNARE to "lo_fi_snare", InstrumentRole.HI_HAT to "lo_fi_hh")),
        PlaygroundPreset("pg_drum_trap", "Trap 808 Bounce", MusicGenre.TRAP, "Davul",
            mapOf(InstrumentRole.KICK to listOf(true,false,false,true,false,false,false,false,false,false,true,false,false,false,false,false),
                InstrumentRole.SNARE to listOf(false,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.HI_HAT to listOf(true,true,true,false,true,false,true,true,true,false,true,true,true,false,true,false),
                InstrumentRole.CLAP to listOf(false,false,false,false,false,false,false,false,true,false,false,false,false,false,true,false)),
            mapOf(InstrumentRole.KICK to "trap_kick", InstrumentRole.SNARE to "trap_snare", InstrumentRole.HI_HAT to "trap_hh", InstrumentRole.CLAP to "trap_clap")),
        PlaygroundPreset("pg_drum_anatolian", "Anadolu Darbuka", MusicGenre.ANATOLIAN, "Davul",
            mapOf(InstrumentRole.KICK to listOf(true,false,false,false,false,false,true,false,true,false,false,false,false,false,false,false),
                InstrumentRole.SNARE to listOf(false,false,true,false,true,false,false,false,false,false,true,false,true,false,true,false),
                InstrumentRole.HI_HAT to listOf(true,false,true,false,true,false,true,false,true,false,true,false,true,false,true,false),
                InstrumentRole.CLAP to listOf(false,false,false,false,true,false,false,false,false,false,false,false,true,false,false,false)),
            mapOf(InstrumentRole.KICK to "anatolian_kick", InstrumentRole.SNARE to "anatolian_snare", InstrumentRole.HI_HAT to "anatolian_shaker", InstrumentRole.CLAP to "anatolian_perc")),
        PlaygroundPreset("pg_drum_reggaeton", "Dembow Ritim", MusicGenre.REGGAETON, "Davul",
            mapOf(InstrumentRole.KICK to listOf(true,false,false,false,true,false,false,false,true,false,false,false,true,false,false,false),
                InstrumentRole.SNARE to listOf(false,false,false,true,false,false,true,false,false,false,false,true,false,false,true,false),
                InstrumentRole.HI_HAT to listOf(true,false,true,false,true,false,true,false,true,false,true,false,true,false,true,false),
                InstrumentRole.CLAP to List(16) { false }),
            mapOf(InstrumentRole.KICK to "reggaeton_kick", InstrumentRole.SNARE to "reggaeton_perc", InstrumentRole.HI_HAT to "reggaeton_shaker")),
        PlaygroundPreset("pg_bass_sub", "Derin Sub Bass", MusicGenre.HIP_HOP, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,false,false,false,false,true,false,true,false,false,false,false,true,false,false)),
            mapOf(InstrumentRole.BASS to "hip_hop_bass")),
        PlaygroundPreset("pg_bass_acid", "Acid 303 Groove", MusicGenre.HOUSE, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,true,false,false,true,true,false,true,false,false,true,false,true,false,true)),
            mapOf(InstrumentRole.BASS to "house_bass2")),
        PlaygroundPreset("pg_bass_phonk", "Phonk Drift Bass", MusicGenre.PHONK, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,false,true,false,false,true,false,false,true,false,false,true,false,false,false)),
            mapOf(InstrumentRole.BASS to "phonk_bass")),
        PlaygroundPreset("pg_mel_rhodes", "Sıcak Rhodes Akor", MusicGenre.LO_FI, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.PLUCK to listOf(false,false,true,false,false,true,false,false,false,false,true,false,false,true,false,false)),
            mapOf(InstrumentRole.SYNTH to "lo_fi_lead1", InstrumentRole.PLUCK to "lo_fi_lead2")),
        PlaygroundPreset("pg_mel_oud", "Anadolu Ud & Yaylı", MusicGenre.ANATOLIAN, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.PLUCK to listOf(true,false,false,true,false,false,true,false,false,true,false,false,true,false,true,false)),
            mapOf(InstrumentRole.SYNTH to "anatolian_synth", InstrumentRole.PLUCK to "anatolian_lead2")),
        PlaygroundPreset("pg_mel_phonk", "Phonk Drift Bell", MusicGenre.PHONK, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,true,false,false,false,true,false,false,false,true,false,false,false),
                InstrumentRole.PLUCK to listOf(true,false,true,false,false,true,true,false,true,false,true,false,false,true,false,true)),
            mapOf(InstrumentRole.SYNTH to "phonk_synth", InstrumentRole.PLUCK to "phonk_bell2")),
        PlaygroundPreset("pg_fx_vinyl", "Vinil Çıtırtısı", MusicGenre.LO_FI, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false)),
            mapOf(InstrumentRole.FX to "lo_fi_fx")),
        PlaygroundPreset("pg_fx_cinematic", "Sinematik Koro & Doku", MusicGenre.CINEMATIC, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,false,false,false,false,true,false,false,false)),
            mapOf(InstrumentRole.FX to "cinematic_fx"))
    )
}
