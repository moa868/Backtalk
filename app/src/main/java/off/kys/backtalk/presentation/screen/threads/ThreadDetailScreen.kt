package off.kys.backtalk.presentation.screen.threads

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import off.kys.backtalk.R
import off.kys.backtalk.common.lock.LocalDateFormatter
import off.kys.backtalk.domain.model.MessageId
import off.kys.backtalk.domain.util.ThreadCommentItem
import off.kys.backtalk.domain.util.ThreadGrouping
import off.kys.backtalk.domain.util.ThreadPost
import off.kys.backtalk.presentation.activity.MainActivity
import off.kys.backtalk.presentation.components.HintTooltip
import off.kys.backtalk.presentation.event.MessagesUiEvent
import off.kys.backtalk.presentation.model.MessageUiModel
import off.kys.backtalk.presentation.screen.threads.components.ScrambleableThreadText
import off.kys.backtalk.presentation.screen.threads.components.ThreadActionItem
import off.kys.backtalk.presentation.screen.threads.components.ThreadAvatar
import off.kys.backtalk.presentation.screen.threads.components.ThreadDeletedQuoteBox
import off.kys.backtalk.presentation.screen.threads.components.ThreadMediaBlock
import off.kys.backtalk.presentation.screen.threads.components.ThreadQuoteBox
import off.kys.backtalk.presentation.screen.threads.components.ThreadStatusBadges
import off.kys.backtalk.presentation.screen.threads.components.messageDisplaySnippet
import off.kys.backtalk.presentation.viewmodel.MessagesViewModel
import off.kys.backtalk.util.copyToClipboard
import off.kys.backtalk.util.shareText
import org.koin.compose.viewmodel.koinViewModel

/**
 * Threads-app style detail screen mirroring `card.head` + nested `card.reply` rows:
 * - Head displays the focused post (or drilled-in comment with its parent quote box), full timestamp,
 *   and actions framed between two hairline rules.
 * - Below it, comments render in branch-preserving nested order; any comment can be replied to
 *   directly (creating arbitrarily nested comments) or tapped to drill into its own sub-thread.
 */
