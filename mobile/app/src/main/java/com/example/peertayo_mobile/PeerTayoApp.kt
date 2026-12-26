package com.example.peertayo_mobile

import android.app.Application
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.example.peertayo_mobile.auth.login.LoginActivity
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.local.DraftStore

class PeerTayoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
        RetrofitClient.wake()
        RetrofitClient.onSessionExpired = {
            DraftStore(this).clearAll()
            Handler(Looper.getMainLooper()).post {
                startActivity(
                    Intent(this, LoginActivity::class.java)
                        .putExtra(LoginActivity.EXTRA_EXPIRED, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            }
        }
    }
}
