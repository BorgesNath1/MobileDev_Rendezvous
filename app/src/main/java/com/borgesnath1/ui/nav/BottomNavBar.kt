package com.borgesnath1.ui.nav

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.TextDarkOnGold

@Composable
fun BottomNavBar(
    navController: NavHostController,
    items: List<BottomNavItem>,
    pedidosPendentes: Int = 0
){
    NavigationBar(
        contentColor = Color.Black
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination

        items.forEach { item ->
            NavigationBarItem (
                icon = {
                    if (item == BottomNavItem.Perfil && pedidosPendentes > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = GoldPrimary,
                                    contentColor = TextDarkOnGold
                                ) {
                                    Text("$pedidosPendentes")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title
                            )
                        }
                    } else {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title
                        )
                    }
                },
                label = {Text(text = item.title, fontSize = 12.sp)},
                alwaysShowLabel = true,
                selected = currentRoute?.hasRoute(item.route::class) == true,
                onClick = {
                    navController.navigate(item.route) {
                        navController.graph.startDestinationRoute?.let{
                            popUpTo(it) {
                                saveState = true
                            }
                            restoreState = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
