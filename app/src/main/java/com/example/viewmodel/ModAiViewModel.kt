package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ModAiRepository
import com.example.model.AiChatBubble
import com.example.model.SmartBot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ModAiViewModel"

class ModAiViewModel(
    private val aiRepository: ModAiRepository = ModAiRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<AiChatBubble>>(emptyList())
    val messages: StateFlow<List<AiChatBubble>> = _messages.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _botMessages = MutableStateFlow<Map<String, List<AiChatBubble>>>(emptyMap())
    val botMessages: StateFlow<Map<String, List<AiChatBubble>>> = _botMessages.asStateFlow()

    fun sendToModAi(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isBusy.value) return

        val userBubble = AiChatBubble(UUID.randomUUID().toString(), true, clean)
        val aiId = UUID.randomUUID().toString()
        val placeholder = AiChatBubble(aiId, false, "")
        _messages.value = _messages.value + userBubble + placeholder
        _isBusy.value = true

        viewModelScope.launch {
            try {
                aiRepository.streamAssistantResponse(clean).collect { accumulated ->
                    _messages.value = _messages.value.map {
                        if (it.id == aiId) it.copy(text = accumulated) else it
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "MOD AI timed out", e)
                updateBubbleError(aiId, "MOD AI timed out after 60s. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MOD AI stream failed", e)
                updateBubbleError(aiId, e.localizedMessage ?: "MOD AI failed to respond.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun generateAiImage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isBusy.value) return

        val userBubble = AiChatBubble(UUID.randomUUID().toString(), true, "🎨 $clean")
        val aiId = UUID.randomUUID().toString()
        _messages.value = _messages.value + userBubble + AiChatBubble(aiId, false, "...")
        _isBusy.value = true

        viewModelScope.launch {
            try {
                val res = aiRepository.generateImage(clean)
                res.onSuccess { bmp ->
                    _messages.value = _messages.value.map {
                        if (it.id == aiId) it.copy(text = clean, imageBitmap = bmp) else it
                    }
                }.onFailure { err ->
                    updateBubbleError(aiId, err.localizedMessage ?: "Image generation failed.")
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun translateWithAi(text: String, targetLang: String) {
        sendToModAi("Translate to $targetLang:\n$text")
    }

    fun summarizeWithAi(text: String, langCode: String) {
        val instruction = if (langCode == "ar") "لخّص النص التالي بنقاط واضحة:" else "Summarize the following clearly:"
        sendToModAi("$instruction\n$text")
    }

    suspend fun draftQuickReply(prompt: String): Result<String> =
        aiRepository.generateSingleReply(prompt)

    fun sendToBot(bot: SmartBot, userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty()) return
        val list = _botMessages.value[bot.id].orEmpty()
        val userMsg = AiChatBubble(UUID.randomUUID().toString(), true, clean)
        _botMessages.value = _botMessages.value + (bot.id to (list + userMsg))

        viewModelScope.launch {
            val res = aiRepository.processBotReply(bot, clean)
            val replyBubble = res.fold(
                onSuccess = { AiChatBubble(UUID.randomUUID().toString(), false, it) },
                onFailure = { AiChatBubble(UUID.randomUUID().toString(), false, it.localizedMessage ?: "Bot error", isError = true) }
            )
            val latest = _botMessages.value[bot.id].orEmpty()
            _botMessages.value = _botMessages.value + (bot.id to (latest + replyBubble))
        }
    }

    private fun updateBubbleError(id: String, msg: String) {
        _messages.value = _messages.value.map {
            if (it.id == id) it.copy(text = msg, isError = true) else it
        }
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { ModAiViewModel(ModAiRepository()) }
        }
    }
}
