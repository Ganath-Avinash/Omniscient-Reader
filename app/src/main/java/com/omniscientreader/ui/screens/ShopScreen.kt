package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.Characters
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.db.Wallet
import com.omniscientreader.data.progress.Levels
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.data.shop.*
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.popup.foldColor
import com.omniscientreader.ui.popup.paperColor
import com.omniscientreader.ui.theme.Ink
import kotlinx.coroutines.launch

private val DarkText = Color(0xFF1A1A1A)

/**
 * The Shop tab, laid out like a manga page: a title banner, your guide speaking in a bubble,
 * then three "chapters" (freezes, paper, guides), each made of outlined panels.
 */
@Composable
fun ShopScreen(app: EasyReadApp, settings: AppSettings, onChange: (AppSettings) -> Unit) {
    val scope = rememberCoroutineScope()
    val wallet by app.db.wallet().observe().collectAsState(null)
    val streak by app.db.streak().observe().collectAsState(null)
    val owned by app.db.unlocks().observeIds().collectAsState(emptyList())
    val w = wallet ?: Wallet()
    val freezes = (streak ?: StreakState()).freezesLeft
    val myLevel = Levels.forXp(w.xp)
    val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
    var message by remember { mutableStateOf<String?>(null) }

    fun buy(item: ShopItem) {
        scope.launch {
            message = when (app.shop.buy(item)) {
                Purchase.OK -> "Bought ${item.name}. Nice choice!"
                Purchase.NOT_ENOUGH_COINS -> "Not enough coins for ${item.name} yet. Keep reading!"
                Purchase.ALREADY_OWNED -> "You already own ${item.name}."
                Purchase.FREEZES_FULL -> "You already hold ${Shop.MAX_FREEZES} streak freezes."
                Purchase.LEVEL_TOO_LOW -> "${item.name} unlocks at level ${item.minLevel}."
            }
        }
    }

    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Title banner
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("SHOP", fontSize = 36.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f).semantics { heading() })
                CoinPill(w.coins)
            }

            // Your guide talks: avatar panel and speech bubble, same width.
            PanelCard(Modifier.fillMaxWidth(), shadow = Ink.Accent) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PanelCard(Modifier.width(96.dp).height(120.dp), shadowOffset = 0.dp, border = 1.5.dp) { CharacterAvatar(guide, Modifier.fillMaxSize()) }
                    SpeechBubble(message ?: "Welcome! Spend your coins wisely.", Modifier.weight(1f), icon = if (message == null) IconKind.Coin else null)
                }
            }

            // Chapter 1
            Chapter("CH.1", "Streak freeze")
            PanelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Protects your streak on a missed day. Hold up to ${Shop.MAX_FREEZES}.", fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.semantics { contentDescription = "You hold $freezes of ${Shop.MAX_FREEZES} freezes" }) {
                            repeat(Shop.MAX_FREEZES) { i ->
                                PanelCard(Modifier.size(44.dp), fill = if (i < freezes) Color(0xFFCDE7FA) else Ink.Panel, shadowOffset = 0.dp, border = 1.5.dp) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        if (i < freezes) AppIcon(IconKind.Snowflake, size = 26.dp, tint = Color(0xFF1F5F99))
                                    }
                                }
                            }
                        }
                    }
                    BuyButton(if (freezes >= Shop.MAX_FREEZES) "Full" else "Buy", Shop.freeze.price, freezes < Shop.MAX_FREEZES, "streak freeze") { buy(Shop.freeze) }
                }
            }

            // Chapter 2
            Chapter("CH.2", "Popup paper")
            val paperItems: List<Triple<PaperStyle, ShopItem?, Boolean>> =
                listOf(Triple(PaperStyle.CLASSIC, null, true)) + Shop.papers.map { Triple(it.paper!!, it, it.id in owned) }
            paperItems.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { (style, item, has) ->
                        val active = settings.paperStyle == style
                        PanelCard(Modifier.weight(1f), shadow = if (active) Ink.Accent else Ink.Shadow, shadowOffset = if (active) 6.dp else 4.dp, border = if (active) 3.dp else 2.dp) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaperPreview(style, locked = !has, Modifier.fillMaxWidth().height(96.dp))
                                Text(style.label, fontSize = 17.sp, fontWeight = FontWeight.Black)
                                BuyButton(
                                    action = when { !has -> "Buy"; active -> "In use"; else -> "Use" },
                                    price = if (has) 0 else item!!.price, enabled = !has || !active, label = "${style.label} paper", full = true,
                                ) { if (!has) buy(item!!) else onChange(settings.copy(paperStyle = style)) }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Chapter 3
            Chapter("CH.3", "Guides")
            val locked = Characters.filter { it.price > 0 }
            if (locked.isEmpty()) SpeechBubble("More guides are on their way. Check back soon!", Modifier.fillMaxWidth(), icon = IconKind.Sparkle)
            locked.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { c ->
                        val item = Shop.guideItem(c.id, c.name, c.price, c.minLevel)
                        val has = item.id in owned
                        val reached = myLevel.number >= c.minLevel
                        val need = Levels.all.first { it.number == c.minLevel }
                        val inUse = settings.characterId == c.id
                        PanelCard(Modifier.weight(1f), shadow = if (inUse) Ink.Accent else Ink.Shadow, shadowOffset = if (inUse) 6.dp else 4.dp, border = if (inUse) 3.dp else 2.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().aspectRatio(0.8f)) {
                                    CharacterAvatar(c, Modifier.fillMaxSize(), locked = !has)
                                    if (!has) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).background(Ink.Paper.copy(alpha = 0.85f), androidx.compose.foundation.shape.CircleShape).padding(6.dp)) {
                                        AppIcon(IconKind.Lock, size = 22.dp)
                                    }
                                }
                                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(c.name, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, textAlign = TextAlign.Center)
                                    if (!has) LevelTag(if (reached) "LV ${need.number} reached: ${need.title}" else "Needs LV ${need.number}: ${need.title}", reached)
                                    BuyButton(
                                        action = if (has) (if (inUse) "In use" else "Use") else if (reached) "Buy" else "Locked",
                                        price = if (has || !reached) 0 else item.price,
                                        enabled = if (has) !inUse else reached, label = "${c.name} guide", full = true,
                                    ) { if (!has) buy(item) else onChange(settings.copy(characterId = c.id)) }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Text("Coins come from saving new words and reaching your goals. No real money is ever used.", fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** A chapter header like a manga chapter plate: a slanted black tab with the number, then the title. */
@Composable
private fun Chapter(number: String, title: String) {
    val ink = Ink.Black
    val paper = Ink.Paper
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.drawBehind {
                val skew = 12.dp.toPx()
                drawPath(Path().apply { moveTo(skew, 0f); lineTo(size.width, 0f); lineTo(size.width - skew, size.height); lineTo(0f, size.height); close() }, ink)
            }.padding(horizontal = 20.dp, vertical = 6.dp),
        ) { Text(number, color = paper, fontSize = 15.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(10.dp))
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LevelTag(text: String, ok: Boolean) {
    // Fixed height (room for two lines) so every guide card ends up the same size.
    Box(
        Modifier.fillMaxWidth().height(40.dp)
            .background(if (ok) Ink.Accent else Ink.Paper, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .border(1.5.dp, Ink.Black, androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = if (ok) DarkText else Ink.Black)
    }
}

/** A small drawing of a sheet of paper in the given style, so you can see what you are buying. */
@Composable
private fun PaperPreview(style: PaperStyle, locked: Boolean, modifier: Modifier) {
    val ink = Ink.Black
    val paper = style.paperColor()
    val fold = style.foldColor()
    Canvas(modifier.semantics { contentDescription = "${style.label} paper preview" }) {
        val w = size.width; val h = size.height; val f = 22.dp.toPx()
        val sheet = Path().apply { moveTo(0f, 0f); lineTo(w - f, 0f); lineTo(w, f); lineTo(w, h); lineTo(0f, h); close() }
        drawPath(sheet, paper)
        if (style == PaperStyle.GRAPH) {
            var x = 0f; while (x < w) { drawLine(Color(0x334A7BA8), Offset(x, 0f), Offset(x, h), 1f); x += 14.dp.toPx() }
            var y = 0f; while (y < h) { drawLine(Color(0x334A7BA8), Offset(0f, y), Offset(w, y), 1f); y += 14.dp.toPx() }
        }
        val bar = Color(0xFF2A211B)
        listOf(0.30f to 0.55f, 0.50f to 0.80f, 0.66f to 0.70f).forEach { (yy, ww) ->
            drawRoundRect(bar.copy(alpha = 0.75f), Offset(w * 0.1f, h * yy), Size(w * ww * 0.8f, 5.dp.toPx()), CornerRadius(3.dp.toPx()))
        }
        drawPath(Path().apply { moveTo(w - f, 0f); lineTo(w - f, f); lineTo(w, f); close() }, fold)
        drawPath(sheet, ink, style = Stroke(1.5.dp.toPx()))
        if (locked) drawRect(Color(0x66FFFFFF))
    }
}

@Composable
private fun BuyButton(action: String, price: Int, enabled: Boolean, label: String, full: Boolean = false, onClick: () -> Unit) {
    PanelCard(
        (if (full) Modifier.fillMaxWidth() else Modifier.widthIn(min = 84.dp))
            .semantics { contentDescription = "$action $label" + if (price > 0) ", $price coins" else "" }
            .then(if (enabled) Modifier.pressable(Role.Button, onClick) else Modifier),
        fill = if (enabled) Ink.Accent else Ink.Panel, shadowOffset = if (enabled) 3.dp else 0.dp, border = 1.5.dp,   // opaque when disabled: a see-through fill let the black shadow show through
    ) {
        Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(action, fontSize = 15.sp, fontWeight = FontWeight.Black, color = if (enabled) DarkText else Ink.Black)
            if (price > 0 && enabled) {
                Spacer(Modifier.width(8.dp))
                AppIcon(IconKind.Coin, size = 16.dp, tint = DarkText)
                Spacer(Modifier.width(3.dp))
                Text("$price", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkText)
            }
        }
    }
}
