package tech.isano.language.ui.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tech.isano.language.lounge.LoungeViewModel

@Composable
fun ChatTab(
    modifier: Modifier = Modifier,
    viewModel: LoungeViewModel? = null
) {
    CommunityChatTab(modifier = modifier, viewModel = viewModel)
}
