package off.kys.backtalk.domain.util

import androidx.compose.runtime.Immutable
import off.kys.backtalk.domain.model.MessageId
import off.kys.backtalk.presentation.model.MessageUiModel

/**
 * One comment inside a post's nested comment tree, ordered in branch-preserving DFS order.
 */
@Immutable
data class ThreadCommentItem(
    val message: MessageUiModel,
    val depth: Int,
    val directParent: MessageUiModel?,
    val subtreeReplyCount: Int,
    val hasChildren: Boolean
)

/**
 * A Threads-style post (every standalone message, or surviving root whose parent was deleted)
 * together with its nested comments tree.
 */
@Immutable
data class ThreadPost(
    val root: MessageUiModel,
    val comments: List<ThreadCommentItem>,
    val parentMessage: MessageUiModel?,
    val isParentDeleted: Boolean
) {
    val commentCount: Int get() = comments.size
}

/**
 * Pure Threads grouping logic:
 * - Every standalone message (no existing parent) is rendered as its own post in the feed.
 * - Only messages that explicitly reply to a post (or reply to any of its comments) are placed
 *   into that post's comments.
 * - Comments support arbitrary nesting (replying to a reply) and are ordered depth-first so each
 *   nested reply stays directly beneath the comment it answers.
 */
object ThreadGrouping {

    /**
     * Counts all transitive reply descendants for every message that has at least one reply.
     */
    fun computeSubtreeReplyCounts(messages: List<MessageUiModel>): Map<MessageId, Int> {
        if (messages.isEmpty()) return emptyMap()

        val existingIds = HashSet<MessageId>(messages.size * 2)
        val childrenByParent = HashMap<MessageId, MutableList<MessageId>>()
        for (message in messages) {
            existingIds.add(message.id)
        }
        for (message in messages) {
            val parentId = message.repliedToId ?: continue
            if (parentId in existingIds && parentId != message.id) {
                childrenByParent.getOrPut(parentId) { mutableListOf() }.add(message.id)
            }
        }

        val counts = HashMap<MessageId, Int>()
        for (parentId in childrenByParent.keys) {
            val visited = HashSet<MessageId>()
            val stack = ArrayDeque<MessageId>()
            visited.add(parentId)
            childrenByParent[parentId]?.forEach { child ->
                if (visited.add(child)) stack.addLast(child)
            }
            var total = 0
            while (stack.isNotEmpty()) {
                val current = stack.removeLast()
                total++
                childrenByParent[current]?.forEach { child ->
                    if (visited.add(child)) stack.addLast(child)
                }
            }
            if (total > 0) {
                counts[parentId] = total
            }
        }
        return counts
    }

    /**
     * Builds the Threads feed: every standalone message (or orphan whose parent was deleted) is
     * a post, newest first. Only explicit replies (including nested replies) join a post's comments.
     */
    fun buildFeedPosts(messages: List<MessageUiModel>): List<ThreadPost> {
        if (messages.isEmpty()) return emptyList()

        val sorted = messages.sortedBy { it.timestamp }
        val byId = sorted.associateBy { it.id }
        val childrenByParent = buildChildrenMap(sorted, byId)
        val subtreeCounts = computeSubtreeReplyCounts(sorted)

        val rootMessages = sorted.filter { msg ->
            val parentId = msg.repliedToId
            parentId == null || parentId !in byId || parentId == msg.id
        }

        return rootMessages
            .sortedByDescending { it.timestamp }
            .map { root ->
                val comments = collectNestedComments(
                    rootId = root.id,
                    byId = byId,
                    childrenByParent = childrenByParent,
                    subtreeCounts = subtreeCounts
                )
                ThreadPost(
                    root = root,
                    comments = comments,
                    parentMessage = null,
                    isParentDeleted = root.repliedToId != null && root.repliedToId !in byId
                )
            }
    }

    /**
     * Builds the detail view for any message (either a top-level post or a drilled-in comment),
     * showing its optional quoted parent and all nested comments hanging beneath it.
     */
    fun buildPostDetail(
        focusMessageId: MessageId,
        messages: List<MessageUiModel>
    ): ThreadPost? {
        if (messages.isEmpty()) return null

        val sorted = messages.sortedBy { it.timestamp }
        val byId = sorted.associateBy { it.id }
        val focus = byId[focusMessageId] ?: return null
        val childrenByParent = buildChildrenMap(sorted, byId)
        val subtreeCounts = computeSubtreeReplyCounts(sorted)

        val parent = focus.repliedToId?.let { byId[it] }
        val comments = collectNestedComments(
            rootId = focus.id,
            byId = byId,
            childrenByParent = childrenByParent,
            subtreeCounts = subtreeCounts
        )

        return ThreadPost(
            root = focus,
            comments = comments,
            parentMessage = parent,
            isParentDeleted = focus.repliedToId != null && parent == null
        )
    }

    private fun buildChildrenMap(
        sortedAscending: List<MessageUiModel>,
        byId: Map<MessageId, MessageUiModel>
    ): Map<MessageId, List<MessageUiModel>> {
        val map = HashMap<MessageId, MutableList<MessageUiModel>>()
        for (msg in sortedAscending) {
            val parentId = msg.repliedToId ?: continue
            if (parentId in byId && parentId != msg.id) {
                map.getOrPut(parentId) { mutableListOf() }.add(msg)
            }
        }
        return map
    }

    /**
     * Iterative depth-first traversal (oldest sibling first) so nested replies stay directly under
     * the comment they reply to, with cycle protection.
     */
    private fun collectNestedComments(
        rootId: MessageId,
        byId: Map<MessageId, MessageUiModel>,
        childrenByParent: Map<MessageId, List<MessageUiModel>>,
        subtreeCounts: Map<MessageId, Int>
    ): List<ThreadCommentItem> {
        val result = mutableListOf<ThreadCommentItem>()
        val visited = HashSet<MessageId>()
        visited.add(rootId)

        // Stack holds pairs of (message, depth)
        val stack = ArrayDeque<Pair<MessageUiModel, Int>>()
        val directChildren = childrenByParent[rootId].orEmpty()
        for (i in directChildren.lastIndex downTo 0) {
            val child = directChildren[i]
            if (visited.add(child.id)) {
                stack.addLast(child to 1)
            }
        }

        while (stack.isNotEmpty()) {
            val (current, depth) = stack.removeLast()
            val childList = childrenByParent[current.id].orEmpty()
                .filter { it.id !in visited }
            val subCount = subtreeCounts[current.id] ?: 0
            result.add(
                ThreadCommentItem(
                    message = current,
                    depth = depth,
                    directParent = current.repliedToId?.let { byId[it] },
                    subtreeReplyCount = subCount,
                    hasChildren = childList.isNotEmpty()
                )
            )
            for (i in childList.lastIndex downTo 0) {
                val grandChild = childList[i]
                if (visited.add(grandChild.id)) {
                    stack.addLast(grandChild to (depth + 1))
                }
            }
        }

        return result
    }
}
