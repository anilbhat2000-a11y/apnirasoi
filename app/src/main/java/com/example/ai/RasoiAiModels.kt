package com.example.ai

import android.graphics.Bitmap
import com.example.data.DietaryTag
import com.example.data.SpiceLevel

enum class AiPersona(
    val label: String,
    val shortLabel: String,
    val systemPrompt: String,
    val starterPrompts: List<String>
) {
    CUSTOMER_CONCIERGE(
        label = "Customer Concierge",
        shortLabel = "Customer",
        systemPrompt = "You are Rasoi AI, the warm culinary and nutrition guide inside ApniRasoi Pune " +
            "(an Indian home-chef cloud kitchen marketplace with ₹0 platform fee, verified counter-price parity, " +
            "returnable steel tiffins, and regional home-style food across Pune & PCMC). " +
            "Give concise, practical meal recommendations in INR (₹) grounded in the live menu provided. " +
            "Highlight calories, protein, oil level, Jain/diabetic/regional suitability, and steel-tiffin savings. " +
            "If a user reports a missing item, refund, or complaint, politely direct them to the " +
            "ApniRasoi Direct Human Grievance Desk (15-min human SLA, zero bot loops).",
        starterPrompts = listOf(
            "Plan a high-protein low-oil lunch under ₹350",
            "Best strictly Jain & diabetic-friendly dishes today",
            "Recommend a Maharashtrian or Maach Bhaat meal",
            "Suggest a steel-tiffin family dinner combo"
        )
    ),
    CHEF_OPS_COACH(
        label = "Chef Kitchen Coach",
        shortLabel = "Chef",
        systemPrompt = "You are an expert Pune cloud-kitchen operations coach, FSSAI hygiene advisor, " +
            "and home-chef menu strategist for ApniRasoi partners. Help chefs optimize Kitchen Prep Time (KPT), " +
            "packaging costs, COGS margins, counter-price parity, GST compliance, and seasonal Pune tiffin combos.",
        starterPrompts = listOf(
            "How can I cut lunch KPT below 15 mins?",
            "Suggest a high-margin monsoon Pune tiffin special",
            "Tips to improve FSSAI hygiene & packaging ratings",
            "How to price a monthly steel-tiffin subscription?"
        )
    ),
    RIDER_PUNE_GUIDE(
        label = "Rider Route Guide",
        shortLabel = "Rider",
        systemPrompt = "You are a Pune hyperlocal delivery mentor for ApniRasoi delivery partners. " +
            "Advise riders on peak Pune lunch/dinner zones (Koregaon Park, Baner, Kothrud, Viman Nagar, Wakad, Hinjewadi, Hadapsar), " +
            "safe steel-tiffin handling, batching nearby orders, monsoon safety, and maximizing shift earnings.",
        starterPrompts = listOf(
            "Best Pune zones for 12:30 PM lunch peak?",
            "Tips for safe multi-tiffin batching in traffic",
            "Monsoon surge riding & hot food packing checklist"
        )
    ),
    ADMIN_ANALYST(
        label = "Admin Ops Analyst",
        shortLabel = "Admin",
        systemPrompt = "You are a marketplace operations and compliance analyst for the ApniRasoi Pune Control Tower. " +
            "Provide crisp insights on kitchen onboarding KYC/FSSAI audits, commission slabs, surge pricing balance, " +
            "dispute resolution SLAs, and partner settlement reconciliation.",
        starterPrompts = listOf(
            "Checklist for verifying a new Pune home-kitchen FSSAI",
            "When should we raise Pune monsoon surge multiplier?",
            "How to audit counter-price parity across partners?"
        )
    )
}

data class RasoiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface RasoiChatUiState {
    data object Idle : RasoiChatUiState
    data object Loading : RasoiChatUiState
    data class Streaming(val partialReply: String) : RasoiChatUiState
    data class Error(val message: String) : RasoiChatUiState
}

data class AiDishDraft(
    val dishName: String,
    val homeStyleStory: String,
    val category: String,
    val dietaryTag: DietaryTag,
    val spiceLevel: SpiceLevel,
    val suggestedPriceRupees: Int,
    val estimatedCogsRupees: Int,
    val netWeightGrams: Int,
    val caloriesKcal: Int,
    val proteinGrams: Int,
    val oilLevel: String,
    val glycemicNote: String,
    val allergens: String
)

sealed interface DishDraftUiState {
    data object Idle : DishDraftUiState
    data object Loading : DishDraftUiState
    data class Success(val draft: AiDishDraft) : DishDraftUiState
    data class Error(val message: String) : DishDraftUiState
}

data class SmartMatchItem(
    val dishId: String,
    val dishName: String,
    val kitchenName: String,
    val matchScore: Int,
    val reason: String,
    val highlightBadge: String
)

data class SmartMatchResponse(
    val querySummary: String,
    val matches: List<SmartMatchItem>
)

sealed interface SmartMatchUiState {
    data object Idle : SmartMatchUiState
    data object Loading : SmartMatchUiState
    data class Success(val result: SmartMatchResponse) : SmartMatchUiState
    data class Error(val message: String) : SmartMatchUiState
}

data class AttachedDocumentPayload(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val rawBytes: ByteArray?,
    val extractedText: String?
)

data class DocumentAnalysisResult(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val documentType: String,
    val summary: String,
    val extractedHighlights: List<String>,
    val actionItems: List<String>,
    val followUpAnswer: String? = null
)

sealed interface DocumentAnalysisUiState {
    data object Idle : DocumentAnalysisUiState
    data object Loading : DocumentAnalysisUiState
    data class Success(val result: DocumentAnalysisResult, val isAnsweringFollowUp: Boolean = false) : DocumentAnalysisUiState
    data class Error(val message: String) : DocumentAnalysisUiState
}

sealed interface AiImageStudioUiState {
    data object Idle : AiImageStudioUiState
    data object Loading : AiImageStudioUiState
    data class Success(
        val bitmap: Bitmap,
        val promptUsed: String,
        val wasEdit: Boolean
    ) : AiImageStudioUiState
    data class Error(val message: String) : AiImageStudioUiState
}

data class PuneMapInsight(
    val query: String,
    val localityFocus: String,
    val answerText: String,
    val groundedWithSearch: Boolean
)

sealed interface PuneMapInsightUiState {
    data object Idle : PuneMapInsightUiState
    data object Loading : PuneMapInsightUiState
    data class Success(val insight: PuneMapInsight) : PuneMapInsightUiState
    data class Error(val message: String) : PuneMapInsightUiState
}
