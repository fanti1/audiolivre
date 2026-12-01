package io.github.fanti1.audiolivre.ui

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.ui.theme.Amber
import io.github.fanti1.audiolivre.ui.theme.AmberContainer
import io.github.fanti1.audiolivre.ui.theme.Ink
import io.github.fanti1.audiolivre.ui.theme.InkMuted
import io.github.fanti1.audiolivre.ui.theme.InterFamily
import io.github.fanti1.audiolivre.ui.theme.LiterataFamily
import io.github.fanti1.audiolivre.ui.theme.NightBackground
import io.github.fanti1.audiolivre.ui.theme.NightSurface
import io.github.fanti1.audiolivre.ui.theme.NightSurfaceHigh
import io.github.fanti1.audiolivre.ui.theme.OnAmber
import io.github.fanti1.audiolivre.ui.theme.OnAmberContainer
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch
import kotlin.math.min

// The first-use tutorial: five steps, each with a picture of the app's own screen in which a finger shows the
// gesture. The pictures are drawn, not screenshots, so they follow the phone's language and stay sharp on any
// screen. Every gesture shown is one the app really has: change the steps when the screens change.

private class Step(val title: Int, val body: Int, val cycleMs: Int, val restMs: Int)

private val STEPS = listOf(
    Step(R.string.onboarding_add_title, R.string.onboarding_add_body, cycleMs = 5600, restMs = 2450),
    Step(R.string.onboarding_play_title, R.string.onboarding_play_body, cycleMs = 5200, restMs = 2600),
    Step(R.string.onboarding_hold_title, R.string.onboarding_hold_body, cycleMs = 5600, restMs = 2000),
    Step(R.string.onboarding_pages_title, R.string.onboarding_pages_body, cycleMs = 4800, restMs = 860),
    Step(R.string.onboarding_lock_title, R.string.onboarding_lock_body, cycleMs = 7000, restMs = 2000),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { STEPS.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == STEPS.lastIndex
    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.onboarding_step, pager.currentPage + 1, STEPS.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp).weight(1f),
                )
                if (!last) {
                    TextButton(onClick = onDone) { Text(stringResource(R.string.onboarding_skip)) }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                StepPage(page, active = pager.currentPage == page)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Dots(pager.currentPage, STEPS.size, Modifier.weight(1f))
                Button(
                    onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    modifier = Modifier.height(52.dp),
                ) {
                    Text(
                        stringResource(if (last) R.string.onboarding_start else R.string.onboarding_next),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPage(index: Int, active: Boolean) {
    val step = STEPS[index]
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val text = @Composable { modifier: Modifier ->
            Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(step.title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(step.body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (maxWidth > maxHeight) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                StepMock(index, active, Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp))
                text(Modifier.weight(1f).padding(start = 24.dp))
            }
        } else {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                StepMock(index, active, Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp, bottom = 20.dp))
                text(Modifier.padding(horizontal = 28.dp).padding(bottom = 8.dp))
            }
        }
    }
}

@Composable
private fun Dots(current: Int, count: Int, modifier: Modifier) {
    Row(modifier = modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 8.dp, label = "dot")
            Box(
                modifier = Modifier
                    .size(width, 8.dp)
                    .clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
            )
        }
    }
}

// --- the pictures -------------------------------------------------------------------------------------------

// Every picture is laid out on a phone screen of this size and scaled to the room it has.
private val SCREEN_W = 300.dp
private val SCREEN_H = 620.dp
private val BEZEL = 7.dp
private val HIGHLIGHT = Amber.copy(alpha = 0.28f)

@Composable
private fun StepMock(index: Int, active: Boolean, modifier: Modifier) {
    val step = STEPS[index]
    // With animations switched off in Android (a setting many people with motion sickness use), each picture
    // stands still on its most telling moment; off screen, it does not spend the battery.
    val context = LocalContext.current
    val still = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val t = if (active && !still) loopTime(step.cycleMs) else step.restMs.toFloat()
    PhoneFrame(modifier.clearAndSetSemantics {}) {
        when (index) {
            0 -> AddBookMock(t)
            1 -> PlayMock(t)
            2 -> HoldMock(t)
            3 -> PagesMock(t)
            else -> LockScreenMock(t)
        }
    }
}

