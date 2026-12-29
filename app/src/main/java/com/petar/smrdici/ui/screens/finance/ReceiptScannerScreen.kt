package com.petar.smrdici.ui.screens.finance

import android.Manifest
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.petar.smrdici.util.ReceiptCategoryMapper
import com.petar.smrdici.util.ReceiptUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "ReceiptScanner"

@OptIn(ExperimentalGetImage::class)
@Composable
fun ReceiptScannerScreen(
    onReceiptScanned: (merchant: String, roundedAmount: Double, category: String, source: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    // Stanja za dozvolu, obradu i statusnu poruku
    var hasCameraPermission by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Преузимање података са Пореске...") }

    // Sprečava višestruko okidanje skeniranja
    val isScanningLocked = remember { AtomicBoolean(false) }

    // Provera i zahtevanje dozvole za kameru
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Prikaz poruke ako dozvola nije odobrena
    if (!hasCameraPermission) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Потребна је дозвола за камеру за скенирање рачуна.")
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Prikaz kamere i obrada slika
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture: ListenableFuture<ProcessCameraProvider> =
                    ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    // Podešavanje rezolucije za optimalnu detekciju QR koda
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                android.util.Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    // Konfiguracija analize slika sa kamere
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    // Podešavanje ML Kit skenera samo za QR kodove
                    val barcodeOptions = BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build()

                    val barcodeScanner = BarcodeScanning.getClient(barcodeOptions)

                    // Analiza svakog frejma iz kamere
                    imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                        val mediaImage = imageProxy.image

                        if (mediaImage == null || isScanningLocked.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )

                        // Detekcija QR koda
                        barcodeScanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                for (barcode in barcodes) {
                                    val rawValue = barcode.rawValue ?: ""
                                    val lowerValue = rawValue.lowercase()

                                    // Validacija da li je QR kod sa fiskalnog računa
                                    if (lowerValue.contains("purs.gov.rs") || lowerValue.contains("suf.purs") || lowerValue.contains("v/?vl=")) {
                                        if (isScanningLocked.compareAndSet(false, true)) {
                                            Log.d(TAG, "Пронађен валидан QR код Poreske: $rawValue")
                                            coroutineScope.launch {
                                                statusText = "Скениран QR код Пореске..."
                                                isProcessing = true
                                            }

                                            // Preuzimanje i parsiranje podataka sa sajta Poreske uprave
                                            coroutineScope.launch(Dispatchers.IO) {
                                                try {
                                                    val doc = Jsoup.connect(rawValue)
                                                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                                                        .timeout(5000)
                                                        .get()

                                                    val fullText = doc.text()

                                                    // Ekstrakcija naziva prodajnog mesta
                                                    var merchant = ""
                                                    val merchantRegex = Regex("""(?:Име продајног места|Ime prodajnog mesta)[:\s]*([^\n\r\t]+)""", RegexOption.IGNORE_CASE)
                                                    val merchantMatch = merchantRegex.find(fullText)
                                                    if (merchantMatch != null) {
                                                        merchant = merchantMatch.groupValues[1].trim()
                                                    }

                                                    if (merchant.isBlank()) {
                                                        val labels = doc.select("label, td, div, span, p")
                                                        for ((i, element) in labels.withIndex()) {
                                                            val elText = element.text()
                                                            if (elText.contains("продајног места", ignoreCase = true) || elText.contains("prodajnog mesta", ignoreCase = true)) {
                                                                if (i + 1 < labels.size) {
                                                                    merchant = labels[i + 1].text().trim()
                                                                    break
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (merchant.contains("-")) {
                                                        merchant = merchant.substringAfter("-").trim()
                                                    }
                                                    if (merchant.isBlank()) {
                                                        merchant = "Продавница"
                                                    }

                                                    merchant = merchant.take(20).trim()

                                                    // Ekstrakcija i čišćenje iznosa računa
                                                    var rawAmountStr = ""
                                                    val amountRegex = Regex("""(?:Укупан износ|Ukupan iznos|Za uplatu|За уплату)[:\s]*([\d\.,]+)""", RegexOption.IGNORE_CASE)
                                                    val amountMatch = amountRegex.find(fullText)
                                                    if (amountMatch != null) {
                                                        rawAmountStr = amountMatch.groupValues[1].trim()
                                                    }

                                                    val cleanAmountStr = rawAmountStr
                                                        .replace(".", "")
                                                        .replace(",", ".")
                                                        .replace("[^0-9.]".toRegex(), "")

                                                    val parsedAmount = cleanAmountStr.toDoubleOrNull() ?: 0.0

                                                    // Zaokruživanje iznosa, određivanje kategorije i vraćanje rezultata
                                                    if (parsedAmount > 0.0) {
                                                        val roundedAmount = ReceiptUtils.roundUpToNextTen(parsedAmount)
                                                        val category = ReceiptCategoryMapper.mapMerchantToCategory(merchant)

                                                        withContext(Dispatchers.Main) {
                                                            onReceiptScanned(merchant, roundedAmount, category, "QR код Poreske")
                                                        }
                                                    } else {
                                                        Log.w(TAG, "Iznos sa Poreske je 0. Otključavam skeniranje.")
                                                        withContext(Dispatchers.Main) {
                                                            isProcessing = false
                                                            isScanningLocked.set(false)
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    Log.e(TAG, "Mrežna greška Poreske: ${e.message}")
                                                    withContext(Dispatchers.Main) {
                                                        isProcessing = false
                                                        isScanningLocked.set(false)
                                                    }
                                                }
                                            }
                                            break
                                        }
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    }

                    // Povezivanje kamere sa životnim ciklusom ekrana
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (exc: Exception) {
                        Log.e(TAG, "Greška pri vezivanju CameraX-a", exc)
                    }
                }, ContextCompat.getMainExecutor(context))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Zeleni okvir za ciljanje QR koda
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.Center)
                .border(
                    width = 2.dp,
                    color = Color.Green,
                    shape = RoundedCornerShape(16.dp)
                )
        )

        // Poruka sa uputstvom na dnu ekrana
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Умерите камеру ка QR коду Пореске...",
                color = Color.Green,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        // Dugme za povratak na prethodni ekran
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = Color.White
            )
        }

        // Indikator učitavanja dok se podaci preuzimaju
        if (isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(statusText, color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}