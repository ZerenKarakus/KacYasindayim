package com.zeren.kacyasindayim.ui.screens.settings

import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class UserAccount(
    val name: String,
    val email: String
)

@Composable
fun SettingsScreen(
    activeAccount: UserAccount,
    accounts: List<UserAccount>,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onAccountSelected: (UserAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    val backgroundColors = if (isDarkMode) {
        listOf(
            Color(0xFF17131F),
            Color(0xFF211A2C),
            Color(0xFF121016)
        )
    } else {
        listOf(
            Color(0xFFF2EDFF),
            Color(0xFFF8F7FF),
            Color.White
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = backgroundColors
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 24.dp,
                bottom = 30.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Ayarlar",
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = "Hesabınızı ve uygulama görünümünü yönetin",
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            item {
                ActiveAccountCard(
                    account = activeAccount
                )
            }

            item {
                AppearanceCard(
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange
                )
            }

            item {
                AccountsCard(
                    activeAccount = activeAccount,
                    accounts = accounts,
                    onAccountSelected = onAccountSelected,
                    onAddAccountClick = onAddAccountClick
                )
            }

            item {
                AccountActionsCard(
                    onDeleteClick = {
                        showDeleteDialog = true
                    },
                    onLogoutClick = onLogoutClick
                )
            }
        }
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            account = activeAccount,
            onConfirm = {
                showDeleteDialog = false
                onDeleteAccountClick()
            },
            onDismiss = {
                showDeleteDialog = false
            }
        )
    }
}

@Composable
private fun ActiveAccountCard(
    account: UserAccount
) {
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .background(
                        color = Color(0xFF6C4BC1),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = account.name
                        .trim()
                        .firstOrNull()
                        ?.uppercase()
                        ?: "?",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = "Aktif Hesap",
                    color = Color(0xFF6C4BC1),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = account.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = account.email,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun AppearanceCard(
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit
) {
    SettingsCard {
        Text(
            text = "Görünüm",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isDarkMode) {
                        "Karanlık Mod"
                    } else {
                        "Aydınlık Mod"
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = if (isDarkMode) {
                        "Koyu renkli uygulama görünümü kullanılıyor."
                    } else {
                        "Açık renkli uygulama görünümü kullanılıyor."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }

            Switch(
                checked = isDarkMode,
                onCheckedChange = onDarkModeChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF6C4BC1),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFB8B0C9)
                )
            )
        }
    }
}

@Composable
private fun AccountsCard(
    activeAccount: UserAccount,
    accounts: List<UserAccount>,
    onAccountSelected: (UserAccount) -> Unit,
    onAddAccountClick: () -> Unit
) {
    SettingsCard {
        Text(
            text = "Hesaplar",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        accounts.forEachIndexed { index, account ->
            AccountRow(
                account = account,
                isSelected = account.email == activeAccount.email,
                onClick = {
                    onAccountSelected(account)
                }
            )

            if (index != accounts.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onAddAccountClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(51.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6C4BC1),
                contentColor = Color.White
            )
        ) {
            Text(
                text = "+ Yeni Hesap Ekle",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun AccountRow(
    account: UserAccount,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 4.dp,
            vertical = 7.dp
        )
    ) {
        Box(
            modifier = Modifier
                .size(43.dp)
                .background(
                    color = if (isSelected) {
                        Color(0xFF6C4BC1)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = account.name
                    .trim()
                    .firstOrNull()
                    ?.uppercase()
                    ?: "?",
                color = if (isSelected) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = account.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = account.email,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }

        RadioButton(
            selected = isSelected,
            onClick = onClick
        )
    }
}

@Composable
private fun AccountActionsCard(
    onDeleteClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    SettingsCard {
        Text(
            text = "Hesap İşlemleri",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(15.dp))

        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(
                width = 1.dp,
                color = Color(0xFF6C4BC1)
            )
        ) {
            Text(
                text = "Hesaptan Çıkış Yap",
                color = Color(0xFF6C4BC1),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(11.dp))

        OutlinedButton(
            onClick = onDeleteClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(
                width = 1.dp,
                color = Color(0xFFBA1A1A)
            )
        ) {
            Text(
                text = "Hesabı Sil",
                color = Color(0xFFBA1A1A),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
private fun DeleteAccountDialog(
    account: UserAccount,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Hesap silinsin mi?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "${account.email} hesabını silmek istediğinizden emin misiniz? Bu hesaba ait tahmin geçmişi de silinecektir."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text(
                    text = "Hesabı Sil",
                    color = Color(0xFFBA1A1A),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(text = "Vazgeç")
            }
        }
    )
}

