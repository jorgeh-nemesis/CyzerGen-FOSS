#!/bin/bash

# Cyzer Gen Project Auto-Setup Script – PIN ONLY (No Biometrics)
# Run from the root of your Android Studio project (where app/ folder exists)

set -e

BASE_DIR="app/src/main/java/com/cyzer/cyzergen"
TEST_DIR="app/src/test/java/com/cyzer/cyzergen"

echo "📁 Creating directory structures..."
mkdir -p "$BASE_DIR/data"
mkdir -p "$BASE_DIR/domain"
mkdir -p "$BASE_DIR/ui/theme"
mkdir -p "$BASE_DIR/ui/components"
mkdir -p "$BASE_DIR/ui/screens"
mkdir -p "$BASE_DIR/viewmodel"
mkdir -p "$BASE_DIR/util"
mkdir -p "$TEST_DIR"
echo "✅ Directories created."

# ----------------------------------------------------------------------
# 1. PreferencesManager.kt (No biometrics)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/data/PreferencesManager.kt"
package com.cyzer.cyzergen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

val Context.dataStore: DataStore<Preferences> by preferencesDataStore("cyzergen_settings")

class PreferencesManager(private val context: Context) {

    companion object {
        val SECURITY_LOCK_ENABLED = booleanPreferencesKey("security_lock_enabled")
        val ENCRYPTED_PIN_HASH = stringPreferencesKey("encrypted_pin_hash")
        val SELECTED_LOCALE = stringPreferencesKey("selected_locale")
    }

    val isSecurityLockEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[SECURITY_LOCK_ENABLED] ?: false }

    val selectedLocale: Flow<String> = context.dataStore.data
        .map { prefs -> prefs[SELECTED_LOCALE] ?: "en" }

    suspend fun setSecurityLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SECURITY_LOCK_ENABLED] = enabled
            if (!enabled) {
                prefs.remove(ENCRYPTED_PIN_HASH)
            }
        }
    }

    suspend fun setSelectedLocale(localeCode: String) {
        context.dataStore.edit { prefs -> prefs[SELECTED_LOCALE] = localeCode }
    }

    suspend fun savePinHash(pin: String) {
        val hashed = hashPin(pin)
        context.dataStore.edit { prefs -> prefs[ENCRYPTED_PIN_HASH] = hashed }
    }

    suspend fun verifyPinSync(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val stored = prefs[ENCRYPTED_PIN_HASH] ?: return false
        return stored == hashPin(pin)
    }

    suspend fun hasPinConfigured(): Boolean {
        val prefs = context.dataStore.data.first()
        return prefs[ENCRYPTED_PIN_HASH] != null
    }

    private fun hashPin(pin: String): String {
        val bytes = pin.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
EOF
echo "✅ PreferencesManager.kt"

# ----------------------------------------------------------------------
# 2. PasswordGenerator.kt (unchanged)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/domain/PasswordGenerator.kt"
package com.cyzer.cyzergen.domain

import java.security.SecureRandom

class PasswordGenerator {
    private val random = SecureRandom()

    fun generate(
        length: Int,
        useLower: Boolean,
        useUpper: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeSimilar: Boolean
    ): String {
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()_+-=[]{}|;:,.<>?"
        val similar = "il1Lo0O"

        var pool = ""
        if (useLower) pool += lower
        if (useUpper) pool += upper
        if (useDigits) pool += digits
        if (useSymbols) pool += symbols

        if (excludeSimilar) pool = pool.filter { !similar.contains(it) }

        return if (pool.isEmpty()) "" else (1..length).map { pool[random.nextInt(pool.length)] }.joinToString("")
    }
}
EOF
echo "✅ PasswordGenerator.kt"

# ----------------------------------------------------------------------
# 3. EntropyCalculator.kt (no English literals)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/domain/EntropyCalculator.kt"
package com.cyzer.cyzergen.domain

import androidx.compose.ui.graphics.Color
import kotlin.math.log2

object EntropyCalculator {
    fun calculateBits(password: String, charSetSize: Int): Double {
        if (password.isEmpty() || charSetSize <= 0) return 0.0
        return password.length * log2(charSetSize.toDouble())
    }

    fun getStrength(entropy: Double): Strength {
        return when {
            entropy < 40 -> Strength.WEAK
            entropy < 60 -> Strength.FAIR
            else -> Strength.STRONG
        }
    }

    fun getStrengthColor(entropy: Double): Color {
        return when (getStrength(entropy)) {
            Strength.WEAK -> Color(0xFFFF3B30)
            Strength.FAIR -> Color(0xFFFFCC00)
            Strength.STRONG -> Color(0xFF00FF66)
        }
    }

    enum class Strength { WEAK, FAIR, STRONG }
}
EOF
echo "✅ EntropyCalculator.kt"

# ----------------------------------------------------------------------
# 4. Theme.kt
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/theme/Theme.kt"
package com.cyzer.cyzergen.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CyzerGreen = Color(0xFF00FF66)
val DarkSlate = Color(0xFF121212)
val CardBackground = Color(0xFF1E1E1E)

private val DarkColorScheme = darkColorScheme(
    primary = CyzerGreen,
    secondary = CyzerGreen,
    background = DarkSlate,
    surface = CardBackground,
    onPrimary = DarkSlate,
    onBackground = Color.White,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2A2A2A)
)

