package com.nhuanmai.alittlecare.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.OnboardingPreferences
import com.nhuanmai.alittlecare.reminder.ReminderNotifier
import com.nhuanmai.alittlecare.ui.screens.AccountRoute
import com.nhuanmai.alittlecare.ui.screens.ChatListRoute
import com.nhuanmai.alittlecare.ui.screens.ChatRoute
import com.nhuanmai.alittlecare.ui.screens.CheckInSuccessScreen
import com.nhuanmai.alittlecare.ui.screens.FollowRoute
import com.nhuanmai.alittlecare.ui.screens.HistoryRoute
import com.nhuanmai.alittlecare.ui.screens.HomeRoute
import com.nhuanmai.alittlecare.ui.screens.IntroRoute
import com.nhuanmai.alittlecare.ui.screens.InviteRoute
import com.nhuanmai.alittlecare.ui.screens.LoginRoute
import com.nhuanmai.alittlecare.ui.screens.NotificationPermissionRoute
import com.nhuanmai.alittlecare.ui.screens.ProfileRoute
import com.nhuanmai.alittlecare.ui.screens.RelativesRoute
import com.nhuanmai.alittlecare.ui.screens.SplashRoute

// Tên các màn hình trong app
object Routes {
    const val SPLASH = "splash"
    const val INTRO = "intro"
    const val LOGIN = "login"
    const val NOTIFICATION_PERMISSION = "notification_permission"
    const val HOME = "home"
    const val HISTORY = "history"
    const val RELATIVES = "relatives"
    const val ACCOUNT = "account"
    const val PROFILE = "profile"
    const val INVITE = "invite"
    const val FOLLOW = "follow"
    const val CHATS = "chats"

    // Màn Trò chuyện nhận uid người thân qua đường dẫn: chat/abc123
    const val ARG_UID = "uid"
    const val CHAT = "chat/{$ARG_UID}"

    fun chat(uid: String) = "chat/$uid"

    // Màn Thành công nhận 2 số từ Trang chủ qua đường dẫn: check_in_success/13/3
    const val ARG_STREAK = "streak"
    const val ARG_RELATIVES = "relatives"
    const val CHECK_IN_SUCCESS = "check_in_success/{$ARG_STREAK}/{$ARG_RELATIVES}"

    fun checkInSuccess(streakDays: Int, relativeCount: Int) = "check_in_success/$streakDays/$relativeCount"
}

// Huy hiệu hiện số tối đa đến 9
private const val MAX_BADGE_NUMBER = 9

// Huy hiệu khi có lời mời theo dõi đang chờ
private const val REQUEST_BADGE = "!"

