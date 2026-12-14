package app.voxa.dictation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.voxa.dictation.ui.Root
import app.voxa.dictation.ui.VoxaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Dictation.init(this)
        Notify.channel(this)
        setContent {
            VoxaTheme {
                Root(onBubbleToggle = { on -> toggleBubble(on) })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Store.state.cfg.bubble && BubbleService.canDraw(this)) BubbleService.on(this)
    }

    private fun toggleBubble(on: Boolean) {
        Store.update { it.copy(cfg = it.cfg.copy(bubble = on)) }
        if (!on) {
            BubbleService.off(this)
            return
        }
        if (!BubbleService.canDraw(this)) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName))
            )
        } else {
            BubbleService.on(this)
        }
    }
}
