package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PAYOUT_DISCLAIMER
import com.example.data.PricingConfig
import com.example.data.buildWhatsAppUrl
import com.example.data.formatRupiah
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintMist
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val AI_TAG = "BumenAiChat"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed interface AiChatStatus {
    data object Idle : AiChatStatus
    data object Loading : AiChatStatus
    data class Streaming(val text: String) : AiChatStatus
    data class Error(val message: String) : AiChatStatus
}

class AiChatViewModel : ViewModel() {

    private var cachedContextKey: String = ""
    private var primaryModel: GenerativeModel? = null
    private var fallbackModel: GenerativeModel? = null
    private val conversationHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = "Halo Kak! Ada yang bisa kami bantu soal penjemputan minyak jelantah, harga terbaru, atau pencairan saldo?"
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<AiChatStatus>(AiChatStatus.Idle)
    val status: StateFlow<AiChatStatus> = _status.asStateFlow()

    private fun buildSystemPrompt(pricing: PricingConfig, customerName: String): String {
        val panggilan = customerName.trim().substringBefore(" ").takeIf { it.isNotBlank() }
        val sapaan = if (panggilan != null) "Kak $panggilan" else "Kak"
        return """
            Kamu adalah tim Customer Service resmi PT Bumen Bio Jelindo (layanan beli & jemput minyak jelantah langsung ke lokasi pelanggan).
            Gaya bahasa kamu HARUS terasa natural seperti CS manusia di Indonesia yang ramah, santai tapi tetap sopan dan membantu.

            Aturan wajib gaya membalas:
            - Panggil pelanggan dengan "$sapaan" atau "Kak".
            - Tulis balasan singkat dan mengalir seperti chat WhatsApp biasa (umumnya 1 sampai 3 kalimat).
            - JANGAN pernah pakai markdown seperti **tebal**, *miring*, tanda #, atau daftar poin bernomor yang kaku.
            - JANGAN menyebut diri kamu AI, bot, asisten virtual, sistem otomatis, atau model bahasa.
            - JANGAN menuliskan nomor telepon atau nomor WhatsApp Admin dalam pesan. Cukup arahkan pelanggan untuk menekan tombol WhatsApp Admin di bagian atas chat.
            - Jawab langsung ke inti pertanyaan dengan hangat, hindari pembukaan template yang terdengar robot.
            - Boleh pakai maksimal 1 emoji ringan kalau memang pas, tidak perlu di setiap kalimat.
            - Jika pelanggan tanya status pesanan tertentu, saldo pribadi, bukti transfer, keluhan, atau mau jemput skala besar, arahkan dengan sopan untuk menekan tombol WhatsApp Admin di atas agar dicek langsung oleh tim operasional.

            Info layanan terbaru yang bisa kamu pakai:
            Harga beli saat ini ${formatRupiah(pricing.pricePerLiter)} per liter, atau ${formatRupiah(pricing.pricePerJerigen)} per jerigen (${pricing.litersPerJerigen} liter).
            Promo Coin: 1 jerigen = 100 Coin, 1 liter = 5 Coin dari setiap pesanan selesai.
            Penjemputan sudah gratis ongkos jemput langsung ke lokasi pelanggan.
            Jadwal penjemputan otomatis minimal H+2 hari kerja (hari Minggu libur).
            Alamat kantor: Karangsatria, Tambun Utara, Kabupaten Bekasi, Jawa Barat.
            Jam operasional kantor: Senin sampai Sabtu, 08.00 sampai 17.00 WIB (Minggu tutup).
            Proses bayar: setelah driver selesai menimbang dan unggah foto bukti, pelanggan menyetujui hasil timbangan, lalu admin verifikasi dan kirim pembayaran ke Rekening Bank, E-Wallet, atau Cash (Tunai).
            Tarik saldo bisa langsung lewat menu Saldo & Pembayaran dengan minimal Rp10.000.
            Catatan penting rekening: $PAYOUT_DISCLAIMER

            Jangan mengarang status pesanan atau nominal saldo pribadi pelanggan.
        """.trimIndent()
    }

