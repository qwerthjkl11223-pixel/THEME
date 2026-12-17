package com.theme.app

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val QUOTES = listOf(
    "Still here. Still figuring it out.",
    "And far from finished.",
    "Everything you can imagine is real.",
    "Keep going, quietly.",
    "A journey, not a destination.",
    "No final version yet."
)

private val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val MONTH_YEAR: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val MONTH_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

private fun dailyQuote(now: LocalDateTime): String = QUOTES[now.dayOfYear % QUOTES.size]

@Composable
fun WidgetContent(item: Item, now: LocalDateTime, music: MusicInfo?, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        when (item.kind) {
            Kind.ANALOG_DIGITAL_WIDE -> ClockWide(now, dark = false)
            Kind.ANALOG_DIGITAL_DARK -> ClockWide(now, dark = true)
            Kind.CLOCK_GRAY -> ClockGray(now)
            Kind.DIGITAL_DATE -> DigitalDate(now)
            Kind.QUOTE_DAILY -> QuoteCard(dailyQuote(now), "")
            Kind.QUOTE_STILL_BECOMING -> QuoteCard("Still becoming.", "THE UNFINISHED")
            Kind.QUOTE_CUSTOM -> QuoteCard(item.text.ifBlank { "Your quote here" }, "")
            Kind.MUSIC_LARGE -> MusicCard(item, music, MusicStyle.LARGE)
            Kind.MUSIC_DESIGN -> DesignMusicCard(item, music)
            Kind.MUSIC_MEDIUM -> MusicCard(item, music, MusicStyle.MEDIUM)
            Kind.MUSIC_ICON -> MusicCard(item, music, MusicStyle.ICON)
            Kind.MUSIC_CARD -> MusicCard(item, music, MusicStyle.CARD)
            Kind.MUSIC_SQUARE -> MusicCard(item, music, MusicStyle.SQUARE)
            Kind.CALENDAR_MONTH -> CalendarCard(now, large = false)
            Kind.CALENDAR_LARGE_MONTH -> CalendarCard(now, large = true)
            Kind.CALENDAR_WEEK -> CalendarWeekCard(now)
            Kind.TASKS -> TasksCard(item.text)
        }
    }
}

@Composable
private fun CardFrame(
    modifier: Modifier = Modifier,
    background: Color = Surf,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(0.5.dp, Edge, RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        content()
    }
}

@Composable
private fun ClockWide(now: LocalDateTime, dark: Boolean) {
    val bg = if (dark) Color(0xFF15171C) else Surf
    CardFrame(background = bg) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            AnalogFace(now, face = Stone, hand = Ivory, modifier = Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.padding(horizontal = 8.dp).width(1.dp).fillMaxHeight().background(Edge))
            Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(now.format(HHMM), color = Ivory, fontFamily = FontFamily.Serif, fontSize = 40.sp)
                Text(
                    now.format(SHORT_DATE).uppercase(),
                    color = Stone,
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ClockGray(now: LocalDateTime) {
    CardFrame(background = Color(0xFF3A3D44)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AnalogFace(now, face = Color.White, hand = Color.White, modifier = Modifier.weight(1f).fillMaxHeight())
                Text(
                    now.format(HHMM),
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontSize = 34.sp,
                    modifier = Modifier.weight(1.2f)
                )
            }
            Text(now.format(SHORT_DATE), color = Color.White, fontFamily = FontFamily.Serif, fontSize = 12.sp)
        }
    }
}

@Composable
private fun DigitalDate(now: LocalDateTime) {
    CardFrame {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(now.format(HHMM), color = Ivory, fontFamily = FontFamily.Serif, fontSize = 36.sp)
            Text(now.format(SHORT_DATE), color = Stone, fontFamily = FontFamily.Serif, fontSize = 13.sp)
        }
    }
}