@Composable
fun CyzerGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
EOF
echo "✅ Theme.kt"

# ----------------------------------------------------------------------
# 5. LocaleHelper.kt
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/util/LocaleHelper.kt"
package com.cyzer.cyzergen.util

import android.content.Context
import android.content.ContextWrapper
import java.util.Locale

object LocaleHelper {
    fun wrap(context: Context, languageCode: String): ContextWrapper {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = context.resources.configuration
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return ContextWrapper(context.createConfigurationContext(config))
    }
}
EOF
echo "✅ LocaleHelper.kt"

# ----------------------------------------------------------------------
# 6. PinPad.kt (no "DEL" text, only icon)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/components/PinPad.kt"
package com.cyzer.cyzergen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R

@Composable
fun PinPad(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clearLabel = stringResource(R.string.btn_clear)
    val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9")

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(digits) { digit ->
            KeyButton(label = digit, onClick = { onDigitClick(digit) })
        }
        item {
            KeyButton(label = clearLabel, onClick = { onDigitClick("") })
        }
        item {
            KeyButton(label = "0", onClick = { onDigitClick("0") })
        }
        item {
            Box(
                modifier = Modifier
                    .aspectRatio(1.2f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                    .clickable { onDeleteClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_delete),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun KeyButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1.2f)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 24.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
EOF
echo "✅ PinPad.kt"

# ----------------------------------------------------------------------
# 7. LockScreen.kt (PIN only, no biometrics)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/screens/LockScreen.kt"
package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.PinPad
import kotlinx.coroutines.launch

@Composable
fun LockScreen(
    preferencesManager: PreferencesManager,
    onUnlockValidated: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var pinEntryBuffer by remember { mutableStateOf("") }
    var validationFailureErrorState by remember { mutableStateOf(false) }
    var securityFeedbackMessage by remember { mutableStateOf(stringResource(R.string.lock_prompt_pin)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 60.dp)
        ) {
            Text(
                text = stringResource(R.string.lock_checkpoint),
                style = MaterialTheme.typography.labelLarge,
                color = if (validationFailureErrorState) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = securityFeedbackMessage,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                color = if (validationFailureErrorState) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        // PIN entry dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(vertical = 32.dp)
        ) {
            repeat(6) { index ->
                val isFilled = index < pinEntryBuffer.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                validationFailureErrorState -> MaterialTheme.colorScheme.error
                                isFilled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                            }
                        )
                )
            }
        }

        PinPad(
            onDigitClick = { digit ->
                if (digit.isEmpty()) {
                    pinEntryBuffer = ""
                    securityFeedbackMessage = stringResource(R.string.lock_prompt_pin)
                    validationFailureErrorState = false
                } else if (pinEntryBuffer.length < 6) {
                    validationFailureErrorState = false
                    securityFeedbackMessage = stringResource(R.string.lock_processing)
                    pinEntryBuffer += digit
                    if (pinEntryBuffer.length >= 4) {
                        coroutineScope.launch {
                            val isValid = preferencesManager.verifyPinSync(pinEntryBuffer)
                            if (isValid) {
                                onUnlockValidated()
                            } else if (pinEntryBuffer.length == 6) {
                                validationFailureErrorState = true
                                securityFeedbackMessage = stringResource(R.string.lock_denied)
                                pinEntryBuffer = ""
                            }
                        }
                    }
                }
            },
            onDeleteClick = {
                if (pinEntryBuffer.isNotEmpty()) {
                    validationFailureErrorState = false
                    pinEntryBuffer = pinEntryBuffer.dropLast(1)
                    securityFeedbackMessage = stringResource(R.string.lock_prompt_pin)
                }
            },
            modifier = Modifier.padding(bottom = 40.dp)
        )
    }
}
EOF
echo "✅ LockScreen.kt"

