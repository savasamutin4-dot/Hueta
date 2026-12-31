package com.chesscheat

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val REQ = 1001
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val btn = Button(this).apply { text = "СТАРТ" }
        setContentView(btn)
        btn.setOnClickListener {
            if (!android.provider.Settings.canDrawOverlays(this)) {
                startActivity(Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:$packageName"))); return@setOnClickListener
            }
            val mpm = getSystemService(MediaProjectionManager::class.java)
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ)
        }
    }
    @Deprecated("dep")
    override fun onActivityResult(rq: Int, rc: Int, d: Intent?) {
        super.onActivityResult(rq, rc, d)
        if (rq == REQ && rc == RESULT_OK && d != null) {
            startForegroundService(Intent(this, OverlayService::class.java)
                .putExtra("code", rc).putExtra("data", d))
        }
    }
}
