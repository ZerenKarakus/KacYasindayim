package com.zeren.kacyasindayim.ui.screens.prediction

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.zeren.kacyasindayim.AgePredictionPipeline
import com.zeren.kacyasindayim.ShortInfoAgeCorrector
import com.zeren.kacyasindayim.data.local.AppDatabase
import com.zeren.kacyasindayim.data.repository.PredictionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PredictionScreen(
    userEmail: String
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val database = remember(context) {
        AppDatabase.getInstance(context.applicationContext)
    }

    val predictionRepository = remember(database) {
        PredictionRepository(
            context = context.applicationContext,
            userDao = database.userDao(),
            predictionDao = database.predictionDao()
        )
    }

    val agePredictionPipeline = remember {
        AgePredictionPipeline(context.applicationContext)
    }

    DisposableEffect(agePredictionPipeline) {
        onDispose {
            agePredictionPipeline.close()
        }
    }

    var selectedImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var cameraImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var originalBitmap by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var croppedFaceBitmap by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var isFaceProcessing by remember {
        mutableStateOf(false)
    }

    var faceDetectionMessage by remember {
        mutableStateOf<String?>(null)
    }

    var faceDetectedSuccessfully by remember {
        mutableStateOf(false)
    }

    var sleepHours by remember {
        mutableFloatStateOf(7f)
    }

    var smokingStatus by remember {
        mutableStateOf("")
    }

    var skinCareStatus by remember {
        mutableStateOf("")
    }

    var stressLevel by remember {
        mutableStateOf("")
    }

    var xceptionPredictedAge by remember {
        mutableStateOf<Float?>(null)
    }

    var predictedAge by remember {
        mutableStateOf<Int?>(null)
    }

    var isSavingPrediction by remember {
        mutableStateOf(false)
    }

    var predictionSaveError by remember {
        mutableStateOf<String?>(null)
    }

    /*
     * OpenDocument kullanıldığı için Android'in dosya seçicisi açılır.
     * Böylece emülatörün Pictures klasöründeki görsel doğrudan seçilebilir.
     */
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { isSuccessful ->
        if (isSuccessful) {
            selectedImageUri = cameraImageUri
        }
    }

    LaunchedEffect(selectedImageUri) {
        val currentUri = selectedImageUri

        predictionSaveError = null
        predictedAge = null

        if (currentUri == null) {
            originalBitmap = null
            croppedFaceBitmap = null
            xceptionPredictedAge = null
            faceDetectionMessage = null
            faceDetectedSuccessfully = false
            isFaceProcessing = false
            return@LaunchedEffect
        }

        isFaceProcessing = true
        originalBitmap = null
        croppedFaceBitmap = null
        xceptionPredictedAge = null
        faceDetectedSuccessfully = false
        faceDetectionMessage = "Fotoğraf işleniyor..."

        try {
            val loadedBitmap = withContext(Dispatchers.IO) {
                loadBitmapFromUri(
                    context = context,
                    uri = currentUri
                )
            }

            if (loadedBitmap == null) {
                faceDetectionMessage =
                    "Fotoğraf açılamadı. Lütfen başka bir fotoğraf seç."
                return@LaunchedEffect
            }

            originalBitmap = loadedBitmap

            val predictionResult = withContext(Dispatchers.Default) {
                agePredictionPipeline.predict(loadedBitmap)
            }

            if (predictionResult == null) {
                croppedFaceBitmap = null
                xceptionPredictedAge = null
                faceDetectedSuccessfully = false
                faceDetectionMessage =
                    "Fotoğrafta belirgin bir yüz bulunamadı. " +
                            "Lütfen yüzün net göründüğü başka bir fotoğraf seç."
            } else {
                croppedFaceBitmap = predictionResult.croppedFace
                xceptionPredictedAge = predictionResult.predictedAge
                faceDetectedSuccessfully = true
                faceDetectionMessage = "Yüz başarıyla algılandı."
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            exception.printStackTrace()

            croppedFaceBitmap = null
            xceptionPredictedAge = null
            faceDetectedSuccessfully = false
            faceDetectionMessage =
                "Yaş tahmini hazırlanırken bir hata oluştu. Lütfen tekrar dene."
        } finally {
            isFaceProcessing = false
        }
    }

    val displayedBitmap =
        croppedFaceBitmap ?: originalBitmap

    val formIsComplete =
        croppedFaceBitmap != null &&
                xceptionPredictedAge != null &&
                !isFaceProcessing &&
                smokingStatus.isNotBlank() &&
                skinCareStatus.isNotBlank() &&
                stressLevel.isNotBlank()

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        if (predictedAge == null) {
            PredictionFormContent(
                selectedBitmap = displayedBitmap,
                isFaceProcessing = isFaceProcessing,
                faceDetectionMessage = faceDetectionMessage,
                faceDetectedSuccessfully = faceDetectedSuccessfully,
                sleepHours = sleepHours,
                onSleepHoursChange = {
                    sleepHours = it.roundToInt().toFloat()
                },
                smokingStatus = smokingStatus,
                onSmokingStatusChange = {
                    smokingStatus = it
                },
                skinCareStatus = skinCareStatus,
                onSkinCareStatusChange = {
                    skinCareStatus = it
                },
                stressLevel = stressLevel,
                onStressLevelChange = {
                    stressLevel = it
                },
                formIsComplete = formIsComplete,
                isSavingPrediction = isSavingPrediction,
                predictionSaveError = predictionSaveError,
                onGalleryClick = {
                    galleryLauncher.launch(
                        arrayOf("image/*")
                    )
                },
                onCameraClick = {
                    val newUri = createCameraImageUri(context)

                    cameraImageUri = newUri
                    cameraLauncher.launch(newUri)
                },
                onPredictClick = {
                    val rawAge = xceptionPredictedAge
                    val faceBitmap = croppedFaceBitmap

                    if (rawAge != null && faceBitmap != null) {
                        val selectedSleepHours = sleepHours
                        val selectedSmokingStatus = smokingStatus
                        val selectedSkinCareStatus = skinCareStatus
                        val selectedStressLevel = stressLevel

                        val correctionResult =
                            ShortInfoAgeCorrector.correctAge(
                                rawAge = rawAge,
                                sleepHours = selectedSleepHours,
                                smokingStatus = selectedSmokingStatus,
                                skinCareStatus = selectedSkinCareStatus,
                                stressLevel = selectedStressLevel
                            )

                        val finalPredictedAge =
                            correctionResult.roundedAge

                        isSavingPrediction = true
                        predictionSaveError = null

                        coroutineScope.launch {
                            try {
                                predictionRepository.savePrediction(
                                    userEmail = userEmail,
                                    photo = faceBitmap,
                                    sleepHours = selectedSleepHours,
                                    smokingStatus = selectedSmokingStatus,
                                    skinCareStatus = selectedSkinCareStatus,
                                    stressLevel = selectedStressLevel,
                                    predictedAge = finalPredictedAge
                                )

                                predictedAge = finalPredictedAge
                            } catch (exception: CancellationException) {
                                throw exception
                            } catch (exception: Exception) {
                                exception.printStackTrace()

                                predictionSaveError =
                                    "Tahmin kaydedilemedi. Lütfen tekrar deneyin."
                            } finally {
                                isSavingPrediction = false
                            }
                        }
                    }
                }
            )
        } else {
            PredictionResultContent(
                selectedBitmap = croppedFaceBitmap,
                predictedAge = predictedAge ?: 0,
                onRetryClick = {
                    selectedImageUri = null
                    cameraImageUri = null
                    originalBitmap = null
                    croppedFaceBitmap = null

                    isFaceProcessing = false
                    faceDetectionMessage = null
                    faceDetectedSuccessfully = false

                    sleepHours = 7f
                    smokingStatus = ""
                    skinCareStatus = ""
                    stressLevel = ""

                    xceptionPredictedAge = null
                    predictedAge = null
                    isSavingPrediction = false
                    predictionSaveError = null
                }
            )
        }
    }
}

