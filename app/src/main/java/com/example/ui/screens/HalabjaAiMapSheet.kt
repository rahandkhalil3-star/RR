package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AiGuideUiState
import com.example.data.remote.AiMapMessage
import com.example.model.MapGuideLanguage
import com.example.model.TouristPlace
import com.example.ui.theme.HawramanGold
import com.example.ui.theme.PomegranateCrimson
import com.example.util.KurdishVoiceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalabjaAiMapSheet(
    messages: List<AiMapMessage>,
    aiState: AiGuideUiState,
    aiErrorMessage: String?,
    voiceState: KurdishVoiceUiState,
    selectedLanguage: MapGuideLanguage,
    isRecordingVoice: Boolean,
    isProcessingVoice: Boolean,
    allPlaces: List<TouristPlace>,
    selectedPlace: TouristPlace?,
    onSelectLanguage: (MapGuideLanguage) -> Unit,
    onToggleVoiceCommand: () -> Unit,
    onDismiss: () -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopVoice: () -> Unit,
    onSelectRecommendedPlace: (TouristPlace) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    var autoSpeakAi by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Assistant",
                                tint = HawramanGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when (selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "یاریدەدەری زیرەکی نەخشە (AI)"
                                MapGuideLanguage.ENGLISH -> "Smart Map AI Assistant"
                                MapGuideLanguage.ARABIC -> "مساعد الخريطة الذكي (AI)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedPlace?.let {
                                when (selectedLanguage) {
                                    MapGuideLanguage.KURDISH -> "تایبەت بە: ${it.nameKu}"
                                    MapGuideLanguage.ENGLISH -> "Selected: ${it.nameKu}"
                                    MapGuideLanguage.ARABIC -> "الوجهة المختارة: ${it.nameKu}"
                                }
                            } ?: when (selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "قسە بکە یان بنووسە بۆ دیاریکردنی ڕێگا"
                                MapGuideLanguage.ENGLISH -> "Speak or type to navigate anywhere in Halabja"
                                MapGuideLanguage.ARABIC -> "تحدث أو اكتب لتحديد المسار في حلبجة"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "دەنگ"
                            MapGuideLanguage.ENGLISH -> "Voice"
                            MapGuideLanguage.ARABIC -> "صوت"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = autoSpeakAi,
                        onCheckedChange = { autoSpeakAi = it }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            // Language selector inside AI Sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapGuideLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.nativeLabel, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (aiErrorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = aiErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isRecordingVoice || isProcessingVoice) {
                Surface(
                    color = if (isRecordingVoice) PomegranateCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = if (isRecordingVoice) PomegranateCrimson else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRecordingVoice) {
                                when (selectedLanguage) {
                                    MapGuideLanguage.KURDISH -> "گوێ دەگرم... بڵێ ئەچم بۆ کوێ (کرتە لە وەستان بکە)"
                                    MapGuideLanguage.ENGLISH -> "Listening... Say your destination (tap Stop when done)"
                                    MapGuideLanguage.ARABIC -> "أستمع الآن... قل إلى أين تريد الذهاب"
                                }
                            } else {
                                when (selectedLanguage) {
                                    MapGuideLanguage.KURDISH -> "AI دەنگەکەت دەناسێتەوە و هێڵی ڕێگا دەکێشێت..."
                                    MapGuideLanguage.ENGLISH -> "AI is identifying your destination and building route..."
                                    MapGuideLanguage.ARABIC -> "يتعرف الذكاء الاصطناعي على وجهتك ويرسم المسار..."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Quick Localized Prompts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = when (selectedLanguage) {
                    MapGuideLanguage.KURDISH -> buildList {
                        add("نزیکترین شوێنی گەشتیاری لە شوێنەکەمەوە کامەیە؟")
                        if (selectedPlace != null) {
                            add("ڕێنمایی تەواوم بدەرێ بۆ چوون بۆ ${selectedPlace.nameKu}")
                        }
                        add("پلانی گەشتێکی ١ ڕۆژەم بۆ هەورامان و ئەحمەدئاوا بۆ دابنێ")
                        add("نەوڕۆڵی و شاخی باڵامبۆ لە کوێن؟")
                    }
                    MapGuideLanguage.ENGLISH -> buildList {
                        add("What is the closest tourist place to me?")
                        if (selectedPlace != null) {
                            add("Give me full travel directions to ${selectedPlace.nameKu}")
                        }
                        add("Plan a 1-day trip to Hawraman, Tawela & Ahmad Awa")
                        add("Tell me about Nawroli and Mount Balambo")
                    }
                    MapGuideLanguage.ARABIC -> buildList {
                        add("ما هو أقرب معلم سياحي من موقعي الآن؟")
                        if (selectedPlace != null) {
                            add("أعطني إرشادات الوصول إلى ${selectedPlace.nameKu}")
                        }
                        add("خطط لي رحلة ليوم واحد في هورامان وأحمد آوا")
                        add("أخبرني عن منطقة نورولي وجبل بالامبو")
                    }
                }
                quickPrompts.forEach { q ->
                    AssistChip(
                        onClick = { onSendPrompt(q, autoSpeakAi) },
                        label = { Text(q, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        message = msg,
                        selectedLanguage = selectedLanguage,
                        allPlaces = allPlaces,
                        voiceState = voiceState,
                        onSpeakText = onSpeakText,
                        onStopVoice = onStopVoice,
                        onSelectPlace = {
                            onSelectRecommendedPlace(it)
                            onDismiss()
                        }
                    )
                }
            }

            // Input Row with Voice Mic + Text + Send
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isRecordingVoice) PomegranateCrimson else HawramanGold,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isProcessingVoice) { onToggleVoiceCommand() }
                        .testTag("ai_map_voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isProcessingVoice) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF191D1A)
                            )
                        } else {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = if (isRecordingVoice) Color.White else Color(0xFF191D1A)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            when (selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "پرسیار بکە یان ناوی شوێنێک بنووسە..."
                                MapGuideLanguage.ENGLISH -> "Ask AI or type a Halabja place..."
                                MapGuideLanguage.ARABIC -> "اسأل أو اكتب اسم المكان..."
                            }
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_map_prompt_input")
                )

                val busy = aiState is AiGuideUiState.Loading || aiState is AiGuideUiState.Streaming
                Surface(
                    shape = CircleShape,
                    color = if (busy) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !busy && inputText.isNotBlank()) {
                            val toSend = inputText
                            inputText = ""
                            onSendPrompt(toSend, autoSpeakAi)
                        }
                        .testTag("ai_map_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    message: AiMapMessage,
    selectedLanguage: MapGuideLanguage,
    allPlaces: List<TouristPlace>,
    voiceState: KurdishVoiceUiState,
    onSpeakText: (String) -> Unit,
    onStopVoice: () -> Unit,
    onSelectPlace: (TouristPlace) -> Unit
) {
    val align = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (message.text.isEmpty() && message.isStreaming) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "بیر دەکاتەوە و ڕێنمایی ئامادە دەکات..."
                                MapGuideLanguage.ENGLISH -> "Preparing AI travel guidance..."
                                MapGuideLanguage.ARABIC -> "جاري إعداد إرشادات الرحلة..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }

                if (!message.isUser && !message.isStreaming && message.text.isNotBlank()) {
                    val isPlayingThis = voiceState.isSpeaking && voiceState.currentText == message.text
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (isPlayingThis) onStopVoice() else onSpeakText(message.text)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Listen",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPlayingThis) {
                                        when (selectedLanguage) {
                                            MapGuideLanguage.KURDISH -> "وەستان"
                                            MapGuideLanguage.ENGLISH -> "Stop"
                                            MapGuideLanguage.ARABIC -> "إيقاف"
                                        }
                                    } else {
                                        when (selectedLanguage) {
                                            MapGuideLanguage.KURDISH -> "گوێگرتن بە کوردی"
                                            MapGuideLanguage.ENGLISH -> "Listen"
                                            MapGuideLanguage.ARABIC -> "استماع"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    val matchedPlaces = message.recommendedPlaceIds.mapNotNull { id ->
                        allPlaces.firstOrNull { it.id == id }
                    }
                    if (matchedPlaces.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            matchedPlaces.forEach { place ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectPlace(place) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Directions,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = when (selectedLanguage) {
                                                MapGuideLanguage.KURDISH -> "ڕێگا بۆ ${place.nameKu}"
                                                MapGuideLanguage.ENGLISH -> "Route to ${place.nameKu}"
                                                MapGuideLanguage.ARABIC -> "المسار إلى ${place.nameKu}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

