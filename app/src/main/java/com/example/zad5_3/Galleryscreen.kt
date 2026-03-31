package com.example.zad5_3

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(viewModel: GalleryViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Храним URI для передачи камере (создаётся перед запуском камеры)
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    // Загружаем список фото один раз при запуске
    LaunchedEffect(Unit) {
        viewModel.loadPhotos(context)
    }

    // Лаунчер камеры — вызывается после получения разрешения
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            viewModel.onPhotoCaptured()
        }
    }

    // Лаунчер запроса разрешения на камеру
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = viewModel.createPhotoUri(context)
            pendingUri = uri
            uri?.let { cameraLauncher.launch(it) }
        }
    }

    fun launchCamera() {
        val cameraPermission = Manifest.permission.CAMERA
        if (ContextCompat.checkSelfPermission(context, cameraPermission)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val uri = viewModel.createPhotoUri(context)
            pendingUri = uri
            uri?.let { cameraLauncher.launch(it) }
        } else {
            permissionLauncher.launch(cameraPermission)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Моя галерея") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { launchCamera() }) {
                Icon(Icons.Filled.Add, contentDescription = "Сделать фото")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->

        if (viewModel.photos.isEmpty()) {
            // Пустой экран
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
q                    Text(
                        text = "У вас пока нет фото",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { launchCamera() }) {
                        Text("Сделать первое фото")
                    }
                }
            }
        } else {
            // Сетка фото — 3 колонки
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(viewModel.photos) { file ->
                    PhotoItem(
                        file = file,
                        onExport = {
                            val success = viewModel.exportToGallery(context, file)
                            scope.launch {
                                if (success) {
                                    snackbarHostState.showSnackbar("Фото добавлено в галерею")
                                } else {
                                    snackbarHostState.showSnackbar("Ошибка экспорта")
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoItem(file: File, onExport: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(Color.LightGray)
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = file),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Кнопка меню (три точки сверху справа)
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            IconButton(onClick = { showMenu = true }) {
                Text(
                    text = "⋮",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Экспортировать в галерею") },
                    onClick = {
                        showMenu = false
                        onExport()
                    }
                )
            }
        }
    }
}