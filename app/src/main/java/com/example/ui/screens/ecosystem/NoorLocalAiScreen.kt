package com.example.ui.screens.ecosystem

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.ai.AiVerificationLevel
import com.example.domain.ai.NoorAiAnswer
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import com.example.viewmodel.EcosystemViewModel
import kotlinx.coroutines.delay

/**
 * Modern WhatsApp-style Islamic Messenger experience for NOOR Local AI.
 * Regular user chat screen contains zero JSON/file upload controls (reserved exclusively for Super Admin).
 */
@Composable
fun NoorLocalAiScreen(
    viewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current

    val conversation by viewModel.aiConversation.collectAsStateWithLifecycle()
    val pendingUserQuery by viewModel.pendingAiUserQuery.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val approvedKb by viewModel.approvedAiKnowledge.collectAsStateWithLifecycle()
    val indexStats by viewModel.aiIndexStats.collectAsStateWithLifecycle()

    var queryText by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1800)
            copiedNotice = false
        }
    }

    LaunchedEffect(conversation.size, pendingUserQuery, isAiThinking) {
        val lastIdx = listState.layoutInfo.totalItemsCount - 1
        if (lastIdx >= 0) {
            listState.animateScrollToItem(lastIdx)
        }
    }

    val quickPrompts = remember(lang) {
        if (lang.code == "en") {
            listOf(
                "How do I pray Salat al-Istikharah?",
                "How can I memorize Quran without forgetting?",
                "What is authentic Ruqyah?",
                "What are the letters of Qalqalah?",
                "What are the pillars of Umrah?"
            )
        } else {
            listOf(
                "كيف أصلي صلاة الاستخارة وما دعاؤها؟",
                "شلون أحفظ القرآن الكريم دون نسيان؟",
                "كيف أرقي نفسي بالرقية الشرعية؟",
                "ما هي حروف القلقلة؟",
                "ما هي أركان العمرة وأركان الحج؟",
                "ما هي شروط الصلاة وأركانها؟"
            )
        }
    }

    fun submitQuery(text: String) {
        val clean = text.trim()
        if (clean.isNotBlank() && !isAiThinking) {
            viewModel.askLocalNoorAi(clean)
            if (text == queryText) {
                queryText = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        noorColors.bgTop,
                        noorColors.emeraldAccent.copy(alpha = 0.08f),
                        noorColors.bgBottom
                    )
                )
            )
    ) {
        // 1. Sleek Messenger Top Bar
        NoorAiMessengerHeader(
            approvedCount = approvedKb.size,
            indexedBooks = indexStats.indexedLibraryBooks,
            isTyping = isAiThinking,
            canClear = conversation.isNotEmpty() || isAiThinking,
            onBack = onBack,
            onClear = { viewModel.clearAiConversation() }
        )

        // Subtle copy confirmation banner
        AnimatedVisibility(visible = copiedNotice) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SemanticSuccess.copy(alpha = 0.14f))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Done, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = L10n.pick(lang, "تم نسخ الإجابة للمشاركة", "Answer copied to clipboard"),
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticSuccess,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 2. Chat Timeline
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("local_ai_chat_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Welcome Greeting Bubble at start of chat
            item(key = "welcome_bubble") {
                NoorAiWelcomeBubble(
                    approvedCount = approvedKb.size,
                    showTips = conversation.isEmpty() && pendingUserQuery == null
                )
            }

            // Completed Chronological Conversation (User bubble + NOOR AI reply bubble)
            itemsIndexed(
                items = conversation,
                key = { idx, item -> "msg_${idx}_${item.query.hashCode()}" }
            ) { index, item ->
                val isLatestReply = index == conversation.lastIndex && !isAiThinking
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UserChatBubble(
                        message = item.query,
                        isDelivered = true
                    )
                    NoorAiReplyBubble(
                        item = item,
                        animateReveal = isLatestReply,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clipText = "${item.query}\n\n${L10n.pick(lang, item.answerAr, item.answerEn)}"
                            clipboard?.setPrimaryClip(ClipData.newPlainText("NOOR AI", clipText))
                            copiedNotice = true
                        }
                    )
                }
            }

            // Live Pending User Query + WhatsApp-style 3-Dot Typing Indicator
            if (pendingUserQuery != null) {
                item(key = "pending_user_bubble") {
                    UserChatBubble(
                        message = pendingUserQuery.orEmpty(),
                        isDelivered = false
                    )
                }
            }
            if (isAiThinking) {
                item(key = "ai_typing_indicator") {
                    NoorAiTypingIndicatorBubble()
                }
            }
        }

        // 3. Docked Messenger Composer + Quick Suggestion Chips
        Surface(
            color = noorColors.glassSurface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 0.8.dp,
                    color = GoldPrimary.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp)
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("local_ai_quick_prompts"),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickPrompts) { prompt ->
                        LiquidGlassChip(
                            label = prompt,
                            selected = false,
                            onClick = { submitQuery(prompt) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        placeholder = {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "اكتب سؤالك لنور الذكي...",
                                    "Message NOOR AI..."
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("local_ai_query_input"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitQuery(queryText) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = noorColors.glassBorderBottom,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    )

                    val canSend = queryText.isNotBlank() && !isAiThinking
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) {
                                    Brush.linearGradient(listOf(GoldBright, GoldPrimary))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            GoldPrimary.copy(alpha = 0.35f),
                                            GoldPrimary.copy(alpha = 0.25f)
                                        )
                                    )
                                }
                            )
                            .clickable(enabled = canSend) { submitQuery(queryText) }
                            .testTag("local_ai_send_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = L10n.pick(lang, "إرسال", "Send"),
                            tint = EmeraldDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoorAiMessengerHeader(
    approvedCount: Int,
    indexedBooks: Int,
    isTyping: Boolean,
    canClear: Boolean,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    Surface(
        color = noorColors.glassSurface.copy(alpha = 0.92f),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = GoldPrimary.copy(alpha = 0.24f),
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = L10n.pick(lang, "رجوع", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // Glowing NOOR AI Avatar with live emerald online indicator
            Box(modifier = Modifier.size(42.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(EmeraldSoft, EmeraldDeep)))
                        .border(1.4.dp, GoldPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(if (isTyping) GoldBright else SemanticSuccess)
                        .border(1.5.dp, noorColors.bgMid, CircleShape)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = L10n.pick(lang, "ذكاء نور", "NOOR Smart AI"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (isTyping) {
                        L10n.pick(lang, "يكتب الآن ويبحث في المراجع...", "Typing and verifying sources...")
                    } else {
                        L10n.pick(
                            lang,
                            "متصل محلياً · $approvedCount مادة موثّقة · $indexedBooks كتاب",
                            "Offline · $approvedCount verified entries · $indexedBooks books"
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isTyping) noorColors.goldAccent else SemanticSuccess,
                    fontWeight = if (isTyping) FontWeight.SemiBold else FontWeight.Normal
                )
            }

            if (canClear) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("local_ai_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = L10n.pick(lang, "مسح المحادثة", "Clear chat"),
                        tint = noorColors.goldAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun NoorAiWelcomeBubble(
    approvedCount: Int,
    showTips: Boolean
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        NoorAiAvatarSmall()
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    )
                )
                .background(
                    Brush.linearGradient(
                        listOf(
                            noorColors.emeraldAccent.copy(alpha = 0.20f),
                            noorColors.glassSurface.copy(alpha = 0.90f)
                        )
                    )
                )
                .border(
                    1.dp,
                    GoldPrimary.copy(alpha = 0.36f),
                    RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                )
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = L10n.pick(lang, "السلام عليكم ورحمة الله 🌿", "Assalamu Alaikum 🌿"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = L10n.pick(
                    lang,
                    if (showTips) {
                        "أنا «ذكاء نور» المحلي، أبحث لك مباشرة في $approvedCount مادة إسلامية موثّقة والمكتبة الإسلامية بدون إنترنت.\n\nاسألني عن الصلاة والاستخارة والرقية والتجويد وحفظ القرآن والسيرة النبوية، وسأجيبك بالمصدر والدليل."
                    } else {
                        "مرحباً بك في دردشة «ذكاء نور» الموثّقة ($approvedCount مادة مفهرسة)."
                    },
                    if (showTips) {
                        "I'm Local NOOR AI, retrieving verified answers offline across $approvedCount Islamic references & books.\n\nAsk about Salah, Istikharah, Tajweed, Hifz, Adhkar, or Seerah."
                    } else {
                        "Welcome to NOOR AI verified chat ($approvedCount entries)."
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun UserChatBubble(
    message: String,
    isDelivered: Boolean
) {
    val noorColors = LocalNoorColors.current
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 4.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    )
                )
                .background(
                    Brush.linearGradient(
                        listOf(
                            EmeraldSoft.copy(alpha = 0.92f),
                            EmeraldDeep.copy(alpha = 0.95f)
                        )
                    )
                )
                .border(
                    0.9.dp,
                    GoldPrimary.copy(alpha = 0.45f),
                    RoundedCornerShape(topStart = 20.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (isDelivered) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                    contentDescription = null,
                    tint = if (isDelivered) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun NoorAiTypingIndicatorBubble() {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val transition = rememberInfiniteTransition(label = "noor_ai_whatsapp_dots")

    val dot1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("local_ai_typing_bubble"),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        NoorAiAvatarSmall()
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    )
                )
                .background(noorColors.glassSurface.copy(alpha = 0.92f))
                .border(
                    1.dp,
                    GoldPrimary.copy(alpha = 0.35f),
                    RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(dot1, dot2, dot3).forEach { phase ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .graphicsLayer {
                                translationY = -phase * 5.5f
                                val sc = 0.82f + phase * 0.34f
                                scaleX = sc
                                scaleY = sc
                            }
                            .clip(CircleShape)
                            .background(if (phase > 0.5f) GoldBright else EmeraldBright)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = L10n.pick(lang, "ذكاء نور يكتب...", "Typing..."),
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.goldAccent
                )
            }
        }
    }
}

@Composable
private fun NoorAiReplyBubble(
    item: NoorAiAnswer,
    animateReveal: Boolean,
    onCopy: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val fullAnswer = remember(item, lang) { L10n.pick(lang, item.answerAr, item.answerEn) }
    var visibleChars by remember(item, lang) {
        mutableIntStateOf(if (animateReveal) fullAnswer.length.coerceAtMost(28) else fullAnswer.length)
    }
    var showSourcesExpanded by rememberSaveable(item.query, item.answerAr.hashCode()) { mutableStateOf(false) }

    LaunchedEffect(item, lang, animateReveal) {
        if (!animateReveal) {
            visibleChars = fullAnswer.length
            return@LaunchedEffect
        }
        val step = (fullAnswer.length / 18).coerceIn(10, 26)
        var current = fullAnswer.length.coerceAtMost(28)
        while (current < fullAnswer.length) {
            delay(18L)
            current = (current + step).coerceAtMost(fullAnswer.length)
            visibleChars = current
        }
    }

    val (badgeLabel, badgeColor, badgeIcon) = when (item.verificationLevel) {
        AiVerificationLevel.VERIFIED -> Triple(
            L10n.pick(lang, "مرجع موثّق (${item.confidencePercent}%)", "Verified (${item.confidencePercent}%)"),
            SemanticSuccess,
            Icons.Rounded.Verified
        )
        AiVerificationLevel.PARTIAL_MATCH -> Triple(
            L10n.pick(lang, "مطابقة جزئية (${item.confidencePercent}%)", "Partial Match (${item.confidencePercent}%)"),
            SemanticWarning,
            Icons.Rounded.Info
        )
        AiVerificationLevel.UNCERTAIN -> Triple(
            L10n.pick(lang, "غير مؤكد — راجع العلماء", "Uncertain — Consult Scholars"),
            SemanticWarning,
            Icons.Rounded.Warning
        )
    }

    var entered by remember(item) { mutableStateOf(!animateReveal) }
    LaunchedEffect(item) {
        entered = true
    }

    AnimatedVisibility(
        visible = entered,
        enter = fadeIn(tween(240)) + slideInVertically(
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it / 5 }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            NoorAiAvatarSmall()
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 318.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 20.dp,
                            bottomStart = 20.dp,
                            bottomEnd = 20.dp
                        )
                    )
                    .background(noorColors.glassSurface.copy(alpha = 0.94f))
                    .border(
                        width = if (item.verificationLevel == AiVerificationLevel.VERIFIED) 1.1.dp else 0.8.dp,
                        color = if (item.verificationLevel == AiVerificationLevel.VERIFIED) {
                            GoldPrimary.copy(alpha = 0.50f)
                        } else {
                            noorColors.glassBorderBottom
                        },
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = L10n.pick(lang, "نسخ الرد", "Copy reply"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = fullAnswer.take(visibleChars),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Expandable Sources & Notes Drawer
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldPrimary.copy(alpha = 0.10f))
                        .clickable { showSourcesExpanded = !showSourcesExpanded }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (item.sources.isNotEmpty()) {
                                L10n.pick(
                                    lang,
                                    "المصادر والملاحظة (${item.sources.size})",
                                    "Sources & Notes (${item.sources.size})"
                                )
                            } else {
                                L10n.pick(lang, "التنبيه العلمي والملاحظة", "Scholarly Note & Notice")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                    Icon(
                        imageVector = if (showSourcesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showSourcesExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        item.sources.forEach { src ->
                            Text(
                                text = "• ${src.title} — ${src.reference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (item.scholarlyNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "ملاحظة فقهية/علمية: ${item.scholarlyNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = L10n.pick(lang, item.disclaimerAr, item.disclaimerEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoorAiAvatarSmall() {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(EmeraldSoft, EmeraldDeep)))
            .border(1.dp, GoldPrimary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(15.dp)
        )
    }
}
