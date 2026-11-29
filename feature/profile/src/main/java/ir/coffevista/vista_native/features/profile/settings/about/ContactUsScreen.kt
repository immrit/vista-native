package ir.coffevista.vista_native.features.profile.settings.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsDivider
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGroup
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsSection
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsTile

@Composable
fun ContactUsScreen(
    onBack: () -> Unit,
    onOpenSupportConversation: (conversationId: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ContactUsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var fullName by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var emailText by remember { mutableStateOf("") }
    var subjectText by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    uiState.errorMessage?.let { message ->
        LaunchedEffect(message) { snackbarHostState.showSnackbar(message) }
    }
    LaunchedEffect(uiState.successNonce) {
        if (uiState.successNonce > 0L) {
            fullName = ""
            emailText = ""
            subjectText = ""
            messageText = ""
            snackbarHostState.showSnackbar("پیام شما با موفقیت ارسال شد. با تشکر از همراهی شما.")
        }
    }
    uiState.supportConversationId?.let { conversationId ->
        LaunchedEffect(conversationId) {
            onOpenSupportConversation(conversationId, uiState.supportConversationTitle)
        }
    }

    val scrollState = rememberScrollState()
    val colors = rememberVistaScreenColors()

    VistaSettingsGlassScaffold(
        title = "تماس با ما",
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        scrollableState = scrollState,
        layoutDirection = LocalLayoutDirection.current,
        modifier = modifier,
    ) { topPadding, bottomPadding, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(PaddingValues(top = topPadding + 4.dp, bottom = bottomPadding)),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

                VistaSettingsSection(title = "راه‌های ارتباطی")
                VistaSettingsGroup {
                    VistaSettingsTile(
                        icon = Icons.Outlined.Email,
                        iconColor = Color(0xFF0097C7),
                        iconContainerColor = Color(0xFF0097C7).copy(alpha = 0.12f),
                        title = "ایمیل پشتیبانی",
                        subtitle = "info@cafevista.ir",
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:info@cafevista.ir")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                    )
                    VistaSettingsDivider()
                    VistaSettingsTile(
                        icon = Icons.Outlined.HeadsetMic,
                        iconColor = Color(0xFF4CAF50),
                        iconContainerColor = Color(0xFF4CAF50).copy(alpha = 0.12f),
                        title = "پشتیبانی درون‌برنامه‌ای",
                        subtitle = "گفتگوی آنلاین با تیم پشتیبانی ویستا",
                        onClick = {
                            viewModel.openSupportChat()
                        },
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Feedback Form
                VistaSettingsSection(title = "ارسال پیام یا بازخورد")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colors.card,
                    ),
                    border = BorderStroke(0.6.dp, colors.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("نام و نام خانوادگی") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = emailText,
                            onValueChange = { emailText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("ایمیل") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = subjectText,
                            onValueChange = { subjectText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("موضوع") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            label = { Text("متن پیام یا نظر شما") },
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 5,
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.submit(fullName, emailText, subjectText, messageText)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .vistaPressScale(0.97f, enabled = !uiState.isSubmitting),
                            shape = RoundedCornerShape(14.dp),
                            enabled = !uiState.isSubmitting,
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else Text("ارسال پیام", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
}
