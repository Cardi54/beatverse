package com.beatverse.app.domain.model

enum class MusicGenre(val title: String, val accentHex: Long, val defaultBpm: Int, val rootMidiHz: Float) {
    HIP_HOP("Hip-Hop", 0xFFFF6D00, 92, 130.81f),
    TRAP("Trap", 0xFF9D4EDD, 140, 146.83f),
    DRILL("Drill", 0xFF3A86FF, 142, 138.59f),
    ELECTRONIC("Electronic", 0xFF00F5D4, 128, 164.81f),
    HOUSE("House", 0xFF00BBF9, 124, 174.61f),
    LO_FI("Lo-Fi", 0xFFF15BB5, 86, 220.00f),
    AMBIENT("Ambient", 0xFF4CC9F0, 76, 196.00f),
    SYNTHWAVE("Synthwave", 0xFFB5179E, 110, 220.00f),
    CINEMATIC("Cinematic", 0xFFFF9E00, 95, 146.83f),
    EXPERIMENTAL("Experimental", 0xFF06D6A0, 118, 185.00f),
    AFROBEAT("Afrobeat", 0xFFFFB703, 104, 164.81f),
    PHONK("Phonk", 0xFFE63946, 132, 138.59f),
    REGGAETON("Reggaeton", 0xFFFB5607, 96, 146.83f),
    ANATOLIAN("Anatolian", 0xFF2EC4B6, 102, 220.00f)
}

enum class ScaleMode(val trName: String, val enName: String) {
    MINOR("Minör", "Minor"),
    MAJOR("Majör", "Major"),
    HICAZ("Hicaz", "Hijaz"),
    KURDI("Kürdi", "Kurdi"),
    PENTATONIC("Pentatonik", "Pentatonic")
}

enum class InstrumentRole(val label: String, val shortCode: String) {
    KICK("Kick", "KCK"), SNARE("Snare", "SNR"), HI_HAT("Hi-Hat", "HH"), CLAP("Clap", "CLP"),
    BASS("Bass", "BAS"), SYNTH("Synth", "SYN"), PLUCK("Melodi", "MEL"), FX("Atmosfer", "FX")
}

enum class SynthType {
    KICK_PUNCH, KICK_808, KICK_DISTORTED, KICK_SUB_DEEP,
    SNARE_CRISP, SNARE_LOFI, SNARE_TRAP, RIMSHOT,
    HIHAT_CLOSED, HIHAT_OPEN, SHAKER, CLAP,
    TOM_PERC, DARBUKA_DUM, DARBUKA_TEK,
    COWBELL_808, COWBELL_DRIFT, BELL_FM_DARK, BELL_CHORUS, BELL_METALLIC_ARP,
    BASS_SUB, BASS_REESE, BASS_ACID, BASS_PLUCK, BASS_FM_GROWLER,
    SYNTH_SAW, SYNTH_WARM, SYNTH_SUPERSAW, EP_RHODES, STRINGS_ENSEMBLE, BRASS_CINEMATIC, CHOIR_PAD,
    PLUCK_BELL, PLUCK_GUITAR, OUD_PLUCK, MARIMBA_FM, ARP_CHIP,
    FX_RISER, FX_VINYL, FX_CINEMATIC
}

data class SoundPatch(
    val id: String, val name: String, val genre: MusicGenre, val role: InstrumentRole,
    val synthType: SynthType, val baseFreq: Float, val decayMs: Float, val tone: Float = 0.6f
)

data class TrackState(
    val role: InstrumentRole, val patchId: String,
    val steps: List<Boolean> = List(16) { false }, val volume: Float = 0.85f,
    val muted: Boolean = false, val solo: Boolean = false
)

data class BeatPattern(
    val label: String, val tracks: List<TrackState>, val melodySteps: List<Int> = List(16) { -1 }
)

data class CoverDesign(
    val title: String = "Neon Ritmi", val collection: String = "Gece Stüdyosu",
    val styleIndex: Int = 0, val paletteIndex: Int = 0, val emblemIndex: Int = 0
)

enum class VisualizerStyle(val title: String, val subtitle: String) {
    NEON_WAVES("Neon Dalgalar", "Canlı osiloskop dalga formu"),
    GEOMETRIC_PULSE("Geometrik Nabız", "Beat ile parlayan çokgenler"),
    PARTICLE_STORM("Ritim Partikülleri", "Vuruşla patlayan neon parçacıklar"),
    FREQUENCY_AURORA("Frekans Aurorası", "Bas ve tize göre renklenen zemin")
}

data class BeatProject(
    val id: Long = 0L, val name: String, val genre: MusicGenre, val bpm: Int,
    val patterns: List<BeatPattern>, val activePatternIndex: Int = 0, val songChainMode: Boolean = false,
    val scaleMode: ScaleMode = ScaleMode.MINOR,
    val cover: CoverDesign = CoverDesign(title = name),
    val visualizerStyle: VisualizerStyle = VisualizerStyle.NEON_WAVES,
    val swingPercent: Int = 12, val echoMix: Float = 0.22f,
    val sidechainPump: Float = 0.25f, val tapeWarmth: Float = 0.18f,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val tracks: List<TrackState> get() = patterns.getOrElse(activePatternIndex) { patterns.first() }.tracks
    val activePattern: BeatPattern get() = patterns.getOrElse(activePatternIndex) { patterns.first() }
    fun withUpdatedActivePattern(transform: (BeatPattern) -> BeatPattern): BeatProject =
        copy(patterns = patterns.mapIndexed { idx, p -> if (idx == activePatternIndex) transform(p) else p })
    fun withUpdatedActiveTracks(transform: (List<TrackState>) -> List<TrackState>): BeatProject =
        withUpdatedActivePattern { it.copy(tracks = transform(it.tracks)) }
}

data class PlaygroundPreset(
    val id: String, val name: String, val genre: MusicGenre, val layerCategory: String,
    val stepsByRole: Map<InstrumentRole, List<Boolean>>, val patchByRole: Map<InstrumentRole, String>
)

data class DailyQuest(
    val id: String, val title: String, val description: String, val xpReward: Int,
    val targetCount: Int, val progress: Int, val completed: Boolean
)

data class AchievementBadge(val id: String, val title: String, val description: String, val unlocked: Boolean)

data class UnlockableTheme(
    val id: String, val name: String, val requiredLevel: Int,
    val primaryHex: Long, val secondaryHex: Long, val accentHex: Long
)
