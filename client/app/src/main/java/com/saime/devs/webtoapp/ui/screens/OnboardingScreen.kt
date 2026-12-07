package com.saime.devs.webtoapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.ui.theme.Accent
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.InkFixed
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.W2A
import kotlinx.coroutines.launch

// Fixed illustration colours from the prototype (they stay the same in dark mode, like images).
private val ILine = Color(0xFFE4DEF7)
private val ISoft = Color(0xFFEFEBFF)
private val IText2 = Color(0xFF5D5578)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = listOf(
        Triple(0, R.string.onb_title_1, R.string.onb_body_1),
        Triple(1, R.string.onb_title_2, R.string.onb_body_2),
        Triple(2, R.string.onb_title_3, R.string.onb_body_3),
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.size - 1

    Column(Modifier.fillMaxSize().background(W2A.c.bg)) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
            val (art, title, body) = pages[i]
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Illustration panel: --accent-soft, bottom radius 32, padding 16.
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(AccentSoft)
                        .windowInsetsPadding(WindowInsets.statusBars).padding(16.dp),
                    Alignment.Center,
                ) {
                    when (art) {
                        0 -> PasteLinkArt()
                        1 -> MakeItYoursArt()
                        else -> GetYourAppArt()
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(title), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, color = W2A.c.ink, textAlign = TextAlign.Center)
                    Text(stringResource(body), fontSize = 16.sp, lineHeight = 24.sp, color = TextDim, textAlign = TextAlign.Center)
                }
            }
        }
        // Dots + Continue (height 40, margin 16/24).
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp).height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(pages.size) { i ->
                    val sel = i == pager.currentPage
                    val w by animateDpAsState(if (sel) 24.dp else 8.dp, label = "dot")
                    val c by animateColorAsState(if (sel) Accent else Off, label = "dotc")
                    Box(Modifier.height(8.dp).width(w).clip(RoundedCornerShape(4.dp)).background(c))
                }
            }
            Spacer(Modifier.weight(1f))
            if (!last) {
                Text(
                    stringResource(R.string.skip), Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onDone).padding(horizontal = 14.dp, vertical = 10.dp),
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDim,
                )
                Spacer(Modifier.width(4.dp))
            }
            PillButton(
                stringResource(if (last) R.string.get_started else R.string.continue_),
                onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            )
        }
    }
}

// ------------------------------------------------------------------ illustrations (prototype boards 10–12)

@Composable
private fun Blob(size: Dp, color: Color, shape: Shape, modifier: Modifier = Modifier) =
    Box(modifier.size(size).clip(shape).background(color))

@Composable
private fun BoxScope.FloatChip(modifier: Modifier, content: @Composable () -> Unit) = Box(modifier) { content() }

/** 1 · Paste your link: browser card with a shop page and a "Paste link" chip. */
@Composable
private fun PasteLinkArt() {
    Box(Modifier.size(288.dp, 272.dp)) {
        Column(
            Modifier.offset(y = 16.dp).width(272.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.dp, ILine, RoundedCornerShape(20.dp)),
        ) {
            Row(Modifier.fillMaxWidth().height(40.dp).background(ISoft).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Blob(8.dp, Color(0xFFFF6B6B), CircleShape); Blob(8.dp, Color(0xFFFFC24B), CircleShape); Blob(8.dp, Color(0xFF3DD68C), CircleShape)
                Row(
                    Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.Public, null, Modifier.size(12.dp), tint = Accent)
                    Text("myshop.com", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkFixed, maxLines = 1)
                    Box(Modifier.size(1.5.dp, 12.dp).background(Accent))
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFFA98BFF)))),
                ) {
                    Box(Modifier.align(Alignment.BottomEnd).offset(12.dp, 16.dp).size(80.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Summer Sale", fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Up to 50% off", fontSize = 10.sp, lineHeight = 12.sp, color = Color.White.copy(alpha = 0.85f))
                        Box(Modifier.height(20.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).padding(horizontal = 8.dp), Alignment.Center) {
                            Text("Shop now", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Accent)
                        }
                    }
                    Blob(40.dp, Color(0xFFFFC24B), RoundedCornerShape(12.dp), Modifier.align(Alignment.CenterEnd).padding(end = 0.dp).offset(x = (-20).dp).rotate(12f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Product(Modifier.weight(1f), Color(0xFFFFE3D6), Color(0xFFFF7A59), CircleShape, "$24")
                    Product(Modifier.weight(1f), Color(0xFFD9F5EC), Color(0xFF0E9F8E), RoundedCornerShape(6.dp), "$39")
                    Product(Modifier.weight(1f), Color(0xFFECE5FF), Color(0xFF7C4DFF), RoundedCornerShape(topStart = 12.dp, topEnd = 4.dp, bottomEnd = 12.dp, bottomStart = 4.dp), "$18")
                }
            }
        }
        FloatChip(Modifier.align(Alignment.TopEnd)) {
            Row(
                Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Accent).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Link, null, Modifier.size(16.dp), tint = Color.White)
                Text("Paste link", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
    }
}

@Composable
private fun Product(modifier: Modifier, bg: Color, fg: Color, shape: Shape, price: String) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, ILine, RoundedCornerShape(12.dp)).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp)).background(bg), Alignment.Center) { Blob(24.dp, fg, shape) }
        Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ILine))
        Text(price, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = InkFixed)
    }
}