@Composable
private fun loopTime(cycleMs: Int): Float {
    val transition = rememberInfiniteTransition(label = "tutorial")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = cycleMs.toFloat(),
        animationSpec = infiniteRepeatable(tween(cycleMs, easing = LinearEasing)),
        label = "time",
    )
    return t
}

// How far, from 0 to 1, the moment t is between start and end (milliseconds into the loop), eased.
private fun phase(t: Float, start: Int, end: Int): Float =
    FastOutSlowInEasing.transform(((t - start) / (end - start)).coerceIn(0f, 1f))

private fun mix(a: Float, b: Float, x: Float) = a + (b - a) * x

private fun mix(a: Dp, b: Dp, x: Float) = a + (b - a) * x

// Shown, from 0 to 1: fades in over fadeIn, out over the last 400 ms of the loop.
private fun fade(t: Float, inStart: Int, inEnd: Int, cycle: Int) = phase(t, inStart, inEnd) * (1f - phase(t, cycle - 400, cycle))

@Composable
private fun PhoneFrame(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val outerW = SCREEN_W + BEZEL * 2
        val outerH = SCREEN_H + BEZEL * 2
        val scale = min(maxWidth / outerW, maxHeight / outerH)
        Box(
            modifier = Modifier
                .requiredSize(outerW, outerH)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(24.dp, RoundedCornerShape(40.dp))
                .clip(RoundedCornerShape(40.dp))
                .background(Color(0xFF0A0A09))
                .border(1.5.dp, Color(0xFF3B362F), RoundedCornerShape(40.dp))
                .padding(BEZEL)
                .clip(RoundedCornerShape(33.dp))
                .background(NightBackground),
            content = content,
        )
    }
}

// Places a thing with its centre on (x, y) of the screen.
private fun Modifier.centerAt(x: Dp, y: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, placeable.height) {
        placeable.place(x.roundToPx() - placeable.width / 2, y.roundToPx() - placeable.height / 2)
    }
}

// The finger: a fingertip that presses (down), the ring a tap leaves (ripple), and the ring a long press fills (hold).
@Composable
private fun Finger(x: Dp, y: Dp, alpha: Float, down: Float = 0f, ripple: Float = 0f, hold: Float = 0f) {
    if (alpha <= 0f) return
    Canvas(modifier = Modifier.centerAt(x, y).size(44.dp).graphicsLayer { this.alpha = alpha }) {
        val c = Offset(size.width / 2, size.height / 2)
        if (ripple > 0f && ripple < 1f) {
            drawCircle(Color.White.copy(alpha = 0.45f * (1f - ripple)), radius = 18.dp.toPx() * (1f + ripple * 1.4f), center = c)
        }
        if (hold > 0f) {
            drawArc(
                color = Amber,
                startAngle = -90f,
                sweepAngle = 360f * hold,
                useCenter = false,
                topLeft = Offset(c.x - 24.dp.toPx(), c.y - 24.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(48.dp.toPx(), 48.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx()),
            )
        }
        val r = 17.dp.toPx() * (1f - 0.14f * down)
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = r + 2.dp.toPx(), center = c + Offset(0f, 2.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.92f), radius = r, center = c)
        drawCircle(Color(0xFFBDB6AA), radius = r, center = c, style = Stroke(width = 1.5.dp.toPx()))
    }
}

// --- step 1: adding a book ----------------------------------------------------------------------------------

