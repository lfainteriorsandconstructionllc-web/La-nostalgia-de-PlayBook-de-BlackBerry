package com.lfa.bbplaybook.designsystem

import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object PlayBookDefaultLauncherHelper {

    fun isDefaultHomeLauncher(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                }
            }
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun currentHomeLauncherLabel(context: Context): String {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            resolved?.loadLabel(context.packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: "Sistema"
        }.getOrDefault("Sistema")
    }

    fun createRoleHomeRequestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return runCatching {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                } else {
                    null
                }
            }.getOrNull()
        }
        return null
    }

    fun openHomeSettings(context: Context) {
        val primary = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(primary)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    fun launchPackage(
        context: Context,
        packageName: String,
        activityName: String? = null,
        smoothFade: Boolean = true
    ): Boolean {
        return runCatching {
            val animBundle = if (smoothFade) {
                runCatching {
                    ActivityOptions.makeCustomAnimation(
                        context,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                    ).toBundle()
                }.getOrNull()
            } else {
                null
            }
            if (!activityName.isNullOrBlank()) {
                val explicit = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                context.startActivity(explicit, animBundle)
                return true
            }
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent, animBundle)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openDefaultSystemLauncher(context: Context): Boolean {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val candidates = context.packageManager.queryIntentActivities(homeIntent, 0)
            val other = candidates.firstOrNull {
                val pkg = it.activityInfo?.packageName
                pkg != null && pkg != context.packageName && pkg != "com.android.settings"
            }
            if (other?.activityInfo != null) {
                val target = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    setClassName(other.activityInfo.packageName, other.activityInfo.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(target)
                true
            } else {
                openHomeSettings(context)
                true
            }
        }.getOrDefault(false)
    }
}
