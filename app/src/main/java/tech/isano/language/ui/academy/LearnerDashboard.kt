package tech.isano.language.ui.academy

import tech.isano.language.R
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.isano.language.ui.theme.ElevatedNavy
import tech.isano.language.ui.theme.MutedSlateGrey
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

@Composable
fun LearnerDashboard(
    targetLanguage: String = "English",
    startingLevel: String = "A0",
    onJoinLiveClass: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().background(ObsidianNavy)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.size(44.dp)
                .clip(CircleShape).background(ElevatedNavy)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back),
                    tint = PureWhite, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.size(14.dp))
            Column {
                Text(stringResource(R.string.learner_eyebrow), color = WarmCoral, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(stringResource(R.string.learner_title), color = PureWhite, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.learner_headline), color = PureWhite, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.learner_level, targetLanguage, startingLevel), color = WarmCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.learner_description),
                color = MutedSlateGrey, fontSize = 14.sp, lineHeight = 21.sp)
        }
        Card(onClick = onJoinLiveClass, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = WarmCoral)) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(PureWhite.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, null, tint = PureWhite, modifier = Modifier.size(32.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.learner_join_class), color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.learner_join_description), color = PureWhite.copy(alpha = 0.9f), fontSize = 13.sp)
                }
            }
        }
        Text(stringResource(R.string.learner_practice), color = MutedSlateGrey, fontSize = 11.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        listOf(
            Triple(Icons.Default.MenuBook, stringResource(R.string.learner_reading), stringResource(R.string.learner_reading_desc)),
            Triple(Icons.Default.Headphones, stringResource(R.string.learner_listening), stringResource(R.string.learner_listening_desc)),
            Triple(Icons.Default.Mic, stringResource(R.string.learner_speaking), stringResource(R.string.learner_speaking_desc))
        ).forEach { (icon, title, description) ->
            Card(modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ElevatedNavy)) {
                Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(icon, null, tint = WarmCoral, modifier = Modifier.size(25.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(title, color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(description, color = MutedSlateGrey, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.School, null, tint = WarmCoral, modifier = Modifier.size(17.dp))
            Text(stringResource(R.string.learner_motto), color = MutedSlateGrey, fontSize = 12.sp)
        }
    }
}