@Composable
private fun BoxScope.AddBookMock(t: Float) {
    val cycle = STEPS[0].cycleMs
    val bookTitle = stringResource(R.string.onboarding_book_title)
    val files = listOf(
        "PDF" to "$bookTitle.pdf",
        "EPUB" to stringResource(R.string.onboarding_file_2),
        "DOCX" to stringResource(R.string.onboarding_file_3),
    )
    val sheet = phase(t, 1000, 1500) * (1f - phase(t, 2600, 3100))
    val added = phase(t, 3100, 3600) * (1f - phase(t, cycle - 400, cycle))

    Text(
        stringResource(R.string.library_title),
        fontFamily = InterFamily,
        fontSize = 30.sp,
        color = Ink,
        modifier = Modifier.offset(22.dp, 70.dp),
    )
    Text(
        stringResource(R.string.all_books),
        fontFamily = InterFamily,
        fontSize = 13.sp,
        color = InkMuted,
        modifier = Modifier.offset(22.dp, 128.dp),
    )
    // The book, on the shelf once picked.
    if (added > 0f) {
        Column(
            modifier = Modifier
                .offset(22.dp, 156.dp)
                .graphicsLayer {
                    alpha = added
                    scaleX = mix(0.85f, 1f, added)
                    scaleY = mix(0.85f, 1f, added)
                },
        ) {
            Box(
                modifier = Modifier
                    .size(118.dp, 168.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF7B3128), Color(0xFF4E1D18)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    bookTitle,
                    fontFamily = LiterataFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    color = Color(0xFFF6E7C9),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Text(bookTitle, fontFamily = InterFamily, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(R.string.not_started), fontFamily = InterFamily, fontSize = 11.sp, color = InkMuted)
        }
    }
    // "Adicionar livro"
    Row(
        modifier = Modifier
            .centerAt(196.dp, 566.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(AmberContainer)
            .graphicsLayer {
                val press = phase(t, 700, 850) * (1f - phase(t, 850, 1000))
                scaleX = 1f - 0.05f * press
                scaleY = 1f - 0.05f * press
            }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("+", color = Amber, fontSize = 20.sp, fontFamily = InterFamily, modifier = Modifier.padding(end = 10.dp))
        Text(stringResource(R.string.add_book), color = Amber, fontSize = 14.sp, fontFamily = InterFamily, fontWeight = FontWeight.Medium)
    }
    // The phone's file picker.
    if (sheet > 0f) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f * sheet)))
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(250.dp)
                .graphicsLayer { translationY = (1f - sheet) * 250.dp.toPx() }
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(NightSurfaceHigh)
                .padding(top = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(36.dp, 4.dp)
                    .clip(CircleShape)
                    .background(InkMuted.copy(alpha = 0.5f)),
            )
            Spacer(Modifier.height(30.dp))
            files.forEachIndexed { i, (kind, name) ->
                val chosen = i == 0 && t in 2300f..2700f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(if (chosen) Amber.copy(alpha = 0.16f) else Color.Transparent)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val badge = when (kind) {
                        "PDF" -> Color(0xFFC2453B)
                        "EPUB" -> Color(0xFF4E8A4A)
                        else -> Color(0xFF3F6FB5)
                    }
                    Box(
                        modifier = Modifier.size(34.dp, 34.dp).clip(RoundedCornerShape(7.dp)).background(badge),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(kind, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily)
                    }
                    Text(name, color = Ink, fontSize = 14.sp, fontFamily = InterFamily, modifier = Modifier.padding(start = 14.dp))
                }
            }
        }
    }
    // Finger: to the button, a tap; to the first file, a tap.
    val toButton = phase(t, 0, 700)
    val toFile = phase(t, 1500, 2300)
    val x = mix(mix(250.dp, 196.dp, toButton), 236.dp, toFile)
    val y = mix(mix(660.dp, 566.dp, toButton), 444.dp, toFile)
    val tapOne = phase(t, 700, 1000)
    val tapTwo = phase(t, 2300, 2600)
    Finger(
        x, y,
        alpha = fade(t, 0, 300, cycle) * (1f - phase(t, 2700, 3000)),
        down = if (t < 1500) (if (tapOne in 0.01f..0.6f) 1f else 0f) else if (tapTwo in 0.01f..0.6f) 1f else 0f,
        ripple = if (t < 1500) tapOne else tapTwo,
    )
}

// --- the reading page, shared by steps 2 to 4 ---------------------------------------------------------------

private val PAGE_MARGIN = 22.dp
private val TEXT_TOP = 124.dp

@Composable
private fun sampleSentences() = listOf(
    stringResource(R.string.onboarding_sample_1),
    stringResource(R.string.onboarding_sample_2),
    stringResource(R.string.onboarding_sample_3),
    stringResource(R.string.onboarding_sample_4),
    stringResource(R.string.onboarding_sample_5),
)

