package ru.santa

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Star
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ───────── Дизайн «Лера»: тёмно-коричневый + зелёный + красный + персиковые карточки ─────────
private val Dark = Color(0xFF2B2523)
private val Cream = Color(0xFFFFDCBF)
private val Green = Color(0xFF1F7A45)
private val DeepGreen = Color(0xFF0E4A2A)
private val Red = Color(0xFFC8321F)
private val DarkRed = Color(0xFF7A1B14)
private val Ink = Color(0xFF3A2A22)

@OptIn(ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

private val Nunito = FontFamily(nunito(400), nunito(600), nunito(700), nunito(800))

@Composable
fun FlavorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Dark, onPrimary = Cream, surface = Cream, onSurface = Ink,
            background = Dark, onBackground = Color.White,
            outline = Color(0x55000000), onSurfaceVariant = Color(0xFF7A6558),
        ),
        typography = MaterialTheme.typography.withFamily(Nunito),
        content = content,
    )
}

@Composable
fun FlavorScreens(vm: SantaViewModel, actions: Actions) {
    AnimatedContent(targetState = vm.screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { s ->
        when (s) {
            Screen.WELCOME -> Welcome(vm)
            Screen.LIST -> ListScreen(vm, actions)
            Screen.CONFIRM -> Confirm(vm, actions)
            Screen.RESULT -> Result(vm)
        }
    }
}

// ───────── Компоненты ─────────

@Composable
private fun SwipeButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    track: Color = Color(0x33FFFFFF),
    star: Boolean = false,
    onDone: () -> Unit,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    BoxWithConstraints(
        modifier.fillMaxWidth().height(68.dp).alpha(if (enabled) 1f else 0.45f).clip(RoundedCornerShape(34.dp)).background(track),
    ) {
        val thumb = 60.dp
        val maxPx = with(density) { (maxWidth - thumb - 8.dp).toPx() }
        Text(
            label, Modifier.align(Alignment.Center).padding(start = 56.dp).alpha(1f - (offset.value / maxPx).coerceIn(0f, 1f)),
            color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
        )
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .padding(4.dp)
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White)
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    state = rememberDraggableState { d -> scope.launch { offset.snapTo((offset.value + d).coerceIn(0f, maxPx)) } },
                    onDragStopped = {
                        scope.launch {
                            val done = offset.value >= maxPx * 0.85f
                            offset.animateTo(0f)
                            if (done) onDone()
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (star) Icon(Icons.Filled.Star, null, tint = Color(0xFFE59A3C), modifier = Modifier.size(34.dp))
            else Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Dark)
        }
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, container: Color, content: Color, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier.alpha(if (enabled) 1f else 0.45f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(container)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = content, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1) }
}

/** Мерцающие четырёхконечные звёздочки на фоне. */
@Composable
private fun Sparkles(modifier: Modifier = Modifier, count: Int = 20) {
    val t by rememberInfiniteTransition(label = "sparkles").animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "t")
    val stars = remember {
        val r = kotlin.random.Random(7)
        List(count) { Triple(Offset(r.nextFloat(), r.nextFloat()), 0.008f + r.nextFloat() * 0.018f, r.nextFloat()) }
    }
    Canvas(modifier) {
        stars.forEach { (pos, rel, phase) ->
            val a = (0.2f + 0.8f * abs(sin((t + phase) * 2f * PI.toFloat()))).coerceIn(0f, 1f)
            drawPath(starPath(pos.x * size.width, pos.y * size.height, rel * size.width * 1.8f, 4, 0.3f), Color(0xFFFFE9B8).copy(alpha = a))
        }
    }
}

@Composable
private fun BackCircle(onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
    }
}

// ───────── Экраны ─────────

@Composable
private fun Welcome(vm: SantaViewModel) {
    val fx = rememberInfiniteTransition(label = "welcome")
    val bagY by fx.animateFloat(-9f, 9f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bagY")
    val glow by fx.animateFloat(0.3f, 0.75f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Dark, Dark, DarkRed, Red)))) {
        Sparkles(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Text("Время для\nТайного Санты!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Text("Стань тайным дарителем и подари кому-то праздничный сюрприз.", color = Color(0xCCFFFFFF), fontSize = 14.sp, textAlign = TextAlign.Center)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth(0.95f).aspectRatio(1f).background(Brush.radialGradient(listOf(Color(0xFFFFA24D).copy(alpha = glow), Color.Transparent))))
                Image(painterResource(R.drawable.art_bag), null, Modifier.fillMaxSize().padding(8.dp).offset(y = bagY.dp), contentScale = ContentScale.Fit)
            }
            SwipeButton("Свайп, чтобы начать", track = Color(0x33000000), star = true) { vm.next() }
        }
    }
}