/** 2 · Make it yours: phone mock with colour and Push chips. */
@Composable
private fun MakeItYoursArt() {
    Box(Modifier.size(296.dp, 288.dp)) {
        Column(
            Modifier.align(Alignment.Center).size(152.dp, 288.dp).clip(RoundedCornerShape(28.dp)).background(InkFixed).padding(6.dp)
                .clip(RoundedCornerShape(22.dp)).background(Color.White),
        ) {
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp)).background(Accent).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(18.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.95f)), Alignment.Center) {
                    Text("M", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = InkFixed)
                }
                Text("My Shop", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            Column(Modifier.padding(6.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFFE3D6), Color(0xFFFFC9B3)))).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("New arrivals", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2B1020))
                    Box(Modifier.size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x4D2B1020)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTile(Modifier.weight(1f), Color(0xFFD9F5EC), Color(0xFF0E9F8E), RoundedCornerShape(6.dp))
                    MiniTile(Modifier.weight(1f), Color(0xFFECE5FF), Color(0xFF7C4DFF), CircleShape)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTile(Modifier.weight(1f), Color(0xFFFFF3D1), Color(0xFFFFC24B), RoundedCornerShape(topStart = 11.dp, topEnd = 4.dp, bottomEnd = 11.dp, bottomStart = 4.dp))
                    MiniTile(Modifier.weight(1f), Color(0xFFFFE3E3), Color(0xFFFF6B6B), RoundedCornerShape(4.dp))
                }
            }
            Row(Modifier.fillMaxWidth().height(28.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(20.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(Accent))
                Blob(6.dp, Color(0xFFCBC2EA), CircleShape); Blob(6.dp, Color(0xFFCBC2EA), CircleShape)
            }
        }
        // Colour chip (left, top 40)
        Column(
            Modifier.offset(y = 40.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, ILine, RoundedCornerShape(16.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Color", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = IText2)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0xFF7C4DFF, 0xFF2563EB, 0xFF0E9F8E, 0xFFFF7A59).forEach { Blob(16.dp, Color(it), CircleShape) }
            }
        }
        // Push chip (right, top 120)
        Row(
            Modifier.align(Alignment.TopEnd).offset(y = 120.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White)
                .border(1.dp, ILine, RoundedCornerShape(20.dp)).padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.NotificationsNone, null, Modifier.size(16.dp), tint = InkFixed)
            Text("Push", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkFixed)
            Box(Modifier.size(32.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(Accent).padding(horizontal = 3.dp), Alignment.CenterEnd) {
                Blob(14.dp, Color.White, CircleShape)
            }
        }
        // Letter icon (left, bottom 32)
        Box(Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = (-32).dp).size(44.dp).clip(RoundedCornerShape(14.dp)).background(Accent), Alignment.Center) {
            Text("M", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
private fun MiniTile(modifier: Modifier, bg: Color, fg: Color, shape: Shape) {
    Box(modifier.height(56.dp).clip(RoundedCornerShape(10.dp)).background(bg), Alignment.Center) { Blob(22.dp, fg, shape) }
}

/** 3 · Get your app: home screen with the new app icon, APK and Ready chips. */
@Composable
private fun GetYourAppArt() {
    Box(Modifier.size(288.dp, 288.dp)) {
        Box(
            Modifier.align(Alignment.Center).size(168.dp, 288.dp).clip(RoundedCornerShape(28.dp)).background(InkFixed).padding(6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF2A1B5E), Color(0xFF1E1240), Color(0xFF3A1F7A)))),
        ) {
            val tiles = listOf(0xFFFF6B6B, 0xFF3DD68C, 0xFF2563EB, 0xFFFFC24B, 0xFF0E9F8E, 0xFFFF7A59, 0x40FFFFFF, 0, 0xFFA98BFF, 0xFFFFE3D6, 0xFFD9F5EC, 0x40FFFFFF)
            Column(Modifier.padding(horizontal = 10.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tiles.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c ->
                            if (c == 0L) Box(Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(9.dp)).background(Accent), Alignment.Center) {
                                Text("M", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            } else Box(Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(9.dp)).background(Color(c)))
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(start = 10.dp, end = 10.dp, bottom = 38.dp).fillMaxWidth().height(24.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f)))
            Row(
                Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(Accent), Alignment.Center) {
                    Text("M", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("My Shop", fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = InkFixed)
                    Text("Installed", fontSize = 9.sp, lineHeight = 11.sp, color = IText2)
                }
                Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFF3DD68C)), Alignment.Center) {
                    Icon(Icons.Outlined.Check, null, Modifier.size(12.dp), tint = Color.White)
                }
            }
        }
        Row(
            Modifier.offset(y = 48.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.dp, ILine, RoundedCornerShape(20.dp))
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFF1ECFF)), Alignment.Center) {
                Icon(Icons.Outlined.FileDownload, null, Modifier.size(14.dp), tint = Accent)
            }
            Text("APK · 4 MB", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkFixed)
        }
        Row(
            Modifier.align(Alignment.TopEnd).offset(y = 140.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(InkFixed).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.DownloadDone, null, Modifier.size(14.dp), tint = Color.White)
            Text("Ready", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}
