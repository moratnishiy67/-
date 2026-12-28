package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CustomWordEntity
import com.example.data.DrunskyRepository
import com.example.domain.DictionaryDisplayItem
import com.example.domain.DrunskyTranslatorEngine
import com.example.domain.TranslationResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DrunskyTab {
    TRANSLATOR,
    DICTIONARY,
}

sealed interface UiFeedback {
    data object Shuffled : UiFeedback
    data object Copied : UiFeedback
    data object Cleared : UiFeedback
    data object WordAdded : UiFeedback
    data object WordDeleted : UiFeedback
}

data class DrunskyUiState(
    val activeTab: DrunskyTab = DrunskyTab.TRANSLATOR,
    val sourceText: String = DrunskyTranslatorEngine.DEFAULT_SAMPLE_INPUT,
    val toDrun: Boolean = true,
    val levelPercent: Int = DrunskyTranslatorEngine.DEFAULT_LEVEL,
    val seed: Int = 1,
    val translation: TranslationResult = TranslationResult("", emptyList()),
    val newRu: String = "",
    val newDr: String = "",
    val addWordError: Boolean = false,
    val searchQuery: String = "",
    val customWordsCount: Int = 0,
    val totalWordsCount: Int = DrunskyTranslatorEngine.BASE_ENTRIES.size,
    val filteredDictionary: List<DictionaryDisplayItem> = emptyList(),
)

class DrunskyViewModel(
    private val repository: DrunskyRepository,
) : ViewModel() {

    private var customWords: List<CustomWordEntity> = emptyList()
    private var engine: DrunskyTranslatorEngine = DrunskyTranslatorEngine()

    private val _uiState = MutableStateFlow(DrunskyUiState())
    val uiState: StateFlow<DrunskyUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    init {
        recomputeAll()
        viewModelScope.launch {
            repository.customWords.collect { words ->
                customWords = words
                engine = DrunskyTranslatorEngine(words.map { it.ru to it.dr })
                recomputeAll()
            }
        }
    }

    private fun buildDictionaryItems(query: String): List<DictionaryDisplayItem> {
        val normQuery = DrunskyTranslatorEngine.norm(query)
        val customItems = customWords.map { entity ->
            val formatted = entity.dr.split("|").joinToString(" / ")
            DictionaryDisplayItem(
                id = "custom_${entity.id}",
                ru = entity.ru,
                drFormatted = formatted,
                searchKey = DrunskyTranslatorEngine.norm("${entity.ru} → $formatted"),
                isCustom = true,
                customId = entity.id,
            )
        }
        val baseItems = DrunskyTranslatorEngine.BASE_ENTRIES.mapIndexed { index, entry ->
            val formatted = entry.dr.split("|").joinToString(" / ")
            DictionaryDisplayItem(
                id = "base_$index",
                ru = entry.ru,
                drFormatted = formatted,
                searchKey = DrunskyTranslatorEngine.norm("${entry.ru} → $formatted"),
                isCustom = false,
            )
        }
        val combined = customItems + baseItems
        return if (normQuery.isEmpty()) {
            combined
        } else {
            combined.filter { it.searchKey.contains(normQuery) }
        }
    }

    private fun recomputeAll() {
        _uiState.update { current ->
            val result = engine.translate(
                text = current.sourceText,
                levelPercent = current.levelPercent,
                toDrun = current.toDrun,
                seed = current.seed,
            )
            current.copy(
                translation = result,
                customWordsCount = customWords.size,
                totalWordsCount = customWords.size + DrunskyTranslatorEngine.BASE_ENTRIES.size,
                filteredDictionary = buildDictionaryItems(current.searchQuery),
            )
        }
    }

    private fun recomputeTranslation() {
        _uiState.update { current ->
            current.copy(
                translation = engine.translate(
                    text = current.sourceText,
                    levelPercent = current.levelPercent,
                    toDrun = current.toDrun,
                    seed = current.seed,
                ),
            )
        }
    }

    fun selectTab(tab: DrunskyTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onSourceTextChange(text: String) {
        _uiState.update { it.copy(sourceText = text) }
        recomputeTranslation()
    }

    fun onLevelChange(level: Int) {
        _uiState.update { it.copy(levelPercent = level.coerceIn(0, 100)) }
        recomputeTranslation()
    }

    fun resetOriginalLevel() {
        onLevelChange(DrunskyTranslatorEngine.DEFAULT_LEVEL)
    }

    fun toggleDirection() {
        _uiState.update { it.copy(toDrun = !it.toDrun) }
        recomputeTranslation()
    }

    fun swapAndTransfer() {
        _uiState.update { current ->
            current.copy(
                toDrun = !current.toDrun,
                sourceText = current.translation.text,
            )
        }
        recomputeTranslation()
    }

    fun reshuffle() {
        _uiState.update { it.copy(seed = it.seed + 1) }
        recomputeTranslation()
        _feedback.tryEmit(UiFeedback.Shuffled)
    }

    fun clearSource() {
        _uiState.update { it.copy(sourceText = "") }
        recomputeTranslation()
        _feedback.tryEmit(UiFeedback.Cleared)
    }

    fun onCopied() {
        _feedback.tryEmit(UiFeedback.Copied)
    }

    fun applyExample(text: String, toDrun: Boolean) {
        _uiState.update { it.copy(toDrun = toDrun, sourceText = text) }
        recomputeTranslation()
    }

    fun onNewRuChange(value: String) {
        _uiState.update { it.copy(newRu = value, addWordError = false) }
    }

    fun onNewDrChange(value: String) {
        _uiState.update { it.copy(newDr = value, addWordError = false) }
    }

    fun addCustomWord() {
        val current = _uiState.value
        val ru = current.newRu.trim()
        val dr = current.newDr.trim()
        if (ru.isEmpty() || dr.isEmpty()) {
            _uiState.update { it.copy(addWordError = true) }
            return
        }
        _uiState.update { it.copy(newRu = "", newDr = "", addWordError = false) }
        viewModelScope.launch {
            repository.addWord(ru, dr)
            _feedback.tryEmit(UiFeedback.WordAdded)
        }
    }

    fun deleteCustomWord(id: Long) {
        viewModelScope.launch {
            repository.deleteWord(id)
            _feedback.tryEmit(UiFeedback.WordDeleted)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredDictionary = buildDictionaryItems(query),
            )
        }
    }

    class Factory(private val repository: DrunskyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DrunskyViewModel(repository) as T
        }
    }
}
