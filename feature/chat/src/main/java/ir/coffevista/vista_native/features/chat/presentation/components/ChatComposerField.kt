package ir.coffevista.vista_native.features.chat.presentation.components

import android.content.Context
import android.icu.text.BreakIterator
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.viewinterop.AndroidView
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.text.InputType
import android.util.TypedValue
import android.view.inputmethod.BaseInputConnection
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import ir.coffevista.vista_native.core.designsystem.component.BufferedTextTracker
import ir.coffevista.vista_native.core.designsystem.component.VistaEmojiSpan
import ir.coffevista.vista_native.features.chat.presentation.isChatDarkTheme

/**
 * کنترلر فیلد ورودی پیام برای شکلک‌ها، صفحه‌کلید و عملکرد سریع
 */
class ChatComposerController {
    var onInsertEmoji: ((String) -> Unit)? = null
    var onDispatchBackspace: (() -> Unit)? = null
    var onRequestKeyboard: (() -> Unit)? = null
    var onHideKeyboard: (() -> Unit)? = null
    var onClearFocus: ((Boolean) -> Unit)? = null

    fun insertEmoji(symbol: String) {
        onInsertEmoji?.invoke(symbol)
    }

    fun dispatchBackspace() {
        onDispatchBackspace?.invoke()
    }

    fun openKeyboard() {
        onRequestKeyboard?.invoke()
    }

    fun closeKeyboard() {
        onHideKeyboard?.invoke()
    }

    fun clearFocus(cancelPendingOpen: Boolean = true) {
        onClearFocus?.invoke(cancelPendingOpen)
    }
}

/**
 * فیلد ورودی پیام با کارایی بالا، پشتیبانی کامل از متن فارسی/RTL و تعامل بدون تأخیر
 */
