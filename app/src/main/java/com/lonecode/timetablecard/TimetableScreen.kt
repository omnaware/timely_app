package com.lonecode.timetablecard // Ensure correct package

// --- Placeholder / Utility Imports (Ensure these exist) ---
// import com.lonecode.alert.DismissibleMessageCard // Your message card - PROVIDE IMPLEMENTATION
// NEW Import for the Download Semester Dialog
// Ensure your utility imports are correct

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.timetable.TimetableScreen
import com.lonecode.alert.AddEditClassDialog
import com.lonecode.alert.DismissibleMessageCard
import com.lonecode.timetablecard.dialogs.RemoveClassDialog
import com.lonecode.utils.DateUtils
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext

// Use OptIn if TimetableHeader or other components require it
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreenMain(
    timetableViewModel: TimetableViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by timetableViewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = uiState.availableDays.indexOf(uiState.selectedDay).coerceAtLeast(0),
        pageCount = { uiState.availableDays.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val addMsgBgColor = MaterialTheme.colorScheme.secondaryContainer
    val addMsgTextColor = MaterialTheme.colorScheme.onSecondaryContainer
    val editMsgBgColor = MaterialTheme.colorScheme.tertiaryContainer
    val editMsgTextColor = MaterialTheme.colorScheme.onTertiaryContainer
    val deleteMsgBgColor = MaterialTheme.colorScheme.errorContainer
    val deleteMsgTextColor = MaterialTheme.colorScheme.onErrorContainer
    val dropMsgBgColor = MaterialTheme.colorScheme.primaryContainer
    val dropMsgTextColor = MaterialTheme.colorScheme.onPrimaryContainer
    val errorMsgBgColor = MaterialTheme.colorScheme.errorContainer
    val errorMsgTextColor = MaterialTheme.colorScheme.onErrorContainer
    val downloadSuccessBg = Color.Green.copy(alpha = 0.2f) // Example
    val downloadSuccessText = Color.Black // Example
    val downloadErrorBg = Color.Red.copy(alpha = 0.2f) // Example
    val downloadErrorText = Color.White // Example
    val downloadNotFoundBg = Color(0xFFFFA726).copy(alpha = 0.2f) // Orange
    val downloadNotFoundText = Color.Black

    // Sync Pager -> ViewModel
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            uiState.availableDays.getOrNull(pagerState.currentPage)?.let { dayFromPager ->
                if (dayFromPager != uiState.selectedDay) {
                    timetableViewModel.selectDay(dayFromPager)
                }
            }
        }
    }

    // Sync ViewModel -> Pager
    LaunchedEffect(uiState.selectedDay) {
        val targetPage = uiState.availableDays.indexOf(uiState.selectedDay)
        if (targetPage != -1 && targetPage != pagerState.currentPage) {
            coroutineScope.launch {
                try { pagerState.animateScrollToPage(targetPage) }
                catch (e: Exception) { Log.e("TimetableScreenMain", "Pager scroll error: ${e.message}") }
            }
        }
    }
    LaunchedEffect(timetableViewModel.uiEvents) {
        timetableViewModel.uiEvents.collect { event ->
            when (event) {
                is TimetableUiEvent.OpenUrl -> {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(event.url))
                        context.startActivity(intent)
                        Log.d("TimetableScreenMain", "Opened URL in browser: ${event.url}")
                    } catch (e: Exception) {
                        Log.e("TimetableScreenMain", "Failed to open URL in browser: ${e.message}", e)
                        // Optionally show an error message if browser cannot be opened
                        timetableViewModel.showOverlayMessage("Could not open browser.", errorMsgBgColor, errorMsgTextColor)
                    }
                }
                // Handle other event types here if you add them
            }
        }
    }


    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {

            TimetableHeader( // Use your actual Header Composable
                selectedDate = DateUtils.getTodayFormatted(),
                semesterList = uiState.semesters,
                selectedSemester = uiState.selectedSemester,
                selectedDay = uiState.selectedDay,
                onSemesterChange = timetableViewModel::selectSemester,
                onPreviousClick = timetableViewModel::selectPreviousSemester,
                onNextClick = timetableViewModel::selectNextSemester,
                onDaySelected = timetableViewModel::selectDay,
                onUploadClick = timetableViewModel::onDownloadClick
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Content Area with Pager
            Box(modifier = Modifier.weight(1f)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    // Render content only for the active page (optimization)
                    val isSelectedPage = uiState.availableDays.getOrNull(page) == uiState.selectedDay
                    if (isSelectedPage) {
                        TimetableScreen( // Inner screen with LazyColumn
                            timeSlots = uiState.timeSlots,
                            isLoading = uiState.isLoading, // Use the correct loading state for the list data
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            // Pass the CORRECTED ViewModel functions
                            onAddClick = timetableViewModel::onAddSlotClicked,
                            onEditClick = timetableViewModel::onEditSlotClicked, // Passes (Course, TimeSlot)
                            onDeleteClick = timetableViewModel::onDeleteSlotClicked, // Passes (Course, TimeSlot)
                            onDrop = { fromIndex, toIndex ->
                                timetableViewModel.moveOrSwapSlotItem(fromIndex, toIndex,
                                    bgColor = dropMsgBgColor, textColor = dropMsgTextColor,errorMsgBgColor,errorMsgTextColor)
                            } // Passes (Int, Int)
                        )
                    } else {
                        Box(Modifier.fillMaxSize()) // Placeholder for non-visible pages
                    }
                }
                // Overlay loading indicator if main data is loading
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            } // End Content Area Box
        } // End Main Column

        // --- Dialogs ---
        AddEditClassDialog( // Ensure this import is correct
            showDialog = uiState.showAddEditDialog,
            mode = uiState.dialogMode,
            targetTimeSlot = uiState.dialogTargetSlot,
            semester = uiState.selectedSemesterNumber, // Use helper from UiState
            lectureTypes = uiState.lectureTypes, // Pass data from UiState
            subjects = uiState.subjects,
            professors = uiState.professors,
            initialData = uiState.dialogInitialData,
            isSaving = uiState.isSavingSlot, // Pass saving indicator state
            onSave = timetableViewModel::saveSlot, // Connect ViewModel function
            onDismiss = timetableViewModel::dismissAddEditDialog // Connect ViewModel function
        )
        RemoveClassDialog( // Ensure this import is correct
            showDialog = uiState.showDeleteConfirmationDialog,
            timeSlot = uiState.slotToDelete,
            semester = uiState.selectedSemesterNumber,
            onConfirm = timetableViewModel::confirmDeleteSlot, // Connect ViewModel function
            onDismiss = timetableViewModel::dismissDeleteDialog // Connect ViewModel function
            // Optional: Pass uiState.isDeletingSlot to show loading in dialog
        )
        DownloadTimetableDialog( // Or whatever the Composable is named
            showDialog = uiState.showDownloadSemesterDialog,
            semesters = uiState.semesters,
            onSemesterSelected = timetableViewModel::onSemesterSelectedForDownload, // <-- Use the new function name
            onDismiss = timetableViewModel::dismissDownloadSemesterDialog
        )

        // --- Overlay Message ---
        OverlayMessageDisplay( // Ensure this composable exists
            message = uiState.overlayMessage,
            onDismiss = timetableViewModel::dismissOverlayMessage
        )

    } // End Outer Box
}


// --- OverlayMessageDisplay Composable --- (Keep your actual implementation)
@Composable
fun BoxScope.OverlayMessageDisplay(message: TimetableOverlayMessage?, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(16.dp).zIndex(10f),
        enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()
    ) {
        message?.let { msg ->
            DismissibleMessageCard( // Use your actual card composable
                message = msg.text,
                backgroundColor = msg.backgroundColor,
                textColor = msg.textColor,
                onDismiss = onDismiss
            )
        }
    }
}