package com.chargeguard.app.freeze

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.chargeguard.app.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Non-root AccessibilityService that automates clicking "Force stop" -> "OK"
 * on each selected app's App Info screen (standard Android & Xiaomi/POCO MIUI/HyperOS).
 */
class AppFreezeAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastActionTimeMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isFreezing || event == null) return
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < ACTION_DEBOUNCE_MS) return

        val root = rootInActiveWindow ?: return

        // Step 1: If confirmation dialog is showing, click OK / Force stop
        if (awaitingConfirmDialog) {
            val confirmClicked = findAndClick(root, listOf("OK", "Force stop", "FORCE STOP"))
            if (confirmClicked) {
                lastActionTimeMs = now
                awaitingConfirmDialog = false
                frozenCount++
                handler.postDelayed({ advanceToNextApp(this) }, NEXT_APP_DELAY_MS)
                return
            }
        }

        // Step 2: On App Info screen, find and click "Force stop"
        val forceStopNode = findNodeByText(root, listOf("Force stop", "FORCE STOP"))
        if (forceStopNode != null) {
            if (!forceStopNode.isEnabled) {
                // Already stopped/frozen
                lastActionTimeMs = now
                handler.postDelayed({ advanceToNextApp(this) }, NEXT_APP_DELAY_MS)
                return
            }
            if (clickNodeOrParent(forceStopNode)) {
                lastActionTimeMs = now
                awaitingConfirmDialog = true
                return
            }
        }
    }

    override fun onInterrupt() {
        isFreezing = false
        awaitingConfirmDialog = false
    }

    private fun findAndClick(root: AccessibilityNodeInfo, labels: List<String>): Boolean {
        val node = findNodeByText(root, labels) ?: return false
        return if (node.isEnabled) clickNodeOrParent(node) else false
    }

    private fun findNodeByText(root: AccessibilityNodeInfo, labels: List<String>): AccessibilityNodeInfo? {
        for (label in labels) {
            val matches = root.findAccessibilityNodeInfosByText(label)
            if (!matches.isNullOrEmpty()) {
                for (m in matches) {
                    val text = m.text?.toString()?.trim() ?: ""
                    if (text.equals(label, ignoreCase = true)) {
                        return m
                    }
                }
            }
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    companion object {
        private const val ACTION_DEBOUNCE_MS = 450L
        private const val NEXT_APP_DELAY_MS = 500L

        private val queue = ArrayDeque<String>()
        private var isFreezing = false
        private var awaitingConfirmDialog = false
        private var frozenCount = 0

        private val _freezeSummary = MutableStateFlow<String?>(null)
        val freezeSummary: StateFlow<String?> = _freezeSummary.asStateFlow()

        fun clearSummary() {
            _freezeSummary.value = null
        }

        fun isAccessibilityEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, AppFreezeAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName == expectedComponent) return true
            }
            return false
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        fun startFreezing(context: Context, packages: List<String>) {
            if (packages.isEmpty()) return
            queue.clear()
            queue.addAll(packages)
            frozenCount = 0
            awaitingConfirmDialog = false
            isFreezing = true
            _freezeSummary.value = null
            advanceToNextApp(context)
        }

        private fun advanceToNextApp(context: Context) {
            awaitingConfirmDialog = false
            val nextPkg = queue.removeFirstOrNull()
            if (nextPkg == null) {
                isFreezing = false
                val count = frozenCount
                _freezeSummary.value = if (count == 1) "Froze 1 app" else "Froze $count apps"
                val returnIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                context.startActivity(returnIntent)
                return
            }

            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$nextPkg")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            context.startActivity(intent)
        }
    }
}
