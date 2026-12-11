package com.android.sonokit.ui.catalog

import com.android.sonokit.network.ConnectionState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.sonokit.R
import com.android.sonokit.driver.AppleModelSpec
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
        if (keywords.any { keyword -> upperName.contains(keyword) } || upperName.contains(name.uppercase())) {
            return true
        }
        // Apple owns Beats; match whole-word "BEATS" without matching "Crossbeats"
        return id == "apple" && Regex("\\bBEATS\\b").containsMatchIn(upperName)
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
            DeviceModel("AirPods 4 (Base)", ProductCategory.EARBUDS, listOf("AIRPODS 4 BASE", "AIRPODS 4 (BASE)")),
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
        keywords = listOf("SONY", "WH-1000", "WF-1000", "LINKBUDS", "MDR", "SRS-XB", "ULT FIELD", "WH-CH", "WH-XB", "WF-C", "WF-SP"),
        models = listOf(
            // FLAGSHIP TWS
            DeviceModel("WF-1000XM6", ProductCategory.EARBUDS, listOf("WF-1000XM6", "WF1000XM6")),
            DeviceModel("WF-1000XM5", ProductCategory.EARBUDS, listOf("WF-1000XM5", "WF1000XM5")),
            DeviceModel("WF-1000XM4", ProductCategory.EARBUDS, listOf("WF-1000XM4", "WF1000XM4")),
            DeviceModel("WF-1000XM3", ProductCategory.EARBUDS, listOf("WF-1000XM3", "WF1000XM3")),
            DeviceModel("WF-1000X", ProductCategory.EARBUDS, listOf("WF-1000X", "WF1000X")),
            // FLAGSHIP OVER-EAR
            DeviceModel("WH-1000XM6", ProductCategory.HEADPHONES, listOf("WH-1000XM6", "WH1000XM6")),
            DeviceModel("WH-1000XM5", ProductCategory.HEADPHONES, listOf("WH-1000XM5", "WH1000XM5")),
            DeviceModel("WH-1000XM4", ProductCategory.HEADPHONES, listOf("WH-1000XM4", "WH1000XM4")),
            DeviceModel("WH-1000XM3", ProductCategory.HEADPHONES, listOf("WH-1000XM3", "WH1000XM3")),
            DeviceModel("WH-1000XM2", ProductCategory.HEADPHONES, listOf("WH-1000XM2", "WH1000XM2")),
            DeviceModel("MDR-1000X", ProductCategory.HEADPHONES, listOf("MDR-1000X", "MDR1000X")),
            // MID-RANGE OVER-EAR
            DeviceModel("WH-CH720N", ProductCategory.HEADPHONES, listOf("WH-CH720N", "WHCH720N")),
            DeviceModel("WH-XB910N", ProductCategory.HEADPHONES, listOf("WH-XB910N", "WHXB910N")),
            DeviceModel("WH-XB900N", ProductCategory.HEADPHONES, listOf("WH-XB900N", "WHXB900N")),
            DeviceModel("WH-CH520", ProductCategory.HEADPHONES, listOf("WH-CH520", "WHCH520")),
            DeviceModel("WH-CH510", ProductCategory.HEADPHONES, listOf("WH-CH510", "WHCH510")),
            // MID-RANGE TWS
            DeviceModel("WF-C700N", ProductCategory.EARBUDS, listOf("WF-C700N", "WFC700N")),
            DeviceModel("WF-SP800N", ProductCategory.EARBUDS, listOf("WF-SP800N", "WFSP800N")),
            DeviceModel("WF-SP700N", ProductCategory.EARBUDS, listOf("WF-SP700N", "WFSP700N")),
            // LINKBUDS SERIES
            DeviceModel("LinkBuds S", ProductCategory.EARBUDS, listOf("LINKBUDS S", "LINKBUDSS")),
            DeviceModel("LinkBuds", ProductCategory.EARBUDS, listOf("LINKBUDS", "LINKBUD")),
            DeviceModel("LinkBuds Open", ProductCategory.EARBUDS, listOf("LINKBUDS OPEN", "LINKBUD OPEN")),
            // SPEAKERS
            DeviceModel("SRS-XB13", ProductCategory.SPEAKERS, listOf("SRS-XB13", "SRSXB13")),
            DeviceModel("ULT Field 7", ProductCategory.SPEAKERS, listOf("ULT FIELD 7", "ULT FIELD")),
            DeviceModel("ULT Field 1", ProductCategory.SPEAKERS, listOf("ULT FIELD 1", "ULT FIELD1"))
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

    // LG - TWS, Neckbands, Speakers, Soundbars, Home Theaters
    BrandItem(
        id = "lg",
        name = "LG",
        icon = Icons.Rounded.Speaker,
        keywords = listOf("LG", "TONE", "FREE", "HBS-", "FN", "T90", "S40", "SPK", "XBOOM", "SN", "DS", "SP"),
        models = listOf(
            // TWS Earbuds
            DeviceModel("LG Tone Free T90", ProductCategory.EARBUDS, listOf("TONE FREE T90", "T90")),
            DeviceModel("LG Tone Free TF8Q", ProductCategory.EARBUDS, listOf("TONE FREE TF8Q", "TF8Q")),
            DeviceModel("LG Tone Free TF7Q", ProductCategory.EARBUDS, listOf("TONE FREE TF7Q", "TF7Q")),
            DeviceModel("LG Tone Free FP9", ProductCategory.EARBUDS, listOf("TONE FREE FP9", "FP9")),
            DeviceModel("LG Tone Free FP8", ProductCategory.EARBUDS, listOf("TONE FREE FP8", "FP8")),
            DeviceModel("LG Tone Free FP5", ProductCategory.EARBUDS, listOf("TONE FREE FP5", "FP5")),
            // Neckbands
            DeviceModel("LG Tone Flex XL7", ProductCategory.HEADPHONES, listOf("TONE FLEX XL7", "XL7")),
            DeviceModel("LG Tone Free FN7", ProductCategory.HEADPHONES, listOf("TONE FREE FN7", "FN7")),
            DeviceModel("LG Tone Free FN6", ProductCategory.HEADPHONES, listOf("TONE FREE FN6", "FN6")),
            DeviceModel("LG Tone Free HBS-FN4", ProductCategory.HEADPHONES, listOf("HBS-FN4", "HBS FN4")),
            DeviceModel("LG Tone Pro HBS-1100", ProductCategory.HEADPHONES, listOf("HBS-1100", "HBS 1100")),
            DeviceModel("LG Tone Active HBS-A100", ProductCategory.HEADPHONES, listOf("HBS-A100", "HBS A100")),
            // Party Speakers / XBOOM
            DeviceModel("LG XBOOM 360 XO3Q", ProductCategory.SPEAKERS, listOf("XBOOM 360 XO3Q", "XO3Q", "XBOOM 360")),
            DeviceModel("LG XBOOM Go XG9Q", ProductCategory.SPEAKERS, listOf("XBOOM GO XG9Q", "XG9Q")),
            DeviceModel("LG XBOOM Go XG7Q", ProductCategory.SPEAKERS, listOf("XBOOM GO XG7Q", "XG7Q")),
            DeviceModel("LG XBOOM RL9Q", ProductCategory.SPEAKERS, listOf("XBOOM RL9Q", "RL9Q")),
            DeviceModel("LG XBOOM XL7S", ProductCategory.SPEAKERS, listOf("XBOOM XL7S", "XL7S")),
            // Soundbars
            DeviceModel("LG S95TR", ProductCategory.SPEAKERS, listOf("S95TR", "LG S95TR")),
            DeviceModel("LG S90TY", ProductCategory.SPEAKERS, listOf("S90TY", "LG S90TY")),
            DeviceModel("LG S77S", ProductCategory.SPEAKERS, listOf("S77S", "LG S77S")),
            DeviceModel("LG S60TR", ProductCategory.SPEAKERS, listOf("S60TR", "LG S60TR")),
            DeviceModel("LG S40T (5E)", ProductCategory.SPEAKERS, listOf("S40T", "S40T 5E", "LG S40T")),
            DeviceModel("LG S40Q", ProductCategory.SPEAKERS, listOf("S40Q", "LG S40Q")),
            // Home Theater Systems
            DeviceModel("LG DH900", ProductCategory.SPEAKERS, listOf("DH900", "LG DH900")),
            DeviceModel("LG LHB675N", ProductCategory.SPEAKERS, listOf("LHB675N", "LG LHB675N"))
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
private fun modelMatchScore(model: DeviceModel, deviceName: String): Int {
    val upperName = deviceName.uppercase()
    var best = 0
    for (kw in model.keywords) {
        if (upperName.contains(kw) && kw.length > best) best = kw.length
    }
    val upperClean = model.cleanName.uppercase()
    if (upperName.contains(upperClean) && upperClean.length > best) best = upperClean.length
    val upperFull = model.name.uppercase()
    if (upperName.contains(upperFull) && upperFull.length > best) best = upperFull.length
    return best
}

@android.annotation.SuppressLint("MissingPermission")
fun findMatchingConnectedDeviceForModel(
    brand: BrandItem,
    model: DeviceModel?,
    devices: List<AudioDeviceMetadata>,
    context: Context,
    resolvedModelName: String? = null
): AudioDeviceMetadata? {
    fun matchesTarget(deviceName: String): Boolean {
        if (model == null) return brand.matchesDevice(deviceName)
        if (!resolvedModelName.isNullOrBlank() && brand.matchesDevice(deviceName)) {
            if (model.name.equals(resolvedModelName, ignoreCase = true)) return true
            if (brand.models.any { it.name.equals(resolvedModelName, ignoreCase = true) }) return false
        }
        val myScore = modelMatchScore(model, deviceName)
        val bestOtherScore = brand.models
            .filter { it.name != model.name }
            .maxOfOrNull { modelMatchScore(it, deviceName) } ?: 0
        if (myScore > 0) {
            return myScore >= bestOtherScore
        }
        if (bestOtherScore > 0) return false
        // If user has a generic "AirPods 4" without "(with ANC)" / "(Base)", match AirPods 4 variants only
        val upperName = deviceName.uppercase()
        if (brand.id == "apple" && upperName.contains("AIRPODS 4") && model.name.startsWith("AirPods 4")) {
            return true
        }
        return false
    }

    // 1. Check devices in scanned/discovered list that are connected (prefer exact model match)
    val connectedInList = devices.filter { it.connectionState == ConnectionState.CONNECTED }
    val exactInList = if (model != null) {
        connectedInList.find {
            (it.name.equals(model.name, ignoreCase = true) || it.name.equals(model.cleanName, ignoreCase = true)) &&
                matchesTarget(it.name)
        }
    } else null
    if (exactInList != null) return exactInList

    val matchInList = connectedInList.find { matchesTarget(it.name) }
    if (matchInList != null) return matchInList

    // 2. Collect bonded Bluetooth devices so we can resolve real MAC addresses
    val bondedList: Set<android.bluetooth.BluetoothDevice> = try {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        @Suppress("DEPRECATION")
        val adapter = bluetoothManager?.adapter ?: android.bluetooth.BluetoothAdapter.getDefaultAdapter()
        if (adapter != null && adapter.isEnabled) adapter.bondedDevices ?: emptySet() else emptySet()
    } catch (_: Exception) {
        emptySet()
    }

    // 3. Check live AudioManager output devices
    try {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { info ->
            val productName = info.productName?.toString()
            if (!productName.isNullOrBlank() && matchesTarget(productName)) {
                val existingInDevices = devices.find { it.name.equals(productName, ignoreCase = true) }
                if (existingInDevices != null) return existingInDevices

                val realAddressFromOutput = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
                    info.address.isNotBlank() &&
                    android.bluetooth.BluetoothAdapter.checkBluetoothAddress(info.address)
                ) {
                    info.address
                } else null

                val realAddressFromBonded = bondedList.firstOrNull { btDevice ->
                    val btName = try { btDevice.name } catch (_: SecurityException) { null }
                    !btName.isNullOrBlank() && btName.equals(productName, ignoreCase = true)
                }?.let { try { it.address } catch (_: SecurityException) { null } }

                val resolvedAddress = realAddressFromOutput ?: realAddressFromBonded ?: "connected_${productName.hashCode()}"
                val inferredType = com.android.sonokit.scanner.BluetoothInspector.inferDeviceType(productName, resolvedAddress)
                return AudioDeviceMetadata(
                    id = resolvedAddress,
                    name = productName,
                    address = resolvedAddress,
                    deviceType = inferredType,
                    connectionState = ConnectionState.CONNECTED
                )
            }
        }
    } catch (e: Exception) {
        Log.w("BrandCatalog", "Error querying AudioManager output devices: ${e.message}")
    }

    // 4. Check paired/bonded Bluetooth devices that were marked connected in scanned list
    bondedList.forEach { btDevice ->
        val name = try { btDevice.name } catch (_: SecurityException) { null }
        if (!name.isNullOrBlank() && matchesTarget(name)) {
            val matching = devices.find { it.address == btDevice.address || it.name.equals(name, ignoreCase = true) }
            if (matching != null && matching.connectionState == ConnectionState.CONNECTED) {
                return matching
            }
        }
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
    activeAppleModelSpec: AppleModelSpec? = null,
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
            activeAppleModelSpec = activeAppleModelSpec,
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
    modifier: Modifier = Modifier,
    isConnected: Boolean = false,
    subtitle: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isConnected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            FormFactorIcon(
                category = model.category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isConnected) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "Connected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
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
            val emblemModifier = Modifier.fillMaxSize(0.58f)
            val wordmarkModifier = Modifier.fillMaxSize(0.74f)
            when (brand.id.lowercase()) {
                "boat" -> BoatLogoMark(modifier = emblemModifier)
                "noise" -> NoiseLogoMark(modifier = emblemModifier)
                "boult" -> BoultLogoMark(modifier = emblemModifier)
                "mivi" -> MiviLogoMark(modifier = emblemModifier)
                "ptron" -> PtronLogoMark(modifier = emblemModifier)
                "crossbeats" -> CrossbeatsLogoMark(modifier = emblemModifier)
                "fireboltt" -> FireBolttLogoMark(modifier = emblemModifier)
                "zebronics" -> ZebronicsLogoMark(modifier = emblemModifier)
                "wings" -> WingsLogoMark(modifier = emblemModifier)
                "apple" -> AppleLogoMark(modifier = emblemModifier)
                "sony" -> SonyLogoMark(modifier = wordmarkModifier)
                "bose" -> BoseLogoMark(modifier = wordmarkModifier)
                "jbl" -> JblLogoMark(modifier = emblemModifier)
                "sennheiser" -> SennheiserLogoMark(modifier = emblemModifier)
                "samsung" -> SamsungLogoMark(modifier = wordmarkModifier)
                "soundcore" -> SoundcoreLogoMark(modifier = emblemModifier)
                "nothing" -> NothingLogoMark(modifier = emblemModifier)
                "oneplus" -> OnePlusLogoMark(modifier = emblemModifier)
                "realme" -> RealmeLogoMark(modifier = wordmarkModifier)
                "marshall" -> MarshallLogoMark(modifier = emblemModifier)
                "skullcandy" -> SkullcandyLogoMark(modifier = emblemModifier)
                "beats" -> BeatsLogoMark(modifier = emblemModifier)
                "audiotechnica" -> AudioTechnicaLogoMark(modifier = emblemModifier)
                "shure" -> ShureLogoMark(modifier = wordmarkModifier)
                "lg" -> LgLogoMark(modifier = wordmarkModifier)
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
        "boat" -> Color(0xFFE20722)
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
        "lg" -> Color(0xFFA50034)
        else -> Color(0xFF333333)
    }
}

@Composable
fun BoatLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_boat),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun NoiseLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_noise),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun BoultLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_boult),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun MiviLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_mivi),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun PtronLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_ptron),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun CrossbeatsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_crossbeats),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun FireBolttLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_fireboltt),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun ZebronicsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_zebronics),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun WingsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_wings),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun AppleLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_apple),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun SonyLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_sony),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}

@Composable
fun BoseLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_bose),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}

@Composable
fun JblLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_jbl),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun SennheiserLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_sennheiser),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun SamsungLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_samsung),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}

@Composable
fun SoundcoreLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_soundcore),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(24.dp) else modifier
    )
}

@Composable
fun NothingLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_nothing),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun OnePlusLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_oneplus),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun RealmeLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.Black
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_realme),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}

@Composable
fun MarshallLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_marshall),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun SkullcandyLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_skullcandy),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(24.dp) else modifier
    )
}

@Composable
fun BeatsLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_beats),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun AudioTechnicaLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_audiotechnica),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(26.dp) else modifier
    )
}

@Composable
fun ShureLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_shure),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}

@Composable
fun LgLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_lg),
        contentDescription = null,
        tint = tint,
        modifier = if (modifier == Modifier) Modifier.size(28.dp) else modifier
    )
}
