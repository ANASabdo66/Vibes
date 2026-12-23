package com.example.ui

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VibesPreferencesRepository
import com.example.model.AppThemeMode
import com.example.model.CameraMotion
import com.example.model.PresetCategory
import com.example.model.SavedBookmark
import com.example.model.SavedPrompt
import com.example.model.VibeAspectRatio
import com.example.model.VibePreset
import com.example.model.VibeStyle
import com.example.model.VibesCatalog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WebViewCommand {
    data class LoadUrl(val url: String) : WebViewCommand
    data object Reload : WebViewCommand
    data object GoBack : WebViewCommand
    data object GoForward : WebViewCommand
    data class ApplyUserAgentAndReload(val desktopMode: Boolean) : WebViewCommand
}

@Immutable
data class PromptDraft(
    val subject: String = "A glowing iridescent jellyfish drifting through a neon cyberpunk city at dusk",
    val style: VibeStyle = VibeStyle.NEON_CYBER,
    val camera: CameraMotion = CameraMotion.SLOW_DOLLY,
    val aspectRatio: VibeAspectRatio = VibeAspectRatio.VERTICAL,
    val ingredients: String = "Bioluminescent tentacles, rain reflections",
) {
    fun buildFormattedPrompt(): String {
        val parts = buildList {
            if (subject.isNotBlank()) add(subject.trim())
            add(style.descriptor)
            add(camera.descriptor)
            if (ingredients.isNotBlank()) add("Ingredients: ${ingredients.trim()}")
            add(aspectRatio.descriptor)
        }
        return parts.joinToString(", ")
    }
}

@Immutable
data class VibesUiState(
    val currentUrl: String = VibesCatalog.HOME_URL,
    val pageTitle: String = "vibes.ai",
    val loadingProgress: Int = 0,
    val isLoading: Boolean = true,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasError: Boolean = false,
    val errorDescription: String? = null,
    val bookmarks: List<SavedBookmark> = emptyList(),
    val recentHistory: List<SavedBookmark> = emptyList(),
    val savedPrompts: List<SavedPrompt> = emptyList(),
    val desktopMode: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val promptDraft: PromptDraft = PromptDraft(),
    val presetSearch: String = "",
    val presetCategory: PresetCategory = PresetCategory.ALL,
) {
    val isCurrentPageBookmarked: Boolean
        get() = bookmarks.any { it.url == currentUrl }
}

class VibesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VibesPreferencesRepository(application.applicationContext)

    private val browserState = MutableStateFlow(BrowserTransientState())
    private val builderState = MutableStateFlow(BuilderTransientState())

    private val _webCommands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 16)
    val webCommands: SharedFlow<WebViewCommand> = _webCommands.asSharedFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    var webViewSavedState: Bundle? = null

    init {
        viewModelScope.launch {
            val savedStart = repository.startUrl.first()
            browserState.update { it.copy(currentUrl = savedStart) }
        }
    }

    val uiState: StateFlow<VibesUiState> = combine(
        browserState,
        builderState,
        combine(repository.bookmarks, repository.recentHistory, repository.savedPrompts) { bm, hist, prompts ->
            Triple(bm, hist, prompts)
        },
        combine(repository.desktopMode, repository.themeMode) { desktop, theme ->
            desktop to theme
        },
    ) { browser, builder, savedData, prefs ->
        VibesUiState(
            currentUrl = browser.currentUrl,
            pageTitle = browser.pageTitle,
            loadingProgress = browser.loadingProgress,
            isLoading = browser.isLoading,
            canGoBack = browser.canGoBack,
            canGoForward = browser.canGoForward,
            hasError = browser.hasError,
            errorDescription = browser.errorDescription,
            bookmarks = savedData.first,
            recentHistory = savedData.second,
            savedPrompts = savedData.third,
            desktopMode = prefs.first,
            themeMode = prefs.second,
            promptDraft = builder.promptDraft,
            presetSearch = builder.presetSearch,
            presetCategory = builder.presetCategory,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VibesUiState(),
    )

    fun openUrl(url: String) {
        browserState.update {
            it.copy(
                currentUrl = url,
                hasError = false,
                errorDescription = null,
                isLoading = true,
            )
        }
        _webCommands.tryEmit(WebViewCommand.LoadUrl(url))
    }

    fun reloadPage() {
        browserState.update { it.copy(hasError = false, errorDescription = null, isLoading = true) }
        _webCommands.tryEmit(WebViewCommand.Reload)
    }

    fun goBack() {
        _webCommands.tryEmit(WebViewCommand.GoBack)
    }

    fun goForward() {
        _webCommands.tryEmit(WebViewCommand.GoForward)
    }

    fun onPageStarted(url: String) {
        browserState.update {
            it.copy(
                currentUrl = url,
                isLoading = true,
                hasError = false,
                errorDescription = null,
            )
        }
    }

    fun onPageFinished(url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "vibes.ai"
        browserState.update {
            it.copy(
                currentUrl = url,
                pageTitle = resolvedTitle,
                isLoading = false,
                loadingProgress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        viewModelScope.launch {
            repository.recordVisit(url, resolvedTitle)
        }
    }

    fun onProgressChanged(progress: Int) {
        browserState.update {
            it.copy(
                loadingProgress = progress,
                isLoading = progress in 1..99,
            )
        }
    }

    fun onTitleReceived(title: String?) {
        if (!title.isNullOrBlank()) {
            browserState.update { it.copy(pageTitle = title) }
        }
    }

    fun onPageError(description: String?) {
        browserState.update {
            it.copy(
                isLoading = false,
                hasError = true,
                errorDescription = description,
            )
        }
    }

    fun toggleCurrentBookmark() {
        val state = uiState.value
        toggleBookmark(state.currentUrl, state.pageTitle)
    }

    fun toggleBookmark(url: String, title: String) {
        viewModelScope.launch {
            val added = repository.toggleBookmark(url, title)
            _snackbarEvents.emit(if (added) "Page saved to Bookmarks" else "Removed from Bookmarks")
        }
    }

    fun removeBookmark(url: String) {
        viewModelScope.launch {
            repository.removeBookmark(url)
            _snackbarEvents.emit("Removed from Bookmarks")
        }
    }

    fun saveCurrentDraftPrompt() {
        val draft = builderState.value.promptDraft
        val title = draft.subject.trim().take(36).ifBlank { "Custom Vibe Prompt" }
        viewModelScope.launch {
            repository.savePrompt(
                title = title,
                promptText = draft.buildFormattedPrompt(),
                styleLabel = draft.style.label,
            )
            _snackbarEvents.emit("Prompt saved to Library")
        }
    }

    fun savePresetPrompt(preset: VibePreset) {
        val formatted = "${preset.subject}, ${preset.style.descriptor}, ${preset.camera.descriptor}, Ingredients: ${preset.ingredientsHint}, ${preset.aspectRatio.descriptor}"
        viewModelScope.launch {
            repository.savePrompt(
                title = preset.title,
                promptText = formatted,
                styleLabel = preset.style.label,
            )
            _snackbarEvents.emit("Preset saved to Library")
        }
    }

    fun removeSavedPrompt(id: String) {
        viewModelScope.launch {
            repository.removePrompt(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun setDesktopMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDesktopMode(enabled)
            _webCommands.emit(WebViewCommand.ApplyUserAgentAndReload(enabled))
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun updatePromptDraft(transform: (PromptDraft) -> PromptDraft) {
        builderState.update { it.copy(promptDraft = transform(it.promptDraft)) }
    }

    fun loadPresetIntoDraft(preset: VibePreset) {
        builderState.update {
            it.copy(
                promptDraft = PromptDraft(
                    subject = preset.subject,
                    style = preset.style,
                    camera = preset.camera,
                    aspectRatio = preset.aspectRatio,
                    ingredients = preset.ingredientsHint,
                ),
            )
        }
    }

    fun updatePresetSearch(query: String) {
        builderState.update { it.copy(presetSearch = query) }
    }

    fun selectPresetCategory(category: PresetCategory) {
        builderState.update { it.copy(presetCategory = category) }
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private data class BrowserTransientState(
        val currentUrl: String = VibesCatalog.HOME_URL,
        val pageTitle: String = "vibes.ai",
        val loadingProgress: Int = 0,
        val isLoading: Boolean = true,
        val canGoBack: Boolean = false,
        val canGoForward: Boolean = false,
        val hasError: Boolean = false,
        val errorDescription: String? = null,
    )

    private data class BuilderTransientState(
        val promptDraft: PromptDraft = PromptDraft(),
        val presetSearch: String = "",
        val presetCategory: PresetCategory = PresetCategory.ALL,
    )
}
