package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DoubtMessageEntity
import com.example.data.model.AiQuotaConfig
import com.example.data.model.AiUiState
import com.example.data.model.ExplanationDepth
import com.example.ui.components.FormattedAcademicText
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

@Composable
fun DoubtSolverScreen(
    messages: List<DoubtMessageEntity>,
    doubtState: AiUiState<String>,
    isOnline: Boolean,
    doubtsUsedToday: Int,
    maxDailyAiDoubts: Int = AiQuotaConfig.MAX_DAILY_AI_DOUBTS,
    maxRequestChars: Int = AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT,
    aiEnabled: Boolean = true,
    prefillSubject: String?,
    prefillQuestion: String?,
    onClearPrefill: () -> Unit,
    onAskDoubt: (String, String, Bitmap?, ExplanationDepth) -> Unit,
    onRetryLastDoubt: () -> Unit = {},
    onNewConversation: () -> Unit = {},
    onClearHistory: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var copiedMsgId by remember { mutableStateOf<Long?>(null) }
    var selectedSubject by remember { mutableStateOf("Biology") }
    var selectedDepth by remember { mutableStateOf(ExplanationDepth.STANDARD) }
    var questionInput by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(prefillSubject, prefillQuestion) {
        if (!prefillSubject.isNullOrBlank()) {
            selectedSubject = prefillSubject
        }
        if (!prefillQuestion.isNullOrBlank()) {
            questionInput = prefillQuestion.take(maxRequestChars)
            onClearPrefill()
        }
    }

    LaunchedEffect(messages.size, doubtState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedBitmap = decodeScaledBitmap(context, uri, maxDim = 1024)
        }
    }

    val isBusy = doubtState is AiUiState.Loading || doubtState is AiUiState.Streaming
    val safeMaxChars = maxRequestChars.coerceIn(AiQuotaConfig.MIN_REQUEST_CHARS, AiQuotaConfig.MAX_REQUEST_CHARS_LIMIT)
    val isOverLimit = questionInput.length > safeMaxChars

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (onBack != null) {
                        GlassIconAction(onClick = onBack, accentColor = ElectricCyan) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricCyan.copy(alpha = 0.2f))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "AI Doubt Solver",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        GlassBadge(
                            text = "Today: $doubtsUsedToday/$maxDailyAiDoubts",
                            accentColor = if (doubtsUsedToday >= maxDailyAiDoubts) CoralAccent else ElectricCyan
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassIconAction(
                        onClick = onNewConversation,
                        enabled = !isBusy,
                        accentColor = ElectricCyan,
                        modifier = Modifier.testTag("new_doubt_conversation_button")
                    ) {
                        Icon(
                            Icons.Rounded.AddComment,
                            contentDescription = "New conversation",
                            tint = if (!isBusy) ElectricCyan else CoolGrey,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (messages.isNotEmpty()) {
                        GlassIconAction(
                            onClick = onClearHistory,
                            enabled = !isBusy,
                            accentColor = CoralAccent,
                            modifier = Modifier.testTag("clear_doubt_history_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation",
                                tint = if (!isBusy) CoralAccent else CoolGrey,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Subject & Depth selector rows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Physics", "Chemistry", "Biology").forEach { subj ->
                    val colors = subjectColors(subj)
                    GlassChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = subj,
                        accentColor = colors.accent
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Depth:",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
                ExplanationDepth.entries.forEach { depth ->
                    GlassChip(
                        selected = selectedDepth == depth,
                        onClick = { selectedDepth = depth },
                        label = depth.label,
                        accentColor = ElectricCyan
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && doubtState is AiUiState.Idle) {
                    item {
                        GlassCard(
                            level = GlassLevel.HERO,
                            accentColor = ElectricCyan
                        ) {
                            Text(
                                text = "Ask any NEET academic doubt",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Numericals follow Given → Formula → Calculation → Final Answer. Concepts follow Direct Answer → Explanation → NEET Point. Conversations stay private to your account.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoolGrey
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassBadge(
                                text = "Example: \"Why is SN1 favored by polar protic solvents?\"",
                                accentColor = ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Academic assistant only • Does not generate schedules or official scores.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    val colors = subjectColors(msg.subject)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        GlassSurface(
                            level = if (isUser) GlassLevel.HIGHLIGHTED else GlassLevel.PRIMARY,
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 18.dp else 6.dp,
                                bottomEnd = if (isUser) 6.dp else 18.dp
                            ),
                            accentColor = if (isUser) colors.accent else ElectricCyan,
                            modifier = Modifier.widthIn(max = 560.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (isUser) {
                                    GlassBadge(
                                        text = if (msg.hasAttachment) "${msg.subject} • Image attached" else msg.subject,
                                        accentColor = colors.accent,
                                        containerColor = colors.container
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = msg.messageText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftWhite
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "AI NEET Tutor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        GlassIconAction(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(msg.messageText))
                                                copiedMsgId = msg.id
                                            },
                                            accentColor = ElectricCyan,
                                            modifier = Modifier.testTag("copy_doubt_${msg.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy answer",
                                                tint = ElectricCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    if (copiedMsgId == msg.id) {
                                        Text(
                                            text = "Copied to clipboard",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldGlow
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    FormattedAcademicText(
                                        rawText = msg.messageText,
                                        textColor = SoftWhite
                                    )
                                }
                            }
                        }
                    }
                }

                if (doubtState is AiUiState.Loading) {
                    item {
                        GlassSurface(
                            level = GlassLevel.SECONDARY,
                            shape = RoundedCornerShape(16.dp),
                            accentColor = ElectricCyan
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "Solving step by step...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftWhite
                                )
                            }
                        }
                    }
                } else if (doubtState is AiUiState.Streaming) {
                    item {
                        GlassSurface(
                            level = GlassLevel.PRIMARY,
                            shape = RoundedCornerShape(18.dp),
                            accentColor = ElectricCyan,
                            modifier = Modifier.widthIn(max = 560.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "AI NEET Tutor • Streaming...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FormattedAcademicText(
                                    rawText = doubtState.text,
                                    textColor = SoftWhite
                                )
                            }
                        }
                    }
                } else if (doubtState is AiUiState.Error) {
                    item {
                        GlassCard(
                            level = GlassLevel.ERROR,
                            accentColor = CoralAccent,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = doubtState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite
                            )
                            if (isOnline && aiEnabled) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassSecondaryButton(
                                    onClick = onRetryLastDoubt,
                                    accentColor = ElectricCyan,
                                    modifier = Modifier.testTag("retry_doubt_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }
            }

            // Image preview if attached
            if (selectedBitmap != null) {
                GlassSurface(
                    level = GlassLevel.SECONDARY,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "Selected question image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Question image attached",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        GlassIconAction(
                            onClick = { selectedBitmap = null },
                            accentColor = CoralAccent
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove image",
                                tint = CoralAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (!aiEnabled) {
                GlassSurface(
                    level = GlassLevel.HIGHLIGHTED,
                    accentColor = CoralAccent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "AI Doubt Solver is currently paused by your administrator. Previously saved answers remain readable above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            } else if (!isOnline) {
                GlassSurface(
                    level = GlassLevel.HIGHLIGHTED,
                    accentColor = AmberGlow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "You are offline. Saved doubt answers above remain readable; reconnect to ask new AI questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Glass Input Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (questionInput.length > (safeMaxChars * 0.75f)) {
                    Text(
                        text = "${questionInput.length}/$safeMaxChars chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverLimit) CoralAccent else AmberGlow,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 8.dp, bottom = 2.dp)
                    )
                }
                GlassSurface(
                    level = GlassLevel.HERO,
                    shape = RoundedCornerShape(22.dp),
                    accentColor = if (isOverLimit) CoralAccent else ElectricCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconAction(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy && isOnline && aiEnabled,
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("attach_doubt_photo_button")
                        ) {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Attach question photo",
                                tint = if (!isBusy && isOnline && aiEnabled) ElectricCyan else CoolGrey,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = when {
                                !aiEnabled -> "Disabled by administrator"
                                !isOnline -> "Reconnect to ask a new doubt"
                                else -> "Ask a $selectedSubject doubt or follow-up..."
                            },
                            maxLines = 3,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("doubt_question_input")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val canSend = aiEnabled && isOnline && !isBusy && !isOverLimit &&
                            (questionInput.isNotBlank() || selectedBitmap != null)
                        GlassIconAction(
                            onClick = {
                                val q = questionInput
                                val img = selectedBitmap
                                questionInput = ""
                                selectedBitmap = null
                                onAskDoubt(selectedSubject, q, img, selectedDepth)
                            },
                            enabled = canSend,
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("send_doubt_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send doubt",
                                tint = if (canSend) ElectricCyan else CoolGrey,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > maxDim || origH / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
