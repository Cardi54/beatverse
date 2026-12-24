package com.beatverse.app.data.local

import android.content.Context
import androidx.room.*
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.*
import com.beatverse.app.ui.theme.AppLang
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String, val genreName: String, val bpm: Int,
    val tracksJson: String, val coverJson: String, val visualizerIndex: Int, val updatedAt: Long
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity): Long
    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class BeatVerseDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    companion object {
        @Volatile private var instance: BeatVerseDatabase? = null
        fun get(context: Context): BeatVerseDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, BeatVerseDatabase::class.java, "ritmixa.db")
                .build().also { instance = it }
        }
    }
}

object ProjectMapper {
    private fun serializeTracks(tracks: List<TrackState>): JSONArray = JSONArray().apply {
        tracks.forEach { t ->
            put(JSONObject().apply {
                put("role", t.role.name); put("patchId", t.patchId)
                put("volume", t.volume.toDouble()); put("muted", t.muted); put("solo", t.solo); put("steps", JSONArray(t.steps))
            })
        }
    }
    private fun deserializeTracks(arr: JSONArray): List<TrackState> = (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        val stepsArr = o.getJSONArray("steps")
        val steps = (0 until stepsArr.length()).map { stepsArr.getBoolean(it) }
        TrackState(InstrumentRole.valueOf(o.getString("role")), o.getString("patchId"),
            if (steps.size == 16) steps else List(16) { false },
            o.optDouble("volume", 0.85).toFloat(), o.optBoolean("muted", false), o.optBoolean("solo", false))
    }
    fun toEntity(p: BeatProject): ProjectEntity {
        val patternsArr = JSONArray().apply {
            p.patterns.forEach { pat ->
                put(JSONObject().apply { put("label", pat.label); put("tracks", serializeTracks(pat.tracks)); put("melodySteps", JSONArray(pat.melodySteps)) })
            }
        }
        val rootObj = JSONObject().apply { put("patterns", patternsArr); put("activePatternIndex", p.activePatternIndex); put("songChainMode", p.songChainMode) }
        val metaObj = JSONObject().apply {
            put("title", p.cover.title); put("collection", p.cover.collection); put("styleIndex", p.cover.styleIndex)
            put("paletteIndex", p.cover.paletteIndex); put("emblemIndex", p.cover.emblemIndex)
            put("swingPercent", p.swingPercent); put("echoMix", p.echoMix.toDouble())
            put("sidechainPump", p.sidechainPump.toDouble()); put("tapeWarmth", p.tapeWarmth.toDouble())
            put("scaleMode", p.scaleMode.name)
        }
        return ProjectEntity(p.id, p.name, p.genre.name, p.bpm, rootObj.toString(), metaObj.toString(), p.visualizerStyle.ordinal, System.currentTimeMillis())
    }
    fun toDomain(e: ProjectEntity): BeatProject = runCatching {
        val genre = runCatching { MusicGenre.valueOf(e.genreName) }.getOrDefault(MusicGenre.LO_FI)
        val trimmed = e.tracksJson.trim()
        val patterns: List<BeatPattern>; var activeIdx = 0; var chainMode = false
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed); val pArr = root.getJSONArray("patterns")
            patterns = (0 until pArr.length()).map { i ->
                val pObj = pArr.getJSONObject(i); val mArr = pObj.optJSONArray("melodySteps")
                val melody = if (mArr != null && mArr.length() == 16) (0 until 16).map { mArr.getInt(it) } else List(16) { -1 }
                BeatPattern(pObj.optString("label", "A"), deserializeTracks(pObj.getJSONArray("tracks")), melody)
            }
            activeIdx = root.optInt("activePatternIndex", 0).coerceIn(0, (patterns.size - 1).coerceAtLeast(0))
            chainMode = root.optBoolean("songChainMode", false)
        } else {
            val legacy = deserializeTracks(JSONArray(trimmed))
            patterns = listOf("A", "B", "C", "D").map { BeatPattern(it, legacy) }
        }
        val cObj = JSONObject(e.coverJson)
        val cover = CoverDesign(cObj.optString("title", e.name), cObj.optString("collection", genre.title),
            cObj.optInt("styleIndex", 0), cObj.optInt("paletteIndex", 0), cObj.optInt("emblemIndex", 0))
        val viz = VisualizerStyle.entries.getOrElse(e.visualizerIndex) { VisualizerStyle.NEON_WAVES }
        val scale = runCatching { ScaleMode.valueOf(cObj.optString("scaleMode", "MINOR")) }.getOrDefault(ScaleMode.MINOR)
        BeatProject(e.id, e.name, genre, e.bpm, patterns, activeIdx, chainMode, scale, cover, viz,
            cObj.optInt("swingPercent", 12), cObj.optDouble("echoMix", 0.22).toFloat(),
            cObj.optDouble("sidechainPump", 0.25).toFloat(), cObj.optDouble("tapeWarmth", 0.18).toFloat(), e.updatedAt)
    }.getOrElse {
        PresetLibrary.createDefaultProject(MusicGenre.LO_FI, e.name).copy(id = e.id)
    }
}

