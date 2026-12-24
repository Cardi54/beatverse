package com.beatverse.app

import com.beatverse.app.audio.SoundSynthesizer
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.data.local.ProjectMapper
import com.beatverse.app.data.local.UserProfileState
import com.beatverse.app.domain.model.MusicGenre
import com.beatverse.app.domain.model.ScaleMode
import org.junit.Assert.*
import org.junit.Test

class BeatVerseFullSuiteTest {
    @Test fun all_238_unique_patches_synthesize_cleanly() {
        assertEquals(238, PresetLibrary.allPatches.size)
        assertEquals(238, PresetLibrary.allPatches.map { it.id }.toSet().size)
        PresetLibrary.allPatches.forEach { p ->
            val buf = SoundSynthesizer.generatePatchBuffer(p)
            assertTrue("${p.id} bos", buf.isNotEmpty() && buf.all { !it.isNaN() && it in -1f..1f })
        }
    }
    @Test fun all_5_makam_and_scale_modes_synthesize_cleanly() {
        ScaleMode.entries.forEach { mode ->
            MusicGenre.entries.forEach { g ->
                for (i in 0..11) {
                    val buf = SoundSynthesizer.generateScaleNoteBuffer(g.rootMidiHz, i, mode)
                    assertTrue(buf.isNotEmpty() && buf.all { !it.isNaN() && it in -1f..1f })
                }
            }
        }
    }
    @Test fun phonk_has_at_least_5_distinct_bell_patches() {
        val phonkBells = PresetLibrary.patchesForGenre(MusicGenre.PHONK).filter { it.id.contains("bell") }
        assertTrue(phonkBells.size >= 5)
        assertEquals(phonkBells.size, phonkBells.map { it.synthType }.toSet().size)
    }
    @Test fun smart_groove_composer_builds_16_step_musical_patterns() {
        MusicGenre.entries.forEach { g ->
            val pat = PresetLibrary.composeSmartGroove(g, "B", 123L)
            assertEquals(8, pat.tracks.size); assertEquals(16, pat.melodySteps.size)
            assertTrue(pat.tracks.any { it.steps.any { s -> s } })
        }
    }
    @Test fun project_mapper_preserves_abcd_makam_solo_and_fx() {
        val base = PresetLibrary.createDefaultProject(MusicGenre.ANATOLIAN, "Hicaz Test")
        val soloed = base.withUpdatedActiveTracks { it.mapIndexed { idx, t -> if (idx == 0) t.copy(solo = true) else t } }
            .copy(songChainMode = true, swingPercent = 24, echoMix = 0.35f, scaleMode = ScaleMode.HICAZ)
        val restored = ProjectMapper.toDomain(ProjectMapper.toEntity(soloed))
        assertEquals(4, restored.patterns.size); assertTrue(restored.songChainMode)
        assertEquals(ScaleMode.HICAZ, restored.scaleMode)
        assertTrue(restored.tracks[0].solo)
        assertEquals(24, restored.swingPercent); assertEquals(0.35f, restored.echoMix, 0.01f)
    }
    @Test fun gamification_quests_and_badges_unlock() {
        val s = UserProfileState(xp = 450, level = 3, beatsCreatedCount = 3, exportsCount = 1, lofi90Done = true, genresExplored = setOf("LO_FI", "TRAP", "HOUSE", "SYNTHWAVE", "DRILL"))
        assertTrue(s.quests.all { it.completed }); assertTrue(s.badges.all { it.unlocked })
    }
}