@Composable
fun ChatComposerField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusText: () -> Unit,
    controller: ChatComposerController,
    modifier: Modifier = Modifier,
    isEmojiPanelOpen: Boolean = false,
    focusRequester: FocusRequester? = null,
    hint: String = "پیام",
    maxLines: Int = 6,
    onMultilineChanged: ((Boolean) -> Unit)? = null,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val actualFocusRequester = focusRequester ?: remember { FocusRequester() }
    // Resolve alignment from the first strong character.  `ContentOrRtl`
    // falls back to RTL while a fresh Latin draft is still being composed,
    // which makes English text look as if it starts in the middle.
    val firstStrongCharacter = value.text.firstOrNull { it.isLetterOrDigit() }
    val isRtlParagraph = firstStrongCharacter?.let { character ->
        character in '\u0590'..'\u08FF' || character in '\uFB1D'..'\uFEFC'
    } ?: true
    val latestValue = rememberUpdatedState(value)
    val latestOnValueChange = rememberUpdatedState(onValueChange)
    val latestOnFocusText = rememberUpdatedState(onFocusText)
    val latestIsEmojiPanelOpen = rememberUpdatedState(isEmojiPanelOpen)
    val latestKeyboardController = rememberUpdatedState(keyboardController)
    val latestOnMultilineChanged = rememberUpdatedState(onMultilineChanged)
    val editTextRef = remember { arrayOfNulls<EditText>(1) }
    val isRequestingKeyboard = remember { booleanArrayOf(false) }
    val lastReportedMultiline = remember { booleanArrayOf(false) }
    val pendingKeyboardRunnables = remember { mutableListOf<Runnable>() }
    val textTracker = remember { BufferedTextTracker(value.text) }

    fun notifyMultiline(et: EditText) {
        val multiline = et.lineCount > 1
        if (lastReportedMultiline[0] != multiline) {
            lastReportedMultiline[0] = multiline
            latestOnMultilineChanged.value?.invoke(multiline)
        }
    }

    fun cancelPendingKeyboardRequests(et: EditText?) {
        if (pendingKeyboardRunnables.isEmpty()) return
        pendingKeyboardRunnables.forEach { runnable ->
            et?.removeCallbacks(runnable)
        }
        pendingKeyboardRunnables.clear()
    }

    fun focusEditTextAndShowIme(et: EditText) {
        if (editTextRef[0] !== et) return
        val wasRequesting = isRequestingKeyboard[0]
        isRequestingKeyboard[0] = true
        try {
            et.isFocusable = true
            et.isFocusableInTouchMode = true
            if (!et.hasFocus()) {
                et.requestFocus()
            }
            val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(et, 0)
            val activity = et.context.findActivity() ?: et.rootView.context.findActivity()
            val window = activity?.window
            if (window != null) {
                androidx.core.view.WindowCompat.getInsetsController(window, et)
                    .show(WindowInsetsCompat.Type.ime())
            }
        } finally {
            isRequestingKeyboard[0] = wasRequesting
        }
    }

    DisposableEffect(controller, actualFocusRequester) {
        controller.onInsertEmoji = { symbol ->
            val et = editTextRef[0]
            val editable = et?.editableText
            if (et != null && editable != null) {
                val selStart = et.selectionStart.takeIf { it >= 0 }
                    ?: latestValue.value.selection.min.coerceIn(0, editable.length)
                val selEnd = et.selectionEnd.takeIf { it >= 0 }
                    ?: latestValue.value.selection.max.coerceIn(0, editable.length)
                val start = minOf(selStart, selEnd).coerceIn(0, editable.length)
                val end = maxOf(selStart, selEnd).coerceIn(start, editable.length)
                editable.replace(start, end, symbol)
            } else {
                val currentValue = latestValue.value
                val currentText = currentValue.text
                val start = currentValue.selection.min.coerceIn(0, currentText.length)
                val end = currentValue.selection.max.coerceIn(start, currentText.length)
                val newText = currentText.substring(0, start) + symbol + currentText.substring(end)
                val newCursor = start + symbol.length
                textTracker.onLocalInput(newText)
                latestOnValueChange.value(TextFieldValue(newText, TextRange(newCursor)))
            }
        }
        controller.onDispatchBackspace = {
            val et = editTextRef[0]
            val editable = et?.editableText
            if (et != null && editable != null) {
                val selStart = et.selectionStart.takeIf { it >= 0 }
                    ?: latestValue.value.selection.min.coerceIn(0, editable.length)
                val selEnd = et.selectionEnd.takeIf { it >= 0 }
                    ?: latestValue.value.selection.max.coerceIn(0, editable.length)
                val start = minOf(selStart, selEnd).coerceIn(0, editable.length)
                val end = maxOf(selStart, selEnd).coerceIn(start, editable.length)
                if (start != end) {
                    editable.delete(start, end)
                } else if (start > 0) {
                    val deleteStart = previousGraphemeStart(editable.toString(), start)
                    editable.delete(deleteStart, start)
                }
            } else {
                val currentValue = latestValue.value
                val currentText = currentValue.text
                val start = currentValue.selection.min.coerceIn(0, currentText.length)
                val end = currentValue.selection.max.coerceIn(start, currentText.length)
                if (start != end) {
                    val newText = currentText.substring(0, start) + currentText.substring(end)
                    textTracker.onLocalInput(newText)
                    latestOnValueChange.value(TextFieldValue(newText, TextRange(start)))
                } else if (start > 0) {
                    val deleteStart = previousGraphemeStart(currentText, start)
                    val newText = currentText.substring(0, deleteStart) + currentText.substring(start)
                    textTracker.onLocalInput(newText)
                    latestOnValueChange.value(TextFieldValue(newText, TextRange(deleteStart)))
                }
            }
        }
        controller.onRequestKeyboard = {
            if (!isRequestingKeyboard[0]) {
                isRequestingKeyboard[0] = true
                try {
                    val et = editTextRef[0]
                    // Cancel previously queued runnables so rapid taps cannot stack
                    // and so stale focus requests cannot fire after cancellation.
                    cancelPendingKeyboardRequests(et)
                    // Requesting focus here can synchronously trigger .onFocusChanged while
                    // emojiPanelVisible is still true during the IME transition; guard
                    // against re-entry into onFocusText -> openKeyboard().
                    actualFocusRequester.requestFocus()
                    latestKeyboardController.value?.show()
                    if (et != null) {
                        focusEditTextAndShowIme(et)
                        val immediate = Runnable { focusEditTextAndShowIme(et) }
                        pendingKeyboardRunnables.add(immediate)
                        et.post(immediate)
                        for (delayMs in longArrayOf(40L, 100L)) {
                            val delayed = Runnable { focusEditTextAndShowIme(et) }
                            pendingKeyboardRunnables.add(delayed)
                            et.postDelayed(delayed, delayMs)
                        }
                    }
                } finally {
                    isRequestingKeyboard[0] = false
                }
            }
        }
        controller.onHideKeyboard = {
            val et = editTextRef[0]
            cancelPendingKeyboardRequests(et)
            if (et != null) {
                val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                val activity = et.context.findActivity() ?: et.rootView.context.findActivity()
                val window = activity?.window
                if (window != null) {
                    androidx.core.view.WindowCompat.getInsetsController(window, et)
                        .hide(WindowInsetsCompat.Type.ime())
                }
                imm?.hideSoftInputFromWindow(et.windowToken, 0)
                et.clearFocus()
            } else {
                latestKeyboardController.value?.hide()
            }
        }
        controller.onClearFocus = { cancelPendingOpen ->
            val et = editTextRef[0]
            if (cancelPendingOpen) {
                cancelPendingKeyboardRequests(et)
            }
            et?.clearFocus()
        }
        onDispose {
            cancelPendingKeyboardRequests(editTextRef[0])
            controller.onInsertEmoji = null
            controller.onDispatchBackspace = null
            controller.onRequestKeyboard = null
            controller.onHideKeyboard = null
            controller.onClearFocus = null
            editTextRef[0] = null
        }
    }

    // The parent Composer is RTL for the Persian UI.  Give the editable
    // paragraph its own physical layout direction as well as TextDirection;
    // otherwise a Latin paragraph can still inherit an RTL placement.
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtlParagraph) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        val isDark = isChatDarkTheme()
        val textColor = (if (isDark) androidx.compose.ui.graphics.Color(0xFFF1F5F9) else androidx.compose.ui.graphics.Color(0xFF1E2732)).toArgb()
        val hintColor = (if (isDark) androidx.compose.ui.graphics.Color(0xFF7D8B99) else androidx.compose.ui.graphics.Color(0xFF8A959E)).toArgb()
        AndroidView(
            factory = { context ->
                // Override focusSearch to prevent ANR: when EditText inside a LazyColumn
                // gets focus, TwoDimensionalFocusSearchKt tries to scan all list items
                // via LazyLayoutBeyondBoundsModifierLocal, causing an infinite loop on main thread.
                // By returning `this` from focusSearch, we break the traversal cycle.
                object : EditText(context) {
                    override fun focusSearch(direction: Int): android.view.View = this
                }.apply {
                    editTextRef[0] = this
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f)
                    setOnTouchListener { _, event ->
                        if (event.action == android.view.MotionEvent.ACTION_UP && latestIsEmojiPanelOpen.value) {
                            latestOnFocusText.value()
                        }
                        false
                    }
                    setOnClickListener {
                        if (latestIsEmojiPanelOpen.value) latestOnFocusText.value()
                    }
                    background = null
                    setPadding(0, 0, 0, 0)
                    inputType = InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                        InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
                    setSingleLine(false)
                    setMaxLines(maxLines)
                    addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                        notifyMultiline(this)
                    }
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                        override fun afterTextChanged(editable: Editable?) {
                            if (editable == null || this@apply.tag == true) return
                            VistaEmojiSpan.applySpans(context, editable)
                            val currentText = editable.toString()
                            textTracker.onLocalInput(currentText)
                            val selStart = selectionStart.coerceIn(0, editable.length)
                            val selEnd = selectionEnd.coerceIn(0, editable.length)
                            latestOnValueChange.value(
                                TextFieldValue(
                                    currentText,
                                    TextRange(selStart, selEnd),
                                ),
                            )
                            post { if (editTextRef[0] === this@apply) notifyMultiline(this@apply) }
                        }
                    })
                }
            },
            modifier = modifier
                .focusRequester(actualFocusRequester)
                .onFocusChanged {
                    if (it.isFocused && !isRequestingKeyboard[0]) {
                        latestOnFocusText.value()
                    }
                }
                .semantics {
                    contentDescription = hint
                },
            update = { editText ->
                if (editText.hint?.toString() != hint) {
                    editText.hint = hint
                }
                val desiredDirection = if (isRtlParagraph) {
                    android.view.View.TEXT_DIRECTION_RTL
                } else {
                    android.view.View.TEXT_DIRECTION_LTR
                }
                if (editText.textDirection != desiredDirection) {
                    editText.textDirection = desiredDirection
                }
                if (editText.currentTextColor != textColor) {
                    editText.setTextColor(textColor)
                }
                if (editText.currentHintTextColor != hintColor) {
                    editText.setHintTextColor(hintColor)
                }
                val reconciledText = textTracker.reconcileExternal(value.text)
                val currentEditText = editText.text.toString()
                if (currentEditText != reconciledText) {
                    val selMin = value.selection.min.coerceIn(0, reconciledText.length)
                    val selMax = value.selection.max.coerceIn(selMin, reconciledText.length)
                    editText.tag = true
                    try {
                        editText.setText(reconciledText)
                        editText.setSelection(selMin, selMax)
                        VistaEmojiSpan.applySpans(editText.context, editText.text)
                    } finally {
                        editText.tag = false
                    }
                    editText.post { if (editTextRef[0] === editText) notifyMultiline(editText) }
                } else if (currentEditText == value.text) {
                    val composingStart = BaseInputConnection.getComposingSpanStart(editText.text)
                    if (composingStart < 0) {
                        val targetMin = value.selection.min.coerceIn(0, currentEditText.length)
                        val targetMax = value.selection.max.coerceIn(targetMin, currentEditText.length)
                        val actualStart = editText.selectionStart
                        val actualEnd = editText.selectionEnd
                        val actualMin = minOf(actualStart, actualEnd)
                        val actualMax = maxOf(actualStart, actualEnd)
                        if (actualStart >= 0 && (actualMin != targetMin || actualMax != targetMax)) {
                            editText.setSelection(targetMin, targetMax)
                        }
                    }
                }
            },
        )
    }
}

private fun previousGraphemeStart(text: String, cursor: Int): Int {
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(text)
    return iterator.preceding(cursor).takeIf { it != BreakIterator.DONE } ?: 0
}

internal tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
