
package com.lonecode.upload

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.upload.GenerateTimetableRequest
import com.lonecode.data.models.upload.PdfInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

data class TimetableScreenState(
    // Generation State
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val timetableData: Map<String, Map<String, Map<String, JsonObject>>>? = null,
    val pdfDetails: Map<String, PdfInfo>? = null,
    val generationId: String? = null,

    // Download Dialog State
    val showDownloadDialog: Boolean = false,
    val availableSemestersForDownload: List<String> = emptyList(),

    // Publishing State
    val isPublishing: Boolean = false,
    val publishSuccessMessage: String? = null,
    val publishErrorMessage: String? = null
)

class TimetableViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimetableScreenState())
    val uiState: StateFlow<TimetableScreenState> = _uiState.asStateFlow()

    private val apiService = RetrofitInstance.api
    private val gson = Gson()

    init {
        // ... (your existing init block) ...
        val prompt: String? = savedStateHandle["prompt"]
        val ltpJsonString: String? = savedStateHandle["ltpJson"] // Expect LTP data as JSON string

        if (prompt != null && ltpJsonString != null) {
            Log.d("TimetableViewModel", "Received prompt (start): ${prompt.take(500)}...")
            Log.d("TimetableViewModel", "Received ltpJsonString length: ${ltpJsonString.length}")
            try {
                val ltpDataElement: JsonElement = gson.fromJson(ltpJsonString, JsonElement::class.java)
                if (!ltpDataElement.isJsonObject && !ltpDataElement.isJsonArray) {
                    throw JsonSyntaxException("Parsed LTP data is not a valid JSON object or array")
                }
                triggerTimetableGeneration(prompt, ltpDataElement)
            } catch (e: JsonSyntaxException) {
                Log.e("TimetableViewModel", "Error parsing received LTP JSON string.", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Invalid LTP data format received.") }
            } catch (e: Exception) {
                Log.e("TimetableViewModel", "Error initializing generation", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Could not prepare generation request.") }
            }
        } else {
            Log.e("TimetableViewModel", "Initialization failed: Missing prompt or ltpJson arguments.")
            _uiState.update { it.copy(isLoading = false, errorMessage = "Error: Missing required data to generate timetable.") }
        }
    }

    private fun triggerTimetableGeneration(prompt: String, ltpDataElement: JsonElement) {
        // ... (existing implementation) ...
        Log.d("TimetableViewModel", "Triggering timetable generation.")
        _uiState.update { it.copy(isLoading = true, errorMessage = null, publishSuccessMessage = null, publishErrorMessage = null) }

        viewModelScope.launch {
            try {
                val requestBody = GenerateTimetableRequest(prompt = prompt, ltpData = ltpDataElement)
                Log.d("TimetableViewModel", "Sending generation request...")
                val response = apiService.generateTimetable(requestBody)

                if (response.isSuccessful && response.body() != null) {
                    val responseData = response.body()!!
                    Log.i("TimetableViewModel", "Generation successful: ${responseData.message}")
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
                    val errorBody = response.errorBody()?.string() ?: "Unknown API error"
                    Log.e("TimetableViewModel", "Generation API Error ${response.code()}: $errorBody")
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed: ${response.code()} - ${errorBody.take(100)}") }
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string() ?: "Unknown HTTP error"
                Log.e("TimetableViewModel", "Generation HTTP Exception: ${e.code()}", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed (Network): ${e.code()} - ${errorBody.take(100)}") }
            } catch (e: IOException) {
                Log.e("TimetableViewModel", "Generation IO Exception", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Generation failed: Network connection issue.") }
            } catch (e: Exception) {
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
            _uiState.update { it.copy(publishErrorMessage = "No downloadable PDFs available.", publishSuccessMessage = null) }
        }
    }

    fun dismissDownloadDialog() {

        _uiState.update { it.copy(showDownloadDialog = false) }
    }

    fun getPdfUrlForSemester(semester: String): String? {

        return _uiState.value.pdfDetails?.get(semester)?.pdfUrl
    }

    // --- Function for Publish Action ---
    fun publishTimetable() {
        val currentTimetableData = _uiState.value.timetableData
        if (currentTimetableData == null || currentTimetableData.isEmpty()) {
            Log.w("TimetableViewModel", "Publishing failed: No timetable data available to publish.")
            _uiState.update { it.copy(publishErrorMessage = "No timetable data to publish.", publishSuccessMessage = null) }
            return
        }

        Log.d("TimetableViewModel", "Initiating timetable publish action.")
        _uiState.update {
            it.copy(
                isPublishing = true,
                publishSuccessMessage = null,
                publishErrorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val timetableJsonString = gson.toJson(currentTimetableData)
                Log.d("TimetableViewModel", "Sending publish request with ${currentTimetableData.size} semesters.")
                val requestBody = timetableJsonString.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())

                val response = apiService.publishTimetable(requestBody)

                if (response.isSuccessful && response.body() != null) {
                    val publishResponse = response.body()!!
                    if (publishResponse.status == "success") {
                        Log.i("TimetableViewModel", "Publish successful: ${publishResponse.message}")
                        _uiState.update {
                            it.copy(
                                isPublishing = false,
                                publishSuccessMessage = publishResponse.message,
                                publishErrorMessage = null
                            )
                        }
                    } else {
                        //
                        val errorDetail = publishResponse.errors?.joinToString("\n") ?: publishResponse.message
                        Log.e("TimetableViewModel", "Publish failed (server-side error): $errorDetail")
                        _uiState.update {
                            it.copy(
                                isPublishing = false,
                                publishErrorMessage = "Publish failed: $errorDetail",
                                publishSuccessMessage = null
                            )
                        }
                    }
                } else {
                    //
                    val errorBody = response.errorBody()?.string() ?: "Unknown error during publish"
                    Log.e("TimetableViewModel", "Publish API Error ${response.code()}: $errorBody")
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            publishErrorMessage = "Publish failed: ${response.code()} - ${errorBody.take(150)}",
                            publishSuccessMessage = null
                        )
                    }
                }

            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string() ?: "Unknown HTTP error"
                Log.e("TimetableViewModel", "Publish HTTP Exception: ${e.code()}", e)
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        publishErrorMessage = "Publish failed (Network): ${e.code()} - ${errorBody.take(150)}",
                        publishSuccessMessage = null
                    )
                }
            } catch (e: IOException) {
                Log.e("TimetableViewModel", "Publish IO Exception", e)
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        publishErrorMessage = "Publish failed: Network connection issue.",
                        publishSuccessMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e("TimetableViewModel", "Unexpected error during publishing", e)
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        publishErrorMessage = "Publish failed: An unexpected error occurred.",
                        publishSuccessMessage = null
                    )
                }
            }
        }
    }

    /**
     * Clears any publish-related messages (success or error).
     * Can be called by the UI after the user has seen the message.
     */
    fun clearPublishMessages() {
        _uiState.update { it.copy(publishSuccessMessage = null, publishErrorMessage = null) }
    }
    // --------------------------------------
}