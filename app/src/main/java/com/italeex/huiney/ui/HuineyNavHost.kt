package com.italeex.huiney.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.ui.home.HomeScreen
import com.italeex.huiney.ui.home.HomeViewModel
import com.italeex.huiney.ui.log.LogScreen
import com.italeex.huiney.ui.log.LogViewModel
import com.italeex.huiney.ui.notes.NotesScreen
import com.italeex.huiney.ui.notes.NotesViewModel
import com.italeex.huiney.ui.onboarding.OnboardingScreen
import com.italeex.huiney.ui.onboarding.OnboardingViewModel
import com.italeex.huiney.ui.rules.RuleEditScreen
import com.italeex.huiney.ui.rules.RulesScreen
import com.italeex.huiney.ui.rules.RulesViewModel
import com.italeex.huiney.ui.settings.SettingsScreen
import com.italeex.huiney.ui.settings.SettingsViewModel
import com.italeex.huiney.ui.targets.TargetsScreen
import com.italeex.huiney.ui.targets.TargetsViewModel

@Composable
fun HuineyNavHost(container: AppContainer, startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("home") {
            val vm: HomeViewModel = viewModel { HomeViewModel(container) }
            val state by vm.state.collectAsStateWithLifecycle()
            HomeScreen(
                state = state,
                onStartSession = vm::startSession,
                onGrantUnlock = vm::grantUnlock,
                onOpenRules = { navController.navigate("rules") },
                onOpenTargets = { navController.navigate("targets") },
                onOpenNotes = { navController.navigate("notes") },
                onOpenLog = { navController.navigate("log") },
                onOpenSettings = { navController.navigate("settings") },
                onOpenOnboarding = { navController.navigate("onboarding") },
            )
        }

        composable("rules") {
            val vm: RulesViewModel = viewModel { RulesViewModel(container) }
            val rules by vm.rules.collectAsStateWithLifecycle()
            RulesScreen(
                rules = rules,
                onToggle = { id -> vm.toggle(id, !(rules.firstOrNull { it.id == id }?.enabled ?: false)) },
                onDelete = vm::delete,
                onAdd = { navController.navigate("rules/edit/0") },
                onOpen = { id -> navController.navigate("rules/edit/$id") },
            )
        }

        composable(
            route = "rules/edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val vm: RulesViewModel = viewModel { RulesViewModel(container) }
            val rules by vm.rules.collectAsStateWithLifecycle()
            val targets by vm.targets.collectAsStateWithLifecycle()
            RuleEditScreen(
                initial = rules.firstOrNull { it.id == id },
                targets = targets,
                onSave = { rule ->
                    vm.save(rule)
                    navController.popBackStack()
                },
                onDelete = { ruleId ->
                    vm.delete(ruleId)
                    navController.popBackStack()
                },
            )
        }

        composable("targets") {
            val vm: TargetsViewModel = viewModel { TargetsViewModel(container) }
            val apps by vm.installedApps.collectAsStateWithLifecycle()
            val sites by vm.sites.collectAsStateWithLifecycle()
            TargetsScreen(
                apps = apps,
                sites = sites,
                onAddApp = vm::addApp,
                onAddSite = vm::addSite,
                onRemoveSite = vm::remove,
            )
        }

        composable("notes") {
            val vm: NotesViewModel = viewModel { NotesViewModel(container) }
            val notes by vm.notes.collectAsStateWithLifecycle()
            NotesScreen(notes = notes, onAdd = vm::add, onDelete = vm::delete)
        }

        composable("log") {
            val vm: LogViewModel = viewModel { LogViewModel(container) }
            val events by vm.events.collectAsStateWithLifecycle()
            val filter by vm.filterState.collectAsStateWithLifecycle()
            LogScreen(events = events, filter = filter, onFilter = vm::setFilter)
        }

        composable("settings") {
            val vm: SettingsViewModel = viewModel { SettingsViewModel(container) }
            val state by vm.state.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                onSave = vm::save,
                onRemoveDeviceOwner = vm::removeDeviceOwner,
            )
        }

        composable("onboarding") {
            val vm: OnboardingViewModel = viewModel { OnboardingViewModel(container) }
            val state by vm.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val clipboard = LocalClipboardManager.current
            OnboardingScreen(
                state = state,
                onCopyCommand = { clipboard.setText(AnnotatedString(state.adbCommand)) },
                onOpenAccessibility = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                },
                onOpenNotificationAccess = {
                    runCatching {
                        context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    }
                },
                onComplete = {
                    vm.complete()
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                },
            )
            androidx.compose.runtime.LaunchedEffect(Unit) { vm.refresh() }
        }
    }
}
