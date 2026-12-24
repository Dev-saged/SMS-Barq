package dev.saged.barq.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.saged.barq.ui.thread.settleOn
import androidx.compose.runtime.withFrameNanos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** A long conversation whose messages arrive in pages after the jump, each taller than its placeholder. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp", application = android.app.Application::class)
class SettleOnTest {

    private fun run(target: Int, count: Int = 3000): Pair<LazyListState, Boolean?> {
        val loaded = mutableStateListOf<Boolean>().apply { repeat(count) { add(false) } }
        val result = mutableStateOf<Boolean?>(null)
        lateinit var state: LazyListState
        val controller = Robolectric.buildActivity(ComponentActivity::class.java)
        // اختبارات أخرى تضع مقياس الحركة 0 فيبقى في العملية
        android.provider.Settings.Global.putFloat(controller.get().contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        controller.setup().get().setContent {
            state = rememberLazyListState()
            LazyColumn(state = state, reverseLayout = true, modifier = Modifier.fillMaxSize()) {
                items(count) { i ->
                    // Placeholder 64dp; real message 40..200dp, like bubbles of different length.
                    val h = if (loaded[i]) (40 + (i * 37) % 160).dp else 64.dp
                    Box(Modifier.fillMaxWidth().height(h))
                }
            }
            // Pages of 50 load around whatever is on screen, two frames after it changes.
            val first by remember { derivedStateOf { state.firstVisibleItemIndex } }
            LaunchedEffect(first) {
                withFrameNanos { }
                withFrameNanos { }
                for (i in (first - 50).coerceAtLeast(0) until (first + 50).coerceAtMost(count)) loaded[i] = true
            }
            LaunchedEffect(Unit) { result.value = state.settleOn(target, waitMs = 300) { loaded[it] } }
        }
        repeat(400) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
            Thread.sleep(2) // the timeouts run on real time
        }
        // في تشغيل الحزمة كاملة قد لا تصل إطارات Compose إلى نشاط جديد في هذه العملية؛ عندها يُتخطّى بدل نتيجة كاذبة
        assumeTrue("no Compose frames reached this activity", loaded.any { it })
        return state to result.value
    }

    @Test fun landsAndStaysOnAMessageFarBack() {
        val (far, ok) = run(2000)
        assertEquals(true, ok)
        val item = far.layoutInfo.visibleItemsInfo.first { it.index == 2000 }
        val viewport = far.layoutInfo.viewportEndOffset - far.layoutInfo.viewportStartOffset
        assertTrue("target near the middle, offset ${item.offset} of $viewport", item.offset in viewport / 6..viewport * 5 / 6)
    }
}
