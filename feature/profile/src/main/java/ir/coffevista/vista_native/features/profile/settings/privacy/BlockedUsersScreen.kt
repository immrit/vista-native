package ir.coffevista.vista_native.features.profile.settings.privacy

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateIllustration
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.inferVistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold

data class BlockedUserUiModel(
    val id: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String?,
)

@Composable
fun BlockedUsersScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BlockedUsersViewModel = hiltViewModel(),
) {
    var searchQuery by remember { mutableStateOf("") }
    var userToUnblock by remember { mutableStateOf<BlockedUserUiModel?>(null) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val blockedUsers = uiState.users
    val context = LocalContext.current
    uiState.feedbackMessage?.let { message ->
        LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }

    val filteredList = blockedUsers.filter {
        it.username.contains(searchQuery, ignoreCase = true) ||
            it.fullName.contains(searchQuery, ignoreCase = true)
    }

    val listState = rememberLazyListState()
    val colors = rememberVistaScreenColors()

    VistaSettingsGlassScaffold(
        title = "کاربران مسدود شده",
        onBack = onBack,
        scrollableState = listState,
        layoutDirection = LocalLayoutDirection.current,
        modifier = modifier,
    ) { topPadding, bottomPadding, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding + 4.dp),
        ) {
            if (blockedUsers.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { Text("جستجوی کاربر...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.card,
                        unfocusedContainerColor = colors.card,
                    ),
                    singleLine = true,
                )
            }

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                } else if (uiState.errorMessage != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            VistaViuStateIllustration(
                                kind = inferVistaViuStateKind(uiState.errorMessage, isError = true),
                                size = 136.dp,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(uiState.errorMessage!!, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(onClick = viewModel::refresh) { Text("تلاش مجدد") }
                        }
                    }
                } else if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            VistaViuStateIllustration(
                                kind = if (searchQuery.isBlank()) VistaViuStateKind.Locked else VistaViuStateKind.SearchEmpty,
                                size = 148.dp,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "هیچ کاربری مسدود نشده است" else "کاربری با این مشخصات یافت نشد",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                ),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPadding),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredList, key = { it.id }) { user ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = colors.card,
                                ),
                                border = BorderStroke(0.6.dp, colors.cardBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                        onClick = { userToUnblock = user },
                        enabled = !uiState.isMutating,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    ) {
                                        Text("رفع مسدودیت", fontSize = 12.5.sp)
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = user.fullName.ifBlank { user.username },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                            ),
                                        )
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp,
                                            ),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!user.avatarUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = user.avatarUrl,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        userToUnblock?.let { user ->
            AlertDialog(
                onDismissRequest = { userToUnblock = null },
                title = { Text("رفع مسدودیت کاربر") },
                text = { Text("آیا مطمئن هستید که می‌خواهید @${user.username} را از مسدودیت خارج کنید؟") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.unblock(user)
                            userToUnblock = null
                        },
                        enabled = !uiState.isMutating,
                    ) {
                        Text("رفع مسدودیت", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { userToUnblock = null }) {
                        Text("انصراف")
                    }
                },
                shape = RoundedCornerShape(20.dp),
            )
        }
}
