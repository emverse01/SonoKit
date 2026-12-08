package com.android.sonokit.ui.catalog

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.sonokit.driver.ConnectionState
import com.android.sonokit.driver.DeviceModel
import com.android.sonokit.driver.ProductCategory
import com.android.sonokit.scanner.AudioDeviceMetadata

data class BrandItem(
    val id: String,
    val name: String,
    val icon: ImageVector = Icons.Rounded.Headphones,
    val keywords: List<String> = emptyList(),
    val models: List<DeviceModel> = emptyList()
) {
    fun matchesDevice(deviceName: String): Boolean {
        val upperName = deviceName.uppercase()
        return keywords.any { keyword -> upperName.contains(keyword) } || upperName.contains(name.uppercase())
    }

    fun modelsForCategory(category: ProductCategory, query: String = ""): List<DeviceModel> {
        val catFiltered = if (category == ProductCategory.ALL) models else models.filter { it.category == category }
        if (query.isBlank()) return catFiltered
        val lowerQ = query.lowercase()
        return catFiltered.filter { it.name.lowercase().contains(lowerQ) }
    }
}

val sampleAudioBrands = listOf(
    // TIER 1 BRANDS
    // 1. Apple
    BrandItem(
        id = "apple",
        name = "Apple",
        icon = Icons.Rounded.Headset,
        keywords = listOf("AIRPODS", "APPLE"),
        models = listOf(
            DeviceModel("AirPods 5", ProductCategory.EARBUDS, listOf("AIRPODS 5")),
            DeviceModel("AirPods 4 (with ANC)", ProductCategory.EARBUDS, listOf("AIRPODS 4 ANC", "AIRPODS 4 (WITH ANC)")),
            DeviceModel("AirPods 4 (Base)", ProductCategory.EARBUDS, listOf("AIRPODS 4 BASE", "AIRPODS 4")),
            DeviceModel("AirPods 3", ProductCategory.EARBUDS, listOf("AIRPODS 3")),
            DeviceModel("AirPods 2", ProductCategory.EARBUDS, listOf("AIRPODS 2")),
            DeviceModel("AirPods (1st Gen)", ProductCategory.EARBUDS, listOf("AIRPODS 1ST GEN", "AIRPODS (1ST GEN)")),
            DeviceModel("AirPods Pro 3", ProductCategory.EARBUDS, listOf("AIRPODS PRO 3")),
            DeviceModel("AirPods Pro 2", ProductCategory.EARBUDS, listOf("AIRPODS PRO 2")),
            DeviceModel("AirPods Pro (1st Gen)", ProductCategory.EARBUDS, listOf("AIRPODS PRO 1ST GEN", "AIRPODS PRO (1ST GEN)", "AIRPODS PRO")),
            DeviceModel("AirPods Max 2", ProductCategory.HEADPHONES, listOf("AIRPODS MAX 2")),
            DeviceModel("AirPods Max (1st Gen)", ProductCategory.HEADPHONES, listOf("AIRPODS MAX 1ST GEN", "AIRPODS MAX (1ST GEN)", "AIRPODS MAX"))
        )
    ),

    // 2. Sony
    BrandItem(
        id = "sony",
        name = "Sony",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("SONY", "WH-1000", "WF-1000", "LINKBUDS", "MDR", "SRS-XB", "ULT FIELD"),
        models = listOf(
            DeviceModel("WF-1000XM5", ProductCategory.EARBUDS, listOf("WF-1000XM5", "WF1000XM5")),
            DeviceModel("WH-1000XM5", ProductCategory.HEADPHONES, listOf("WH-1000XM5", "WH1000XM5")),
            DeviceModel("SRS-XB13", ProductCategory.SPEAKERS, listOf("SRS-XB13", "SRSXB13")),
            DeviceModel("ULT Field 7", ProductCategory.SPEAKERS, listOf("ULT FIELD 7", "ULT FIELD"))
        )
    ),

    // 3. Samsung
    BrandItem(
        id = "samsung",
        name = "Samsung",
        icon = Icons.Rounded.Headset,
        keywords = listOf("SAMSUNG", "GALAXY BUDS", "BUDS3", "BUDS2", "BUDS FE", "BUDS PRO", "BUDS LIVE"),
        models = listOf(
            DeviceModel("Galaxy Buds3 Pro", ProductCategory.EARBUDS, listOf("GALAXY BUDS3 PRO", "BUDS3 PRO")),
            DeviceModel("Galaxy Buds3", ProductCategory.EARBUDS, listOf("GALAXY BUDS3", "BUDS3")),
            DeviceModel("Galaxy Buds2 Pro", ProductCategory.EARBUDS, listOf("GALAXY BUDS2 PRO", "BUDS2 PRO")),
            DeviceModel("Galaxy Buds2", ProductCategory.EARBUDS, listOf("GALAXY BUDS2", "BUDS2")),
            DeviceModel("Galaxy Buds FE", ProductCategory.EARBUDS, listOf("GALAXY BUDS FE", "BUDS FE")),
            DeviceModel("Galaxy Buds Pro", ProductCategory.EARBUDS, listOf("GALAXY BUDS PRO")),
            DeviceModel("Galaxy Buds Live", ProductCategory.EARBUDS, listOf("GALAXY BUDS LIVE"))
        )
    ),

    // 4. Bose
    BrandItem(
        id = "bose",
        name = "Bose",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("BOSE", "QUIETCOMFORT", "NC700", "SOUNDLINK"),
        models = listOf(
            DeviceModel("QuietComfort Earbuds II", ProductCategory.EARBUDS, listOf("QUIETCOMFORT EARBUDS", "QC EARBUDS")),
            DeviceModel("QuietComfort Ultra", ProductCategory.HEADPHONES, listOf("QUIETCOMFORT ULTRA", "QC ULTRA")),
            DeviceModel("NC 700", ProductCategory.HEADPHONES, listOf("NC 700", "NC700")),
            DeviceModel("SoundLink Flex", ProductCategory.SPEAKERS, listOf("SOUNDLINK FLEX", "SOUNDLINK"))
        )
    ),

    // 5. Sennheiser
    BrandItem(
        id = "sennheiser",
        name = "Sennheiser",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("SENNHEISER", "MOMENTUM", "ACCENTUM", "CX", "AMBEO", "MTW"),
        models = listOf(
            DeviceModel("Momentum 4", ProductCategory.HEADPHONES, listOf("MOMENTUM 4")),
            DeviceModel("Momentum True Wireless 4", ProductCategory.EARBUDS, listOf("MOMENTUM TW 4", "MTW 4", "MOMENTUM 4")),
            DeviceModel("Momentum True Wireless 3", ProductCategory.EARBUDS, listOf("MOMENTUM TW 3", "MTW 3")),
            DeviceModel("Accentum Plus", ProductCategory.HEADPHONES, listOf("ACCENTUM PLUS", "ACCENTUM"))
        )
    ),

    // 6. JBL / Harman
    BrandItem(
        id = "jbl",
        name = "JBL / Harman",
        icon = Icons.Rounded.GraphicEq,
        keywords = listOf("JBL", "HARMAN", "TOUR PRO", "TOUR ONE", "LIVE PRO", "LIVE BEAM", "LIVE 770NC", "TUNE", "WAVE", "FLIP", "CHARGE", "GO"),
        models = listOf(
            DeviceModel("Tour Pro 3", ProductCategory.EARBUDS, listOf("TOUR PRO 3")),
            DeviceModel("Tour Pro 2", ProductCategory.EARBUDS, listOf("TOUR PRO 2")),
            DeviceModel("Tour One M2", ProductCategory.HEADPHONES, listOf("TOUR ONE M2", "TOUR ONE")),
            DeviceModel("Live Pro 2", ProductCategory.EARBUDS, listOf("LIVE PRO 2")),
            DeviceModel("Live Beam 3", ProductCategory.EARBUDS, listOf("LIVE BEAM 3")),
            DeviceModel("Live 770NC", ProductCategory.HEADPHONES, listOf("LIVE 770NC")),
            DeviceModel("Tune Buds", ProductCategory.EARBUDS, listOf("TUNE BUDS")),
            DeviceModel("Tune Beam", ProductCategory.EARBUDS, listOf("TUNE BEAM")),
            DeviceModel("Wave Flex", ProductCategory.EARBUDS, listOf("WAVE FLEX", "WAVE")),
            DeviceModel("JBL Flip 6", ProductCategory.SPEAKERS, listOf("JBL FLIP 6", "FLIP 6")),
            DeviceModel("JBL Charge 5", ProductCategory.SPEAKERS, listOf("JBL CHARGE 5", "CHARGE 5")),
            DeviceModel("JBL Go 3", ProductCategory.SPEAKERS, listOf("JBL GO 3", "JBL GO", "GO 3"))
        )
    ),

    // 7. Anker Soundcore
    BrandItem(
        id = "soundcore",
        name = "Anker Soundcore",
        icon = Icons.Rounded.Speaker,
        keywords = listOf("SOUNDCORE", "ANKER", "SPACE ONE", "SPACE Q45", "LIBERTY 4", "LIBERTY 3", "LIFE Q30", "LIFE Q35", "P40I", "MOTION"),
        models = listOf(
            DeviceModel("Space One", ProductCategory.HEADPHONES, listOf("SPACE ONE")),
            DeviceModel("Space Q45", ProductCategory.HEADPHONES, listOf("SPACE Q45")),
            DeviceModel("Liberty 4", ProductCategory.EARBUDS, listOf("LIBERTY 4")),
            DeviceModel("Liberty 4 NC", ProductCategory.EARBUDS, listOf("LIBERTY 4 NC")),
            DeviceModel("Liberty 3 Pro", ProductCategory.EARBUDS, listOf("LIBERTY 3 PRO")),
            DeviceModel("Life Q30", ProductCategory.HEADPHONES, listOf("LIFE Q30")),
            DeviceModel("Life Q35", ProductCategory.HEADPHONES, listOf("LIFE Q35")),
            DeviceModel("Soundcore P3", ProductCategory.EARBUDS, listOf("SOUNDCORE P3")),
            DeviceModel("Soundcore P40i", ProductCategory.EARBUDS, listOf("P40I", "SOUNDCORE P40I")),
            DeviceModel("Soundcore Motion+", ProductCategory.SPEAKERS, listOf("SOUNDCORE MOTION+", "MOTION+", "SOUNDCORE MOTION"))
        )
    ),

    // 8. Nothing / CMF
    BrandItem(
        id = "nothing",
        name = "Nothing / CMF",
        icon = Icons.Rounded.Headset,
        keywords = listOf("NOTHING", "CMF", "EAR (A)", "EAR (2)", "EAR (1)", "EAR (STICK)", "EAR (OPEN)", "NECKBAND"),
        models = listOf(
            DeviceModel("Nothing Ear", ProductCategory.EARBUDS, listOf("NOTHING EAR")),
            DeviceModel("Nothing Ear (a)", ProductCategory.EARBUDS, listOf("EAR (A)", "NOTHING EAR (A)")),
            DeviceModel("Nothing Ear (2)", ProductCategory.EARBUDS, listOf("EAR (2)", "NOTHING EAR (2)")),
            DeviceModel("Nothing Ear (1)", ProductCategory.EARBUDS, listOf("EAR (1)", "NOTHING EAR (1)")),
            DeviceModel("Nothing Ear (stick)", ProductCategory.EARBUDS, listOf("EAR (STICK)", "STICK")),
            DeviceModel("Nothing Ear (open)", ProductCategory.EARBUDS, listOf("EAR (OPEN)", "OPEN")),
            DeviceModel("CMF Buds Pro 2", ProductCategory.EARBUDS, listOf("CMF BUDS PRO 2", "BUDS PRO 2")),
            DeviceModel("CMF Buds", ProductCategory.EARBUDS, listOf("CMF BUDS")),
            DeviceModel("Neckband Pro", ProductCategory.HEADPHONES, listOf("NECKBAND PRO", "CMF NECKBAND"))
        )
    ),

    // 9. OnePlus / Oppo
    BrandItem(
        id = "oneplus",
        name = "OnePlus / Oppo",
        icon = Icons.Rounded.Headset,
        keywords = listOf("ONEPLUS", "OPPO", "BUDS PRO", "NORD BUDS", "ENCO", "AIR 3 PRO", "AIR 4 PRO"),
        models = listOf(
            DeviceModel("OnePlus Buds Pro 3", ProductCategory.EARBUDS, listOf("ONEPLUS BUDS PRO 3", "BUDS PRO 3")),
            DeviceModel("OnePlus Buds Pro 2", ProductCategory.EARBUDS, listOf("ONEPLUS BUDS PRO 2", "BUDS PRO 2")),
            DeviceModel("OnePlus Buds 3", ProductCategory.EARBUDS, listOf("ONEPLUS BUDS 3")),
            DeviceModel("Nord Buds 3 Pro", ProductCategory.EARBUDS, listOf("NORD BUDS 3 PRO")),
            DeviceModel("Oppo Enco X3i", ProductCategory.EARBUDS, listOf("ENCO X3I")),
            DeviceModel("Oppo Enco X2", ProductCategory.EARBUDS, listOf("ENCO X2")),
            DeviceModel("Oppo Enco Air 3 Pro", ProductCategory.EARBUDS, listOf("ENCO AIR 3 PRO")),
            DeviceModel("Oppo Enco Air 4 Pro", ProductCategory.EARBUDS, listOf("ENCO AIR 4 PRO"))
        )
    ),

    // TIER 2 BRANDS
    // 10. boAt
    BrandItem(
        id = "boat",
        name = "boAt",
        icon = Icons.Rounded.Headset,
        keywords = listOf("BOAT", "AIRDOPES", "ROCKERZ", "STONE", "NIRVANA"),
        models = listOf(
            DeviceModel("Airdopes 141", ProductCategory.EARBUDS, listOf("AIRDOPES 141", "AIRDOPES")),
            DeviceModel("Rockerz 450", ProductCategory.HEADPHONES, listOf("ROCKERZ 450", "ROCKERZ")),
            DeviceModel("Stone 350", ProductCategory.SPEAKERS, listOf("STONE 350", "STONE")),
            DeviceModel("Nirvana Ion", ProductCategory.EARBUDS, listOf("NIRVANA ION", "NIRVANA"))
        )
    ),

    // 11. Noise
    BrandItem(
        id = "noise",
        name = "Noise",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("NOISE", "AIR BUDS", "SHOTS", "VS", "VIBE"),
        models = listOf(
            DeviceModel("Buds VS102", ProductCategory.EARBUDS, listOf("VS102", "BUDS VS102")),
            DeviceModel("Two Wireless", ProductCategory.HEADPHONES, listOf("TWO WIRELESS", "NOISE TWO")),
            DeviceModel("Vibe", ProductCategory.SPEAKERS, listOf("NOISE VIBE", "VIBE"))
        )
    ),

    // 12. Zebronics
    BrandItem(
        id = "zebronics",
        name = "Zebronics",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("ZEBRONICS", "ZEB-", "ZEB"),
        models = listOf(
            DeviceModel("Zeb-Soundbomb", ProductCategory.EARBUDS, listOf("ZEB-SOUNDBOMB", "SOUNDBOMB")),
            DeviceModel("Zeb-Duke", ProductCategory.HEADPHONES, listOf("ZEB-DUKE", "DUKE")),
            DeviceModel("Zeb-Music Bomb", ProductCategory.SPEAKERS, listOf("ZEB-MUSIC BOMB", "MUSIC BOMB"))
        )
    ),

    // 13. Realme
    BrandItem(
        id = "realme",
        name = "Realme",
        icon = Icons.Rounded.Headset,
        keywords = listOf("REALME", "BUDS AIR", "BUDS T310", "BUDS T110"),
        models = listOf(
            DeviceModel("Buds Air 6 Pro", ProductCategory.EARBUDS, listOf("BUDS AIR 6 PRO")),
            DeviceModel("Buds Air 5 Pro", ProductCategory.EARBUDS, listOf("BUDS AIR 5 PRO")),
            DeviceModel("Buds T310", ProductCategory.EARBUDS, listOf("BUDS T310")),
            DeviceModel("Buds T110", ProductCategory.EARBUDS, listOf("BUDS T110"))
        )
    ),

    // 14. Audio-Technica
    BrandItem(
        id = "audiotechnica",
        name = "Audio-Technica",
        icon = Icons.Rounded.Tune,
        keywords = listOf("AUDIO-TECHNICA", "AUDIO TECHNICA", "ATH-", "M50X", "TWX9"),
        models = listOf(
            DeviceModel("ATH-M50xBT2", ProductCategory.HEADPHONES, listOf("ATH-M50X", "M50X")),
            DeviceModel("ATH-TWX9", ProductCategory.EARBUDS, listOf("ATH-TWX9")),
            DeviceModel("ATH-SQ1TW", ProductCategory.EARBUDS, listOf("ATH-SQ1TW"))
        )
    ),

    // 15. Marshall
    BrandItem(
        id = "marshall",
        name = "Marshall",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("MARSHALL", "MAJOR IV", "MAJOR V", "MOTIF", "EMBERTON"),
        models = listOf(
            DeviceModel("Major IV", ProductCategory.HEADPHONES, listOf("MAJOR IV")),
            DeviceModel("Major V", ProductCategory.HEADPHONES, listOf("MAJOR V")),
            DeviceModel("Motif II ANC", ProductCategory.EARBUDS, listOf("MOTIF II", "MOTIF")),
            DeviceModel("Emberton II", ProductCategory.SPEAKERS, listOf("EMBERTON II", "EMBERTON"))
        )
    ),

    // 16. Skullcandy
    BrandItem(
        id = "skullcandy",
        name = "Skullcandy",
        icon = Icons.Rounded.Headset,
        keywords = listOf("SKULLCANDY", "CRUSHER", "RAIL ANC", "DIME 3", "HESH"),
        models = listOf(
            DeviceModel("Crusher ANC 2", ProductCategory.HEADPHONES, listOf("CRUSHER ANC 2", "CRUSHER")),
            DeviceModel("Rail ANC", ProductCategory.EARBUDS, listOf("RAIL ANC")),
            DeviceModel("Dime 3", ProductCategory.EARBUDS, listOf("DIME 3")),
            DeviceModel("Hesh ANC", ProductCategory.HEADPHONES, listOf("HESH ANC", "HESH"))
        )
    ),

    // 17. Boult
    BrandItem(
        id = "boult",
        name = "Boult",
        icon = Icons.Rounded.Headset,
        keywords = listOf("BOULT", "AIRBASS", "Z40", "FX", "BASSBOX"),
        models = listOf(
            DeviceModel("AirBass Z40", ProductCategory.EARBUDS, listOf("AIRBASS Z40", "Z40")),
            DeviceModel("FX Charge", ProductCategory.HEADPHONES, listOf("FX CHARGE", "FX")),
            DeviceModel("Bassbox", ProductCategory.SPEAKERS, listOf("BASSBOX"))
        )
    ),

    // 18. Mivi
    BrandItem(
        id = "mivi",
        name = "Mivi",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("MIVI", "DUOPODS", "ROAM", "COLLAR"),
        models = listOf(
            DeviceModel("Duopods M80", ProductCategory.EARBUDS, listOf("DUOPODS M80", "DUOPODS")),
            DeviceModel("Collar Classic", ProductCategory.HEADPHONES, listOf("COLLAR CLASSIC", "COLLAR")),
            DeviceModel("Roam 2", ProductCategory.SPEAKERS, listOf("ROAM 2", "ROAM"))
        )
    ),

    // 19. pTron
    BrandItem(
        id = "ptron",
        name = "pTron",
        icon = Icons.Rounded.Headset,
        keywords = listOf("PTRON", "BASSBUDS", "TANGENT", "MUSICBOT"),
        models = listOf(
            DeviceModel("Bassbuds Duo", ProductCategory.EARBUDS, listOf("BASSBUDS DUO", "BASSBUDS")),
            DeviceModel("Tangent Urban", ProductCategory.HEADPHONES, listOf("TANGENT URBAN", "TANGENT")),
            DeviceModel("Musicbot Lite", ProductCategory.SPEAKERS, listOf("MUSICBOT LITE", "MUSICBOT"))
        )
    ),

    // 20. Crossbeats
    BrandItem(
        id = "crossbeats",
        name = "Crossbeats",
        icon = Icons.Rounded.Headphones,
        keywords = listOf("CROSSBEATS", "NEOMANIC", "TORQ", "INTELLECT", "ROAR"),
        models = listOf(
            DeviceModel("Torq", ProductCategory.EARBUDS, listOf("TORQ")),
            DeviceModel("Neomanic", ProductCategory.HEADPHONES, listOf("NEOMANIC")),
            DeviceModel("Roar", ProductCategory.SPEAKERS, listOf("ROAR"))
        )
    ),

    // 21. Fire-Boltt
    BrandItem(
        id = "fireboltt",
        name = "Fire-Boltt",
        icon = Icons.Rounded.Headset,
        keywords = listOf("FIRE-BOLTT", "FIREBOLTT", "FIRE BOLTT", "BLAST"),
        models = listOf(
            DeviceModel("Fire Pods Ninja", ProductCategory.EARBUDS, listOf("FIRE PODS NINJA", "FIRE PODS")),
            DeviceModel("Blast 1400", ProductCategory.HEADPHONES, listOf("BLAST 1400", "BLAST"))
        )
    ),

    // 22. Wings
    BrandItem(
        id = "wings",
        name = "Wings",
        icon = Icons.Rounded.Headset,
        keywords = listOf("WINGS", "PHANTOM", "FANDANGO"),
        models = listOf(
            DeviceModel("Phantom 500", ProductCategory.EARBUDS, listOf("PHANTOM 500", "PHANTOM")),
            DeviceModel("Fandangos", ProductCategory.HEADPHONES, listOf("FANDANGOS"))
        )
    )
)

