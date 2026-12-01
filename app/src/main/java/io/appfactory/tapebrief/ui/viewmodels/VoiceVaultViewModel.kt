package io.appfactory.tapebrief.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.domain.model.VaultAnswer
import io.appfactory.tapebrief.platform.AppTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VaultUiState(
    val question: String = "",
    val answer: VaultAnswer? = null,
    val indexedTapeCount: Int = 0,
    val indexedPassageCount: Int = 0,
    val isSearching: Boolean = false,
    val tier: AppTier = AppTier.FREE,
)

class VoiceVaultViewModel(private val container: AppContainer) : ViewModel() {
    private val question = MutableStateFlow("")
    private val answer = MutableStateFlow<VaultAnswer?>(null)
    private val indexedTapeCount = MutableStateFlow(0)
    private val indexedPassageCount = MutableStateFlow(0)
    private val isSearching = MutableStateFlow(false)

    val uiState: StateFlow<VaultUiState> =
        combine(
            question,
            answer,
            combine(indexedTapeCount, indexedPassageCount, isSearching) { t, p, s -> Triple(t, p, s) },
            container.entitlementRepository.tier,
        ) { q, ans, counts, tier ->
            VaultUiState(
                question = q,
                answer = ans,
                indexedTapeCount = counts.first,
                indexedPassageCount = counts.second,
                isSearching = counts.third,
                tier = tier,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VaultUiState())

    init {
        refreshCorpus()
    }

    fun setQuestion(text: String) {
        question.value = text
    }

    fun refreshCorpus() {
        viewModelScope.launch {
            val corpus = container.vaultSearchRepository.vaultCorpus()
            withContext(Dispatchers.Default) {
                container.semanticVault.index(corpus)
            }
            indexedTapeCount.value = corpus.size
            indexedPassageCount.value = container.semanticVault.size
        }
    }

    fun ask(prompt: String = question.value) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        question.value = clean
        viewModelScope.launch {
            isSearching.value = true
            val corpus = container.vaultSearchRepository.vaultCorpus()
            val result =
                withContext(Dispatchers.Default) {
                    container.semanticVault.index(corpus)
                    container.semanticVault.answer(clean)
                }
            indexedTapeCount.value = corpus.size
            indexedPassageCount.value = container.semanticVault.size
            answer.value = result
            isSearching.value = false
        }
    }

    fun enableProPreview() {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
