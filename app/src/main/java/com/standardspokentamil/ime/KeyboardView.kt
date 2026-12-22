package com.standardspokentamil.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.standardspokentamil.R
import com.standardspokentamil.layout.KeyDef
import com.standardspokentamil.layout.TamSstLayout
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class KeyboardView(context: Context, private val listener: Listener) : View(context) {

    interface Listener {
        fun onText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onSwitchKeyboard()
        fun onShowKeyboardPicker()
        fun onSuggestionPicked(word: String)
    }

    enum class Mode { TAMIL, SYMBOLS }

    private enum class ShiftState { OFF, ONCE, LOCKED }

    private enum class KeyType { CHAR, SHIFT, BACKSPACE, SYMBOLS, SWITCH_IME, SPACE, ENTER, SPACER, SUGGESTION }

    private class SoftKey(val type: KeyType, val def: KeyDef? = null, val weight: Float = 1f) {
        val bounds = RectF()
    }

    var enterLabel: String = "\u23CE"
        set(value) {
            field = value
            invalidate()
        }

    /** Whether the globe key is shown; hidden when there is no other keyboard to switch to. */
    var showSwitchKey: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            layoutKeys()
            invalidate()
        }

    /** Whether the suggestion bar above the keys is shown; hidden while there are no words to suggest. */
    var showSuggestionStrip: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            layoutKeys()
            invalidate()
        }

    var suggestions: List<String> = emptyList()
        set(value) {
            if (field == value) return
            field = value
            if (pressedKey?.type == KeyType.SUGGESTION || isStripTouched) cancelPress()
            suggestionKeys = value.map { SoftKey(KeyType.SUGGESTION) }
            stripScroll = 0f
            layoutSuggestions()
            invalidate()
        }

    private var suggestionKeys: List<SoftKey> = emptyList()

    /** How far the suggestion bar is scrolled to the left, in pixels. */
    private var stripScroll = 0f
    private var isStripTouched = false
    private var isStripScrolling = false
    private var stripTouchX = 0f

    private var mode = Mode.TAMIL
    private var shiftState = ShiftState.OFF
    private var lastShiftTap = 0L

    private val letterRows: List<List<SoftKey>> = listOf(
        TamSstLayout.numberRow.map { SoftKey(KeyType.CHAR, it) },
        TamSstLayout.topRow.map { SoftKey(KeyType.CHAR, it) },
        listOf(SoftKey(KeyType.SPACER, weight = 0.5f)) +
            TamSstLayout.homeRow.map { SoftKey(KeyType.CHAR, it) } +
            SoftKey(KeyType.SPACER, weight = 0.5f),
        listOf(SoftKey(KeyType.SHIFT, weight = 1.5f)) +
            TamSstLayout.bottomRow.map { SoftKey(KeyType.CHAR, it) } +
            SoftKey(KeyType.BACKSPACE, weight = 1.5f),
        bottomControls(),
    )

    private val symbolRows: List<List<SoftKey>> = listOf(
        symbolKeys("1234567890"),
        symbolKeys("!@#$%^&*()"),
        symbolKeys("-_=+[]{}\\|"),
        symbolKeys("`~;:'\"<>/?") + SoftKey(KeyType.BACKSPACE, weight = 1.5f),
        bottomControls(),
    )

    private var rows = letterRows

    private val res = context.resources
    private val keyHeight = res.getDimension(R.dimen.kb_key_height)
    private val keyGap = res.getDimension(R.dimen.kb_key_gap)
    private val keyRadius = res.getDimension(R.dimen.kb_key_radius)
    private val keyboardPadding = res.getDimension(R.dimen.kb_padding)
    private val suggestionHeight = res.getDimension(R.dimen.kb_suggestion_height)
    private val stripHeight get() = if (showSuggestionStrip) suggestionHeight else 0f

    private val backgroundColor = ContextCompat.getColor(context, R.color.kb_background)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyColor = ContextCompat.getColor(context, R.color.kb_key)
    private val keyPressedColor = ContextCompat.getColor(context, R.color.kb_key_pressed)
    private val modifierColor = ContextCompat.getColor(context, R.color.kb_key_modifier)
    private val accentColor = ContextCompat.getColor(context, R.color.kb_key_accent)
    private val popupColor = ContextCompat.getColor(context, R.color.kb_popup)

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.kb_key_text)
        textAlign = Paint.Align.CENTER
        textSize = res.getDimension(R.dimen.kb_key_text_size)
    }
    private val modifierLabelPaint = Paint(labelPaint).apply {
        textSize = res.getDimension(R.dimen.kb_modifier_text_size)
    }
    private val suggestionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = labelPaint.color
        textAlign = Paint.Align.CENTER
        textSize = res.getDimension(R.dimen.kb_suggestion_text_size)
    }
    private val dividerColor = ContextCompat.getColor(context, R.color.kb_suggestion_divider)
    private val dividerWidth = res.getDimension(R.dimen.kb_suggestion_divider_width)
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.kb_key_hint)
        textAlign = Paint.Align.RIGHT
        textSize = res.getDimension(R.dimen.kb_hint_text_size)
    }

    private val globeIcon = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_kb_globe))
        .mutate().apply { setTint(labelPaint.color) }
    private val iconSize = res.getDimension(R.dimen.kb_icon_size)

    private val drawRect = RectF()

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var pressedKey: SoftKey? = null
    private var popupOptions: List<String> = emptyList()
    private var popupSelected = 0
    private var touchX = 0f
    private var popupTouchX = 0f
    private var isPopupSliding = false
    private val popupCells = mutableListOf<RectF>()
    private val popupFrame = RectF()

    private val isPopupShown get() = popupOptions.isNotEmpty()

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val longPressTimeout = 400L
    private val repeatStartDelay = 400L
    private val repeatInterval = 50L

    private val longPressRunnable = Runnable {
        val key = pressedKey ?: return@Runnable
        if (key.type == KeyType.SWITCH_IME) {
            cancelPress()
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            listener.onShowKeyboardPicker()
        } else {
            showPopup(key)
        }
    }

    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (pressedKey?.type != KeyType.BACKSPACE) return
            listener.onBackspace()
            postDelayed(this, repeatInterval)
        }
    }

    init {
        ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
            // With gesture navigation, navigationBars only covers the gesture handle; the taller
            // IME button bar (hide keyboard / switch keyboard) is reported as tappableElement.
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.tappableElement(),
            )
            if (v.paddingBottom != bars.bottom) {
                v.setPadding(0, 0, 0, bars.bottom)
                v.requestLayout()
            }
            insets
        }
    }

    fun reset(startMode: Mode) {
        cancelPress()
        shiftState = ShiftState.OFF
        setMode(startMode)
    }

    private fun bottomControls(): List<SoftKey> = listOf(
        SoftKey(KeyType.SYMBOLS, weight = 1.5f),
        SoftKey(KeyType.SWITCH_IME, weight = 1.5f),
        SoftKey(KeyType.CHAR, KeyDef("AB08", ",", ",")),
        SoftKey(KeyType.SPACE, weight = 4f),
        SoftKey(KeyType.CHAR, KeyDef("AB09", ".", ".", altOf("."), altOf("."))),
        SoftKey(KeyType.ENTER, weight = 1.5f),
    )

    private fun symbolKeys(chars: String): List<SoftKey> =
        chars.map { SoftKey(KeyType.CHAR, KeyDef("SYM", it.toString(), it.toString(), altOf(it.toString()))) }

    /** The AltGr character of a punctuation key in the X11 layout, if it has one. */
    private fun altOf(base: String): String? = TamSstLayout.punctuation.firstOrNull { it.base == base }?.alt

    private fun setMode(newMode: Mode) {
        mode = newMode
        rows = if (newMode == Mode.SYMBOLS) symbolRows else letterRows
        layoutKeys()
        invalidate()
    }

    private val isShifted get() = shiftState != ShiftState.OFF

    private fun primaryText(key: SoftKey): String {
        val def = key.def ?: return ""
        return when (mode) {
            Mode.TAMIL -> if (isShifted) def.shift else def.base
            Mode.SYMBOLS -> def.base
        }
    }

    /** The key's AltGr character (plain ASCII on the letter keys), shown as a hint and preselected on long-press. */
    private fun alternateText(key: SoftKey): String? {
        val def = key.def ?: return null
        val alternate = if (isShifted && mode == Mode.TAMIL) def.altShift else def.alt
        return alternate?.takeIf { it != primaryText(key) }
    }

    /** All distinct characters of a key with AltGr levels, in X11 level order, offered on long-press. */
    private fun longPressOptions(key: SoftKey): List<String> {
        val def = key.def ?: return emptyList()
        if (def.alt == null) return emptyList()
        val options = listOfNotNull(def.base, def.shift, def.alt, def.altShift).distinct()
        return if (options.size > 1) options else emptyList()
    }

    private fun showPopup(key: SoftKey) {
        val options = longPressOptions(key)
        if (options.isEmpty()) return
        popupOptions = options
        popupTouchX = touchX
        isPopupSliding = false
        val primary = primaryText(key)
        popupSelected = options.indexOf(alternateText(key)).takeIf { it >= 0 }
            ?: options.indexOfFirst { it != primary }

        val cellWidth = key.bounds.width()
        val totalWidth = cellWidth * options.size
        var left = (key.bounds.centerX() - totalWidth / 2).coerceIn(0f, width - totalWidth)
        val top = (key.bounds.top - keyHeight).coerceAtLeast(0f)
        popupFrame.set(left, top, left + totalWidth, top + keyHeight)
        popupCells.clear()
        repeat(options.size) {
            popupCells += RectF(left, top, left + cellWidth, top + keyHeight)
            left += cellWidth
        }
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        invalidate()
    }

    /** Follows a finger that slides to another option; a finger that only trembles keeps the preselected one. */
    private fun selectPopupCell(x: Float) {
        if (!isPopupSliding && abs(x - popupTouchX) < touchSlop) return
        isPopupSliding = true
        val index = popupCells.indexOfFirst { x < it.right }.let { if (it < 0) popupCells.lastIndex else it }
        if (index != popupSelected) {
            popupSelected = index
            invalidate()
        }
    }

    private fun hidePopup() {
        popupOptions = emptyList()
        popupCells.clear()
    }

    /** A combining mark is drawn on a dotted circle, so that it can be seen on its own. */
    private fun visible(text: String): String =
        if (Character.getType(text.codePointAt(0)) == Character.NON_SPACING_MARK.toInt()) "\u25CC$text" else text

    private fun labelFor(key: SoftKey): String = when (key.type) {
        KeyType.CHAR -> primaryText(key)
        KeyType.SHIFT -> if (shiftState == ShiftState.LOCKED) "\u21EA" else "\u21E7"
        KeyType.BACKSPACE -> "\u232B"
        KeyType.SYMBOLS -> if (mode == Mode.SYMBOLS) res.getString(R.string.kb_letters) else "?123"
        KeyType.SWITCH_IME -> ""
        KeyType.SPACE -> res.getString(R.string.kb_space_tamil)
        KeyType.ENTER -> enterLabel
        KeyType.SPACER -> ""
        KeyType.SUGGESTION -> suggestions.getOrNull(suggestionKeys.indexOf(key)).orEmpty()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = stripHeight + rows.size * keyHeight + 2 * keyboardPadding + paddingBottom
        setMeasuredDimension(width, height.toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        layoutKeys()
    }

    private fun layoutKeys() {
        val usableWidth = width - 2 * keyboardPadding
        if (usableWidth <= 0) return
        layoutSuggestions()
        rows.forEachIndexed { rowIndex, row ->
            val unit = usableWidth / row.sumOf { weightOf(it).toDouble() }.toFloat()
            val top = keyboardPadding + stripHeight + rowIndex * keyHeight
            var x = keyboardPadding
            for (key in row) {
                val w = weightOf(key) * unit
                key.bounds.set(x, top, x + w, top + keyHeight)
                x += w
            }
        }
    }

    /** Places the suggestions side by side: about a third of the bar each, or more for a long word. */
    private fun layoutSuggestions() {
        val usableWidth = width - 2 * keyboardPadding
        if (usableWidth <= 0) return
        val widths = suggestions.map {
            (suggestionPaint.measureText(it) + 6 * keyGap).coerceIn(usableWidth / VISIBLE_SUGGESTIONS, usableWidth)
        }
        stripScroll = stripScroll.coerceIn(0f, (widths.sum() - usableWidth).coerceAtLeast(0f))
        var left = keyboardPadding - stripScroll
        suggestionKeys.forEachIndexed { i, key ->
            key.bounds.set(left, keyboardPadding, left + widths[i], keyboardPadding + stripHeight)
            left += widths[i]
        }
    }

    private fun weightOf(key: SoftKey): Float = if (isHidden(key)) 0f else key.weight

    private fun isHidden(key: SoftKey): Boolean = key.type == KeyType.SWITCH_IME && !showSwitchKey

    private fun isInteractive(key: SoftKey): Boolean = when (key.type) {
        KeyType.SPACER -> false
        KeyType.SUGGESTION -> showSuggestionStrip
        else -> !isHidden(key)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(backgroundColor)
        drawSuggestions(canvas)
        val half = keyGap / 2
        for (row in rows) for (key in row) {
            if (!isInteractive(key)) continue
            val r = drawRect.apply { set(key.bounds); inset(half, half) }
            keyPaint.color = when {
                key === pressedKey -> keyPressedColor
                key.type == KeyType.SHIFT && isShifted -> accentColor
                key.type == KeyType.ENTER -> accentColor
                key.type == KeyType.CHAR || key.type == KeyType.SPACE -> keyColor
                else -> modifierColor
            }
            canvas.drawRoundRect(r, keyRadius, keyRadius, keyPaint)

            if (key.type == KeyType.SWITCH_IME) {
                val halfIcon = iconSize / 2
                globeIcon.setBounds(
                    (r.centerX() - halfIcon).toInt(), (r.centerY() - halfIcon).toInt(),
                    (r.centerX() + halfIcon).toInt(), (r.centerY() + halfIcon).toInt(),
                )
                globeIcon.draw(canvas)
                continue
            }

            val paint = if (key.type == KeyType.CHAR) labelPaint else modifierLabelPaint
            val baseline = r.centerY() - (paint.descent() + paint.ascent()) / 2
            canvas.drawText(labelFor(key), r.centerX(), baseline, paint)

            alternateText(key)?.let { hint ->
                canvas.drawText(visible(hint), r.right - half * 2, r.top - hintPaint.ascent() + half, hintPaint)
            }
        }
        drawPopup(canvas)
    }

    private fun drawSuggestions(canvas: Canvas) {
        if (!showSuggestionStrip) return
        val half = keyGap / 2
        suggestionKeys.forEachIndexed { i, key ->
            val text = suggestions.getOrNull(i) ?: return@forEachIndexed
            val r = drawRect.apply { set(key.bounds); inset(half, half) }
            if (key === pressedKey) {
                keyPaint.color = keyPressedColor
                canvas.drawRoundRect(r, keyRadius, keyRadius, keyPaint)
            }
            val label = TextUtils.ellipsize(text, suggestionPaint, r.width() - keyGap * 2, TextUtils.TruncateAt.END)
            val baseline = r.centerY() - (suggestionPaint.descent() + suggestionPaint.ascent()) / 2
            canvas.drawText(label, 0, label.length, r.centerX(), baseline, suggestionPaint)
        }
        keyPaint.color = dividerColor
        for (i in 1 until suggestionKeys.size) {
            val x = suggestionKeys[i].bounds.left
            val inset = stripHeight / 4
            canvas.drawRect(x - dividerWidth / 2, keyboardPadding + inset, x + dividerWidth / 2, keyboardPadding + stripHeight - inset, keyPaint)
        }
    }

    private fun drawPopup(canvas: Canvas) {
        if (!isPopupShown) return
        keyPaint.color = popupColor
        canvas.drawRoundRect(popupFrame, keyRadius, keyRadius, keyPaint)
        val half = keyGap / 2
        popupOptions.forEachIndexed { i, text ->
            val cell = drawRect.apply { set(popupCells[i]); inset(half, half) }
            if (i == popupSelected) {
                keyPaint.color = accentColor
                canvas.drawRoundRect(cell, keyRadius, keyRadius, keyPaint)
            }
            val baseline = cell.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2
            canvas.drawText(visible(text), cell.centerX(), baseline, labelPaint)
        }
    }

    private fun keyAt(x: Float, y: Float): SoftKey? =
        (suggestionKeys.asSequence() + rows.asSequence().flatten())
            .firstOrNull { isInteractive(it) && it.bounds.contains(x, y) }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (activePointerId != MotionEvent.INVALID_POINTER_ID) release()
                val index = event.actionIndex
                activePointerId = event.getPointerId(index)
                isStripTouched = showSuggestionStrip && event.getY(index) < keyboardPadding + stripHeight
                stripTouchX = event.getX(index)
                touchX = event.getX(index)
                press(keyAt(event.getX(index), event.getY(index)))
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index >= 0 && isStripTouched) {
                    scrollStrip(event.getX(index))
                } else if (index >= 0 && isPopupShown) {
                    selectPopupCell(event.getX(index))
                } else if (index >= 0) {
                    touchX = event.getX(index)
                    val key = keyAt(event.getX(index), event.getY(index))
                    val sliding = key !== pressedKey && pressedKey?.type != KeyType.BACKSPACE &&
                        key?.type != KeyType.SUGGESTION
                    if (sliding && key?.type != KeyType.BACKSPACE) press(key)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) release()
            }
            MotionEvent.ACTION_CANCEL -> cancelPress()
        }
        return true
    }

    /** Follows a finger that went down on the suggestion bar; a small movement is still a tap. */
    private fun scrollStrip(x: Float) {
        if (!isStripScrolling) {
            if (abs(x - stripTouchX) < touchSlop) return
            isStripScrolling = true
            pressedKey = null
        }
        stripScroll += stripTouchX - x
        stripTouchX = x
        layoutSuggestions()
        invalidate()
    }

    private fun press(key: SoftKey?) {
        removeCallbacks(longPressRunnable)
        removeCallbacks(repeatRunnable)
        hidePopup()
        pressedKey = key
        when (key?.type) {
            null -> Unit
            KeyType.CHAR -> if (longPressOptions(key).isNotEmpty()) postDelayed(longPressRunnable, longPressTimeout)
            KeyType.SWITCH_IME -> postDelayed(longPressRunnable, longPressTimeout)
            KeyType.BACKSPACE -> {
                listener.onBackspace()
                postDelayed(repeatRunnable, repeatStartDelay)
            }
            else -> Unit
        }
        if (key != null) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        invalidate()
    }

    private fun release() {
        val key = pressedKey
        val popup = popupOptions.getOrNull(popupSelected)
        cancelPress()
        when (key?.type) {
            KeyType.CHAR -> commit(popup ?: primaryText(key))
            KeyType.SPACE -> commit(" ")
            KeyType.ENTER -> listener.onEnter()
            KeyType.SHIFT -> onShiftTap()
            KeyType.SYMBOLS -> setMode(if (mode == Mode.SYMBOLS) Mode.TAMIL else Mode.SYMBOLS)
            KeyType.SWITCH_IME -> listener.onSwitchKeyboard()
            KeyType.SUGGESTION -> suggestions.getOrNull(suggestionKeys.indexOf(key))?.let(listener::onSuggestionPicked)
            KeyType.BACKSPACE, KeyType.SPACER, null -> Unit
        }
    }

    private fun cancelPress() {
        removeCallbacks(longPressRunnable)
        removeCallbacks(repeatRunnable)
        activePointerId = MotionEvent.INVALID_POINTER_ID
        pressedKey = null
        isStripTouched = false
        isStripScrolling = false
        hidePopup()
        invalidate()
    }

    private fun commit(text: String) {
        listener.onText(text)
        if (shiftState == ShiftState.ONCE) {
            shiftState = ShiftState.OFF
            invalidate()
        }
    }

    private fun onShiftTap() {
        val now = SystemClock.uptimeMillis()
        shiftState = when (shiftState) {
            ShiftState.OFF -> ShiftState.ONCE
            ShiftState.ONCE -> if (now - lastShiftTap < 300) ShiftState.LOCKED else ShiftState.OFF
            ShiftState.LOCKED -> ShiftState.OFF
        }
        lastShiftTap = now
        invalidate()
    }

    companion object {
        /** How many suggestions fit in the bar; the cut-off fourth shows that it scrolls sideways. */
        const val VISIBLE_SUGGESTIONS = 3.3f
        const val MAX_SUGGESTIONS = 15
    }
}
