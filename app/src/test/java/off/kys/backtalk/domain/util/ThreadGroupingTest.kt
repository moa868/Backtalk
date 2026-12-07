package off.kys.backtalk.domain.util

import off.kys.backtalk.domain.model.MessageId
import off.kys.backtalk.presentation.model.MessageUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadGroupingTest {

    private fun msg(
        id: Long,
        text: String = "msg $id",
        timestamp: Long = id * 1_000L,
        repliedToId: Long? = null
    ) = MessageUiModel(
        id = MessageId(id),
        text = text,
        timestamp = timestamp,
        repliedToId = repliedToId?.let { MessageId(it) },
        editedText = null,
        editedAt = null,
        voicePath = null,
        voiceDuration = null,
        waveformData = null,
        isReminder = false,
        originalCreationTimestamp = null,
        scheduledTimestamp = null,
        isPinned = false,
        mediaPath = null,
        mediaPaths = null,
        mediaType = null,
        isDefaultCaption = false,
        isLocked = false,
        canEdit = true,
        hasImages = false,
        hasVoice = false,
        hasText = true,
        hasRepliedMessage = repliedToId != null,
        hasTags = false,
        isImageOnly = false,
        visibleText = text
    )

    @Test
    fun `every standalone message is its own post regardless of time gap`() {
        val messages = listOf(
            msg(1, "Post 1", timestamp = 1_000L),
            msg(2, "Post 2", timestamp = 2_000L),
            msg(3, "Post 3", timestamp = 3_000L)
        )

        val posts = ThreadGrouping.buildFeedPosts(messages)
        assertEquals(3, posts.size)
        // Newest post first
        assertEquals(MessageId(3), posts[0].root.id)
        assertEquals(MessageId(2), posts[1].root.id)
        assertEquals(MessageId(1), posts[2].root.id)
        assertEquals(0, posts[0].commentCount)
    }

    @Test
    fun `nested comments stay grouped under their parent comment in DFS order`() {
        val messages = listOf(
            msg(1, "Post A", timestamp = 1_000L),
            msg(2, "Comment B1", timestamp = 2_000L, repliedToId = 1),
            msg(3, "Comment B2", timestamp = 3_000L, repliedToId = 1),
            msg(4, "Nested C1 on B1", timestamp = 4_000L, repliedToId = 2),
            msg(5, "Nested D1 on C1", timestamp = 5_000L, repliedToId = 4)
        )

        val posts = ThreadGrouping.buildFeedPosts(messages)
        assertEquals(1, posts.size)
        val post = posts[0]
        assertEquals(MessageId(1), post.root.id)
        assertEquals(4, post.commentCount)

        // Order should be B1 -> C1 -> D1 -> B2 (DFS branch order)
        assertEquals(
            listOf(MessageId(2), MessageId(4), MessageId(5), MessageId(3)),
            post.comments.map { it.message.id }
        )
        assertEquals(listOf(1, 2, 3, 1), post.comments.map { it.depth })
        assertEquals(2, post.comments[0].subtreeReplyCount)
        assertTrue(post.comments[0].hasChildren)
        assertFalse(post.comments[3].hasChildren)
    }

    @Test
    fun `deleted parent turns surviving reply into post with deleted flag`() {
        val messages = listOf(
            msg(2, "Orphan B", timestamp = 2_000L, repliedToId = 1),
            msg(3, "Reply C to B", timestamp = 3_000L, repliedToId = 2)
        )

        val posts = ThreadGrouping.buildFeedPosts(messages)
        assertEquals(1, posts.size)
        assertEquals(MessageId(2), posts[0].root.id)
        assertTrue(posts[0].isParentDeleted)
        assertNull(posts[0].parentMessage)
        assertEquals(1, posts[0].commentCount)
        assertEquals(MessageId(3), posts[0].comments[0].message.id)
    }

    @Test
    fun `drilling into a nested comment shows its parent quote and its own nested replies`() {
        val messages = listOf(
            msg(1, "Post A", timestamp = 1_000L),
            msg(2, "Comment B", timestamp = 2_000L, repliedToId = 1),
            msg(3, "Reply C to B", timestamp = 3_000L, repliedToId = 2),
            msg(4, "Reply D to C", timestamp = 4_000L, repliedToId = 3)
        )

        val detail = ThreadGrouping.buildPostDetail(MessageId(2), messages)
        assertNotNull(detail)
        assertEquals(MessageId(2), detail!!.root.id)
        assertEquals(MessageId(1), detail.parentMessage?.id)
        assertFalse(detail.isParentDeleted)
        assertEquals(2, detail.commentCount)
        assertEquals(listOf(MessageId(3), MessageId(4)), detail.comments.map { it.message.id })
        assertEquals(listOf(1, 2), detail.comments.map { it.depth })
    }

    @Test
    fun `subtree reply counts count all transitive replies`() {
        val messages = listOf(
            msg(1, "A"),
            msg(2, "B", repliedToId = 1),
            msg(3, "C", repliedToId = 2),
            msg(4, "D", repliedToId = 1)
        )

        val counts = ThreadGrouping.computeSubtreeReplyCounts(messages)
        assertEquals(3, counts[MessageId(1)])
        assertEquals(1, counts[MessageId(2)])
        assertEquals(null, counts[MessageId(3)])
        assertEquals(null, counts[MessageId(4)])
    }
}