// A page of the reader: the chapter title on the first one, the text, and the sentence marked as the reader marks it.
@Composable
private fun ReaderPage(
    sentences: List<String>,
    highlight: Int?,
    chapter: String?,
    pageNumber: Int,
    onLayout: (TextLayoutResult, IntArray) -> Unit = { _, _ -> },
) {
    val starts = IntArray(sentences.size)
    val text = buildAnnotatedString {
        sentences.forEachIndexed { i, sentence ->
            if (i > 0) append(' ')
            starts[i] = length
            if (i == highlight) withStyle(SpanStyle(background = HIGHLIGHT)) { append(sentence) } else append(sentence)
        }
    }
    Box(modifier = Modifier.size(SCREEN_W, SCREEN_H).background(NightBackground)) {
        if (chapter != null) {
            Text(
                chapter,
                fontFamily = LiterataFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 72.dp),
            )
        }
        Text(
            text,
            fontFamily = LiterataFamily,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            color = Ink,
            textAlign = TextAlign.Justify,
            onTextLayout = { onLayout(it, starts) },
            modifier = Modifier
                .padding(start = PAGE_MARGIN, end = PAGE_MARGIN, top = if (chapter != null) TEXT_TOP else 44.dp)
                .height(SCREEN_H - TEXT_TOP - 40.dp),
        )
        Text(
            "$pageNumber",
            fontFamily = InterFamily,
            fontSize = 10.sp,
            color = Ink.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = PAGE_MARGIN, bottom = 14.dp),
        )
    }
}

@Composable
private fun BoxScope.ReaderControls(shown: Float, playing: Boolean, title: String, playPress: Float = 0f) {
    if (shown <= 0f) return
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                alpha = shown
                translationY = -(1f - shown) * 58.dp.toPx()
            }
            .background(NightSurface)
            .padding(top = 14.dp, start = 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        Text(
            title,
            fontFamily = InterFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Ink,
            maxLines = 1,
            modifier = Modifier.padding(start = 14.dp).weight(1f),
        )
        Icon(painterResource(R.drawable.ic_menu_book), contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Icon(painterResource(R.drawable.ic_text_fields), contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
    }
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(CONTROLS_H)
            .graphicsLayer {
                alpha = shown
                translationY = (1f - shown) * CONTROLS_H.toPx()
            }
            .background(NightSurface),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 22.dp, start = 18.dp, end = 18.dp)
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Ink.copy(alpha = 0.15f)),
        ) {
            Box(modifier = Modifier.fillMaxWidth(0.08f).fillMaxHeight().background(Amber))
        }
        Icon(
            painterResource(R.drawable.ic_skip_previous),
            contentDescription = null,
            tint = Ink,
            modifier = Modifier.centerAt(PLAY_X - 76.dp, PLAY_Y_IN_CONTROLS).size(22.dp),
        )
        Box(
            modifier = Modifier
                .centerAt(PLAY_X, PLAY_Y_IN_CONTROLS)
                .size(56.dp)
                .graphicsLayer {
                    scaleX = 1f - 0.08f * playPress
                    scaleY = 1f - 0.08f * playPress
                }
                .clip(CircleShape)
                .background(Amber),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = null,
                tint = OnAmber,
                modifier = Modifier.size(28.dp),
            )
        }
        Icon(
            painterResource(R.drawable.ic_skip_next),
            contentDescription = null,
            tint = Ink,
            modifier = Modifier.centerAt(PLAY_X + 76.dp, PLAY_Y_IN_CONTROLS).size(22.dp),
        )
    }
}

private val CONTROLS_H = 128.dp
private val PLAY_X = SCREEN_W / 2
private val PLAY_Y_IN_CONTROLS = 82.dp
private val PLAY_Y = SCREEN_H - CONTROLS_H + PLAY_Y_IN_CONTROLS

// --- step 2: a tap in the middle, then play -----------------------------------------------------------------

@Composable
private fun BoxScope.PlayMock(t: Float) {
    val cycle = STEPS[1].cycleMs
    val sentences = sampleSentences().take(4)
    val playing = t >= 2000f && t < cycle - 400
    val reading = when {
        !playing -> null
        t < 3500f -> 0
        else -> 1
    }
    ReaderPage(sentences, reading, stringResource(R.string.onboarding_chapter), pageNumber = 1)
    val controls = phase(t, 900, 1200) * (1f - phase(t, cycle - 400, cycle))
    ReaderControls(controls, playing, stringResource(R.string.onboarding_book_title), playPress = if (t in 1750f..1950f) 1f else 0f)

    val toCentre = phase(t, 0, 600)
    val toPlay = phase(t, 1200, 1700)
    val x = mix(mix(240.dp, PLAY_X, toCentre), PLAY_X, toPlay)
    val y = mix(mix(520.dp, 300.dp, toCentre), PLAY_Y, toPlay)
    val tapOne = phase(t, 600, 900)
    val tapTwo = phase(t, 1700, 2000)
    Finger(
        x, y,
        alpha = fade(t, 0, 250, cycle) * (1f - phase(t, 2100, 2400)),
        down = if ((t in 600f..800f) || (t in 1700f..1900f)) 1f else 0f,
        ripple = if (t < 1200) tapOne else tapTwo,
    )
}