# ----------------------------------------------------------------------
# 8. GeneratorScreen.kt (unchanged, no biometrics inside)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/screens/GeneratorScreen.kt"
package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.domain.PasswordGenerator
import com.cyzer.cyzergen.domain.EntropyCalculator
import kotlinx.coroutines.launch

@Composable
fun GeneratorScreen(preferencesManager: PreferencesManager) {
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val passwordGenerator = remember { PasswordGenerator() }

    val preferencesLockEnabled by preferencesManager.isSecurityLockEnabled.collectAsState(initial = false)
    var showSetupWizard by remember { mutableStateOf(false) }

    var lowerCaseEnabled by remember { mutableStateOf(true) }
    var upperCaseEnabled by remember { mutableStateOf(true) }
    var digitsEnabled by remember { mutableStateOf(true) }
    var symbolsEnabled by remember { mutableStateOf(false) }
    var excludeSimilar by remember { mutableStateOf(true) }
    var passwordLength by remember { mutableFloatStateOf(16f) }
    var generatedPassword by remember { mutableStateOf("") }
    var charsetSize by remember { mutableIntStateOf(0) }
    var entropy by remember { mutableDoubleStateOf(0.0) }

    fun generate() {
        val password = passwordGenerator.generate(
            length = passwordLength.toInt(),
            useLower = lowerCaseEnabled,
            useUpper = upperCaseEnabled,
            useDigits = digitsEnabled,
            useSymbols = symbolsEnabled,
            excludeSimilar = excludeSimilar
        )
        generatedPassword = password
        var size = 0
        if (lowerCaseEnabled) size += 26
        if (upperCaseEnabled) size += 26
        if (digitsEnabled) size += 10
        if (symbolsEnabled) size += 32
        if (excludeSimilar) size = maxOf(0, size - 5)
        charsetSize = size
        entropy = EntropyCalculator.calculateBits(password, charsetSize)
    }

    LaunchedEffect(Unit) { generate() }

    val neonGreen = Color(0xFF00FF66)
    val surfaceComponent = MaterialTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.lbl_character_sets), color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterChip(stringResource(R.string.chip_lowercase), lowerCaseEnabled, Modifier.weight(1f)) { lowerCaseEnabled = !lowerCaseEnabled; generate() }
                    CharacterChip(stringResource(R.string.chip_uppercase), upperCaseEnabled, Modifier.weight(1f)) { upperCaseEnabled = !upperCaseEnabled; generate() }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterChip(stringResource(R.string.chip_digits), digitsEnabled, Modifier.weight(1f)) { digitsEnabled = !digitsEnabled; generate() }
                    CharacterChip(stringResource(R.string.chip_symbols), symbolsEnabled, Modifier.weight(1f)) { symbolsEnabled = !symbolsEnabled; generate() }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = excludeSimilar, onCheckedChange = { excludeSimilar = it; generate() }, colors = CheckboxDefaults.colors(checkedColor = neonGreen))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.chk_exclude_similar), color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.lbl_password_length), color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(passwordLength.toInt().toString(), color = neonGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Slider(
                    value = passwordLength,
                    onValueChange = { passwordLength = it; generate() },
                    valueRange = 8f..64f,
                    steps = 55,
                    colors = SliderDefaults.colors(thumbColor = neonGreen, activeTrackColor = neonGreen, inactiveTrackColor = Color.DarkGray)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, Color.DarkGray, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(containerColor = surfaceComponent)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        generatedPassword.ifEmpty { stringResource(R.string.lbl_entropy_fallback) },
                        color = neonGreen,
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color.Black)) {
                            Box(modifier = Modifier.fillMaxWidth((entropy / 128f).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(EntropyCalculator.getStrengthColor(entropy)))
                        }
                        val strengthRes = when (EntropyCalculator.getStrength(entropy)) {
                            EntropyCalculator.Strength.WEAK -> stringResource(R.string.strength_weak)
                            EntropyCalculator.Strength.FAIR -> stringResource(R.string.strength_fair)
                            EntropyCalculator.Strength.STRONG -> stringResource(R.string.strength_very_strong)
                        }
                        Text(
                            text = stringResource(R.string.entropy_format, strengthRes, entropy.toInt()),
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { generate() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = neonGreen),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(stringResource(R.string.btn_generate), color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        OutlinedButton(
                            onClick = {
                                if (generatedPassword.isNotEmpty()) {
                                    clipboard.setText(AnnotatedString(generatedPassword))
                                    coroutineScope.launch { snackbarHostState.showSnackbar(stringResource(R.string.copy_success)) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, neonGreen),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = neonGreen)
                        ) {
                            Text(stringResource(R.string.btn_copy), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = surfaceComponent)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(stringResource(R.string.lbl_security_policies), style = MaterialTheme.typography.bodyMedium, color = neonGreen, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(stringResource(R.string.lbl_security_subtext), style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontFamily = FontFamily.Monospace)
                    }
                    Switch(
                        checked = preferencesLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                showSetupWizard = true
                            } else {
                                coroutineScope.launch {
                                    preferencesManager.setSecurityLockEnabled(false)
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neonGreen)
                    )
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))

        if (showSetupWizard) {
            PinSetupWizard(
                preferencesManager = preferencesManager,
                onSuccess = { showSetupWizard = false },
                onCancel = { showSetupWizard = false }
            )
        }
    }
}

@Composable
fun CharacterChip(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val neonGreen = Color(0xFF00FF66)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) neonGreen else Color(0xFF1E1E1E))
            .border(1.dp, if (isSelected) neonGreen else Color.DarkGray, RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.Black else Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 12.dp),
            fontFamily = FontFamily.Monospace
        )
    }
}
EOF
echo "✅ GeneratorScreen.kt"