/**
 * Real-time hardware check function.
 * Checks connected devices in the scanned devices list, active AudioManager output devices,
 * and bonded Bluetooth devices to see if any connected device matches the specified brand or model keywords.
 */
@android.annotation.SuppressLint("MissingPermission")
fun findMatchingConnectedDeviceForModel(
    brand: BrandItem,
    model: DeviceModel?,
    devices: List<AudioDeviceMetadata>,
    context: Context
): AudioDeviceMetadata? {
    // 1. Check devices in scanned/discovered list that are connected
    val connectedInList = devices.filter { it.connectionState == ConnectionState.CONNECTED }
    val matchInList = connectedInList.find { dev ->
        if (model != null) model.matchesDevice(dev.name) || brand.matchesDevice(dev.name)
        else brand.matchesDevice(dev.name)
    }
    if (matchInList != null) return matchInList

    // 2. Check live AudioManager output devices
    try {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { info ->
            val productName = info.productName?.toString()
            if (!productName.isNullOrBlank()) {
                val matches = if (model != null) model.matchesDevice(productName) || brand.matchesDevice(productName)
                else brand.matchesDevice(productName)
                if (matches) {
                    val existingInDevices = devices.find { it.name.equals(productName, ignoreCase = true) }
                    if (existingInDevices != null) return existingInDevices
                    val inferredType = com.android.sonokit.scanner.BluetoothInspector.inferDeviceType(productName, productName)
                    return AudioDeviceMetadata(
                        id = "connected_${productName.hashCode()}",
                        name = productName,
                        address = "connected_${productName.hashCode()}",
                        deviceType = inferredType,
                        connectionState = ConnectionState.CONNECTED
                    )
                }
            }
        }
    } catch (e: Exception) {
        Log.w("BrandCatalog", "Error querying AudioManager output devices: ${e.message}")
    }

    // 3. Check paired/bonded Bluetooth devices
    try {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        @Suppress("DEPRECATION")
        val adapter = bluetoothManager?.adapter ?: android.bluetooth.BluetoothAdapter.getDefaultAdapter()
        if (adapter != null && adapter.isEnabled) {
            val bonded = adapter.bondedDevices
            bonded?.forEach { btDevice ->
                val name = try { btDevice.name } catch (_: SecurityException) { null }
                if (!name.isNullOrBlank()) {
                    val matches = if (model != null) model.matchesDevice(name) || brand.matchesDevice(name)
                    else brand.matchesDevice(name)
                    if (matches) {
                        val matching = devices.find { it.address == btDevice.address || it.name.equals(name, ignoreCase = true) }
                        if (matching != null && matching.connectionState == ConnectionState.CONNECTED) {
                            return matching
                        }
                    }
                }
            }
        }
    } catch (e: Exception) {
        Log.w("BrandCatalog", "Error checking bonded devices: ${e.message}")
    }

    return null
}

