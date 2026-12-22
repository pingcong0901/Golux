package com.golux.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.Conversation
import com.golux.app.core.GoluxStore
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.Route
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

@Composable
private fun Conversation.displayTitle() = title ?: stringResource(titleRes!!)

@Composable
private fun Conversation.preview() = previewText
    ?: if (previewArg != null) stringResource(previewRes, previewArg) else stringResource(previewRes)

@Composable
fun MessagesScreen() {
    val role = LocalRole.current
    val nav = LocalNav.current
    val items = GoluxStore.conversations(role)
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_messages))
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            items(items, key = { it.id }) { c ->
                val title = c.displayTitle()
                val last = GoluxStore.chats[c.id]?.lastOrNull()
                Row(
                    Modifier.fillMaxWidth().clickable { nav.push(Route.Chat(c.id, title)) }.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (c.isSystem) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(G.primary), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = G.gold, modifier = Modifier.size(22.dp))
                        }
                    } else Avatar(title, 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, style = G.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1)
                            Text(shortTime(last?.timeMillis ?: c.timeMillis), style = G.caption)
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                last?.let { m -> m.textRes?.let { stringResource(it) } ?: m.text } ?: c.preview(), style = G.footnote, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                            if (c.unread > 0 && last == null) {
                                Box(Modifier.padding(start = 8.dp).size(20.dp).clip(CircleShape).background(G.red), contentAlignment = Alignment.Center) {
                                    Text("${c.unread}", color = G.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (c.subtitleId != null) {
                            Text(c.subtitleId, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = G.tertiaryLabel)
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(start = 82.dp), 0.5.dp, G.separator)
            }
        }
    }
}

@Composable
fun ChatScreen(conversationId: String, title: String) {
    val nav = LocalNav.current
    val role = LocalRole.current
    val convo = GoluxStore.conversations(role).firstOrNull { it.id == conversationId }
    // Direct chats opened from an order start empty; everything else opens with its notice text.
    val seed = convo?.takeIf { it.previewRes != R.string.msg_placeholder || it.previewText != null }?.preview()
    LaunchedEffect(conversationId) { GoluxStore.markRead(conversationId) }
    val messages = GoluxStore.chats[conversationId].orEmpty()
    var text by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size) }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(title, onBack = nav::pop)
        LazyColumn(
            Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (seed != null && convo != null) item { Bubble(seed, fromMe = false, time = shortTime(convo.timeMillis)) }
            items(messages) { m -> Bubble(m.textRes?.let { stringResource(it) } ?: m.text, m.fromMe, shortTime(m.timeMillis)) }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.weight(1f).height(44.dp).clip(CircleShape).background(G.fill).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) Text(stringResource(R.string.msg_placeholder), style = G.callout.copy(color = G.secondaryLabel))
                BasicTextField(text, { text = it }, textStyle = G.callout, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(
                Icons.AutoMirrored.Rounded.Send,
                onClick = { if (text.isNotBlank()) { GoluxStore.send(conversationId, text.trim(), convo?.isSystem == true); text = "" } },
                background = if (text.isBlank()) G.fill else G.primary,
                tint = if (text.isBlank()) G.tertiaryLabel else G.onPrimary,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun Bubble(text: String, fromMe: Boolean, time: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (fromMe) Alignment.End else Alignment.Start) {
        Text(
            text, style = G.callout.copy(color = if (fromMe) G.onPrimary else G.label),
            modifier = Modifier.widthIn(max = 280.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (fromMe) G.primary else G.fill)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        Text(time, style = G.caption, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}
