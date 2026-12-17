package chat.stoat.core.designsystem.icons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter
import chat.stoat.core.designsystem.resources.Res
import chat.stoat.core.designsystem.resources.ic_account_box_24dp
import chat.stoat.core.designsystem.resources.ic_account_circle_24dp
import chat.stoat.core.designsystem.resources.ic_action_key_24dp
import chat.stoat.core.designsystem.resources.ic_add_24dp
import chat.stoat.core.designsystem.resources.ic_add_reaction_24dp
import chat.stoat.core.designsystem.resources.ic_admin_panel_settings_24dp
import chat.stoat.core.designsystem.resources.ic_animated_images_24dp
import chat.stoat.core.designsystem.resources.ic_arrow_back_24dp
import chat.stoat.core.designsystem.resources.ic_arrow_forward_24dp
import chat.stoat.core.designsystem.resources.ic_article_24dp
import chat.stoat.core.designsystem.resources.ic_attach_file_24dp
import chat.stoat.core.designsystem.resources.ic_attach_file_off_24dp
import chat.stoat.core.designsystem.resources.ic_bar_chart_24dp
import chat.stoat.core.designsystem.resources.ic_bedtime_24dp
import chat.stoat.core.designsystem.resources.ic_block_24dp
import chat.stoat.core.designsystem.resources.ic_brightness_alert_24dp
import chat.stoat.core.designsystem.resources.ic_bus_railway_24dp
import chat.stoat.core.designsystem.resources.ic_call_24dp__fill
import chat.stoat.core.designsystem.resources.ic_call_end_24dp__fill
import chat.stoat.core.designsystem.resources.ic_camera_24dp
import chat.stoat.core.designsystem.resources.ic_cameraswitch_24dp
import chat.stoat.core.designsystem.resources.ic_campaign_24dp
import chat.stoat.core.designsystem.resources.ic_chat_24dp
import chat.stoat.core.designsystem.resources.ic_check_24dp
import chat.stoat.core.designsystem.resources.ic_chevron_forward_24dp
import chat.stoat.core.designsystem.resources.ic_circle_24dp
import chat.stoat.core.designsystem.resources.ic_circle_24dp__fill
import chat.stoat.core.designsystem.resources.ic_circle_circle_24dp
import chat.stoat.core.designsystem.resources.ic_close_24dp
import chat.stoat.core.designsystem.resources.ic_cloud_24dp
import chat.stoat.core.designsystem.resources.ic_code_24dp
import chat.stoat.core.designsystem.resources.ic_content_copy_24dp
import chat.stoat.core.designsystem.resources.ic_contract_edit_24dp
import chat.stoat.core.designsystem.resources.ic_create_new_folder_24dp
import chat.stoat.core.designsystem.resources.ic_delete_24dp
import chat.stoat.core.designsystem.resources.ic_description_24dp
import chat.stoat.core.designsystem.resources.ic_devices_24dp
import chat.stoat.core.designsystem.resources.ic_do_not_disturb_on_24dp
import chat.stoat.core.designsystem.resources.ic_door_open_24dp
import chat.stoat.core.designsystem.resources.ic_download_24dp
import chat.stoat.core.designsystem.resources.ic_drag_handle_24dp
import chat.stoat.core.designsystem.resources.ic_edit_24dp
import chat.stoat.core.designsystem.resources.ic_emoji_nature_24dp
import chat.stoat.core.designsystem.resources.ic_emoji_objects_24dp
import chat.stoat.core.designsystem.resources.ic_emoji_people_24dp
import chat.stoat.core.designsystem.resources.ic_emoji_symbols_24dp
import chat.stoat.core.designsystem.resources.ic_error_24dp
import chat.stoat.core.designsystem.resources.ic_explore_24dp
import chat.stoat.core.designsystem.resources.ic_favorite_24dp
import chat.stoat.core.designsystem.resources.ic_feedback_24dp
import chat.stoat.core.designsystem.resources.ic_file_export_24dp
import chat.stoat.core.designsystem.resources.ic_file_open_24dp
import chat.stoat.core.designsystem.resources.ic_file_present_24dp
import chat.stoat.core.designsystem.resources.ic_flag_24dp
import chat.stoat.core.designsystem.resources.ic_folder_24dp
import chat.stoat.core.designsystem.resources.ic_folder_off_24dp
import chat.stoat.core.designsystem.resources.ic_folder_open_24dp
import chat.stoat.core.designsystem.resources.ic_forum_24dp
import chat.stoat.core.designsystem.resources.ic_forum_24dp__fill
import chat.stoat.core.designsystem.resources.ic_forward_5_24dp
import chat.stoat.core.designsystem.resources.ic_front_hand_24dp
import chat.stoat.core.designsystem.resources.ic_fullscreen_24dp
import chat.stoat.core.designsystem.resources.ic_fullscreen_exit_24dp
import chat.stoat.core.designsystem.resources.ic_gavel_24dp
import chat.stoat.core.designsystem.resources.ic_grid_3x3_24dp
import chat.stoat.core.designsystem.resources.ic_grid_3x3_off_24dp
import chat.stoat.core.designsystem.resources.ic_group_24dp
import chat.stoat.core.designsystem.resources.ic_group_add_24dp
import chat.stoat.core.designsystem.resources.ic_group_remove_24dp
import chat.stoat.core.designsystem.resources.ic_hardware_24dp
import chat.stoat.core.designsystem.resources.ic_headset_24dp
import chat.stoat.core.designsystem.resources.ic_headset_off_24dp
import chat.stoat.core.designsystem.resources.ic_history_24dp
import chat.stoat.core.designsystem.resources.ic_id_card_24dp
import chat.stoat.core.designsystem.resources.ic_identifier_copy_24dp
import chat.stoat.core.designsystem.resources.ic_inbox_24dp
import chat.stoat.core.designsystem.resources.ic_info_24dp
import chat.stoat.core.designsystem.resources.ic_ink_highlighter_move_24dp
import chat.stoat.core.designsystem.resources.ic_ios_share_24dp
import chat.stoat.core.designsystem.resources.ic_keep_24dp
import chat.stoat.core.designsystem.resources.ic_keep_off_24dp
import chat.stoat.core.designsystem.resources.ic_key_24dp
import chat.stoat.core.designsystem.resources.ic_keyboard_arrow_down_24dp
import chat.stoat.core.designsystem.resources.ic_keyboard_arrow_right_24dp
import chat.stoat.core.designsystem.resources.ic_keyboard_arrow_up_24dp
import chat.stoat.core.designsystem.resources.ic_keyboard_double_arrow_right_24dp__fill
import chat.stoat.core.designsystem.resources.ic_lab_research_24dp
import chat.stoat.core.designsystem.resources.ic_landscape_2_edit_24dp
import chat.stoat.core.designsystem.resources.ic_language_24dp
import chat.stoat.core.designsystem.resources.ic_link_24dp
import chat.stoat.core.designsystem.resources.ic_list_24dp
import chat.stoat.core.designsystem.resources.ic_lock_24dp
import chat.stoat.core.designsystem.resources.ic_logout_24dp
import chat.stoat.core.designsystem.resources.ic_mark_chat_read_24dp
import chat.stoat.core.designsystem.resources.ic_markdown_24dp
import chat.stoat.core.designsystem.resources.ic_menu_24dp
import chat.stoat.core.designsystem.resources.ic_mic_24dp
import chat.stoat.core.designsystem.resources.ic_mic_off_24dp
import chat.stoat.core.designsystem.resources.ic_mobile_share_24px
import chat.stoat.core.designsystem.resources.ic_mode_comment_24dp
import chat.stoat.core.designsystem.resources.ic_mood_24dp
import chat.stoat.core.designsystem.resources.ic_more_vert_24dp
import chat.stoat.core.designsystem.resources.ic_move_to_inbox_24dp
import chat.stoat.core.designsystem.resources.ic_note_stack_24dp
import chat.stoat.core.designsystem.resources.ic_notification_settings_24dp
import chat.stoat.core.designsystem.resources.ic_notifications_24dp
import chat.stoat.core.designsystem.resources.ic_open_in_browser_24dp
import chat.stoat.core.designsystem.resources.ic_open_in_new_24dp
import chat.stoat.core.designsystem.resources.ic_page_info_24dp
import chat.stoat.core.designsystem.resources.ic_palette_24dp
import chat.stoat.core.designsystem.resources.ic_pause_24dp__fill
import chat.stoat.core.designsystem.resources.ic_person_add_24dp
import chat.stoat.core.designsystem.resources.ic_person_celebrate_24dp
import chat.stoat.core.designsystem.resources.ic_person_off_24dp
import chat.stoat.core.designsystem.resources.ic_photo_library_24dp
import chat.stoat.core.designsystem.resources.ic_pinboard_24dp
import chat.stoat.core.designsystem.resources.ic_play_arrow_24dp__fill
import chat.stoat.core.designsystem.resources.ic_plumbing_24dp
import chat.stoat.core.designsystem.resources.ic_qr_code_scanner_24dp
import chat.stoat.core.designsystem.resources.ic_refresh_24dp
import chat.stoat.core.designsystem.resources.ic_remove_24dp
import chat.stoat.core.designsystem.resources.ic_repeat_24dp
import chat.stoat.core.designsystem.resources.ic_replay_5_24dp
import chat.stoat.core.designsystem.resources.ic_reply_24dp
import chat.stoat.core.designsystem.resources.ic_report_24dp
import chat.stoat.core.designsystem.resources.ic_screen_share_24dp
import chat.stoat.core.designsystem.resources.ic_search_24dp
import chat.stoat.core.designsystem.resources.ic_send_24dp
import chat.stoat.core.designsystem.resources.ic_sentiment_stressed_24dp
import chat.stoat.core.designsystem.resources.ic_settings_24dp
import chat.stoat.core.designsystem.resources.ic_shield_lock_24dp
import chat.stoat.core.designsystem.resources.ic_sign_language_24dp
import chat.stoat.core.designsystem.resources.ic_smart_toy_24dp
import chat.stoat.core.designsystem.resources.ic_south_24dp
import chat.stoat.core.designsystem.resources.ic_sports_and_outdoors_24dp
import chat.stoat.core.designsystem.resources.ic_sports_bar_24dp
import chat.stoat.core.designsystem.resources.ic_sprint_24dp
import chat.stoat.core.designsystem.resources.ic_star_24dp
import chat.stoat.core.designsystem.resources.ic_star_24dp__fill
import chat.stoat.core.designsystem.resources.ic_star_shine_24dp
import chat.stoat.core.designsystem.resources.ic_star_shine_24dp__fill
import chat.stoat.core.designsystem.resources.ic_tag_24dp
import chat.stoat.core.designsystem.resources.ic_timer_24dp
import chat.stoat.core.designsystem.resources.ic_undo_24dp
import chat.stoat.core.designsystem.resources.ic_upload_24dp
import chat.stoat.core.designsystem.resources.ic_verified_24dp__fill
import chat.stoat.core.designsystem.resources.ic_videocam_24dp
import chat.stoat.core.designsystem.resources.ic_videocam_off_24dp
import chat.stoat.core.designsystem.resources.ic_visibility_24dp
import chat.stoat.core.designsystem.resources.ic_visibility_off_24dp
import chat.stoat.core.designsystem.resources.ic_voice_chat_24dp
import chat.stoat.core.designsystem.resources.ic_volume_up_24dp
import chat.stoat.core.designsystem.resources.ic_warning_24dp
import chat.stoat.core.designsystem.resources.ic_waving_hand_24dp
import chat.stoat.core.designsystem.resources.ic_web_traffic_24dp
import chat.stoat.core.designsystem.resources.ic_webhook_24dp
import chat.stoat.core.designsystem.resources.ic_wifi_tethering_24dp
import chat.stoat.core.designsystem.resources.ic_wifi_tethering_error_24dp
import chat.stoat.core.designsystem.resources.ic_workspace_premium_24dp__fill
import org.jetbrains.compose.resources.DrawableResource

