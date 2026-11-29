package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.UserBadges
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.user_badge_active_supporter
import chat.stoat.shared.resources.user_badge_developer
import chat.stoat.shared.resources.user_badge_disclosure
import chat.stoat.shared.resources.user_badge_early_adopter
import chat.stoat.shared.resources.user_badge_founder
import chat.stoat.shared.resources.user_badge_moderation
import chat.stoat.shared.resources.user_badge_paw
import chat.stoat.shared.resources.user_badge_platform_moderation
import chat.stoat.shared.resources.user_badge_reserved_relevant_joke_badge_1
import chat.stoat.shared.resources.user_badge_reserved_relevant_joke_badge_2
import chat.stoat.shared.resources.user_badge_reserved_relevant_one
import chat.stoat.shared.resources.user_badge_reserved_relevant_two
import chat.stoat.shared.resources.user_badge_responsible_disclosure
import chat.stoat.shared.resources.user_badge_supporter
import chat.stoat.shared.resources.user_badge_translator
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun userBadgePainter(badge: UserBadges): Painter = when (badge) {
    UserBadges.Developer -> painterResource(Res.drawable.user_badge_developer)
    UserBadges.Translator -> painterResource(Res.drawable.user_badge_translator)
    UserBadges.Supporter -> painterResource(Res.drawable.user_badge_supporter)
    UserBadges.ResponsibleDisclosure -> painterResource(Res.drawable.user_badge_disclosure)
    UserBadges.Founder -> painterResource(Res.drawable.user_badge_founder)
    UserBadges.PlatformModeration -> painterResource(Res.drawable.user_badge_moderation)
    UserBadges.ActiveSupporter -> StoatIcons.ActiveSupporterBadge.painter()
    UserBadges.Paw -> painterResource(Res.drawable.user_badge_paw)
    UserBadges.EarlyAdopter -> painterResource(Res.drawable.user_badge_early_adopter)
    UserBadges.ReservedRelevantJokeBadge1 -> painterResource(Res.drawable.user_badge_reserved_relevant_one)
    UserBadges.ReservedRelevantJokeBadge2 -> painterResource(Res.drawable.user_badge_reserved_relevant_two)
}

@Composable
internal fun userBadgeLabel(badge: UserBadges): String = when (badge) {
    UserBadges.Developer -> stringResource(Res.string.user_badge_developer)
    UserBadges.Translator -> stringResource(Res.string.user_badge_translator)
    UserBadges.Supporter -> stringResource(Res.string.user_badge_supporter)
    UserBadges.ResponsibleDisclosure -> stringResource(Res.string.user_badge_responsible_disclosure)
    UserBadges.Founder -> stringResource(Res.string.user_badge_founder)
    UserBadges.PlatformModeration -> stringResource(Res.string.user_badge_platform_moderation)
    UserBadges.ActiveSupporter -> stringResource(Res.string.user_badge_active_supporter)
    UserBadges.Paw -> stringResource(Res.string.user_badge_paw)
    UserBadges.EarlyAdopter -> stringResource(Res.string.user_badge_early_adopter)
    UserBadges.ReservedRelevantJokeBadge1 -> stringResource(Res.string.user_badge_reserved_relevant_joke_badge_1)
    UserBadges.ReservedRelevantJokeBadge2 -> stringResource(Res.string.user_badge_reserved_relevant_joke_badge_2)
}