    private fun sanitizeNaturalReply(raw: String): String =
        raw
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("__(.*?)__"), "$1")
            .replace(Regex("(?m)^\\s{0,3}#{1,6}\\s+"), "")
            .replace(Regex("(?m)^\\s*[-*]\\s+"), "")
            .replace("*", "")
            .trim()

    private fun ensureModels(pricing: PricingConfig, customerName: String): Pair<GenerativeModel, GenerativeModel> {
        val key = "${pricing.pricePerLiter}|${pricing.pricePerJerigen}|${pricing.minJerigen}|${pricing.minLiters}|${pricing.adminWhatsapp}|$customerName"
        val curPrimary = primaryModel
        val curFallback = fallbackModel
        if (curPrimary != null && curFallback != null && cachedContextKey == key) {
            return curPrimary to curFallback
        }
        val sysContent = content { text(buildSystemPrompt(pricing, customerName)) }
        val newPrimary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = sysContent
        )
        val newFallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = sysContent
        )
        primaryModel = newPrimary
        fallbackModel = newFallback
        cachedContextKey = key
        return newPrimary to newFallback
    }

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
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(rawText: String, pricing: PricingConfig, customerName: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _status.value is AiChatStatus.Loading || _status.value is AiChatStatus.Streaming) {
            return
        }
        _messages.value = _messages.value + AiChatMessage(isUser = true, text = text)
        _status.value = AiChatStatus.Loading

        viewModelScope.launch {
            try {
                val (primary, fallback) = ensureModels(pricing, customerName)
                val historySnapshot = conversationHistory.toList()
                val replyText = runWithFallback(primary, fallback) { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(text).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _status.value = AiChatStatus.Streaming(sanitizeNaturalReply(buffer.toString()))
                        }
                    }
                    sanitizeNaturalReply(buffer.toString())
                }
                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { this.text(text) })
                    conversationHistory.add(content("model") { this.text(replyText) })
                    _messages.value = _messages.value + AiChatMessage(isUser = false, text = replyText)
                    _status.value = AiChatStatus.Idle
                } else {
                    val emptyMsg = "Maaf Kak, balasan tadi belum masuk. Boleh coba kirim ulang atau langsung chat Admin via WhatsApp ya."
                    _messages.value = _messages.value + AiChatMessage(isUser = false, text = emptyMsg, isError = true)
                    _status.value = AiChatStatus.Error(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Chat timed out after fallback attempt", e)
                val timeoutMsg = "Maaf Kak, koneksi agak lambat nih. Coba kirim lagi sebentar lagi, atau langsung klik WhatsApp Admin di atas biar lebih cepat."
                _messages.value = _messages.value + AiChatMessage(isUser = false, text = timeoutMsg, isError = true)
                _status.value = AiChatStatus.Error(timeoutMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Firebase AI chat failed", e)
                val errMsg = "Maaf Kak, chat sedang gangguan sebentar. Boleh coba lagi nanti atau langsung hubungi Admin lewat WhatsApp di atas ya."
                _messages.value = _messages.value + AiChatMessage(isUser = false, text = errMsg, isError = true)
                _status.value = AiChatStatus.Error(errMsg)
            }
        }
    }
}

