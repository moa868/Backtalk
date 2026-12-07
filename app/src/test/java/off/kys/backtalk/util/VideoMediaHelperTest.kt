package off.kys.backtalk.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoMediaHelperTest {

    @Test
    fun `detects common video file extensions`() {
        assertTrue(VideoMediaHelper.isVideoPath("/data/user/0/app/files/media/clip.mp4"))
        assertTrue(VideoMediaHelper.isVideoPath("file:///storage/clip.MOV"))
        assertTrue(VideoMediaHelper.isVideoPath("sample.mkv?query=1"))
        assertFalse(VideoMediaHelper.isVideoPath("/data/user/0/app/files/media/photo.jpg"))
        assertFalse(VideoMediaHelper.isVideoPath("/data/user/0/app/files/media/anim.gif"))
        assertFalse(VideoMediaHelper.isVideoPath(null))
    }

    @Test
    fun `formats durations cleanly`() {
        assertEquals("0:00", VideoMediaHelper.formatDuration(0L))
        assertEquals("0:05", VideoMediaHelper.formatDuration(5_000L))
        assertEquals("1:23", VideoMediaHelper.formatDuration(83_400L))
        assertEquals("1:01:05", VideoMediaHelper.formatDuration(3_665_000L))
    }
}
