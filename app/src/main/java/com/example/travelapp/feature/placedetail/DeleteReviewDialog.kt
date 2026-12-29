package com.example.travelapp.feature.placedetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.ConfirmDialog

@Composable
fun DeleteReviewDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(R.string.delete_review_title),
        body = stringResource(R.string.delete_review_body),
        confirmLabel = stringResource(R.string.action_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDanger = true,
    )
}
