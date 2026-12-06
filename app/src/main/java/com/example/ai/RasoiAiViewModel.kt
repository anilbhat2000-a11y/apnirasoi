package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.KitchenPartner
import com.example.data.SpiceLevel
import com.example.data.local.AnalyzedDocumentEntity
import com.example.data.local.CachedDishIndexEntity
import com.example.data.local.RasoiSqlRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

private const val TAG = "RasoiAiViewModel"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MAX_DOCUMENT_BYTES = 20L * 1024L * 1024L // 20 MB inline limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

@OptIn(ExperimentalCoroutinesApi::class)
class RasoiAiViewModel(
    private val sqlRepository: RasoiSqlRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedPersona = MutableStateFlow(AiPersona.CUSTOMER_CONCIERGE)
    val selectedPersona: StateFlow<AiPersona> = _selectedPersona.asStateFlow()

    val messages: StateFlow<List<RasoiChatMessage>> = _selectedPersona
        .flatMapLatest { persona ->
            sqlRepository.observeChatMessages(currentUserId, persona.name).map { entities ->
                entities.map { entity ->
                    RasoiChatMessage(
                        id = entity.id,
                        isUser = entity.isUser,
                        text = entity.text,
                        timestampMillis = entity.timestampMillis
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val savedDocuments: StateFlow<List<AnalyzedDocumentEntity>> = sqlRepository
        .observeAnalyzedDocuments(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val cachedDishCount: StateFlow<Int> = sqlRepository
        .observeCachedDishCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    private val _chatState = MutableStateFlow<RasoiChatUiState>(RasoiChatUiState.Idle)
    val chatState: StateFlow<RasoiChatUiState> = _chatState.asStateFlow()

    private val _dishDraftState = MutableStateFlow<DishDraftUiState>(DishDraftUiState.Idle)
    val dishDraftState: StateFlow<DishDraftUiState> = _dishDraftState.asStateFlow()

    private val _smartMatchState = MutableStateFlow<SmartMatchUiState>(SmartMatchUiState.Idle)
    val smartMatchState: StateFlow<SmartMatchUiState> = _smartMatchState.asStateFlow()

    private val _documentState = MutableStateFlow<DocumentAnalysisUiState>(DocumentAnalysisUiState.Idle)
    val documentState: StateFlow<DocumentAnalysisUiState> = _documentState.asStateFlow()

    private val _imageStudioState = MutableStateFlow<AiImageStudioUiState>(AiImageStudioUiState.Idle)
    val imageStudioState: StateFlow<AiImageStudioUiState> = _imageStudioState.asStateFlow()

    private val _mapInsightState = MutableStateFlow<PuneMapInsightUiState>(PuneMapInsightUiState.Idle)
    val mapInsightState: StateFlow<PuneMapInsightUiState> = _mapInsightState.asStateFlow()

    private var activeDocumentPayload: AttachedDocumentPayload? = null

    private val dishDraftSchema: Schema = Schema.obj(
        properties = mapOf(
            "dishName" to Schema.string(description = "Authentic Indian home-style dish title"),
            "homeStyleStory" to Schema.string(description = "Warm 1-2 sentence ingredient and kitchen story"),
            "category" to Schema.string(description = "Short category like Thali, Bowl, Tiffin, Curry, or Snacks"),
            "dietaryTag" to Schema.enumeration(
                values = DietaryTag.entries.map { it.name },
                description = "Primary dietary seal matching the dish"
            ),
            "spiceLevel" to Schema.enumeration(
                values = SpiceLevel.entries.map { it.name },
                description = "Dish spice level"
            ),
            "suggestedPriceRupees" to Schema.integer(description = "Fair counter-parity price in whole INR rupees (80 to 650)"),
            "estimatedCogsRupees" to Schema.integer(description = "Estimated ingredient cost in whole INR rupees"),
            "netWeightGrams" to Schema.integer(description = "Verified portion net weight in grams (200 to 900)"),
            "caloriesKcal" to Schema.integer(description = "Estimated calories per serving"),
            "proteinGrams" to Schema.integer(description = "Estimated protein in grams"),
            "oilLevel" to Schema.string(description = "Short oil label such as Zero Oil, Low Oil, or Cold-Pressed Mustard"),
            "glycemicNote" to Schema.string(description = "Short GI note such as Low GI, Balanced GI, or High Fiber"),
            "allergens" to Schema.string(description = "Comma-separated allergens or None")
        )
    )

    private val smartMatchSchema: Schema = Schema.obj(
        properties = mapOf(
            "querySummary" to Schema.string(description = "1-sentence summary of what the customer is looking for"),
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dishId" to Schema.string(description = "Exact dishId from the provided live menu list"),
                        "dishName" to Schema.string(description = "Exact dish name"),
                        "kitchenName" to Schema.string(description = "Kitchen name"),
                        "matchScore" to Schema.integer(description = "Semantic similarity score from 60 to 99"),
                        "reason" to Schema.string(description = "Concise 1-sentence reason why this dish fits the query or photo"),
                        "highlightBadge" to Schema.string(description = "Short 2-3 word badge like High Protein or Pure Veg")
                    )
                ),
                description = "Top 1 to 5 semantically matched dishes ordered by matchScore descending"
            )
        )
    )

    private val documentAnalysisSchema: Schema = Schema.obj(
        properties = mapOf(
            "documentType" to Schema.string(description = "Detected document category, e.g. FSSAI Certificate, GST Invoice, Menu Sheet, Supplier Bill, or General Document"),
            "summary" to Schema.string(description = "Clear 2-4 sentence executive summary grounded strictly in the uploaded file"),
            "extractedHighlights" to Schema.array(
                items = Schema.string(description = "Key structured fact, number, license ID, date, price, or menu item extracted from the file")
            ),
            "actionItems" to Schema.array(
                items = Schema.string(description = "Practical next step or compliance check for the ApniRasoi user")
            )
        )
    )

    private fun createChatModel(persona: AiPersona, modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(persona.systemPrompt) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createStructuredModel(
        systemText: String,
        schema: Schema,
        modelName: String,
        level: ThinkingLevel
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemText) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryDraftModel by lazy {
        createStructuredModel(
            systemText = "You are a culinary nutritionist and home-kitchen menu coach for ApniRasoi home chefs in Pune, India. " +
                "Generate realistic counter-price-parity Indian dish listings with accurate estimated macros, portion weight, COGS, oil level, and warm copy.",
            schema = dishDraftSchema,
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW
        )
    }

    private val fallbackDraftModel by lazy {
        createStructuredModel(
            systemText = "You are a culinary nutritionist and home-kitchen menu coach for ApniRasoi home chefs in Pune, India.",
            schema = dishDraftSchema,
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL
        )
    }

    private val primarySmartMatchModel by lazy {
        createStructuredModel(
            systemText = "You are ApniRasoi's semantic and multimodal food discovery ranker for Pune home kitchens. " +
                "Rank only dishes present in the provided live menu catalog using exact dishId values. " +
                "Match by craving, dietary need, budget, nutrition, and any attached dish photo.",
            schema = smartMatchSchema,
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW
        )
    }

    private val fallbackSmartMatchModel by lazy {
        createStructuredModel(
            systemText = "You are ApniRasoi's semantic food discovery ranker. Return exact dishId values from the catalog.",
            schema = smartMatchSchema,
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL
        )
    }

    private val primaryDocModel by lazy {
        createStructuredModel(
            systemText = "You are ApniRasoi's document and compliance analyst. Carefully read the attached PDF, spreadsheet, " +
                "document, invoice, FSSAI certificate, or image. Extract accurate figures, dates, license numbers, and concise insights strictly from the document.",
            schema = documentAnalysisSchema,
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW
        )
    }

    private val fallbackDocModel by lazy {
        createStructuredModel(
            systemText = "You are ApniRasoi's document analyst. Summarize and extract key facts accurately from the file.",
            schema = documentAnalysisSchema,
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL
        )
    }

    private val primaryDocQaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            systemInstruction = content {
                text("Answer the user's question strictly using the attached ApniRasoi document. Be concise and cite specific figures or lines from the document.")
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackDocQaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            systemInstruction = content {
                text("Answer the user's question strictly using the attached document.")
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    // Image creation & editing model — NEVER set ThinkingLevel.LOW on gemini-nano-banana-2.1!
    private val imageStudioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    // Grounded Google Maps / Pune Locality Intelligence model with Google Search grounding tool
    private val primaryMapsGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are ApniRasoi's Pune Locality & Maps Delivery Advisor. " +
                        "Provide practical, accurate geographic, neighborhood, landmark, traffic corridor, and food-zone insights for Pune & Pimpri-Chinchwad (PIN 411xxx/412xxx). " +
                        "Connect recommendations to the live Pune home kitchens provided."
                )
            },
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackMapsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are ApniRasoi's Pune Locality & Maps Delivery Advisor for Pune & PCMC. " +
                        "Give practical Pune neighborhood, route, and kitchen zone insights."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    fun selectPersona(persona: AiPersona) {
        _selectedPersona.value = persona
        _chatState.value = RasoiChatUiState.Idle
    }

    fun syncMenuToLocalSql(menuItems: List<DailyMenuItem>) {
        if (menuItems.isEmpty()) return
        viewModelScope.launch {
            runCatching { sqlRepository.syncMenuToLocalSql(menuItems) }
                .onFailure { Log.w(TAG, "Local SQL menu sync skipped", it) }
        }
    }

    fun queryLocalSqlDishes(
        query: String,
        maxPriceRupees: Int,
        minProteinGrams: Int
    ): Flow<List<CachedDishIndexEntity>> =
        sqlRepository.queryCachedDishes(query.trim(), maxPriceRupees, minProteinGrams)

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // 1. MULTI-TURN STREAMING GEMINI CHATBOT (PERSISTED IN ROOM SQLITE)
    fun sendConciergePrompt(
        userPrompt: String,
        kitchens: List<KitchenPartner>,
        menuItems: List<DailyMenuItem>
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return
        val persona = _selectedPersona.value
        val existingHistory = messages.value

        val userMsgId = "u_${System.currentTimeMillis()}"
        viewModelScope.launch {
            sqlRepository.saveChatMessage(
                id = userMsgId,
                userId = currentUserId,
                persona = persona.name,
                isUser = true,
                text = trimmed
            )

            val historyContent = existingHistory.takeLast(16).map { msg ->
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            }
            val menuContext = buildMenuContext(kitchens, menuItems)
            val groundedPrompt = if (historyContent.isEmpty() && menuContext.isNotBlank()) {
                "Live ApniRasoi Pune Catalog:\n$menuContext\n\nUser Message: $trimmed"
            } else {
                trimmed
            }

            _chatState.value = RasoiChatUiState.Loading
            try {
                val primaryModel = createChatModel(persona, PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
                val fallbackModel = createChatModel(persona, FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)

                val replyText = runWithFallback(
                    primary = primaryModel,
                    fallback = fallbackModel
                ) { model ->
                    _chatState.value = RasoiChatUiState.Loading
                    val chat = model.startChat(history = historyContent)
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(groundedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _chatState.value = RasoiChatUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    sqlRepository.saveChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        userId = currentUserId,
                        persona = persona.name,
                        isUser = false,
                        text = replyText.trim()
                    )
                    _chatState.value = RasoiChatUiState.Idle
                } else {
                    _chatState.value = RasoiChatUiState.Error("Rasoi AI returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat streaming timed out after fallback", e)
                _chatState.value = RasoiChatUiState.Error("Request timed out. Please try again in a moment.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatState.value = RasoiChatUiState.Error(e.localizedMessage ?: "Failed to reach Rasoi AI.")
            }
        }
    }

    fun clearChat() {
        val persona = _selectedPersona.value
        viewModelScope.launch {
            sqlRepository.clearChat(currentUserId, persona.name)
            _chatState.value = RasoiChatUiState.Idle
        }
    }

    // 2. SMART SEMANTIC & MULTIMODAL DISH SEARCH & MATCH
    fun runSmartSearchAndMatch(
        query: String,
        referencePhoto: Bitmap?,
        kitchens: List<KitchenPartner>,
        menuItems: List<DailyMenuItem>
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() && referencePhoto == null) return
        if (menuItems.isEmpty()) {
            _smartMatchState.value = SmartMatchUiState.Error("No live Pune dishes available to match yet.")
            return
        }

        val catalogLines = menuItems.take(30).joinToString("\n") { item ->
            val rupees = item.effectivePriceCents / 100L
            "dishId=${item.id} | name=${item.name} | kitchen=${item.kitchenName} | " +
                "price=₹$rupees | category=${item.category} | diet=${item.dietaryEnum.label} | " +
                "style=${item.regionalStyleEnum.label} | spice=${item.spiceEnum.label} | " +
                "kcal=${item.caloriesKcal} | protein=${item.proteinGrams}g | oil=${item.oilLevel} | " +
                "inStock=${item.inStock} | story=${item.description.take(90)}"
        }

        val promptText = buildString {
            appendLine("Live ApniRasoi Pune Menu Catalog:")
            appendLine(catalogLines)
            appendLine()
            if (trimmed.isNotBlank()) {
                appendLine("Customer Natural-Language Request: \"$trimmed\"")
            }
            if (referencePhoto != null) {
                appendLine("A food/craving photo is also attached. Match visually and semantically to the closest dishes in our catalog.")
            }
            appendLine("Return the top 1 to 5 best matching dishes using exact dishId values from the catalog above.")
        }

        val requestContent = content {
            if (referencePhoto != null) {
                image(scaleBitmapIfNeeded(referencePhoto, 1024))
            }
            text(promptText)
        }

        viewModelScope.launch {
            _smartMatchState.value = SmartMatchUiState.Loading
            try {
                val jsonString = runWithFallback(
                    primary = primarySmartMatchModel,
                    fallback = fallbackSmartMatchModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(requestContent).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _smartMatchState.value = SmartMatchUiState.Error("Smart Match returned an empty response.")
                    return@launch
                }

                val root = JSONObject(jsonString)
                val summary = root.optString("querySummary", "Top Pune matches for your craving")
                val arr = root.optJSONArray("matches") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val dishId = obj.optString("dishId")
                        val matchedDish = menuItems.firstOrNull { it.id == dishId }
                            ?: menuItems.firstOrNull { it.name.equals(obj.optString("dishName"), ignoreCase = true) }
                        add(
                            SmartMatchItem(
                                dishId = matchedDish?.id ?: dishId,
                                dishName = matchedDish?.name ?: obj.optString("dishName", "Dish"),
                                kitchenName = matchedDish?.kitchenName ?: obj.optString("kitchenName", "ApniRasoi Kitchen"),
                                matchScore = obj.optInt("matchScore", 88).coerceIn(50, 99),
                                reason = obj.optString("reason", "Strong match for your preferences."),
                                highlightBadge = obj.optString("highlightBadge", "Top Match")
                            )
                        )
                    }
                }.sortedByDescending { it.matchScore }

                if (items.isEmpty()) {
                    _smartMatchState.value = SmartMatchUiState.Error("No close menu matches found. Try broadening your craving.")
                } else {
                    _smartMatchState.value = SmartMatchUiState.Success(
                        SmartMatchResponse(querySummary = summary, matches = items)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart match timed out", e)
                _smartMatchState.value = SmartMatchUiState.Error("Smart Search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart match failed", e)
                _smartMatchState.value = SmartMatchUiState.Error(e.localizedMessage ?: "Smart search failed.")
            }
        }
    }

    // 3. ANALYZE DOCUMENTS & FILES (PDF, DOCX, XLSX, PPTX, CSV, TXT, IMAGES)
    fun analyzeDocumentUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _documentState.value = DocumentAnalysisUiState.Loading
            try {
                val payload = withContext(Dispatchers.IO) {
                    readDocumentPayload(context, uri)
                }
                if (payload.sizeBytes > MAX_DOCUMENT_BYTES) {
                    _documentState.value = DocumentAnalysisUiState.Error(
                        "File exceeds the 20 MB inline limit (${payload.sizeBytes / (1024 * 1024)} MB). Please pick a smaller file."
                    )
                    return@launch
                }
                activeDocumentPayload = payload

                val requestContent = buildDocumentContent(
                    payload = payload,
                    instruction = "Analyze this uploaded file (${payload.fileName}, ${payload.mimeType}) for an ApniRasoi Pune user. " +
                        "Identify document type, summarize key points, extract all important fields/numbers/items, and list practical action items."
                )

                val jsonString = runWithFallback(
                    primary = primaryDocModel,
                    fallback = fallbackDocModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(requestContent).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _documentState.value = DocumentAnalysisUiState.Error("Document analyzer returned an empty response.")
                    return@launch
                }

                val root = JSONObject(jsonString)
                val highlights = root.optJSONArray("extractedHighlights").toStringList()
                val actions = root.optJSONArray("actionItems").toStringList()
                val docId = "doc_${System.currentTimeMillis()}"
                val result = DocumentAnalysisResult(
                    id = docId,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    fileSizeBytes = payload.sizeBytes,
                    documentType = root.optString("documentType", "Uploaded Document").ifBlank { "Uploaded Document" },
                    summary = root.optString("summary", "Document analyzed successfully."),
                    extractedHighlights = highlights,
                    actionItems = actions
                )

                // Save summary in Room SQLite for instant offline recall
                sqlRepository.saveAnalyzedDocument(
                    AnalyzedDocumentEntity(
                        id = docId,
                        userId = currentUserId,
                        fileName = result.fileName,
                        mimeType = result.mimeType,
                        fileSizeBytes = result.fileSizeBytes,
                        documentType = result.documentType,
                        summary = result.summary,
                        extractedHighlights = highlights.joinToString("\n"),
                        actionItems = actions.joinToString("\n")
                    )
                )

                _documentState.value = DocumentAnalysisUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document analysis timed out", e)
                _documentState.value = DocumentAnalysisUiState.Error("Document analysis timed out. Try a smaller file or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _documentState.value = DocumentAnalysisUiState.Error(e.localizedMessage ?: "Failed to analyze document.")
            }
        }
    }

    fun askFollowUpOnDocument(question: String) {
        val trimmed = question.trim()
        val currentState = _documentState.value as? DocumentAnalysisUiState.Success ?: return
        val payload = activeDocumentPayload
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _documentState.value = currentState.copy(isAnsweringFollowUp = true)
            try {
                val requestContent = if (payload != null) {
                    buildDocumentContent(
                        payload = payload,
                        instruction = "Answer this question based strictly on the uploaded file (${payload.fileName}): $trimmed"
                    )
                } else {
                    content {
                        text(
                            "Document Summary (${currentState.result.fileName}):\n" +
                                "${currentState.result.summary}\n" +
                                "Highlights:\n${currentState.result.extractedHighlights.joinToString("\n")}\n\n" +
                                "Question: $trimmed"
                        )
                    }
                }

                val answer = runWithFallback(
                    primary = primaryDocQaModel,
                    fallback = fallbackDocQaModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(requestContent).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString().trim()
                }

                _documentState.value = DocumentAnalysisUiState.Success(
                    result = currentState.result.copy(
                        followUpAnswer = answer.ifBlank { "No matching information was found in this document." }
                    ),
                    isAnsweringFollowUp = false
                )
            } catch (e: TimeoutCancellationException) {
                _documentState.value = DocumentAnalysisUiState.Error("Follow-up question timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document Q&A failed", e)
                _documentState.value = DocumentAnalysisUiState.Error(e.localizedMessage ?: "Follow-up analysis failed.")
            }
        }
    }

    fun loadSavedDocument(entity: AnalyzedDocumentEntity) {
        activeDocumentPayload = null
        _documentState.value = DocumentAnalysisUiState.Success(
            DocumentAnalysisResult(
                id = entity.id,
                fileName = entity.fileName,
                mimeType = entity.mimeType,
                fileSizeBytes = entity.fileSizeBytes,
                documentType = entity.documentType,
                summary = entity.summary,
                extractedHighlights = entity.extractedHighlights.split("\n").filter { it.isNotBlank() },
                actionItems = entity.actionItems.split("\n").filter { it.isNotBlank() }
            )
        )
    }

    fun deleteSavedDocument(docId: String) {
        viewModelScope.launch {
            sqlRepository.deleteAnalyzedDocument(docId)
        }
    }

    // 4. CREATE & EDIT IMAGES WITH GEMINI-NANO-BANANA-2.1 (FIREBASE AI LOGIC)
    fun generateOrEditDishImage(
        prompt: String,
        sourceBitmap: Bitmap? = null
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val styledPrompt = if (sourceBitmap == null) {
            "Appetizing editorial overhead Indian home-cooked food photography for ApniRasoi Pune: $trimmed. " +
                "Warm natural morning kitchen lighting, brass or stainless steel thali presentation, authentic textures, zero text watermark."
        } else {
            "Edit this Indian dish photo according to the instruction while preserving authentic home-cooked realism and zero text watermark: $trimmed"
        }

        viewModelScope.launch {
            _imageStudioState.value = AiImageStudioUiState.Loading
            try {
                val generatedBitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = if (sourceBitmap != null) {
                        val prepared = withContext(Dispatchers.Default) {
                            scaleBitmapIfNeeded(sourceBitmap, 1024)
                        }
                        imageStudioModel.generateContent(
                            content {
                                image(prepared)
                                text(styledPrompt)
                            }
                        )
                    } else {
                        imageStudioModel.generateContent(styledPrompt)
                    }

                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }

                if (generatedBitmap != null) {
                    _imageStudioState.value = AiImageStudioUiState.Success(
                        bitmap = generatedBitmap,
                        promptUsed = trimmed,
                        wasEdit = sourceBitmap != null
                    )
                } else {
                    _imageStudioState.value = AiImageStudioUiState.Error(
                        "No image was returned by gemini-nano-banana-2.1. Try refining your description."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageStudioState.value = AiImageStudioUiState.Error("Image generation timed out after 60 seconds. Please retry.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _imageStudioState.value = AiImageStudioUiState.Error(
                    "Image generation quota exceeded or Blaze billing plan is required for gemini-nano-banana-2.1."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageStudioState.value = AiImageStudioUiState.Error(
                    e.localizedMessage ?: "Failed to generate image via Firebase AI Logic."
                )
            }
        }
    }

    fun clearImageStudio() {
        _imageStudioState.value = AiImageStudioUiState.Idle
    }

    // 5. PUNE GOOGLE MAPS GROUNDED LOCALITY ADVISOR
    fun askPuneMapsAdvisor(
        localityQuery: String,
        selectedArea: String,
        kitchens: List<KitchenPartner>
    ) {
        val trimmed = localityQuery.trim()
        if (trimmed.isEmpty()) return

        val kitchenSummary = kitchens.take(8).joinToString("\n") { k ->
            "- ${k.name} (${k.cuisine}, ${k.city}, ${k.address.ifBlank { "Pune" }}, Prep: ${k.prepTimeMinutes}m, Rating: ${String.format("%.1f", k.rating)})"
        }

        val fullPrompt = buildString {
            appendLine("Selected Pune Zone: $selectedArea")
            if (kitchenSummary.isNotBlank()) {
                appendLine("Live ApniRasoi Pune Kitchens:")
                appendLine(kitchenSummary)
            }
            appendLine()
            appendLine("User Location / Maps Question: $trimmed")
            appendLine("Give grounded Pune neighborhood landmarks, typical road/traffic ETA notes, and which live ApniRasoi kitchens serve this area best.")
        }

        viewModelScope.launch {
            _mapInsightState.value = PuneMapInsightUiState.Loading
            try {
                var usedSearchGrounding = true
                val reply = try {
                    withTimeout(PRIMARY_TIMEOUT_MS) {
                        val response = primaryMapsGroundedModel.generateContent(fullPrompt)
                        response.text.orEmpty()
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    usedSearchGrounding = false
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        fallbackMapsModel.generateContent(fullPrompt).text.orEmpty()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Grounded search maps query fell back to standard model", e)
                    usedSearchGrounding = false
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        fallbackMapsModel.generateContent(fullPrompt).text.orEmpty()
                    }
                }

                if (reply.isNotBlank()) {
                    _mapInsightState.value = PuneMapInsightUiState.Success(
                        PuneMapInsight(
                            query = trimmed,
                            localityFocus = selectedArea,
                            answerText = reply.trim(),
                            groundedWithSearch = usedSearchGrounding
                        )
                    )
                } else {
                    _mapInsightState.value = PuneMapInsightUiState.Error("No Pune locality insight returned. Please retry.")
                }
            } catch (e: TimeoutCancellationException) {
                _mapInsightState.value = PuneMapInsightUiState.Error("Pune Maps advisor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pune Maps advisor failed", e)
                _mapInsightState.value = PuneMapInsightUiState.Error(e.localizedMessage ?: "Unable to fetch Pune locality insights.")
            }
        }
    }

    // 6. STRUCTURED JSON CHEF DISH DRAFTER (PRESERVED & ENHANCED)
    fun generateChefDishDraft(dishIdea: String, kitchenCuisine: String) {
        val trimmed = dishIdea.trim()
        if (trimmed.isEmpty()) return

        val prompt = buildString {
            append("Create a counter-price-parity ApniRasoi menu listing for this home-chef dish idea: ")
            append("\"$trimmed\". ")
            if (kitchenCuisine.isNotBlank()) {
                append("Kitchen specialty: $kitchenCuisine. ")
            }
            append("Keep pricing fair for Indian home-cooked meals and provide accurate weight and macro estimates.")
        }

        viewModelScope.launch {
            _dishDraftState.value = DishDraftUiState.Loading
            try {
                val jsonString = runWithFallback(
                    primary = primaryDraftModel,
                    fallback = fallbackDraftModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _dishDraftState.value = DishDraftUiState.Error("Model returned empty dish blueprint.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val price = json.optInt("suggestedPriceRupees", 179).coerceIn(50, 1500)
                val cogs = json.optInt("estimatedCogsRupees", (price * 34) / 100).coerceIn(10, price)
                val draft = AiDishDraft(
                    dishName = json.getString("dishName"),
                    homeStyleStory = json.getString("homeStyleStory"),
                    category = json.optString("category", "Thali").ifBlank { "Thali" },
                    dietaryTag = DietaryTag.fromRaw(json.optString("dietaryTag", DietaryTag.PURE_VEG.name)),
                    spiceLevel = SpiceLevel.fromRaw(json.optString("spiceLevel", SpiceLevel.MEDIUM.name)),
                    suggestedPriceRupees = price,
                    estimatedCogsRupees = cogs,
                    netWeightGrams = json.optInt("netWeightGrams", 450).coerceIn(100, 2000),
                    caloriesKcal = json.optInt("caloriesKcal", 420).coerceIn(80, 1800),
                    proteinGrams = json.optInt("proteinGrams", 18).coerceIn(2, 120),
                    oilLevel = json.optString("oilLevel", "Low Oil").ifBlank { "Low Oil" },
                    glycemicNote = json.optString("glycemicNote", "Low GI").ifBlank { "Low GI" },
                    allergens = json.optString("allergens", "None").ifBlank { "None" }
                )
                _dishDraftState.value = DishDraftUiState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Dish draft timed out after fallback", e)
                _dishDraftState.value = DishDraftUiState.Error("Dish generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate chef dish draft", e)
                _dishDraftState.value = DishDraftUiState.Error(e.localizedMessage ?: "Failed to generate dish blueprint.")
            }
        }
    }

    fun clearDishDraft() {
        _dishDraftState.value = DishDraftUiState.Idle
    }

    private fun buildDocumentContent(payload: AttachedDocumentPayload, instruction: String): Content {
        return content {
            val bytes = payload.rawBytes
            when {
                payload.extractedText != null -> {
                    text("Document Name: ${payload.fileName}\nMIME: ${payload.mimeType}\n\nExtracted File Content:\n${payload.extractedText.take(28_000)}\n\nTask: $instruction")
                }
                bytes != null && payload.mimeType.startsWith("image/") -> {
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) {
                        image(scaleBitmapIfNeeded(decoded, 1280))
                    } else {
                        inlineData(bytes, payload.mimeType)
                    }
                    text(instruction)
                }
                bytes != null -> {
                    inlineData(bytes, payload.mimeType)
                    text(instruction)
                }
                else -> text(instruction)
            }
        }
    }

    private fun readDocumentPayload(context: Context, uri: Uri): AttachedDocumentPayload {
        val resolver = context.contentResolver
        var fileName = "document"
        var fileSize = 0L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) fileName = cursor.getString(nameIndex) ?: fileName
                if (sizeIndex >= 0) fileSize = cursor.getLong(sizeIndex)
            }
        }
        val detectedMime = resolver.getType(uri) ?: inferMimeType(fileName)
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open selected document.")
        val actualSize = if (fileSize > 0L) fileSize else bytes.size.toLong()
        if (actualSize > MAX_DOCUMENT_BYTES) {
            return AttachedDocumentPayload(fileName, detectedMime, actualSize, null, null)
        }

        val lowerName = fileName.lowercase()
        val isOfficeZip = lowerName.endsWith(".docx") || lowerName.endsWith(".xlsx") || lowerName.endsWith(".pptx") ||
            detectedMime.contains("officedocument")
        val isPlainText = detectedMime.startsWith("text/") ||
            detectedMime == "application/json" ||
            lowerName.endsWith(".csv") || lowerName.endsWith(".txt")

        return when {
            isOfficeZip -> {
                val xmlText = extractOfficeOpenXmlText(bytes)
                AttachedDocumentPayload(
                    fileName = fileName,
                    mimeType = detectedMime,
                    sizeBytes = actualSize,
                    rawBytes = null,
                    extractedText = xmlText.ifBlank { "Unable to extract text from Office archive." }
                )
            }
            isPlainText -> {
                AttachedDocumentPayload(
                    fileName = fileName,
                    mimeType = detectedMime,
                    sizeBytes = actualSize,
                    rawBytes = null,
                    extractedText = bytes.toString(Charsets.UTF_8)
                )
            }
            else -> {
                AttachedDocumentPayload(
                    fileName = fileName,
                    mimeType = detectedMime,
                    sizeBytes = actualSize,
                    rawBytes = bytes,
                    extractedText = null
                )
            }
        }
    }

    private fun extractOfficeOpenXmlText(zipBytes: ByteArray): String {
        val sb = StringBuilder()
        val xmlTagRegex = Regex("<[^>]+>")
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                val relevantXml = !entry.isDirectory && name.endsWith(".xml") && (
                    name.startsWith("word/document") ||
                        name.startsWith("word/header") ||
                        name.startsWith("word/footer") ||
                        name.startsWith("xl/sharedstrings") ||
                        name.startsWith("xl/worksheets/sheet") ||
                        name.startsWith("ppt/slides/slide")
                    )
                if (relevantXml) {
                    val xml = zis.readBytes().toString(Charsets.UTF_8)
                    val stripped = xml.replace(xmlTagRegex, " ").replace(Regex("\\s+"), " ").trim()
                    if (stripped.isNotBlank()) {
                        sb.appendLine("--- ${entry.name} ---")
                        sb.appendLine(stripped)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return sb.toString().trim()
    }

    private fun inferMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            lower.endsWith(".csv") -> "text/csv"
            lower.endsWith(".txt") -> "text/plain"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            else -> "application/octet-stream"
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private fun buildMenuContext(
        kitchens: List<KitchenPartner>,
        menuItems: List<DailyMenuItem>
    ): String {
        if (menuItems.isEmpty() && kitchens.isEmpty()) return ""
        return buildString {
            if (kitchens.isNotEmpty()) {
                appendLine("Kitchens:")
                kitchens.take(8).forEach { k ->
                    appendLine("- ${k.name} by ${k.chefName} (${k.city}, ${k.cuisine}, Pre-order: ${k.preOrderCutoff}, Rating: ${String.format("%.1f", k.rating)}, FSSAI: ${k.fssaiLicense})")
                }
            }
            if (menuItems.isNotEmpty()) {
                appendLine("Dishes:")
                menuItems.filter { it.inStock }.take(18).forEach { item ->
                    val rupees = item.effectivePriceCents / 100L
                    appendLine(
                        "- ${item.name} from ${item.kitchenName}: ₹$rupees, ${item.dietaryEnum.label}, " +
                            "${item.regionalStyleEnum.label}, ${item.verifiedWeightGrams}g, " +
                            "${item.caloriesKcal} kcal, ${item.proteinGrams}g protein, ${item.oilLevel}, ${item.glycemicNote}"
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            sqlRepository: RasoiSqlRepository,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RasoiAiViewModel(
                    sqlRepository = sqlRepository,
                    currentUserId = currentUserId
                )
            }
        }

        fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= maxDim && h <= maxDim) return bitmap
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            return Bitmap.createScaledBitmap(
                bitmap,
                (w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1),
                true
            )
        }

        fun encodeBitmapToDishPhotoBase64(bitmap: Bitmap): String {
            val scaled = scaleBitmapIfNeeded(bitmap, 720)
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, stream)
            val encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            return "data:image/jpeg;base64,$encoded"
        }
    }
}
