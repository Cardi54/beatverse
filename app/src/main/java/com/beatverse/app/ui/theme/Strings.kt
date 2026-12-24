package com.beatverse.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.beatverse.app.domain.model.InstrumentRole
import com.beatverse.app.domain.model.VisualizerStyle

enum class AppLang(val code: String, val label: String) {
    TR("tr", "Türkçe"), EN("en", "English")
}

data class BeatVerseStrings(
    val lang: AppLang,
    val navHome: String, val navBeat: String, val navPlayground: String, val navLibrary: String, val navProjects: String,
    val chooseLangTitle: String, val chooseLangSub: String, val continueBtn: String,
    val splashSub: String, val hello: String, val level: String, val streakSuffix: String, val dailyQuestTag: String,
    val enterStudio: String, val beatMakerSub: String, val playgroundSub: String,
    val visualSub: String, val studioSub: String, val quickGenres: String, val recentWorks: String, val seeAll: String,
    val playing: String, val ready: String, val tab4x4: String, val tab8x8: String, val tabPiano: String, val tabDjMic: String,
    val songChain: String, val tapTempo: String, val inspireMe: String, val swingLabel: String, val echoLabel: String,
    val sidechainLabel: String, val tapeWarmthLabel: String,
    val djPadTitle: String, val djPadSub: String, val tapeStopBtn: String,
    val micTitle: String, val micSub: String, val micRecord: String, val micStop: String, val micEmpty: String, val micPitch: String,
    val sequencerTitle: String, val mutedTag: String, val activeTag: String,
    val matrixTitle: String, val pianoSub: String, val chordTag: String, val noteTag: String,
    val melodyStrip: String, val selectedTag: String, val saveProjectTitle: String, val trackNameHint: String,
    val saveBtn: String, val cancelBtn: String,
    val mixLayersTitle: String, val mixLayersSub: String, val layerSuffix: String,
    val libraryTitle: String, val librarySub: String, val starterPack: String, val starterPackSub: String, val useBtn: String,
    val studioTitle: String, val studioDesc: String, val trackTitleHint: String, val collectionHint: String,
    val paletteLabel: String, val patternLabel: String, val emblemLabel: String, val applySaveCover: String,
    val projectsTitle: String, val savedCountSuffix: String, val saveActiveBtn: String,
    val noProjectsTitle: String, val noProjectsSub: String, val editBtn: String, val duplicateBtn: String, val cardBtn: String, val videoBtn: String,
    val profileTitle: String, val producerLabel: String, val totalXp: String, val nextLevelXp: String,
    val proGiftTitle: String, val proGiftSub: String,
    val dailyQuestsTitle: String, val doneTag: String, val badgesTitle: String,
    val themesTitle: String, val themeOpen: String, val themeUnlockPrefix: String,
    val settingsTitle: String, val producerNameHint: String, val lowLatencyLabel: String,
    val hapticLabel: String, val languageLabel: String, val saveSettingsBtn: String,
    val licenseTitle: String, val licenseBody: String
)

