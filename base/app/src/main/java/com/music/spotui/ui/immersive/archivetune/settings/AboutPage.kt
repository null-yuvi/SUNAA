/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Transplanted into SUNAA from commit f2f5e26 (main), file
 * ui/screens/settings/AboutScreen.kt and viewmodels/AboutViewModel.kt.
 * Adapted for SUNAA: the ViewModel, Hilt and the network repositories are replaced by SUNAA's own
 * data (its GitHub contributors, the translations and the dependency licenses it already knows);
 * Coil's AsyncImage is SUNAA's Glide loader (ArchiveTuneImage), the string and drawable
 * resources are the at_-prefixed copies, and the player-aware insets are the app's own. The
 * layout, sizes and animation are unchanged.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.music.spotui.ui.immersive.archivetune.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.myspoti.engine.BuildConfig
import app.myspoti.engine.R
import com.music.spotui.ui.immersive.archivetune.theme.ArchiveTuneImage
import com.music.spotui.ui.immersive.archivetune.theme.ArchiveTuneTheme
import com.music.spotui.ui.components.bottomBarsSpace
import com.music.spotui.ui.immersive.archivetune.settings.EditorialMorphShape
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor

// The About page, wired to SUNAA's own data: the hero, the links and the project tiles.
// The tiles open the translations and the dependency licenses in full-screen dialogs.
@Immutable
internal sealed interface AboutScreenState {
    data object Loading : AboutScreenState

    data class Success(
        val model: AboutUiModel,
    ) : AboutScreenState

    data object Empty : AboutScreenState

    data class Error(
        val messageResId: Int,
    ) : AboutScreenState
}

@Immutable
internal data class AboutUiModel(
    val appName: String,
    val versionName: String,
    val buildHash: String?,
    val buildVariant: String,
    val primaryLinks: AboutLinkCollection,
    val activeDialog: AboutDialog,
    val translationContributorsState: AboutTranslationContributorsUiState,
    val dependencyLicensesState: AboutDependencyLicensesUiState,
)

@Immutable
internal enum class AboutLinkEmphasis {
    STANDARD,
    PRIMARY,
    ACCENT,
}

@Immutable
internal data class AboutLinkUiModel(
    val id: String,
    val iconResId: Int,
    val labelResId: Int,
    val url: String,
    val emphasis: AboutLinkEmphasis = AboutLinkEmphasis.STANDARD,
)

@Immutable
internal class AboutLinkCollection private constructor(
    private val values: List<AboutLinkUiModel>,
) {
    val size: Int get() = values.size

    operator fun get(index: Int): AboutLinkUiModel = values[index]

    fun forEach(action: (AboutLinkUiModel) -> Unit) {
        values.forEach(action)
    }

    companion object {
        val Empty = AboutLinkCollection(emptyList())

        fun of(vararg values: AboutLinkUiModel): AboutLinkCollection = AboutLinkCollection(values.toList())
    }
}

@Immutable
internal enum class AboutDialog {
    NONE,
    TRANSLATION_CONTRIBUTORS,
    DEPENDENCY_LICENSES,
}

@Immutable
internal sealed interface AboutTranslationContributorsUiState {
    data object Loading : AboutTranslationContributorsUiState

    data class Success(
        val contributors: AboutTranslationContributorUiCollection,
    ) : AboutTranslationContributorsUiState

    data object Empty : AboutTranslationContributorsUiState

    data class Error(
        val messageResId: Int,
    ) : AboutTranslationContributorsUiState
}

@Immutable
internal data class AboutTranslationContributorUiModel(
    val language: String,
    val contributors: String?,
)

@Immutable
internal class AboutTranslationContributorUiCollection private constructor(
    private val values: List<AboutTranslationContributorUiModel>,
) {
    val size: Int get() = values.size
    val isEmpty: Boolean get() = values.isEmpty()

    operator fun get(index: Int): AboutTranslationContributorUiModel = values[index]

    companion object {
        fun from(values: List<AboutTranslationContributorUiModel>): AboutTranslationContributorUiCollection =
            AboutTranslationContributorUiCollection(values.toList())
    }
}