@Immutable
class StoatIcon internal constructor(
    internal val material: DrawableResource,
    internal val sfSymbol: String,
)

@Composable
expect fun StoatIcon.painter(): Painter

object StoatIcons {
    val About = StoatIcon(Res.drawable.ic_info_24dp, "info.circle")
    val Account = StoatIcon(Res.drawable.ic_lock_24dp, "lock")
    val AccountCreated = StoatIcon(Res.drawable.ic_star_shine_24dp, "star")
    val ActiveSupporterBadge = StoatIcon(Res.drawable.ic_emoji_people_24dp, "figure.wave")
    val Add = StoatIcon(Res.drawable.ic_add_24dp, "plus")
    val AddFriend = StoatIcon(Res.drawable.ic_person_add_24dp, "person.badge.plus")
    val AddFriendByUsername = StoatIcon(Res.drawable.ic_tag_24dp, "grid")
    val AddMembers = StoatIcon(Res.drawable.ic_add_24dp, "plus")
    val AddReaction = StoatIcon(Res.drawable.ic_add_reaction_24dp, "face.smiling")
    val AddToFolder = StoatIcon(Res.drawable.ic_folder_24dp, "folder")
    val AdminPanel = StoatIcon(Res.drawable.ic_admin_panel_settings_24dp, "shield.lefthalf.filled")
    val AgeGate = StoatIcon(Res.drawable.ic_front_hand_24dp, "hand.raised")
    val Appearance = StoatIcon(Res.drawable.ic_palette_24dp, "paintpalette")
    val AttachFile = StoatIcon(Res.drawable.ic_attach_file_24dp, "paperclip")
    val AudioOutput = StoatIcon(Res.drawable.ic_volume_up_24dp, "speaker.wave.2")
    val Authenticator = StoatIcon(Res.drawable.ic_shield_lock_24dp, "lock.shield.fill")
    val Back = StoatIcon(Res.drawable.ic_arrow_back_24dp, "chevron.backward")
    val Ban = StoatIcon(Res.drawable.ic_gavel_24dp, "person.slash")
    val Bans = StoatIcon(Res.drawable.ic_gavel_24dp, "person.slash")
    val Block = StoatIcon(Res.drawable.ic_block_24dp, "nosign")
    val BlockedMessage = StoatIcon(Res.drawable.ic_block_24dp, "nosign")
    val Bot = StoatIcon(Res.drawable.ic_smart_toy_24dp, "cpu")
    val BotBadge = StoatIcon(Res.drawable.ic_smart_toy_24dp, "cpu")
    val BridgedBadge = StoatIcon(Res.drawable.ic_link_24dp, "link")
    val Call = StoatIcon(Res.drawable.ic_call_24dp__fill, "phone.fill")
    val CallCamera = StoatIcon(Res.drawable.ic_videocam_24dp, "video")
    val CallCameraOff = StoatIcon(Res.drawable.ic_videocam_off_24dp, "video.slash")
    val CallStarted = StoatIcon(Res.drawable.ic_call_24dp__fill, "phone.fill")
    val CancelEditing = StoatIcon(Res.drawable.ic_close_24dp, "xmark")
    val CatchUp = StoatIcon(Res.drawable.ic_inbox_24dp, "tray")
    val CatchUpAvailable = StoatIcon(Res.drawable.ic_move_to_inbox_24dp, "tray.and.arrow.down")
    val Changelog = StoatIcon(Res.drawable.ic_campaign_24dp, "megaphone")
    val Channel = StoatIcon(Res.drawable.ic_tag_24dp, "grid")
    val ChannelCategory = StoatIcon(Res.drawable.ic_list_24dp, "list.bullet")
    val ChannelDescriptionChanged =
        StoatIcon(Res.drawable.ic_contract_edit_24dp, "pencil.and.list.clipboard")
    val ChannelIconChanged =
        StoatIcon(Res.drawable.ic_landscape_2_edit_24dp, "applepencil.and.scribble")
    val ChannelRenamed = StoatIcon(Res.drawable.ic_ink_highlighter_move_24dp, "highlighter")
    val Channels = StoatIcon(Res.drawable.ic_grid_3x3_24dp, "grid")
    val ChatSettings = StoatIcon(Res.drawable.ic_chat_24dp, "text.bubble")
    val ClearSearch = StoatIcon(Res.drawable.ic_close_24dp, "clear")
    val Click = StoatIcon(Res.drawable.ic_web_traffic_24dp, "pointer.arrow.rays")
    val CloseDm = StoatIcon(Res.drawable.ic_close_24dp, "xmark")
    val CloseSkinToneMenu = StoatIcon(Res.drawable.ic_keyboard_arrow_right_24dp, "chevron.right")
    val CodeAttachment =
        StoatIcon(Res.drawable.ic_code_24dp, "chevron.left.forwardslash.chevron.right")
    val Collapse = StoatIcon(Res.drawable.ic_keyboard_arrow_up_24dp, "chevron.up")
    val Confirm = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val ConfirmEdit = StoatIcon(Res.drawable.ic_edit_24dp, "pencil")
    val Copy = StoatIcon(Res.drawable.ic_content_copy_24dp, "document.on.document")
    val CopyId =
        StoatIcon(Res.drawable.ic_identifier_copy_24dp, "waveform.path.ecg.text.clipboard")
    val CopyLink = StoatIcon(Res.drawable.ic_link_24dp, "link")
    val Deafen = StoatIcon(Res.drawable.ic_headset_24dp, "headphones")
    val Deafened = StoatIcon(Res.drawable.ic_headset_off_24dp, "headphones.slash")
    val Debug = StoatIcon(Res.drawable.ic_sign_language_24dp, "ladybug.slash")
    val Delete = StoatIcon(Res.drawable.ic_delete_24dp, "trash")
    val DirectMessage = StoatIcon(Res.drawable.ic_account_circle_24dp, "person.crop.circle")
    val DisableAccount = StoatIcon(Res.drawable.ic_person_off_24dp, "person.slash")
    val Disclosure = StoatIcon(Res.drawable.ic_chevron_forward_24dp, "chevron.forward")
    val Disconnected = StoatIcon(Res.drawable.ic_warning_24dp, "icloud.slash")
    val Discover = StoatIcon(Res.drawable.ic_explore_24dp, "safari")
    val Dismiss = StoatIcon(Res.drawable.ic_close_24dp, "xmark")
    val EarlyAccess = StoatIcon(Res.drawable.ic_plumbing_24dp, "wrench.adjustable.fill")
    val Edit = StoatIcon(Res.drawable.ic_edit_24dp, "pencil")
    val EditedIndicator = StoatIcon(Res.drawable.ic_edit_24dp, "pencil")
    val Editing = StoatIcon(Res.drawable.ic_edit_24dp, "pencil")
    val EmbedLikes = StoatIcon(Res.drawable.ic_favorite_24dp, "heart")
    val EmbedReplies = StoatIcon(Res.drawable.ic_mode_comment_24dp, "bubble.right")
    val EmbedReposts = StoatIcon(Res.drawable.ic_repeat_24dp, "repeat")
    val EmbedViews = StoatIcon(Res.drawable.ic_bar_chart_24dp, "chart.bar.xaxis")
    val Emoji = StoatIcon(Res.drawable.ic_mood_24dp, "face.smiling")
    val EmojiActivities = StoatIcon(Res.drawable.ic_sports_and_outdoors_24dp, "soccerball")
    val EmojiFavourites = StoatIcon(Res.drawable.ic_star_24dp__fill, "star.fill")
    val EmojiFlags = StoatIcon(Res.drawable.ic_flag_24dp, "flag")
    val EmojiFrequentlyUsed = StoatIcon(Res.drawable.ic_history_24dp, "clock")
    val EmojiFood = StoatIcon(Res.drawable.ic_sports_bar_24dp, "carrot")
    val EmojiNature = StoatIcon(Res.drawable.ic_emoji_nature_24dp, "pawprint")
    val EmojiObjects = StoatIcon(Res.drawable.ic_emoji_objects_24dp, "lightbulb")
    val EmojiPeople = StoatIcon(Res.drawable.ic_emoji_people_24dp, "hand.wave")
    val EmojiSmileys = StoatIcon(Res.drawable.ic_mood_24dp, "face.smiling")
    val EmojiSymbols = StoatIcon(Res.drawable.ic_emoji_symbols_24dp, "music.note")
    val EmojiTravel = StoatIcon(Res.drawable.ic_bus_railway_24dp, "car")
    val Emojis = StoatIcon(Res.drawable.ic_mood_24dp, "face.smiling")
    val ExternalEmojiRestricted = StoatIcon(Res.drawable.ic_sentiment_stressed_24dp, "face.dashed")
    val Favourite = StoatIcon(Res.drawable.ic_star_24dp, "star")
    val EnterFullscreen =
        StoatIcon(Res.drawable.ic_fullscreen_24dp, "arrow.up.left.and.arrow.down.right")
    val Error = StoatIcon(Res.drawable.ic_error_24dp, "exclamationmark.circle")
    val ExitFullscreen =
        StoatIcon(Res.drawable.ic_fullscreen_exit_24dp, "arrow.down.right.and.arrow.up.left")
    val Expand = StoatIcon(Res.drawable.ic_keyboard_arrow_down_24dp, "chevron.down")
    val ExpandToolbar = StoatIcon(Res.drawable.ic_chevron_forward_24dp, "chevron.forward")
    val Experiments = StoatIcon(Res.drawable.ic_lab_research_24dp, "flask")
    val ExportTheme = StoatIcon(Res.drawable.ic_file_export_24dp, "arrow.up.document")
    val Feedback = StoatIcon(Res.drawable.ic_feedback_24dp, "exclamationmark.bubble")
    val FileAttachment = StoatIcon(Res.drawable.ic_file_present_24dp, "rectangle.and.paperclip")
    val Folder = StoatIcon(Res.drawable.ic_folder_open_24dp, "folder")
    val FolderColour = StoatIcon(Res.drawable.ic_palette_24dp, "paintpalette")
    val Friends = StoatIcon(Res.drawable.ic_group_24dp, "person.2")
    val Gif = StoatIcon(Res.drawable.ic_animated_images_24dp, "play.rectangle")
    val GroupChannel = StoatIcon(Res.drawable.ic_account_box_24dp, "person.crop.square")
    val HangUp = StoatIcon(Res.drawable.ic_call_end_24dp__fill, "phone.down.fill")
    val HidePassword = StoatIcon(Res.drawable.ic_visibility_off_24dp, "eye.slash")
    val ImportTheme = StoatIcon(Res.drawable.ic_file_open_24dp, "arrow.down.document")
    val Invites = StoatIcon(Res.drawable.ic_link_24dp, "link")
    val JoinLounge = StoatIcon(Res.drawable.ic_waving_hand_24dp, "hand.wave")
    val JoinVoice = StoatIcon(Res.drawable.ic_voice_chat_24dp, "waveform")
    val Kick = StoatIcon(Res.drawable.ic_sports_and_outdoors_24dp, "soccerball")
    val Language = StoatIcon(Res.drawable.ic_language_24dp, "globe")
    val Leave = StoatIcon(Res.drawable.ic_door_open_24dp, "door.left.hand.open")
    val Locked = StoatIcon(Res.drawable.ic_lock_24dp, "lock")
    val LogOut = StoatIcon(Res.drawable.ic_logout_24dp, "rectangle.portrait.and.arrow.right")
    val MarkRead = StoatIcon(Res.drawable.ic_mark_chat_read_24dp, "checkmark.bubble")
    val MarkUnread = StoatIcon(Res.drawable.ic_visibility_off_24dp, "eye.slash")
    val MarkdownAttachment = StoatIcon(Res.drawable.ic_markdown_24dp, "richtext.page")
    val MarkdownRendered = StoatIcon(Res.drawable.ic_article_24dp, "richtext.page")
    val MarkdownSource = StoatIcon(Res.drawable.ic_code_24dp, "text.page")
    val MarkdownUnrenderable = StoatIcon(Res.drawable.ic_shield_lock_24dp, "lock.shield")
    val MassMention = StoatIcon(Res.drawable.ic_campaign_24dp, "megaphone")
    val Members = StoatIcon(Res.drawable.ic_group_24dp, "person.2")
    val MessageUser = StoatIcon(Res.drawable.ic_chat_24dp, "text.bubble")
    val MetaKey = StoatIcon(Res.drawable.ic_action_key_24dp, "command")
    val Microphone = StoatIcon(Res.drawable.ic_mic_24dp, "microphone")
    val MicrophoneMuted = StoatIcon(Res.drawable.ic_mic_off_24dp, "microphone.slash")
    val MicrophonePermission = StoatIcon(Res.drawable.ic_mic_24dp, "microphone")
    val ModerationBadge = StoatIcon(Res.drawable.ic_brightness_alert_24dp, "exclamationmark.shield")
    val MoreOptions = StoatIcon(Res.drawable.ic_more_vert_24dp, "ellipsis")
    val NewFolder = StoatIcon(Res.drawable.ic_create_new_folder_24dp, "folder.badge.plus")
    val NewGroup = StoatIcon(Res.drawable.ic_group_add_24dp, "person.2.badge.plus")
    val NotesChannel = StoatIcon(Res.drawable.ic_note_stack_24dp, "document.on.clipboard")
    val NotificationSettings = StoatIcon(Res.drawable.ic_notification_settings_24dp, "bell")
    val Notifications = StoatIcon(Res.drawable.ic_notifications_24dp, "bell")
    val Official = StoatIcon(Res.drawable.ic_workspace_premium_24dp__fill, "medal.star.fill")
    val OpenDrawer = StoatIcon(Res.drawable.ic_menu_24dp, "line.3.horizontal")
    val OpenExternal = StoatIcon(Res.drawable.ic_open_in_new_24dp, "arrow.up.right.square")
    val OpenInBrowser = StoatIcon(Res.drawable.ic_open_in_browser_24dp, "arrow.up.square")
    val Overview = StoatIcon(Res.drawable.ic_info_24dp, "info.circle")
    val OwnershipTransferred = StoatIcon(Res.drawable.ic_key_24dp, "key")
    val Pause = StoatIcon(Res.drawable.ic_pause_24dp__fill, "pause.fill")
    val PermissionAllow = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val PermissionDeny = StoatIcon(Res.drawable.ic_close_24dp, "xmark")
    val PermissionInherit = StoatIcon(Res.drawable.ic_remove_24dp, "minus")
    val Permissions = StoatIcon(Res.drawable.ic_page_info_24dp, "switch.2")
    val PhotoLibrary = StoatIcon(Res.drawable.ic_photo_library_24dp, "photo.stack")
    val Pinned = StoatIcon(Res.drawable.ic_keep_24dp, "pin")
    val PinnedMessages = StoatIcon(Res.drawable.ic_pinboard_24dp, "pin.square")
    val Play = StoatIcon(Res.drawable.ic_play_arrow_24dp__fill, "play.fill")
    val PresenceDnd = StoatIcon(Res.drawable.ic_do_not_disturb_on_24dp, "minus.circle.fill")
    val PresenceFocus = StoatIcon(Res.drawable.ic_circle_circle_24dp, "circle.circle.fill")
    val PresenceIdle = StoatIcon(Res.drawable.ic_bedtime_24dp, "moon.fill")
    val PresenceOffline = StoatIcon(Res.drawable.ic_circle_24dp, "circle")
    val PresenceOnline = StoatIcon(Res.drawable.ic_circle_24dp__fill, "circle.fill")
    val Profile = StoatIcon(Res.drawable.ic_id_card_24dp, "person.text.rectangle")
    val Pronouns = StoatIcon(Res.drawable.ic_person_celebrate_24dp, "figure.arms.open")
    val Reconnected = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val Reconnecting = StoatIcon(Res.drawable.ic_refresh_24dp, "arrow.triangle.2.circlepath")
    val RecordVoiceMessage = StoatIcon(Res.drawable.ic_mic_24dp, "microphone")
    val RecoveryCode = StoatIcon(Res.drawable.ic_key_24dp, "key")
    val RemoveAttachment = StoatIcon(Res.drawable.ic_attach_file_off_24dp, "trash")
    val RemoveFriend = StoatIcon(Res.drawable.ic_person_off_24dp, "person.slash")
    val RemoveFromFolder = StoatIcon(Res.drawable.ic_folder_off_24dp, "folder.badge.minus")
    val RemoveReply = StoatIcon(Res.drawable.ic_close_24dp, "xmark")
    val Reorder = StoatIcon(Res.drawable.ic_drag_handle_24dp, "line.3.horizontal")
    val Reply = StoatIcon(Res.drawable.ic_reply_24dp, "arrowshape.turn.up.left")
    val Report = StoatIcon(Res.drawable.ic_report_24dp, "exclamationmark.circle")
    val ResetToDefault = StoatIcon(Res.drawable.ic_undo_24dp, "eraser.line.dashed")
    val RestrictedChannel = StoatIcon(Res.drawable.ic_grid_3x3_off_24dp, "slash.circle")
    val RoleUnknown = StoatIcon(Res.drawable.ic_error_24dp, "exclamationmark.triangle")
    val Roles = StoatIcon(Res.drawable.ic_flag_24dp, "flag")
    val Save = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val SaveToDevice = StoatIcon(Res.drawable.ic_download_24dp, "arrow.down.circle")
    val ScanQrCode = StoatIcon(Res.drawable.ic_qr_code_scanner_24dp, "qrcode.viewfinder")
    val ScreenSharing =
        StoatIcon(Res.drawable.ic_screen_share_24dp, "rectangle.inset.filled.and.person.filled")
    val ScreenSharingActivity =
        StoatIcon(Res.drawable.ic_screen_share_24dp, "rectangle.inset.filled.and.person.filled")
    val ScrollToBottom = StoatIcon(Res.drawable.ic_south_24dp, "arrow.down")
    val Search = StoatIcon(Res.drawable.ic_search_24dp, "magnifyingglass")
    val SeekBack = StoatIcon(Res.drawable.ic_replay_5_24dp, "gobackward.5")
    val SeekForward = StoatIcon(Res.drawable.ic_forward_5_24dp, "goforward.5")
    val Selected = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val Send = StoatIcon(Res.drawable.ic_send_24dp, "paperplane")
    val ServerIdentity = StoatIcon(Res.drawable.ic_id_card_24dp, "person.text.rectangle")
    val Sessions = StoatIcon(Res.drawable.ic_devices_24dp, "ipad.landscape.and.iphone")
    val Settings = StoatIcon(Res.drawable.ic_settings_24dp, "gearshape")
    val Share = StoatIcon(Res.drawable.ic_ios_share_24dp, "square.and.arrow.up")
    val ShareProfile = StoatIcon(Res.drawable.ic_ios_share_24dp, "square.and.arrow.up")
    val ShowPassword = StoatIcon(Res.drawable.ic_visibility_24dp, "eye")
    val Slowmode = StoatIcon(Res.drawable.ic_timer_24dp, "timer")
    val SpeedBoost = StoatIcon(Res.drawable.ic_keyboard_double_arrow_right_24dp__fill, "forward.fill")
    val StartScreenShare =
        StoatIcon(Res.drawable.ic_mobile_share_24px, "rectangle.inset.filled.and.person.filled")
    val Success = StoatIcon(Res.drawable.ic_check_24dp, "checkmark")
    val SwitchCamera = StoatIcon(
        Res.drawable.ic_cameraswitch_24dp,
        "arrow.trianglehead.2.clockwise.rotate.90.camera"
    )
    val SystemMessage = StoatIcon(Res.drawable.ic_info_24dp, "info.circle")
    val SystemSettings = StoatIcon(Res.drawable.ic_arrow_forward_24dp, "chevron.forward")
    val TabCommunities = StoatIcon(Res.drawable.ic_tag_24dp, "grid")
    val TabConversations = StoatIcon(Res.drawable.ic_forum_24dp, "bubble.left.and.bubble.right")
    val TabConversationsSelected =
        StoatIcon(Res.drawable.ic_forum_24dp__fill, "bubble.left.and.bubble.right.fill")
    val TabOverview = StoatIcon(Res.drawable.ic_star_shine_24dp, "star")
    val TabOverviewSelected = StoatIcon(Res.drawable.ic_star_shine_24dp__fill, "star.fill")
    val TakePhoto = StoatIcon(Res.drawable.ic_camera_24dp, "camera")
    val TeamMemberBadge = StoatIcon(Res.drawable.ic_hardware_24dp, "wrench.and.screwdriver")
    val TextAttachment = StoatIcon(Res.drawable.ic_description_24dp, "text.document")
    val TextChannel = StoatIcon(Res.drawable.ic_grid_3x3_24dp, "grid")
    val Timeout = StoatIcon(Res.drawable.ic_timer_24dp, "timer")
    val Unfavourite = StoatIcon(Res.drawable.ic_star_24dp__fill, "star.fill")
    val Unpinned = StoatIcon(Res.drawable.ic_keep_off_24dp, "pin.slash.fill")
    val Upload = StoatIcon(Res.drawable.ic_upload_24dp, "square.and.arrow.up")
    val UserAdded = StoatIcon(Res.drawable.ic_group_add_24dp, "person.2.badge.plus")
    val UserBanned = StoatIcon(Res.drawable.ic_gavel_24dp, "person.slash")
    val UserJoined = StoatIcon(Res.drawable.ic_waving_hand_24dp, "hand.wave")
    val UserKicked = StoatIcon(Res.drawable.ic_sports_and_outdoors_24dp, "soccerball")
    val UserLeft = StoatIcon(Res.drawable.ic_door_open_24dp, "door.left.hand.open")
    val UserRemoved = StoatIcon(Res.drawable.ic_group_remove_24dp, "person.2.badge.minus")
    val Verified = StoatIcon(Res.drawable.ic_verified_24dp__fill, "checkmark.seal.fill")
    val VoiceActivity = StoatIcon(Res.drawable.ic_volume_up_24dp, "speaker.wave.2")
    val VoiceChannel = StoatIcon(Res.drawable.ic_volume_up_24dp, "speaker.wave.2")
    val VoiceConnected =
        StoatIcon(Res.drawable.ic_wifi_tethering_24dp, "antenna.radiowaves.left.and.right")
    val VoiceConnecting = StoatIcon(Res.drawable.ic_sprint_24dp, "rays")
    val VoiceDisconnected = StoatIcon(
        Res.drawable.ic_wifi_tethering_error_24dp,
        "antenna.radiowaves.left.and.right.slash"
    )
    val Webhook = StoatIcon(Res.drawable.ic_webhook_24dp, "cloud.fill")
    val WebhookBadge = StoatIcon(Res.drawable.ic_cloud_24dp, "cloud")
}
