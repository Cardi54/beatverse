package com.beatverse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.ui.BeatVerseViewModel
import com.beatverse.app.ui.components.BeatVerseBottomBar
import com.beatverse.app.ui.navigation.Screen
import com.beatverse.app.ui.screens.*
import com.beatverse.app.ui.theme.BeatVerseTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BeatVerseViewModel = viewModel()
            val profile by vm.profile.collectAsStateWithLifecycle()
            val project by vm.currentProject.collectAsStateWithLifecycle()
            val loopEnabled by vm.loopEnabled.collectAsStateWithLifecycle()
            val overdub by vm.overdubRecord.collectAsStateWithLifecycle()
            val canUndo by vm.canUndo.collectAsStateWithLifecycle()
            val savedProjects by vm.savedProjects.collectAsStateWithLifecycle()
            val pgPresets by vm.selectedPlaygroundPresets.collectAsStateWithLifecycle()
            val statusMsg by vm.statusMessage.collectAsStateWithLifecycle()
            val micReady by vm.micReady.collectAsStateWithLifecycle()
            val micPitch by vm.micPitch.collectAsStateWithLifecycle()
            val recSlot by vm.recordingMicSlot.collectAsStateWithLifecycle()
            val videoProg by vm.videoExportProgress.collectAsStateWithLifecycle()

            val activeTheme = PresetLibrary.unlockableThemes.find { it.id == profile.selectedThemeId }
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val currentRoute = backStack?.destination?.route
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(statusMsg) { statusMsg?.let { snackbarHostState.showSnackbar(it); vm.clearMessage() } }
            val showBottomBar = currentRoute != null && currentRoute != Screen.SPLASH.route && currentRoute != Screen.LANGUAGE.route

            BeatVerseTheme(activeTheme = activeTheme, lang = profile.appLang) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            BeatVerseBottomBar(currentRoute) { target ->
                                if (currentRoute == target.route) return@BeatVerseBottomBar
                                if (target == Screen.HOME) navController.popBackStack(Screen.HOME.route, inclusive = false)
                                else navController.navigate(target.route) { popUpTo(Screen.HOME.route) { inclusive = false }; launchSingleTop = true }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController, startDestination = Screen.SPLASH.route, modifier = Modifier.padding(innerPadding),
                        enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 16 } },
                        exitTransition = { fadeOut(tween(140)) },
                        popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { -it / 16 } },
                        popExitTransition = { fadeOut(tween(140)) }
                    ) {
                        composable(Screen.SPLASH.route) {
                            SplashScreen {
                                val next = if (profile.langSelected) Screen.HOME.route else Screen.LANGUAGE.route
                                navController.navigate(next) { popUpTo(Screen.SPLASH.route) { inclusive = true } }
                            }
                        }
                        composable(Screen.LANGUAGE.route) {
                            LanguageSelectScreen(profile.appLang) { chosen ->
                                vm.chooseInitialLanguage(chosen)
                                navController.navigate(Screen.HOME.route) { popUpTo(Screen.LANGUAGE.route) { inclusive = true } }
                            }
                        }
                        composable(Screen.HOME.route) {
                            HomeScreen(profile, savedProjects, { navController.navigate(it.route) { popUpTo(Screen.HOME.route) { inclusive = false }; launchSingleTop = true } }, vm::loadGenreTemplate, vm::loadProject)
                        }
                        composable(Screen.BEAT_MAKER.route) {
                            val stepState by remember {
                                vm.telemetry.map { Triple(it.isPlaying, it.currentStep, it.activePatternIndex) }.distinctUntilChanged()
                            }.collectAsStateWithLifecycle(Triple(false, 0, 0))
                            BeatMakerScreen(
                                project, stepState.first, stepState.second, stepState.third,
                                loopEnabled, overdub, profile.hapticFeedback, canUndo, micReady, micPitch, recSlot,
                                vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::toggleOverdub, vm::undo,
                                vm::selectPattern, vm::toggleSongChainMode, vm::setScaleMode, vm::setBpm, vm::tapTempo,
                                vm::generateInspiringGroove, vm::setSwing, vm::setEchoMix, vm::setSidechain, vm::setTapeWarmth,
                                vm::updateDjFx, vm::toggleMicRecord, vm::triggerMicPad, vm::setMicPitch, vm::setTrackVolume,
                                { idx ->
                                    val t = project.tracks[idx]; val cands = PresetLibrary.allPatches.filter { it.role == t.role }
                                    vm.setTrackPatch(idx, cands[(cands.indexOfFirst { it.id == t.patchId } + 1) % cands.size].id)
                                },
                                vm::triggerPad, vm::triggerChordOrNote, vm::toggleMelodyStep, vm::toggleStep,
                                vm::toggleTrackMute, vm::toggleTrackSolo, vm::clearAllSteps, { vm.saveCurrentProject(it) }
                            )
                        }
                        composable(Screen.PLAYGROUND.route) {
                            val telemetry by vm.telemetry.collectAsStateWithLifecycle()
                            MusicPlaygroundScreen(project, telemetry, loopEnabled, pgPresets, vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::applyPlaygroundPreset, vm::togglePlaygroundLayerMute, { vm.saveCurrentProject(it) })
                        }
                        composable(Screen.LIBRARY.route) {
                            MusicLibraryScreen(vm::previewPatch, vm::assignPatchToProject, {
                                vm.loadGenreTemplate(it)
                                navController.navigate(Screen.BEAT_MAKER.route) { popUpTo(Screen.HOME.route) { inclusive = false }; launchSingleTop = true }
                            })
                        }
                        composable(Screen.VISUAL_MUSIC.route) {
                            val telemetry by vm.telemetry.collectAsStateWithLifecycle()
                            VisualMusicScreen(project, telemetry, loopEnabled, videoProg, { navController.popBackStack() }, vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::setVisualizerStyle, { vm.triggerPad(it) }, { vm.exportProjectToVideo(project) })
                        }
                        composable(Screen.CREATIVE_STUDIO.route) {
                            CreativeStudioScreen(project, { navController.popBackStack() }, vm::updateCoverDesign, { vm.saveCurrentProject(it) })
                        }
                        composable(Screen.MY_PROJECTS.route) {
                            MyProjectsScreen(savedProjects, videoProg, {
                                vm.loadProject(it)
                                navController.navigate(Screen.BEAT_MAKER.route) { popUpTo(Screen.HOME.route) { inclusive = false }; launchSingleTop = true }
                            }, vm::duplicateProject, vm::deleteProject, { vm.exportProjectToWav(it, true) }, vm::exportProjectToVideo, vm::shareProjectCard, { vm.saveCurrentProject() })
                        }
                        composable(Screen.PROFILE.route) {
                            ProfileSettingsScreen(profile, { navController.popBackStack() }, vm::selectTheme, vm::updateProfileSettings)
                        }
                    }
                }
            }
        }
    }
}