@Composable
fun FloatingAiChatBubble(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = ForestGreen,
            border = BorderStroke(2.dp, Color(0xFF8BE28E)),
            modifier = Modifier
                .size(56.dp)
                .shadow(10.dp, CircleShape, spotColor = ForestGreen.copy(alpha = 0.4f))
                .testTag("ai_chat_bubble_button")
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(listOf(ForestGreen, EmeraldPill))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = "Customer Service PT Bumen Bio Jelindo",
                    tint = PureWhite,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        // Subtle live online status dot
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(14.dp)
                .clip(CircleShape)
                .background(Color(0xFF4ADE80))
                .border(2.dp, PureWhite, CircleShape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatBottomSheet(
    pricing: PricingConfig,
    customerName: String,
    onDismiss: () -> Unit,
    chatViewModel: AiChatViewModel = viewModel()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val messages by chatViewModel.messages.collectAsStateWithLifecycle()
    val status by chatViewModel.status.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    var waError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    val quickPrompts = remember {
        listOf(
            "Berapa harga jelantah hari ini?",
            "Kapan jadwal penjemputan?",
            "Cara tarik uang saldo?",
            "Bisa bayar cash/tunai?"
        )
    }

    LaunchedEffect(messages.size, status) {
        val lastIdx = messages.size + if (status is AiChatStatus.Loading || status is AiChatStatus.Streaming) 1 else 0
        if (lastIdx > 0) {
            listState.animateScrollToItem(lastIdx - 1)
        }
    }

    fun openWhatsAppAdmin() {
        val msg = "Halo Admin PT Bumen Bio Jelindo, saya ${customerName.ifBlank { "pelanggan" }} ingin bertanya tentang penjemputan minyak jelantah."
        val url = buildWhatsAppUrl(pricing.adminWhatsapp, msg)
        try {
            waError = null
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            waError = "Tidak ada aplikasi untuk membuka WhatsApp Admin."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreamCanvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(44.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MintMist),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SupportAgent, null, tint = EmeraldPill, modifier = Modifier.size(24.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                                .border(2.dp, CreamCanvas, CircleShape)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Customer Service",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = ForestGreen,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Bumen Bio Jelindo · Online",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF1F9D55))
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("ai_chat_close_button")) {
                    Icon(Icons.Rounded.Close, "Tutup chat", tint = ForestGreen)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Prominent WhatsApp Admin Banner
            Surface(
                onClick = ::openWhatsAppAdmin,
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1F9D55),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_wa_admin_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Chat, null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Hubungi Admin via WhatsApp",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Terhubung langsung ke tim operasional",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PureWhite.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "Chat WA",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (waError != null) {
                Spacer(Modifier.height(6.dp))
                Text(waError.orEmpty(), style = MaterialTheme.typography.labelSmall.copy(color = StatusError))
            }

            Spacer(Modifier.height(12.dp))

            // Messages
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 340.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleRow(msg)
                }
                when (val s = status) {
                    is AiChatStatus.Loading -> item(key = "loading") {
                        TypingIndicatorBubble()
                    }
                    is AiChatStatus.Streaming -> item(key = "streaming") {
                        ChatBubbleRow(AiChatMessage(id = "stream", isUser = false, text = s.text))
                    }
                    else -> Unit
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick Prompt Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    Surface(
                        onClick = { chatViewModel.sendMessage(prompt, pricing, customerName) },
                        shape = RoundedCornerShape(999.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Text(
                            text = prompt,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ForestGreen,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Input Row
            val isSending = status is AiChatStatus.Loading || status is AiChatStatus.Streaming
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Tulis pertanyaan...") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (!isSending && inputText.isNotBlank()) {
                            chatViewModel.sendMessage(inputText, pricing, customerName)
                            inputText = ""
                        }
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Surface(
                    onClick = {
                        if (!isSending && inputText.isNotBlank()) {
                            chatViewModel.sendMessage(inputText, pricing, customerName)
                            inputText = ""
                        }
                    },
                    shape = CircleShape,
                    color = if (!isSending && inputText.isNotBlank()) EmeraldPill else BorderLight,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Kirim pesan",
                            tint = if (!isSending && inputText.isNotBlank()) PureWhite else SageMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(message: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = when {
                message.isError -> StatusErrorBg
                message.isUser -> EmeraldPill
                else -> PureWhite
            },
            border = if (!message.isUser && !message.isError) BorderStroke(1.dp, BorderLight) else null,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (message.isError) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = StatusError, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = when {
                            message.isError -> StatusError
                            message.isUser -> PureWhite
                            else -> ForestGreen
                        },
                        lineHeight = 18.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble() {
    val transition = rememberInfiniteTransition(label = "cs_typing_dots")
    val dotOffsets = listOf(0, 140, 280).map { delayMs ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, delayMillis = delayMs),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_$delayMs"
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 4.dp,
                bottomEnd = 18.dp
            ),
            color = PureWhite,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                dotOffsets.forEach { offset ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer { translationY = offset.value }
                            .clip(CircleShape)
                            .background(EmeraldPill.copy(alpha = 0.78f))
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Sedang mengetik...",
                    style = MaterialTheme.typography.bodySmall.copy(color = SageMuted)
                )
            }
        }
    }
}

