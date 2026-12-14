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
            ACTION_SPLIT_BILL -> {
                val converted = repo.markNextOrRecentAsSplitBill()
                CognitivePauseNotifier.cancelCognitivePause(context)
                val msg = if (converted) {
                    "Đã chuyển giao dịch vừa rồi sang Chờ hoàn tiền 24h!"
                } else {
                    "Đã bật chế độ Trả hộ / Chia tiền cho giao dịch QR tiếp theo (treo 24h)."
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }

            ACTION_JUST_CHECK_BALANCE -> {
                repo.activateCooldown(10)
                CognitivePauseNotifier.cancelCognitivePause(context)
                Toast.makeText(
                    context,
                    "Đã tạm tắt nhắc trong 10 phút để bạn xem số dư thoải mái.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    companion object {
        const val ACTION_SPLIT_BILL = "com.tdcn.luongngay.ACTION_SPLIT_BILL"
        const val ACTION_JUST_CHECK_BALANCE = "com.tdcn.luongngay.ACTION_JUST_CHECK_BALANCE"
    }
}
