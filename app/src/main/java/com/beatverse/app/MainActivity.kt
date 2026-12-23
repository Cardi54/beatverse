package com.beatverse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BeatVerseViewModel = viewModel()
            val profile by vm.profile.collectAsStateWithLifecycle()
            val project by vm.currentProject.collectAsStateWithLifecycle()
            val telemetry by vm.telemetry.collectAsStateWithLifecycle()
            val loopEnabled by vm.loopEnabled.collectAsStateWithLifecycle()
            val overdub by vm.overdubRecord.collectAsStateWithLifecycle()
            val savedProjects by vm.savedProjects.collectAsStateWithLifecycle()
            val pgPresets by vm.selectedPlaygroundPresets.collectAsStateWithLifecycle()
            val statusMsg by vm.statusMessage.collectAsStateWithLifecycle()
            val activeTheme = PresetLibrary.unlockableThemes.find { it.id == profile.selectedThemeId }
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val currentRoute = backStack?.destination?.route
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(statusMsg) { statusMsg?.let { snackbarHostState.showSnackbar(it); vm.clearMessage() } }

            fun navigateClean(target: Screen) {
                if (target == Screen.HOME) {
                    navController.popBackStack(Screen.HOME.route, inclusive = false)
                } else {
                    navController.navigate(target.route) {
                        popUpTo(Screen.HOME.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            val showBottomBar = currentRoute != null && currentRoute != Screen.SPLASH.route && currentRoute != Screen.LANGUAGE.route
            BeatVerseTheme(activeTheme = activeTheme, lang = profile.appLang) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = { if (showBottomBar) BeatVerseBottomBar(currentRoute, ::navigateClean) }
                ) { innerPadding ->
                    NavHost(navController = navController, startDestination = Screen.SPLASH.route, modifier = Modifier.padding(innerPadding)) {
                        composable(Screen.SPLASH.route) {
                            SplashScreen {
                                val next = if (profile.langSelected) Screen.HOME.route else Screen.LANGUAGE.route
                                navController.navigate(next) { popUpTo(Screen.SPLASH.route) { inclusive = true } }
                            }
                        }
                        composable(Screen.LANGUAGE.route) {
                            LanguageSelectScreen { lang ->
                                vm.chooseInitialLanguage(lang)
                                navController.navigate(Screen.HOME.route) { popUpTo(Screen.LANGUAGE.route) { inclusive = true } }
                            }
                        }
                        composable(Screen.HOME.route) {
                            HomeScreen(profile, savedProjects, ::navigateClean, vm::loadGenreTemplate, vm::loadProject)
                        }
                        composable(Screen.BEAT_MAKER.route) {
                            BeatMakerScreen(
                                project, telemetry, loopEnabled, overdub, profile.hapticFeedback,
                                vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::toggleOverdub,
                                vm::selectPattern, vm::toggleSongChainMode, vm::setBpm, vm::tapTempo,
                                vm::generateInspiringGroove, vm::setSwing, vm::setEchoMix, vm::setTrackVolume,
                                { idx ->
                                    val t = project.tracks[idx]
                                    val cands = PresetLibrary.allPatches.filter { it.role == t.role }
                                    vm.setTrackPatch(idx, cands[(cands.indexOfFirst { it.id == t.patchId } + 1) % cands.size].id)
                                },
                                vm::triggerPad, vm::triggerChordOrNote, vm::toggleMelodyStep, vm::toggleStep,
                                vm::toggleTrackMute, vm::clearAllSteps, { vm.saveCurrentProject(it) }
                            )
                        }
                        composable(Screen.PLAYGROUND.route) {
                            MusicPlaygroundScreen(project, telemetry, loopEnabled, pgPresets, vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::applyPlaygroundPreset, vm::togglePlaygroundLayerMute, { vm.saveCurrentProject(it) })
                        }
                        composable(Screen.LIBRARY.route) {
                            MusicLibraryScreen(vm::previewPatch, vm::assignPatchToProject, { vm.loadGenreTemplate(it); navigateClean(Screen.BEAT_MAKER) })
                        }
                        composable(Screen.VISUAL_MUSIC.route) {
                            VisualMusicScreen(project, telemetry, loopEnabled, vm::togglePlayPause, vm::stopPlayback, vm::toggleLoop, vm::setVisualizerStyle, { vm.triggerPad(it) }, { navController.popBackStack() })
                        }
                        composable(Screen.CREATIVE_STUDIO.route) {
                            CreativeStudioScreen(project, vm::updateCoverDesign, { vm.saveCurrentProject(it) }, { navController.popBackStack() })
                        }
                        composable(Screen.MY_PROJECTS.route) {
                            MyProjectsScreen(savedProjects, { vm.loadProject(it); navigateClean(Screen.BEAT_MAKER) },
                                vm::duplicateProject, vm::deleteProject, { vm.exportProjectToWav(it, true) }, vm::shareProjectCard, { vm.saveCurrentProject() })
                        }
                        composable(Screen.PROFILE.route) {
                            ProfileSettingsScreen(profile, vm::selectTheme, vm::updateProfileSettings, { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
