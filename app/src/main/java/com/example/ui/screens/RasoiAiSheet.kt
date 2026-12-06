package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiDishDraft
import com.example.ai.AiImageStudioUiState
import com.example.ai.AiPersona
import com.example.ai.DishDraftUiState
import com.example.ai.DocumentAnalysisUiState
import com.example.ai.PuneMapInsightUiState
import com.example.ai.RasoiChatMessage
import com.example.ai.RasoiChatUiState
import com.example.ai.SmartMatchUiState
import com.example.data.DailyMenuItem
import com.example.data.KitchenPartner
import com.example.data.local.AnalyzedDocumentEntity
import com.example.data.local.CachedDishIndexEntity
import com.example.maps.PuneKitchensDiscoveryMapTab
import com.example.ui.components.DietaryBadge
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.flow.Flow

private data class AiStudioTabMeta(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val aiStudioTabs = listOf(
    AiStudioTabMeta(0, "AI Chat", Icons.AutoMirrored.Filled.Chat, "rasoi_ai_tab_chat"),
    AiStudioTabMeta(1, "Smart Match", Icons.Filled.Search, "rasoi_ai_tab_smart_match"),
    AiStudioTabMeta(2, "Docs & Files", Icons.Filled.Description, "rasoi_ai_tab_docs"),
    AiStudioTabMeta(3, "Image Studio", Icons.Filled.Image, "rasoi_ai_tab_images"),
    AiStudioTabMeta(4, "Pune Map", Icons.Filled.Map, "rasoi_ai_tab_pune_map"),
    AiStudioTabMeta(5, "Chef Draft", Icons.Filled.RestaurantMenu, "rasoi_ai_tab_chef_draft")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RasoiAiBottomSheet(
    kitchens: List<KitchenPartner>,
    menuItems: List<DailyMenuItem>,
    selectedPersona: AiPersona,
    messages: List<RasoiChatMessage>,
    chatState: RasoiChatUiState,
    dishDraftState: DishDraftUiState,
    smartMatchState: SmartMatchUiState,
    documentState: DocumentAnalysisUiState,
    savedDocuments: List<AnalyzedDocumentEntity>,
    imageStudioState: AiImageStudioUiState,
    mapInsightState: PuneMapInsightUiState,
    cachedDishCount: Int,
    initialTab: Int = 0,
    onSelectPersona: (AiPersona) -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onRunSmartMatch: (query: String, photo: Bitmap?) -> Unit,
    onAddDishToCart: (DailyMenuItem) -> Unit,
    queryLocalSqlDishes: (query: String, maxPriceRupees: Int, minProteinGrams: Int) -> Flow<List<CachedDishIndexEntity>>,
    onAnalyzeDocumentUri: (Uri) -> Unit,
    onAskDocumentFollowUp: (String) -> Unit,
    onLoadSavedDocument: (AnalyzedDocumentEntity) -> Unit,
    onDeleteSavedDocument: (String) -> Unit,
    onGenerateOrEditImage: (prompt: String, sourceBitmap: Bitmap?) -> Unit,
    onPublishGeneratedDishPhoto: (KitchenPartner, String, Bitmap) -> Unit,
    onAskMapsAdvisor: (query: String, selectedZone: String) -> Unit,
    onGenerateDishDraft: (idea: String, cuisine: String) -> Unit,
    onPublishDraftToMenu: (KitchenPartner, AiDishDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, aiStudioTabs.lastIndex)) }
    var chatInput by remember { mutableStateOf("") }
    var dishIdeaInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmberSaffron.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = EmberSaffron,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ApniRasoi AI Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "GEMINI • MAPS • DOCS • IMAGE • SQL",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = HerbEmerald
                        )
                    }
                }
                Row {
                    if (activeTab == 0 && messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("rasoi_ai_clear_chat")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear conversation")
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("rasoi_ai_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close ApniRasoi AI Studio")
                    }
                }
            }

            // Scrollable Studio Mode Tabs
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(aiStudioTabs, key = { it.index }) { tab ->
                    FilterChip(
                        selected = activeTab == tab.index,
                        onClick = { activeTab = tab.index },
                        label = { Text(tab.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag(tab.tag)
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    // TAB 0: MULTI-TURN STREAMING GEMINI CHATBOT (PERSISTED IN ROOM SQLITE)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AiPersona.entries, key = { it.name }) { persona ->
                            FilterChip(
                                selected = selectedPersona == persona,
                                onClick = { onSelectPersona(persona) },
                                label = { Text(persona.shortLabel) },
                                modifier = Modifier.testTag("ai_persona_${persona.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedPersona.starterPrompts) { prompt ->
                            AssistChip(
                                onClick = {
                                    if (chatState !is RasoiChatUiState.Loading && chatState !is RasoiChatUiState.Streaming) {
                                        onSendPrompt(prompt)
                                    }
                                },
                                label = { Text(prompt, maxLines = 1) }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 330.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        if (messages.isEmpty() && chatState is RasoiChatUiState.Idle) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${selectedPersona.label} • Ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Multi-turn conversation saved locally in Room SQLite and grounded in ${menuItems.size} live Pune dishes across ${kitchens.size} home kitchens.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(isUser = msg.isUser, text = msg.text)
                        }

                        when (chatState) {
                            is RasoiChatUiState.Loading -> {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = EmberSaffron
                                        )
                                        Text(
                                            text = "Thinking with live Pune catalog...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            is RasoiChatUiState.Streaming -> {
                                item {
                                    ChatBubble(isUser = false, text = chatState.partialReply)
                                }
                            }
                            is RasoiChatUiState.Error -> {
                                item {
                                    ErrorBannerCard(message = chatState.message)
                                }
                            }
                            RasoiChatUiState.Idle -> {}
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Ask ${selectedPersona.shortLabel} AI...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rasoi_ai_chat_input")
                        )
                        val isGenerating = chatState is RasoiChatUiState.Loading || chatState is RasoiChatUiState.Streaming
                        Button(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendPrompt(chatInput)
                                    chatInput = ""
                                }
                            },
                            enabled = !isGenerating && chatInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("rasoi_ai_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SmartMatchAndSqlTab(
                            kitchens = kitchens,
                            menuItems = menuItems,
                            smartMatchState = smartMatchState,
                            cachedDishCount = cachedDishCount,
                            queryLocalSqlDishes = queryLocalSqlDishes,
                            onRunSmartMatch = onRunSmartMatch,
                            onAddDishToCart = onAddDishToCart
                        )
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        DocumentAnalyzerTab(
                            documentState = documentState,
                            savedDocuments = savedDocuments,
                            onPickDocumentUri = onAnalyzeDocumentUri,
                            onAskFollowUp = onAskDocumentFollowUp,
                            onLoadSavedDocument = onLoadSavedDocument,
                            onDeleteSavedDocument = onDeleteSavedDocument
                        )
                    }
                }

                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        ImageStudioTab(
                            kitchens = kitchens,
                            imageStudioState = imageStudioState,
                            onGenerateOrEditImage = onGenerateOrEditImage,
                            onPublishGeneratedDishPhoto = onPublishGeneratedDishPhoto
                        )
                    }
                }

                4 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        PuneKitchensDiscoveryMapTab(
                            kitchens = kitchens,
                            mapInsightState = mapInsightState,
                            onAskMapsAdvisor = onAskMapsAdvisor
                        )
                    }
                }

                else -> {
                    // TAB 5: STRUCTURED JSON CHEF DISH STUDIO
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Describe any home-cooked dish idea and Rasoi AI drafts verified weight, calories, protein, COGS, and fair counter-parity pricing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val sampleIdeas = listOf(
                            "Ragi Dosa & Drumstick Sambar Tiffin",
                            "Zero-Oil Moong Dal Chilla Platter",
                            "Post-Delivery Gond & Ajwain Khichdi"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sampleIdeas) { idea ->
                                AssistChip(
                                    onClick = {
                                        dishIdeaInput = idea
                                        onGenerateDishDraft(idea, kitchens.firstOrNull()?.cuisine.orEmpty())
                                    },
                                    label = { Text(idea, maxLines = 1) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = dishIdeaInput,
                                onValueChange = { dishIdeaInput = it },
                                label = { Text("Home-Chef Dish Idea") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rasoi_ai_dish_idea_input")
                            )
                            Button(
                                onClick = {
                                    onGenerateDishDraft(dishIdeaInput, kitchens.firstOrNull()?.cuisine.orEmpty())
                                },
                                enabled = dishDraftState !is DishDraftUiState.Loading && dishIdeaInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                modifier = Modifier.testTag("rasoi_ai_generate_draft_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Draft")
                            }
                        }

                        when (dishDraftState) {
                            DishDraftUiState.Idle -> {}
                            DishDraftUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = HerbEmerald)
                                    Text("Calculating nutrition, COGS & counter-parity pricing...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is DishDraftUiState.Error -> ErrorBannerCard(message = dishDraftState.message)
                            is DishDraftUiState.Success -> {
                                val draft = dishDraftState.draft
                                val targetKitchen = kitchens.firstOrNull()
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                DietaryBadge(draft.dietaryTag)
                                                StatusPill(text = draft.category.uppercase(), accent = CobaltDispatch)
                                            }
                                            Text(
                                                text = "₹${draft.suggestedPriceRupees}",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = EmberSaffron
                                            )
                                        }
                                        Text(draft.dishName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(draft.homeStyleStory, style = MaterialTheme.typography.bodySmall)
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "${draft.netWeightGrams}g net • ${draft.caloriesKcal} kcal • ${draft.proteinGrams}g protein • ${draft.oilLevel} • ${draft.glycemicNote}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = MonoFontFamily,
                                            color = HerbEmerald
                                        )
                                        Text(
                                            text = "Est. COGS: ₹${draft.estimatedCogsRupees} • Est. Chef Profit: ₹${(draft.suggestedPriceRupees - draft.estimatedCogsRupees).coerceAtLeast(0)} • Spice: ${draft.spiceLevel.label} • Allergens: ${draft.allergens}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (targetKitchen != null) {
                                            Button(
                                                onClick = { onPublishDraftToMenu(targetKitchen, draft) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("rasoi_ai_publish_draft_button")
                                            ) {
                                                Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Publish Live to ${targetKitchen.name}")
                                            }
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.RestaurantMenu, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Initialize starter workspace or register a kitchen to publish this dish.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrassAmber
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
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) EmberSaffron else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 14.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.94f)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
