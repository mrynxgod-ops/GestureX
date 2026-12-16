package com.gestureX.actions

sealed interface ActionResult {
    data object Success : ActionResult
    data class PermissionRequired(val permission: String) : ActionResult
    data class Unsupported(val explanation: String) : ActionResult
    data class Failed(val reason: String) : ActionResult
    data object UserCancelled : ActionResult
}
data class ActionDefinition(val id: String, val title: String, val description: String)
