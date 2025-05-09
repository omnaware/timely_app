package com.lonecode.timetablecard.readonly

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lonecode.home.WeekdayTab
import com.lonecode.timetablecard.TimetableHeader // Re-use the existing header
import com.lonecode.timetablecard.OverlayMessageDisplay // Re-use overlay display
import com.lonecode.utils.DateUtils
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import com.lonecode.home.WeekdayTabBar
import com.lonecode.timetablecard.CustomDropdownMenu


@Composable
fun ReadOnlyTimetableScreenMain(
    readOnlyViewModel: ReadOnlyTimetableViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by readOnlyViewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = uiState.availableDays.indexOf(uiState.selectedDay).coerceAtLeast(0),
        pageCount = { uiState.availableDays.size }
    )
    val coroutineScope = rememberCoroutineScope()

    // Sync Pager -> ViewModel (Keep as is)
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            uiState.availableDays.getOrNull(pagerState.currentPage)?.let { dayFromPager ->
                if (dayFromPager != uiState.selectedDay) {
                    readOnlyViewModel.selectDay(dayFromPager)
                }
            }
        }
    }

    // Sync ViewModel -> Pager (Keep as is)
    LaunchedEffect(uiState.selectedDay) {
        val targetPage = uiState.availableDays.indexOf(uiState.selectedDay)
        if (targetPage != -1 && targetPage != pagerState.currentPage) {
            coroutineScope.launch {
                try { pagerState.animateScrollToPage(targetPage) }
                catch (e: Exception) { Log.e("ReadOnlyScreenMain", "Pager scroll error: ${e.message}") }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {

        Column(modifier = Modifier.fillMaxSize()) {

            ReadOnlyTimetableHeader(
                semesterList = uiState.semesters,
                selectedSemester = uiState.selectedSemester,
                onSemesterChange = readOnlyViewModel::selectSemester,
                selectedDay = uiState.selectedDay,
                onDaySelected = readOnlyViewModel::selectDay,

            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val isSelectedPage = uiState.availableDays.getOrNull(page) == uiState.selectedDay
                    if (isSelectedPage) {
                        // --- Call the ReadOnlyTimetableScreen ---
                        ReadOnlyTimetableScreen(
                            timeSlots = uiState.timeSlots,
                            isLoading = uiState.isLoading,
                            // Keep horizontal padding for the list content itself
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        )
                    } else {
                        Box(Modifier.fillMaxSize()) // Placeholder
                    }
                }
                // --- Loading Indicator ---
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        } // End Main Column

        // --- Overlay Message
        OverlayMessageDisplay(
            message = uiState.overlayMessage,
            onDismiss = readOnlyViewModel::dismissOverlayMessage
        )

    } // End Outer Box
}
@Composable
fun ReadOnlyTimetableHeader(
    semesterList: List<String>,
    selectedSemester: String,
    onSemesterChange: (String) -> Unit,
    selectedDay: WeekdayTab,
    onDaySelected: (WeekdayTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Reduced vertical padding, keep horizontal for screen edges
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Row to push the dropdown to the end (right)

        WeekdayTabBar(
            modifier = Modifier.fillMaxWidth(),
            selectedTab = selectedDay,
            onTabSelected = onDaySelected
        )
        Spacer(modifier = Modifier.height(12.dp)) // Space between dropdown and tabs

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End, // Align content to the right
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Use your existing CustomDropdownMenu
            CustomDropdownMenu(
                items = semesterList,
                selectedItem = selectedSemester,
                onItemSelected = onSemesterChange,
                placeholder = "Semester", // Or keep original placeholder
                modifier = Modifier.width(140.dp) // Adjust width as needed
            )
        }
    }
}
