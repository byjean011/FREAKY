package com.freaky.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens do FREAKY: dark mode de alto contraste e cores funcionais. */
internal object FreakyDesign {
    val background = Color(0xFF000000)
    val surface = Color(0xFF0D0E11)
    val surfaceElevated = Color(0xFF14161B)
    val surfaceHighest = Color(0xFF1C1F26)
    val primary = Color(0xFFF5F7FA)
    val secondary = Color(0xFFB5BBC6)
    val muted = Color(0xFF858D9A)
    val divider = Color(0xFF262B36)
    val border = Color(0xFF262B36)

    val accent = Color(0xFF0A84FF)
    val success = Color(0xFF30D158)
    val successContainer = Color(0x2630D158)
    val gold = Color(0xFFFFD60A)
    val danger = Color(0xFFFF453A)
    val warning = Color(0xFFFF9F0A)

    val radiusSmall = 10.dp
    val radiusMedium = 15.dp
    val radiusLarge = 20.dp
    val pagePadding = 18.dp
    val sectionSpacing = 18.dp
    val controlHeight = 48.dp
}

@Composable
internal fun FreakyCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(FreakyDesign.radiusMedium),
        border = BorderStroke(1.dp, FreakyDesign.border),
        colors = CardDefaults.cardColors(containerColor = FreakyDesign.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            content = content
        )
    }
}

@Composable
internal fun FreakySectionTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = FreakyDesign.primary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = FreakyDesign.muted, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun FreakyMetricCard(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    FreakyCard(modifier) {
        Text(label.uppercase(), color = FreakyDesign.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        Text(value, color = FreakyDesign.primary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(detail, color = FreakyDesign.secondary, fontSize = 10.sp)
    }
}
