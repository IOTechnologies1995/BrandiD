package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.BrandAnalyzerService
import com.example.data.local.BrandDatabase
import com.example.data.model.BrandBreakdown
import com.example.data.repository.BrandRepository
import com.example.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Scanning(
        val previewBitmap: Bitmap?,
        val statusText: String = "Decoding logo geometry & corporate registry…"
    ) : ScanUiState
    data class NoLogoFound(val previewBitmap: Bitmap?, val explanation: String) : ScanUiState
    data class Success(val brand: BrandBreakdown) : ScanUiState
    data class Error(val message: String, val previewBitmap: Bitmap? = null) : ScanUiState
}

sealed interface FollowUpUiState {
    data object Idle : FollowUpUiState
    data object Loading : FollowUpUiState
    data class Answered(val question: String, val answer: String) : FollowUpUiState
    data class Error(val message: String) : FollowUpUiState
}

enum class HistoryFilter(val label: String) {
    ALL("All"),
    BOOKMARKED("Saved"),
    PUBLIC("Publicly Traded")
}

class BrandIdViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BrandRepository by lazy {
        val db = BrandDatabase.getInstance(application)
        BrandRepository(
            context = application,
            dao = db.brandScanDao(),
            analyzer = BrandAnalyzerService()
        )
    }

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _followUpState = MutableStateFlow<FollowUpUiState>(FollowUpUiState.Idle)
    val followUpState: StateFlow<FollowUpUiState> = _followUpState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    val allScans: StateFlow<List<BrandBreakdown>> = repository.observeAllScans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredHistory: StateFlow<List<BrandBreakdown>> = combine(
        allScans,
        _searchQuery,
        _historyFilter
    ) { scans, query, filter ->
        scans.filter { brand ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.BOOKMARKED -> brand.isBookmarked
                HistoryFilter.PUBLIC -> brand.isPubliclyTraded
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                brand.companyName.contains(q, ignoreCase = true) ||
                brand.stockSymbol.contains(q, ignoreCase = true) ||
                brand.industry.contains(q, ignoreCase = true) ||
                brand.parentCompany.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun observeBrandById(id: Long): Flow<BrandBreakdown?> = repository.observeScanById(id)

    fun scanCapturedBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning(bitmap, "Decoding logo & corporate registry…")
            try {
                val result = repository.scanLogoBitmap(bitmap) { status ->
                    val current = _scanState.value
                    if (current is ScanUiState.Scanning) {
                        _scanState.value = current.copy(statusText = status)
                    }
                }
                if (result.logoDetected) {
                    _scanState.value = ScanUiState.Success(result)
                } else {
                    _scanState.value = ScanUiState.NoLogoFound(
                        previewBitmap = bitmap,
                        explanation = result.overview.ifBlank {
                            "No recognizable company logo was detected. Try centering the logo in brighter lighting."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Unable to analyze logo right now.",
                    previewBitmap = bitmap
                )
            }
        }
    }

    fun scanPhotoUri(uri: Uri) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning(null, "Preparing selected photo…")
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    ImageUtils.decodeAndNormalizeUri(getApplication(), uri)
                } ?: throw IllegalStateException("Could not read the selected image.")
                _scanState.value = ScanUiState.Scanning(bitmap, "Decoding logo & corporate registry…")
                val result = repository.scanLogoBitmap(bitmap) { status ->
                    val current = _scanState.value
                    if (current is ScanUiState.Scanning) {
                        _scanState.value = current.copy(statusText = status)
                    }
                }
                if (result.logoDetected) {
                    _scanState.value = ScanUiState.Success(result)
                } else {
                    _scanState.value = ScanUiState.NoLogoFound(
                        previewBitmap = bitmap,
                        explanation = result.overview.ifBlank {
                            "No recognizable company logo was found in this photo."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Failed to process selected photo."
                )
            }
        }
    }

    fun lookupByCompanyName(companyName: String) {
        val trimmed = companyName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning(null, "Looking up $trimmed…")
            try {
                val result = repository.lookupCompanyByName(trimmed) { status ->
                    val current = _scanState.value
                    if (current is ScanUiState.Scanning) {
                        _scanState.value = current.copy(statusText = status)
                    }
                }
                if (result.logoDetected) {
                    _scanState.value = ScanUiState.Success(result)
                } else {
                    _scanState.value = ScanUiState.NoLogoFound(
                        previewBitmap = null,
                        explanation = result.overview.ifBlank {
                            "Could not find a verified company matching \"$trimmed\"."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Company lookup failed."
                )
            }
        }
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    fun toggleBookmark(brand: BrandBreakdown) {
        viewModelScope.launch {
            repository.toggleBookmark(brand.id, brand.isBookmarked)
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            repository.deleteScan(id)
        }
    }

    fun askFollowUp(brand: BrandBreakdown, question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _followUpState.value = FollowUpUiState.Loading
            try {
                val answer = repository.askFollowUp(brand, trimmed)
                _followUpState.value = FollowUpUiState.Answered(trimmed, answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _followUpState.value = FollowUpUiState.Error(
                    e.localizedMessage ?: "Could not answer follow-up question."
                )
            }
        }
    }

    fun resetFollowUp() {
        _followUpState.value = FollowUpUiState.Idle
    }
}
