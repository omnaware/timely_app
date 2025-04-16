package com.lonecode.data.models.upload

import com.google.gson.annotations.SerializedName

data class UploadResponse(
    @SerializedName("message") val message: String,
    @SerializedName("job_id") val jobId: String,
    @SerializedName("sem") val semesterType: String,
    @SerializedName("uploaded_files_summary") val uploadedFilesSummary: Map<String, UploadedFileSummary>,
    @SerializedName("ltp_load_status") val ltpLoadStatus: String, // "success", "error_file_not_found", etc.
    // Use Map<String, Any> or a JsonObject if the structure inside ltp_data can vary widely.
    // Using a specific type is better if the structure is consistent (like Map<String, SemesterLtpData>).
    // Let's use Map<String, Any> for flexibility initially, then format it.
    @SerializedName("ltp_data") val ltpData: Map<String, Any>? = null, // Nullable if load fails
    @SerializedName("ltp_error_details") val ltpErrorDetails: String? = null // Nullable
)

data class UploadedFileSummary(
    @SerializedName("original_name") val originalName: String,
    @SerializedName("saved_name") val savedName: String
)
// Matches the Flask error response JSON (basic example)
// You might need more specific error classes if backend returns different structures
data class ApiErrorResponse(
    val error: String,
    val field: String? = null,    // Optional: Field causing error (e.g., "sem", "sem4_file")
    val missing: List<String>? = null, // Optional: List of missing files
    val filename: String? = null // Optional: Filename involved in error
)