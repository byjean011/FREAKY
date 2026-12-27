package com.freaky.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tokens visuais compartilhados do FREAKY. */
internal object FreakyDesign {
    val background = Color(0xFF090909)
    val surface = Color(0xFF171717)
    val surfaceElevated = Color(0xFF202020)
    val primary = Color(0xFFF5F5F5)
    val secondary = Color(0xFFBDBDBD)
    val muted = Color(0xFF858585)
    val divider = Color(0xFF303030)
    val accent = Color(0xFFB7F36B)
    val warning = Color(0xFFFFC66D)
    val danger = Color(0xFFFF7777)
    val radiusSmall = 10.dp
    val radiusMedium = 15.dp
    val radiusLarge = 20.dp
    val pagePadding = 18.dp
    val sectionSpacing = 18.dp
}

@Composable
internal fun FreakyCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(FreakyDesign.radiusMedium),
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
