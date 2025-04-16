package com.lonecode.upload

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.lonecode.data.RetrofitInstance // Assuming this is your singleton
import com.lonecode.data.models.upload.GenerateTimetableRequest
import com.lonecode.data.models.upload.GenerateTimetableResponse
import com.lonecode.data.models.upload.PdfInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

// Define the state for the Timetable Screen
data class TimetableScreenState(
    val isLoading: Boolean = true, // Start in loading state
    val errorMessage: String? = null,
    // Use the specific type for timetable data if possible, otherwise Map or JsonElement
    val timetableData: Map<String, Map<String, Map<String, JsonObject>>>? = null,
    val pdfDetails: Map<String, PdfInfo>? = null,
    val generationId: String? = null,
    val showDownloadDialog: Boolean = false, // State for download semester selector dialog
    val availableSemestersForDownload: List<String> = emptyList() // Semesters with PDF URLs
)

class TimetableViewModel(
    // Use SavedStateHandle to receive arguments from navigation (prompt and ltpJson)
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimetableScreenState())
    val uiState: StateFlow<TimetableScreenState> = _uiState.asStateFlow()

    private val apiService = RetrofitInstance.api
    private val gson = Gson() // For parsing potentially passed JSON string

    init {
        // Retrieve arguments passed via navigation
        val prompt: String? = savedStateHandle["prompt"]
        val ltpJsonString: String? = savedStateHandle["ltpJson"] // Expect LTP data as JSON string

        if (prompt != null && ltpJsonString != null) {
            Log.d("TimetableViewModel", "Received prompt (start): ${prompt.take(500)}...")
            Log.d("TimetableViewModel", "Received ltpJsonString length: ${ltpJsonString.length}")
            try {
                // *** CORRECTED PARSING ***
                // Use Gson().fromJson to parse the string into a JsonElement
                val ltpDataElement: JsonElement = gson.fromJson(ltpJsonString, JsonElement::class.java)
                // *************************

                // Optional: Basic validation if needed (e.g., ensure it's an object or array)
                if (!ltpDataElement.isJsonObject && !ltpDataElement.isJsonArray) {
                    throw JsonSyntaxException("Parsed LTP data is not a valid JSON object or array")
                }

                // Trigger generation automatically when ViewModel is created with valid args
                triggerTimetableGeneration(prompt, ltpDataElement)

            } catch (e: JsonSyntaxException) {
                Log.e("TimetableViewModel", "Error parsing received LTP JSON string: $ltpJsonString", e) // Log the problematic string
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Invalid LTP data format received.") }
            } catch (e: Exception) {
                Log.e("TimetableViewModel", "Error initializing generation", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Could not prepare generation request.") }
            }
        } else {
            Log.e("TimetableViewModel", "Initialization failed: Missing prompt or ltpJson arguments in SavedStateHandle.")
            _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Missing required data to generate timetable.") }
        }
    }

    private fun triggerTimetableGeneration(prompt: String, ltpDataElement: JsonElement) {
        Log.d("TimetableViewModel", "Triggering timetable generation.")
        _uiState.update { it.copy(isLoading = true, errorMessage = null) } // Set loading true

        viewModelScope.launch {
            try {
                val requestBody = GenerateTimetableRequest(prompt = prompt, ltpData = ltpDataElement)
                Log.d("TimetableViewModel", "Sending generation request...")
                val response = apiService.generateTimetable(requestBody)

                if (response.isSuccessful && response.body() != null) {
                    val responseData = response.body()!!
                    Log.i("TimetableViewModel", "Generation successful: ${responseData.message}")

                    // Filter semesters with successful PDF uploads for the download list
                    val downloadableSemesters = responseData.pdfDetails
                        ?.filter { (_, pdfInfo) -> pdfInfo.pdfUploadStatus == "success" && pdfInfo.pdfUrl != null }
                        ?.keys?.toList() ?: emptyList()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            timetableData = responseData.generatedTimetable,
                            pdfDetails = responseData.pdfDetails,
                            generationId = responseData.generationId,
                            availableSemestersForDownload = downloadableSemesters
                        )
                    }
                } else {
                    // Handle API error (non-2xx response)
                    val errorBody = response.errorBody()?.string() ?: "Unknown error"
                    Log.e("TimetableViewModel", "Generation API Error ${response.code()}: $errorBody")
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed: ${response.code()} - ${errorBody.take(100)}") } // Show truncated error
                }

            } catch (e: HttpException) { // Network errors reported by Retrofit
                val errorBody = e.response()?.errorBody()?.string() ?: "Unknown HTTP error"
                Log.e("TimetableViewModel", "Generation HTTP Exception: ${e.code()}", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed (Network): ${e.code()} - ${errorBody.take(100)}") }
            } catch (e: IOException) { // Connectivity errors
                Log.e("TimetableViewModel", "Generation IO Exception", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed: Network connection issue.") }
            } catch (e: Exception) { // Other unexpected errors
                Log.e("TimetableViewModel", "Unexpected error during generation", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed: An unexpected error occurred.") }
            }
        }
    }

    // --- Functions for Download Dialog ---
    fun showDownloadDialog() {
        if (_uiState.value.availableSemestersForDownload.isNotEmpty()) {
            _uiState.update { it.copy(showDownloadDialog = true) }
        } else {
            // Optionally show a message if no PDFs are available
            _uiState.update { it.copy(errorMessage = "No downloadable PDFs available.") }
        }
    }

    fun dismissDownloadDialog() {
        _uiState.update { it.copy(showDownloadDialog = false) }
    }

    fun getPdfUrlForSemester(semester: String): String? {
        return _uiState.value.pdfDetails?.get(semester)?.pdfUrl
    }
    // ----------------------------------

    // --- TODO: Function for Publish Action ---
    fun publishTimetable() {
        Log.d("TimetableViewModel", "Publish button clicked (Not Implemented)")
        // Add logic later: Maybe make another API call to mark as published
    }
    // --------------------------------------
}