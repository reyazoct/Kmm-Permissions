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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
) {
    var previousQuantity by remember { mutableStateOf(currentQuantity) }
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
                            val job = scope.launch {
                                while (true) {
                                    val newQuantity = previousQuantity - quantityChangerConfig.incrementer
                                    if (newQuantity < quantityChangerConfig.minimum) {
                                        if (previousQuantity <= quantityChangerConfig.minimum) onMinimumReached()
                                        else onQuantityChange(quantityChangerConfig.minimum)
                                        break
                                    }
                                    onQuantityChange(newQuantity)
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
            EditableQuantity(
                modifier = centerModifier,
                currentQuantity = currentQuantity,
                onQuantityChange = onQuantityChange,
                quantityChangerConfig = quantityChangerConfig,
                onMinimumReached = onMinimumReached,
                onMaximumReached = onMaximumReached,
                onInvalidMultiple = onInvalidMultiple,
            )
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
                            val job = scope.launch {
                                while (true) {
                                    val newQuantity = previousQuantity + quantityChangerConfig.incrementer
                                    if (newQuantity > quantityChangerConfig.maximum) {
                                        if (previousQuantity >= quantityChangerConfig.maximum) onMaximumReached()
                                        else onQuantityChange(quantityChangerConfig.maximum)
                                        break
                                    }
                                    onQuantityChange(previousQuantity + quantityChangerConfig.incrementer)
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
    }
}

@Composable
private fun EditableQuantity(
    modifier: Modifier,
    currentQuantity: Int,
    onQuantityChange: (Int) -> Unit,
    quantityChangerConfig: QuantityChangerConfig,
    onMinimumReached: () -> Unit,
    onMaximumReached: () -> Unit,
    onInvalidMultiple: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf(currentQuantity.toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(currentQuantity) {
        text = currentQuantity.toString()
    }

    fun commit() {
        val typed = text.toIntOrNull() ?: 0
        val value = when {
            typed > quantityChangerConfig.maximum -> {
                onMaximumReached()
                quantityChangerConfig.maximum
            }

            typed < quantityChangerConfig.minimum -> {
                onMinimumReached()
                quantityChangerConfig.minimum
            }

            typed % quantityChangerConfig.incrementer != 0 -> {
                onInvalidMultiple()
                (typed / quantityChangerConfig.incrementer) * quantityChangerConfig.incrementer
            }

            else -> typed
        }
        text = value.toString()
        if (value != currentQuantity) onQuantityChange(value)
    }

    val textStyle = quantityChangerConfig.textStyle.copy(textAlign = TextAlign.Center)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textWidth = with(density) {
        textMeasurer.measure(text.ifEmpty { "0" }, textStyle).size.width.toDp() + 2.dp
    }
    BasicTextField(
        modifier = modifier
            .padding(quantityChangerConfig.centerPaddingValues)
            .width(textWidth)
            .onFocusChanged {
                if (focused && !it.isFocused) commit()
                focused = it.isFocused
            },
        value = text,
        onValueChange = { value ->
            val digits = value.filter { it.isDigit() }
                .trimStart('0')
                .take(quantityChangerConfig.maximum.toString().length)
            val number = digits.toIntOrNull()
            text = if (number != null && number > quantityChangerConfig.maximum) {
                onMaximumReached()
                quantityChangerConfig.maximum.toString()
            } else {
                digits
            }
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