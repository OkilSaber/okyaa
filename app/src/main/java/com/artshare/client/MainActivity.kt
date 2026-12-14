package com.okyaa.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.okyaa.client.ui.AppTheme
import com.okyaa.client.ui.AppViewModel
import com.okyaa.client.ui.CreatorsScreen
import com.okyaa.client.ui.DetailScreen
import com.okyaa.client.ui.ListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val vm: AppViewModel = viewModel()
                val nav = rememberNavController()
                NavHost(
                    nav,
                    startDestination = "list",
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    enterTransition = { fadeIn(tween(180)) },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(180)) },
                    popExitTransition = { fadeOut(tween(180)) },
                ) {
                    composable("list") {
                        ListScreen(
                            vm = vm,
                            onOpen = { id -> vm.openDetail(id); nav.navigate("detail") },
                            onCreators = { nav.navigate("creators") },
                        )
                    }
                    composable("detail") {
                        DetailScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            onUser = { user -> vm.filterByUser(user); nav.popBackStack("list", inclusive = false) },
                        )
                    }
                    composable("creators") {
                        CreatorsScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            onOpen = { user -> vm.filterByUser(user); nav.popBackStack("list", inclusive = false) },
                        )
                    }
                }
            }
        }
    }
}
