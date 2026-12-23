package com.beatverse.app.data

import com.beatverse.app.domain.model.*

object PresetLibrary {
    val unlockableThemes = listOf(
        UnlockableTheme("cyber_neon", "Siber Neon", 1, 0xFF9D4EDD, 0xFF3A86FF, 0xFF00F5D4),
        UnlockableTheme("sunset_synth", "Gün Batımı", 2, 0xFFFF6D00, 0xFFE63946, 0xFFFFBE0B),
        UnlockableTheme("arctic_pulse", "Kutup Turkuazı", 3, 0xFF00F5D4, 0xFF00BBF9, 0xFF9B5DE5),
        UnlockableTheme("obsidian_gold", "Obsidyen Altın", 4, 0xFFFF9E00, 0xFF7209B7, 0xFF4CC9F0)
    )

    val allPatches: List<SoundPatch> = MusicGenre.entries.flatMap { genre ->
        val g = genre.name.lowercase()
        val bassFreq = when (genre) {
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> 49f
            MusicGenre.LO_FI, MusicGenre.HIP_HOP, MusicGenre.REGGAETON -> 55f
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC, MusicGenre.AFROBEAT -> 65f
            MusicGenre.SYNTHWAVE, MusicGenre.ANATOLIAN -> 58f
            MusicGenre.AMBIENT, MusicGenre.CINEMATIC -> 44f
            MusicGenre.EXPERIMENTAL -> 73f
        }
        val leadFreq = bassFreq * 4f
        val percPatch = when (genre) {
            MusicGenre.ANATOLIAN -> SoundPatch("${g}_perc", "Anatolian Darbuka Düm", genre, InstrumentRole.SNARE, SynthType.DARBUKA_DUM, 115f, 240f, 0.7f)
            MusicGenre.PHONK -> SoundPatch("${g}_perc", "Phonk 808 Cowbell", genre, InstrumentRole.PLUCK, SynthType.COWBELL_PHONK, 540f, 210f, 0.8f)
            MusicGenre.AFROBEAT, MusicGenre.REGGAETON -> SoundPatch("${g}_perc", "${genre.title} Rimshot", genre, InstrumentRole.SNARE, SynthType.RIMSHOT, 480f, 110f, 0.8f)
            else -> SoundPatch("${g}_perc", "${genre.title} Tom Perc", genre, InstrumentRole.SNARE, SynthType.TOM_PERC, 130f, 200f, 0.6f)
        }
        val secondMelody = when (genre) {
            MusicGenre.ANATOLIAN -> SoundPatch("${g}_lead2", "Anatolian Ud Pluck", genre, InstrumentRole.PLUCK, SynthType.OUD_PLUCK, leadFreq * 1.25f, 520f, 0.7f)
            MusicGenre.AFROBEAT -> SoundPatch("${g}_lead2", "Afro Kalimba FM", genre, InstrumentRole.PLUCK, SynthType.MARIMBA_FM, leadFreq * 1.5f, 340f, 0.7f)
            MusicGenre.LO_FI, MusicGenre.HIP_HOP -> SoundPatch("${g}_lead2", "${genre.title} Rhodes EP", genre, InstrumentRole.SYNTH, SynthType.EP_RHODES, leadFreq, 560f, 0.6f)
            MusicGenre.CINEMATIC, MusicGenre.AMBIENT -> SoundPatch("${g}_lead2", "${genre.title} Brass", genre, InstrumentRole.SYNTH, SynthType.BRASS_CINEMATIC, leadFreq * 0.75f, 650f, 0.6f)
            else -> SoundPatch("${g}_lead2", "${genre.title} Guitar", genre, InstrumentRole.PLUCK, SynthType.PLUCK_GUITAR, leadFreq, 480f, 0.7f)
        }
        val mainSynth = when (genre) {
            MusicGenre.LO_FI, MusicGenre.HIP_HOP -> SynthType.EP_RHODES
            MusicGenre.CINEMATIC, MusicGenre.AMBIENT -> SynthType.STRINGS_ENSEMBLE
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC, MusicGenre.SYNTHWAVE -> SynthType.SYNTH_SUPERSAW
            else -> SynthType.SYNTH_WARM
        }
        val mainBass = when (genre) {
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC -> SynthType.BASS_ACID
            MusicGenre.DRILL, MusicGenre.SYNTHWAVE, MusicGenre.PHONK -> SynthType.BASS_REESE
            else -> SynthType.BASS_SUB
        }
        listOf(
            SoundPatch("${g}_kick", "${genre.title} Kick", genre, InstrumentRole.KICK,
                if (genre in listOf(MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.HIP_HOP, MusicGenre.PHONK)) SynthType.KICK_808 else SynthType.KICK_PUNCH,
                if (genre == MusicGenre.LO_FI) 52f else 58f, if (genre == MusicGenre.TRAP || genre == MusicGenre.PHONK) 380f else 230f, 0.7f),
            SoundPatch("${g}_snare", "${genre.title} Snare", genre, InstrumentRole.SNARE,
                when (genre) {
                    MusicGenre.ANATOLIAN -> SynthType.DARBUKA_TEK
                    MusicGenre.LO_FI, MusicGenre.AMBIENT -> SynthType.SNARE_LOFI
                    else -> SynthType.SNARE_CRISP
                }, 185f, 175f, if (genre == MusicGenre.LO_FI) 0.35f else 0.75f),
            SoundPatch("${g}_hh", "${genre.title} Hi-Hat", genre, InstrumentRole.HI_HAT,
                if (genre == MusicGenre.HOUSE) SynthType.HIHAT_OPEN else SynthType.HIHAT_CLOSED,
                7200f, if (genre == MusicGenre.HOUSE) 160f else 65f, 0.8f),
            SoundPatch("${g}_clap", "${genre.title} Clap", genre, InstrumentRole.CLAP, SynthType.CLAP, 1200f, 190f, 0.7f),
            SoundPatch("${g}_shaker", "${genre.title} Shaker", genre, InstrumentRole.HI_HAT, SynthType.SHAKER, 4800f, 110f, 0.7f),
            percPatch,
            SoundPatch("${g}_bass", "${genre.title} Bass", genre, InstrumentRole.BASS, mainBass, bassFreq, 340f, 0.55f),
            SoundPatch("${g}_acid", "${genre.title} Acid Bass", genre, InstrumentRole.BASS, SynthType.BASS_ACID, bassFreq * 1.25f, 300f, 0.75f),
            SoundPatch("${g}_synth", "${genre.title} Synth", genre, InstrumentRole.SYNTH, mainSynth, leadFreq, 460f, 0.65f),
            SoundPatch("${g}_pluck", "${genre.title} Pluck", genre, InstrumentRole.PLUCK,
                if (genre == MusicGenre.EXPERIMENTAL || genre == MusicGenre.ELECTRONIC) SynthType.ARP_CHIP else SynthType.PLUCK_BELL,
                leadFreq * 1.5f, 290f, 0.75f),
            secondMelody,
            SoundPatch("${g}_fx", "${genre.title} Atmosfer", genre, InstrumentRole.FX,
                when (genre) {
                    MusicGenre.LO_FI, MusicGenre.HIP_HOP -> SynthType.FX_VINYL
                    MusicGenre.CINEMATIC, MusicGenre.AMBIENT, MusicGenre.ANATOLIAN -> SynthType.FX_CINEMATIC
                    else -> SynthType.FX_RISER
                }, 330f, 650f, 0.5f)
        )
    }

