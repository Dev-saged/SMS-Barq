package dev.saged.barq.ui

import android.animation.ValueAnimator
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * Compose's own animations follow the system "remove animations" setting; ui_audit relies on this and
 * only asks hand-made frame loops and haptics to check the setting themselves.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AnimatorScaleTest {

    private fun loopValue(scale: Float): Float {
        val c = Robolectric.buildActivity(ComponentActivity::class.java)
        Settings.Global.putFloat(c.get().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        ValueAnimator::class.java.getDeclaredMethod("setDurationScale", Float::class.java)
            .apply { isAccessible = true }.invoke(null, scale)
        c.setup()
        var last = -1f
        c.get().setContent {
            val v by rememberInfiniteTransition(label = "loop")
                .animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "loop")
            last = v
        }
        // خطوات بحجم إطار، حتى تُرسم الإطارات فعلاً.
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16)) }
        c.pause().stop().destroy()
        ValueAnimator::class.java.getDeclaredMethod("setDurationScale", Float::class.java)
            .apply { isAccessible = true }.invoke(null, 1f)
        return last
    }

    // اختبار واحد بالترتيب: بعد ضبط المقياس على 0 يبقى عالقاً داخل العملية فلا يُعاد قياس التشغيل العادي بعده.
    @Test fun loopsRunNormallyAndStopWhenAnimationsAreRemoved() {
        val normal = loopValue(1f)
        assertTrue("loop should be mid-way, was $normal", normal > 0f && normal < 1f)
        assertEquals(1f, loopValue(0f), 0.001f)
    }
}