data class ThreadDetailScreen(
    val focusMessageId: Long
) : Screen {

    override val key: String = "thread_detail_$focusMessageId"

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val screenOwner = LocalActivity.currentOrThrow as MainActivity
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val viewModel = koinViewModel<MessagesViewModel>(viewModelStoreOwner = screenOwner)
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        val focusId = remember(focusMessageId) { MessageId(focusMessageId) }
        val detail = remember(state.messages, focusId) {
            ThreadGrouping.buildPostDetail(
                focusMessageId = focusId,
                messages = state.messages
            )
        }

        var replyTargetId by remember(focusMessageId) { mutableStateOf(focusId) }
        var replyDraft by remember(focusMessageId) { mutableStateOf("") }

        val activeReplyTarget = remember(state.messages, replyTargetId, detail) {
            state.messages.find { it.id == replyTargetId } ?: detail?.root
        }

        Scaffold(
            contentWindowInsets = WindowInsets.systemBars,
            topBar = {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.threads_detail_title)) },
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
            },
            bottomBar = {
                if (detail != null && activeReplyTarget != null) {
                    ThreadQuickReplyBar(
                        draft = replyDraft,
                        onDraftChange = { replyDraft = it },
                        replyTarget = activeReplyTarget,
                        isReplyingToRoot = activeReplyTarget.id == detail.root.id,
                        privacyScrambleEnabled = state.privacyScrambleEnabled,
                        onResetToRoot = { replyTargetId = detail.root.id },
                        onSend = {
                            if (replyDraft.isNotBlank()) {
                                viewModel.onEvent(
                                    MessagesUiEvent.SendReplyToMessage(
                                        text = replyDraft,
                                        repliedToId = activeReplyTarget.id
                                    )
                                )
                                replyDraft = ""
                                replyTargetId = detail.root.id
                            }
                        }
                    )
                }
            }
        ) { padding ->
            if (detail == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.chat_reply_deleted_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item(key = "head_${detail.root.id.value}") {
                    ThreadHeadSection(
                        post = detail,
                        parentReplyCount = detail.parentMessage?.let { state.replyCountsMap[it.id] ?: 0 } ?: 0,
                        privacyScrambleEnabled = state.privacyScrambleEnabled,
                        hapticFeedbackEnabled = state.hapticFeedbackEnabled,
                        onOpenParent = { parentId ->
                            navigator += ThreadDetailScreen(parentId.value)
                        },
                        onReplyClick = { replyTargetId = detail.root.id },
                        onCopy = {
                            if (detail.root.visibleText.isNotEmpty()) {
                                context.copyToClipboard(detail.root.visibleText)
                            }
                        },
                        onShare = {
                            if (detail.root.visibleText.isNotEmpty()) {
                                context.shareText(detail.root.visibleText)
                            }
                        },
                        onLocateInChat = {
                            viewModel.onEvent(MessagesUiEvent.RequestScrollToMessage(detail.root.id))
                            navigator.popUntilRoot()
                        }
                    )
                }

                if (detail.comments.isEmpty()) {
                    item(key = "empty_comments") {
                        Text(
                            text = stringResource(R.string.threads_no_comments_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = detail.comments,
                        key = { _, item -> item.message.id.value }
                    ) { index, commentItem ->
                        val nextItem = detail.comments.getOrNull(index + 1)
                        val connectToChild = nextItem != null && nextItem.depth > commentItem.depth
                        val showDividerAfter = nextItem != null && nextItem.depth == 1

                        ThreadCommentRow(
                            item = commentItem,
                            rootId = detail.root.id,
                            connectToChild = connectToChild,
                            privacyScrambleEnabled = state.privacyScrambleEnabled,
                            hapticFeedbackEnabled = state.hapticFeedbackEnabled,
                            onDrillIntoComment = {
                                navigator += ThreadDetailScreen(commentItem.message.id.value)
                            },
                            onReplyToComment = {
                                replyTargetId = commentItem.message.id
                            },
                            onCopy = {
                                if (commentItem.message.visibleText.isNotEmpty()) {
                                    context.copyToClipboard(commentItem.message.visibleText)
                                }
                            },
                            onShare = {
                                if (commentItem.message.visibleText.isNotEmpty()) {
                                    context.shareText(commentItem.message.visibleText)
                                }
                            }
                        )

                        if (showDividerAfter) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matches original `card.head`: 48dp avatar + stacked You / @you, headline-sized body, media,
 * optional parent quote box, full timestamp, and two full-width hairline rules framing the action bar.
 */
@Composable
private fun ThreadHeadSection(
    post: ThreadPost,
    parentReplyCount: Int,
    privacyScrambleEnabled: Boolean,
    hapticFeedbackEnabled: Boolean,
    onOpenParent: (MessageId) -> Unit,
    onReplyClick: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onLocateInChat: () -> Unit
) {
    val dateFormatter = LocalDateFormatter.current
    val root = post.root

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThreadAvatar(size = 48.dp, iconPadding = 10.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.threads_you),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.threads_at_you),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (root.isPinned || root.isReminder) {
            Spacer(modifier = Modifier.height(10.dp))
            ThreadStatusBadges(message = root)
        }

        if (root.visibleText.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            ScrambleableThreadText(
                text = root.visibleText,
                seed = root.id.value,
                privacyScrambleEnabled = privacyScrambleEnabled,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (root.hasImages || root.hasVoice) {
            Spacer(modifier = Modifier.height(12.dp))
            ThreadMediaBlock(
                message = root,
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                privacyScrambleEnabled = privacyScrambleEnabled
            )
        }

        if (post.parentMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            ThreadQuoteBox(
                quoted = post.parentMessage,
                replyCount = parentReplyCount,
                privacyScrambleEnabled = privacyScrambleEnabled,
                onClick = { onOpenParent(post.parentMessage.id) }
            )
        } else if (post.isParentDeleted) {
            Spacer(modifier = Modifier.height(14.dp))
            ThreadDeletedQuoteBox()
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = dateFormatter.formatDateTime(root.timestamp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThreadActionItem(
                iconRes = R.drawable.round_chat_bubble_outline_24,
                label = stringResource(R.string.thread_reply_count, post.commentCount),
                tint = if (post.commentCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                onClick = onReplyClick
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
            ThreadActionItem(
                iconRes = R.drawable.round_thread_24px,
                label = stringResource(R.string.threads_locate_in_chat),
                onClick = onLocateInChat
            )
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

/**
 * Matches original `card.reply` (36dp avatar beside vertical rail + compact author/time + body +
 * icon-only action bar) with support for multi-level nested replies.
 */
@Composable
private fun ThreadCommentRow(
    item: ThreadCommentItem,
    rootId: MessageId,
    connectToChild: Boolean,
    privacyScrambleEnabled: Boolean,
    hapticFeedbackEnabled: Boolean,
    onDrillIntoComment: () -> Unit,
    onReplyToComment: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val dateFormatter = LocalDateFormatter.current
    val message = item.message
    val indentDp = ((item.depth - 1).coerceIn(0, 3) * 20).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp + indentDp, end = 16.dp, top = 10.dp)
            .height(IntrinsicSize.Min)
    ) {
        // Left rail: 36dp avatar + vertical rail connecting down to nested replies
        Column(
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThreadAvatar(
                size = 36.dp,
                iconPadding = 8.dp,
                containerColor = if (item.depth == 1) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                },
                contentColor = if (item.depth == 1) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                },
                modifier = Modifier.clickable(onClick = onDrillIntoComment)
            )
            if (connectToChild) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right column: comment content & compact action bar
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (privacyScrambleEnabled) Modifier
                    else Modifier.clickable(onClick = onDrillIntoComment)
                )
                .padding(bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onDrillIntoComment)
            ) {
                Text(
                    text = stringResource(R.string.threads_you),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stringResource(R.string.threads_at_you)} · ${dateFormatter.formatMessageTime(message.timestamp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.directParent != null && item.directParent.id != rootId) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.threads_replying_to_snippet,
                        messageDisplaySnippet(item.directParent, privacyScrambleEnabled)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (message.isPinned || message.isReminder) {
                Spacer(modifier = Modifier.height(4.dp))
                ThreadStatusBadges(message = message)
            }

            if (message.visibleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                ScrambleableThreadText(
                    text = message.visibleText,
                    seed = message.id.value,
                    privacyScrambleEnabled = privacyScrambleEnabled,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (message.hasImages || message.hasVoice) {
                Spacer(modifier = Modifier.height(6.dp))
                ThreadMediaBlock(
                    message = message,
                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                    privacyScrambleEnabled = privacyScrambleEnabled
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThreadActionItem(
                    iconRes = R.drawable.round_chat_bubble_outline_24,
                    label = if (item.subtreeReplyCount > 0) item.subtreeReplyCount.toString() else null,
                    contentDescription = stringResource(R.string.thread_reply_count, item.subtreeReplyCount),
                    tint = if (item.subtreeReplyCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = onDrillIntoComment
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_reply_24,
                    contentDescription = stringResource(R.string.common_reply),
                    onClick = onReplyToComment
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_content_copy_24,
                    contentDescription = stringResource(R.string.common_copy),
                    onClick = onCopy
                )
                ThreadActionItem(
                    iconRes = R.drawable.round_share_24,
                    contentDescription = stringResource(R.string.common_share),
                    onClick = onShare
                )
            }
        }
    }
}

@Composable
private fun ThreadQuickReplyBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    replyTarget: MessageUiModel,
    isReplyingToRoot: Boolean,
    privacyScrambleEnabled: Boolean,
    onResetToRoot: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            if (!isReplyingToRoot) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.threads_replying_to_snippet,
                            messageDisplaySnippet(replyTarget, privacyScrambleEnabled)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onResetToRoot,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.round_close_24),
                            contentDescription = stringResource(R.string.common_cancel),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.threads_reply_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default)
                    )
                }

                IconButton(
                    onClick = onSend,
                    enabled = draft.isNotBlank()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.round_send_24),
                        contentDescription = stringResource(R.string.common_send),
                        tint = if (draft.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }
        }
    }
}
