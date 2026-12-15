package quantityChanger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QuantityChanger(
    modifier: Modifier = Modifier,
    currentQuantity: Int,
    quantityTransformer: (Int) -> String,
    onQuantityChange: (Int) -> Unit,
    quantityChangerConfig: QuantityChangerConfig,
    onMinimumReached: () -> Unit = {},
    onMaximumReached: () -> Unit = {},
    onInvalidMultiple: () -> Unit = {},
    focusRequester: FocusRequester? = null,
) {
    var previousQuantity by remember { mutableStateOf(currentQuantity) }
    var text by remember { mutableStateOf(currentQuantity.toString()) }
    val config by rememberUpdatedState(quantityChangerConfig)
    val latestOnQuantityChange by rememberUpdatedState(onQuantityChange)
    val latestOnMinimumReached by rememberUpdatedState(onMinimumReached)
    val latestOnMaximumReached by rememberUpdatedState(onMaximumReached)
    val latestOnInvalidMultiple by rememberUpdatedState(onInvalidMultiple)
    val transitionSpecPair = remember {
        val animationDuration = 250
        val tweenSpecInt = tween<IntOffset>(durationMillis = animationDuration)
        val tweenSpecFloat = tween<Float>(durationMillis = animationDuration)

        val first = (slideInHorizontally(tweenSpecInt) { width -> width } + fadeIn(animationSpec = tweenSpecFloat))
            .togetherWith(slideOutHorizontally(tweenSpecInt) { width -> -width } + fadeOut(tweenSpecFloat))

        val second = (slideInHorizontally(tweenSpecInt) { width -> -width } + fadeIn(tweenSpecFloat))
            .togetherWith(slideOutHorizontally(tweenSpecInt) { width -> width } + fadeOut(tweenSpecFloat))

        first to second
    }
    val transitionSpec = remember(currentQuantity) {
        if (currentQuantity >= previousQuantity) {
            transitionSpecPair.first
        } else {
            transitionSpecPair.second
        }
    }

    fun validate(typed: Int): Int = when {
        typed > config.maximum -> {
            latestOnMaximumReached()
            config.maximum
        }

        typed < config.minimum -> {
            latestOnMinimumReached()
            config.minimum
        }

        typed % config.incrementer != 0 -> {
            latestOnInvalidMultiple()
            (typed / config.incrementer) * config.incrementer
        }

        else -> typed
    }

    fun pendingQuantity(): Int {
        if (!config.editable || text == previousQuantity.toString()) return previousQuantity
        val value = validate(text.toIntOrNull() ?: 0)
        text = value.toString()
        return value
    }

    fun commitText() {
        val value = pendingQuantity()
        if (value != previousQuantity) latestOnQuantityChange(value)
    }

    val scope = rememberCoroutineScope()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(quantityChangerConfig.gap),
    ) {
        val previousIconShape = quantityChangerConfig.actionShape
        Icon(
            modifier = Modifier
                .alpha(if (currentQuantity <= quantityChangerConfig.minimum) quantityChangerConfig.disabledAlpha else 1f)
                .background(
                    color = quantityChangerConfig.prevActionBackgroundColor ?: quantityChangerConfig.actionBackgroundColor,
                    shape = previousIconShape,
                )
                .border(
                    width = quantityChangerConfig.actionBorderWidth,
                    color = quantityChangerConfig.actionBorderColor,
                    shape = previousIconShape,
                ).clip(previousIconShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            var base = pendingQuantity()
                            val job = scope.launch {
                                while (true) {
                                    val newQuantity = base - config.incrementer
                                    if (newQuantity < config.minimum) {
                                        if (base <= config.minimum) {
                                            if (base != previousQuantity) latestOnQuantityChange(base)
                                            latestOnMinimumReached()
                                        } else {
                                            latestOnQuantityChange(config.minimum)
                                        }
                                        break
                                    }
                                    latestOnQuantityChange(newQuantity)
                                    base = newQuantity
                                    delay(250)
                                }
                            }
                            tryAwaitRelease()
                            job.cancel()
                        }
                    )
                }
                .padding(
                    quantityChangerConfig.actionPaddingValues
                ),
            imageVector = quantityChangerConfig.prevIcon,
            contentDescription = null,
            tint = quantityChangerConfig.prevActionIconTint ?: quantityChangerConfig.actionIconTint,
        )
        val centerModifier = Modifier.background(
            color = quantityChangerConfig.centerBackgroundColor,
            shape = quantityChangerConfig.centerShape
        ).border(
            width = quantityChangerConfig.centerBorderWidth,
            color = quantityChangerConfig.centerBorderColor,
            shape = quantityChangerConfig.centerShape,
        )
        if (quantityChangerConfig.editable) {
            val showAnimatedText = text == previousQuantity.toString() || text == currentQuantity.toString()
            Box(
                modifier = centerModifier,
                contentAlignment = Alignment.Center,
            ) {
                EditableQuantity(
                    modifier = Modifier,
                    text = text,
                    hideText = showAnimatedText,
                    onTextChange = { text = it },
                    onCommit = { commitText() },
                    focusRequester = focusRequester,
                    quantityChangerConfig = quantityChangerConfig,
                    onMaximumReached = onMaximumReached,
                )
                if (showAnimatedText) {
                    AnimatedContent(
                        targetState = currentQuantity,
                        transitionSpec = { transitionSpec },
                    ) { value ->
                        Text(
                            modifier = Modifier.padding(quantityChangerConfig.centerPaddingValues),
                            text = value.toString(),
                            style = quantityChangerConfig.textStyle,
                        )
                    }
                }
            }
        } else {
            AnimatedContent(
                modifier = centerModifier,
                targetState = currentQuantity,
                transitionSpec = { transitionSpec },
            ) { value ->
                Text(
                    modifier = Modifier.padding(quantityChangerConfig.centerPaddingValues),
                    text = quantityTransformer(value),
                    style = quantityChangerConfig.textStyle,
                )
            }
        }
        val nextIconShape = if (quantityChangerConfig.flipShape) quantityChangerConfig.actionShape
        else quantityChangerConfig.actionShape.flip()
        Icon(
            modifier = Modifier
                .alpha(if (currentQuantity >= quantityChangerConfig.maximum) quantityChangerConfig.disabledAlpha else 1f)
                .background(
                    color = quantityChangerConfig.actionBackgroundColor,
                    shape = nextIconShape
                )
                .border(
                    width = quantityChangerConfig.actionBorderWidth,
                    color = quantityChangerConfig.actionBorderColor,
                    shape = nextIconShape,
                ).clip(nextIconShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            var base = pendingQuantity()
                            val job = scope.launch {
                                while (true) {
                                    val newQuantity = base + config.incrementer
                                    if (newQuantity > config.maximum) {
                                        if (base >= config.maximum) {
                                            if (base != previousQuantity) latestOnQuantityChange(base)
                                            latestOnMaximumReached()
                                        } else {
                                            latestOnQuantityChange(config.maximum)
                                        }
                                        break
                                    }
                                    latestOnQuantityChange(newQuantity)
                                    base = newQuantity
                                    delay(250)
                                }
                            }
                            tryAwaitRelease()
                            job.cancel()
                        }
                    )
                }
                .padding(
                    quantityChangerConfig.actionPaddingValues
                ),
            imageVector = quantityChangerConfig.nextIcon,
            contentDescription = null,
            tint = quantityChangerConfig.actionIconTint,
        )
    }
    LaunchedEffect(currentQuantity) {
        previousQuantity = currentQuantity
        text = currentQuantity.toString()
    }
}