@Composable
private fun QuoteCard(text: String, footer: String) {
    CardFrame {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text,
                color = Ivory,
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
            if (footer.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(footer, color = Stone, fontFamily = FontFamily.Serif, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AnalogFace(now: LocalDateTime, face: Color, hand: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = minOf(size.width, size.height) / 2f
        for (i in 0 until 60) {
            val a = i * PI / 30.0
            val inner = if (i % 5 == 0) r * 0.80f else r * 0.90f
            val outer = r * 0.96f
            drawLine(
                color = face,
                start = Offset(c.x + (inner * sin(a)).toFloat(), c.y - (inner * cos(a)).toFloat()),
                end = Offset(c.x + (outer * sin(a)).toFloat(), c.y - (outer * cos(a)).toFloat()),
                strokeWidth = if (i % 5 == 0) 3f else 1.2f
            )
        }
        val hourAngle = ((now.hour % 12) + now.minute / 60.0) / 12.0 * 2 * PI
        val minuteAngle = (now.minute + now.second / 60.0) / 60.0 * 2 * PI
        drawHand(c, r * 0.50f, hourAngle, hand, 6f)
        drawHand(c, r * 0.78f, minuteAngle, hand, 3.5f)
    }
}

private fun DrawScope.drawHand(center: Offset, length: Float, angle: Double, color: Color, width: Float) {
    drawLine(
        color = color,
        start = center,
        end = Offset(center.x + (length * sin(angle)).toFloat(), center.y - (length * cos(angle)).toFloat()),
        strokeWidth = width,
        cap = StrokeCap.Round
    )
}

@Composable
private fun CalendarCard(now: LocalDateTime, large: Boolean) {
    CardFrame {
        Column(Modifier.fillMaxSize()) {
            Text(
                now.format(MONTH_YEAR).uppercase(),
                color = Ivory,
                fontFamily = FontFamily.Serif,
                fontSize = if (large) 22.sp else 13.sp
            )
            Spacer(Modifier.height(6.dp))
            MonthGrid(now.toLocalDate(), Modifier.fillMaxSize().weight(1f))
        }
    }
}

@Composable
private fun CalendarWeekCard(now: LocalDateTime) {
    CardFrame {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(0.9f), verticalArrangement = Arrangement.Center) {
                Text(
                    now.format(MONTH_SHORT).uppercase(),
                    color = Stone,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp
                )
                Text(
                    now.dayOfMonth.toString(),
                    color = Ivory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 40.sp
                )
                Text(
                    now.dayOfWeek.name.take(3),
                    color = Stone,
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp
                )
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Edge))
            MonthGrid(now.toLocalDate(), Modifier.weight(1.6f).fillMaxHeight().padding(start = 6.dp))
        }
    }
}

@Composable
private fun MonthGrid(today: LocalDate, modifier: Modifier = Modifier) {
    val first = today.withDayOfMonth(1)
    val lead = first.dayOfWeek.value % 7
    val days = today.lengthOfMonth()
    val rows = (lead + days + 6) / 7
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    color = Ash,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                for (c in 0 until 7) {
                    val day = r * 7 + c - lead + 1
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (day in 1..days) {
                            val isToday = day == today.dayOfMonth
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) Ivory else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.toString(),
                                    color = if (isToday) Bg else Ivory,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksCard(text: String) {
    val lines = text.lines().filter { it.isNotBlank() }
    CardFrame {
        Column(Modifier.fillMaxSize()) {
            Text("TO DO", color = Stone, fontFamily = FontFamily.Serif, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            if (lines.isEmpty()) {
                Text("Long press, then Change content to add tasks.", color = Ash, fontSize = 11.sp)
            }
            lines.take(6).forEach { line ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Ivory))
                    Spacer(Modifier.width(8.dp))
                    Text(line, color = Ivory, fontFamily = FontFamily.Serif, fontSize = 13.sp)
                }
            }
        }
    }
}

enum class MusicStyle { LARGE, MEDIUM, ICON, CARD, SQUARE }

@Composable
private fun rememberCustomArt(uri: String): ImageBitmap? {
    val ctx = LocalContext.current
    val state by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = if (uri.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val source = ImageDecoder.createSource(ctx.contentResolver, Uri.parse(uri))
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
                    }.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return state
}

private fun Bitmap.software(): Bitmap =
    if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this

