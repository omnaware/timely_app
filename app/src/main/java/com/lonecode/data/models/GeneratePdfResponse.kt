// data/models/GeneratePdfResponse.kt
package com.lonecode.data.models

import com.google.gson.annotations.SerializedName

// Represents the details for a single generated PDF in the response
data class PdfDetails(
    @SerializedName("pdf_generation_status") val pdfGenerationStatus: String?,
    @SerializedName("pdf_upload_status") val pdfUploadStatus: String?,
    @SerializedName("pdf_url") val pdfUrl: String?
)

// Represents the structure of the "pdf_details" object in the response
// Keys are semester names (e.g., "Eighth")
// Values are PdfDetails objects
data class PdfDetailsMap(
    val semesterPdfDetails: Map<String, PdfDetails> // Use Map<String, PdfDetails>
)

// Represents the overall response body structure
data class GeneratePdfResponse(
    @SerializedName("status") val status: String?, // e.g., "success", "partial_success_or_failure", "warning"
    @SerializedName("message") val message: String?,
    @SerializedName("pdf_details") val pdfDetails: Map<String, PdfDetails>? // Use Map directly
)