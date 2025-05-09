package com.lonecode.data

import com.lonecode.data.models.AddSlotResponse
import com.lonecode.data.models.GeneratePdfRequestCorrected
import com.lonecode.data.models.GeneratePdfResponse
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.SubjectApiResponse
import com.lonecode.data.models.auth.SignUpRequest
import com.lonecode.data.models.auth.SignUpResponse
import com.lonecode.data.models.notification.NotificationDto
import com.lonecode.data.models.timetable.PublishTimetableResponse
import com.lonecode.data.models.timetable.Slot
import com.lonecode.data.models.timetable.SwapRequest
import com.lonecode.data.models.timetable.SwapResponse
import com.lonecode.data.models.upload.GenerateTimetableRequest
import com.lonecode.data.models.upload.GenerateTimetableResponse
import com.lonecode.data.models.upload.UploadResponse
import com.lonecode.notification.MsgData
import com.lonecode.notification.NotificationRequest
import com.lonecode.notification.NotificationResponse
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface TimetableApi {
    @POST("auth/register")
    suspend fun signup(@Body SignupRequest: SignUpRequest): Result<SignUpResponse>

    @GET("timetable/get-timetable")
    suspend fun getTimetableForDay(
        @Query("semester") semester: String,
        @Query("day") day: String
    ): List<Slot>


    @GET("api/professors")
    suspend fun getProfessors(): List<ProfessorModel>

    @GET("api/subjects")
    suspend fun getSubjectsForSemester(@Query("sem") semester: Int): SubjectApiResponse

    @POST("timetable/delete-slot") // Keep the base path
    suspend fun deleteSlot(
        @Body slotToDelete: Slot // Use the correct model here
    ): Response<Unit>

    @POST("timetable/add-slot")
    suspend fun addSlot(@Body newSlot: Slot): Response<AddSlotResponse>
    @PUT("timetable/update-slot")
    suspend fun updateSlot(@Body slotToUpdate: Slot): Response<AddSlotResponse>

    @GET("notification/notifications")
    suspend fun getNotifications(): List<NotificationDto>

    @POST("/notification/send-notification")
    suspend fun sendNotification(
        @Body request: NotificationRequest
    ): Response<NotificationResponse>

    @POST("notification/delete-notification")
    suspend fun deleteNotification(
        @Body request: MsgData
    )

//    for  uploading the files to get the ai-generated timetables
    @Multipart
    @POST("test/extract_ltp") // Match your Flask blueprint route: /test/upload
    suspend fun uploadFiles(
    @Part("sem") semesterType: RequestBody, // "even" or "odd"
    @Part files: List<MultipartBody.Part> // List of file parts
    ): Response<UploadResponse>

    @POST("timetable/generate-timetable") // Adjust path if your blueprint prefix differs
    suspend fun generateTimetable(
        @Body request: GenerateTimetableRequest // Send request object in the body
    ): Response<GenerateTimetableResponse>

    @POST("timetable/swap-time-slots")
    suspend fun swapTimetableSlots(
        @Body swapPayload: SwapRequest
    ): Response<SwapResponse>

    @DELETE("notification/{id}")
    suspend fun deleteNotificationById(@Path("id") notificationId: String): Response<Unit>

    @Headers("Content-Type: application/json") // Important for RequestBody
    @POST("timetable/insert-timetable")
    suspend fun publishTimetable(
        @Body requestBody: RequestBody // Change parameter type to RequestBody
    ): Response<PublishTimetableResponse>

    @POST("/timetable/generate_combined_timetable") // <-- Use the exact backend route path
    suspend fun generateIndividualTimetables(
        @Body requestBody: GeneratePdfRequestCorrected // <-- Send the request body model
    ): Response<GeneratePdfResponse>
}
