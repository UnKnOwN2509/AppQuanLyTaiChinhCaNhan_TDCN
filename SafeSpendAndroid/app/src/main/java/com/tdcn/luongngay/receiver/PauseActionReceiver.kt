package com.tdcn.luongngay.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.tdcn.luongngay.data.BudgetRepository
import com.tdcn.luongngay.notification.CognitivePauseNotifier

class PauseActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val repo = BudgetRepository.getInstance(context)

        when (action) {
            ACTION_JUST_CHECK_BALANCE -> {
                repo.activateCooldown(10)
                CognitivePauseNotifier.cancelCognitivePause(context)
                Toast.makeText(
                    context,
                    "Đã tạm tắt nhắc trong 10 phút để bạn xem số dư thoải mái.",
                    Toast.LENGTH_SHORT
                ).show()
            }

            ACTION_AVOID_IMPULSE -> {
                CognitivePauseNotifier.cancelCognitivePause(context)
                Toast.makeText(
                    context,
                    "Tuyệt vời! Bạn vừa giữ lại tiền và tránh 1 khoản chi cảm tính hôm nay.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    companion object {
        const val ACTION_JUST_CHECK_BALANCE = "com.tdcn.luongngay.ACTION_JUST_CHECK_BALANCE"
        const val ACTION_AVOID_IMPULSE = "com.tdcn.luongngay.ACTION_AVOID_IMPULSE"
    }
}
