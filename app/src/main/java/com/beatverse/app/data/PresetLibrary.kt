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
            MusicGenre.TRAP, MusicGenre.DRILL -> 49f
            MusicGenre.LO_FI, MusicGenre.HIP_HOP -> 55f
            MusicGenre.HOUSE, MusicGenre.ELECTRONIC -> 65f
            MusicGenre.SYNTHWAVE -> 58f
            MusicGenre.AMBIENT, MusicGenre.CINEMATIC -> 44f
            MusicGenre.EXPERIMENTAL -> 73f
        }
        val leadFreq = bassFreq * 4f
        listOf(
            SoundPatch("${g}_kick", "${genre.title} Kick", genre, InstrumentRole.KICK,
                if (genre in listOf(MusicGenre.TRAP, MusicGenre.DRILL, MusicGenre.HIP_HOP)) SynthType.KICK_808 else SynthType.KICK_PUNCH,
                if (genre == MusicGenre.LO_FI) 52f else 58f, if (genre == MusicGenre.TRAP) 380f else 220f, 0.7f),
            SoundPatch("${g}_snare", "${genre.title} Snare", genre, InstrumentRole.SNARE,
                if (genre in listOf(MusicGenre.LO_FI, MusicGenre.AMBIENT)) SynthType.SNARE_LOFI else SynthType.SNARE_CRISP,
                185f, 170f, if (genre == MusicGenre.LO_FI) 0.35f else 0.75f),
            SoundPatch("${g}_hh", "${genre.title} Hi-Hat", genre, InstrumentRole.HI_HAT,
                if (genre == MusicGenre.HOUSE) SynthType.HIHAT_OPEN else SynthType.HIHAT_CLOSED,
                7200f, if (genre == MusicGenre.HOUSE) 160f else 65f, 0.8f),
            SoundPatch("${g}_clap", "${genre.title} Clap", genre, InstrumentRole.CLAP, SynthType.CLAP, 1200f, 190f, 0.7f),
            SoundPatch("${g}_bass", "${genre.title} Bass", genre, InstrumentRole.BASS,
                if (genre in listOf(MusicGenre.DRILL, MusicGenre.SYNTHWAVE, MusicGenre.ELECTRONIC)) SynthType.BASS_REESE else SynthType.BASS_SUB,
                bassFreq, 340f, 0.55f),
            SoundPatch("${g}_synth", "${genre.title} Synth", genre, InstrumentRole.SYNTH,
                if (genre in listOf(MusicGenre.LO_FI, MusicGenre.AMBIENT, MusicGenre.CINEMATIC)) SynthType.SYNTH_WARM else SynthType.SYNTH_SAW,
                leadFreq, 420f, 0.65f),
            SoundPatch("${g}_pluck", "${genre.title} Pluck", genre, InstrumentRole.PLUCK,
                if (genre == MusicGenre.EXPERIMENTAL || genre == MusicGenre.ELECTRONIC) SynthType.ARP_CHIP else SynthType.PLUCK_BELL,
                leadFreq * 1.5f, 280f, 0.75f),
            SoundPatch("${g}_fx", "${genre.title} Atmosfer", genre, InstrumentRole.FX,
                when (genre) {
                    MusicGenre.LO_FI, MusicGenre.HIP_HOP -> SynthType.FX_VINYL
                    MusicGenre.CINEMATIC, MusicGenre.AMBIENT -> SynthType.FX_CINEMATIC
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
            MusicGenre.TRAP, MusicGenre.DRILL -> listOf(true,false,false,true, false,false,false,false, false,false,true,false, false,false,false,false)
            else -> listOf(true,false,false,false, false,false,true,false, true,false,false,false, false,false,false,false)
        }
        val baseSnare = listOf(false,false,false,false, true,false,false,false, false,false,false,false, true,false,false,false)
        val baseHh = if (genre == MusicGenre.TRAP || genre == MusicGenre.DRILL) {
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
                TrackState(InstrumentRole.PLUCK, "${g}_pluck", listOf(true,false,false,true, false,false,true,false, false,true,false,false, true,false,false,false), volume = 0.65f),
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
        PlaygroundPreset("pg_drum_house", "4/4 Kulüp Ritmi", MusicGenre.HOUSE, "Davul",
            mapOf(InstrumentRole.KICK to listOf(true,false,false,false,true,false,false,false,true,false,false,false,true,false,false,false),
                InstrumentRole.SNARE to List(16) { false },
                InstrumentRole.HI_HAT to listOf(false,false,true,false,false,false,true,false,false,false,true,false,false,false,true,false),
                InstrumentRole.CLAP to listOf(false,false,false,false,true,false,false,false,false,false,false,false,true,false,false,false)),
            mapOf(InstrumentRole.KICK to "house_kick", InstrumentRole.HI_HAT to "house_hh", InstrumentRole.CLAP to "house_clap")),
        PlaygroundPreset("pg_bass_sub", "Derin Sub Bass", MusicGenre.HIP_HOP, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,false,false,false,false,true,false,true,false,false,false,false,true,false,false)),
            mapOf(InstrumentRole.BASS to "hip_hop_bass")),
        PlaygroundPreset("pg_bass_synthwave", "Retro Rolling Bass", MusicGenre.SYNTHWAVE, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,true,false,true,false,true,false,true,false,true,false,true,false,true,false)),
            mapOf(InstrumentRole.BASS to "synthwave_bass")),
        PlaygroundPreset("pg_bass_drill", "Drill Glide Bass", MusicGenre.DRILL, "Bass",
            mapOf(InstrumentRole.BASS to listOf(true,false,false,true,false,false,false,true,false,false,true,false,false,false,true,false)),
            mapOf(InstrumentRole.BASS to "drill_bass")),
        PlaygroundPreset("pg_mel_lofi", "Sıcak Lo-Fi Akor", MusicGenre.LO_FI, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false),
                InstrumentRole.PLUCK to listOf(false,false,true,false,false,true,false,false,false,false,true,false,false,true,false,false)),
            mapOf(InstrumentRole.SYNTH to "lo_fi_synth", InstrumentRole.PLUCK to "lo_fi_pluck")),
        PlaygroundPreset("pg_mel_electro", "Neon Arpeggio", MusicGenre.ELECTRONIC, "Melodi",
            mapOf(InstrumentRole.SYNTH to listOf(true,false,false,false,true,false,false,false,true,false,false,false,true,false,false,false),
                InstrumentRole.PLUCK to listOf(true,false,true,true,false,true,true,false,true,false,true,true,false,true,false,true)),
            mapOf(InstrumentRole.SYNTH to "electronic_synth", InstrumentRole.PLUCK to "electronic_pluck")),
        PlaygroundPreset("pg_fx_vinyl", "Vinil Çıtırtısı", MusicGenre.LO_FI, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,true,false,false,false,false,false,false,false)),
            mapOf(InstrumentRole.FX to "lo_fi_fx")),
        PlaygroundPreset("pg_fx_cinematic", "Sinematik Yükseliş", MusicGenre.CINEMATIC, "Atmosfer",
            mapOf(InstrumentRole.FX to listOf(true,false,false,false,false,false,false,false,false,false,false,false,true,false,false,false)),
            mapOf(InstrumentRole.FX to "cinematic_fx"))
    )
}
