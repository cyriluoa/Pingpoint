package com.cyril.pingpoint.ui.main

sealed class MainStartDestination {
    data object Login : MainStartDestination()
    data object Home : MainStartDestination()
}
