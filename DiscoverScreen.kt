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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CompositionGuideType
import com.example.data.model.PhotographyChallenge
import com.example.data.repository.ChallengeCatalog
import com.example.data.repository.FilterCatalog
import com.example.engine.PhotoFilterEngine
import com.example.ui.components.SpecPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack

@Composable
fun DiscoverScreen(
    onOpenChallenge: (PhotographyChallenge) -> Unit,
    onLaunchCameraWithGuide: (CompositionGuideType) -> Unit,
    onOpenChallengesTab: () -> Unit
) {
    val featured = ChallengeCatalog.challenges.first()
    val showcaseLooks = remember {
        listOf(
            "cinematic_warm",
            "teal_and_orange",
            "classic_film",
            "golden_hour",
            "noir",
            "soft_film"
        ).mapNotNull { FilterCatalog.findById(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Editorial Masthead
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                com.example.ui.components.FrameoraWordmark(
                    showTagline = true,
                    markSize = 26.dp
                )
            }
        }

        // Featured Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, CharcoalOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .aspectRatio(0.88f)
                    .clickable { onOpenChallenge(featured) }
                    .testTag("discover_hero_card")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = featured.referenceImageRes),
                        contentDescription = featured.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        PureBlack.copy(alpha = 0.25f),
                                        Color.Transparent,
                                        PureBlack.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecPill(label = "FEATURED ASSIGNMENT", accent = true)
                        SpecPill(label = featured.orientation)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = featured.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = IvoryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = featured.subjectToPhotograph,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onOpenChallenge(featured) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberAccent,
                                contentColor = CharcoalBg
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Field Guide", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Quick Composition Guide Launchers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSectionHeader(
                    eyebrow = "Viewfinder Tools",
                    title = "Shoot with live guides",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        CompositionGuideType.entries.filter { it != CompositionGuideType.NONE }
                    ) { guide ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, CharcoalOutline),
                            modifier = Modifier
                                .clickable { onLaunchCameraWithGuide(guide) }
                                .testTag("discover_guide_${guide.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridOn,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = guide.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IvoryText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Curated Assignments Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSectionHeader(
                    eyebrow = "Guided Coach",
                    title = "Curated challenges",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { onOpenChallengesTab() }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = "All 12",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberAccent
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "See all challenges",
                                tint = AmberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ChallengeCatalog.challenges.drop(1).take(6)) { challenge ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, CharcoalOutline),
                            modifier = Modifier
                                .width(190.dp)
                                .clickable { onOpenChallenge(challenge) }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = challenge.referenceImageRes),
                                        contentDescription = challenge.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    SubtleBadge(
                                        text = challenge.difficulty,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = challenge.categoryLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberAccent
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = challenge.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = challenge.suggestedZoom,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real-Time Filter Lookbook (rendered using real PhotoFilterEngine ColorMatrix!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSectionHeader(
                    eyebrow = "Color Grading Studio",
                    title = "25 original offline looks",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(showcaseLooks) { preset ->
                        val matrix = remember(preset.id) {
                            ColorMatrix(PhotoFilterEngine.buildColorMatrix(preset.adjustments).array)
                        }
                        Column(
                            modifier = Modifier.width(126.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ref_stilllife_1797675769980),
                                contentDescription = preset.name,
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(matrix),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.78f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.category.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
