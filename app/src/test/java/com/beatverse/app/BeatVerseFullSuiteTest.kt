package com.beatverse.app

import com.beatverse.app.audio.SoundSynthesizer
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.data.local.ProjectMapper
import com.beatverse.app.data.local.UserProfileState
import com.beatverse.app.domain.model.MusicGenre
import org.junit.Assert.*
import org.junit.Test

class BeatVerseFullSuiteTest {
    @Test fun all_168_synthesized_patches_are_valid() {
        assertEquals(168, PresetLibrary.allPatches.size)
        PresetLibrary.allPatches.forEach { p ->
            val buf = SoundSynthesizer.generatePatchBuffer(p)
            assertTrue("${p.id} gecersiz", buf.isNotEmpty() && buf.all { !it.isNaN() && it in -1f..1f })
        }
    }
    @Test fun smart_chord_and_scale_buffers_synthesize_cleanly() {
        MusicGenre.entries.forEach { g ->
            for (i in 0..11) {
                val buf = SoundSynthesizer.generateScaleNoteBuffer(g.rootMidiHz, i)
                assertTrue(buf.isNotEmpty() && buf.all { !it.isNaN() && it in -1f..1f })
            }
        }
    }
    @Test fun project_mapper_preserves_abcd_patterns_and_fx() {
        val orig = PresetLibrary.createDefaultProject(MusicGenre.ANATOLIAN, "Test").copy(songChainMode = true, swingPercent = 24, echoMix = 0.35f)
        val restored = ProjectMapper.toDomain(ProjectMapper.toEntity(orig))
        assertEquals(4, restored.patterns.size); assertTrue(restored.songChainMode)
        assertEquals(24, restored.swingPercent); assertEquals(0.35f, restored.echoMix, 0.01f)
    }
    @Test fun gamification_quests_and_badges_unlock() {
        val s = UserProfileState(xp = 450, level = 3, beatsCreatedCount = 3, exportsCount = 1, lofi90Done = true, genresExplored = setOf("LO_FI", "TRAP", "HOUSE", "SYNTHWAVE", "DRILL"))
        assertTrue(s.quests.all { it.completed }); assertTrue(s.badges.all { it.unlocked })
    }
}
