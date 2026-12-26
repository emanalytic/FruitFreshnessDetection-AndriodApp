package com.eman.fruitfreshness.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.eman.fruitfreshness.R
import com.eman.fruitfreshness.data.local.AppSettingsStore
import com.eman.fruitfreshness.data.model.AppUser
import com.eman.fruitfreshness.data.model.ModelInfo
import com.eman.fruitfreshness.data.repository.AdminRepository
import com.eman.fruitfreshness.data.repository.CatalogRepository
import com.eman.fruitfreshness.data.repository.HistoryRepository
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.logic.history.HistoryViewModel
import com.eman.fruitfreshness.logic.predictor.FruitPredictor
import com.eman.fruitfreshness.logic.predictor.ResultViewModel
import com.eman.fruitfreshness.logic.stats.StatsViewModel
import com.eman.fruitfreshness.ui.admin.AdminScreen
import com.eman.fruitfreshness.ui.camera.CameraScreen
import com.eman.fruitfreshness.ui.gallery.GalleryScreen
import com.eman.fruitfreshness.ui.help.HelpScreen
import com.eman.fruitfreshness.ui.history.HistoryScreen
import com.eman.fruitfreshness.ui.result.ResultScreen
import com.eman.fruitfreshness.ui.stats.StatsScreen

private const val KEY_IMAGE_PATH = "image_path"

@Composable
fun AppNavigation(
    user: AppUser,
    onSignOut: () -> Unit,
    predictor: FruitPredictor,
    historyRepository: HistoryRepository,
    adminRepository: AdminRepository,
    catalogRepository: CatalogRepository,
    settingsStore: AppSettingsStore,
    modelInfo: ModelInfo,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoute.HOME
) {
    val adminViewModel: AdminViewModel = viewModel(
        factory = AdminViewModel.Factory(
            adminRepository,
            catalogRepository,
            settingsStore,
            navController.context
        )
    )
    val fruitTypes by adminViewModel.fruitTypes.collectAsStateWithLifecycle()
    val categories by adminViewModel.categories.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(AppRoute.HOME) {
            MainScaffold(navController = navController, title = "FreshCheck", onSignOut = onSignOut) {
                HomeScreen(navController = navController, user = user)
            }
        }
        composable(AppRoute.HISTORY) {
            MainScaffold(navController = navController, title = "History", onSignOut = onSignOut) {
                val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(historyRepository, user.uid))
                HistoryScreen(viewModel = vm, fruitTypes = fruitTypes)
            }
        }
        composable(AppRoute.STATS) {
            MainScaffold(navController = navController, title = "Insights", onSignOut = onSignOut) {
                val vm: StatsViewModel = viewModel(factory = StatsViewModel.Factory(historyRepository, user.uid))
                StatsScreen(viewModel = vm)
            }
        }
        composable(AppRoute.HELP) {
            MainScaffold(navController = navController, title = "Help", onSignOut = onSignOut) {
                HelpScreen(
                    user = user,
                    adminViewModel = adminViewModel,
                    fruitTypes = fruitTypes,
                    categories = categories
                )
            }
        }
        composable(AppRoute.ADMIN) {
            if (user.isAdmin) {
                AdminScreen(
                    user = user,
                    viewModel = adminViewModel,
                    modelInfo = modelInfo,
                    onSignOut = onSignOut
                )
            } else {
                MainScaffold(navController = navController, title = "FreshCheck", onSignOut = onSignOut) {
                    HomeScreen(navController = navController, user = user)
                }
            }
        }

        composable(AppRoute.CAMERA) {
            SubScreenScaffold(title = "Scan fruit", onBack = { navController.popBackStack() }) {
                CameraScreen(
                    onPhotoTaken = { path ->
                        navController.currentBackStackEntry?.savedStateHandle?.set(KEY_IMAGE_PATH, path)
                        navController.navigate(AppRoute.RESULT)
                    }
                )
            }
        }
        composable(AppRoute.GALLERY) {
            SubScreenScaffold(title = "Choose photo", onBack = { navController.popBackStack() }) {
                GalleryScreen(
                    onPhotoPicked = { path ->
                        navController.currentBackStackEntry?.savedStateHandle?.set(KEY_IMAGE_PATH, path)
                        navController.navigate(AppRoute.RESULT)
                    }
                )
            }
        }
        composable(AppRoute.RESULT) {
            val imagePath = navController.previousBackStackEntry?.savedStateHandle?.get<String>(KEY_IMAGE_PATH)
            val resultViewModel: ResultViewModel = viewModel(
                factory = ResultViewModel.Factory(predictor, historyRepository, user.uid)
            )
            SubScreenScaffold(title = "Result", onBack = { navController.popBackStack() }) {
                ResultScreen(
                    imagePath = imagePath,
                    viewModel = resultViewModel,
                    onBack = { navController.popBackStack() },
                    onHome = { navController.popBackStack(AppRoute.HOME, inclusive = false) },
                    fruitTypes = fruitTypes,
                    categories = categories
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    navController: NavHostController,
    title: String,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit
) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                actions = {
                    TextButton(onClick = onSignOut) {
                        Text("Sign out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(AppRoute.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
        }
    }
}

private data class FruitShowcase(val name: String, val imageRes: Int)

private val FRUIT_SHOWCASE = listOf(
    FruitShowcase("Apples", R.drawable.fruit_apple),
    FruitShowcase("Bananas", R.drawable.fruit_banana),
    FruitShowcase("Oranges", R.drawable.fruit_orange),
    FruitShowcase("Tomatoes", R.drawable.fruit_tomato),
    FruitShowcase("Capsicum", R.drawable.fruit_capsicum),
    FruitShowcase("Berries", R.drawable.fruit_berries)
)

@Composable
private fun HomeScreen(navController: NavHostController, user: AppUser) {
    val displayName = user.name.ifBlank { "there" }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Hello, $displayName",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Check whether your fruit or vegetable looks fresh before you use it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.fruit_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xCC123D26),
                                    Color(0xE6164C30)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(22.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(
                        text = "Check Before You Eat",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Not sure if it's still good? Let's find out.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { navController.navigate(AppRoute.CAMERA) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Take a photo")
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { navController.navigate(AppRoute.GALLERY) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose from gallery")
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Fresh picks", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "A closer look at everyday produce",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FRUIT_SHOWCASE.forEach { fruit ->
                FruitTile(fruit)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("What you get", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            title = "Fresh or Rotten",
            subtitle = "A simple result with a confidence score."
        )
        Spacer(Modifier.height(10.dp))
        FeatureRow(
            title = "Saved history",
            subtitle = "Your recent scans stay on this device."
        )
        if (user.isAdmin) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(
                onClick = { navController.navigate(AppRoute.ADMIN) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Admin dashboard")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FruitTile(fruit: FruitShowcase) {
    Box(
        modifier = Modifier
            .size(width = 136.dp, height = 156.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(fruit.imageRes),
            contentDescription = fruit.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xAA0B2317))
                    )
                )
        )
        Text(
            text = fruit.name,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
    }
}

@Composable
private fun FeatureRow(title: String, subtitle: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
