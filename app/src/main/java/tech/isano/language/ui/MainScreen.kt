package tech.isano.language.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import tech.isano.language.R
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.isano.language.lounge.LoungeUiState
import tech.isano.language.lounge.LoungeViewModel
import tech.isano.language.ui.academy.LearnerDashboard
import tech.isano.language.ui.academy.TeacherDashboard
import tech.isano.language.ui.chat.ChatTab
import tech.isano.language.ui.chat.CommunityChatTab
import tech.isano.language.ui.lounge.LiveLoungeTab
import tech.isano.language.ui.lounge.LiveLoungeTabContent
import tech.isano.language.ui.theme.ElevatedNavy
import tech.isano.language.ui.theme.MutedSlateGrey
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

enum class NavTab(val icon: ImageVector, val labelRes: Int) {
    ACADEMY(Icons.Default.School, R.string.nav_academy),
    COMMUNITY(Icons.Default.Mic, R.string.nav_community),
    LOUNGE(Icons.Default.Videocam, R.string.nav_lounge),
    PROFILE(Icons.Default.AccountCircle, R.string.nav_profile);

    companion object {
        val LEARN get() = ACADEMY
        val TALK get() = LOUNGE
        val CHAT get() = COMMUNITY
    }
}

enum class AcademyView {
    ROLE_SPLIT,
    TEACHER,
    LEARNER
}

/**
 * Returns progressively unlocked navigation tabs based on user level.
 * Level 1: LEARN (Academy), PROFILE
 * Level 2: LEARN (Academy), CHAT (Community), PROFILE
 * Level 3+: LEARN, CHAT, TALK (Live Lounge), PROFILE
 */
fun getUnlockedTabs(level: Int): List<NavTab> {
    // Core destinations remain available to every learner; progression unlocks
    // learning content, not access to the app's navigation.
    return NavTab.values().toList()
}

@Composable
fun MainScreen(
    initialTab: NavTab = NavTab.ACADEMY,
    targetLanguage: String = "English",
    startingLevel: String = "A0",
    loungeViewModel: LoungeViewModel? = null,
    onNavigateToCanvas: () -> Unit = {},
    onNavigateToTeacherClass: () -> Unit = onNavigateToCanvas
) {
    // 1. Mock progression state (to be wired to Room DB)
    val userLevel = remember { mutableIntStateOf(1) }
    val unlockedTabs = remember(userLevel.intValue) { getUnlockedTabs(userLevel.intValue) }

    var selectedTab by remember { mutableStateOf(initialTab) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var academyView by remember { mutableStateOf(AcademyView.ROLE_SPLIT) }
    val loungeUiState = loungeViewModel?.uiState?.collectAsState()?.value ?: LoungeUiState.Idle

    // Keep selected tab valid if level changes
    LaunchedEffect(unlockedTabs) {
        if (selectedTab !in unlockedTabs) {
            selectedTab = unlockedTabs.first()
        }
    }

    Scaffold(
        containerColor = ObsidianNavy,
        bottomBar = {
            FourPillarsBottomBar(
                selectedTab = selectedTab,
                unlockedTabs = unlockedTabs,
                onTabSelected = {
                    selectedTab = it
                    if (it == NavTab.ACADEMY) {
                        academyView = AcademyView.ROLE_SPLIT
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianNavy)
        ) {
            androidx.compose.material3.IconButton(
                onClick = { showLanguagePicker = true },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
            ) {
                Icon(Icons.Default.Language, contentDescription = stringResource(R.string.settings_app_language), tint = PureWhite)
            }
            if (showLanguagePicker) AppLanguageDialog(onDismiss = { showLanguagePicker = false })
            when (selectedTab) {
                NavTab.LOUNGE -> {
                    if (loungeViewModel != null) {
                        LiveLoungeTab(
                            viewModel = loungeViewModel,
                            onOpenCanvas = onNavigateToCanvas
                        )
                    } else {
                        LiveLoungeTabContent(
                            uiState = loungeUiState,
                            onJoinLobby = {},
                            onLeaveLobby = {},
                            onOpenCanvas = onNavigateToCanvas
                        )
                    }
                }
                NavTab.COMMUNITY -> CommunityChatTab()
                NavTab.ACADEMY -> {
                    when (academyView) {
                        AcademyView.ROLE_SPLIT -> {
                            AcademyTab(
                                onTeachClick = { academyView = AcademyView.TEACHER },
                                onLearnClick = { academyView = AcademyView.LEARNER }
                            )
                        }
                        AcademyView.TEACHER -> {
                            TeacherDashboard(
                                onStartLiveClass = onNavigateToTeacherClass,
                                onNavigateBack = { academyView = AcademyView.ROLE_SPLIT }
                            )
                        }
                        AcademyView.LEARNER -> {
                            LearnerDashboard(
                                targetLanguage = targetLanguage,
                                startingLevel = startingLevel,
                                onJoinLiveClass = onNavigateToCanvas,
                                onNavigateBack = { academyView = AcademyView.ROLE_SPLIT }
                            )
                        }
                    }
                }
                NavTab.PROFILE -> ProfileGoogleOneTapTab(
                    userLevel = userLevel.intValue,
                    onLevelUp = {
                        userLevel.intValue = if (userLevel.intValue >= 3) 1 else userLevel.intValue + 1
                    },
                    onRecordIntroClick = { /* Handle audio bio recording */ },
                    onBackupAccountClick = { /* Handle Google One-Tap backup */ }
                )
            }
        }
    }
}

/**
 * Bottom Bar with progressive disclosure.
 * Distributes visible tabs evenly (50% each for 2 tabs, 33.3% each for 3 tabs, 25% each for 4 tabs).
 * Wraps each item in AnimatedVisibility to slide in as a visual progression reward.
 */
@Composable
fun FourPillarsBottomBar(
    selectedTab: NavTab,
    unlockedTabs: List<NavTab>,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().background(ElevatedNavy)
            .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        unlockedTabs.forEach { tab ->
            val selected = tab == selectedTab
            Column(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (selected) WarmCoral.copy(alpha = 0.16f) else ElevatedNavy)
                    .clickable { onTabSelected(tab) }.padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(tab.icon, contentDescription = stringResource(tab.labelRes),
                    tint = if (selected) WarmCoral else MutedSlateGrey, modifier = Modifier.size(22.dp))
                Text(stringResource(tab.labelRes),
                    color = if (selected) PureWhite else MutedSlateGrey,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1)
            }
        }
    }
}

@Composable
private fun PillarTabItem(
    tab: NavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (isSelected) WarmCoral else ElevatedNavy),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = stringResource(tab.labelRes),
                tint = if (isSelected) PureWhite else MutedSlateGrey,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = stringResource(tab.labelRes),
            color = if (isSelected) PureWhite else MutedSlateGrey,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}


