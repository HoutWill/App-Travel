package com.example.travelapp.feature.placedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTextField
import com.example.travelapp.core.designsystem.component.RatingSelector
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.TravelerMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReviewSheet(
    review: Review,
    errorMessage: String?,
    onSubmit: (authorName: String, travelerType: TravelerMode, rating: Int, comment: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var authorName by remember(review.id) { mutableStateOf(review.authorName) }
    var travelerType by remember(review.id) { mutableStateOf(review.travelerType) }
    var rating by remember(review.id) { mutableIntStateOf(review.rating) }
    var comment by remember(review.id) { mutableStateOf(review.comment) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.review_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            AppTextField(
                value = authorName,
                onValueChange = { authorName = it },
                label = stringResource(R.string.review_name_label),
            )

            Text(
                text = stringResource(R.string.review_rating_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            RatingSelector(
                rating = rating,
                onRatingSelected = { rating = it },
            )

            AppTextField(
                value = comment,
                onValueChange = { comment = it },
                label = stringResource(R.string.review_comment_label),
                placeholder = stringResource(R.string.review_comment_hint),
                singleLine = false,
                minLines = 3,
                maxLines = 4,
            )

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            AppButton(
                text = stringResource(R.string.action_save),
                onClick = { onSubmit(authorName, travelerType, rating, comment) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
