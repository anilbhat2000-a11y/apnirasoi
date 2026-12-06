package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiImageStudioUiState
import com.example.ai.DocumentAnalysisUiState
import com.example.ai.SmartMatchUiState
import com.example.data.DailyMenuItem
import com.example.data.KitchenPartner
import com.example.data.local.AnalyzedDocumentEntity
import com.example.data.local.CachedDishIndexEntity
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun SmartMatchAndSqlTab(
    kitchens: List<KitchenPartner>,
    menuItems: List<DailyMenuItem>,
    smartMatchState: SmartMatchUiState,
    cachedDishCount: Int,
    queryLocalSqlDishes: (query: String, maxPriceRupees: Int, minProteinGrams: Int) -> Flow<List<CachedDishIndexEntity>>,
    onRunSmartMatch: (query: String, photo: Bitmap?) -> Unit,
    onAddDishToCart: (DailyMenuItem) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sqlSearchText by remember { mutableStateOf("") }
    var sqlMaxPrice by remember { mutableIntStateOf(450) }
    var sqlMinProtein by remember { mutableIntStateOf(0) }

    val sqlDishesFlow = remember(sqlSearchText, sqlMaxPrice, sqlMinProtein) {
        queryLocalSqlDishes(sqlSearchText, sqlMaxPrice, sqlMinProtein)
    }
    val sqlDishes by sqlDishesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                attachedBitmap = bmp
            }
        }
    }

    val sampleCravings = remember {
        listOf(
            "High-protein low-oil lunch under ₹250",
            "Comforting homely dal khichdi for light dinner",
            "Strictly Jain thali with steel tiffin",
            "Spicy authentic regional meal"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Describe your craving or upload a food photo — Gemini ranks live Pune dishes by semantic & visual match.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sampleCravings) { prompt ->
                AssistChip(
                    onClick = {
                        query = prompt
                        onRunSmartMatch(prompt, attachedBitmap)
                    },
                    label = { Text(prompt, maxLines = 1) }
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Craving, diet goal, or budget") },
            placeholder = { Text("e.g., high-protein diabetic lunch under ₹250") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_match_query_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("smart_match_pick_photo_button")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (attachedBitmap == null) "Match Photo" else "Change Photo", maxLines = 1)
            }

            Button(
                onClick = { onRunSmartMatch(query, attachedBitmap) },
                enabled = smartMatchState !is SmartMatchUiState.Loading && (query.isNotBlank() || attachedBitmap != null),
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("smart_match_run_button")
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Smart Match")
            }
        }

        attachedBitmap?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Reference food photo for smart match",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "Photo attached for visual + semantic matching",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = { attachedBitmap = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove attached photo")
                    }
                }
            }
        }

        when (smartMatchState) {
            SmartMatchUiState.Idle -> {}
            SmartMatchUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = EmberSaffron)
                    Text("Scoring ${menuItems.size} live Pune dishes semantically...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is SmartMatchUiState.Error -> ErrorBannerCard(message = smartMatchState.message)
            is SmartMatchUiState.Success -> {
                Text(
                    text = smartMatchState.result.querySummary,
                    style = MaterialTheme.typography.labelLarge,
                    color = HerbEmerald,
                    fontWeight = FontWeight.SemiBold
                )
                smartMatchState.result.matches.forEach { match ->
                    val liveDish = menuItems.firstOrNull { it.id == match.dishId }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(match.dishName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = match.kitchenName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(text = "${match.matchScore}% MATCH", accent = HerbEmerald)
                            }
                            Text(match.reason, style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = match.highlightBadge.uppercase(), accent = CobaltDispatch)
                                if (liveDish != null) {
                                    Button(
                                        onClick = { onAddDishToCart(liveDish) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("smart_match_add_${liveDish.id}")
                                    ) {
                                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add ₹${liveDish.effectivePriceCents / 100L}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // On-Device Room SQLite Fast Menu Index
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                        Text("Room SQLite Fast Index", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    StatusPill(text = "$cachedDishCount ROWS SYNCED", accent = CobaltDispatch)
                }

                OutlinedTextField(
                    value = sqlSearchText,
                    onValueChange = { sqlSearchText = it },
                    placeholder = { Text("Instant SQL filter (dish, kitchen, diet)...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sql_index_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = sqlMaxPrice == 200,
                            onClick = { sqlMaxPrice = if (sqlMaxPrice == 200) 9999 else 200 },
                            label = { Text("SQL <= ₹200") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = sqlMaxPrice == 350,
                            onClick = { sqlMaxPrice = if (sqlMaxPrice == 350) 9999 else 350 },
                            label = { Text("SQL <= ₹350") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = sqlMinProtein == 20,
                            onClick = { sqlMinProtein = if (sqlMinProtein == 20) 0 else 20 },
                            label = { Text("Protein >= 20g") }
                        )
                    }
                }

                if (sqlDishes.isEmpty()) {
                    Text(
                        text = "No matching rows in local SQLite cache for current filter.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sqlDishes.take(5).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${row.kitchenName} • ${row.dietaryTag} • ${row.proteinGrams}g protein",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "₹${row.priceRupees}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmberSaffron
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentAnalyzerTab(
    documentState: DocumentAnalysisUiState,
    savedDocuments: List<AnalyzedDocumentEntity>,
    onPickDocumentUri: (android.net.Uri) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onLoadSavedDocument: (AnalyzedDocumentEntity) -> Unit,
    onDeleteSavedDocument: (String) -> Unit
) {
    var followUpInput by remember { mutableStateOf("") }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickDocumentUri(uri)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Upload a PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, or certificate photo (FSSAI, GST invoice, supplier bill, or menu sheet) under 20 MB.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                documentPickerLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "text/plain",
                        "text/csv",
                        "image/*"
                    )
                )
            },
            enabled = documentState !is DocumentAnalysisUiState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("doc_analyzer_upload_button")
        ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Upload PDF, Word, Excel, PPT or Photo")
        }

        when (documentState) {
            DocumentAnalysisUiState.Idle -> {}
            DocumentAnalysisUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CobaltDispatch)
                    Text("Reading document & extracting structured insights...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is DocumentAnalysisUiState.Error -> ErrorBannerCard(message = documentState.message)
            is DocumentAnalysisUiState.Success -> {
                val res = documentState.result
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                                Text(res.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill(text = res.documentType.uppercase(), accent = HerbEmerald)
                        }

                        Text(res.summary, style = MaterialTheme.typography.bodySmall)

                        if (res.extractedHighlights.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Extracted Key Data", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            res.extractedHighlights.forEach { fact ->
                                Text("• $fact", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (res.actionItems.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Recommended Actions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = EmberSaffron)
                            res.actionItems.forEach { step ->
                                Text("→ $step", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        res.followUpAnswer?.let { answer ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Document Q&A Answer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HerbEmerald)
                                    Text(answer, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = followUpInput,
                                onValueChange = { followUpInput = it },
                                placeholder = { Text("Ask a question about this file...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("doc_analyzer_followup_input")
                            )
                            Button(
                                onClick = {
                                    if (followUpInput.isNotBlank()) {
                                        onAskFollowUp(followUpInput)
                                        followUpInput = ""
                                    }
                                },
                                enabled = !documentState.isAnsweringFollowUp && followUpInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                modifier = Modifier.testTag("doc_analyzer_followup_send")
                            ) {
                                if (documentState.isAnsweringFollowUp) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask document question", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (savedDocuments.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Saved Document Analyses (Room SQLite)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            savedDocuments.take(5).forEach { saved ->
                Surface(
                    onClick = { onLoadSavedDocument(saved) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.fileName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${saved.documentType} • ${saved.summary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteSavedDocument(saved.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete saved document")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImageStudioTab(
    kitchens: List<KitchenPartner>,
    imageStudioState: AiImageStudioUiState,
    onGenerateOrEditImage: (prompt: String, sourceBitmap: Bitmap?) -> Unit,
    onPublishGeneratedDishPhoto: ((KitchenPartner, String, Bitmap) -> Unit)? = null
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var sourcePhoto by remember { mutableStateOf<Bitmap?>(null) }

    val editPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                sourcePhoto = bmp
            }
        }
    }

    val samplePrompts = remember {
        listOf(
            "Authentic Pune Puran Poli & Katachi Amti in brass thali",
            "Steaming Dal Tadka, Jeera Rice & 3 Phulkas in steel tiffin",
            "Jain Paneer Bhurji & Jowar Bhakri with green chutney",
            "Make lighting warmer, garnish with fresh coriander & brass bowl"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Create appetizing Indian home-cooked dish visuals from text or upload an existing photo to enhance and restyle with Gemini.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(samplePrompts) { p ->
                AssistChip(
                    onClick = { prompt = p },
                    label = { Text(p, maxLines = 1) }
                )
            }
        }

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text(if (sourcePhoto == null) "Describe dish or banner visual" else "Describe photo edit instructions") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("image_studio_prompt_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    editPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("image_studio_pick_source_button")
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (sourcePhoto == null) "Pick Photo to Edit" else "Replace Source", maxLines = 1)
            }

            Button(
                onClick = { onGenerateOrEditImage(prompt, sourcePhoto) },
                enabled = imageStudioState !is AiImageStudioUiState.Loading && prompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("image_studio_generate_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (sourcePhoto == null) "Create Image" else "Edit Image")
            }
        }

        sourcePhoto?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Source photo selected for AI editing",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column {
                            Text("Edit Mode Active", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Your prompt will edit this dish photo", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = { sourcePhoto = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear source photo")
                    }
                }
            }
        }

        when (imageStudioState) {
            AiImageStudioUiState.Idle -> {}
            AiImageStudioUiState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = EmberSaffron)
                        Text(
                            text = "Synthesizing high-resolution food visual (typically 30–60s)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is AiImageStudioUiState.Error -> {
                ErrorBannerCard(message = imageStudioState.message)
            }
            is AiImageStudioUiState.Success -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, HerbEmerald.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (imageStudioState.wasEdit) "Edited Dish Photo" else "Generated Dish Visual",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(text = "NANO BANANA 2.1", accent = HerbEmerald)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                bitmap = imageStudioState.bitmap.asImageBitmap(),
                                contentDescription = "AI generated ApniRasoi dish visual",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val targetKitchen = kitchens.firstOrNull()
                        if (targetKitchen != null && onPublishGeneratedDishPhoto != null) {
                            Button(
                                onClick = {
                                    onPublishGeneratedDishPhoto(
                                        targetKitchen,
                                        imageStudioState.promptUsed,
                                        imageStudioState.bitmap
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("image_studio_publish_dish_button")
                            ) {
                                Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Publish Special with This Photo to ${targetKitchen.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
