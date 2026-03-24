package com.t8rin.imagetoolbox.feature.main.presentation.components

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.wallet.LocalSolanaWalletManager
import com.t8rin.imagetoolbox.core.ui.utils.wallet.NftBackendClient
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun MintNftSheet(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val walletManager = LocalSolanaWalletManager.current
    val activity = LocalActivity.current as? ComponentActivity
    val scope = rememberCoroutineScope()
    val mintTitleLabel = stringResource(R.string.mint_nft)
    val mintStartLabel = stringResource(R.string.mint_start)
    val mintNoImageMessage = stringResource(R.string.mint_no_image)
    val mintBackendNotConfiguredMessage = stringResource(R.string.mint_backend_not_configured)
    val mintSuccessMessage = stringResource(R.string.mint_success)
    val chooseImageLabel = stringResource(R.string.mint_choose_image)
    val selectedImageLabel = stringResource(R.string.mint_selected_image)
    val nftDescriptionLabel = stringResource(R.string.mint_description)
    val mintStepOneLabel = stringResource(R.string.mint_step_one)
    val mintStepTwoLabel = stringResource(R.string.mint_step_two)
    val mintStepThreeLabel = stringResource(R.string.mint_step_three)

    var imageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var description by rememberSaveable { mutableStateOf("Minted from Solana Image") }
    var mintProgress by rememberSaveable { mutableStateOf<String?>(null) }

    val imagePicker = rememberImagePicker { uri: Uri ->
        imageUri = uri.toString()
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = {
            mintProgress = null
            onDismiss()
        },
        title = {
            TitleItem(
                text = mintTitleLabel,
                icon = Icons.Outlined.AddPhotoAlternate
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = {
                    val currentUri = imageUri ?: run {
                        AppToastHost.showToast(mintNoImageMessage)
                        return@EnhancedButton
                    }
                    val manager = walletManager ?: return@EnhancedButton
                    val currentActivity = activity ?: return@EnhancedButton
                    val backendBaseUrl = currentActivity.getString(R.string.nft_backend_base_url)
                    if (backendBaseUrl.isBlank()) {
                        AppToastHost.showToast(mintBackendNotConfiguredMessage)
                        return@EnhancedButton
                    }
                    scope.launch {
                        runCatching {
                            val session = manager.ensureSignedIn()
                            val selectedUri = Uri.parse(currentUri)
                            val backend = NftBackendClient(backendBaseUrl)
                            val file = withContext(Dispatchers.IO) {
                                currentActivity.contentResolver.copyImageToCache(selectedUri, currentActivity.cacheDir)
                            }
                            val title = withContext(Dispatchers.IO) {
                                currentActivity.contentResolver.resolveDisplayName(selectedUri)
                                    ?.substringBeforeLast(".")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Artwork"
                            }
                            val symbol = "IMG"
                            val royaltyPercent = 5

                            val imageFunding = withContext(Dispatchers.IO) {
                                backend.prepareUploadFunding(session.ownerWallet, file.length())
                            }
                            mintProgress = mintStepOneLabel
                            val imageFundingSignature = manager.signAndSendTransaction(
                                transactionBase64 = imageFunding.transactionBase64,
                                minContextSlot = imageFunding.minContextSlot
                            )
                            val imageUrl = withContext(Dispatchers.IO) {
                                backend.uploadImage(file, session.ownerWallet, imageFundingSignature)
                            }
                            val metadataPayload = backend.buildMetadataPayload(
                                title = title,
                                symbol = symbol,
                                description = description,
                                imageUrl = imageUrl,
                                sellerFeeBps = royaltyPercent * 100
                            )
                            val metadataFunding = withContext(Dispatchers.IO) {
                                backend.prepareUploadFunding(
                                    ownerWallet = session.ownerWallet,
                                    bytesLength = metadataPayload.toByteArray().size.toLong()
                                )
                            }
                            mintProgress = mintStepTwoLabel
                            val metadataFundingSignature = manager.signAndSendTransaction(
                                transactionBase64 = metadataFunding.transactionBase64,
                                minContextSlot = metadataFunding.minContextSlot
                            )
                            val metadataUrl = withContext(Dispatchers.IO) {
                                backend.uploadMetadata(
                                    metadataPayload = metadataPayload,
                                    ownerWallet = session.ownerWallet,
                                    fundingSignature = metadataFundingSignature
                                )
                            }
                            val preparedMint = withContext(Dispatchers.IO) {
                                backend.prepareMint(
                                    metadataUrl = metadataUrl,
                                    title = title,
                                    symbol = symbol,
                                    sellerFeeBps = royaltyPercent * 100,
                                    ownerWallet = session.ownerWallet
                                )
                            }
                            mintProgress = mintStepThreeLabel
                            manager.signAndSendTransaction(
                                transactionBase64 = preparedMint.transactionBase64,
                                minContextSlot = preparedMint.minContextSlot
                            )
                            mintProgress = null
                            AppToastHost.showToast(mintSuccessMessage)
                            onDismiss()
                        }.onFailure {
                            mintProgress = null
                            AppToastHost.showFailureToast(it)
                        }
                    }
                },
                enabled = walletManager != null && !walletManager.isBusy
            ) {
                AutoSizeText(mintStartLabel)
            }
        },
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .enhancedVerticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EnhancedButton(
                    onClick = imagePicker::pickImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AutoSizeText(
                        text = if (imageUri == null) chooseImageLabel else selectedImageLabel
                    )
                }
                imageUri?.let {
                    AutoSizeText(text = it)
                }
                mintProgress?.let {
                    AutoSizeText(text = it)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { AutoSizeText(nftDescriptionLabel) }
                )
            }
        }
    )
}

private fun ContentResolver.resolveDisplayName(uri: Uri): String? {
    return query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
    }
}

private fun ContentResolver.copyImageToCache(uri: Uri, cacheDir: File): File {
    val file = File.createTempFile("mint-", ".png", cacheDir)
    openInputStream(uri).use { input ->
        file.outputStream().use { output ->
            input?.copyTo(output)
        }
    }
    return file
}