@Composable
private fun PredictionFormContent(
    selectedBitmap: Bitmap?,
    isFaceProcessing: Boolean,
    faceDetectionMessage: String?,
    faceDetectedSuccessfully: Boolean,
    sleepHours: Float,
    onSleepHoursChange: (Float) -> Unit,
    smokingStatus: String,
    onSmokingStatusChange: (String) -> Unit,
    skinCareStatus: String,
    onSkinCareStatusChange: (String) -> Unit,
    stressLevel: String,
    onStressLevelChange: (String) -> Unit,
    formIsComplete: Boolean,
    isSavingPrediction: Boolean,
    predictionSaveError: String?,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onPredictClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = 18.dp,
                bottom = 30.dp
            )
    ) {
        Text(
            text = "Yaşını Tahmin Et",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Fotoğrafını ve kısa bilgilerini ekle",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        PhotoSelectionCard(
            selectedBitmap = selectedBitmap,
            isFaceProcessing = isFaceProcessing,
            faceDetectionMessage = faceDetectionMessage,
            faceDetectedSuccessfully = faceDetectedSuccessfully,
            onGalleryClick = onGalleryClick,
            onCameraClick = onCameraClick
        )

        Spacer(modifier = Modifier.height(18.dp))

        InformationCard(
            sleepHours = sleepHours,
            onSleepHoursChange = onSleepHoursChange,
            smokingStatus = smokingStatus,
            onSmokingStatusChange = onSmokingStatusChange,
            skinCareStatus = skinCareStatus,
            onSkinCareStatusChange = onSkinCareStatusChange,
            stressLevel = stressLevel,
            onStressLevelChange = onStressLevelChange
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onPredictClick,
            enabled = formIsComplete && !isSavingPrediction,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            if (isSavingPrediction) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )

                Spacer(modifier = Modifier.size(10.dp))

                Text(
                    text = "Tahmin kaydediliyor...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "Yaşımı Tahmin Et",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (
            isSavingPrediction ||
            predictionSaveError != null ||
            !formIsComplete
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = when {
                    isSavingPrediction ->
                        "Tahmininiz güvenli şekilde kaydediliyor."

                    predictionSaveError != null ->
                        predictionSaveError
                            ?: "Tahmin kaydedilemedi."

                    isFaceProcessing ->
                        "Fotoğraf işleniyor, lütfen bekle."

                    selectedBitmap == null ->
                        "Devam etmek için bir fotoğraf seç."

                    !faceDetectedSuccessfully ->
                        "Tahmin için fotoğrafta bir yüz algılanmalıdır."

                    else ->
                        "Devam etmek için bütün bilgileri doldur."
                },
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = if (predictionSaveError != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PhotoSelectionCard(
    selectedBitmap: Bitmap?,
    isFaceProcessing: Boolean,
    faceDetectionMessage: String?,
    faceDetectedSuccessfully: Boolean,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (selectedBitmap != null) {
                Image(
                    bitmap = selectedBitmap.asImageBitmap(),
                    contentDescription = "İşlenen fotoğraf",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "▣",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Henüz fotoğraf seçilmedi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isFaceProcessing || faceDetectionMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))

                if (isFaceProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                faceDetectionMessage?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = when {
                            isFaceProcessing ->
                                MaterialTheme.colorScheme.onSurfaceVariant

                            faceDetectedSuccessfully ->
                                MaterialTheme.colorScheme.primary

                            else ->
                                MaterialTheme.colorScheme.error
                        },
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhotoActionButton(
                    text = "Galeriden Seç",
                    modifier = Modifier.weight(1f),
                    enabled = !isFaceProcessing,
                    onClick = onGalleryClick
                )

                PhotoActionButton(
                    text = "Kamera ile Çek",
                    modifier = Modifier.weight(1f),
                    enabled = !isFaceProcessing,
                    onClick = onCameraClick
                )
            }
        }
    }
}

@Composable
private fun PhotoActionButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InformationCard(
    sleepHours: Float,
    onSleepHoursChange: (Float) -> Unit,
    smokingStatus: String,
    onSmokingStatusChange: (String) -> Unit,
    skinCareStatus: String,
    onSkinCareStatusChange: (String) -> Unit,
    stressLevel: String,
    onStressLevelChange: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "Kısa Bilgiler",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))

            SliderInformationInput(
                title = "Günlük uyku süresi",
                valueText = "${sleepHours.roundToInt()} saat",
                value = sleepHours,
                valueRange = 4f..14f,
                steps = 9,
                onValueChange = onSleepHoursChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            ChoiceSelector(
                title = "Sigara kullanımı",
                options = listOf(
                    "Kullanmıyorum",
                    "Kullanıyorum"
                ),
                selectedOption = smokingStatus,
                onOptionSelected = onSmokingStatusChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            ChoiceSelector(
                title = "Cilt bakımı",
                options = listOf(
                    "Yapıyorum",
                    "Yapmıyorum"
                ),
                selectedOption = skinCareStatus,
                onOptionSelected = onSkinCareStatusChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            ChoiceSelector(
                title = "Stres seviyesi",
                options = listOf(
                    "Düşük",
                    "Orta",
                    "Yüksek"
                ),
                selectedOption = stressLevel,
                onOptionSelected = onStressLevelChange
            )
        }
    }
}

