package com.gestureX.domain

enum class GestureType(val label: String) {
    SINGLE_TAP("Single tap"), DOUBLE_TAP("Double tap"), LONG_PRESS("Long press"),
    SWIPE_UP("Swipe up"), SWIPE_DOWN("Swipe down"), SWIPE_LEFT("Swipe left"), SWIPE_RIGHT("Swipe right")
}
