package com.cardly.vault

import android.os.Bundle
import android.graphics.RenderEffect
import android.graphics.Shader
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import java.io.File

private val categories = listOf(
    "All",
    "Payment (Physical)",
    "Virtual",
    "Trial / Temp",
    "Student / ID",
    "Membership / Other",
)

private data class BankPreset(val name: String, val colors: List<Color>)

private val bankPresets = listOf(
    BankPreset("Meezan Bank", listOf(Color(0xFF087C57), Color(0xFF35B384))),
    BankPreset("HBL", listOf(Color(0xFF08714D), Color(0xFF16A36C))),
    BankPreset("UBL", listOf(Color(0xFF173995), Color(0xFF3D74D6))),
    BankPreset("MCB", listOf(Color(0xFF1766A5), Color(0xFF43A8D8))),
    BankPreset("Bank Alfalah", listOf(Color(0xFF8F1725), Color(0xFFE04A41))),
    BankPreset("Allied Bank (ABL)", listOf(Color(0xFF116A8A), Color(0xFF37B8BD))),
    BankPreset("SadaPay", listOf(Color(0xFF2C3242), Color(0xFF697386))),
    BankPreset("NayaPay", listOf(Color(0xFF3F50B5), Color(0xFF7E75E8))),
    BankPreset("JazzCash", listOf(Color(0xFF941B48), Color(0xFFE13D64))),
    BankPreset("EasyPaisa", listOf(Color(0xFF008C68), Color(0xFF43BF74))),
    BankPreset("Other / Custom", listOf(Color(0xFF4F46A5), Color(0xFF9588E8))),
)

private val swatches = listOf(
    "#1769D2", "#008C68", "#8F1725", "#6B4EFF", "#D07828",
    "#243144", "#A53571", "#317C83",
)

class MainActivity : ComponentActivity() {
    private lateinit var storage: CardlyStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        storage = CardlyStorage(this)
        setContent {
            var themeMode by remember {
                mutableStateOf(getSharedPreferences("cardly_appearance", MODE_PRIVATE).getString("theme", "System") ?: "System")
            }
            CardlyTheme(themeMode) {
                var unlocked by remember { mutableStateOf(!storage.hasPin()) }
                AnimatedContent(
                    targetState = unlocked,
                    transitionSpec = {
                        (fadeIn(tween(420)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                        )) togetherWith (fadeOut(tween(180)) + scaleOut(targetScale = 1.035f))
                    },
                    label = "vault-unlock-transition",
                ) { isUnlocked ->
                    if (isUnlocked) {
                        CardVault(
                            storage,
                            themeMode = themeMode,
                            onThemeChange = {
                                themeMode = it
                                getSharedPreferences("cardly_appearance", MODE_PRIVATE).edit().putString("theme", it).apply()
                            },
                            onLock = { unlocked = false },
                        )
                    } else {
                        PinLockScreen(storage) { unlocked = true }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardlyTheme(themeMode: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = when (themeMode) {
        "Dark" -> true
        "Light" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) {
        darkColorScheme(
            primary = Color(0xFFB5C7FF),
            background = Color(0xFF101116),
            surface = Color(0xFF181A21),
            surfaceVariant = Color(0xFF292B34),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF354D82),
            background = Color(0xFFF4F3F0),
            surface = Color(0xFFFCFBF9),
            surfaceVariant = Color(0xFFE9E7E2),
        )
    }
    MaterialTheme(colorScheme = scheme, content = {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    if (dark) {
                        listOf(Color(0xFF12141B), Color(0xFF1C1D25), Color(0xFF111217))
                    } else {
                        listOf(Color(0xFFFAF9F6), Color(0xFFF2F0EB), Color(0xFFF8F7F4))
                    },
                ),
            ),
        ) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 80.dp, end = 5.dp).size(240.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                (if (dark) Color(0xFF6274AF) else Color(0xFFC9D2EA)).copy(alpha = 0.17f),
                                Color.Transparent,
                            ),
                        ),
                        CircleShape,
                    ),
            )
            Box(Modifier.fillMaxSize()) { content() }
        }
    })
}

