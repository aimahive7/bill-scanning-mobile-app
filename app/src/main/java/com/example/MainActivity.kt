package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.repository.BillRepository
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedBillEditScreen
import com.example.ui.screens.TablePreviewScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.BillViewModel
import com.example.ui.viewmodel.BillViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize persistent storage and MVVM architecture components
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = BillRepository(database.billDao())
        val viewModelFactory = BillViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[BillViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val context = LocalContext.current

                // Setup runtime permissions prechecks
                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (isGranted) {
                        Toast.makeText(context, "Camera permission granted. You can scan receipts!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Camera permission is required to directly scan bills.", Toast.LENGTH_LONG).show()
                    }
                }

                LaunchedEffect(Unit) {
                    // Check camera permission on launch
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("home") {
                        HomeScreen(
                            viewModel = viewModel,
                            onNavigateToDraftPreview = {
                                navController.navigate("draft_preview")
                            },
                            onNavigateToBillDetail = {
                                navController.navigate("saved_detail")
                            }
                        )
                    }

                    composable("draft_preview") {
                        TablePreviewScreen(
                            viewModel = viewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("saved_detail") {
                        SavedBillEditScreen(
                            viewModel = viewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
