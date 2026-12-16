package com.inspiredandroid.braincup.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.*
import com.inspiredandroid.braincup.api.UserStorage
import com.inspiredandroid.braincup.ui.components.AppScaffold
import com.inspiredandroid.braincup.ui.components.PrismCard
import com.inspiredandroid.braincup.ui.components.PrismTrophy
import com.inspiredandroid.braincup.ui.screens.games.DevicePreviews
import com.inspiredandroid.braincup.ui.screens.games.ScreenPreviewHost
import com.inspiredandroid.braincup.ui.theme.ContentMaxWidth
import com.inspiredandroid.braincup.ui.theme.MedalGold
import com.inspiredandroid.braincup.ui.theme.Primary
import org.jetbrains.compose.resources.stringResource

@Composable
fun AchievementsScreen(
    storage: UserStorage,
    onBack: () -> Unit,
) {
    val unlockedAchievements = remember(storage) { storage.getUnlockedAchievements().toSet() }
    val allAchievements = UserStorage.Achievements.displayOrder

    // The list runs under the gesture/navigation bar, as on the home screen, and holds the last
    // card clear of it with content padding.
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AppScaffold(
        title = stringResource(Res.string.achievements_title),
        onBack = onBack,
        scrollable = false,
        drawUnderNavigationBar = true,
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 8.dp + bottomInset,
            ),
        ) {
            items(allAchievements, key = { it.name }) { achievement ->
                val isUnlocked = unlockedAchievements.contains(achievement)
                AchievementCard(
                    achievement = achievement,
                    isUnlocked = isUnlocked,
                    modifier = Modifier
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AchievementCard(
    achievement: UserStorage.Achievements,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        achievement.isMilestone && isUnlocked -> MaterialTheme.colorScheme.secondaryContainer
        achievement.isMilestone -> Primary.copy(alpha = 0.12f)
        isUnlocked -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (achievement.isMilestone && !isUnlocked) {
        MaterialTheme.colorScheme.onSurface
    } else {
        contentColorFor(containerColor)
    }
    PrismCard(
        face = containerColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(achievement.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
                Text(
                    text = stringResource(achievement.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                )
            }
            if (isUnlocked) {
                PrismTrophy(
                    tint = MedalGold,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

@DevicePreviews
@Composable
private fun AchievementsScreenPreview() {
    ScreenPreviewHost {
        val storage = remember { UserStorage.forPreview() }
        AchievementsScreen(storage = storage, onBack = {})
    }
}
