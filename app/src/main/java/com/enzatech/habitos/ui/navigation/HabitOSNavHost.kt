package com.enzatech.habitos.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private val tabs = listOf("Today", "Inbox", "Plan", "Routines", "Me")

@Composable
fun HabitOSNavHost(
    modifier: Modifier = Modifier,
    today: @Composable () -> Unit,
    inbox: @Composable () -> Unit,
    plan: @Composable () -> Unit,
    routines: @Composable () -> Unit,
    me: @Composable () -> Unit,
) {
    val navController = rememberNavController()
    val current = navController.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(modifier = modifier, bottomBar = {
        NavigationBar {
            tabs.forEach { tab ->
                NavigationBarItem(selected = current == tab, onClick = {
                    navController.navigate(tab) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }, icon = { Text(when (tab) { "Today" -> "◷"; "Inbox" -> "＋"; "Plan" -> "▦"; "Routines" -> "⌁"; else -> "☺" }) }, label = { Text(tab) })
            }
        }
    }) { padding ->
        NavHost(navController, startDestination = "Today", modifier = Modifier.padding(padding)) {
            composable("Today") { today() }
            composable("Inbox") { inbox() }
            composable("Plan") { plan() }
            composable("Routines") { routines() }
            composable("Me") { me() }
        }
    }
}
