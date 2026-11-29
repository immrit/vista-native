package ir.coffevista.vista_native.features.profile.settings.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold

internal data class LegalSection(val title: String, val content: String)

/** Layout-equivalent native renderer for Flutter's static legal-document screens. */
@Composable
internal fun LegalDocumentScreen(
    title: String,
    heading: String,
    sections: List<LegalSection>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = rememberVistaScreenColors()

    VistaSettingsGlassScaffold(
        title = title,
        onBack = onBack,
        scrollableState = scrollState,
        layoutDirection = LocalLayoutDirection.current,
        modifier = modifier,
    ) { topPadding, bottomPadding, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(PaddingValues(top = topPadding + 8.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp)),
        ) {
            Text(
                text = heading,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            sections.forEach { section ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.card,
                    border = BorderStroke(0.6.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = section.content,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 23.sp),
                            textAlign = TextAlign.Justify,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "آخرین به‌روزرسانی: مهر ۱۴۰۴",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