# ----------------------------------------------------------------------
# 9. NistScreen.kt
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/screens/NistScreen.kt"
package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.ui.theme.CyzerGreen

@Composable
fun NistScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(stringResource(R.string.nist_title_1), color = CyzerGreen, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.nist_body_1), color = MaterialTheme.colorScheme.onBackground)
        }
        item {
            Text(stringResource(R.string.nist_title_2), color = CyzerGreen, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.nist_body_2), color = MaterialTheme.colorScheme.onBackground)
        }
        item {
            Text(stringResource(R.string.nist_title_3), color = CyzerGreen, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.nist_body_3), color = MaterialTheme.colorScheme.onBackground)
        }
    }
}
EOF
echo "✅ NistScreen.kt"

# ----------------------------------------------------------------------
# 10. PinSetupWizard.kt (PIN only, no biometric opt‑in)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/screens/PinSetupWizard.kt"
package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.components.PinPad
import kotlinx.coroutines.launch

enum class WizardStep { CREATE_PIN, CONFIRM_PIN }

@Composable
fun PinSetupWizard(
    preferencesManager: PreferencesManager,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var currentStep by remember { mutableStateOf(WizardStep.CREATE_PIN) }
    var pinInput by remember { mutableStateOf("") }
    var confirmedPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 40.dp)
                ) {
                    Text(
                        text = stringResource(R.string.wizard_protocol_init),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (currentStep) {
                            WizardStep.CREATE_PIN -> stringResource(R.string.wizard_step_create)
                            WizardStep.CONFIRM_PIN -> stringResource(R.string.wizard_step_confirm)
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    val displayInput = if (currentStep == WizardStep.CREATE_PIN) pinInput else confirmedPinInput
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(vertical = 24.dp)
                    ) {
                        repeat(6) { index ->
                            val isFilled = index < displayInput.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isFilled) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                                    )
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.wizard_metrics_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace
                    )
                    errorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    PinPad(
                        onDigitClick = { digit ->
                            errorMessage = null
                            if (digit.isEmpty()) {
                                if (currentStep == WizardStep.CREATE_PIN) pinInput = "" else confirmedPinInput = ""
                            } else {
                                if (currentStep == WizardStep.CREATE_PIN) {
                                    if (pinInput.length < 6) pinInput += digit
                                } else {
                                    if (confirmedPinInput.length < 6) confirmedPinInput += digit
                                }
                            }
                        },
                        onDeleteClick = {
                            if (currentStep == WizardStep.CREATE_PIN) {
                                if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                            } else {
                                if (confirmedPinInput.isNotEmpty()) confirmedPinInput = confirmedPinInput.dropLast(1)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.btn_abort), fontFamily = FontFamily.Monospace)
                        }
                        Button(
                            onClick = {
                                if (currentStep == WizardStep.CREATE_PIN) {
                                    if (pinInput.length < 4) {
                                        errorMessage = stringResource(R.string.wizard_error_short)
                                    } else {
                                        currentStep = WizardStep.CONFIRM_PIN
                                    }
                                } else {
                                    if (pinInput == confirmedPinInput) {
                                        coroutineScope.launch {
                                            preferencesManager.savePinHash(pinInput)
                                            preferencesManager.setSecurityLockEnabled(true)
                                            onSuccess()
                                        }
                                    } else {
                                        errorMessage = stringResource(R.string.wizard_error_mismatch)
                                        confirmedPinInput = ""
                                        pinInput = ""
                                        currentStep = WizardStep.CREATE_PIN
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = (currentStep == WizardStep.CREATE_PIN && pinInput.length >= 4) || 
                                      (currentStep == WizardStep.CONFIRM_PIN && confirmedPinInput.length >= 4)
                        ) {
                            Text(stringResource(R.string.btn_continue), fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
EOF
echo "✅ PinSetupWizard.kt"

# ----------------------------------------------------------------------
# 11. MainScreen.kt (language toggle, no biometrics)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/ui/screens/MainScreen.kt"
package com.cyzer.cyzergen.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyzer.cyzergen.R
import com.cyzer.cyzergen.data.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(preferencesManager: PreferencesManager) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabLabels = listOf(stringResource(R.string.tab_generator), stringResource(R.string.tab_nist))
    val neonGreen = Color(0xFF00FF66)
    val darkBackground = Color(0xFF121212)
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        color = neonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val current = preferencesManager.selectedLocale.first()
                                val new = if (current == "en") "pt" else "en"
                                preferencesManager.setSelectedLocale(new)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = stringResource(R.string.lbl_lang_toggle),
                            tint = neonGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = darkBackground)
            )
        },
        containerColor = darkBackground
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = darkBackground,
                contentColor = neonGreen,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = neonGreen
                        )
                    }
                },
                divider = { HorizontalDivider(color = Color.DarkGray) }
            ) {
                tabLabels.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        selectedContentColor = neonGreen,
                        unselectedContentColor = Color.Gray
                    )
                }
            }
            when (selectedTab) {
                0 -> GeneratorScreen(preferencesManager)
                1 -> NistScreen()
            }
        }
    }
}
EOF
echo "✅ MainScreen.kt"

