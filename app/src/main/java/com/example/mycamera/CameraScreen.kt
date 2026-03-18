package com.example.mycamera

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.PendingRecording
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale

enum class CaptureMode {
    PHOTO, VIDEO
}

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var captureMode by remember { mutableStateOf(CaptureMode.PHOTO) }
    var isRecording by remember { mutableStateOf(false) }

    LaunchedEffect(previewView, lensFacing) {
        val pv = previewView ?: return@LaunchedEffect
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()

        val preview = Preview.Builder().build().also {
            it.surfaceProvider = pv.surfaceProvider
        }

        val image = ImageCapture.Builder().build()
        imageCapture = image

        val recorder = Recorder.Builder()
            .setQualitySelector(
                QualitySelector.from(
                    Quality.HD,
                    FallbackStrategy.higherQualityOrLowerThan(Quality.HD)
                )
            )
            .build()

        val video = VideoCapture.withOutput(recorder)
        videoCapture = video

        val selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                image,
                video
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Camera bind failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).also {
                    previewView = it
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { captureMode = CaptureMode.PHOTO },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (captureMode == CaptureMode.PHOTO) Color(0xFF1976D2) else Color.DarkGray,
                        contentColor = Color.White
                    )
                ) {
                    Text("Photo")
                }

                Button(
                    onClick = { captureMode = CaptureMode.VIDEO },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (captureMode == CaptureMode.VIDEO) Color(0xFFD32F2F) else Color.DarkGray,
                        contentColor = Color.White
                    )
                ) {
                    Text("Video")
                }

                Button(onClick = {
                    lensFacing =
                        if (lensFacing == CameraSelector.LENS_FACING_BACK)
                            CameraSelector.LENS_FACING_FRONT
                        else
                            CameraSelector.LENS_FACING_BACK
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.DarkGray,
                        contentColor = Color.White
                    )
                ) {
                    Text("Flip")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                when (captureMode) {
                    CaptureMode.PHOTO -> {
                        IconButton(
                            onClick = {
                                takePhoto(
                                    context = context,
                                    imageCapture = imageCapture
                                )
                            },
                            modifier = Modifier.size(width = 180.dp, height = 75.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.outline_circle_circle_24),
                                contentDescription = "Take Photo",
                                tint = Color.White,
                                modifier = Modifier.size(68.dp)
                            )
                        }
                    }

                    CaptureMode.VIDEO -> {
                        IconButton(
                            onClick = {
                                if (isRecording) {
                                    recording?.stop()
                                    recording = null
                                    isRecording = false
                                } else {
                                    val newRecording = startVideoRecording(
                                        context = context,
                                        videoCapture = videoCapture,
                                        onRecordingStateChanged = { recordingState ->
                                            isRecording = recordingState
                                        }
                                    )
                                    recording = newRecording
                                }
                            },
                            modifier = Modifier.size(width = 180.dp, height = 75.dp)
                        ) {
                            if (isRecording) {
                                Icon(
                                    painter = painterResource(id = R.drawable.baseline_stop_24),
                                    contentDescription = "Take Photo",
                                    tint = Color.Red,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .border(
                                            width = 2.dp,
                                            color = Color.White,
                                            shape = CircleShape)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = R.drawable.baseline_circle_24),
                                    contentDescription = "Take Photo",
                                    tint = Color.Red,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .border(
                                            width = 2.dp,
                                            color = Color.White,
                                            shape = CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun takePhoto(
    context: android.content.Context,
    imageCapture: ImageCapture?
) {
    val capture = imageCapture ?: return

    val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        .format(System.currentTimeMillis())

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "IMG_$name")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/CameraXApp"
            )
        }
    }

    val outputOptions = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        contentValues
    ).build()

    capture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                Toast.makeText(
                    context,
                    "Image saved successfully",
                    Toast.LENGTH_SHORT
                ).show()
            }

            override fun onError(exception: ImageCaptureException) {
                Toast.makeText(
                    context,
                    "Image capture failed: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    )
}

@Suppress("MissingPermission")
private fun startVideoRecording(
    context: android.content.Context,
    videoCapture: VideoCapture<Recorder>?,
    onRecordingStateChanged: (Boolean) -> Unit
): Recording? {
    val capture = videoCapture ?: return null

    val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        .format(System.currentTimeMillis())

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "VID_$name")
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                Environment.DIRECTORY_MOVIES + "/CameraXApp"
            )
        }
    }

    val mediaStoreOutputOptions = MediaStoreOutputOptions.Builder(
        context.contentResolver,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    )
        .setContentValues(contentValues)
        .build()

    val pendingRecording: PendingRecording =
        capture.output
            .prepareRecording(context, mediaStoreOutputOptions)
            .withAudioEnabled()

    return pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
        when (event) {
            is VideoRecordEvent.Start -> {
                onRecordingStateChanged(true)
                Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
            }

            is VideoRecordEvent.Finalize -> {
                onRecordingStateChanged(false)
                if (event.hasError()) {
                    Toast.makeText(
                        context,
                        "Recording error: ${event.error}",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Video saved successfully",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}