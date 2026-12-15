package com.example.myshelf.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.domain.AuthState
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.auth.AuthScreen
import com.example.myshelf.ui.catalog.CatalogDetailScreen
import com.example.myshelf.ui.components.AuthGate
import com.example.myshelf.ui.detail.BookDetailScreen
import com.example.myshelf.ui.edit.EditBookScreen
import com.example.myshelf.ui.home.HomeScreen
import com.example.myshelf.ui.profile.GuestProfileScreen
import com.example.myshelf.ui.profile.ProfileScreen
import com.example.myshelf.ui.search.SearchScreen
import com.example.myshelf.ui.session.SessionScreen
import com.example.myshelf.ui.shelf.ShelfScreen
import com.example.myshelf.ui.stats.StatsScreen
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(auth: AuthRepository) : ViewModel() {
    val authState: StateFlow<AuthState> = auth.authState
}

object Routes {
    const val DISCOVER = "discover"
    const val SHELF = "shelf"
    const val STATS = "stats"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val CATALOG = "catalog/{workKey}"
    const val BOOK = "book/{bookId}"
    const val EDIT = "edit/{bookId}"
    const val SESSION = "session/{bookId}"
    const val SIGN_IN = "signin"
    const val SIGN_UP = "signup"

    fun catalog(workKey: String) = "catalog/$workKey"
    fun book(id: String) = "book/$id"
    fun edit(id: String?) = "edit/${id ?: "new"}"
    fun session(id: String) = "session/$id"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.DISCOVER, "Discover", Icons.Filled.Explore),
    TabItem(Routes.SHELF, "My shelf", Icons.Filled.LibraryBooks),
    TabItem(Routes.STATS, "Stats", Icons.Filled.Insights),
    TabItem(Routes.PROFILE, "Profile", Icons.Filled.Person)
)

private fun NavController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(Routes.DISCOVER) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private val bookArg = listOf(navArgument("bookId") { type = NavType.StringType })

@Composable
fun MyShelfRoot() {
    val navController = rememberNavController()
    val mainVm: MainViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val authState by mainVm.authState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val goSignIn: () -> Unit = { navController.navigate(Routes.SIGN_IN) }
    val goBack: () -> Unit = { navController.popBackStack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (tabs.any { it.route == currentRoute }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DISCOVER,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.DISCOVER) {
                HomeScreen(
                    onSearch = { navController.navigate(Routes.SEARCH) },
                    onCatalogBook = { navController.navigate(Routes.catalog(it)) },
                    onShelfBook = { navController.navigate(Routes.book(it)) }
                )
            }
            composable(Routes.SHELF) {
                ShelfScreen(
                    onBook = { navController.navigate(Routes.book(it)) },
                    onAdd = { navController.navigate(Routes.edit(null)) },
                    onDiscover = { navController.navigateTab(Routes.DISCOVER) },
                    onSignIn = goSignIn
                )
            }
            composable(Routes.STATS) {
                if (authState is AuthState.Guest) {
                    AuthGate(
                        "Your reading stats",
                        "Sign in to track reading sessions, streaks and your yearly goal.",
                        goSignIn
                    )
                } else {
                    StatsScreen()
                }
            }
            composable(Routes.PROFILE) {
                if (authState is AuthState.Guest) {
                    GuestProfileScreen(
                        onSignIn = goSignIn,
                        onSignUp = { navController.navigate(Routes.SIGN_UP) }
                    )
                } else {
                    ProfileScreen()
                }
            }
            composable(Routes.SEARCH) {
                SearchScreen(onBack = goBack, onBook = { navController.navigate(Routes.catalog(it)) })
            }
            composable(
                Routes.CATALOG,
                arguments = listOf(navArgument("workKey") { type = NavType.StringType })
            ) {
                CatalogDetailScreen(
                    onBack = goBack,
                    onOpenShelfBook = { navController.navigate(Routes.book(it)) },
                    onSignIn = goSignIn
                )
            }
            composable(Routes.BOOK, arguments = bookArg) {
                BookDetailScreen(
                    onBack = goBack,
                    onEdit = { navController.navigate(Routes.edit(it)) },
                    onStartSession = { navController.navigate(Routes.session(it)) },
                    onSignIn = goSignIn
                )
            }
            composable(Routes.EDIT, arguments = bookArg) {
                EditBookScreen(onBack = goBack, onDone = goBack)
            }
            composable(Routes.SESSION, arguments = bookArg) {
                if (authState is AuthState.Guest) {
                    AuthGate("Reading sessions", "Sign in to use the reading timer.", goSignIn)
                } else {
                    SessionScreen(onBack = goBack, onDone = goBack)
                }
            }
            composable(Routes.SIGN_IN) {
                AuthScreen(
                    signUp = false,
                    onSwitchMode = {
                        navController.navigate(Routes.SIGN_UP) { popUpTo(Routes.SIGN_IN) { inclusive = true } }
                    },
                    onBack = goBack,
                    onDone = goBack
                )
            }
            composable(Routes.SIGN_UP) {
                AuthScreen(
                    signUp = true,
                    onSwitchMode = {
                        navController.navigate(Routes.SIGN_IN) { popUpTo(Routes.SIGN_UP) { inclusive = true } }
                    },
                    onBack = goBack,
                    onDone = goBack
                )
            }
        }
    }
}
