package com.cardly.vault

import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        storage = CardlyStorage(this)
        setContent {
            CardlyTheme {
                var unlocked by remember { mutableStateOf(!storage.hasPin()) }
                if (unlocked) {
                    CardVault(storage, onLock = { unlocked = false })
                } else {
                    PinLockScreen(storage) { unlocked = true }
                }
            }
        }
    }
}

@Composable
private fun CardlyTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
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

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp).offset(x = shake.value.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Default.Lock, null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            Text("Cardly", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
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
    Surface(
        modifier = Modifier.padding(vertical = 5.dp).size(70.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 25.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardVault(storage: CardlyStorage, onLock: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var cards by remember { mutableStateOf(storage.cards()) }
    var filter by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var flipped by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CardItem?>(null) }
    val filteredCards = cards.filter { filter == "All" || it.category == filter }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Cardly", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onLock) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock vault")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Add Card") },
                shape = CircleShape,
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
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
                        Text(
                            if (expandedId == null) "Your wallet" else "Tap the card to flip",
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(Modifier.fillMaxWidth().height(238.dp), contentAlignment = Alignment.TopCenter) {
                            val stack = if (expandedId == null) {
                                filteredCards.take(3).reversed()
                            } else {
                                listOfNotNull(filteredCards.firstOrNull { it.id == expandedId })
                            }
                            stack.forEachIndexed { index, card ->
                                val isTop = expandedId?.let { it == card.id } ?: (card.id == filteredCards.firstOrNull()?.id)
                                val isExpanded = expandedId == card.id
                                val rotation = remember(card.id) { Animatable(0f) }
                                LaunchedEffect(isExpanded, flipped) {
                                    if (isExpanded) rotation.animateTo(if (flipped) 180f else 0f, tween(430))
                                    else rotation.snapTo(0f)
                                }
                                WalletCard(
                                    card = card,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(218.dp)
                                        .offset(y = if (isExpanded) 0.dp else (index * 12).dp)
                                        .graphicsLayer {
                                            rotationY = rotation.value
                                            cameraDistance = 12 * density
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
                            Text(
                                "${filteredCards.size} ${if (filteredCards.size == 1) "card" else "cards"} in your vault",
                                modifier = Modifier.padding(top = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
}

@Composable
private fun EmptyVault() {
    Column(
        Modifier.fillMaxSize().padding(bottom = 60.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Your cards, safely together", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Add a card to start your private wallet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(first, second)))
                .graphicsLayer { if (showBack) rotationY = 180f },
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "Custom card artwork",
                    modifier = Modifier.fillMaxSize(),
                )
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
                            Text(card.category, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        Text(
                            card.fields["Card Number"]?.takeLast(4)?.let { "••••  ••••  ••••  $it" } ?: "CARDLY",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            letterSpacing = 2.sp,
                        )
                    }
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
                    Spacer(Modifier.height(7.dp))
                    Text("Tap to return", color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CopyRow(label: String, value: String, onCopy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label") }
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

    fun cancelEditing() {
        if (imagePath != initial?.imagePath) CardlyStorage(context).deleteCardImage(imagePath)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::cancelEditing,
        title = { Text(if (initial == null) "Add a card" else "Edit card") },
        text = {
            Column(
                Modifier.fillMaxWidth().height(530.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                            fields = fields.toMap(),
                        ),
                    )
                },
            ) { Text("Save card") }
        },
        dismissButton = { TextButton(onClick = ::cancelEditing) { Text("Cancel") } },
    )
}

private fun parseColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF4263D8))