    fun patchesForGenre(genre: MusicGenre): List<SoundPatch> = allPatches.filter { it.genre == genre }
    fun findPatch(id: String): SoundPatch = allPatches.find { it.id == id } ?: allPatches.first()

    fun createDefaultProject(genre: MusicGenre = MusicGenre.LO_FI, name: String = "${genre.title} Beat"): BeatProject {
        val g = genre.name.lowercase()
        val baseKick = when (genre) {
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC -> listOf(true,false,false,false, true,false,false,false, true,false,false,false, true,false,false,false)
            MusicGenre.REGGAETON -> listOf(true,false,false,false, true,false,false,false, true,false,false,false, true,false,false,false)
            MusicGenre.AFROBEAT -> listOf(true,false,false,false, false,false,true,false, false,false,true,false, false,false,false,false)
            MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK -> listOf(true,false,false,true, false,false,false,false, false,false,true,false, false,false,false,false)
            else -> listOf(true,false,false,false, false,false,true,false, true,false,false,false, false,false,false,false)
        }
        val baseSnare = if (genre == MusicGenre.REGGAETON) {
            listOf(false,false,false,true, false,false,true,false, false,false,false,true, false,false,true,false)
        } else listOf(false,false,false,false, true,false,false,false, false,false,false,false, true,false,false,false)
        val baseHh = if (genre in listOf(MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.PHONK)) {
            listOf(true,false,true,true, true,false,true,false, true,true,true,false, true,false,true,true)
        } else listOf(true,false,true,false, true,false,true,false, true,false,true,false, true,false,true,false)
        val baseBass = listOf(true,false,false,false, false,false,true,false, false,false,true,false, false,false,false,false)

        fun buildTracks(kick: List<Boolean>, snare: List<Boolean>, hh: List<Boolean>, clap: List<Boolean>, bass: List<Boolean>, fxOnStart: Boolean): List<TrackState> =
            listOf(
                TrackState(InstrumentRole.KICK, "${g}_kick", kick),
                TrackState(InstrumentRole.SNARE, "${g}_snare", snare),
                TrackState(InstrumentRole.HI_HAT, "${g}_hh", hh, volume = 0.65f),
                TrackState(InstrumentRole.CLAP, "${g}_clap", clap, volume = 0.7f),
                TrackState(InstrumentRole.BASS, "${g}_bass", bass, volume = 0.8f),
                TrackState(InstrumentRole.SYNTH, "${g}_synth", List(16) { it == 0 || it == 8 }, volume = 0.6f),
                TrackState(InstrumentRole.PLUCK, "${g}_lead2", listOf(true,false,false,true, false,false,true,false, false,true,false,false, true,false,false,false), volume = 0.65f),
                TrackState(InstrumentRole.FX, "${g}_fx", List(16) { fxOnStart && it == 0 }, volume = 0.55f)
            )

        val pA = BeatPattern("A", buildTracks(baseKick, List(16) { false }, baseHh, List(16) { false }, baseBass, true), listOf(0,-1,-1,-1, -1,-1,-1,-1, 1,-1,-1,-1, -1,-1,-1,-1))
        val pB = BeatPattern("B", buildTracks(baseKick, baseSnare, baseHh, List(16) { it == 12 }, baseBass, false), listOf(0,-1,4,-1, -1,-1,6,-1, 2,-1,-1,7, -1,-1,5,-1))
        val pC = BeatPattern("C", buildTracks(baseKick, baseSnare, List(16) { true }, listOf(false,false,false,false, true,false,false,false, false,false,false,false, true,false,true,false), baseBass, true), listOf(0,-1,8,-1, 1,-1,9,-1, 2,-1,10,-1, 3,-1,7,-1))
        val pD = BeatPattern("D", buildTracks(List(16) { it == 0 || it == 8 }, List(16) { it == 12 }, List(16) { it % 4 == 2 }, List(16) { false }, List(16) { it == 0 }, true), listOf(3,-1,-1,-1, 5,-1,-1,-1, 1,-1,-1,-1, 4,-1,-1,-1))

        return BeatProject(
            name = name, genre = genre, bpm = genre.defaultBpm,
            patterns = listOf(pA, pB, pC, pD), activePatternIndex = 1,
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
            mapOf(InstrumentRole.BASS to "house_acid")),
        PlaygroundPreset("pg_bass_phonk", "Phonk Reese Bass", MusicGenre.PHONK, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,false,true,false,false,true,false,false,true,false,false,true,false,false,false)),
            mapOf(InstrumentRole.BASS to "phonk_bass")),
        PlaygroundPreset("pg_mel_rhodes", "Sıcak Rhodes Akor", MusicGenre.LO_FI, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.PLUCK to listOf(false,false,true,false,false,true,false,false,false,false,true,false,false,true,false,false)),
            mapOf(InstrumentRole.SYNTH to "lo_fi_synth", InstrumentRole.PLUCK to "lo_fi_lead2")),
        PlaygroundPreset("pg_mel_oud", "Anadolu Ud & Yaylı", MusicGenre.ANATOLIAN, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.PLUCK to listOf(true,false,false,true,false,false,true,false,false,true,false,false,true,false,true,false)),
            mapOf(InstrumentRole.SYNTH to "anatolian_synth", InstrumentRole.PLUCK to "anatolian_lead2")),
        PlaygroundPreset("pg_mel_phonk", "Phonk Cowbell Melodi", MusicGenre.PHONK, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,true,false,false,false,true,false,false,false,true,false,false,false),
                InstrumentRole.PLUCK to listOf(true,false,true,false,false,true,true,false,true,false,true,false,false,true,false,true)),
            mapOf(InstrumentRole.SYNTH to "phonk_synth", InstrumentRole.PLUCK to "phonk_perc")),
        PlaygroundPreset("pg_fx_vinyl", "Vinil Çıtırtısı", MusicGenre.LO_FI, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false)),
            mapOf(InstrumentRole.FX to "lo_fi_fx")),
        PlaygroundPreset("pg_fx_cinematic", "Sinematik Brass & Doku", MusicGenre.CINEMATIC, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,false,false,false,false,true,false,false,false)),
            mapOf(InstrumentRole.FX to "cinematic_fx"))
    )
}
