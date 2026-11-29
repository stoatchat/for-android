package chat.stoat.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.navigation.LocalDetailBesideList
import chat.stoat.navigation.Navigator
import chat.stoat.platform.AppLanguage
import chat.stoat.platform.AppLanguages
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.settings_language
import chat.stoat.shared.resources.settings_language_auto
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class LanguagePickerSettingsScreenViewModel(
    private val appLanguages: AppLanguages,
) : ViewModel() {
    val languages = mutableStateListOf<AppLanguage>()

    var currentTag by mutableStateOf<String?>(null)
        private set

    fun initLanguages() {
        languages.clear()
        languages.addAll(appLanguages.supported())
        currentTag = appLanguages.currentTag()
    }

    fun select(tag: String?) {
        appLanguages.select(tag)
        currentTag = tag
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSettingsScreen(
    navigator: Navigator,
    viewModel: LanguagePickerSettingsScreenViewModel = koinViewModel()
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    LaunchedEffect(Unit) {
        viewModel.initLanguages()
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        stringResource(Res.string.settings_language),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (!LocalDetailBesideList.current) {
                        navigator?.let {
                            IconButton(onClick = {
                                navigator.popBackStack()
                            }) {
                                Icon(
                                    painter = StoatIcons.Back.painter(),
                                    contentDescription = stringResource(Res.string.back)
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { pv ->
        LazyColumn(
            contentPadding = pv,
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            item(key = "auto") {
                ListItem(
                    leadingContent = {
                        RadioButton(
                            selected = viewModel.currentTag == null,
                            onClick = null
                        )
                    },
                    modifier = Modifier.clickable { viewModel.select(null) }
                ) {
                    Text(
                        stringResource(Res.string.settings_language_auto),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            items(
                viewModel.languages.size,
                key = { index -> viewModel.languages[index].tag }
            ) { index ->
                val language = viewModel.languages[index]
                ListItem(
                    supportingContent = {
                        language.region?.let {
                            Text(
                                it,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    trailingContent = {
                        Text(
                            language.nativeName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingContent = {
                        RadioButton(
                            selected = language.tag == viewModel.currentTag,
                            onClick = null
                        )
                    },
                    modifier = Modifier
                        .clickable { viewModel.select(language.tag) }
                ) {
                    Text(
                        language.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}