data class UserProfileState(
    val producerName: String = "Ritmixa Prodüktörü", val xp: Int = 0, val level: Int = 1,
    val selectedThemeId: String = "cyber_neon", val lowLatencyAudio: Boolean = true,
    val hapticFeedback: Boolean = true, val beatsCreatedCount: Int = 0, val exportsCount: Int = 0,
    val lofi90Done: Boolean = false, val genresExplored: Set<String> = setOf("LO_FI"),
    val appLang: AppLang = AppLang.TR, val langSelected: Boolean = false,
    val streakDays: Int = 1, val lastActiveDay: Long = 0L
) {
    val xpInCurrentLevel: Int get() = xp % 200
    val quests: List<DailyQuest> get() = if (appLang == AppLang.EN) listOf(
        DailyQuest("q_lofi90", "Lo-Fi Master", "Create & save a 90 BPM Lo-Fi beat.", 80, 1, if (lofi90Done) 1 else 0, lofi90Done),
        DailyQuest("q_builder", "Beat Architect", "Save a total of 3 beat projects.", 100, 3, beatsCreatedCount.coerceAtMost(3), beatsCreatedCount >= 3),
        DailyQuest("q_explorer", "Genre Explorer", "Explore at least 3 music genres.", 75, 3, genresExplored.size.coerceAtMost(3), genresExplored.size >= 3),
        DailyQuest("q_exporter", "Stage Ready", "Export a track as WAV or Reels MP4.", 90, 1, exportsCount.coerceAtMost(1), exportsCount >= 1)
    ) else listOf(
        DailyQuest("q_lofi90", "Lo-Fi Ustası", "90 BPM hızında bir Lo-Fi beat oluştur ve kaydet.", 80, 1, if (lofi90Done) 1 else 0, lofi90Done),
        DailyQuest("q_builder", "Ritim Mimarı", "Toplam 3 beat projesi kaydet.", 100, 3, beatsCreatedCount.coerceAtMost(3), beatsCreatedCount >= 3),
        DailyQuest("q_explorer", "Tür Kaşifi", "En az 3 farklı müzik türünü keşfet.", 75, 3, genresExplored.size.coerceAtMost(3), genresExplored.size >= 3),
        DailyQuest("q_exporter", "Sahneye Hazır", "Bir parça WAV veya Reels MP4 dışa aktar.", 90, 1, exportsCount.coerceAtMost(1), exportsCount >= 1)
    )
    val badges: List<AchievementBadge> get() = if (appLang == AppLang.EN) listOf(
        AchievementBadge("b_first", "First Spark", "Saved your first beat", beatsCreatedCount >= 1),
        AchievementBadge("b_lofi", "Chill Nomad", "Completed 90 BPM Lo-Fi quest", lofi90Done),
        AchievementBadge("b_explorer", "Versatile", "Tried 5 different genres", genresExplored.size >= 5),
        AchievementBadge("b_pro", "Studio Chief", "Reached Level 3", level >= 3)
    ) else listOf(
        AchievementBadge("b_first", "İlk Kıvılcım", "İlk beat projeni kaydettin", beatsCreatedCount >= 1),
        AchievementBadge("b_lofi", "Chill Gezgin", "90 BPM Lo-Fi görevini tamamladın", lofi90Done),
        AchievementBadge("b_explorer", "Çok Yönlü", "5 farklı müzik tarzı denedin", genresExplored.size >= 5),
        AchievementBadge("b_pro", "Stüdyo Şefi", "Seviye 3'e ulaştın", level >= 3)
    )
}