@Composable
private fun AppLanguageDialog(onDismiss: () -> Unit) {
    val languages = listOf(
        "en" to R.string.language_english,
        "fr" to R.string.language_french,
        "rw" to R.string.language_kinyarwanda,
        "nl" to R.string.language_dutch,
        "es" to R.string.language_spanish,
        "sw" to R.string.language_swahili
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_app_language)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_app_language_hint), color = MutedSlateGrey)
                languages.forEach { (tag, label) ->
                    TextButton(
                        onClick = {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(label)) }
                }
                TextButton(
                    onClick = {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.language_system_default)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

// -------------------------------------------------------------------------
// Tab: Academy (The Role Split: Teacher Zone vs. Learner Zone)
// -------------------------------------------------------------------------

@Composable
fun AcademyTab(
    onTeachClick: () -> Unit = {},
    onLearnClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianNavy)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("YOUR LANGUAGE JOURNEY", color = WarmCoral, fontSize = 11.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Text("Learn. Connect. Grow.", color = PureWhite, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Text("Build real-world confidence in a new language, one step at a time.",
            color = MutedSlateGrey, fontSize = 15.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(8.dp))
        Card(onClick = onLearnClick, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = ElevatedNavy)) {
            Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(WarmCoral.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MenuBook, null, tint = WarmCoral, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Continue learning", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Follow your level and make steady progress.", color = MutedSlateGrey, fontSize = 13.sp, lineHeight = 18.sp)
                    Text("EXPLORE LEARNING  →", color = WarmCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
            }
        }
        Card(onClick = onTeachClick, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = ElevatedNavy)) {
            Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(PureWhite.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.School, null, tint = PureWhite, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Teach a language", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Share your knowledge with learners worldwide.", color = MutedSlateGrey, fontSize = 13.sp, lineHeight = 18.sp)
                    Text("TEACH WITH US  →", color = WarmCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// Tab: Profile (Visual Identity, Audio Bio Recorder, Google One-Tap Backup)
// -------------------------------------------------------------------------

@Composable
fun ProfileGoogleOneTapTab(
    userLevel: Int = 1,
    onLevelUp: () -> Unit = {},
    onRecordIntroClick: () -> Unit = {},
    onBackupAccountClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianNavy)
            .padding(horizontal = 22.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("YOUR SPACE", color = WarmCoral, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text("Profile", color = PureWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Your learning identity and account settings.", color = MutedSlateGrey, fontSize = 13.sp)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ElevatedNavy)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(ObsidianNavy)
                        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onLevelUp() }) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = "Profile avatar",
                        tint = MutedSlateGrey, modifier = Modifier.size(54.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Language learner", color = PureWhite, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Learning journey", color = MutedSlateGrey, fontSize = 12.sp)
                    Text("LEVEL $userLevel", color = WarmCoral, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }
        Text("MAKE YOUR PROFILE YOURS", color = MutedSlateGrey, fontSize = 11.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Card(
            onClick = onRecordIntroClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ElevatedNavy)
        ) {
            Row(Modifier.fillMaxWidth().padding(19.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                Icon(Icons.Default.Mic, null, tint = WarmCoral, modifier = Modifier.size(27.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Voice introduction", color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Let other learners hear how you introduce yourself.", color = MutedSlateGrey, fontSize = 12.sp)
                }
            }
        }
        Text("ACCOUNT", color = MutedSlateGrey, fontSize = 11.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Card(
            onClick = onBackupAccountClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ElevatedNavy)
        ) {
            Row(Modifier.fillMaxWidth().padding(19.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                Icon(Icons.Default.CloudSync, null, tint = WarmCoral, modifier = Modifier.size(27.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Account backup", color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Keep your account and learning progress protected.", color = MutedSlateGrey, fontSize = 12.sp)
                }
            }
        }
    }
}
