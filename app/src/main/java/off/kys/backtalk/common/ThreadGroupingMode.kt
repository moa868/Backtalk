package off.kys.backtalk.common

import androidx.annotation.StringRes
import off.kys.backtalk.R

/**
 * Strategy used to group messages into conversation threads.
 */
enum class ThreadGroupingMode(@get:StringRes val labelRes: Int) {
    /** Only messages linked by explicit reply chains (including multi-level nested replies). */
    STRICT_REPLIES(R.string.threads_mode_strict_replies),

    /** Reply chains plus consecutive standalone messages sent within the grouping time window. */
    REPLIES_AND_TIME_GAP(R.string.threads_mode_replies_and_time)
}
