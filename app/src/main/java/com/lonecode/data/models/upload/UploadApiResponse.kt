package com.lonecode.data.models.upload

import com.google.gson.annotations.SerializedName

//data class UploadResponse(
//    @SerializedName("message") val message: String,
//    @SerializedName("job_id") val jobId: String,
//    @SerializedName("sem") val semesterType: String,
//    @SerializedName("uploaded_files_summary") val uploadedFilesSummary: Map<String, UploadedFileSummary>,
//    @SerializedName("ltp_load_status") val ltpLoadStatus: String, // "success", "error_file_not_found", etc.
//    // Use Map<String, Any> or a JsonObject if the structure inside ltp_data can vary widely.
//    // Using a specific type is better if the structure is consistent (like Map<String, SemesterLtpData>).
//    // Let's use Map<String, Any> for flexibility initially, then format it.
//    @SerializedName("ltp_data") val ltpData: Map<String, Any>? = null, // Nullable if load fails
//    @SerializedName("ltp_error_details") val ltpErrorDetails: String? = null // Nullable
//)


// This class represents the objects INSIDE the "ltp_data" array
data class SemesterLtpData(
    val semester: String,
    val subjects: List<SubjectLtpData>
)

// This class represents the objects INSIDE the "subjects" array
data class SubjectLtpData(
    val category: String,
    val lectures: Int,
    val name: String,
    val practicals: Int,
    val tutorials: Int,
    val type: String
)

// Update your main UploadResponse data class
data class UploadResponse(
    val message: String, // Matches JSON

    @SerializedName("ltp_load_status") // Use annotation to match JSON key
    val ltpLoadStatus: String?,         // Make nullable in case it's missing on error

    @SerializedName("ltp_data")         // Use annotation to match JSON key
    val ltpData: List<SemesterLtpData>?, // This is the List of custom objects

    @SerializedName("ltp_error_details") // Keep if it exists for error cases
    val ltpErrorDetails: String? = null
)

data class UploadedFileSummary(
    @SerializedName("original_name") val originalName: String,
    @SerializedName("saved_name") val savedName: String
)
// Matches the Flask error response JSON (basic example)
// You might need more specific error classes if backend returns different structures
data class ApiErrorResponse(
    val error: String,
    val ltpLoadStatus: String  // Optional: Filename involved in error
)