# ----------------------------------------------------------------------
# 12. MainActivity.kt (root package, no biometrics)
# ----------------------------------------------------------------------
cat << 'EOF' > "$BASE_DIR/MainActivity.kt"
package com.cyzer.cyzergen

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.screens.LockScreen
import com.cyzer.cyzergen.ui.screens.MainScreen
import com.cyzer.cyzergen.ui.theme.CyzerGenTheme
import com.cyzer.cyzergen.util.LocaleHelper
import kotlinx.coroutines.flow.first

class MainActivity : FragmentActivity() {
    private lateinit var prefsManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefsManager = PreferencesManager(applicationContext)

        setContent {
            val currentLocale by prefsManager.selectedLocale.collectAsState(initial = "en")
            val context = LocalContext.current
            val localizedContext = remember(context, currentLocale) {
                LocaleHelper.wrap(context, currentLocale)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext
            ) {
                CyzerGenTheme {
                    var isUnlocked by remember { mutableStateOf(false) }
                    var isSecurityEnabled by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(true) }

                    LaunchedEffect(Unit) {
                        try {
                            isSecurityEnabled = prefsManager.isSecurityLockEnabled.first()
                            if (!isSecurityEnabled) {
                                isUnlocked = true
                            }
                        } catch (e: Exception) {
                            isUnlocked = false
                        } finally {
                            isLoading = false
                        }
                    }

                    if (!isLoading) {
                        if (isUnlocked) {
                            MainScreen(prefsManager)
                        } else {
                            LockScreen(
                                onUnlockValidated = { isUnlocked = true },
                                preferencesManager = prefsManager
                            )
                        }
                    }
                }
            }
        }
    }
}
EOF
echo "✅ MainActivity.kt"

