package com.zeren.kacyasindayim.ui.screens.history

import android.graphics.Bitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeren.kacyasindayim.data.local.AppDatabase
import com.zeren.kacyasindayim.data.local.entity.PredictionEntity
import com.zeren.kacyasindayim.data.repository.PredictionRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    userEmail: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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

    val predictionFlow = remember(
        userEmail,
        predictionRepository
    ) {
        predictionRepository.observeLatestFivePredictions(
            userEmail = userEmail
        )
    }

    val predictionHistory by predictionFlow.collectAsState(
        initial = emptyList()
    )

    var expandedPredictionId by remember {
        mutableStateOf<Long?>(null)
    }

    LaunchedEffect(userEmail) {
        expandedPredictionId = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 24.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Geçmiş Tahminler",
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = "En fazla son 5 tahmin gösterilir",
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))
            }

            if (predictionHistory.isEmpty()) {
                item {
                    EmptyHistoryCard()
                }
            } else {
                items(
                    items = predictionHistory,
                    key = { prediction -> prediction.id }
                ) { prediction ->
                    HistoryPredictionCard(
                        prediction = prediction,
                        predictionRepository = predictionRepository,
                        isExpanded =
                            expandedPredictionId == prediction.id,
                        onCardClick = {
                            expandedPredictionId =
                                if (
                                    expandedPredictionId == prediction.id
                                ) {
                                    null
                                } else {
                                    prediction.id
                                }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 5.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 22.dp,
                    vertical = 30.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Henüz tahmin bulunmuyor",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Yeni bir tahmin yaptığınızda burada görünecek.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HistoryPredictionCard(
    prediction: PredictionEntity,
    predictionRepository: PredictionRepository,
    isExpanded: Boolean,
    onCardClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 5.dp
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PredictionHistoryImage(
                    photoPath = prediction.photoPath,
                    predictionRepository = predictionRepository
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Tahmini Yaşınız",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = prediction.predictedAge.toString(),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = if (isExpanded) {
                            "Detayları gizlemek için dokunun"
                        } else {
                            "Detayları görmek için dokunun"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = 15.dp,
                            bottom = 18.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tahmin Bilgileri",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    HistoryInformationRow(
                        title = "Tahmin tarihi",
                        value = formatPredictionDate(
                            prediction.createdAt
                        )
                    )

                    HistoryInformationRow(
                        title = "Günlük uyku",
                        value =
                            "${prediction.sleepHours.roundToInt()} saat"
                    )

                    HistoryInformationRow(
                        title = "Sigara kullanımı",
                        value = prediction.smokingStatus
                    )

                    HistoryInformationRow(
                        title = "Cilt bakımı",
                        value = prediction.skinCareStatus
                    )

                    HistoryInformationRow(
                        title = "Stres seviyesi",
                        value = prediction.stressLevel
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionHistoryImage(
    photoPath: String,
    predictionRepository: PredictionRepository
) {
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = photoPath,
        key2 = predictionRepository
    ) {
        value = predictionRepository.loadPredictionImage(
            photoPath = photoPath
        )
    }

    val loadedBitmap = bitmap

    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap.asImageBitmap(),
            contentDescription = "Tahmin için kullanılan görsel",
            modifier = Modifier
                .size(110.dp)
                .clip(RoundedCornerShape(17.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Fotoğraf\nyüklenemedi",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HistoryInformationRow(
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )

        Text(
            text = value,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

private fun formatPredictionDate(
    timestamp: Long
): String {
    val formatter = SimpleDateFormat(
        "dd MMMM yyyy - HH:mm",
        Locale("tr", "TR")
    )

    return formatter.format(Date(timestamp))
}