// 4 tab của thanh điều hướng dưới, theo thiết kế Figma
private enum class BottomTab(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HOME(Routes.HOME, R.string.nav_home, R.drawable.ic_nav_home),
    HISTORY(Routes.HISTORY, R.string.nav_history, R.drawable.ic_nav_history),
    RELATIVES(Routes.RELATIVES, R.string.nav_relatives, R.drawable.ic_nav_relatives),
    ACCOUNT(Routes.ACCOUNT, R.string.nav_settings, R.drawable.ic_nav_settings),
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current

    // Chỉ hiện thanh điều hướng dưới ở 4 màn chính
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTabScreen = BottomTab.entries.any { it.route == currentRoute }

    // Số lời mời đang chờ (huy hiệu trên tab Người thân): chỉ theo dõi khi đang ở các tab chính
    val badgeViewModel: RequestBadgeViewModel = viewModel()
    LaunchedEffect(isTabScreen) {
        if (isTabScreen) badgeViewModel.startListening() else badgeViewModel.stopListening()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH, // luôn mở bằng Splash, Splash xong mới chọn màn tiếp theo
            modifier = Modifier
                .weight(1f)
                // Thanh điều hướng dưới đã chừa chỗ cho thanh hệ thống, màn hình phía trên không cần chừa nữa
                .then(if (isTabScreen) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) {
            composable(Routes.SPLASH) {
                SplashRoute(
                    onFinished = {
                        // Đã đăng nhập → Trang chủ; lần đầu mở app → Giới thiệu; còn lại → Đăng nhập
                        val next = when {
                            AuthRepository().currentUser != null -> Routes.HOME
                            !OnboardingPreferences.hasSeenIntro(context) -> Routes.INTRO
                            else -> Routes.LOGIN
                        }
                        navController.navigate(next) {
                            popUpTo(Routes.SPLASH) { inclusive = true } // bấm Back không quay lại Splash
                        }
                    },
                )
            }
            composable(Routes.INTRO) {
                IntroRoute(
                    onFinished = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.INTRO) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.LOGIN) {
                LoginRoute(
                    onSignedIn = {
                        // Chưa có quyền thông báo (Android 13+) thì giải thích ở màn 08 trước khi xin
                        val next = if (ReminderNotifier.hasNotificationPermission(context)) {
                            Routes.HOME
                        } else {
                            Routes.NOTIFICATION_PERMISSION
                        }
                        navController.navigate(next) {
                            popUpTo(Routes.LOGIN) { inclusive = true } // bỏ màn Đăng nhập khỏi chồng
                        }
                    },
                )
            }
            composable(Routes.NOTIFICATION_PERMISSION) {
                NotificationPermissionRoute(
                    onDone = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.NOTIFICATION_PERMISSION) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.HOME) {
                HomeRoute(
                    onRelativesClick = { navController.navigateToTab(Routes.RELATIVES) },
                    onCheckedIn = { streakDays, relativeCount ->
                        navController.navigate(Routes.checkInSuccess(streakDays, relativeCount))
                    },
                )
            }
            composable(
                route = Routes.CHECK_IN_SUCCESS,
                arguments = listOf(
                    navArgument(Routes.ARG_STREAK) { type = NavType.IntType },
                    navArgument(Routes.ARG_RELATIVES) { type = NavType.IntType },
                ),
            ) { entry ->
                val args = entry.arguments
                CheckInSuccessScreen(
                    streakDays = args?.getInt(Routes.ARG_STREAK) ?: 0,
                    relativeCount = args?.getInt(Routes.ARG_RELATIVES) ?: 0,
                    onHomeClick = { navController.popBackStack() },
                )
            }
            composable(Routes.HISTORY) {
                HistoryRoute()
            }
            composable(Routes.RELATIVES) {
                RelativesRoute(
                    onInviteClick = { navController.navigate(Routes.INVITE) },
                    onEnterCodeClick = { navController.navigate(Routes.FOLLOW) },
                    onChatsClick = { navController.navigate(Routes.CHATS) },
                    onPersonClick = { uid -> navController.navigate(Routes.chat(uid)) },
                )
            }
            composable(Routes.CHATS) {
                ChatListRoute(
                    onBackClick = { navController.popBackStack() },
                    onChatClick = { uid -> navController.navigate(Routes.chat(uid)) },
                )
            }
            composable(
                route = Routes.CHAT,
                arguments = listOf(navArgument(Routes.ARG_UID) { type = NavType.StringType }),
            ) {
                // ChatViewModel tự đọc uid từ đường dẫn (SavedStateHandle)
                ChatRoute(onBackClick = { navController.popBackStack() })
            }
            composable(Routes.ACCOUNT) {
                AccountRoute(
                    onProfileClick = { navController.navigate(Routes.PROFILE) },
                    onSignedOut = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true } // xoá hết các màn đã mở, chỉ còn Đăng nhập
                        }
                        // Khi chuyển tab, app lưu lại trạng thái từng tab (saveState) để quay lại không phải tải lại.
                        // Đăng xuất thì phải xoá các trạng thái đã lưu đó, nếu không tài khoản đăng nhập sau
                        // sẽ thấy lại Lịch sử, Người thân, Cài đặt của tài khoản trước cho đến khi tắt app.
                        TAB_ROUTES.forEach { route -> navController.clearBackStack(route) }
                    },
                )
            }
            composable(Routes.PROFILE) {
                ProfileRoute(onBackClick = { navController.popBackStack() })
            }
            composable(Routes.INVITE) {
                InviteRoute(onBackClick = { navController.popBackStack() })
            }
            composable(Routes.FOLLOW) {
                FollowRoute(
                    onBackClick = { navController.popBackStack() },
                    // Gửi lời mời xong thì quay lại tab Người thân (tab tự tải lại, thấy "Chờ xác nhận")
                    onFollowed = { navController.popBackStack() },
                )
            }
        }

        if (isTabScreen) {
            BottomBar(
                currentRoute = currentRoute,
                requestCount = badgeViewModel.requestCount,
                unreadCount = badgeViewModel.unreadCount,
                onTabClick = { tab -> navController.navigateToTab(tab.route) },
            )
        }
    }
}

// Chuyển tab: luôn giữ Trang chủ ở đáy chồng, không mở trùng một tab nhiều lần.
// Bấm Back ở tab khác sẽ về Trang chủ, bấm Back ở Trang chủ thì thoát app.
// Các màn là tab ở thanh điều hướng dưới (có lưu trạng thái khi chuyển tab)
private val TAB_ROUTES = listOf(Routes.HOME, Routes.HISTORY, Routes.RELATIVES, Routes.ACCOUNT)

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(
    currentRoute: String?,
    requestCount: Int,
    unreadCount: Int,
    onTabClick: (BottomTab) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        BottomTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab.route == currentRoute,
                onClick = { onTabClick(tab) },
                icon = {
                    // Huy hiệu đỏ trên tab Người thân:
                    //   có lời mời đang chờ → "!" (ưu tiên, vì cần mình bấm đồng ý)
                    //   không có lời mời, có tin chưa đọc → số tin (quá 9 thì "9+")
                    val badge: String? = when {
                        tab != BottomTab.RELATIVES -> null
                        requestCount > 0 -> REQUEST_BADGE
                        unreadCount > 0 -> badgeText(unreadCount)
                        else -> null
                    }
                    BadgedBox(
                        badge = {
                            if (badge != null) {
                                Badge { Text(text = badge) }
                            }
                        },
                    ) {
                        Icon(painter = painterResource(tab.iconRes), contentDescription = null)
                    }
                },
                label = { Text(text = stringResource(tab.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

// Số tin chưa đọc trên huy hiệu đỏ: 1–9 hiện số, quá 9 hiện "9+" cho gọn
// (dùng chung cho tab Người thân, biểu tượng chat, cuối dòng mỗi người thân và danh sách trò chuyện)
internal fun badgeText(count: Int): String =
    if (count > MAX_BADGE_NUMBER) "$MAX_BADGE_NUMBER+" else count.toString()
