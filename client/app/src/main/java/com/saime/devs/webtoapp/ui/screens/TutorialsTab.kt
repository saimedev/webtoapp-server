package com.saime.devs.webtoapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.W2A
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.data.Tutorials
import com.saime.devs.webtoapp.data.Tutorial
import com.saime.devs.webtoapp.ui.theme.Tile
import com.saime.devs.webtoapp.ui.theme.Gray
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.graphics.Brush
import com.saime.devs.webtoapp.ui.theme.Outline
import com.saime.devs.webtoapp.ui.theme.Surface1
import com.saime.devs.webtoapp.ui.theme.TextDim

private fun tagColor(tag: String): Color = when (tag) {
    "Getting started" -> Tile.Purple
    "Features" -> Tile.Blue
    "Monetization" -> Tile.Amber
    "Publishing" -> Tile.Green
    else -> Tile.Pink
}

/** v4 Tutorials tab: search, featured "START HERE" card, coloured video-style rows. */
@Composable
fun TutorialsTab(nav: Nav) {
    var tag by rememberSaveable { mutableStateOf("All") }
    var q by rememberSaveable { mutableStateOf("") }
    val list = Tutorials.ALL.filter { (tag == "All" || it.tag == tag) && (q.isBlank() || "${it.title} ${it.summary}".contains(q.trim(), ignoreCase = true)) }
    val first = Tutorials.ALL.first()
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 16.dp, top = 16.dp), Alignment.CenterStart) {
            PageTitle(stringResource(R.string.nav_tutorials))
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(20.dp)) },
                    placeholder = { Text(stringResource(R.string.tutorials_search), color = TextDim) }, shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = Ink), colors = w2aFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                )
            }
            if (q.isBlank() && tag == "All") item { FeaturedCard(first) { nav.tutorial(first.id) } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Tutorials.TAGS) { t -> PillChip(t, t == tag, { tag = t }) }
                }
            }
            items(list, key = { it.id }) { t ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface1).clickable { nav.tutorial(t.id) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Thumb(tagColor(t.tag), Modifier.size(64.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 2)
                        Text(t.summary, fontSize = 12.sp, lineHeight = 16.sp, color = TextDim, maxLines = 2)
                        Spacer(Modifier.height(2.dp))
                        Text("${t.tag} · ${stringResource(R.string.minutes, t.minutes)}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun Thumb(c: Color, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(c.copy(alpha = 0.85f), c))), Alignment.Center) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-12).dp).size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
        Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)), Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp), tint = Color.White)
        }
    }
}

@Composable
private fun FeaturedCard(t: Tutorial, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(148.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF9B74FF), Color(0xFF7C4DFF)))).clickable(onClick = onClick),
    ) {
        PhoneMock("Website to App", "#7C4DFF", Modifier.align(Alignment.BottomEnd).padding(end = 12.dp).offset(y = 20.dp).size(92.dp, 140.dp))
        Column(Modifier.padding(16.dp).fillMaxWidth(0.62f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("START HERE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            Text("Create your first app in 5 steps", fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                Text("Read · ${t.minutes} min", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** v4 tutorial page: cover, "tag · N min read", numbered steps card, FAQ, "Try it now". */
@Composable
fun TutorialDetailScreen(id: String, onBack: () -> Unit, onTry: () -> Unit = {}) {
    val t = Tutorials.byId(id)
    Column(Modifier.fillMaxSize().background(W2A.c.bg).statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader(t?.title ?: "", onBack)
        if (t == null) return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(24.dp)).background(AccentSoft), Alignment.BottomCenter) {
                PhoneMock("myshop", "#F26B3A", Modifier.offset(y = 16.dp).size(104.dp, 136.dp))
                Box(Modifier.align(Alignment.Center).size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(26.dp), tint = Color.White)
                }
            }
            Text("${t.tag} · ${t.minutes} min read", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(t.summary, fontSize = 14.sp, lineHeight = 22.sp, color = TextDim)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Gray).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                t.steps.forEachIndexed { i, (title, body) ->
                    Row {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                            Text("${i + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                            Text(body, fontSize = 12.sp, lineHeight = 18.sp, color = TextDim)
                        }
                    }
                }
            }
            if (t.faq.isNotEmpty()) Section(stringResource(R.string.faq), initiallyOpen = false) {
                t.faq.forEach { (q, a) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text(a, fontSize = 14.sp, lineHeight = 22.sp, color = TextDim)
                    }
                }
            }
        }
        PrimaryButton(stringResource(R.string.try_it_now), onTry, Modifier.fillMaxWidth().padding(16.dp), trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight)
    }
}