@Composable
private fun ListScreen(vm: SantaViewModel, actions: Actions) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Green, DeepGreen)))) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackCircle { vm.back() }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0x33FFFFFF)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                    Text("Участников: ${vm.participants.size}", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Кто играет?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp)
            Text("Добавь друзей вручную или из контактов.", color = Color(0xCCFFFFFF), fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Cream).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SantaTextField(name, { name = it; err = null }, "Имя", Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp))
                SantaTextField(phone, { phone = it; err = null }, "Телефон", Modifier.fillMaxWidth(), KeyboardType.Phone, RoundedCornerShape(18.dp))
                err?.let { Text(it, color = Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Добавить", {
                        err = vm.add(name, phone)
                        if (err == null) { name = ""; phone = "" }
                    }, Dark, Cream, Modifier.weight(1f))
                    PillButton("Контакты",{ actions.pickContacts() }, Color(0x22000000), Ink, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (vm.participants.isEmpty()) item {
                    Column(Modifier.fillParentMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(painterResource(R.drawable.art_house), null, Modifier.height(150.dp), contentScale = ContentScale.Fit)
                        Spacer(Modifier.height(8.dp))
                        Text("Пока никого. Добавь друзей!", color = Color(0xCCFFFFFF), fontWeight = FontWeight.SemiBold)
                    }
                }
                items(vm.participants.toList(), key = { it.phone }) { p ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x26FFFFFF)).padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(Cream), contentAlignment = Alignment.Center) {
                            Text(initial(p.name), color = Ink, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(p.phone, color = Color(0xB3FFFFFF), fontSize = 12.sp)
                        }
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { vm.remove(p) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, null, tint = Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!vm.canDraw) {
                Text("Нужно минимум ${Draw.MIN_PARTICIPANTS} участника", color = Cream, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(8.dp))
            }
            PillButton("Далее", { vm.next() }, Cream, Ink, Modifier.fillMaxWidth().height(60.dp), enabled = vm.canDraw)
        }
    }
}

@Composable
private fun Confirm(vm: SantaViewModel, actions: Actions) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Dark, Color(0xFF3A2D29))))) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row { BackCircle { vm.back() } }
            Spacer(Modifier.height(18.dp))
            Text("Всё готово?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 34.sp)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Cream).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Участников: ${vm.participants.size}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("Каждому придёт SMS с секретной ссылкой. Мы подарим вам счастье, радость и тёплое новогоднее настроение!", color = Ink, fontSize = 14.sp)
                Text("С наступающим Новым годом!", color = Red, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                SantaTextField(vm.pagesUrl, { vm.updateUrl(it) }, "Адрес страницы на GitHub Pages", Modifier.fillMaxWidth(), KeyboardType.Uri, RoundedCornerShape(18.dp))
            }
            Spacer(Modifier.weight(1f))
            PillButton("Разослать SMS", { actions.send() }, Red, Color.White, Modifier.fillMaxWidth().height(60.dp))
        }
    }
}

@Composable
private fun Result(vm: SantaViewModel) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Green, DeepGreen)))) {
        if (!vm.sending && vm.failed.isEmpty()) Sparkles(Modifier.fillMaxSize(), 26)
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (vm.sending) {
                Text("Отправляем…", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp)
                Spacer(Modifier.height(16.dp))
                Text("${vm.progress} из ${vm.total}", color = Cream, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(progress = { if (vm.total == 0) 0f else vm.progress / vm.total.toFloat() }, color = Cream, trackColor = Color(0x33FFFFFF), modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape))
            } else if (vm.failed.isEmpty()) {
                Image(painterResource(R.drawable.art_hat), null, Modifier.height(170.dp), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(8.dp))
                Text("Готово!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 36.sp)
                Spacer(Modifier.height(12.dp))
                Text("С Новым годом! Пусть будет много счастья, радости и приятных сюрпризов.", color = Cream, fontSize = 16.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(28.dp))
                PillButton("Новая игра", { vm.newGame() }, Cream, Ink, Modifier.fillMaxWidth())
            } else {
                Text("Не всем дошло", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 30.sp)
                Spacer(Modifier.height(12.dp))
                Text("SMS не ушло: ${vm.failed.joinToString()}", color = Cream, fontSize = 16.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                PillButton("Повторить", { vm.retryFailed() }, Cream, Ink, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                PillButton("К списку", { vm.newGame() }, Color(0x33FFFFFF), Color.White, Modifier.fillMaxWidth())
            }
        }
    }
}
