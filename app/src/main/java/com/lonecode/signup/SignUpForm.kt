package com.lonecode.signup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack // For Back button
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.R // Make sure this path is correct
import com.lonecode.input.InputField // Make sure this path is correct

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun SignupForm(
    viewModel: SignUpViewModel = viewModel(),
    navController: NavController? // Used for navigating back to login
) {
    val state by viewModel.state // Use 'by' delegate for cleaner access
    val scrollState = rememberScrollState()

    // Navigate back to login on successful signup
    LaunchedEffect(state.signupSuccess) {
        if (state.signupSuccess == true) {
            // Optional: Show a success message via overlay first
            navController?.navigate("login") {
                popUpTo("signup") { inclusive = true } // Remove signup from back stack
            }
            viewModel.onSignupSuccessAcknowledged() // Reset flag
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Account - Step ${state.currentStep} of 2") },
                navigationIcon = {
                    // Show back button only on step 2
                    if (state.currentStep > 1) {
                        IconButton(onClick = viewModel::goToPreviousStep) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // Apply padding from Scaffold
                .padding(horizontal = 16.dp) // Add horizontal padding for content
                .verticalScroll(scrollState), // Make content scrollable
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            Spacer(Modifier.height(24.dp))

            // Display error message if present
            AnimatedVisibility(visible = state.errorMessage != null) {
                state.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Animated content switching between steps
            AnimatedContent(
                targetState = state.currentStep,
                transitionSpec = {
                    // Slide in from right, slide out to left for forward
                    if (targetState > initialState) {
                        slideInHorizontally { width -> width } + fadeIn() with
                                slideOutHorizontally { width -> -width } + fadeOut()
                    } else {
                        // Slide in from left, slide out to right for backward
                        slideInHorizontally { width -> -width } + fadeIn() with
                                slideOutHorizontally { width -> width } + fadeOut()
                    }.using(SizeTransform(clip = false)) // Prevent clipping during transition
                }
            ) { targetStep ->
                if (targetStep == 1) {
                    Step1Form(state = state, viewModel = viewModel)
                } else {
                    Step2Form(state = state, viewModel = viewModel)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Buttons (Conditionally displayed based on step)
            if (state.currentStep == 1) {
                Button(
                    onClick = viewModel::goToNextStep, // Calls validation internally
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !state.isLoading, // Disable while loading (though not relevant on step 1)
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Next", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else { // Step 2 Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween // Or Arrangement.End if only signup
                ) {
                    // Optional Back Button (already handled by TopAppBar)
                    /* OutlinedButton(
                        onClick = viewModel::goToPreviousStep,
                        modifier = Modifier.height(50.dp).weight(1f).padding(end = 4.dp),
                        enabled = !state.isLoading
                    ) {
                        Text("Back")
                    } */
                    Button(
                        onClick = viewModel::signup, // Final signup call
                        modifier = Modifier.fillMaxWidth().height(50.dp), //.weight(1f).padding(start = 4.dp),
                        enabled = !state.isLoading, // Disable while signing up
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isLoading) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Signing Up...", fontSize = 16.sp, color = Color.White)
                        } else {
                            Text("Sign Up", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sign In Link
            Row(modifier = Modifier.padding(bottom = 24.dp)) {
                Text("Already have an account?", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sign in",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { navController?.navigate("login") }
                )
            }
        } // End Column
    } // End Scaffold
}


// --- Step 1 Form Composable ---
@Composable
private fun Step1Form(state: SignupState, viewModel: SignUpViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Role Radio Buttons
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            listOf("Student", "Professor").forEach { role -> // Use actual roles needed
                Row(
                    modifier = Modifier
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() })
                        { viewModel.onRoleChange(role) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = role == state.role, onClick = { viewModel.onRoleChange(role) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Text(role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Name
        InputField(
            value = state.name, onValueChange = viewModel::onNameChange, hint = "Full Name",
            leadingIcon = R.drawable.ic_profile // Example icon
        )
        Spacer(Modifier.height(10.dp))

        // Email
        InputField(
            value = state.email, onValueChange = viewModel::onEmailChange, hint = "Email Address",
            leadingIcon = R.drawable.ic_email
        )
        Spacer(Modifier.height(10.dp))

        // Password
        InputField(
            value = state.password, onValueChange = viewModel::onPasswordChange, hint = "Password",
            leadingIcon = R.drawable.ic_passs, // Example icon
            isPassword = true
        )
        Spacer(Modifier.height(10.dp))

        // Confirm Password
        InputField(
            value = state.confirmPassword, onValueChange = viewModel::onConfirmPasswordChange, hint = "Confirm Password",
            leadingIcon = R.drawable.ic_passs, // Example icon
            isPassword = true
        )
    }
}

// --- Step 2 Form Composable ---
@Composable
private fun Step2Form(state: SignupState, viewModel: SignUpViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // ABC/Faculty ID
        InputField(
            value = state.abcId, onValueChange = viewModel::onAbcIdChange, hint = "ABC ID / Faculty ID",
            leadingIcon = R.drawable.ic_timetable // Example icon
        )
        Spacer(Modifier.height(10.dp))

        // Conditional Fields for Student
        AnimatedVisibility(visible = state.role == "Student") {
            Column {
                // Roll No
                InputField(
                    value = state.rollNo, onValueChange = viewModel::onRollNoChange, hint = "Roll Number",
                    leadingIcon = R.drawable.ic_profile // Example icon
                )
                Spacer(Modifier.height(10.dp))

                // Department
                InputField(
                    value = state.department, onValueChange = viewModel::onDepartmentChange, hint = "Department",
                    leadingIcon = R.drawable.ic_dashboard // Example icon
                )
                Spacer(Modifier.height(10.dp))

                // Semester
                InputField(
                    value = state.semester, onValueChange = viewModel::onSemesterChange, hint = "Semester (e.g., 1, 2...)",
                    leadingIcon = R.drawable.ic_profile // Example icon
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        // Profile Pic URL (Optional)
        InputField(
            value = state.profilePicUrl, onValueChange = viewModel::onProfilePicUrlChange, hint = "Profile Picture URL (Optional)",
            leadingIcon = R.drawable.ic_profile // Example icon
        )
    }
}