@Composable
private fun PinLockScreen(storage: CardlyStorage, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    val setup = !storage.hasPin()
    var pinLength by remember { mutableStateOf(storage.pinLength()) }
    var entered by remember { mutableStateOf("") }
    var firstEntry by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf(if (setup) "Choose a 4 or 6 digit PIN" else "Enter your PIN to unlock") }
    var feedbackKey by remember { mutableStateOf(0) }

    fun pressDigit(digit: String) {
        if (entered.length >= pinLength) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        entered += digit
        if (entered.length == pinLength) {
            if (setup) {
                if (firstEntry == null) {
                    firstEntry = entered
                    entered = ""
                    message = "Enter your PIN once more"
                } else if (entered == firstEntry) {
                    storage.savePin(entered)
                    onUnlocked()
                } else {
                    firstEntry = null
                    entered = ""
                    message = "PINs did not match. Start again."
                    feedbackKey++
                }
            } else if (storage.verifyPin(entered)) {
                onUnlocked()
            } else {
                entered = ""
                message = "Incorrect PIN. Try again."
                feedbackKey++
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    LaunchedEffect(feedbackKey) {
        if (message.startsWith("Incorrect") || message.startsWith("PINs")) {
            shake.animateTo(16f, tween(60))
            shake.animateTo(-16f, tween(60))
            shake.animateTo(10f, tween(50))
            shake.animateTo(0f, tween(50))
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp).offset(x = shake.value.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Default.Lock, null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            Text("Cardly", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Spacer(Modifier.height(5.dp))
            Text("YOUR WALLET. BEAUTIFULLY PRIVATE.", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(9.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            if (setup && firstEntry == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(4, 6).forEach { length ->
                        FilterChip(
                            selected = pinLength == length,
                            onClick = { pinLength = length; entered = "" },
                            label = { Text("$length digits") },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(pinLength) { index ->
                    Box(
                        Modifier.size(13.dp).clip(CircleShape)
                            .background(if (index < entered.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            (1..9).toList().chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEach { number -> PinButton(number.toString()) { pressDigit(number.toString()) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                PinButton("⌫") { entered = entered.dropLast(1) }
                PinButton("0") { pressDigit("0") }
                PinButton("•") { entered = "" }
            }
            if (!setup && context is FragmentActivity &&
                BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
            ) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = {
                    val prompt = BiometricPrompt(
                        context,
                        ContextCompat.getMainExecutor(context),
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                onUnlocked()
                            }
                        },
                    )
                    prompt.authenticate(
                        BiometricPrompt.PromptInfo.Builder()
                            .setTitle("Unlock Cardly")
                            .setSubtitle("Use your fingerprint or screen lock")
                            .setNegativeButtonText("Use PIN")
                            .build(),
                    )
                }) {
                    Icon(Icons.Default.Fingerprint, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock with biometrics")
                }
            }
        }
    }
}

@Composable
private fun PinButton(label: String, onClick: () -> Unit) {
    val interactions = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { interaction ->
            pressed = when (interaction) {
                is PressInteraction.Press -> true
                is PressInteraction.Release, is PressInteraction.Cancel -> false
                else -> pressed
            }
        }
    }
    GlassPanel(
        modifier = Modifier.padding(vertical = 5.dp).size(70.dp)
            .clickable(interactionSource = interactions, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .graphicsLayer {
                scaleX = if (pressed) 0.94f else 1f
                scaleY = if (pressed) 0.94f else 1f
            },
        shape = CircleShape,
        opacity = if (pressed) 0.34f else 0.19f,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = if (label.length > 1) 23.sp else 26.sp, fontWeight = FontWeight.Light)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardVault(
    storage: CardlyStorage,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onLock: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var cards by remember { mutableStateOf(storage.cards()) }
    var filter by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var flipped by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CardItem?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    BackHandler(expandedId != null) {
        if (flipped) flipped = false else expandedId = null
    }
    val filteredCards = cards.filter { filter == "All" || it.category == filter }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CARDLY", fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp, fontSize = 16.sp)
                        Text("PRIVATE WALLET", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Appearance settings")
                    }
                },
                actions = {
                    IconButton(onClick = onLock) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock vault")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.56f),
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Add Card") },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = filter == category,
                        onClick = { filter = category; expandedId = null; flipped = false },
                        label = { Text(category, maxLines = 1) },
                    )
                }
            }
            if (filteredCards.isEmpty()) {
                EmptyVault()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    if (expandedId == null) "Your wallet" else "Selected card",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp,
                                )
                                Text(
                                    if (expandedId == null) "Everything you carry, in one place." else "Tap to reveal secure details",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "${filteredCards.size.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(258.dp), contentAlignment = Alignment.TopCenter) {
                            val stack = if (expandedId == null) {
                                filteredCards.take(3).reversed()
                            } else {
                                listOfNotNull(filteredCards.firstOrNull { it.id == expandedId })
                            }
                            stack.forEachIndexed { index, card ->
                                val isTop = expandedId?.let { it == card.id } ?: (card.id == filteredCards.firstOrNull()?.id)
                                val isExpanded = expandedId == card.id
                                val rotation = remember(card.id) { Animatable(0f) }
                                val cardScale by animateFloatAsState(
                                    targetValue = if (isExpanded || isTop) 1f else 0.94f,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
                                    label = "card-stack-scale",
                                )
                                LaunchedEffect(isExpanded, flipped) {
                                    if (isExpanded) rotation.animateTo(
                                        if (flipped) 180f else 0f,
                                        spring(dampingRatio = 0.78f, stiffness = 320f),
                                    )
                                    else rotation.snapTo(0f)
                                }
                                WalletCard(
                                    card = card,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(218.dp)
                                        .offset(y = if (isExpanded) 0.dp else (index * 14).dp)
                                        .graphicsLayer {
                                            rotationY = rotation.value
                                            cameraDistance = 12 * density
                                            scaleX = cardScale
                                            scaleY = cardScale
                                            shadowElevation = if (isExpanded) 28.dp.toPx() else (index * 3 + 8).dp.toPx()
                                        },
                                    showBack = rotation.value > 90f,
                                    onClick = {
                                        if (!isTop) {
                                            expandedId = card.id
                                            flipped = false
                                        } else if (expandedId != card.id) {
                                            expandedId = card.id
                                            flipped = false
                                        } else {
                                            flipped = !flipped
                                        }
                                    },
                                )
                            }
                        }
                        if (expandedId != null) {
                            filteredCards.firstOrNull { it.id == expandedId }?.let { card ->
                                if (flipped) {
                                    Text(
                                        "Card details",
                                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    card.fields.filterValues { it.isNotBlank() }.forEach { (label, value) ->
                                        CopyRow(label, value) {
                                            clipboard.setText(AnnotatedString(value))
                                            Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = {
                                            editing = card
                                            showEditor = true
                                        }) { Text("Edit") }
                                        TextButton(onClick = {
                                            storage.deleteCardImage(card.imagePath)
                                            cards = cards.filterNot { it.id == card.id }
                                            storage.saveCards(cards)
                                            expandedId = null
                                            flipped = false
                                        }) { Text("Delete") }
                                    }
                                } else {
                                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { editing = card; showEditor = true }) { Text("Edit card details") }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CardEditor(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { card ->
                editing?.let { previous ->
                    if (previous.imagePath != card.imagePath) storage.deleteCardImage(previous.imagePath)
                }
                cards = if (editing == null) cards + card else cards.map { if (it.id == card.id) card else it }
                storage.saveCards(cards)
                expandedId = card.id
                flipped = false
                showEditor = false
            },
        )
    }

    if (showSettings) {
        AppearanceSettings(themeMode, onThemeChange) { showSettings = false }
    }
}

@Composable
private fun EmptyVault() {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassPanel(Modifier.fillMaxWidth().padding(8.dp), opacity = 0.16f) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Lock, null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(14.dp))
                Text("A little more peace of mind.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Add your first card to create a private, beautifully organized wallet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WalletCard(card: CardItem, modifier: Modifier, showBack: Boolean, onClick: () -> Unit) {
    val preset = bankPresets.firstOrNull { it.name == card.organization }
    val first = preset?.colors?.first() ?: parseColor(card.color)
    val second = preset?.colors?.last() ?: first.copy(alpha = 0.72f)
    val image = remember(card.imagePath) {
        if (card.imagePath.isNotBlank()) runCatching { android.graphics.BitmapFactory.decodeFile(card.imagePath)?.asImageBitmap() }.getOrNull()
        else null
    }
    val network = card.networkOverride.takeUnless { it == "Auto" }
        ?: detectNetwork(card.fields["Card Number"].orEmpty())
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(first, second)))
                .graphicsLayer { if (showBack) rotationY = 180f },
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "Custom card artwork",
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
                )
                if (card.glassSheen && !showBack) {
                Box(
                    Modifier.fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.02f),
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.035f),
                                    Color.Transparent,
                                ),
                                start = Offset.Zero,
                                end = Offset(600f, 450f),
                            ),
                        ),
                )
                Box(
                    Modifier.fillMaxSize().padding(0.5.dp)
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.36f))),
                            RoundedCornerShape(28.dp),
                        ),
                )
                }
            }
            if (!showBack) {
                if (image == null || card.showOverlay) {
                    Column(
                        Modifier.fillMaxSize().padding(22.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(card.organization, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelLarge)
                                Text(card.title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        if (network != "Unknown") NetworkBadge(network, Modifier.align(Alignment.Top))
                        }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text(
                            card.fields["Card Number"]?.takeLast(4)?.let { "••••  ••••  ••••  $it" } ?: card.category.uppercase(),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            letterSpacing = 1.6.sp,
                        )
                        Text("CARDLY", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp)
                    }
                    }
                }
                if (image != null && !card.showOverlay && network != "Unknown") {
                    NetworkBadge(network, Modifier.align(Alignment.TopEnd).padding(14.dp))
                }
            } else {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFF171923).copy(alpha = 0.96f)).padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(card.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    card.fields.filterKeys { it in listOf("Card Number", "Expiry Date", "CVV", "Cardholder Name") }
                        .filterValues { it.isNotBlank() }
                        .entries
                        .toList()
                        .take(3)
                        .forEach { entry ->
                            val label = entry.key
                            val value = entry.value
                            Text("$label  ${if (label == "CVV") "•••" else value}", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
                        }
                    if (network != "Unknown") NetworkBadge(network, Modifier.padding(top = 5.dp))
                    Spacer(Modifier.height(7.dp))
                    Text("Tap to return", color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun NetworkBadge(network: String, modifier: Modifier = Modifier) {
    val badgeColor = when (network) {
        "Visa" -> Color(0xFF163B74)
        "Mastercard" -> Color(0xFF7F2421)
        "PayPak" -> Color(0xFF155D48)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.84f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.7f)),
    ) {
        Text(
            network.uppercase(),
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = badgeColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
    }
}

private fun detectNetwork(cardNumber: String): String {
    val digits = cardNumber.filter(Char::isDigit)
    if (digits.isEmpty()) return "Unknown"
    if (digits.startsWith("2205") || digits.startsWith("6037") || digits.startsWith("627")) return "PayPak"
    if (digits.startsWith("4")) return "Visa"
    val firstTwo = digits.take(2).toIntOrNull()
    if (firstTwo in 51..55) return "Mastercard"
    val firstFour = digits.take(4).toIntOrNull()
    if (firstFour in 2221..2720) return "Mastercard"
    return "Unknown"
}

@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    opacity: Float = 0.2f,
    content: @Composable BoxScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier.clip(shape)
            .background(surface.copy(alpha = 0.62f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.74f),
                        Color.White.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    ),
                ),
                shape,
            ),
    ) {
        Box(
            Modifier.matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = opacity * 0.74f),
                            MaterialTheme.colorScheme.primary.copy(alpha = opacity * 0.11f),
                            Color.Transparent,
                        ),
                    ),
                )
                .graphicsLayer {
                    if (android.os.Build.VERSION.SDK_INT >= 31) {
                        renderEffect = RenderEffect.createBlurEffect(18f, 18f, Shader.TileMode.CLAMP).asComposeRenderEffect()
                    }
                },
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Transparent, Color.Black.copy(alpha = 0.025f)))))
        Box(content = content)
    }
}

