package tech.isano.language.ui.onboarding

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.isano.language.ui.NavTab
import tech.isano.language.ui.theme.ElevatedNavy
import tech.isano.language.ui.theme.MutedSlateGrey
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

data class LearningPreferences(
    val targetLanguage: String,
    val startingLevel: String
)

private data class LanguageOption(val name: String, val nativeName: String, val code: String)

private val supportedLearningLanguages = listOf(
    LanguageOption("English", "English", "EN"),
    LanguageOption("French", "Français", "FR"),
    LanguageOption("Kinyarwanda", "Ikinyarwanda", "RW"),
    LanguageOption("Dutch", "Nederlands", "NL"),
    LanguageOption("Spanish", "Español", "ES"),
    LanguageOption("German", "Deutsch", "DE"),
    LanguageOption("Portuguese", "Português", "PT"),
    LanguageOption("Swahili", "Kiswahili", "SW"),
    LanguageOption("Arabic", "العربية", "AR"),
    LanguageOption("Japanese", "日本語", "JA")
)

private data class LevelOption(val title: String, val detail: String, val code: String)

private val learningLevels = listOf(
    LevelOption("Starting from zero", "I am new to this language.", "A0"),
    LevelOption("Beginner", "I know a few words and simple phrases.", "A1"),
    LevelOption("Elementary", "I can manage familiar everyday topics.", "A2"),
    LevelOption("Intermediate", "I can communicate in many situations.", "B1"),
    LevelOption("Upper intermediate", "I can discuss ideas with some confidence.", "B2"),
    LevelOption("Advanced", "I communicate comfortably and precisely.", "C1")
)

@Composable
fun OnboardingScreen(
    onComplete: (initialTab: NavTab, preferences: LearningPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLanguage by remember { mutableStateOf("English") }
    var selectedLevel by remember { mutableStateOf("A0") }
    var step by remember { mutableStateOf(0) }

    Column(
        modifier = modifier.fillMaxSize().background(ObsidianNavy)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(WarmCoral),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = PureWhite, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text("LANGUAGE LOUNGE", color = PureWhite, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("A world of languages. One journey.", color = MutedSlateGrey, fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(2) { index ->
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape)
                        .background(if (index <= step) WarmCoral else ElevatedNavy))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(18.dp))
                Text(if (step == 0) "What would you like to learn?" else "Where are you starting?",
                    color = PureWhite, fontSize = 28.sp, lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (step == 0) "Choose a language. You can add more languages to your journey later."
                    else "Choose the level that feels closest today. You can take a placement check and change it anytime.",
                    color = MutedSlateGrey, fontSize = 14.sp, lineHeight = 21.sp
                )
                Spacer(Modifier.height(12.dp))
            }
            if (step == 0) {
                items(supportedLearningLanguages.size) { index ->
                    val language = supportedLearningLanguages[index]
                    SelectableOptionCard(
                        selected = selectedLanguage == language.name,
                        onClick = { selectedLanguage = language.name },
                        leading = language.code,
                        title = language.name,
                        subtitle = language.nativeName
                    )
                }
            } else {
                item {
                    Card(shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ElevatedNavy)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Language, null, tint = WarmCoral)
                            Column {
                                Text("Learning $selectedLanguage", color = PureWhite, fontWeight = FontWeight.SemiBold)
                                Text("Your selected language", color = MutedSlateGrey, fontSize = 12.sp)
                            }
                        }
                    }
                }
                items(learningLevels.size) { index ->
                    val level = learningLevels[index]
                    SelectableOptionCard(
                        selected = selectedLevel == level.code,
                        onClick = { selectedLevel = level.code },
                        leading = level.code,
                        title = level.title,
                        subtitle = level.detail
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.TrendingUp, null, tint = WarmCoral, modifier = Modifier.size(18.dp))
                        Text("Your level is a starting point, not a limit.", color = MutedSlateGrey, fontSize = 12.sp)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    if (step == 0) step = 1
                    else onComplete(NavTab.ACADEMY, LearningPreferences(selectedLanguage, selectedLevel))
                },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmCoral, contentColor = PureWhite)
            ) {
                Text(if (step == 0) "Continue" else "Build my learning path",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (step == 1) {
                Text("You can adjust your language and level later in your profile.",
                    color = MutedSlateGrey, fontSize = 11.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SelectableOptionCard(
    selected: Boolean,
    onClick: () -> Unit,
    leading: String,
    title: String,
    subtitle: String
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) WarmCoral else ElevatedNavy
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) WarmCoral.copy(alpha = 0.12f) else ElevatedNavy
        )
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                .background(if (selected) WarmCoral else ObsidianNavy),
                contentAlignment = Alignment.Center) {
                Text(leading, color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MutedSlateGrey, fontSize = 12.sp)
            }
            if (selected) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(WarmCoral))
            }
        }
    }
}
