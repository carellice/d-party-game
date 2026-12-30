package app.dpartygame

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.flaviocecca.ondalunga.ui.ChunkyButton
import com.flaviocecca.ondalunga.ui.GameDialog
import com.flaviocecca.ondalunga.ui.GameTextField
import java.security.MessageDigest

internal const val PIN_LENGTH = 6

/**
 * This code is public, so it only holds the hash of the PIN.
 * shortcut: six digits can still be guessed from their hash, move the check to a server if it must resist more than curiosity
 */
private const val PIN_HASH = "d7fdeffc0f8ba1b3f6b504bed173480e62a2915fb118d0e2a6f946131ac6fbcc"

internal fun pinIsRight(pin: String): Boolean =
    MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) } == PIN_HASH

/** Asks for the PIN every time, and opens as soon as the last digit is right. */
@Composable
internal fun PinDialog(game: String, onClose: () -> Unit, onRight: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    GameDialog(
        title = "$game è riservato",
        onDismiss = onClose,
        actions = { ChunkyButton("Annulla", onClose, color = Ivory, contentColor = Ink) },
        color = Color(0xFF6B1030),
    ) {
        Text(
            if (wrong) "PIN sbagliato, riprova." else "Scrivi il PIN per entrare.",
            color = Ivory.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp,
        )
        GameTextField(
            value = pin,
            onValueChange = { text ->
                pin = text.filter(Char::isDigit).take(PIN_LENGTH)
                if (pin.isNotEmpty()) wrong = false
                if (pin.length == PIN_LENGTH) {
                    if (pinIsRight(pin)) onRight() else { wrong = true; pin = "" }
                }
            },
            label = "",
            accent = Brass,
            placeholder = "PIN",
            showLabel = false,
            floor = Color(0xFF3A0719),
            pin = true,
            modifier = Modifier.focusRequester(focus).semantics { contentDescription = "PIN" },
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