# ----------------------------------------------------------------------
# 13. String resources (English + Portuguese)
# ----------------------------------------------------------------------
mkdir -p app/src/main/res/values
mkdir -p app/src/main/res/values-pt-rBR

cat << 'EOF' > app/src/main/res/values/strings.xml
<resources>
    <string name="app_name">Cyzer Gen</string>
    <string name="tab_generator">Generator</string>
    <string name="tab_nist">NIST Guidelines</string>
    <string name="lbl_character_sets">CHARACTER SETS</string>
    <string name="chip_lowercase">Lower Case</string>
    <string name="chip_uppercase">Upper Case</string>
    <string name="chip_digits">Digits (0-9)</string>
    <string name="chip_symbols">Symbols (!@#)</string>
    <string name="chk_exclude_similar">Exclude similar characters (i, l, 1, O, 0)</string>
    <string name="lbl_password_length">PASSWORD LENGTH</string>
    <string name="btn_generate">GENERATE</string>
    <string name="btn_copy">COPY</string>
    <string name="copy_success">Copied to clipboard</string>
    <string name="lbl_lang_toggle">Language / Idioma</string>
    <string name="lbl_entropy_fallback">Select options above</string>
    <string name="lbl_security_policies">SECURITY POLICIES</string>
    <string name="lbl_security_subtext">Require authentication on launch</string>
    <string name="lock_checkpoint">SECURITY CHECKPOINT</string>
    <string name="lock_prompt_pin">Enter your 4–6 digit PIN to access</string>
    <string name="lock_processing">Validating security signatures…</string>
    <string name="lock_denied">ACCESS DENIED – RESETTING BUFFER</string>
    <string name="btn_clear">CLR</string>
    <string name="btn_delete">Delete</string>
    <string name="strength_weak">Weak</string>
    <string name="strength_fair">Fair</string>
    <string name="strength_very_strong">Very Strong</string>
    <string name="entropy_format">%1$s (%2$d bits)</string>

    <string name="wizard_protocol_init">SECURE PROTOCOL INITIALIZATION</string>
    <string name="wizard_step_create">CHOOSE NEW PIN</string>
    <string name="wizard_step_confirm">VERIFY NEW PIN</string>
    <string name="wizard_metrics_hint">Enter 4 to 6 digital metrics</string>
    <string name="wizard_error_short">ERROR: PIN POINTER TOO SHORT (MIN 4)</string>
    <string name="wizard_error_mismatch">ERROR: MISMATCHED ATTRIBUTES. RESTARTING SPEC.</string>
    <string name="btn_abort">ABORT</string>
    <string name="btn_continue">CONTINUE</string>

    <string name="nist_title_1">Length Over Complexity</string>
    <string name="nist_body_1">A 15‑character lowercase passphrase (e.g., \'correct horse battery staple\') is mathematically far stronger than an 8‑character password with forced symbols, because the search space grows exponentially with length. Attackers target short passwords first, regardless of complexity.</string>
    <string name="nist_title_2">The Death of Forced Password Rotations</string>
    <string name="nist_body_2">Modern NIST SP 800‑63B guidelines reject arbitrary 90‑day password changes. Forcing users to rotate passwords often leads to weaker, predictable choices (e.g., \'Spring2024!\', \'Summer2024!\'). Only force a change when you have evidence of a compromise.</string>
    <string name="nist_title_3">Dictionary / Mutation Masking</string>
    <string name="nist_body_3">Automated guessing attacks bypass human‑designed substitutions (like \'E\' → \'3\', \'S\' → \'$\'). Attackers try these common mutations automatically. Random generation (like Cyzer Gen) eliminates these predictable patterns, providing true entropy.</string>
</resources>
EOF

cat << 'EOF' > app/src/main/res/values-pt-rBR/strings.xml
<resources>
    <string name="app_name">Cyzer Gen</string>
    <string name="tab_generator">Gerador</string>
    <string name="tab_nist">Diretrizes NIST</string>
    <string name="lbl_character_sets">CONJUNTOS DE CARACTERES</string>
    <string name="chip_lowercase">Minúsculas</string>
    <string name="chip_uppercase">Maiúsculas</string>
    <string name="chip_digits">Dígitos (0-9)</string>
    <string name="chip_symbols">Símbolos (!@#)</string>
    <string name="chk_exclude_similar">Excluir caracteres semelhantes (i, l, 1, O, 0)</string>
    <string name="lbl_password_length">COMPRIMENTO DA SENHA</string>
    <string name="btn_generate">GERAR</string>
    <string name="btn_copy">COPIAR</string>
    <string name="copy_success">Copiado para a área de transferência</string>
    <string name="lbl_lang_toggle">Idioma / Language</string>
    <string name="lbl_entropy_fallback">Selecione as opções acima</string>
    <string name="lbl_security_policies">POLÍTICAS DE SEGURANÇA</string>
    <string name="lbl_security_subtext">Exigir autenticação ao iniciar</string>
    <string name="lock_checkpoint">PONTO DE VERIFICAÇÃO DE SEGURANÇA</string>
    <string name="lock_prompt_pin">Digite seu PIN de 4 a 6 dígitos para acessar</string>
    <string name="lock_processing">Validando assinaturas de segurança…</string>
    <string name="lock_denied">ACESSO NEGADO – LIMPANDO MEMÓRIA</string>
    <string name="btn_clear">LIMPAR</string>
    <string name="btn_delete">Apagar</string>
    <string name="strength_weak">Fraca</string>
    <string name="strength_fair">Razoável</string>
    <string name="strength_very_strong">Muito Forte</string>
    <string name="entropy_format">%1$s (%2$d bits)</string>

    <string name="wizard_protocol_init">INICIALIZAÇÃO DE PROTOCOLO SEGURO</string>
    <string name="wizard_step_create">DEFINIR NOVO PIN</string>
    <string name="wizard_step_confirm">VERIFICAR NOVO PIN</string>
    <string name="wizard_metrics_hint">Insira de 4 a 6 métricas digitais</string>
    <string name="wizard_error_short">ERRO: PIN MUITO CURTO (MÍN. 4)</string>
    <string name="wizard_error_mismatch">ERRO: ATRIBUTOS INCOMPATÍVEIS. REINICIANDO ESPEC.</string>
    <string name="btn_abort">ABORTAR</string>
    <string name="btn_continue">CONTINUAR</string>

    <string name="nist_title_1">Comprimento supera complexidade</string>
    <string name="nist_body_1">Uma frase de 15 caracteres em letras minúsculas (ex.: \'cavalo corre bateria grampo\') é matematicamente muito mais forte do que uma senha de 8 caracteres com símbolos forçados, porque o espaço de busca cresce exponencialmente com o comprimento. Atacantes miram senhas curtas primeiro, independentemente da complexidade.</string>
    <string name="nist_title_2">O fim das trocas forçadas de senha</string>
    <string name="nist_body_2">As diretrizes modernas NIST SP 800‑63B rejeitam mudanças arbitrárias a cada 90 dias. Forçar os usuários a trocar de senha frequentemente leva a escolhas mais fracas e previsíveis (ex.: \'Primavera2024!\', \'Verao2024!\'). Só force uma troca quando houver evidência de comprometimento.</string>
    <string name="nist_title_3">Proteção contra adivinhação por dicionário</string>
    <string name="nist_body_3">Ataques automatizados ignoram substituições humanas (como \'E\' → \'3\', \'S\' → \'$\'). Os atacantes testam essas mutações comuns automaticamente. A geração aleatória (como a do Cyzer Gen) elimina esses padrões previsíveis, fornecendo entropia real.</string>
</resources>
EOF
echo "✅ String resources created"

# ----------------------------------------------------------------------
# 14. Unit test (unchanged)
# ----------------------------------------------------------------------
cat << 'EOF' > "$TEST_DIR/CyzerGenSecurityTest.kt"
package com.cyzer.cyzergen

import com.cyzer.cyzergen.domain.PasswordGenerator
import com.cyzer.cyzergen.domain.EntropyCalculator
import org.junit.Test
import org.junit.Assert.*

class CyzerGenSecurityTest {

    @Test
    fun passwordGenerator_respectsExclusionRules() {
        val generator = PasswordGenerator()
        val similarChars = listOf('i', 'l', '1', 'L', 'o', '0', 'O')
        val result = generator.generate(
            length = 100,
            useLower = true,
            useUpper = true,
            useDigits = true,
            useSymbols = true,
            excludeSimilar = true
        )
        for (char in result) {
            assertFalse("Generated password contains excluded similar character: $char", similarChars.contains(char))
        }
    }

    @Test
    fun entropyCalculator_returnsMathematicalExpectedValues() {
        val entropy = EntropyCalculator.calculateBits("abcdefghijklmnop", 26)
        assertEquals(75.2, entropy, 0.5)
        val strength = EntropyCalculator.getStrength(entropy)
        assertEquals(EntropyCalculator.Strength.STRONG, strength)
    }
}
EOF
echo "✅ Unit test created"

echo ""
echo "🎉🎉🎉 Cyzer Gen setup complete (PIN only, no biometrics)! 🎉🎉🎉"
echo "Open Android Studio, sync, and run."
