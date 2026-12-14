package app.voxa.dictation

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Types the finished text into whatever field has focus, and reads a selection
 * for Command Mode ("Hey Voxa, make this formal").
 */
class PasteAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun paste(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findEditable(root) ?: return false
        if (setText(node, text)) return true
        return try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Voxa", text))
            node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        } catch (e: Exception) {
            false
        }
    }

    fun readSelection(): String {
        return try {
            val root = rootInActiveWindow ?: return ""
            val node = findEditable(root) ?: return ""
            val all = node.text?.toString() ?: return ""
            val s = node.textSelectionStart
            val e = node.textSelectionEnd
            if (s in 0..all.length && e in s..all.length && e > s) all.substring(s, e) else ""
        } catch (x: Exception) {
            ""
        }
    }

    private fun findEditable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return null
        var n: AccessibilityNodeInfo? = focused
        while (n != null) {
            if (n.isEditable) return n
            n = n.parent
        }
        return null
    }

    private fun setText(node: AccessibilityNodeInfo, text: String): Boolean {
        val existing = node.text?.toString().orEmpty()
        val st = node.textSelectionStart
        val en = node.textSelectionEnd
        val from = if (st in 0..existing.length) st else existing.length
        val to = if (en in from..existing.length) en else from
        val next = existing.substring(0, from) + text + existing.substring(to)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, next)
        }
        val ok = try {
            node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        } catch (e: Exception) {
            false
        }
        if (ok) {
            val caret = from + text.length
            val sel = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, caret)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, caret)
            }
            try {
                node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
            } catch (e: Exception) {
                // not every field supports selection; the text is already in
            }
        }
        return ok
    }

    companion object {
        @Volatile
        var instance: PasteAccessibilityService? = null

        fun enabled(c: Context): Boolean {
            val want = c.packageName + "/" + PasteAccessibilityService::class.java.name
            val flat = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(flat)
            while (splitter.hasNext()) {
                val s = splitter.next()
                if (s.equals(want, ignoreCase = true) || s.endsWith("/.PasteAccessibilityService")) return true
            }
            return false
        }
    }
}
