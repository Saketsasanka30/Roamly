package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.LegalDocumentSheet
import com.example.ui.components.LegalDocumentType
import com.example.ui.theme.BodoniModaFontFamily
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.RoamlyAlabaster
import com.example.ui.theme.RoamlyInk
import com.example.ui.theme.RoamlyLightSurface
import com.example.ui.theme.RoamlyObsidian

@Composable
fun WelcomeAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    var legalDocToShow by remember { mutableStateOf<LegalDocumentType?>(null) }

    LaunchedEffect(Unit) {
        visible = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoamlyObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_journey_1796296606085),
            contentDescription = "Coastal travel horizon",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Balanced architectural scrim for clean legibility without harsh gradients
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RoamlyObsidian.copy(alpha = 0.42f))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp)
                    .padding(top = 48.dp, bottom = 24.dp)
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(400, delayMillis = 60)) +
                        slideInVertically(tween(400, delayMillis = 60, easing = FastOutSlowInEasing)) { 24 }
                ) {
                    Column {
                        Text(
                            text = "ROAMLY",
                            fontFamily = DmSansFontFamily,
                            fontSize = 12.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Medium,
                            color = RoamlyAlabaster.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.welcome_headline),
                            fontFamily = BodoniModaFontFamily,
                            fontSize = 52.sp,
                            lineHeight = 54.sp,
                            letterSpacing = (-0.6).sp,
                            color = RoamlyAlabaster
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(400, delayMillis = 150)) +
                        slideInVertically(tween(400, delayMillis = 150, easing = FastOutSlowInEasing)) { 20 }
                ) {
                    Text(
                        text = stringResource(R.string.welcome_subtext),
                        fontFamily = DmSansFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = RoamlyAlabaster.copy(alpha = 0.88f),
                        modifier = Modifier.widthIn(max = 290.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (errorMessage != null) {
                    Surface(
                        color = RoamlyObsidian.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF44443E)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = RoamlyAlabaster,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(450, delayMillis = 220)) +
                        slideInVertically(tween(450, delayMillis = 220, easing = FastOutSlowInEasing)) { 24 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoamlyLightSurface,
                                contentColor = RoamlyInk,
                                disabledContainerColor = RoamlyLightSurface.copy(alpha = 0.8f),
                                disabledContentColor = RoamlyInk
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("begin_journey_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = RoamlyInk
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.welcome_cta),
                                    fontFamily = DmSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Terms of Service",
                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                                color = RoamlyAlabaster.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .clickable { legalDocToShow = LegalDocumentType.TERMS_OF_SERVICE }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("welcome_tos_link")
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoamlyAlabaster.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "Privacy Policy",
                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                                color = RoamlyAlabaster.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .clickable { legalDocToShow = LegalDocumentType.PRIVACY_POLICY }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("welcome_privacy_link")
                            )
                        }
                    }
                }
            }
        }
    }

    legalDocToShow?.let { docType ->
        LegalDocumentSheet(
            documentType = docType,
            onDismiss = { legalDocToShow = null }
        )
    }
}
