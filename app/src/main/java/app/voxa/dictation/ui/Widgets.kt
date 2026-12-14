package app.voxa.dictation.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.delay

@Composable
fun VCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, hint: String? = null) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    if (hint != null) {
        Text(hint, fontSize = 13.sp, color = Mute, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun VButton(
    text: String,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var down by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (down) 0.97f else 1f, label = "press")
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
        color = if (primary) Color.White else Ink,
        textAlign = TextAlign.Center,
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) Pink else Bg)
            .border(1.dp, if (primary) Pink else Line, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    )
}

/** Copy button that visibly turns into "Copied" for a moment. */
@Composable
fun CopyChip(
    modifier: Modifier = Modifier,
    label: String = "Copy",
    onCopy: () -> Unit
) {
    var copied by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val t by animateFloatAsState(if (copied) 1f else 0f, label = "copyfill")
    val pop by animateFloatAsState(
        if (copied) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "copypop"
    )
    val scale = 1f + 0.08f * pop

    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(lerp(Color.Transparent, Pink, t))
            .border(1.dp, lerp(Line, Pink, t), RoundedCornerShape(14.dp))
            .clickable {
                onCopy()
                copied = true
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } catch (e: Exception) {
                    // haptics are optional
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (copied) {
            TickIcon(Color.White, 15.dp)
            Spacer(Modifier.width(7.dp))
            Text("Copied", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        } else {
            CopyIcon(Ink, 15.dp)
            Spacer(Modifier.width(7.dp))
            Text(label, fontSize = 14.sp, color = Ink)
        }
    }
}

@Composable
fun VField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, color = Mute, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun VArea(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, color = Mute, fontSize = 14.sp) },
        minLines = 3,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
    focusedBorderColor = Pink,
    unfocusedBorderColor = Line,
    cursorColor = Pink,
    focusedContainerColor = Bg,
    unfocusedContainerColor = Bg
)

@Composable
fun ToggleRow(label: String, hint: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, color = Ink)
            if (hint != null) Text(hint, fontSize = 12.sp, color = Mute)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Pink,
                uncheckedThumbColor = Mute,
                uncheckedTrackColor = Plane,
                uncheckedBorderColor = Line
            )
        )
    }
}

@Composable
fun EmptyBox(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 14.sp, color = Mute, textAlign = TextAlign.Center)
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 13.sp,
        color = if (on) Color.White else Ink,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) Pink else Color.Transparent)
            .border(1.dp, if (on) Pink else Color(0xFF5A3350), RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
