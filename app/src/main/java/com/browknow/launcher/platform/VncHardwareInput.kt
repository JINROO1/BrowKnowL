package com.browknow.launcher.platform

import android.view.KeyEvent as AndroidKeyEvent

/**
 * Translates physical/Bluetooth Android KeyEvents into X11 RFB keysyms,
 * supporting modifiers (Ctrl/Alt/Shift/Meta), navigation, F1-F12, and Unicode chars.
 */
object VncHardwareInput {
    const val KEY_PAGE_UP = 0xFF55
    const val KEY_PAGE_DOWN = 0xFF56
    const val KEY_INSERT = 0xFF63
    const val KEY_CTRL_R = 0xFFE4
    const val KEY_ALT_R = 0xFFEA
    const val KEY_SHIFT_R = 0xFFE2
    const val KEY_SUPER_R = 0xFFEC

    fun androidKeyCodeToKeySym(keyCode: Int, unicodeChar: Int = 0): Int = when (keyCode) {
        AndroidKeyEvent.KEYCODE_DEL -> RfbVncClient.KEY_BACKSPACE
        AndroidKeyEvent.KEYCODE_FORWARD_DEL -> RfbVncClient.KEY_DELETE
        AndroidKeyEvent.KEYCODE_TAB -> RfbVncClient.KEY_TAB
        AndroidKeyEvent.KEYCODE_ENTER,
        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> RfbVncClient.KEY_RETURN
        AndroidKeyEvent.KEYCODE_ESCAPE -> RfbVncClient.KEY_ESCAPE
        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> RfbVncClient.KEY_LEFT
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> RfbVncClient.KEY_RIGHT
        AndroidKeyEvent.KEYCODE_DPAD_UP -> RfbVncClient.KEY_UP
        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> RfbVncClient.KEY_DOWN
        AndroidKeyEvent.KEYCODE_MOVE_HOME -> RfbVncClient.KEY_HOME
        AndroidKeyEvent.KEYCODE_MOVE_END -> RfbVncClient.KEY_END
        AndroidKeyEvent.KEYCODE_PAGE_UP -> KEY_PAGE_UP
        AndroidKeyEvent.KEYCODE_PAGE_DOWN -> KEY_PAGE_DOWN
        AndroidKeyEvent.KEYCODE_INSERT -> KEY_INSERT
        AndroidKeyEvent.KEYCODE_CTRL_LEFT -> RfbVncClient.KEY_CTRL_L
        AndroidKeyEvent.KEYCODE_CTRL_RIGHT -> KEY_CTRL_R
        AndroidKeyEvent.KEYCODE_ALT_LEFT -> RfbVncClient.KEY_ALT_L
        AndroidKeyEvent.KEYCODE_ALT_RIGHT -> KEY_ALT_R
        AndroidKeyEvent.KEYCODE_SHIFT_LEFT -> RfbVncClient.KEY_SHIFT_L
        AndroidKeyEvent.KEYCODE_SHIFT_RIGHT -> KEY_SHIFT_R
        AndroidKeyEvent.KEYCODE_META_LEFT -> RfbVncClient.KEY_SUPER_L
        AndroidKeyEvent.KEYCODE_META_RIGHT -> KEY_SUPER_R
        AndroidKeyEvent.KEYCODE_F1 -> RfbVncClient.fKeySym(1)
        AndroidKeyEvent.KEYCODE_F2 -> RfbVncClient.fKeySym(2)
        AndroidKeyEvent.KEYCODE_F3 -> RfbVncClient.fKeySym(3)
        AndroidKeyEvent.KEYCODE_F4 -> RfbVncClient.fKeySym(4)
        AndroidKeyEvent.KEYCODE_F5 -> RfbVncClient.fKeySym(5)
        AndroidKeyEvent.KEYCODE_F6 -> RfbVncClient.fKeySym(6)
        AndroidKeyEvent.KEYCODE_F7 -> RfbVncClient.fKeySym(7)
        AndroidKeyEvent.KEYCODE_F8 -> RfbVncClient.fKeySym(8)
        AndroidKeyEvent.KEYCODE_F9 -> RfbVncClient.fKeySym(9)
        AndroidKeyEvent.KEYCODE_F10 -> RfbVncClient.fKeySym(10)
        AndroidKeyEvent.KEYCODE_F11 -> RfbVncClient.fKeySym(11)
        AndroidKeyEvent.KEYCODE_F12 -> RfbVncClient.fKeySym(12)
        else -> {
            if (unicodeChar > 0) {
                RfbVncClient.codePointToKeySym(unicodeChar)
            } else if (keyCode in AndroidKeyEvent.KEYCODE_A..AndroidKeyEvent.KEYCODE_Z) {
                'a'.code + (keyCode - AndroidKeyEvent.KEYCODE_A)
            } else if (keyCode in AndroidKeyEvent.KEYCODE_0..AndroidKeyEvent.KEYCODE_9) {
                '0'.code + (keyCode - AndroidKeyEvent.KEYCODE_0)
            } else if (keyCode == AndroidKeyEvent.KEYCODE_SPACE) {
                ' '.code
            } else {
                0
            }
        }
    }
}
