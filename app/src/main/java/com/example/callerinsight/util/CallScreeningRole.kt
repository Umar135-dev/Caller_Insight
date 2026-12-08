package com.example.callerinsight.util

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi


object CallScreeningRole {

    enum class Status { UNSUPPORTED, INACTIVE, ACTIVE }

    fun status(context: Context): Status {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return Status.UNSUPPORTED
        return roleStatus(context)
    }

    /** The system dialog that asks the user to grant the role, or null when the device cannot grant it. */
    fun requestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return createRequestIntent(context)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun roleStatus(context: Context): Status {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return Status.UNSUPPORTED
        return if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            Status.ACTIVE
        } else {
            Status.INACTIVE
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun createRequestIntent(context: Context): Intent? =
        context.getSystemService(RoleManager::class.java)
            ?.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
}
