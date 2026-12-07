package off.kys.backtalk.presentation.screen.threads

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import off.kys.backtalk.R
import off.kys.backtalk.common.lock.LocalDateFormatter
import off.kys.backtalk.domain.util.ThreadGrouping
import off.kys.backtalk.domain.util.ThreadPost
import off.kys.backtalk.presentation.activity.MainActivity
import off.kys.backtalk.presentation.components.HintTooltip
import off.kys.backtalk.presentation.event.MessagesUiEvent
import off.kys.backtalk.presentation.screen.threads.components.ScrambleableThreadText
import off.kys.backtalk.presentation.screen.threads.components.ThreadActionItem
import off.kys.backtalk.presentation.screen.threads.components.ThreadAvatar
import off.kys.backtalk.presentation.screen.threads.components.ThreadDeletedQuoteBox
import off.kys.backtalk.presentation.screen.threads.components.ThreadMediaBlock
import off.kys.backtalk.presentation.screen.threads.components.ThreadStatusBadges
import off.kys.backtalk.presentation.viewmodel.MessagesViewModel
import off.kys.backtalk.util.copyToClipboard
import off.kys.backtalk.util.shareText
import org.koin.compose.viewmodel.koinViewModel

/**
 * Threads-app style feed where every standalone message is displayed as its own post (newest first)
 * and only explicit replies (including nested replies) join a post's comments.
 */
class ThreadsScreen : Screen {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val screenOwner = LocalActivity.currentOrThrow as MainActivity
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val viewModel = koinViewModel<MessagesViewModel>(viewModelStoreOwner = screenOwner)
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        val posts = remember(state.messages) {
            ThreadGrouping.buildFeedPosts(state.messages)
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.threads_title)) },
                    navigationIcon = {
                        HintTooltip(stringResource(R.string.common_back)) {
                            IconButton(onClick = { navigator.pop() }) {
                                Icon(
                                    painter = painterResource(R.drawable.round_arrow_back_24),
                                    contentDescription = stringResource(R.string.common_back)
                                )
                            }
                        }
                    },
                    actions = {
                        HintTooltip(
                            stringResource(
                                if (state.privacyScrambleEnabled) R.string.chat_privacy_scramble_off
                                else R.string.chat_privacy_scramble_on
                            )
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.onEvent(
                                        MessagesUiEvent.TogglePrivacyScramble(!state.privacyScrambleEnabled)
                                    )
                                }
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (state.privacyScrambleEnabled) R.drawable.round_visibility_off_24
                                        else R.drawable.round_visibility_24
                                    ),
                                    contentDescription = stringResource(
                                        if (state.privacyScrambleEnabled) R.string.chat_privacy_scramble_off
                                        else R.string.chat_privacy_scramble_on
                                    ),
                                    tint = if (state.privacyScrambleEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            if (posts.isEmpty()) {
                EmptyThreadsFeedPlaceholder(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    items(
                        items = posts,
                        key = { it.root.id.value }
                    ) { post ->
                        ThreadFeedRow(
                            post = post,
                            privacyScrambleEnabled = state.privacyScrambleEnabled,
                            hapticFeedbackEnabled = state.hapticFeedbackEnabled,
                            onOpenDetail = {
                                navigator += ThreadDetailScreen(post.root.id.value)
                            },
                            onCopy = {
                                if (post.root.visibleText.isNotEmpty()) {
                                    context.copyToClipboard(post.root.visibleText)
                                }
                            },
                            onShare = {
                                if (post.root.visibleText.isNotEmpty()) {
                                    context.shareText(post.root.visibleText)
                                }
                            }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed Threads feed item mirroring the original `card.feed` proportions:
 * 16dp horizontal padding, 12dp top / 8dp bottom, 42dp left avatar + 12dp gap,
 * author line, body text, optional media, and bottom action bar aligned under text.
 */
@Composable
private fun ThreadFeedRow(
    post: ThreadPost,
    privacyScrambleEnabled: Boolean,
    hapticFeedbackEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val dateFormatter = LocalDateFormatter.current
    val root = post.root

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (privacyScrambleEnabled) Modifier
                else Modifier.clickable(onClick = onOpenDetail)
            )
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
            .height(IntrinsicSize.Min)
    ) {
        // Left rail: 42dp avatar + faint vertical thread line when comments exist
        Column(
            modifier = Modifier
                .width(42.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThreadAvatar(
                size = 42.dp,
                iconPadding = 9.dp,
                modifier = Modifier.clickable(onClick = onOpenDetail)
            )
            if (post.commentCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right column: author, status badges, body, media, deleted-parent quote, action bar
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetail)
            ) {
                Text(
                    text = stringResource(R.string.threads_you),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stringResource(R.string.threads_at_you)} · ${dateFormatter.formatDate(root.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (root.isPinned || root.isReminder) {
                Spacer(modifier = Modifier.height(4.dp))
                ThreadStatusBadges(message = root)
            }

            if (root.visibleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                ScrambleableThreadText(
                    text = root.visibleText,
                    seed = root.id.value,
                    privacyScrambleEnabled = privacyScrambleEnabled,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (root.hasImages || root.hasVoice) {
                Spacer(modifier = Modifier.height(8.dp))
                ThreadMediaBlock(
                    message = root,
                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                    privacyScrambleEnabled = privacyScrambleEnabled
                )
            }

            if (post.isParentDeleted) {
                Spacer(modifier = Modifier.height(8.dp))
                ThreadDeletedQuoteBox()
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThreadActionItem(
                    iconRes = R.drawable.round_chat_bubble_outline_24,
                    label = if (post.commentCount > 0) {
                        post.commentCount.toString()
                    } else {
                        "0"
                    },
                    contentDescription = stringResource(R.string.thread_reply_count, post.commentCount),
                    tint = if (post.commentCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = onOpenDetail
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_reply_24,
                    label = stringResource(R.string.common_reply),
                    onClick = onOpenDetail
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_content_copy_24,
                    label = stringResource(R.string.common_copy),
                    onClick = onCopy
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_share_24,
                    label = stringResource(R.string.common_share),
                    onClick = onShare
                )
            }
        }
    }
}

@Composable
private fun EmptyThreadsFeedPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.round_thread_24px),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Text(
                text = stringResource(R.string.threads_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.threads_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