@Composable
private fun EditableQuantity(
    modifier: Modifier,
    text: String,
    hideText: Boolean,
    onTextChange: (String) -> Unit,
    onCommit: () -> Unit,
    focusRequester: FocusRequester?,
    quantityChangerConfig: QuantityChangerConfig,
    onMaximumReached: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(text) {
        if (!focused || text.isEmpty()) return@LaunchedEffect
        delay(500)
        onCommit()
    }

    val textStyle = quantityChangerConfig.textStyle.copy(
        textAlign = TextAlign.Center,
        color = if (hideText) Color.Transparent else quantityChangerConfig.textStyle.color,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textWidth = with(density) {
        textMeasurer.measure(text.ifEmpty { "0" }, textStyle).size.width.toDp() + 2.dp
    }
    BasicTextField(
        modifier = modifier
            .padding(quantityChangerConfig.centerPaddingValues)
            .width(textWidth)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                if (focused && !it.isFocused) onCommit()
                focused = it.isFocused
            },
        value = TextFieldValue(text = text, selection = TextRange(text.length)),
        onValueChange = { value ->
            val digits = value.text.filter { it.isDigit() }
                .trimStart('0')
                .take(quantityChangerConfig.maximum.toString().length)
            val number = digits.toIntOrNull()
            onTextChange(
                if (number != null && number > quantityChangerConfig.maximum) {
                    onMaximumReached()
                    quantityChangerConfig.maximum.toString()
                } else {
                    digits
                }
            )
        },
        textStyle = textStyle,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
    )
}

private fun Shape.flip(): Shape {
    return object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density
        ): Outline {
            val layoutDirection = if (layoutDirection == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr
            return this@flip.createOutline(size, layoutDirection, density)
        }
    }
}