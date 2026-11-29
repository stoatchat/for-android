package chat.stoat.di

import chat.stoat.activities.InviteViewModel
import chat.stoat.activities.ShareTargetScreenViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { ShareTargetScreenViewModel(get()) }
    viewModelOf(::InviteViewModel)
}
