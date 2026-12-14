package com.tdcn.luongngay.notification

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.tdcn.luongngay.data.BudgetRepository
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.model.BatteryLevel
import com.tdcn.luongngay.model.BudgetSnapshot

/**
 * The noi mong o mep tren man hinh khi mo app ngan hang/vi (khi duoc cap quyen Overlay).
 * Khong chiem toan man hinh, khong che khung quet ma QR, tu dong tat sau 8 giay.
 */
object FloatingPauseBanner {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentBannerView: View? = null
    private var windowManager: WindowManager? = null
    private val autoDismissRunnable = Runnable { dismissInternal() }

    fun show(context: Context, bankDisplayName: String, snapshot: BudgetSnapshot) {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) return

        mainHandler.post {
            dismissInternal()

            val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager = wm

            fun dp(value: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                appCtx.resources.displayMetrics
            ).toInt()

            val accentHex = when (snapshot.batteryLevel) {
                BatteryLevel.SAFE -> "#16A34A"
                BatteryLevel.CAUTION -> "#D97706"
                BatteryLevel.OVER_LIMIT -> "#EA580C"
            }

            val root = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(4))
            }

            val card = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                elevation = dp(8).toFloat()
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(2), Color.parseColor(accentHex))
                }
            }

            val headerRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val titleTv = TextView(appCtx).apply {
                text = "Lương Ngày • $bankDisplayName"
                setTextColor(Color.parseColor(accentHex))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val closeTv = TextView(appCtx).apply {
                text = "✕"
                setTextColor(Color.parseColor("#64748B"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(8), dp(2), dp(4), dp(2))
                setOnClickListener { dismissInternal() }
            }

            headerRow.addView(titleTv)
            headerRow.addView(closeTv)

            val messageTv = TextView(appCtx).apply {
                text = BudgetCalculator.buildCognitivePauseMessage(snapshot)
                setTextColor(Color.parseColor("#0F172A"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(4), 0, dp(10))
            }

            val actionsRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val splitBtn = Button(appCtx).apply {
                text = "Trả hộ / Chia tiền"
                isAllCaps = false
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1D4ED8"))
                    cornerRadius = dp(10).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                    marginEnd = dp(6)
                }
                setOnClickListener {
                    val converted = BudgetRepository.getInstance(appCtx).markNextOrRecentAsSplitBill()
                    CognitivePauseNotifier.cancelCognitivePause(appCtx)
                    val toastText = if (converted) {
                        "Đã chuyển giao dịch vừa rồi sang Chờ hoàn tiền 24h!"
                    } else {
                        "Đã bật Trả hộ / Chia tiền cho giao dịch QR tiếp theo (treo 24h)."
                    }
                    Toast.makeText(appCtx, toastText, Toast.LENGTH_LONG).show()
                }
            }

            val checkOnlyBtn = Button(appCtx).apply {
                text = "Chỉ xem số dư"
                isAllCaps = false
                setTextColor(Color.parseColor("#0F172A"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F1F5F9"))
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), Color.parseColor("#CBD5E1"))
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                    marginStart = dp(6)
                }
                setOnClickListener {
                    BudgetRepository.getInstance(appCtx).activateCooldown(10)
                    CognitivePauseNotifier.cancelCognitivePause(appCtx)
                    Toast.makeText(
                        appCtx,
                        "Đã tạm tắt nhắc 10 phút để bạn xem số dư thoải mái.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            actionsRow.addView(splitBtn)
            actionsRow.addView(checkOnlyBtn)

            card.addView(headerRow)
            card.addView(messageTv)
            card.addView(actionsRow)
            root.addView(card)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(32)
            }

            runCatching {
                wm.addView(root, params)
                currentBannerView = root
                mainHandler.postDelayed(autoDismissRunnable, 8_000L)
            }
        }
    }

    fun dismiss() {
        mainHandler.post { dismissInternal() }
    }

    private fun dismissInternal() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        val view = currentBannerView ?: return
        currentBannerView = null
        runCatching { windowManager?.removeViewImmediate(view) }
    }
}
