package com.zeren.kacyasindayim

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.zeren.kacyasindayim.data.local.AppDatabase
import com.zeren.kacyasindayim.data.repository.AuthenticationResult
import com.zeren.kacyasindayim.data.repository.PredictionRepository
import com.zeren.kacyasindayim.data.repository.UserRepository
import com.zeren.kacyasindayim.ui.components.AppBottomNavigationBar
import com.zeren.kacyasindayim.ui.components.AppScreen
import com.zeren.kacyasindayim.ui.screens.auth.AuthScreen
import com.zeren.kacyasindayim.ui.screens.history.HistoryScreen
import com.zeren.kacyasindayim.ui.screens.home.HomeScreen
import com.zeren.kacyasindayim.ui.screens.prediction.PredictionScreen
import com.zeren.kacyasindayim.ui.screens.settings.SettingsScreen
import com.zeren.kacyasindayim.ui.screens.settings.UserAccount
import com.zeren.kacyasindayim.ui.screens.splash.AppSplashScreen
import com.zeren.kacyasindayim.ui.theme.KacYasindayimTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()

            val database = remember(context) {
                AppDatabase.getInstance(context.applicationContext)
            }

            val predictionRepository = remember(database) {
                PredictionRepository(
                    context = context.applicationContext,
                    userDao = database.userDao(),
                    predictionDao = database.predictionDao()
                )
            }

            val userRepository = remember(database) {
                UserRepository(database.userDao())
            }

            val storedUsers by database
                .userDao()
                .observeAllUsers()
                .collectAsState(initial = emptyList())

            val accounts = remember(storedUsers) {
                storedUsers.map { user ->
                    UserAccount(
                        name = user.name,
                        email = user.email
                    )
                }
            }

            var showSplashScreen by rememberSaveable {
                mutableStateOf(true)
            }

            var isDarkMode by rememberSaveable {
                mutableStateOf(false)
            }

            var isAuthenticated by remember {
                mutableStateOf(false)
            }

            var activeAccountEmail by remember {
                mutableStateOf("")
            }

            var sessionAccount by remember {
                mutableStateOf<UserAccount?>(null)
            }

            var isDeletingAccount by remember {
                mutableStateOf(false)
            }

            var accountPendingDeletion by remember {
                mutableStateOf<UserAccount?>(null)
            }

            var deleteAccountPassword by remember {
                mutableStateOf("")
            }

            var deleteAccountError by remember {
                mutableStateOf<String?>(null)
            }

            val activeAccount = accounts.firstOrNull { account ->
                account.email.equals(
                    activeAccountEmail,
                    ignoreCase = true
                )
            } ?: sessionAccount?.takeIf { account ->
                account.email.equals(
                    activeAccountEmail,
                    ignoreCase = true
                )
            }

            LaunchedEffect(Unit) {
                delay(1200L)
                showSplashScreen = false
            }

            KacYasindayimTheme(
                darkTheme = isDarkMode,
                dynamicColor = false
            ) {
                when {
                    showSplashScreen -> {
                        AppSplashScreen()
                    }

                    !isAuthenticated -> {
                        AuthScreen(
                            onAuthenticationSuccess = { userName, email ->
                                val authenticatedAccount = UserAccount(
                                    name = userName,
                                    email = email
                                )

                                sessionAccount = authenticatedAccount
                                activeAccountEmail = email
                                isAuthenticated = true
                            }
                        )
                    }

                    activeAccount == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    else -> {
                        MainApplicationContent(
                            activeAccount = activeAccount,
                            accounts = accounts,
                            isDarkMode = isDarkMode,
                            onDarkModeChange = { enabled ->
                                isDarkMode = enabled
                            },
                            onAccountSelected = { selectedAccount ->
                                sessionAccount = selectedAccount
                                activeAccountEmail = selectedAccount.email
                            },
                            onAddAccountClick = {
                                sessionAccount = null
                                isAuthenticated = false
                            },
                            onDeleteAccountClick = {
                                if (!isDeletingAccount) {
                                    accountPendingDeletion = activeAccount
                                    deleteAccountPassword = ""
                                    deleteAccountError = null
                                }
                            },
                            onLogoutClick = {
                                sessionAccount = null
                                activeAccountEmail = ""
                                isAuthenticated = false
                            }
                        )
                    }
                }

                accountPendingDeletion?.let { accountToDelete ->
                    DeleteAccountPasswordDialog(
                        accountEmail = accountToDelete.email,
                        password = deleteAccountPassword,
                        onPasswordChange = { password ->
                            deleteAccountPassword = password
                            deleteAccountError = null
                        },
                        errorMessage = deleteAccountError,
                        isProcessing = isDeletingAccount,
                        onDismiss = {
                            if (!isDeletingAccount) {
                                accountPendingDeletion = null
                                deleteAccountPassword = ""
                                deleteAccountError = null
                            }
                        },
                        onConfirm = {
                            if (deleteAccountPassword.isBlank()) {
                                deleteAccountError =
                                    "Hesabı silmek için şifrenizi girin."
                            } else if (!isDeletingAccount) {
                                isDeletingAccount = true
                                deleteAccountError = null

                                coroutineScope.launch {
                                    try {
                                        when (
                                            val authenticationResult =
                                                userRepository.loginUser(
                                                    email = accountToDelete.email,
                                                    password = deleteAccountPassword
                                                )
                                        ) {
                                            is AuthenticationResult.Error -> {
                                                deleteAccountError =
                                                    authenticationResult.message
                                            }

                                            is AuthenticationResult.Success -> {
                                                val remainingAccounts =
                                                    accounts.filterNot { account ->
                                                        account.email.equals(
                                                            accountToDelete.email,
                                                            ignoreCase = true
                                                        )
                                                    }

                                                val deletedSuccessfully =
                                                    predictionRepository
                                                        .deleteUserAccount(
                                                            userEmail =
                                                                accountToDelete.email
                                                        )

                                                if (!deletedSuccessfully) {
                                                    throw IllegalStateException(
                                                        "Silinecek kullanıcı bulunamadı."
                                                    )
                                                }

                                                accountPendingDeletion = null
                                                deleteAccountPassword = ""
                                                deleteAccountError = null
                                                sessionAccount = null

                                                if (remainingAccounts.isEmpty()) {
                                                    activeAccountEmail = ""
                                                    isAuthenticated = false
                                                } else {
                                                    val nextAccount =
                                                        remainingAccounts.first()

                                                    sessionAccount = nextAccount
                                                    activeAccountEmail =
                                                        nextAccount.email
                                                }

                                                Toast.makeText(
                                                    context,
                                                    "Hesap ve tahminleri silindi.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    } catch (exception: Exception) {
                                        exception.printStackTrace()

                                        deleteAccountError =
                                            "Hesap silinemedi. Lütfen tekrar deneyin."
                                    } finally {
                                        isDeletingAccount = false
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteAccountPasswordDialog(
    accountEmail: String,
    password: String,
    onPasswordChange: (String) -> Unit,
    errorMessage: String?,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Hesabı Sil")
        },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(
                    text =
                        "$accountEmail hesabını ve bütün tahminlerini " +
                                "kalıcı olarak silmek için şifrenizi girin."
                )

                androidx.compose.foundation.layout.Spacer(
                    modifier = Modifier.size(14.dp)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing,
                    label = {
                        Text(text = "Mevcut şifre")
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { message ->
                        {
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    visualTransformation =
                        PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = password.isNotBlank() && !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(text = "Hesabı Sil")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isProcessing
            ) {
                Text(text = "Vazgeç")
            }
        }
    )
}

@Composable
private fun MainApplicationContent(
    activeAccount: UserAccount,
    accounts: List<UserAccount>,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onAccountSelected: (UserAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var currentScreen by remember {
        mutableStateOf(AppScreen.HOME)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppBottomNavigationBar(
                selectedScreen = currentScreen,
                onScreenSelected = { selectedScreen ->
                    currentScreen = selectedScreen
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                AppScreen.HOME -> {
                    HomeScreen(
                        onStartPredictionClick = {
                            currentScreen = AppScreen.PREDICTION
                        }
                    )
                }

                AppScreen.PREDICTION -> {
                    PredictionScreen(
                        userEmail = activeAccount.email
                    )
                }

                AppScreen.HISTORY -> {
                    HistoryScreen(
                        userEmail = activeAccount.email
                    )
                }

                AppScreen.SETTINGS -> {
                    SettingsScreen(
                        activeAccount = activeAccount,
                        accounts = accounts,
                        isDarkMode = isDarkMode,
                        onDarkModeChange = onDarkModeChange,
                        onAccountSelected = onAccountSelected,
                        onAddAccountClick = onAddAccountClick,
                        onDeleteAccountClick = onDeleteAccountClick,
                        onLogoutClick = onLogoutClick
                    )
                }
            }
        }
    }
}