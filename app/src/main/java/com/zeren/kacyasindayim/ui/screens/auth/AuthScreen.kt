package com.zeren.kacyasindayim.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeren.kacyasindayim.R
import com.zeren.kacyasindayim.data.local.AppDatabase
import com.zeren.kacyasindayim.data.repository.AuthenticationResult
import com.zeren.kacyasindayim.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class AuthMode {
    LOGIN,
    REGISTER
}

@Composable
fun AuthScreen(
    onAuthenticationSuccess: (
        userName: String,
        email: String
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val userRepository = remember(context) {
        UserRepository(
            userDao = AppDatabase
                .getInstance(context.applicationContext)
                .userDao()
        )
    }

    var authMode by rememberSaveable {
        mutableStateOf(AuthMode.LOGIN)
    }

    var fullName by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by rememberSaveable {
        mutableStateOf("")
    }

    var passwordAgain by rememberSaveable {
        mutableStateOf("")
    }

    var errorMessage by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = 45.dp,
                    bottom = 35.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Kaç Yaşındayım logosu",
                modifier = Modifier.size(100.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Kaç Yaşındayım?",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = if (authMode == AuthMode.LOGIN) {
                    "Tahmine başlamak için hesabınıza giriş yapın."
                } else {
                    "Tahminlerinizi güvenle saklamak için hesabınızı oluşturun."
                },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(25.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 6.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    AuthModeSelector(
                        selectedMode = authMode,
                        enabled = !isLoading,
                        onModeSelected = { selectedMode ->
                            authMode = selectedMode
                            errorMessage = null
                            password = ""
                            passwordAgain = ""
                        }
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    if (authMode == AuthMode.REGISTER) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                errorMessage = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isLoading,
                            label = {
                                Text(text = "Ad Soyad")
                            },
                            placeholder = {
                                Text(text = "Adınızı ve soyadınızı girin")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            colors = authTextFieldColors()
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        label = {
                            Text(text = "E-posta")
                        },
                        placeholder = {
                            Text(text = "ornek@email.com")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp),
                        colors = authTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        label = {
                            Text(text = "Şifre")
                        },
                        placeholder = {
                            Text(text = "En az 8 karakter")
                        },
                        visualTransformation =
                            PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp),
                        colors = authTextFieldColors()
                    )

                    if (authMode == AuthMode.REGISTER) {
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = passwordAgain,
                            onValueChange = {
                                passwordAgain = it
                                errorMessage = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isLoading,
                            label = {
                                Text(text = "Şifre Tekrar")
                            },
                            placeholder = {
                                Text(text = "Şifrenizi tekrar girin")
                            },
                            visualTransformation =
                                PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            colors = authTextFieldColors()
                        )
                    }

                    errorMessage?.let { message ->
                        Spacer(modifier = Modifier.height(13.dp))

                        Text(
                            text = message,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            val validationMessage = validateAuthForm(
                                mode = authMode,
                                fullName = fullName,
                                email = email,
                                password = password,
                                passwordAgain = passwordAgain
                            )

                            if (validationMessage != null) {
                                errorMessage = validationMessage
                            } else {
                                errorMessage = null
                                isLoading = true

                                coroutineScope.launch {
                                    try {
                                        val result =
                                            if (authMode == AuthMode.REGISTER) {
                                                userRepository.registerUser(
                                                    name = fullName,
                                                    email = email,
                                                    password = password
                                                )
                                            } else {
                                                userRepository.loginUser(
                                                    email = email,
                                                    password = password
                                                )
                                            }

                                        when (result) {
                                            is AuthenticationResult.Success -> {
                                                password = ""
                                                passwordAgain = ""

                                                onAuthenticationSuccess(
                                                    result.user.name,
                                                    result.user.email
                                                )
                                            }

                                            is AuthenticationResult.Error -> {
                                                errorMessage = result.message
                                            }
                                        }
                                    } catch (exception: CancellationException) {
                                        throw exception
                                    } catch (_: Exception) {
                                        errorMessage =
                                            "İşlem sırasında bir hata oluştu. Lütfen tekrar deneyin."
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor =
                                MaterialTheme.colorScheme.primary,
                            contentColor =
                                MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(23.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (authMode == AuthMode.LOGIN) {
                                    "Giriş Yap"
                                } else {
                                    "Hesap Oluştur"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            authMode =
                                if (authMode == AuthMode.LOGIN) {
                                    AuthMode.REGISTER
                                } else {
                                    AuthMode.LOGIN
                                }

                            errorMessage = null
                            password = ""
                            passwordAgain = ""
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (authMode == AuthMode.LOGIN) {
                                "Hesabın yok mu? Kayıt ol"
                            } else {
                                "Zaten hesabın var mı? Giriş yap"
                            },
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModeSelector(
    selectedMode: AuthMode,
    enabled: Boolean,
    onModeSelected: (AuthMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                MaterialTheme.colorScheme.surfaceVariant
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AuthModeButton(
            text = "Giriş Yap",
            selected = selectedMode == AuthMode.LOGIN,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            onClick = {
                onModeSelected(AuthMode.LOGIN)
            }
        )

        AuthModeButton(
            text = "Kayıt Ol",
            selected = selectedMode == AuthMode.REGISTER,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            onClick = {
                onModeSelected(AuthMode.REGISTER)
            }
        )
    }
}

@Composable
private fun AuthModeButton(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(46.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor =
                    MaterialTheme.colorScheme.primary,
                contentColor =
                    MaterialTheme.colorScheme.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp
            )
        ) {
            Text(
                text = text,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(46.dp),
            shape = RoundedCornerShape(13.dp)
        ) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun authTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor =
            MaterialTheme.colorScheme.onSurface,

        unfocusedTextColor =
            MaterialTheme.colorScheme.onSurface,

        disabledTextColor =
            MaterialTheme.colorScheme.onSurface.copy(
                alpha = 0.5f
            ),

        focusedBorderColor =
            MaterialTheme.colorScheme.primary,

        unfocusedBorderColor =
            MaterialTheme.colorScheme.outline,

        disabledBorderColor =
            MaterialTheme.colorScheme.outlineVariant,

        errorBorderColor =
            MaterialTheme.colorScheme.error,

        focusedLabelColor =
            MaterialTheme.colorScheme.primary,

        unfocusedLabelColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        disabledLabelColor =
            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = 0.5f
            ),

        errorLabelColor =
            MaterialTheme.colorScheme.error,

        focusedPlaceholderColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        unfocusedPlaceholderColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        disabledPlaceholderColor =
            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = 0.5f
            ),

        cursorColor =
            MaterialTheme.colorScheme.primary,

        errorCursorColor =
            MaterialTheme.colorScheme.error,

        focusedContainerColor =
            MaterialTheme.colorScheme.surface,

        unfocusedContainerColor =
            MaterialTheme.colorScheme.surface,

        disabledContainerColor =
            MaterialTheme.colorScheme.surface
    )

private fun validateAuthForm(
    mode: AuthMode,
    fullName: String,
    email: String,
    password: String,
    passwordAgain: String
): String? {
    if (
        mode == AuthMode.REGISTER &&
        fullName.trim().length < 3
    ) {
        return "Lütfen adınızı ve soyadınızı girin."
    }

    if (
        email.isBlank() ||
        !email.contains("@") ||
        !email.contains(".")
    ) {
        return "Lütfen geçerli bir e-posta adresi girin."
    }

    if (password.length < 8) {
        return "Şifre en az 8 karakter olmalıdır."
    }

    if (
        mode == AuthMode.REGISTER &&
        password != passwordAgain
    ) {
        return "Girdiğiniz şifreler birbiriyle eşleşmiyor."
    }

    return null
}