val TrStrings = BeatVerseStrings(
    lang = AppLang.TR,
    navHome = "Keşfet", navBeat = "Beat", navPlayground = "Oyun", navLibrary = "Sesler", navProjects = "Projeler",
    chooseLangTitle = "Dilini Seç / Choose Language", chooseLangSub = "İstediğin zaman Ayarlar'dan değiştirebilirsin.", continueBtn = "Devam Et",
    splashSub = "Yaratıcı Müzik Oyun Alanın", hello = "Merhaba", level = "Seviye", streakSuffix = "Gün Seri", dailyQuestTag = "GÜNÜN GÖREVİ",
    enterStudio = "Stüdyoya Gir", beatMakerSub = "4x4, 8x8, Piyano & DJ", playgroundSub = "Katmanları Birleştir",
    visualSub = "Sese Duyarlı Sahne", studioSub = "Kapak & Koleksiyon", quickGenres = "Hızlı Başlangıç Tarzları",
    recentWorks = "Son Çalışmaların", seeAll = "Tümü",
    playing = "Çalıyor", ready = "Hazır", tab4x4 = "4x4", tab8x8 = "8x8", tabPiano = "Piyano", tabDjMic = "DJ & Mic",
    songChain = "A→D Zincir", tapTempo = "Tap Tempo", inspireMe = "İlham Ver", swingLabel = "Groove Swing", echoLabel = "Stereo Yankı",
    sidechainLabel = "Sidechain Pompa", tapeWarmthLabel = "Tape Sıcaklığı",
    djPadTitle = "Canlı DJ XY Efekt Pad'i", djPadSub = "Yatay: Filter Sweep • Dikey: Beat Repeat (Stutter)", tapeStopBtn = "BASILI TUT: TAPE STOP (Plak Freni)",
    micTitle = "Mikrofon Sampler (Kendi Sesin)", micSub = "Ses kaydet, otomatik kırp ve Pad'e ata", micRecord = "Kaydet", micStop = "Durdur", micEmpty = "Boş Pad", micPitch = "Ses Tonu (Pitch)",
    sequencerTitle = "16-Adım Ritim Sıralayıcı", mutedTag = "SESSİZ", activeTag = "AKTİF",
    matrixTitle = "8x8 Canlı Beat Matrisi", pianoSub = "Uyumlu Akor & Melodi Pad'leri", chordTag = "AKOR", noteTag = "NOTA",
    melodyStrip = "16-Adım Melodi Şeridi", selectedTag = "Seçili", saveProjectTitle = "Projeyi Kaydet", trackNameHint = "Parça Adı",
    saveBtn = "Kaydet", cancelBtn = "İptal",
    mixLayersTitle = "Katmanları Karıştır", mixLayersSub = "Davul, Bass, Melodi ve Atmosfer seç; anında parçanı kur.", layerSuffix = "Katmanı",
    libraryTitle = "Özgün Ses Kütüphanesi", librarySub = "14 müzik türü • 168 özgün telifsiz CC0 DSP sesi",
    starterPack = "Başlangıç Paketi", starterPackSub = "tam ritim ve enstrüman seti yükle", useBtn = "Kullan",
    studioTitle = "Creative Studio", studioDesc = "Parçana albüm kapağı tasarla, koleksiyon adı ver ve kimliğini oluştur.",
    trackTitleHint = "Parça İsmi", collectionHint = "Koleksiyon / Albüm Adı",
    paletteLabel = "Renk Paleti", patternLabel = "Geometrik Desen", emblemLabel = "Kapak Simgesi", applySaveCover = "Kapağı Uygula ve Kaydet",
    projectsTitle = "Projelerim", savedCountSuffix = "kayıtlı çalışma", saveActiveBtn = "Aktifi Kaydet",
    noProjectsTitle = "Henüz kayıtlı projen yok.", noProjectsSub = "Beat Maker'da ritim oluşturup kaydettiğinde burada görünecek.",
    editBtn = "Düzenle", duplicateBtn = "Çoğalt", cardBtn = "Kart", videoBtn = "Reels MP4",
    profileTitle = "Profil ve Oyunlaştırma", producerLabel = "Prodüktör", totalXp = "Toplam", nextLevelXp = "Sonraki seviye için",
    proGiftTitle = "RITMIXA PRO • Lansman Hediyesi", proGiftSub = "Reklamsız erken dönem erişimi! 168 ses, Reels MP4, DJ XY Pad ve Mikrofon Sampler şu an tamamen ücretsiz açık.",
    dailyQuestsTitle = "Günlük Müzik Görevleri", doneTag = "TAMAM", badgesTitle = "Başarı Rozetleri",
    themesTitle = "Görsel Temalar", themeOpen = "Kullanıma açık", themeUnlockPrefix = "Açılma seviyesi:",
    settingsTitle = "Stüdyo Ayarları", producerNameHint = "Prodüktör Adı", lowLatencyLabel = "Düşük Gecikmeli Stereo Motor",
    hapticLabel = "Pad Dokunma Titreşimi", languageLabel = "Uygulama Dili", saveSettingsBtn = "Ayarları Kaydet",
    licenseTitle = "Telif Hakkı ve Kullanım Lisansı (CC0)",
    licenseBody = "RITMIXA içindeki tüm sesler gerçek zamanlı matematiksel DSP sentezi ile sıfırdan üretilir. Ürettiğiniz ve dışa aktardığınız tüm müziklerin ticari ve kişisel hakları %100 size aittir."
)

