package com.lonecode.timetablecard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lonecode.home.WeekdayTab
import com.lonecode.home.WeekdayTabBar

@Composable
fun TimetableHeader(
    selectedDate: String,
    semesterList: List<String>,
    selectedSemester: String,
    onSemesterChange: (String) -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    selectedDay: WeekdayTab,
    onDaySelected: (WeekdayTab) -> Unit,
    onUploadClick: () -> Unit
) {


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {

        // 🔹 Top Row: Date on left, arrows + custom dropdown on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousClick) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Previous Day")
                }

                // custom dropdown for semester selection
                CustomDropdownMenu(
                    items = semesterList,
                    selectedItem = selectedSemester,
                    onItemSelected = onSemesterChange,
                    placeholder = "Select Semester",
                    modifier = Modifier.width(140.dp)
                )

                IconButton(onClick = onNextClick) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Next Day")
                }
            }
            OutlinedButton(onClick = onUploadClick) {
                Text(
                    text = "Update",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Card for Instructions
//        Card (
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
//            modifier = Modifier.fillMaxWidth(),
//            shape = RoundedCornerShape(12.dp),
//            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
//        ) {
//            Text(
//                text = "Drag and drop classes to rearrange your timetable. Click on empty slots to add new classes.",
//                modifier = Modifier.padding(16.dp),
//                style = MaterialTheme.typography.bodyMedium,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//        }

//        Spacer(modifier = Modifier.height(16.dp))

        // custom tab bar for weekdays
        WeekdayTabBar(
            modifier = Modifier.fillMaxWidth(),
            selectedTab = selectedDay,
            onTabSelected = onDaySelected
        )
    }
}
