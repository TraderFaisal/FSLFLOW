package com.faisal.voiceflow

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class InsertService : AccessibilityService() {
    companion object { var instance: InsertService? = null }
    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Returns a message for the user. Never presses send or search. */
    fun insert(spoken: String): String {
        val node = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (node == null || !node.isEditable) return copy(spoken)
        if (node.isPassword) return "পাসওয়ার্ড ঘরে লেখা বসানো হয় না"
        val current = if (node.isShowingHintText) "" else node.text?.toString().orEmpty()
        val (text, cursor) = mergeText(current, spoken, node.textSelectionStart, node.textSelectionEnd)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
            })
            return "লেখা পাঠানো হয়েছে"
        }
        val message = copy(spoken)
        return if (node.performAction(AccessibilityNodeInfo.ACTION_PASTE)) "পেস্ট করা হয়েছে" else message
    }

    private fun copy(text: String): String {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("voice", text))
        return "সরাসরি বসানো গেল না, কপি করা হয়েছে"
    }
}