@Composable
private fun MusicCard(item: Item, music: MusicInfo?, style: MusicStyle) {
    val ctx = LocalContext.current
    val custom = rememberCustomArt(item.art)
    val systemArt: ImageBitmap? = music?.art?.software()?.asImageBitmap()
    val art: ImageBitmap? = custom ?: systemArt
    val title = music?.title ?: "Nothing playing"
    val artist = music?.artist ?: "Open a music app to start"
    val progress = if (music != null && music.duration > 0) {
        (music.position.toFloat() / music.duration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val playIcon = if (music?.playing == true) Icons.Filled.Pause else Icons.Filled.PlayArrow

    val artBox: @Composable (Modifier) -> Unit = { mod ->
        Box(
            mod.clip(RoundedCornerShape(14.dp)).background(Color(0xFF2E3138)),
            contentAlignment = Alignment.Center
        ) {
            if (art != null) {
                Image(bitmap = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Image(
                    painter = painterResource(iconResFor(ctx, "play_music").takeIf { it != 0 } ?: iconResFor(ctx, "music")),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }

    val controls: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { MusicState.previous() }) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Ivory)
            }
            IconButton(onClick = { MusicState.playPause() }) {
                Icon(playIcon, contentDescription = "Play or pause", tint = Ivory)
            }
            IconButton(onClick = { MusicState.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Ivory)
            }
        }
    }

    when (style) {
        MusicStyle.ICON -> CardFrame {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(iconResFor(ctx, "play_music").takeIf { it != 0 } ?: iconResFor(ctx, "music")),
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        MusicStyle.SQUARE -> Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2E3138)),
            contentAlignment = Alignment.Center
        ) {
            if (art != null) {
                Image(bitmap = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            IconButton(onClick = { MusicState.playPause() }, modifier = Modifier.align(Alignment.BottomEnd)) {
                Icon(playIcon, contentDescription = "Play or pause", tint = Ivory)
            }
        }
        MusicStyle.CARD -> CardFrame {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                artBox(Modifier.fillMaxWidth().weight(1f))
                Spacer(Modifier.height(6.dp))
                Text(title, color = Ivory, fontFamily = FontFamily.Serif, fontSize = 14.sp, maxLines = 1)
                Text(artist, color = Stone, fontSize = 11.sp, maxLines = 1)
                controls()
            }
        }
        MusicStyle.MEDIUM -> CardFrame {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                artBox(Modifier.weight(1f).fillMaxHeight())
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1.4f)) {
                    Text(title, color = Ivory, fontFamily = FontFamily.Serif, fontSize = 14.sp, maxLines = 2)
                    Text(artist, color = Stone, fontSize = 11.sp, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    controls()
                }
            }
        }
        MusicStyle.LARGE -> CardFrame {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                artBox(Modifier.weight(1f).fillMaxHeight())
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1.6f)) {
                    Text("NOW PLAYING", color = Stone, fontSize = 10.sp)
                    Text(title, color = Ivory, fontFamily = FontFamily.Serif, fontSize = 18.sp, maxLines = 2)
                    Text(artist, color = Stone, fontSize = 12.sp, maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(3.dp).background(Edge)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Ivory))
                    }
                    controls()
                }
            }
        }
    }
}

fun Modifier.noOp(): Modifier = this.clickable(enabled = false) {}

@Composable
private fun DesignMusicCard(item: Item, music: MusicInfo?) {
    val custom = rememberCustomArt(item.art)
    val live: ImageBitmap? = music?.art?.software()?.asImageBitmap()
    val lines = item.text.lines()
    val manualTitle = lines.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }
    val manualArtist = lines.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    val manual = manualTitle != null
    val title = manualTitle ?: music?.title ?: "Nothing playing"
    val artist = if (manual) manualArtist ?: "" else music?.artist ?: "Open a music app to start"
    val progress = if (!manual && music != null && music.duration > 0) {
        (music.position.toFloat() / music.duration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val playing = !manual && music?.playing == true
    val cover: ImageBitmap? = custom ?: live
    val shape = RoundedCornerShape(18.dp)

    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(Color(0xFF1B1C1F))
            .border(0.5.dp, Edge, shape)
            .padding(10.dp)
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(12.dp))) {
                if (cover != null) {
                    Image(bitmap = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Image(
                        painter = painterResource(R.drawable.default_cover),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text("NOW PLAYING", color = Stone, fontFamily = FontFamily.Serif, fontSize = 9.sp, maxLines = 1)
                Text(
                    title,
                    color = Ivory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(artist, color = Stone, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Ash)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Ivory))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { MusicState.previous() }) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Ivory)
                    }
                    IconButton(
                        onClick = { MusicState.playPause() },
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Ivory)
                    ) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Bg
                        )
                    }
                    IconButton(onClick = { MusicState.next() }) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Ivory)
                    }
                }
            }
        }
    }
}