@Composable
private fun CopyRow(label: String, value: String, onCopy: () -> Unit) {
    GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(18.dp), opacity = 0.12f) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardEditor(initial: CardItem?, onDismiss: () -> Unit, onSave: (CardItem) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val presetNames = remember { bankPresets.map { it.name } }
    var organization by remember {
        mutableStateOf(initial?.organization?.takeIf { it in presetNames } ?: if (initial == null) bankPresets.first().name else "Other / Custom")
    }
    var customName by remember { mutableStateOf(if (initial?.organization !in presetNames) initial?.organization.orEmpty() else "") }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Payment (Physical)") }
    var color by remember { mutableStateOf(initial?.color ?: swatches[0]) }
    var imagePath by remember { mutableStateOf(initial?.imagePath.orEmpty()) }
    var showOverlay by remember { mutableStateOf(initial?.showOverlay ?: true) }
    var glassSheen by remember { mutableStateOf(initial?.glassSheen ?: true) }
    var networkOverride by remember { mutableStateOf(initial?.networkOverride ?: "Auto") }
    val fields = remember { mutableStateMapOf<String, String>().apply { putAll(initial?.fields.orEmpty()) } }
    var savingImage by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            savingImage = true
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) { CardlyStorage(context).saveCardImage(uri) }
                imagePath = savedPath
                savingImage = false
            }
        }
    }
    val fieldLabels = when (category) {
        "Student / ID" -> listOf("Roll No", "Department", "Validity", "Cardholder Name", "Notes")
        "Membership / Other" -> listOf("ID Number", "Cardholder Name", "Validity", "Notes")
        else -> listOf("Card Number", "Expiry Date", "CVV", "Cardholder Name", "IBAN", "Notes")
    }
    val detectedNetwork = networkOverride.takeUnless { it == "Auto" }
        ?: detectNetwork(fields["Card Number"].orEmpty())

    fun cancelEditing() {
        if (imagePath != initial?.imagePath) CardlyStorage(context).deleteCardImage(imagePath)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::cancelEditing,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.12f))),
            RoundedCornerShape(30.dp),
        ),
        title = { Text(if (initial == null) "Add a card" else "Edit card") },
        text = {
            Column(
                Modifier.fillMaxWidth().height(530.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (detectedNetwork != "Unknown") {
                    WalletPreview(
                        organization = if (organization == "Other / Custom") customName.ifBlank { "Your organization" } else organization,
                        title = title.ifBlank { "Your card" },
                        color = color,
                        network = detectedNetwork,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    categories.drop(1).forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = {
                                category = item
                                val allowed = when (item) {
                                    "Student / ID" -> listOf("Roll No", "Department", "Validity", "Cardholder Name", "Notes")
                                    "Membership / Other" -> listOf("ID Number", "Cardholder Name", "Validity", "Notes")
                                    else -> listOf("Card Number", "Expiry Date", "CVV", "Cardholder Name", "IBAN", "Notes")
                                }
                                fields.keys.toList().filterNot { it in allowed }.forEach(fields::remove)
                            },
                            label = { Text(item) },
                        )
                    }
                }
                Text("Bank or organization", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    bankPresets.forEach { preset ->
                        FilterChip(
                            selected = organization == preset.name,
                            onClick = { organization = preset.name },
                            label = { Text(preset.name, maxLines = 1) },
                        )
                    }
                }
                if (organization == "Other / Custom") {
                    OutlinedTextField(
                        customName,
                        { customName = it },
                        label = { Text("Custom bank / organization") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    title,
                    { title = it },
                    label = { Text("Card name (e.g. Daily debit)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Text("Card accent", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    swatches.forEach { hex ->
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(parseColor(hex))
                                .clickable { color = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (color == hex) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.PhotoLibrary, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (savingImage) "Preparing image…" else if (imagePath.isBlank()) "Choose card image" else "Change card image")
                }
                if (imagePath.isNotBlank()) {
                    TextButton(onClick = { imagePath = ""; showOverlay = true }) { Text("Remove image") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show text overlay", modifier = Modifier.weight(1f))
                        IconButton(onClick = { showOverlay = !showOverlay }) {
                            Icon(
                                if (showOverlay) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle text overlay",
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Liquid glass sheen", style = MaterialTheme.typography.bodyMedium)
                            Text("Add a soft, glossy highlight", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = glassSheen, onCheckedChange = { glassSheen = it })
                    }
                }
                if (category != "Student / ID" && category != "Membership / Other") {
                    Text("Card network", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (networkOverride == "Auto") "Automatic: $detectedNetwork" else "Manual: $networkOverride",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf("Auto", "Visa", "Mastercard", "PayPak").forEach { network ->
                            FilterChip(
                                selected = networkOverride == network,
                                onClick = { networkOverride = network },
                                label = { Text(network) },
                            )
                        }
                    }
                }
                Text(
                    if (category == "Student / ID") "Student identity details"
                    else if (category == "Membership / Other") "Membership details"
                    else "Payment details",
                    style = MaterialTheme.typography.labelLarge,
                )
                fieldLabels.forEach { label ->
                    OutlinedTextField(
                        value = fields[label].orEmpty(),
                        onValueChange = { fields[label] = it },
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = label != "Notes",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = when (label) {
                                "Card Number", "CVV", "Roll No", "ID Number" -> KeyboardType.Number
                                else -> KeyboardType.Text
                            },
                        ),
                        visualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (organization != "Other / Custom" || customName.isNotBlank()) && !savingImage,
                onClick = {
                    val finalOrganization = if (organization == "Other / Custom") customName.trim() else organization
                    onSave(
                        CardItem(
                            id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                            organization = finalOrganization,
                            title = title.trim(),
                            category = category,
                            color = color,
                            imagePath = imagePath,
                            showOverlay = showOverlay,
                            glassSheen = glassSheen,
                            networkOverride = networkOverride,
                            fields = fields.toMap(),
                        ),
                    )
                },
            ) { Text("Save card") }
        },
        dismissButton = { TextButton(onClick = ::cancelEditing) { Text("Cancel") } },
    )
}

@Composable
private fun WalletPreview(
    organization: String,
    title: String,
    color: String,
    network: String,
    modifier: Modifier = Modifier,
) {
    val accent = parseColor(color)
    Card(
        modifier = modifier.height(142.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(accent, Color(0xFF202633))),
            ),
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.19f), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(500f, 300f),
                    ),
                ),
            )
            Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(organization, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    NetworkBadge(network)
                }
                Text("••••  ••••  ••••  ${"0000"}", color = Color.White, style = MaterialTheme.typography.bodyMedium, letterSpacing = 1.5.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettings(themeMode: String, onThemeChange: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.12f))),
            RoundedCornerShape(30.dp),
        ),
        title = {
            Column {
                Text("Appearance", fontWeight = FontWeight.SemiBold)
                Text("Make Cardly feel like yours.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), opacity = 0.12f) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("System", "Light", "Dark").forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode) },
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Private by design", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Screenshots blocked · stays on this device", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

private fun parseColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF4263D8))