@android.annotation.SuppressLint("MissingPermission")
fun findMatchingConnectedDevice(
    brand: BrandItem,
    devices: List<AudioDeviceMetadata>,
    context: Context
): AudioDeviceMetadata? {
    return findMatchingConnectedDeviceForModel(brand, null, devices, context)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandCatalogScreen(
    onCloseClick: () -> Unit,
    onConnectedDeviceSelected: (AudioDeviceMetadata) -> Unit = {},
    discoveredDevices: List<AudioDeviceMetadata> = emptyList(),
    selectedBrandId: String? = null,
    onBrandSelect: ((BrandItem?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    brandsList: List<BrandItem> = sampleAudioBrands
) {
    var localSelectedBrand by remember(selectedBrandId) {
        mutableStateOf(brandsList.find { it.id == selectedBrandId })
    }

    val currentSelectedBrand = localSelectedBrand ?: brandsList.find { it.id == selectedBrandId }

    val handleSelectBrand: (BrandItem?) -> Unit = { brand ->
        localSelectedBrand = brand
        onBrandSelect?.invoke(brand)
    }

    if (currentSelectedBrand != null) {
        // Page 2: Brand Devices & Category Filter Page
        BrandDevicesScreen(
            brand = currentSelectedBrand,
            onBackClick = { handleSelectBrand(null) },
            onConnectedDeviceSelected = onConnectedDeviceSelected,
            discoveredDevices = discoveredDevices,
            modifier = modifier
        )
    } else {
        // Page 1: Brand Selection Page
        BrandSelectionPage(
            brandsList = brandsList,
            onBrandClick = { brand -> handleSelectBrand(brand) },
            onCloseClick = onCloseClick,
            modifier = modifier
        )
    }
}

/**
 * Page 1: Brand Selection Page.
 * Displays ONLY the ultra-clean list of Brands with official logos, brand names, and chevron right icons (>).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandSelectionPage(
    brandsList: List<BrandItem>,
    onBrandClick: (BrandItem) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    BackHandler {
        onCloseClick()
    }

    val filteredBrands = remember(searchQuery, brandsList) {
        if (searchQuery.isBlank()) brandsList
        else {
            val q = searchQuery.trim().lowercase()
            brandsList.filter { it.name.lowercase().contains(q) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Select Brand",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose an audio brand to view supported models",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onCloseClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Dashboard"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onCloseClick) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Brand Catalog"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Search Bar for Brands
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search brand (Apple, Sony, boAt, Bose...)...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search icon"
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            // Ultra-clean Brand List (Logo, Brand Name, Chevron Right icon)
            if (filteredBrands.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No audio brand found matching '$searchQuery'",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredBrands, key = { it.id }) { brand ->
                        BrandListItem(
                            brand = brand,
                            onClick = { onBrandClick(brand) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModelListItem(
    model: DeviceModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                FormFactorIcon(
                    category = model.category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = model.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            AssistChip(
                onClick = onClick,
                label = { Text(model.category.displayName, style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Composable
fun BrandListItem(
    brand: BrandItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Sleek circular logo container
            BrandLogoContainer(
                brand = brand,
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Brand Name in clean typography ONLY
            Text(
                text = brand.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Chevron right arrow
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Select ${brand.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BrandLogoContainer(
    brand: BrandItem,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = getBrandBackgroundColor(brand.id),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (brand.id.lowercase()) {
                "boat" -> BoatLogoMark()
                "noise" -> NoiseLogoMark()
                "boult" -> BoultLogoMark()
                "mivi" -> MiviLogoMark()
                "ptron" -> PtronLogoMark()
                "crossbeats" -> CrossbeatsLogoMark()
                "fireboltt" -> FireBolttLogoMark()
                "zebronics" -> ZebronicsLogoMark()
                "wings" -> WingsLogoMark()
                "apple" -> AppleLogoMark()
                "sony" -> SonyLogoMark()
                "bose" -> BoseLogoMark()
                "jbl" -> JblLogoMark()
                "sennheiser" -> SennheiserLogoMark()
                "samsung" -> SamsungLogoMark()
                "soundcore" -> SoundcoreLogoMark()
                "nothing" -> NothingLogoMark()
                "oneplus" -> OnePlusLogoMark()
                "realme" -> RealmeLogoMark()
                "marshall" -> MarshallLogoMark()
                "skullcandy" -> SkullcandyLogoMark()
                "beats" -> BeatsLogoMark()
                "audiotechnica" -> AudioTechnicaLogoMark()
                "shure" -> ShureLogoMark()
                else -> {
                    Icon(
                        imageVector = brand.icon,
                        contentDescription = brand.name,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun getBrandBackgroundColor(brandId: String): Color {
    return when (brandId.lowercase()) {
        "boat" -> Color(0xFFE50914)
        "noise" -> Color(0xFF0F62FE)
        "boult" -> Color(0xFFB71C1C)
        "mivi" -> Color(0xFF7B1FA2)
        "ptron" -> Color(0xFF00838F)
        "crossbeats" -> Color(0xFF263238)
        "fireboltt" -> Color(0xFFE65100)
        "zebronics" -> Color(0xFF1B5E20)
        "wings" -> Color(0xFF00ACC1)
        "apple" -> Color(0xFF1C1C1E)
        "sony" -> Color(0xFF121212)
        "bose" -> Color(0xFF232528)
        "jbl" -> Color(0xFFFF5500)
        "sennheiser" -> Color(0xFF002B49)
        "samsung" -> Color(0xFF1428A0)
        "soundcore" -> Color(0xFF00A8E8)
        "nothing" -> Color(0xFF111111)
        "oneplus" -> Color(0xFFEB0029)
        "realme" -> Color(0xFFFFC900)
        "marshall" -> Color(0xFF1A1A1A)
        "skullcandy" -> Color(0xFF000000)
        "beats" -> Color(0xFFE01F3D)
        "audiotechnica" -> Color(0xFF222222)
        "shure" -> Color(0xFF003B26)
        else -> Color(0xFF333333)
    }
}

@Composable
fun BoatLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        val sailPath = Path().apply {
            moveTo(w * 0.15f, h * 0.78f)
            lineTo(w * 0.50f, h * 0.18f)
            cubicTo(w * 0.65f, h * 0.40f, w * 0.85f, h * 0.60f, w * 0.85f, h * 0.78f)
            lineTo(w * 0.60f, h * 0.78f)
            lineTo(w * 0.50f, h * 0.45f)
            lineTo(w * 0.38f, h * 0.78f)
            close()
        }
        drawPath(sailPath, tint)
    }
}

@Composable
fun NoiseLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 3.0.dp.toPx()

        val nPath = Path().apply {
            moveTo(w * 0.22f, h * 0.78f)
            lineTo(w * 0.22f, h * 0.22f)
            cubicTo(w * 0.38f, h * 0.35f, w * 0.62f, h * 0.65f, w * 0.78f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.78f)
        }
        drawPath(nPath, tint, style = Stroke(width = stroke))
    }
}

@Composable
fun BoultLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        val bPath = Path().apply {
            moveTo(w * 0.25f, h * 0.20f)
            lineTo(w * 0.58f, h * 0.20f)
            cubicTo(w * 0.78f, h * 0.20f, w * 0.78f, h * 0.48f, w * 0.58f, h * 0.48f)
            lineTo(w * 0.38f, h * 0.48f)
            lineTo(w * 0.68f, h * 0.80f)
            lineTo(w * 0.48f, h * 0.80f)
            lineTo(w * 0.25f, h * 0.56f)
            close()
        }
        drawPath(bPath, tint)
    }
}

@Composable
fun MiviLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.6.dp.toPx()

        val mPath = Path().apply {
            moveTo(w * 0.18f, h * 0.78f)
            lineTo(w * 0.18f, h * 0.25f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.82f, h * 0.25f)
            lineTo(w * 0.82f, h * 0.78f)
        }
        drawPath(mPath, tint, style = Stroke(width = stroke))
    }
}

@Composable
fun PtronLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "pTron",
        style = TextStyle(
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 0.5.sp
        ),
        modifier = modifier
    )
}

@Composable
fun CrossbeatsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 3.0.dp.toPx()

        drawLine(color = tint, start = Offset(w * 0.22f, h * 0.22f), end = Offset(w * 0.78f, h * 0.78f), strokeWidth = stroke)
        drawLine(color = tint, start = Offset(w * 0.78f, h * 0.22f), end = Offset(w * 0.22f, h * 0.78f), strokeWidth = stroke)
        drawCircle(color = tint, radius = 2.5.dp.toPx(), center = Offset(w * 0.5f, h * 0.5f))
    }
}

@Composable
fun FireBolttLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        val flamePath = Path().apply {
            moveTo(w * 0.55f, h * 0.15f)
            lineTo(w * 0.25f, h * 0.52f)
            lineTo(w * 0.48f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.85f)
            lineTo(w * 0.75f, h * 0.48f)
            lineTo(w * 0.52f, h * 0.48f)
            close()
        }
        drawPath(flamePath, tint)
    }
}

@Composable
fun ZebronicsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "ZEB",
        style = TextStyle(
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 1.2.sp
        ),
        modifier = modifier
    )
}

@Composable
fun WingsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        val wingPath = Path().apply {
            moveTo(w * 0.15f, h * 0.35f)
            cubicTo(w * 0.35f, h * 0.20f, w * 0.75f, h * 0.25f, w * 0.88f, h * 0.50f)
            cubicTo(w * 0.65f, h * 0.50f, w * 0.35f, h * 0.42f, w * 0.15f, h * 0.35f)
            close()

            moveTo(w * 0.12f, h * 0.60f)
            cubicTo(w * 0.35f, h * 0.48f, w * 0.75f, h * 0.52f, w * 0.88f, h * 0.75f)
            cubicTo(w * 0.65f, h * 0.75f, w * 0.35f, h * 0.68f, w * 0.12f, h * 0.60f)
            close()
        }
        drawPath(wingPath, tint)
    }
}

@Composable
fun AppleLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height

        val leafPath = Path().apply {
            moveTo(w * 0.52f, h * 0.22f)
            cubicTo(w * 0.52f, h * 0.08f, w * 0.65f, h * 0.06f, w * 0.65f, h * 0.06f)
            cubicTo(w * 0.65f, h * 0.20f, w * 0.52f, h * 0.28f, w * 0.52f, h * 0.22f)
            close()
        }
        drawPath(leafPath, tint)

        val bodyPath = Path().apply {
            moveTo(w * 0.50f, h * 0.32f)
            cubicTo(w * 0.42f, h * 0.25f, w * 0.28f, h * 0.29f, w * 0.22f, h * 0.42f)
            cubicTo(w * 0.12f, h * 0.60f, w * 0.20f, h * 0.88f, w * 0.36f, h * 0.94f)
            cubicTo(w * 0.44f, h * 0.97f, w * 0.47f, h * 0.89f, w * 0.53f, h * 0.89f)
            cubicTo(w * 0.59f, h * 0.89f, w * 0.63f, h * 0.97f, w * 0.70f, h * 0.94f)
            cubicTo(w * 0.86f, h * 0.87f, w * 0.93f, h * 0.64f, w * 0.88f, h * 0.55f)
            cubicTo(w * 0.76f, h * 0.50f, w * 0.74f, h * 0.34f, w * 0.86f, h * 0.29f)
            cubicTo(w * 0.78f, h * 0.25f, w * 0.64f, h * 0.26f, w * 0.58f, h * 0.32f)
            close()
        }
        drawPath(bodyPath, tint)
    }
}

@Composable
fun SonyLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "SONY",
        style = TextStyle(
            color = tint,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp
        ),
        modifier = modifier
    )
}

@Composable
fun BoseLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "BOSE",
        style = TextStyle(
            color = tint,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 1.2.sp
        ),
        modifier = modifier
    )
}

@Composable
fun JblLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "JBL!",
        style = TextStyle(
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = (-0.5).sp
        ),
        modifier = modifier
    )
}

@Composable
fun SennheiserLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val stroke = 2.2.dp.toPx()
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.15f, h * 0.25f),
            size = Size(w * 0.70f, h * 0.50f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = stroke)
        )

        val sPath = Path().apply {
            moveTo(w * 0.25f, h * 0.65f)
            lineTo(w * 0.50f, h * 0.35f)
            lineTo(w * 0.75f, h * 0.35f)
        }
        drawPath(sPath, tint, style = Stroke(width = stroke * 1.2f))

        val sPath2 = Path().apply {
            moveTo(w * 0.75f, h * 0.35f)
            lineTo(w * 0.50f, h * 0.65f)
            lineTo(w * 0.25f, h * 0.65f)
        }
        drawPath(sPath2, tint, style = Stroke(width = stroke * 1.2f))
    }
}

@Composable
fun SamsungLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "SAMSUNG",
        style = TextStyle(
            color = tint,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 0.8.sp
        ),
        modifier = modifier
    )
}

@Composable
fun SoundcoreLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height

        val path = Path().apply {
            addOval(Rect(w * 0.20f, h * 0.38f, w * 0.62f, h * 0.80f))
            moveTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.62f, h * 0.18f)
            lineTo(w * 0.62f, h * 0.80f)
            lineTo(w * 0.50f, h * 0.80f)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun NothingLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "(1)",
        style = TextStyle(
            color = tint,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        ),
        modifier = modifier
    )
}

@Composable
fun OnePlusLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "1+",
        style = TextStyle(
            color = tint,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif
        ),
        modifier = modifier
    )
}

@Composable
fun RealmeLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.Black
) {
    Text(
        text = "r",
        style = TextStyle(
            color = tint,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif
        ),
        modifier = modifier
    )
}

@Composable
fun MarshallLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "Marshall",
        style = TextStyle(
            color = tint,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontFamily = FontFamily.Serif
        ),
        modifier = modifier
    )
}

@Composable
fun SkullcandyLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height

        drawCircle(color = tint, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.42f))
        drawRect(color = tint, topLeft = Offset(w * 0.38f, h * 0.60f), size = Size(w * 0.24f, h * 0.25f))
    }
}

@Composable
fun BeatsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 3.2.dp.toPx()

        drawCircle(
            color = tint,
            radius = w * 0.23f,
            center = Offset(w * 0.54f, h * 0.56f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.31f, h * 0.18f),
            end = Offset(w * 0.31f, h * 0.78f),
            strokeWidth = stroke
        )
    }
}

@Composable
fun AudioTechnicaLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.0.dp.toPx()

        val tri1 = Path().apply {
            moveTo(w * 0.50f, h * 0.15f)
            lineTo(w * 0.18f, h * 0.80f)
            lineTo(w * 0.82f, h * 0.80f)
            close()
        }
        drawPath(tri1, tint, style = Stroke(width = stroke))

        val tri2 = Path().apply {
            moveTo(w * 0.50f, h * 0.35f)
            lineTo(w * 0.32f, h * 0.70f)
            lineTo(w * 0.68f, h * 0.70f)
            close()
        }
        drawPath(tri2, tint)
    }
}

@Composable
fun ShureLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Text(
        text = "SHURE",
        style = TextStyle(
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 1.0.sp
        ),
        modifier = modifier
    )
}
