package com.ezvizwidget.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ezvizwidget.EzvizApp
import com.ezvizwidget.R
import com.ezvizwidget.data.CameraConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraListScreen() {
    val app = EzvizApp.instance
    val scope = rememberCoroutineScope()
    var cameras by remember { mutableStateOf<List<CameraConfig>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        try {
            val existing = app.cameraRepository.getCameras()
            val devices = app.apiClient.getDevices()
            cameras = devices.map { device ->
                val existingConfig = existing.firstOrNull { it.serial == device.serial }
                CameraConfig(
                    serial = device.serial,
                    ezvizName = device.ezvizName,
                    customName = existingConfig?.customName ?: device.ezvizName,
                    enabled = existingConfig?.enabled ?: true,
                )
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unknown error"
        }
        isLoading = false
    }

    LaunchedEffect(saved) {
        if (saved) {
            snackbarHostState.showSnackbar(context.getString(R.string.cameras_saved), duration = SnackbarDuration.Short)
            saved = false
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cameras_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isLoading && errorMessage == null && cameras.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        isSaving = true
                        scope.launch {
                            app.cameraRepository.saveCameras(cameras)
                            isSaving = false
                            saved = true
                        }
                    },
                    icon = {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.Check, contentDescription = null)
                        }
                    },
                    text = { Text(stringResource(R.string.cameras_save)) },
                )
            }
        },
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (errorMessage != null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else if (cameras.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.cameras_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cameras, key = { it.serial }) { camera ->
                    CameraRow(
                        camera = camera,
                        onUpdate = { updated ->
                            cameras = cameras.map {
                                if (it.serial == updated.serial) updated else it
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraRow(camera: CameraConfig, onUpdate: (CameraConfig) -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = camera.ezvizName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = camera.serial,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Switch(
                    checked = camera.enabled,
                    onCheckedChange = { onUpdate(camera.copy(enabled = it)) },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = camera.customName,
                onValueChange = { onUpdate(camera.copy(customName = it)) },
                label = { Text(stringResource(R.string.cameras_widget_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