@Immutable
internal sealed interface AboutDependencyLicensesUiState {
    data object Loading : AboutDependencyLicensesUiState

    data class Success(
        val licenses: AboutDependencyLicenseUiCollection,
    ) : AboutDependencyLicensesUiState

    data object Empty : AboutDependencyLicensesUiState

    data class Error(
        val messageResId: Int,
    ) : AboutDependencyLicensesUiState
}

@Immutable
internal data class AboutDependencyLicenseUiModel(
    val name: String,
    val version: String?,
    val licenses: String?,
)

@Immutable
internal class AboutDependencyLicenseUiCollection private constructor(
    private val values: List<AboutDependencyLicenseUiModel>,
) {
    val size: Int get() = values.size
    val isEmpty: Boolean get() = values.isEmpty()

    operator fun get(index: Int): AboutDependencyLicenseUiModel = values[index]

    companion object {
        fun from(values: List<AboutDependencyLicenseUiModel>): AboutDependencyLicenseUiCollection =
            AboutDependencyLicenseUiCollection(values.toList())
    }
}

@Composable
internal fun AboutPage(back: () -> Unit) {
    ArchiveTuneTheme {
        val context = LocalContext.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        var translationState by remember { mutableStateOf<AboutTranslationContributorsUiState>(AboutTranslationContributorsUiState.Loading) }
        var licensesState by remember { mutableStateOf<AboutDependencyLicensesUiState>(AboutDependencyLicensesUiState.Loading) }
        var activeDialog by remember { mutableStateOf(AboutDialog.NONE) }
        var privacy by remember { mutableStateOf(false) }
        var windows by remember { mutableStateOf(false) }


        fun buildModel(): AboutUiModel {
            val repo = BuildConfig.PROJECT_URL.trimEnd('/')
            // The version only: "v3.0.0", with no build hash or variant next to it.
            val version = BuildConfig.VERSION_NAME.substringBefore('+')
            return AboutUiModel(
                appName = context.getString(R.string.app_name),
                versionName = "v$version",
                buildHash = null,
                buildVariant = "",
                primaryLinks =
                    AboutLinkCollection.of(
                        AboutLinkUiModel(
                            id = "github",
                            iconResId = R.drawable.at_github,
                            labelResId = R.string.at_about_content_desc_github,
                            url = repo,
                            emphasis = AboutLinkEmphasis.PRIMARY,
                        ),
                        AboutLinkUiModel(
                            id = "website",
                            iconResId = R.drawable.at_website,
                            labelResId = R.string.at_about_content_desc_website,
                            url = "https://sunaa.me",
                        ),
                        AboutLinkUiModel(
                            id = "instagram",
                            iconResId = R.drawable.at_instagram,
                            labelResId = R.string.at_about_content_desc_instagram,
                            url = "https://www.instagram.com/iamyuvraj_69/?hl=en",
                            emphasis = AboutLinkEmphasis.ACCENT,
                        ),
                        AboutLinkUiModel(
                            id = "windows",
                            iconResId = R.drawable.at_windows,
                            labelResId = R.string.at_about_windows,
                            // Opened inside the app: see WindowsPage.
                            url = "sunaa://windows",
                        ),
                        AboutLinkUiModel(
                            id = "privacy_policy",
                            iconResId = R.drawable.at_lock,
                            labelResId = R.string.at_privacy,
                            // Opened inside the app: assets/privacy.md (see PrivacyPage).
                            url = "sunaa://privacy",
                        ),
                        AboutLinkUiModel(
                            id = "telegram",
                            iconResId = R.drawable.at_telegram,
                            labelResId = R.string.at_about_content_desc_telegram,
                            url = "https://t.me/iamyuvraj69",
                        ),
                    ),
                activeDialog = activeDialog,
                translationContributorsState = translationState,
                dependencyLicensesState = licensesState,
            )
        }

        val state = AboutScreenState.Success(buildModel())

        LaunchedEffect(Unit) {
            translationState = AboutTranslationContributorsUiState.Loading
            licensesState = AboutDependencyLicensesUiState.Loading
            translationState = AboutTranslationContributorsUiState.Success(
                AboutTranslationContributorUiCollection.from(com.music.spotui.data.api.AboutData.translationCredits(context)),
            )
            licensesState = AboutDependencyLicensesUiState.Success(
                AboutDependencyLicenseUiCollection.from(com.music.spotui.data.api.AboutData.dependencyLicenses(context)),
            )
        }

        fun openUri(url: String) {
            if (url == "sunaa://privacy") { privacy = true; return }
            if (url == "sunaa://windows") { windows = true; return }
            runCatching {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }

        if (windows) {
            WindowsPage(back = { windows = false })
            return@ArchiveTuneTheme
        }

        if (privacy) {
            PrivacyPage(back = { privacy = false })
            return@ArchiveTuneTheme
        }

        AboutScreenContent(
            state = state,
            scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
            onNavigateUp = back,
            onNavigateHome = back,
            onOpenUri = ::openUri,
            onOpenTranslationContributors = { activeDialog = AboutDialog.TRANSLATION_CONTRIBUTORS },
            onOpenDependencyLicenses = { activeDialog = AboutDialog.DEPENDENCY_LICENSES },
            onDismissDialog = { activeDialog = AboutDialog.NONE },
            onRetryTranslationContributors = { translationState = AboutTranslationContributorsUiState.Success(AboutTranslationContributorUiCollection.from(com.music.spotui.data.api.AboutData.translationCredits(context))) },
            onRetryDependencyLicenses = { licensesState = AboutDependencyLicensesUiState.Success(AboutDependencyLicenseUiCollection.from(com.music.spotui.data.api.AboutData.dependencyLicenses(context))) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScreenContent(
    state: AboutScreenState,
    scrollBehavior: TopAppBarScrollBehavior,
    onNavigateUp: () -> Unit,
    onNavigateHome: () -> Unit,
    onOpenUri: (String) -> Unit,
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    onDismissDialog: () -> Unit,
    onRetryTranslationContributors: () -> Unit,
    onRetryDependencyLicenses: () -> Unit,
) {
    val listState = rememberLazyListState()
    val titleRevealOffsetPx = with(LocalDensity.current) { AboutDimensions.TitleRevealOffset.roundToPx() }
    val heroScrolledAway by remember(listState, titleRevealOffsetPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > titleRevealOffsetPx
        }
    }
    val titleAlpha by animateFloatAsState(
        targetValue = if (heroScrolledAway || state !is AboutScreenState.Success) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "aboutTitleAlpha",
    )

    Scaffold(
        modifier =
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.at_about),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = titleAlpha
                                translationY = (1f - titleAlpha) * AboutDimensions.TitleRevealTravel.toPx()
                            },
                    )
                },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.at_back_button_desc),
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        val playerAwareInsets =
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
            )

        when (state) {
            AboutScreenState.Loading -> {
                AboutLoadingContent(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(playerAwareInsets),
                )
            }

            AboutScreenState.Empty -> {
                AboutMessageContent(
                    message = stringResource(R.string.at_no_results_found),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(playerAwareInsets),
                )
            }

            is AboutScreenState.Error -> {
                AboutMessageContent(
                    message = stringResource(state.messageResId),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(playerAwareInsets),
                )
            }

            is AboutScreenState.Success -> {
                AboutSuccessContent(
                    model = state.model,
                    onOpenUri = onOpenUri,
                    onOpenTranslationContributors = onOpenTranslationContributors,
                    onOpenDependencyLicenses = onOpenDependencyLicenses,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(playerAwareInsets),
                    contentPadding =
                        PaddingValues(
                            top = innerPadding.calculateTopPadding() + AboutSpacing.xs,
                            bottom = bottomBarsSpace(),
                        ),
                    listState = listState,
                )
            }
        }
    }

    if (state is AboutScreenState.Success) {
        AboutFullScreenDialogs(
            model = state.model,
            onDismiss = onDismissDialog,
            onRetryTranslationContributors = onRetryTranslationContributors,
            onRetryDependencyLicenses = onRetryDependencyLicenses,
        )
    }
}