// --- step 3: a long press on a sentence, then "Ler a partir daqui" ------------------------------------------

@Composable
private fun BoxScope.HoldMock(t: Float) {
    val cycle = STEPS[2].cycleMs
    val density = LocalDensity.current
    val sentences = sampleSentences().take(4)
    // Where, on the screen, the third sentence starts: the finger presses a word in it.
    var target by remember { mutableStateOf(Offset(150f, 330f)) }
    val marked = t >= 1500f && t < 2600f
    val reading = when {
        t < 2600f || t >= cycle - 400 -> null
        t < 4000f -> 2
        else -> 3
    }
    ReaderPage(
        sentences,
        highlight = if (marked) 2 else reading,
        chapter = stringResource(R.string.onboarding_chapter),
        pageNumber = 1,
        onLayout = { layout, starts ->
            val at = (starts[2] + 8).coerceAtMost(layout.layoutInput.text.length - 1)
            val box = layout.getBoundingBox(at)
            with(density) {
                target = Offset(
                    (PAGE_MARGIN + box.center.x.toDp()).value,
                    (TEXT_TOP + box.center.y.toDp()).value,
                )
            }
        },
    )
    val fx = target.x.dp
    val fy = target.y.dp
    val bubbleY = fy - 52.dp
    // The bubble, just above the finger, as in the reader.
    val bubble = phase(t, 1500, 1700) * (1f - phase(t, 2500, 2700))
    if (bubble > 0f) {
        Row(
            modifier = Modifier
                .centerAt(fx.coerceIn(90.dp, SCREEN_W - 90.dp), bubbleY)
                .graphicsLayer {
                    alpha = bubble
                    scaleX = mix(0.8f, 1f, bubble)
                    scaleY = mix(0.8f, 1f, bubble)
                }
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(if (t in 2300f..2600f) NightSurfaceHigh else NightSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = Amber, modifier = Modifier.size(16.dp))
            Text(
                stringResource(R.string.read_from_here),
                color = Amber,
                fontSize = 13.sp,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    val arrive = phase(t, 0, 600)
    val toBubble = phase(t, 1800, 2300)
    Finger(
        x = mix(mix(250.dp, fx, arrive), fx.coerceIn(90.dp, SCREEN_W - 90.dp), toBubble),
        y = mix(mix(560.dp, fy, arrive), bubbleY, toBubble),
        alpha = fade(t, 0, 250, cycle) * (1f - phase(t, 2700, 3000)),
        down = if (t in 700f..1700f || t in 2300f..2450f) 1f else 0f,
        hold = if (t < 1800f) phase(t, 700, 1500) else 0f,
        ripple = phase(t, 2300, 2600),
    )
}

// --- step 4: turning pages, and the place kept ---------------------------------------------------------------

@Composable
private fun BoxScope.PagesMock(t: Float) {
    val cycle = STEPS[3].cycleMs
    val sentences = sampleSentences()
    val swipe = phase(t, 600, 1300) * (1f - phase(t, cycle - 200, cycle))
    Box(modifier = Modifier.graphicsLayer { translationX = -swipe * SCREEN_W.toPx() }) {
        ReaderPage(sentences.take(3), highlight = 1, chapter = stringResource(R.string.onboarding_chapter), pageNumber = 1)
    }
    Box(modifier = Modifier.graphicsLayer { translationX = (1f - swipe) * SCREEN_W.toPx() }) {
        ReaderPage(sentences.drop(3), highlight = null, chapter = null, pageNumber = 2)
    }
    val saved = phase(t, 1700, 2000) * (1f - phase(t, cycle - 700, cycle - 400))
    if (saved > 0f) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp)
                .graphicsLayer {
                    alpha = saved
                    translationY = (1f - saved) * 12.dp.toPx()
                }
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(Amber)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_menu_book), contentDescription = null, tint = OnAmber, modifier = Modifier.size(16.dp))
            Text(
                stringResource(R.string.onboarding_saved),
                color = OnAmber,
                fontSize = 13.sp,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    val move = phase(t, 600, 1300)
    Finger(
        x = mix(250.dp, 50.dp, move),
        y = 360.dp,
        alpha = fade(t, 0, 300, cycle) * (1f - phase(t, 1300, 1600)),
        down = if (t in 450f..1300f) 1f else 0f,
    )
}

// --- step 5: the player on the lock screen ------------------------------------------------------------------

@Composable
private fun BoxScope.LockScreenMock(t: Float) {
    val cycle = STEPS[4].cycleMs
    val sentences = sampleSentences()
    val nextOne = t >= 1500f
    val nextTwo = t >= 3600f
    val back = t >= 5400f
    val index = (if (nextOne) 1 else 0) + (if (nextTwo) 1 else 0) - (if (back) 1 else 0)
    val date = remember { DateFormat.getDateInstance(DateFormat.FULL).format(Date()).substringBefore(',', "").ifEmpty { "" } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF26221C), Color(0xFF0B0A09)))),
    )
    Column(modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("09:30", fontFamily = InterFamily, fontWeight = FontWeight.Light, fontSize = 64.sp, color = Ink)
        if (date.isNotEmpty()) Text(date, fontFamily = InterFamily, fontSize = 13.sp, color = InkMuted)
    }
    // The player Android shows for the app: the sentence being read, the book and chapter, and the buttons.
    Box(
        modifier = Modifier
            .offset(CARD_X, CARD_Y)
            .size(CARD_W, CARD_H)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF5A4216), Color(0xFF35270D)))),
    ) {
        Box(
            modifier = Modifier
                .padding(16.dp)
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF7B3128), Color(0xFF4E1D18)))),
        )
        Column(modifier = Modifier.padding(start = 16.dp, end = 84.dp, top = 62.dp)) {
            AnimatedContent(
                targetState = index,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
                label = "sentence",
            ) { i ->
                Text(
                    sentences[i],
                    fontFamily = InterFamily,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = OnAmberContainer,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "${stringResource(R.string.onboarding_book_title)} · ${stringResource(R.string.onboarding_chapter)}",
                fontFamily = InterFamily,
                fontSize = 11.sp,
                color = OnAmberContainer.copy(alpha = 0.7f),
                maxLines = 1,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 70.dp, end = 16.dp)
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(OnAmberContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_pause), contentDescription = null, tint = OnAmber, modifier = Modifier.size(26.dp))
        }
        Icon(
            painterResource(R.drawable.ic_skip_previous),
            contentDescription = null,
            tint = OnAmberContainer,
            modifier = Modifier.centerAt(SKIP_INSET, CARD_H - SKIP_INSET).size(24.dp),
        )
        Icon(
            painterResource(R.drawable.ic_skip_next),
            contentDescription = null,
            tint = OnAmberContainer,
            modifier = Modifier.centerAt(CARD_W - SKIP_INSET, CARD_H - SKIP_INSET).size(24.dp),
        )
    }
    // The finger presses "next" twice, then "previous".
    val nextX = CARD_X + CARD_W - SKIP_INSET
    val prevX = CARD_X + SKIP_INSET
    val skipY = CARD_Y + CARD_H - SKIP_INSET
    val arrive = phase(t, 500, 1200)
    val toPrev = phase(t, 4300, 5100)
    Finger(
        x = mix(mix(250.dp, nextX, arrive), prevX, toPrev),
        y = mix(mix(600.dp, skipY, arrive), skipY, toPrev),
        alpha = fade(t, 500, 800, cycle) * (1f - phase(t, 5900, 6300)),
        down = if (t in 1300f..1500f || t in 3400f..3600f || t in 5200f..5400f) 1f else 0f,
        ripple = when {
            t < 2500f -> phase(t, 1300, 1700)
            t < 4300f -> phase(t, 3400, 3800)
            else -> phase(t, 5200, 5600)
        },
    )
}

private val CARD_X = 14.dp
private val CARD_Y = 240.dp
private val CARD_W = SCREEN_W - 28.dp
private val CARD_H = 210.dp
private val SKIP_INSET = 30.dp
