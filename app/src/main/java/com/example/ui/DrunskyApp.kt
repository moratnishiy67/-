package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.DictionaryScreen
import com.example.ui.components.TranslatorScreen

@Composable
fun DrunskyApp(
    viewModel: DrunskyViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val msgShuffled = stringResource(R.string.msg_shuffled)
    val msgCopied = stringResource(R.string.msg_copied)
    val msgCleared = stringResource(R.string.msg_cleared)
    val msgWordAdded = stringResource(R.string.msg_word_added)
    val msgWordDeleted = stringResource(R.string.msg_word_deleted)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { feedback ->
            val msg = when (feedback) {
                UiFeedback.Shuffled -> msgShuffled
                UiFeedback.Copied -> msgCopied
                UiFeedback.Cleared -> msgCleared
                UiFeedback.WordAdded -> msgWordAdded
                UiFeedback.WordDeleted -> msgWordDeleted
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short,
            )
        }
    }

    // Back from Dictionary returns smoothly to Translator
    BackHandler(enabled = state.activeTab != DrunskyTab.TRANSLATOR) {
        viewModel.selectTab(DrunskyTab.TRANSLATOR)
    }

    val bgDeep = MaterialTheme.colorScheme.background
    val bgMid = MaterialTheme.colorScheme.surface
    val ambientAmber = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val ambientMint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.11f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgDeep)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bgMid, bgDeep),
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientAmber, Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.04f),
                        radius = size.width * 0.72f,
                    ),
                    center = Offset(size.width * 0.9f, size.height * 0.04f),
                    radius = size.width * 0.72f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientMint, Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.25f),
                        radius = size.width * 0.65f,
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.25f),
                    radius = size.width * 0.65f,
                )
            },
    ) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp,
                    ) {
                        NavigationBarItem(
                            selected = state.activeTab == DrunskyTab.TRANSLATOR,
                            onClick = { viewModel.selectTab(DrunskyTab.TRANSLATOR) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == DrunskyTab.TRANSLATOR) {
                                        Icons.Rounded.Translate
                                    } else {
                                        Icons.Outlined.Translate
                                    },
                                    contentDescription = stringResource(R.string.tab_translator),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.tab_translator),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("tab_translator"),
                        )
                        NavigationBarItem(
                            selected = state.activeTab == DrunskyTab.DICTIONARY,
                            onClick = { viewModel.selectTab(DrunskyTab.DICTIONARY) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == DrunskyTab.DICTIONARY) {
                                        Icons.Rounded.MenuBook
                                    } else {
                                        Icons.Outlined.MenuBook
                                    },
                                    contentDescription = stringResource(R.string.tab_dictionary),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.tab_dictionary),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("tab_dictionary"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NavigationRailItem(
                            selected = state.activeTab == DrunskyTab.TRANSLATOR,
                            onClick = { viewModel.selectTab(DrunskyTab.TRANSLATOR) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == DrunskyTab.TRANSLATOR) {
                                        Icons.Rounded.Translate
                                    } else {
                                        Icons.Outlined.Translate
                                    },
                                    contentDescription = stringResource(R.string.tab_translator),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_translator)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("tab_translator_rail"),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        NavigationRailItem(
                            selected = state.activeTab == DrunskyTab.DICTIONARY,
                            onClick = { viewModel.selectTab(DrunskyTab.DICTIONARY) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == DrunskyTab.DICTIONARY) {
                                        Icons.Rounded.MenuBook
                                    } else {
                                        Icons.Outlined.MenuBook
                                    },
                                    contentDescription = stringResource(R.string.tab_dictionary),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_dictionary)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("tab_dictionary_rail"),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp),
                    ) {
                        DrunskyHeader(totalWords = state.totalWordsCount)

                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith
                                    fadeOut(animationSpec = tween(140))
                            },
                            label = "tab_content",
                            modifier = Modifier.weight(1f),
                        ) { tab ->
                            when (tab) {
                                DrunskyTab.TRANSLATOR -> {
                                    TranslatorScreen(
                                        state = state,
                                        isWideLayout = isWide,
                                        onSourceChange = viewModel::onSourceTextChange,
                                        onLevelChange = viewModel::onLevelChange,
                                        onResetLevel = viewModel::resetOriginalLevel,
                                        onToggleDirection = viewModel::toggleDirection,
                                        onSwapAndTransfer = viewModel::swapAndTransfer,
                                        onReshuffle = viewModel::reshuffle,
                                        onClear = viewModel::clearSource,
                                        onCopy = { text ->
                                            if (text.isNotEmpty()) {
                                                copyToClipboard(context, text)
                                                viewModel.onCopied()
                                            }
                                        },
                                        onShare = { text ->
                                            if (text.isNotEmpty()) {
                                                shareText(context, text, shareChooserTitle)
                                            }
                                        },
                                        onApplyExample = { example ->
                                            viewModel.applyExample(example.text, example.toDrun)
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                DrunskyTab.DICTIONARY -> {
                                    DictionaryScreen(
                                        state = state,
                                        onNewRuChange = viewModel::onNewRuChange,
                                        onNewDrChange = viewModel::onNewDrChange,
                                        onAddWord = viewModel::addCustomWord,
                                        onDeleteWord = viewModel::deleteCustomWord,
                                        onSearchQueryChange = viewModel::onSearchQueryChange,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrunskyHeader(totalWords: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_drunsky_icon_1798436710523),
            contentDescription = stringResource(R.string.cd_brand_icon),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp)),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = "$totalWords сл.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Drunsky translation", text))
}

private fun shareText(context: Context, text: String, chooserTitle: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
