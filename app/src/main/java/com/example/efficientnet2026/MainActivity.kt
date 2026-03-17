package com.example.efficientnet2026



import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import android.graphics.ImageDecoder
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ClassifierScreen()
            }
        }
    }
}

@Composable
fun ClassifierScreen() {
    val context = LocalContext.current
    val helper = remember { ImageClassifierHelper(context) }

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var results by remember { mutableStateOf<List<Pair<String, Float>>>(emptyList()) }
    var status by remember { mutableStateOf("Pick an image to start.") }

    // Android 13+ Photo Picker
    val pickVisual = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedUri = uri
        if (uri != null) {
            val bmp = loadBitmap(context, uri)
            if (bmp != null) {
                val out = helper.classify(bmp)
                // Flatten top categories (MediaPipe already respects maxResults)
                val categories = out.classificationResult().classifications().firstOrNull()?.categories()
                results = categories?.map { it.categoryName() to it.score() } ?: emptyList()
                status = "Done."
            } else {
                status = "Failed to decode image."
            }
        } else {
            status = "No image selected."
        }
    }

    // Fallback for < Android 13
    val pickContent = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        pickedUri = uri
        if (uri != null) {
            val bmp = loadBitmap(context, uri)
            if (bmp != null) {
                val out = helper.classify(bmp)
                val categories = out.classificationResult().classifications().firstOrNull()?.categories()
                results = categories?.map { it.categoryName() to it.score() } ?: emptyList()
                status = "Done."
            } else status = "Failed to decode image."
        } else status = "No image selected."
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("On‑device Image Classifier", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Button(onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Native Photo Picker (Android 13+)
                pickVisual.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                // Back-compat
                pickContent.launch("image/*")
            }
        }) {
            Text("Select Image")
        }

        Spacer(Modifier.height(16.dp))

        pickedUri?.let { uri ->
            // Show the selected image
            Image(
                painter = rememberAsyncImagePainter(uri),
                contentDescription = null,
                modifier = Modifier.size(224.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(status, textAlign = TextAlign.Center)

        Spacer(Modifier.height(16.dp))
        if (results.isNotEmpty()) {
            Text("Top predictions:", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            for ((label, score) in results) {
                Text("• $label  (${String.format("%.1f", score * 100)}%)")
            }
        }
    }
}

private fun loadBitmap(context: android.content.Context, uri: Uri): android.graphics.Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (e: Exception) {
        null
    }
}