package tech.isano.language.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import tech.isano.language.lounge.LoungeViewModel
import tech.isano.language.ui.lounge.LiveLoungeTab
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite

/**
 * Community conversations use the same authenticated Supabase room directory,
 * LiveKit media session, and persistent room chat as teacher and practice rooms.
 */
@Composable
fun CommunityChatTab(
    modifier: Modifier = Modifier,
    viewModel: LoungeViewModel? = null
) {
    if (viewModel != null) {
        LiveLoungeTab(viewModel = viewModel, modifier = modifier)
    } else {
        Box(
            modifier = modifier.fillMaxSize().background(ObsidianNavy),
            contentAlignment = Alignment.Center
        ) {
            Text("Sign in to join community conversations.", color = PureWhite)
        }
    }
}
