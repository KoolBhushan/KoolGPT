package com.koolgpt.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koolgpt.presentation.chat.ChatScreen
import com.koolgpt.presentation.conversations.ConversationsScreen
import com.koolgpt.presentation.models.ModelsScreen
import com.koolgpt.presentation.settings.SettingsScreen

object KoolGptRoutes {
    const val CHAT = "chat?conversationId={conversationId}"
    const val CONVERSATIONS = "conversations"
    const val MODELS = "models"
    const val SETTINGS = "settings"

    fun chat(conversationId: String? = null): String =
        if (conversationId != null) "chat?conversationId=$conversationId" else "chat"
}

@Composable
fun KoolGptNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = KoolGptRoutes.CHAT
    ) {
        composable(
            route = KoolGptRoutes.CHAT,
            arguments = listOf(
                navArgument("conversationId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId")
            ChatScreen(
                requestedConversationId = conversationId,
                onOpenConversations = { navController.navigate(KoolGptRoutes.CONVERSATIONS) },
                onOpenModels = { navController.navigate(KoolGptRoutes.MODELS) },
                onOpenSettings = { navController.navigate(KoolGptRoutes.SETTINGS) }
            )
        }

        composable(KoolGptRoutes.CONVERSATIONS) {
            ConversationsScreen(
                onBack = { navController.popBackStack() },
                onSelectConversation = { id ->
                    navController.navigate(KoolGptRoutes.chat(id)) {
                        popUpTo(KoolGptRoutes.CHAT) { inclusive = true }
                    }
                }
            )
        }

        composable(KoolGptRoutes.MODELS) {
            ModelsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(KoolGptRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
