package com.android.sonokit.ui.catalog

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.android.sonokit.R
import com.android.sonokit.driver.FormFactor
import com.android.sonokit.driver.ProductCategory

/**
 * Custom vector icon depicting twin wireless earbuds side-by-side
 * with stems and silicone tips.
 */
val TwsEarbudsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TwsEarbudsIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Left Earbud: Silicone Tip & Body with Stem
        path(fill = SolidColor(Color.Black)) {
            // Left Silicone Tip
            moveTo(6.5f, 2.5f)
            curveTo(5.1f, 2.5f, 4.0f, 3.6f, 4.0f, 5.0f)
            curveTo(4.0f, 6.0f, 4.6f, 6.8f, 5.5f, 7.2f)
            lineTo(7.5f, 7.2f)
            curveTo(8.4f, 6.8f, 9.0f, 6.0f, 9.0f, 5.0f)
            curveTo(9.0f, 3.6f, 7.9f, 2.5f, 6.5f, 2.5f)
            close()

            // Left Housing & Stem
            moveTo(6.5f, 7.5f)
            curveTo(4.5f, 7.5f, 3.0f, 9.0f, 3.0f, 11.0f)
            curveTo(3.0f, 12.5f, 4.0f, 13.7f, 5.5f, 14.1f)
            lineTo(5.5f, 19.5f)
            curveTo(5.5f, 20.3f, 6.0f, 21.0f, 6.75f, 21.0f)
            curveTo(7.5f, 21.0f, 8.0f, 20.3f, 8.0f, 19.5f)
            lineTo(8.0f, 14.1f)
            curveTo(9.5f, 13.7f, 10.5f, 12.5f, 10.5f, 11.0f)
            curveTo(10.5f, 9.0f, 9.0f, 7.5f, 6.5f, 7.5f)
            close()
        }

        // Right Earbud: Silicone Tip & Body with Stem
        path(fill = SolidColor(Color.Black)) {
            // Right Silicone Tip
            moveTo(17.5f, 2.5f)
            curveTo(16.1f, 2.5f, 15.0f, 3.6f, 15.0f, 5.0f)
            curveTo(15.0f, 6.0f, 15.6f, 6.8f, 16.5f, 7.2f)
            lineTo(18.5f, 7.2f)
            curveTo(19.4f, 6.8f, 20.0f, 6.0f, 20.0f, 5.0f)
            curveTo(20.0f, 3.6f, 18.9f, 2.5f, 17.5f, 2.5f)
            close()

            // Right Housing & Stem
            moveTo(17.5f, 7.5f)
            curveTo(15.0f, 7.5f, 13.5f, 9.0f, 13.5f, 11.0f)
            curveTo(13.5f, 12.5f, 14.5f, 13.7f, 16.0f, 14.1f)
            lineTo(16.0f, 19.5f)
            curveTo(16.0f, 20.3f, 16.5f, 21.0f, 17.25f, 21.0f)
            curveTo(18.0f, 21.0f, 18.5f, 20.3f, 18.5f, 19.5f)
            lineTo(18.5f, 14.1f)
            curveTo(20.0f, 13.7f, 21.0f, 12.5f, 21.0f, 11.0f)
            curveTo(21.0f, 9.0f, 19.5f, 7.5f, 17.5f, 7.5f)
            close()
        }
    }.build()
}

/**
 * FormFactorIcon composable:
 *  - FormFactor.EARBUDS / FormFactor.Earbuds -> R.drawable.ic_tws
 *  - FormFactor.HEADPHONES / FormFactor.Headphones -> R.drawable.ic_headphones
 *  - FormFactor.SPEAKERS / FormFactor.Speaker / FormFactor.Speakers -> R.drawable.ic_speaker
 */
@Composable
fun FormFactorIcon(
    formFactor: FormFactor,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val resId = when (formFactor) {
        FormFactor.EARBUDS, FormFactor.Earbuds -> R.drawable.ic_tws
        FormFactor.HEADPHONES, FormFactor.Headphones -> R.drawable.ic_headphones
        FormFactor.SPEAKERS, FormFactor.Speaker, FormFactor.Speakers -> R.drawable.ic_speaker
    }
    Icon(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

/**
 * FormFactorIcon composable overload taking ProductCategory.
 */
@Composable
fun FormFactorIcon(
    category: ProductCategory,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val formFactor = when (category) {
        ProductCategory.EARBUDS, ProductCategory.ALL -> FormFactor.EARBUDS
        ProductCategory.HEADPHONES -> FormFactor.HEADPHONES
        ProductCategory.SPEAKERS -> FormFactor.SPEAKERS
    }
    FormFactorIcon(
        formFactor = formFactor,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

