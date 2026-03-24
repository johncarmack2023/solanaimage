package com.t8rin.imagetoolbox.feature.settings.presentation.components.additional

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.VolunteerActivism
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.wallet.LocalSolanaWalletManager
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private enum class DonateToken { SOL, SKR }

@Composable
fun DonateSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    scope: CoroutineScope = rememberCoroutineScope()
) {
    val walletManager = LocalSolanaWalletManager.current
    val invalidAmountMessage = stringResource(R.string.wallet_invalid_amount)
    val donationTitle = stringResource(R.string.donation)
    val openPaymentLabel = stringResource(R.string.wallet_open_payment)
    val amountLabel = stringResource(R.string.wallet_amount)
    val solLabel = stringResource(R.string.sol_token)
    val skrLabel = stringResource(R.string.skr_token)
    var amount by remember { mutableStateOf("") }
    var token by remember { mutableStateOf(DonateToken.SOL) }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = { onDismiss() },
        title = {
            TitleItem(
                text = donationTitle,
                icon = Icons.Rounded.VolunteerActivism
            )
        },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = {
                    val parsed = amount.toBigDecimalOrNull()
                    if (parsed == null || parsed <= java.math.BigDecimal.ZERO) {
                        AppToastHost.showToast(invalidAmountMessage)
                        return@EnhancedButton
                    }
                    val manager = walletManager ?: return@EnhancedButton
                    scope.launch {
                        manager.ensureSignedIn()
                        manager.openPayment(
                            recipient = "434ncUS8bcGREYZSfPKdyP4DEjQF8XHY7doFxuxj28qf",
                            amount = amount,
                            splToken = if (token == DonateToken.SKR) {
                                "SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3"
                            } else {
                                null
                            }
                        )
                        onDismiss()
                    }
                },
                enabled = walletManager != null && !walletManager.isBusy,
            ) {
                AutoSizeText(openPaymentLabel)
            }
        },
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .enhancedVerticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { value -> amount = value },
                    modifier = Modifier.fillMaxWidth(),
                    label = { AutoSizeText(amountLabel) },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EnhancedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { token = DonateToken.SOL },
                        containerColor = if (token == DonateToken.SOL) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        AutoSizeText(solLabel)
                    }
                    EnhancedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { token = DonateToken.SKR },
                        containerColor = if (token == DonateToken.SKR) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        AutoSizeText(skrLabel)
                    }
                }
            }
        }
    )
}