@Composable
private fun SliderInformationInput(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = valueText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun ChoiceSelector(
    title: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = selectedOption == option

                OutlinedButton(
                    onClick = {
                        onOptionSelected(option)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                ) {
                    Text(
                        text = option,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionResultContent(
    selectedBitmap: Bitmap?,
    predictedAge: Int,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Tahmin Sonucun",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 9.dp,
                    shape = RoundedCornerShape(28.dp)
                ),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (selectedBitmap != null) {
                    Image(
                        bitmap = selectedBitmap.asImageBitmap(),
                        contentDescription = "Yaş tahmini yapılan yüz",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }

                Text(
                    text = "Tahmini yaşınız",
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = predictedAge.toString(),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "yaş",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRetryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = "Yeniden Tahmin Et",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun createCameraImageUri(
    context: Context
): Uri {
    val imagesDirectory = File(
        context.cacheDir,
        "images"
    ).apply {
        mkdirs()
    }

    val imageFile = File.createTempFile(
        "camera_image_",
        ".jpg",
        imagesDirectory
    )

    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        imageFile
    )
}

@Suppress("DEPRECATION")
private fun loadBitmapFromUri(
    context: Context,
    uri: Uri
): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(
                context.contentResolver,
                uri
            )

            ImageDecoder.decodeBitmap(source) {
                    decoder,
                    _,
                    _ ->

                decoder.allocator =
                    ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            MediaStore.Images.Media.getBitmap(
                context.contentResolver,
                uri
            )
        }
    } catch (exception: Exception) {
        exception.printStackTrace()
        null
    }
}