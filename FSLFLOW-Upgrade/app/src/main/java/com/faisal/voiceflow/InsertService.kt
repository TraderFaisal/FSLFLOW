package com.faisal.voiceflow

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class InsertService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
        super.onServiceConnected()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Inserts only into the focused editable field; never triggers Send/Search. */
    fun insert(spoken: String): String {
        val root = rootInActiveWindow
        val node = root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (node == null || !node.isEditable) {
            copy(spoken)
            return "No editable field focused. Text copied to clipboard."
        }
        if (node.isPassword) return "For safety, text was not inserted into a password field."
        val current = if (node.isShowingHintText) "" else node.text?.toString().orEmpty()
        val selectionStart = node.textSelectionStart
        val selectionEnd = node.textSelectionEnd
        val (merged, cursor) = mergeText(current, spoken, selectionStart, selectionEnd)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, merged)
        }
        val inserted = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (inserted) {
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
            })
            node.recycle()
            return "Dictation inserted."
        }
        copy(spoken)
        node.recycle()
        return "This field blocked direct insertion. Dictation copied to clipboard."
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("FSL Flow dictation", text))
    }

    companion object {
        @Volatile var instance: InsertService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val expected = "${context.packageName}/${InsertService::class.java.name}"
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}
