package app.psiboard.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.psiboard.data.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One keyboard key. [repeat] makes holding it fire repeatedly (backspace).
 * [hint] is a small secondary glyph in the corner, revealed by long-press ([onLongPress]).
 */
@Composable
fun Key(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    alt: Boolean = false,
    repeat: Boolean = false,
    fontFamily: FontFamily? = null,
    fontSize: Int = 20,
    textColor: Color? = null,
    bgColor: Color? = null,
    onLongPress: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = psiColors()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    fun buzz() { if (Store.haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
    val currentClick by rememberUpdatedState(onClick)
    val currentLong by rememberUpdatedState(onLongPress)

    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) c.pressed else bgColor ?: if (alt) c.keyAlt else c.key)
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        buzz()
                        if (repeat) {
                            var fired = false
                            val job = scope.launch {
                                delay(350); fired = true
                                while (true) { currentClick(); delay(45) }
                            }
                            tryAwaitRelease()
                            job.cancel()
                            if (!fired) currentClick()
                        } else tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { if (!repeat) currentClick() },
                    onLongPress = { currentLong?.let { buzz(); it() } },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = textColor ?: c.text,
            fontSize = fontSize.sp,
            fontFamily = fontFamily,
            maxLines = 1,
        )
        if (hint != null) {
            Text(
                hint,
                color = c.hint,
                fontSize = 10.sp,
                fontFamily = MathFont,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp, top = 1.dp),
            )
        }
    }
}