@Composable
private fun AboutLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator(modifier = Modifier.size(40.dp))
    }
}

@Composable
private fun AboutMessageContent(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(AboutSpacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutFullScreenDialogs(
    model: AboutUiModel,
    onDismiss: () -> Unit,
    onRetryTranslationContributors: () -> Unit,
    onRetryDependencyLicenses: () -> Unit,
) {
    when (model.activeDialog) {
        AboutDialog.NONE -> {
            Unit
        }

        AboutDialog.TRANSLATION_CONTRIBUTORS -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.at_about_contributor_translation),
                onDismiss = onDismiss,
            ) { modifier ->
                TranslationContributorsDialogContent(
                    state = model.translationContributorsState,
                    onRetry = onRetryTranslationContributors,
                    modifier = modifier,
                )
            }
        }

        AboutDialog.DEPENDENCY_LICENSES -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.at_about_license),
                onDismiss = onDismiss,
            ) { modifier ->
                DependencyLicensesDialogContent(
                    state = model.dependencyLicensesState,
                    onRetry = onRetryDependencyLicenses,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun AboutFullScreenDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        androidx.compose.material3.IconButton(onClick = onDismiss) {
                            Icon(
                                painter = painterResource(R.drawable.at_close),
                                contentDescription = stringResource(R.string.at_close),
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                )
            },
        ) { innerPadding ->
            content(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun TranslationContributorsDialogContent(
    state: AboutTranslationContributorsUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutTranslationContributorsUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.at_loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutTranslationContributorsUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.at_no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Success -> {
            TranslationContributorList(
                contributors = state.contributors,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DependencyLicensesDialogContent(
    state: AboutDependencyLicensesUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutDependencyLicensesUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.at_loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutDependencyLicensesUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.at_no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Success -> {
            DependencyLicenseList(
                licenses = state.licenses,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DialogStatusContent(
    message: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(AboutSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!showRetry) {
            LoadingIndicator(modifier = Modifier.size(40.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AboutSpacing.sm),
        )
        if (showRetry) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.padding(top = AboutSpacing.sm),
            ) {
                Text(text = stringResource(R.string.at_retry))
            }
        }
    }
}

@Composable
private fun TranslationContributorList(
    contributors: AboutTranslationContributorUiCollection,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = AboutDimensions.DialogContentMaxWidth)
                    .fillMaxWidth(),
            contentPadding = AboutDimensions.DialogListPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            items(
                count = contributors.size,
                key = { index -> contributors[index].language },
                contentType = { "translation_contributor" },
            ) { index ->
                val contributor = contributors[index]
                TranslationContributorListItem(
                    language = contributor.language,
                    contributors = contributor.contributors,
                    index = index,
                    itemCount = contributors.size,
                )
            }
        }
    }
}

@Composable
private fun TranslationContributorListItem(
    language: String,
    contributors: String?,
    index: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = NoOpAction,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = itemCount),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = if (contributors == null) 64.dp else 76.dp),
        colors = AboutListItemDefaults.colors(),
        leadingContent = {
            AboutLeadingIcon(iconResId = R.drawable.at_language)
        },
        supportingContent =
            contributors?.let { contributorNames ->
                {
                    Text(
                        text = contributorNames,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        content = {
            Text(
                text = language,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun DependencyLicenseList(
    licenses: AboutDependencyLicenseUiCollection,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = AboutDimensions.DialogContentMaxWidth)
                    .fillMaxWidth(),
            contentPadding = AboutDimensions.DialogListPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            items(
                count = licenses.size,
                key = { index -> "${licenses[index].name}:${licenses[index].version.orEmpty()}:$index" },
                contentType = { "dependency_license" },
            ) { index ->
                val dependency = licenses[index]
                DependencyLicenseListItem(
                    name = dependency.name,
                    version = dependency.version,
                    licenses = dependency.licenses,
                    index = index,
                    itemCount = licenses.size,
                )
            }
        }
    }
}

@Composable
private fun DependencyLicenseListItem(
    name: String,
    version: String?,
    licenses: String?,
    index: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = NoOpAction,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = itemCount),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp),
        colors = AboutListItemDefaults.colors(),
        leadingContent = {
            AboutLeadingIcon(iconResId = R.drawable.at_info)
        },
        overlineContent =
            version?.let { versionName ->
                {
                    Text(
                        text = versionName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        supportingContent = {
            Text(
                text = licenses ?: stringResource(R.string.at_about_license_unknown),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        content = {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun AboutSuccessContent(
    model: AboutUiModel,
    onOpenUri: (String) -> Unit,
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    listState: LazyListState,
) {
    val entrance = rememberAboutEntrance(sectionCount = AboutSection.entries.size)

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.lg),
    ) {
        item(key = AboutSection.HERO.name, contentType = "about_hero") {
            AboutContentContainer(modifier = Modifier.aboutEntrance(entrance[AboutSection.HERO.ordinal])) {
                AboutHero(
                    model = model,
                    listState = listState,
                )
            }
        }

        item(key = AboutSection.LINKS.name, contentType = "about_links") {
            AboutContentContainer(modifier = Modifier.aboutEntrance(entrance[AboutSection.LINKS.ordinal])) {
                AboutLinksSection(
                    links = model.primaryLinks,
                    onOpenUri = onOpenUri,
                )
            }
        }

        item(key = AboutSection.PROJECT.name, contentType = "about_project") {
            AboutContentContainer(modifier = Modifier.aboutEntrance(entrance[AboutSection.PROJECT.ordinal])) {
                AboutProjectSection(
                    onOpenTranslationContributors = onOpenTranslationContributors,
                    onOpenDependencyLicenses = onOpenDependencyLicenses,
                )
            }
        }

        // No team, contributors or credits lists: the About page shows the app, its version and
        // its links. The licences of the code the app is built on stay in the licences dialog.
    }
}

@Composable
private fun rememberAboutEntrance(sectionCount: Int): List<Animatable<Float, AnimationVector1D>> {
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember(sectionCount) { List(sectionCount) { Animatable(if (played) 1f else 0f) } }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()

    LaunchedEffect(progress) {
        if (played) return@LaunchedEffect
        coroutineScope {
            progress.forEachIndexed { index, animatable ->
                launch {
                    delay(index * AboutMotion.EntranceStaggerMillis)
                    animatable.animateTo(1f, spec)
                }
            }
        }
        played = true
    }
    return progress
}

private fun Modifier.aboutEntrance(progress: Animatable<Float, AnimationVector1D>): Modifier =
    graphicsLayer {
        val value = progress.value
        val scale = AboutMotion.EntranceStartScale + (1f - AboutMotion.EntranceStartScale) * value
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * AboutDimensions.EntranceTravel.toPx()
        scaleX = scale
        scaleY = scale
    }

@Composable
private fun AboutContentContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .widthIn(max = AboutDimensions.ScreenContentMaxWidth)
                    .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun AboutHero(
    model: AboutUiModel,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val offset =
                        if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        } else {
                            0f
                        }
                    translationY = offset * AboutMotion.HeroParallaxFactor
                    alpha = 1f - (offset / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                }.padding(vertical = AboutSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
    ) {
        AboutHeroEmblem()
        Text(
            text = model.appName,
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        AboutBuildMetadata(
            versionName = model.versionName,
            buildHash = model.buildHash,
            buildVariant = model.buildVariant,
        )
    }
}

@Composable
private fun AboutHeroEmblem(modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    val morphs =
        remember {
            List(EmblemPolygons.size) { index ->
                Morph(EmblemPolygons[index], EmblemPolygons[(index + 1) % EmblemPolygons.size])
            }
        }
    val backdropShape = MaterialShapes.SoftBurst.toShape()
    var shapeStep by rememberSaveable { mutableIntStateOf(0) }
    val morphProgress = remember { Animatable(shapeStep.toFloat()) }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) AboutMotion.EmblemPressedScale else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "aboutEmblemPress",
    )
    val rotationTransition = rememberInfiniteTransition(label = "aboutEmblemRotation")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = AboutMotion.EmblemRotationMillis, easing = LinearEasing),
            ),
        label = "aboutEmblemRotationValue",
    )
    val morphSpec = motion.slowSpatialSpec<Float>()

    LaunchedEffect(shapeStep) {
        morphProgress.animateTo(shapeStep.toFloat(), morphSpec)
    }

    val backdropColor = MaterialTheme.colorScheme.tertiaryContainer
    val emblemColor = MaterialTheme.colorScheme.primary
    val iconTint = MaterialTheme.colorScheme.onPrimary
    val iconColorFilter = remember(iconTint) { ColorFilter.tint(iconTint) }

    Box(
        modifier =
            modifier
                .size(AboutDimensions.EmblemBackdropSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = { shapeStep += 1 },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = -rotation
                        shape = backdropShape
                        clip = true
                    }.background(backdropColor),
        )
        Box(
            modifier =
                Modifier
                    .size(AboutDimensions.EmblemSize)
                    .graphicsLayer {
                        val value = morphProgress.value
                        val segment = floor(value).toInt()
                        rotationZ = rotation
                        shape = EditorialMorphShape(morphs[segment.mod(morphs.size)], value - segment)
                        clip = true
                    }.background(emblemColor),
        )
        Image(
            painter = painterResource(R.drawable.at_about_splash),
            contentDescription = null,
            colorFilter = iconColorFilter,
            modifier = Modifier.size(AboutDimensions.EmblemIconSize),
        )
    }
}

@Composable
private fun AboutBuildMetadata(
    versionName: String,
    buildHash: String?,
    buildVariant: String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
    ) {
        AboutMetadataPill(
            text = versionName,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            emphasized = true,
        )
        if (buildVariant.isNotBlank()) {
            AboutMetadataPill(
                text = buildVariant,
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        buildHash?.let { hash ->
            AboutMetadataPill(
                text = hash,
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AboutMetadataPill(
    text: String,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    Surface(
        modifier = modifier.heightIn(min = AboutDimensions.MetadataPillHeight),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style =
                    if (emphasized) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun AboutSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = AboutSpacing.xxs)
                .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Composable
private fun AboutLinksSection(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(title = stringResource(R.string.at_about_section_links))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= AboutDimensions.WideLayoutBreakpoint) links.size.coerceAtLeast(1) else 3
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
            ) {
                repeat(links.size) { index ->
                    AboutLinkTile(
                        link = links[index],
                        onOpenUri = onOpenUri,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutLinkTile(
    link: AboutLinkUiModel,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) AboutDimensions.TilePressedCorner else AboutDimensions.TileCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "aboutLinkTileCorner",
    )
    val (containerColor, contentColor) =
        when (link.emphasis) {
            AboutLinkEmphasis.PRIMARY -> {
                MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
            }

            AboutLinkEmphasis.ACCENT -> {
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            }

            AboutLinkEmphasis.STANDARD -> {
                MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
            }
        }

    Surface(
        onClick = { onOpenUri(link.url) },
        modifier = modifier.heightIn(min = AboutDimensions.LinkTileMinHeight),
        shape = RoundedCornerShape(corner),
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AboutSpacing.xs, vertical = AboutSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs, Alignment.CenterVertically),
        ) {
            Icon(
                painter = painterResource(link.iconResId),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = stringResource(link.labelResId),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutProjectSection(
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val translationBadge = MaterialShapes.Cookie6Sided.toShape()
    val licenseBadge = MaterialShapes.Cookie4Sided.toShape()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(title = stringResource(R.string.at_about_section_project))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
        ) {
            AboutProjectTile(
                title = stringResource(R.string.at_about_translations),
                summary = stringResource(R.string.at_about_translations_summary),
                iconResId = R.drawable.at_translate,
                badgeShape = translationBadge,
                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenTranslationContributors,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            AboutProjectTile(
                title = stringResource(R.string.at_about_open_source_licenses),
                summary = stringResource(R.string.at_about_open_source_licenses_summary),
                iconResId = R.drawable.at_info,
                badgeShape = licenseBadge,
                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenDependencyLicenses,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun AboutProjectTile(
    title: String,
    summary: String,
    iconResId: Int,
    badgeShape: Shape,
    badgeColor: Color,
    badgeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val corner by animateDpAsState(
        targetValue = if (pressed) AboutDimensions.TilePressedCorner else AboutDimensions.ProjectTileCorner,
        animationSpec = motion.fastSpatialSpec(),
        label = "aboutProjectTileCorner",
    )
    val badgeRotation by animateFloatAsState(
        targetValue = if (pressed) AboutMotion.BadgePressedRotation else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "aboutProjectBadgeRotation",
    )

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = AboutDimensions.ProjectTileMinHeight),
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(AboutSpacing.sm + AboutSpacing.xxs),
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.xxs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(AboutDimensions.ProjectBadgeSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = badgeRotation
                                    shape = badgeShape
                                    clip = true
                                }.background(badgeColor),
                    )
                    Icon(
                        painter = painterResource(iconResId),
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    painter = painterResource(R.drawable.at_arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(AboutSpacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutLeadingIcon(
    iconResId: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = null,
            modifier =
                Modifier
                    .padding(AboutSpacing.sm)
                    .size(20.dp),
        )
    }
}

internal enum class AboutSection {
    HERO,
    LINKS,
    PROJECT,
}

internal val EmblemPolygons =
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Cookie12Sided,
    )

internal object AboutDimensions {
    val ScreenContentMaxWidth = 840.dp
    val DialogContentMaxWidth = 920.dp
    val WideLayoutBreakpoint = 600.dp
    val DialogListPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    val TitleRevealOffset = 160.dp
    val TitleRevealTravel = 8.dp
    val EntranceTravel = 40.dp
    val EmblemBackdropSize = 184.dp
    val EmblemSize = 136.dp
    val EmblemIconSize = 72.dp
    val MetadataPillHeight = 32.dp
    val TileCorner = 28.dp
    val ProjectTileCorner = 32.dp
    val TilePressedCorner = 14.dp
    val LinkTileMinHeight = 88.dp
    val ProjectTileMinHeight = 156.dp
    val ProjectBadgeSize = 52.dp
}

internal object AboutSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 16.dp
    val md = 24.dp
    val lg = 32.dp
}

internal object AboutMotion {
    const val EntranceStaggerMillis = 70L
    const val EntranceStartScale = 0.94f
    const val HeroParallaxFactor = 0.4f
    const val EmblemRotationMillis = 24_000
    const val EmblemPressedScale = 0.92f
    const val BadgePressedRotation = 45f
}

internal object AboutListItemDefaults {
    @Composable
    fun colors() =
        ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
}

internal val NoOpAction: () -> Unit = {}