class BeatVerseRepository(context: Context) {
    private val dao = BeatVerseDatabase.get(context).projectDao()
    private val prefs = context.getSharedPreferences("ritmixa_prefs", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfileState> = _profile.asStateFlow()
    val projects: Flow<List<BeatProject>> = dao.observeAll().map { it.map(ProjectMapper::toDomain) }

    init { refreshStreak() }
    private fun refreshStreak() {
        val today = System.currentTimeMillis() / 86_400_000L
        val last = _profile.value.lastActiveDay
        if (last != today) {
            val nextStreak = if (last == today - 1L) _profile.value.streakDays + 1 else 1
            updateProfile { it.copy(streakDays = nextStreak, lastActiveDay = today) }
        }
    }

    suspend fun saveProject(project: BeatProject): Long {
        val savedId = dao.upsert(ProjectMapper.toEntity(project))
        val cur = _profile.value
        val lofiMatch = (project.genre == MusicGenre.LO_FI && project.bpm in 85..95)
        var bonusXp = 35
        if (lofiMatch && !cur.lofi90Done) bonusXp += 80
        val newBeats = cur.beatsCreatedCount + 1
        if (newBeats == 3 && cur.beatsCreatedCount < 3) bonusXp += 100
        updateProfile {
            val nextXp = it.xp + bonusXp
            it.copy(xp = nextXp, level = (nextXp / 200) + 1, beatsCreatedCount = newBeats,
                lofi90Done = it.lofi90Done || lofiMatch, genresExplored = it.genresExplored + project.genre.name)
        }
        return savedId
    }
    suspend fun deleteProject(id: Long) = dao.deleteById(id)
    fun recordGenreExplored(genre: MusicGenre) {
        val cur = _profile.value
        if (!cur.genresExplored.contains(genre.name)) {
            val nextSet = cur.genresExplored + genre.name
            val bonus = if (nextSet.size == 3) 75 else 15
            updateProfile { val nx = it.xp + bonus; it.copy(xp = nx, level = (nx / 200) + 1, genresExplored = nextSet) }
        }
    }
    fun recordWavExport() {
        val cur = _profile.value; val bonus = if (cur.exportsCount == 0) 90 else 25
        updateProfile { val nx = it.xp + bonus; it.copy(xp = nx, level = (nx / 200) + 1, exportsCount = it.exportsCount + 1) }
    }
    fun setTheme(themeId: String) {
        val theme = PresetLibrary.unlockableThemes.find { it.id == themeId } ?: return
        if (_profile.value.level >= theme.requiredLevel) updateProfile { it.copy(selectedThemeId = themeId) }
    }
    fun setLanguage(lang: AppLang) {
        updateProfile {
            val defaultName = if (it.producerName == "Ritmixa Prodüktörü" && lang == AppLang.EN) "Ritmixa Producer"
            else if (it.producerName == "Ritmixa Producer" && lang == AppLang.TR) "Ritmixa Prodüktörü" else it.producerName
            it.copy(appLang = lang, langSelected = true, producerName = defaultName)
        }
    }
    fun updateSettings(name: String, lowLatency: Boolean, haptic: Boolean, lang: AppLang) {
        updateProfile {
            it.copy(producerName = name.ifBlank { if (lang == AppLang.EN) "Ritmixa Producer" else "Ritmixa Prodüktörü" },
                lowLatencyAudio = lowLatency, hapticFeedback = haptic, appLang = lang, langSelected = true)
        }
    }
    private fun updateProfile(transform: (UserProfileState) -> UserProfileState) {
        val u = transform(_profile.value); _profile.value = u
        prefs.edit().putString("name", u.producerName).putInt("xp", u.xp).putInt("level", u.level)
            .putString("theme", u.selectedThemeId).putBoolean("low_latency", u.lowLatencyAudio)
            .putBoolean("haptic", u.hapticFeedback).putInt("beats_count", u.beatsCreatedCount)
            .putInt("exports_count", u.exportsCount).putBoolean("lofi90", u.lofi90Done)
            .putStringSet("genres", u.genresExplored).putString("app_lang", u.appLang.code)
            .putBoolean("lang_selected", u.langSelected).putInt("streak_days", u.streakDays).putLong("last_day", u.lastActiveDay).apply()
    }
    private fun loadProfile(): UserProfileState {
        val lang = if ((prefs.getString("app_lang", "tr") ?: "tr") == "en") AppLang.EN else AppLang.TR
        return UserProfileState(
            prefs.getString("name", if (lang == AppLang.EN) "Ritmixa Producer" else "Ritmixa Prodüktörü") ?: "Ritmixa Prodüktörü",
            prefs.getInt("xp", 0), prefs.getInt("level", 1), prefs.getString("theme", "cyber_neon") ?: "cyber_neon",
            prefs.getBoolean("low_latency", true), prefs.getBoolean("haptic", true), prefs.getInt("beats_count", 0),
            prefs.getInt("exports_count", 0), prefs.getBoolean("lofi90", false),
            prefs.getStringSet("genres", setOf("LO_FI")) ?: setOf("LO_FI"), lang, prefs.getBoolean("lang_selected", false),
            prefs.getInt("streak_days", 1), prefs.getLong("last_day", 0L)
        )
    }
}
