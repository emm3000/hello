package com.emm.hello.navigation

import androidx.navigation3.runtime.NavKey

class Navigator(
    private val backStack: MutableList<NavKey>
) {

    fun navigateTo(destination: NavKey) {
        backStack.add(destination)
    }

    fun goBack() {
        backStack.removeLastOrNull()
    }

    fun goBackPast(destination: NavKey) {
        while (destination in backStack) goBack()
    }

    fun replaceAll(destination: NavKey) {
        backStack.clear()
        backStack.add(destination)
    }

    fun resetTo(root: NavKey, destination: NavKey) {
        backStack.clear()
        backStack.add(root)
        backStack.add(destination)
    }
}
