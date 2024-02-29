package dev.bg.octo.util.ktx

import androidx.navigation.NavController
import dev.bg.octo.Route

fun NavController.navigate(route: Route) {
    this.navigate(route.route)
}