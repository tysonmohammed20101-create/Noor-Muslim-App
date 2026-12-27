package com.example.ui.screens

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.SavedLocation
import com.example.domain.prayer.PrayerTimeEngine
import com.example.domain.qibla.QiblaCalculator
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.PureWhiteIcon
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.EmeraldAligned
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.IconCircleGreen
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    location: SavedLocation?,
    useEasternDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    val accelSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val magSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    val hasCompassSensor = rotationSensor != null || (accelSensor != null && magSensor != null)

    var headingDeg by remember { mutableFloatStateOf(0f) }
    var continuousHeadingDeg by remember { mutableFloatStateOf(0f) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var wasAligned by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current

    val declinationDeg = remember(location) {
        if (location == null) 0f
        else runCatching {
            GeomagneticField(
                location.latitude.toFloat(),
                location.longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
    }

    val qiblaBearing = remember(location) {
        location?.let { QiblaCalculator.calculateBearingDegrees(it.latitude, it.longitude) } ?: 0.0
    }
    val distanceKm = remember(location) {
        location?.let { QiblaCalculator.calculateDistanceKm(it.latitude, it.longitude) } ?: 0.0
    }

    DisposableEffect(sensorManager, hasCompassSensor, declinationDeg) {
        if (!hasCompassSensor) return@DisposableEffect onDispose {}

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val lastAccel = FloatArray(3)
        val lastMag = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val magneticAzimuthDeg = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, lastAccel, 0, 3)
                        hasAccel = true
                        if (!hasMag) return
                        if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) return
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, lastMag, 0, 3)
                        hasMag = true
                        if (!hasAccel) return
                        if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) return
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                    else -> return
                }
                val trueNorthHeading = ((magneticAzimuthDeg + declinationDeg) % 360f + 360f) % 360f
                val smoothed = QiblaCalculator.smoothAngle(headingDeg, trueNorthHeading, alpha = 0.25f)
                var shortestDelta = smoothed - headingDeg
                while (shortestDelta > 180f) shortestDelta -= 360f
                while (shortestDelta < -180f) shortestDelta += 360f
                headingDeg = smoothed
                continuousHeadingDeg += shortestDelta
            }

            override fun onAccuracyChanged(sensor: Sensor?, newAccuracy: Int) {
                accuracy = newAccuracy
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose { sensorManager.unregisterListener(listener) }
    }

    val deltaDeg = if (location != null) {
        QiblaCalculator.signedTurnDelta(headingDeg.toDouble(), qiblaBearing)
    } else 0.0
    val isAligned = location != null && hasCompassSensor && abs(deltaDeg) <= 4.0

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            vibrateBriefly(context)
        }
        wasAligned = isAligned
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_qibla_banner)
    } else null

    val animatedHeading by animateFloatAsState(
        targetValue = continuousHeadingDeg,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 260, easing = FastOutSlowInEasing),
        label = "compassRotation"
    )
    val alignmentGlowAlpha by animateFloatAsState(
        targetValue = if (isAligned) 0.95f else 0.0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 300, easing = FastOutSlowInEasing),
        label = "qiblaGlowAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("qibla_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                StaggeredEntrance(index = 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.2.dp, EmeraldBorderSoft, RoundedCornerShape(22.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_qibla_banner,
                            contentDescription = stringResource(R.string.qibla_title),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            CardGradientStart.copy(alpha = 0.88f),
                                            CardGradientEnd.copy(alpha = 0.84f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.qibla_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimaryWhite
                            )
                            location?.let {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        circleSize = 30.dp,
                                        iconSize = 18.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = it.cityName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryMint
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (location == null) {
                item {
                    StaggeredEntrance(index = 1) {
                        EmeraldGradientCard(shape = RoundedCornerShape(18.dp)) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Outlined.Explore,
                                    contentDescription = null,
                                    circleSize = 40.dp,
                                    iconSize = 22.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.location_not_set),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimaryWhite
                                )
                            }
                        }
                    }
                }
            } else {
                if (!hasCompassSensor) {
                    item {
                        StaggeredEntrance(index = 1) {
                            EmeraldGradientCard(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        circleSize = 36.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.qibla_no_sensor),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimaryWhite
                                    )
                                }
                            }
                        }
                    }
                } else if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                    item {
                        StaggeredEntrance(index = 1) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.20f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        circleSize = 36.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.qibla_low_accuracy),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimaryWhite
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    StaggeredEntrance(index = 2) {
                        val ringColor = if (isAligned) EmeraldAligned else TextPrimaryWhite
                        val northLabel = stringResource(R.string.compass_n)
                        val eastLabel = stringResource(R.string.compass_e)
                        val southLabel = stringResource(R.string.compass_s)
                        val westLabel = stringResource(R.string.compass_w)

                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val dialSize = (maxWidth * 0.85f).coerceIn(260.dp, 420.dp)
                            val cardinalPaint = remember {
                                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = android.graphics.Color.WHITE
                                    textAlign = Paint.Align.CENTER
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                }
                            }
                            val degreePaint = remember {
                                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = android.graphics.Color.WHITE
                                    textAlign = Paint.Align.CENTER
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(dialSize)
                                    .padding(4.dp)
                                    .testTag("qibla_compass_dial"),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val radius = size.minDimension / 2f - 24f

                                    // Alignment glow halo (multi-layered radiant circle)
                                    if (alignmentGlowAlpha > 0.01f) {
                                        drawCircle(
                                            color = EmeraldAligned.copy(alpha = alignmentGlowAlpha * 0.25f),
                                            radius = radius + 22f,
                                            center = center,
                                            style = Stroke(width = 24f)
                                        )
                                        drawCircle(
                                            color = TextPrimaryWhite.copy(alpha = alignmentGlowAlpha * 0.45f),
                                            radius = radius + 10f,
                                            center = center,
                                            style = Stroke(width = 10f)
                                        )
                                    }

                                    // Dial background & bold white rim
                                    drawCircle(brush = CardSurfaceBrush, radius = radius, center = center)
                                    drawCircle(
                                        color = ringColor.copy(alpha = if (isAligned) 1f else 0.90f),
                                        radius = radius,
                                        center = center,
                                        style = Stroke(width = if (isAligned) 10f else 6f)
                                    )
                                    drawCircle(
                                        color = TextPrimaryWhite.copy(alpha = 0.28f),
                                        radius = radius * 0.72f,
                                        center = center,
                                        style = Stroke(width = 2.5f)
                                    )

                                    rotate(degrees = -animatedHeading, pivot = center) {
                                        // Bold white ticks every 5 degrees
                                        for (deg in 0 until 360 step 5) {
                                            val rad = Math.toRadians((deg - 90).toDouble())
                                            val isCardinal = deg % 90 == 0
                                            val isMajor = deg % 30 == 0
                                            val isMedium = deg % 10 == 0
                                            val innerR = when {
                                                isCardinal -> radius * 0.80f
                                                isMajor -> radius * 0.84f
                                                isMedium -> radius * 0.88f
                                                else -> radius * 0.91f
                                            }
                                            val start = Offset(
                                                center.x + (cos(rad) * innerR).toFloat(),
                                                center.y + (sin(rad) * innerR).toFloat()
                                            )
                                            val end = Offset(
                                                center.x + (cos(rad) * (radius * 0.96f)).toFloat(),
                                                center.y + (sin(rad) * (radius * 0.96f)).toFloat()
                                            )
                                            drawLine(
                                                color = TextPrimaryWhite.copy(
                                                    alpha = when {
                                                        isCardinal -> 1f
                                                        isMajor -> 0.95f
                                                        isMedium -> 0.82f
                                                        else -> 0.55f
                                                    }
                                                ),
                                                start = start,
                                                end = end,
                                                strokeWidth = when {
                                                    isCardinal -> 8f
                                                    isMajor -> 5.5f
                                                    isMedium -> 3.5f
                                                    else -> 2f
                                                },
                                                cap = StrokeCap.Round
                                            )
                                        }

                                        // Cardinal directions & degree numbers in bold white
                                        cardinalPaint.textSize = (radius * 0.145f).coerceAtLeast(30f)
                                        degreePaint.textSize = (radius * 0.088f).coerceAtLeast(18f)
                                        val cardinals = mapOf(
                                            0 to northLabel,
                                            90 to eastLabel,
                                            180 to southLabel,
                                            270 to westLabel
                                        )
                                        drawIntoCanvas { canvas ->
                                            val nc = canvas.nativeCanvas
                                            for (deg in 0 until 360 step 30) {
                                                val rad = Math.toRadians((deg - 90).toDouble())
                                                val textR = if (deg % 90 == 0) radius * 0.68f else radius * 0.72f
                                                val tx = center.x + (cos(rad) * textR).toFloat()
                                                val ty = center.y + (sin(rad) * textR).toFloat()
                                                val label = cardinals[deg]
                                                if (label != null) {
                                                    val fm = cardinalPaint.fontMetrics
                                                    nc.drawText(label, tx, ty - (fm.ascent + fm.descent) / 2f, cardinalPaint)
                                                } else {
                                                    val degLabel = PrayerTimeEngine.formatNumber(deg, useEasternDigits)
                                                    val fm = degreePaint.fontMetrics
                                                    nc.drawText(degLabel, tx, ty - (fm.ascent + fm.descent) / 2f, degreePaint)
                                                }
                                            }
                                        }

                                        // Qibla needle + large Kaaba marker
                                        rotate(degrees = qiblaBearing.toFloat(), pivot = center) {
                                            // Thick bold white Qibla pointer needle
                                            val needle = Path().apply {
                                                moveTo(center.x, center.y - radius * 0.72f)
                                                lineTo(center.x - radius * 0.09f, center.y + radius * 0.08f)
                                                lineTo(center.x, center.y - radius * 0.05f)
                                                lineTo(center.x + radius * 0.09f, center.y + radius * 0.08f)
                                                close()
                                            }
                                            drawPath(needle, color = TextPrimaryWhite)

                                            // Counter-tail in crisp white outline
                                            drawLine(
                                                color = TextPrimaryWhite.copy(alpha = 0.70f),
                                                start = Offset(center.x, center.y + radius * 0.06f),
                                                end = Offset(center.x, center.y + radius * 0.34f),
                                                strokeWidth = 7f,
                                                cap = StrokeCap.Round
                                            )

                                            // Large clear Kaaba marker on the compass rim at Qibla bearing
                                            val kaabaCenter = Offset(center.x, center.y - radius * 0.88f)
                                            val badgeR = (radius * 0.14f).coerceAtLeast(28f)
                                            drawCircle(
                                                color = if (isAligned) EmeraldAligned else IconCircleGreen,
                                                radius = badgeR + 4f,
                                                center = kaabaCenter
                                            )
                                            drawCircle(
                                                color = TextPrimaryWhite,
                                                radius = badgeR + 4f,
                                                center = kaabaCenter,
                                                style = Stroke(width = 4.5f)
                                            )
                                            val cubeSize = badgeR * 1.15f
                                            val cubeTopLeft = Offset(
                                                kaabaCenter.x - cubeSize / 2f,
                                                kaabaCenter.y - cubeSize / 2f
                                            )
                                            // Kaaba black cube body
                                            drawRoundRect(
                                                color = Color(0xFF141414),
                                                topLeft = cubeTopLeft,
                                                size = Size(cubeSize, cubeSize),
                                                cornerRadius = CornerRadius(4f, 4f)
                                            )
                                            // Gold Kiswah band near top
                                            drawRect(
                                                color = Color(0xFFE5BE59),
                                                topLeft = Offset(cubeTopLeft.x, cubeTopLeft.y + cubeSize * 0.24f),
                                                size = Size(cubeSize, cubeSize * 0.16f)
                                            )
                                            // Gold door
                                            drawRect(
                                                color = Color(0xFFE5BE59),
                                                topLeft = Offset(cubeTopLeft.x + cubeSize * 0.40f, cubeTopLeft.y + cubeSize * 0.56f),
                                                size = Size(cubeSize * 0.20f, cubeSize * 0.36f)
                                            )
                                            // Crisp white cube outline for max contrast
                                            drawRoundRect(
                                                color = TextPrimaryWhite,
                                                topLeft = cubeTopLeft,
                                                size = Size(cubeSize, cubeSize),
                                                cornerRadius = CornerRadius(4f, 4f),
                                                style = Stroke(width = 2.5f)
                                            )
                                        }
                                    }

                                    // Center pivot cap
                                    drawCircle(
                                        color = if (isAligned) EmeraldAligned else IconCircleGreen,
                                        radius = 24f,
                                        center = center
                                    )
                                    drawCircle(
                                        color = TextPrimaryWhite,
                                        radius = 10f,
                                        center = center
                                    )
                                }

                                // Top fixed alignment indicator triangle (white)
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .size(28.dp)
                                ) {
                                    val indicator = Path().apply {
                                        moveTo(size.width / 2f, size.height * 0.85f)
                                        lineTo(size.width * 0.18f, size.height * 0.12f)
                                        lineTo(size.width * 0.82f, size.height * 0.12f)
                                        close()
                                    }
                                    drawPath(indicator, color = if (isAligned) EmeraldAligned else TextPrimaryWhite)
                                }
                            }
                        }
                    }
                }

                item {
                    StaggeredEntrance(index = 3) {
                        val bearingText = PrayerTimeEngine.formatNumber(qiblaBearing.roundToInt(), useEasternDigits)
                        val deltaText = PrayerTimeEngine.formatNumber(abs(deltaDeg).roundToInt(), useEasternDigits)
                        val statusText = when {
                            !hasCompassSensor -> stringResource(R.string.qibla_bearing_deg, bearingText)
                            isAligned -> stringResource(R.string.qibla_aligned)
                            deltaDeg > 0 -> stringResource(R.string.qibla_turn_right, deltaText)
                            else -> stringResource(R.string.qibla_turn_left, deltaText)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isAligned) EmeraldAligned else TextPrimaryWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                item {
                    StaggeredEntrance(index = 4) {
                        val bearingText = PrayerTimeEngine.formatNumber(qiblaBearing.roundToInt(), useEasternDigits)
                        val distanceText = PrayerTimeEngine.formatNumber(distanceKm.roundToInt(), useEasternDigits)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(18.dp),
                                brush = if (isAligned) Brush.linearGradient(listOf(EmeraldSelected, EmeraldSelected)) else CardSurfaceBrush,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$bearingText°",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimaryWhite
                                    )
                                    Text(
                                        text = stringResource(R.string.true_north_bearing),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondaryMint,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$distanceText كم",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimaryWhite
                                    )
                                    Text(
                                        text = stringResource(R.string.distance_to_mecca_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondaryMint,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    StaggeredEntrance(index = 5) {
                        Text(
                            text = stringResource(R.string.qibla_true_north_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun vibrateBriefly(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(45L)
        }
    }
}
