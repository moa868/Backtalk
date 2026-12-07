package off.kys.backtalk.presentation.screen.threads.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import off.kys.backtalk.R
import off.kys.backtalk.presentation.model.MessageUiModel
import off.kys.backtalk.presentation.screen.messages.components.SmartText
import off.kys.backtalk.util.PrivacyScrambler

/**
 * Displays text with "Watch-Your-Back" privacy scramble support:
 * - When [privacyScrambleEnabled] is true, renders deterministic symbols/letters/emojis by default.
 * - Single tap toggles between original text and scrambled text.
 * - Automatically reverts to scrambled after 10 seconds of inactivity.
 */
@Composable
fun ScrambleableThreadText(
    text: String,
    seed: Long,
    privacyScrambleEnabled: Boolean,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier
) {
    var isRevealed by remember(seed, privacyScrambleEnabled) { mutableStateOf(false) }
    var interactionTick by remember(seed, privacyScrambleEnabled) { mutableIntStateOf(0) }
    val isScrambled = privacyScrambleEnabled && !isRevealed
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(privacyScrambleEnabled, isRevealed, interactionTick) {
        if (privacyScrambleEnabled && isRevealed) {
            delay(10_000L)
            isRevealed = false
        }
    }

    val interactionModifier = modifier
        .then(
            if (privacyScrambleEnabled && isRevealed) {
                Modifier.pointerInput(seed) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                interactionTick++
                            }
                        }
                    }
                }
            } else Modifier
        )
        .then(
            if (privacyScrambleEnabled) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { isRevealed = !isRevealed }
                )
            } else Modifier
        )

    if (isScrambled) {
        val scrambledText = remember(seed, text) { PrivacyScrambler.scramble(text, seed) }
        Text(
            text = scrambledText,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            modifier = interactionModifier
        )
    } else {
        SmartText(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            clickableLink = !privacyScrambleEnabled,
            modifier = interactionModifier
        )
    }
}

@Composable
fun messageDisplaySnippet(
    message: MessageUiModel,
    privacyScrambleEnabled: Boolean
): String {
    val raw = message.visibleText
    if (raw.isNotBlank()) {
        return if (privacyScrambleEnabled) {
            remember(message.id, raw) { PrivacyScrambler.scramble(raw, message.id.value) }
        } else {
            raw
        }
    }
    return when {
        message.hasVoice -> stringResource(R.string.chat_voice_message)
        message.hasImages -> stringResource(R.string.chat_media_image)
        else -> stringResource(R.string.chat_media_general)
    }
}
