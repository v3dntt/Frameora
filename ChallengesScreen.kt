package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChallengeStatus
import com.example.data.model.PhotographyChallenge
import com.example.data.repository.ChallengeCatalog
import com.example.ui.components.SpecPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceHigh
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ChallengesScreen(
    viewModel: MainViewModel,
    onOpenDetail: (PhotographyChallenge) -> Unit,
    onShootChallenge: (PhotographyChallenge) -> Unit
) {
    val progressMap by viewModel.challengeProgressMap.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentChallengeIndex.collectAsStateWithLifecycle()
    val challenges = ChallengeCatalog.challenges
    val currentChallenge = challenges.getOrNull(currentIndex) ?: challenges.first()
    val completedCount = progressMap.values.count { it.status == ChallengeStatus.COMPLETED.name }
    val completionFraction = if (challenges.isNotEmpty()) {
        completedCount.toFloat() / challenges.size.toFloat()
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                StudioSectionHeader(
                    eyebrow = "Interactive Coach",
                    title = "Photography Challenges",
                    trailing = {
                        SpecPill(
                            label = "$completedCount / ${challenges.size} DONE",
                            accent = completedCount > 0
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { completionFraction },
                    color = AmberAccent,
                    trackColor = CharcoalSurfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // Featured Active Assignment Deck Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(currentChallenge) }
                    .testTag("active_challenge_card")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            painter = painterResource(id = currentChallenge.referenceImageRes),
                            contentDescription = currentChallenge.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, PureBlack.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpecPill(
                                label = "ACTIVE #${currentIndex + 1}",
                                accent = true
                            )
                            SubtleBadge(text = currentChallenge.orientation)
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = currentChallenge.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = IvoryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentChallenge.subjectToPhotograph,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpecPill(label = currentChallenge.suggestedZoom)
                            SpecPill(label = currentChallenge.defaultGuide.shortLabel)
                            SpecPill(label = currentChallenge.difficulty)
                        }

                        Button(
                            onClick = { onShootChallenge(currentChallenge) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberAccent,
                                contentColor = CharcoalBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("shoot_active_challenge_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.challenge_shoot_now),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.skipCurrentChallenge() },
                                border = BorderStroke(1.dp, CharcoalOutline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("skip_challenge_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.challenge_skip),
                                    color = MutedText,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.completeCurrentChallenge() },
                                border = BorderStroke(1.dp, LevelGreen.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("complete_challenge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = LevelGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.challenge_complete),
                                    color = LevelGreen,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        TextButton(
                            onClick = { viewModel.advanceChallenge() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("next_challenge_button")
                        ) {
                            Text(
                                text = stringResource(R.string.challenge_next),
                                color = AmberAccent,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "ALL ASSIGNMENTS",
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        itemsIndexed(challenges) { idx, challenge ->
            val progress = progressMap[challenge.id]
            val isCompleted = progress?.status == ChallengeStatus.COMPLETED.name
            val isSkipped = progress?.status == ChallengeStatus.SKIPPED.name

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(
                    1.dp,
                    when {
                        idx == currentIndex -> AmberAccent.copy(alpha = 0.5f)
                        isCompleted -> LevelGreen.copy(alpha = 0.4f)
                        else -> CharcoalOutline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(challenge) }
                    .testTag("challenge_row_${challenge.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = challenge.referenceImageRes),
                        contentDescription = challenge.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = challenge.categoryLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent
                            )
                            if (isCompleted) {
                                SubtleBadge(
                                    text = "DONE",
                                    backgroundColor = LevelGreen.copy(alpha = 0.18f),
                                    textColor = LevelGreen
                                )
                            } else if (isSkipped) {
                                SubtleBadge(text = "SKIPPED", textColor = MutedText)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = challenge.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${challenge.orientation} · ${challenge.suggestedZoom}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if ((progress?.completedPhotoCount ?: 0) > 0) {
                            Text(
                                text = "${progress?.completedPhotoCount} photo(s) captured",
                                style = MaterialTheme.typography.labelSmall,
                                color = LevelGreen
                            )
                        }
                    }
                }
            }
        }
    }
}
