package com.example.timetable // Or your relevant package

import androidx.compose.ui.graphics.Color
import com.lonecode.home.WeekdayTab

// --- Sealed Course Definition ---
sealed class Course {
    abstract val id: String
    abstract val location: String
    abstract val color: Color

    data class Theory(
        override val id: String,
        val name: String,
        val code: String,
        val professor: String,
        override val location: String,
        override val color: Color
    ) : Course()

    data class Lab(
        override val id: String,
        val batch1Subject: String,
        val batch1Professor: String, // Stores Prof Code
        val batch1SubjectCode: String?, // Store if potentially different
        val batch1BatchIdentifier: String, // <<< ADDED: Store "Batch1" or actual API value

        val batch2Subject: String,
        val batch2Professor: String, // Stores Prof Code
        val batch2SubjectCode: String?, // Store if potentially different
        val batch2BatchIdentifier: String, // <<< ADDED: Store "Batch2" or actual API value

        override val location: String,
        override val color: Color
    ) : Course()
}

// --- TimeSlot ---
data class TimeSlot(
    val id: String,
    val startTime: String,
    val endTime: String,
    val course: Course? = null,
    val day: WeekdayTab
)


// --- Course Definitions (Define courses once for reusability) ---
object Courses {

    // Sem 4 Theories
    val MATH201 = Course.Theory(
        id = "C-MATH201",
        name = "Linear Algebra",
        code = "M-III",
        professor = "Dr. Gupta",
        location = "Room 102",
        color = Color(0xFFA569BD)
    )

    val CS201 = Course.Theory(
        id = "C-CS201",
        name = "Data Structures",
        code = "CS201",
        professor = "Prof. Mehta",
        location = "Room 110",
        color = Color(0xFF48C9B0)
    )

    val ENG201 = Course.Theory(
        id = "C-ENG201",
        name = "Technical Writing",
        code = "ENG201",
        professor = "Dr. Rao",
        location = "Room 105",
        color = Color(0xFF85C1E9)
    )

    // Sem 4 Lab
//    val DS_LAB = Course.Lab(
//        id = "L-DS201",
//        batch1Subject = "Data Structures",
//        batch1Professor = "Prof. Mehta",
//        batch2Subject = "Data Structures",
//        batch2Professor = "Prof. Singh",
//        location = "Lab A",
//        color = Color(0xFFE67E22)
//    )

    // Sem 6 Theories
    val CS301 = Course.Theory(
        id = "C-CS301",
        name = "Operating Systems",
        code = "CS301",
        professor = "Dr. Nair",
        location = "Room 203",
        color = Color(0xFF52BE80)
    )

    val MATH301 = Course.Theory(
        id = "C-MATH301",
        name = "Probability",
        code = "MATH301",
        professor = "Dr. Roy",
        location = "Room 204",
        color = Color(0xFFBB8FCE)
    )

    // Sem 6 Lab
//    val OS_DB_LAB = Course.Lab(
//        id = "L-CS302",
//        batch1Subject = "OS Lab",
//        batch1Professor = "Dr. Nair",
//        batch2Subject = "DB Lab",
//        batch2Professor = "Prof. Khan",
//        location = "Lab C",
//        color = Color(0xFFEC7063)
//    )

    // Sem 8 Theories
    val PROJ499 = Course.Theory(
        id = "C-PROJ499",
        name = "Senior Project I",
        code = "PROJ499",
        professor = "Dr. Shah",
        location = "Proj Lab",
        color = Color(0xFFC94CE0)
    )

    val ADV450 = Course.Theory(
        id = "C-ADV450",
        name = "Advanced Topics",
        code = "ADV450",
        professor = "Dr. Banerjee",
        location = "Room 305",
        color = Color(0xFFEC417B)
    )

    val SEM400 = Course.Theory(
        id = "C-SEM400",
        name = "Department Seminar",
        code = "SEM400",
        professor = "Prof. Iyer",
        location = "Auditorium",
        color = Color(0xFF42E0D0)
    )
}


// --- Default Sample Timetable Data ---