val EnStrings = BeatVerseStrings(
    lang = AppLang.EN,
    navHome = "Explore", navBeat = "Beat", navPlayground = "Play", navLibrary = "Sounds", navProjects = "Projects",
    chooseLangTitle = "Choose Language / Dil Seç", chooseLangSub = "You can change this anytime in Settings.", continueBtn = "Continue",
    splashSub = "Your Creative Music Playground", hello = "Hello", level = "Level", streakSuffix = "Day Streak", dailyQuestTag = "DAILY QUEST",
    enterStudio = "Enter Studio", beatMakerSub = "4x4, 8x8, Piano & DJ", playgroundSub = "Mix Sound Layers",
    visualSub = "Audio-Reactive Stage", studioSub = "Cover & Collection", quickGenres = "Quick Start Genres",
    recentWorks = "Recent Projects", seeAll = "See All",
    playing = "Playing", ready = "Ready", tab4x4 = "4x4", tab8x8 = "8x8", tabPiano = "Piano", tabDjMic = "DJ & Mic",
    songChain = "A→D Chain", tapTempo = "Tap Tempo", inspireMe = "Inspire Me", swingLabel = "Groove Swing", echoLabel = "Stereo Echo",
    sidechainLabel = "Sidechain Pump", tapeWarmthLabel = "Tape Warmth",
    djPadTitle = "Live DJ XY FX Pad", djPadSub = "Horizontal: Filter Sweep • Vertical: Beat Repeat (Stutter)", tapeStopBtn = "HOLD: TAPE STOP (Vinyl Brake)",
    micTitle = "Mic Sampler (Your Voice)", micSub = "Record audio, auto-trim & play on Pads", micRecord = "Record", micStop = "Stop", micEmpty = "Empty Pad", micPitch = "Sample Pitch",
    sequencerTitle = "16-Step Sequencer", mutedTag = "MUTED", activeTag = "ACTIVE",
    matrixTitle = "8x8 Live Beat Matrix", pianoSub = "In-Key Chords & Melody Pads", chordTag = "CHORD", noteTag = "NOTE",
    melodyStrip = "16-Step Melody Strip", selectedTag = "Selected", saveProjectTitle = "Save Project", trackNameHint = "Track Name",
    saveBtn = "Save", cancelBtn = "Cancel",
    mixLayersTitle = "Mix Layers", mixLayersSub = "Pick Drums, Bass, Melody & FX to build your track instantly.", layerSuffix = "Layer",
    libraryTitle = "Original Sound Library", librarySub = "14 genres • 168 original royalty-free DSP sounds",
    starterPack = "Starter Pack", starterPackSub = "load full beat & instrument kit", useBtn = "Use",
    studioTitle = "Creative Studio", studioDesc = "Design your album cover art, set a collection name, and shape your identity.",
    trackTitleHint = "Track Title", collectionHint = "Collection / Album Name",
    paletteLabel = "Color Palette", patternLabel = "Geometric Pattern", emblemLabel = "Cover Emblem", applySaveCover = "Apply Cover & Save",
    projectsTitle = "My Projects", savedCountSuffix = "saved tracks", saveActiveBtn = "Save Active",
    noProjectsTitle = "No saved projects yet.", noProjectsSub = "Create a beat in Beat Maker and save it to see it here.",
    editBtn = "Edit", duplicateBtn = "Duplicate", cardBtn = "Card", videoBtn = "Reels MP4",
    profileTitle = "Profile & Gamification", producerLabel = "Producer", totalXp = "Total", nextLevelXp = "To next level:",
    proGiftTitle = "RITMIXA PRO • Launch Gift", proGiftSub = "Ad-free early access! All 168 sounds, Reels MP4, DJ XY Pad & Mic Sampler are unlocked free right now.",
    dailyQuestsTitle = "Daily Music Quests", doneTag = "DONE", badgesTitle = "Achievement Badges",
    themesTitle = "Visual Themes", themeOpen = "Unlocked", themeUnlockPrefix = "Unlocks at Level",
    settingsTitle = "Studio Settings", producerNameHint = "Producer Name", lowLatencyLabel = "Low-Latency Stereo Engine",
    hapticLabel = "Pad Haptic Feedback", languageLabel = "App Language", saveSettingsBtn = "Save Settings",
    licenseTitle = "Copyright & Usage License (CC0)",
    licenseBody = "All sounds in RITMIXA are generated from scratch via real-time mathematical DSP synthesis. You own 100% of the commercial and personal rights to every track you create and export."
)

val LocalStrings = staticCompositionLocalOf { TrStrings }

fun VisualizerStyle.displayTitle(lang: AppLang): String = if (lang == AppLang.TR) title else when (this) {
    VisualizerStyle.NEON_WAVES -> "Neon Waves"; VisualizerStyle.GEOMETRIC_PULSE -> "Geometric Pulse"
    VisualizerStyle.PARTICLE_STORM -> "Particle Storm"; VisualizerStyle.FREQUENCY_AURORA -> "Frequency Aurora"
}

fun InstrumentRole.displayLabel(lang: AppLang): String = if (lang == AppLang.TR) label else when (this) {
    InstrumentRole.KICK -> "Kick"; InstrumentRole.SNARE -> "Snare"; InstrumentRole.HI_HAT -> "Hi-Hat"
    InstrumentRole.CLAP -> "Clap"; InstrumentRole.BASS -> "Bass"; InstrumentRole.SYNTH -> "Synth"
    InstrumentRole.PLUCK -> "Melody"; InstrumentRole.FX -> "Atmosphere"
}

fun scalePadLabels(lang: AppLang): List<String> = if (lang == AppLang.TR) {
    listOf("i7 Akor", "VI7 Akor", "III7 Akor", "v7 Akor", "Kök", "2'li", "3'lü", "4'lü", "5'li", "6'lı", "7'li", "Oktav")
} else {
    listOf("i7 Chord", "VI7 Chord", "III7 Chord", "v7 Chord", "Root", "2nd", "3rd", "4th", "5th", "6th", "7th", "Octave")
}
