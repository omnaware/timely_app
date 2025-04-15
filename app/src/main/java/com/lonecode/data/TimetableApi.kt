package com.lonecode.data

import com.lonecode.data.models.AddSlotResponse
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.SubjectApiResponse
import com.lonecode.data.models.auth.SignUpRequest
import com.lonecode.data.models.auth.SignUpResponse
import com.lonecode.data.models.notification.NotificationDto
import com.lonecode.data.models.timetable.Slot
import com.lonecode.notification.MsgData
import com.lonecode.notification.NotificationRequest
import com.lonecode.notification.NotificationResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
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
}