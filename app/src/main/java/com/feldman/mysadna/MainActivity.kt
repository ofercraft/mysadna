package com.feldman.mysadna

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.feldman.mysadna.data.GuidesApi
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

val LocalGuideList = compositionLocalOf<List<GuidesApi.GuideSummary>> { emptyList() }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                MySadnaApp()
            }
        }
    }
}


enum class Dest(
    val label: String,
    val filledIcon: Int,
    val outlineIcon: Int,
    val parent: Dest? = null
) {
    Home("Home", R.drawable.ic_home, R.drawable.ic_home_outline),
    Guides("Guides", R.drawable.ic_menubook, R.drawable.ic_menubook_outline),
    Guide("Guide", R.drawable.ic_docs, R.drawable.ic_docs_outline, parent = Guides),
    Inventory("Inventory", R.drawable.ic_inventory, R.drawable.ic_inventory_outline),
}

/* ------------ App Scaffold ------------ */


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MySadnaApp() {
    val navController = rememberNavController()
    val backdrop = rememberLayerBackdrop()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isLandscape = LocalConfiguration.current.orientation == ORIENTATION_LANDSCAPE

    // Shared state for guides loaded once
    var guides by rememberSaveable { mutableStateOf<List<GuidesApi.GuideSummary>>(emptyList()) }
    var isLoading by rememberSaveable { mutableStateOf(true) }
    var loadError by rememberSaveable { mutableStateOf<String?>(null) }

    // Load once when app starts
    LaunchedEffect(Unit) {
        try {
            guides = GuidesApi.getGuides()
        } catch (e: Exception) {
            loadError = "Failed to load guides: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    if (isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (loadError != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(loadError!!)
        }
        return
    }

    // Provide guides globally
    CompositionLocalProvider(LocalGuideList provides guides) {
        Scaffold(
            topBar = {
                val id = navBackStackEntry?.arguments?.getInt("id")
                val currentKey = currentRoute?.substringBefore('/')
                val currentDest = Dest.entries.find { it.name == currentKey }

                // Look up guide title from global list
                val guideTitle = if (currentKey == Dest.Guide.name && id != null) {
                    LocalGuideList.current.find { it.id == id }?.title
                } else null

                val titleText = when {
                    guideTitle != null -> guideTitle
                    currentDest != null -> currentDest.label
                    else -> "MySadna"
                }

                val parentDest = currentDest?.parent

                CenterAlignedTopAppBar(
                    title = { Text(titleText) },
                    navigationIcon = {
                        if (parentDest != null) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    painterResource(R.drawable.ic_back),
                                    contentDescription = "Back"
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val currentKey = currentRoute?.substringBefore('/')
                    val currentDest = Dest.entries.find { it.name == currentKey }

                    Dest.entries.filter { it.parent == null }.forEach { dest ->
                        val isSelected = when {
                            currentDest == dest -> true
                            currentDest?.parent == dest -> true
                            else -> false
                        }

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != dest.name) {
                                    navController.navigate(dest.name) {
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    painterResource(
                                        if (isSelected) dest.filledIcon else dest.outlineIcon
                                    ),
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding)) {
                AppNavHost(
                    navController = navController,
                    modifier = Modifier
                        .padding(4.dp)
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(WindowInsetsSides.Top)
                        )
                        .then(
                            if (isLandscape)
                                Modifier.padding(start = 92.dp)
                            else
                                Modifier
                        ),
                    backdrop = backdrop,
                )
            }
        }
    }
}


/* ------------ Screens ------------ */

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Welcome to MySadna", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Manage your gifted-school workshop: track items, follow tutorials, and keep everything in the right place.",
            style = MaterialTheme.typography.bodyMedium
        )
        AssistChip(
            onClick = { /* TODO: quick-start */ },
            label = { Text("Quick start") }
        )
    }
}

@Composable
fun GuidesScreen(onGuideClick: (Int) -> Unit, backdrop: Backdrop, isGlass: Boolean = false) {
    val guides = LocalGuideList.current

    if (guides.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No guides available")
        }
        return
    }

    val guideOptions = guides.map {
        SegmentedOption(
            value = it.id,
            text = it.title,
            desc = "",
            iconRes = R.drawable.ic_docs
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ActionRow {
            addVerticalActionList(
                options = guideOptions,
                onClick = { guideId -> onGuideClick(guideId) },
                isGlass = isGlass,
                backdrop = backdrop
            )
        }
    }
}


@Composable
fun GuideScreen(guideId: Int) {
    var guide by remember { mutableStateOf<GuidesApi.GuideDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(guideId) {
        try {
            guide = GuidesApi.getGuide(guideId)
        } catch (_: Exception) {
            errorMessage = "Failed to load guide"
        } finally {
            isLoading = false
        }
    }

    when {
        isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(errorMessage ?: "Error")
        }
        guide == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Guide not found", style = MaterialTheme.typography.bodyLarge)
        }
        else -> {
            val g = guide!!
            val parts = remember(g.content) { parseContentWithImages(g.content, g.images) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(g.title, style = MaterialTheme.typography.headlineSmall)
                    Text(g.summary, style = MaterialTheme.typography.bodyLarge)
                    HorizontalDivider()
                }

                items(parts) { part ->
                    when (part) {
                        is GuidePart.Text -> Text(
                            part.text.trim(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        is GuidePart.Image -> AsyncImage(
                            model = part.url,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp)
                        )
                    }
                }
            }
        }
    }
}

/* --- Helpers --- */
sealed class GuidePart {
    data class Text(val text: String) : GuidePart()
    data class Image(val url: String) : GuidePart()
}

fun parseContentWithImages(content: String, images: List<String>): List<GuidePart> {
    val parts = mutableListOf<GuidePart>()
    val regex = Regex("\\[IMAGE:(\\d+)\\]")
    var lastIndex = 0

    regex.findAll(content).forEach { match ->
        val index = match.range.first
        val endIndex = match.range.last + 1

        // Add text before the image tag
        if (index > lastIndex) {
            val text = content.substring(lastIndex, index)
            parts.add(GuidePart.Text(text))
        }

        // Add the image itself
        val imgIndex = match.groupValues[1].toIntOrNull()
        if (imgIndex != null && imgIndex in images.indices) {
            parts.add(GuidePart.Image(images[imgIndex]))
        }

        lastIndex = endIndex
    }

    // Add remaining text after the last image tag
    if (lastIndex < content.length) {
        parts.add(GuidePart.Text(content.substring(lastIndex)))
    }

    return parts
}



@Composable
fun InventoryScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Inventory", style = MaterialTheme.typography.headlineSmall)
        Text("Track where each item is. Use the + button to add a new item.", style = MaterialTheme.typography.bodyMedium)
        OutlinedCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Empty state", style = MaterialTheme.typography.titleSmall)
                Text("No items yet. Tap + to add your first tool or material.")
            }
        }
    }
}

/* ------------ Previews ------------ */

@Preview(showBackground = true)
@Composable
private fun AppPreview() {
    MySadnaApp()
}
