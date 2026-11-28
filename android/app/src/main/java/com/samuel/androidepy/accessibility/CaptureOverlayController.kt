package com.samuel.androidepy.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.samuel.androidepy.AndroidePyApplication
import java.util.Locale

/**
 * Small, visible and cancellable capture indicator owned by one service instance.
 * It deliberately uses TYPE_ACCESSIBILITY_OVERLAY and requires no generic
 * SYSTEM_ALERT_WINDOW permission.
 */
internal class CaptureOverlayController(
    private val service: AccessibilityService
) : CoordinateCaptureOverlay {

    private val windowManager: WindowManager by lazy {
        service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: throw IllegalStateException("O WindowManager não está disponível para o serviço.")
    }

    private var overlayView: View? = null
    private var countdownView: TextView? = null
    private var windowAdded = false
    private var selectionActive = false
    private var selectionPointName: EditText? = null
    private var selectionAddButton: Button? = null
    private var selectionUndoButton: Button? = null
    private var selectionFinishButton: Button? = null
    private var selectionCancelButton: Button? = null

    private fun record(event: String, detail: String? = null) {
        (service.application as? AndroidePyApplication)?.diagnostics?.record(event, detail)
    }

    override fun show(durationSeconds: Int, onCancel: () -> Unit) {
        check(overlayView == null) { "A captura já possui um overlay associado." }

        val indicator = TextView(service).apply {
            text = "● Captura ativa"
            setTextColor(Color.WHITE)
            textSize = 14f
        }
        val timer = TextView(service).apply {
            text = formatRemaining(durationSeconds)
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(dp(12), 0, dp(8), 0)
        }
        val cancelButton = Button(service).apply {
            text = "Cancelar"
            isAllCaps = false
            setOnClickListener { onCancel() }
        }
        val container = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                setColor(0xE620252B.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0xFF70757A.toInt())
            }
            addView(
                indicator,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                timer,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                cancelButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(24)
            setTitle("Androide PY — Captura de coordenadas")
        }

        try {
            windowManager.addView(container, params)
            overlayView = container
            countdownView = timer
            windowAdded = true
            record("overlay.window_attached")
        } catch (error: Exception) {
            // addView can fail after attaching; retain ownership for teardown.
            if (container.isAttachedToWindow) {
                overlayView = container
                countdownView = timer
                windowAdded = true
            }
            record("overlay.window_add_failed", error.stackTraceToString())
            throw error
        }
    }

    override fun showSelection(
        durationSeconds: Int,
        onPoint: (String, Int, Int) -> Boolean,
        onRemoveLast: () -> Unit,
        onFinish: () -> Unit,
        onCancel: () -> Unit
    ) {
        check(overlayView == null) { "A captura já possui um overlay associado." }
        record("overlay.selection_create")
        val metrics = service.resources.displayMetrics
        val root = FrameLayout(service).apply { setBackgroundColor(Color.TRANSPARENT) }
        val panel = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(0xF020252B.toInt())
                cornerRadius = dp(14).toFloat()
            }
        }
        val title = TextView(service).apply {
            text = "Captura de coordenadas — toque na tela para marcar"
            setTextColor(Color.WHITE)
            textSize = 14f
        }
        val timer = TextView(service).apply {
            text = formatRemaining(durationSeconds)
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, dp(4))
        }
        val coordinates = TextView(service).apply {
            text = "Nenhum ponto selecionado"
            setTextColor(Color.WHITE)
        }
        val pointName = EditText(service).apply {
            hint = "Nome do ponto"
            isSingleLine = true
            setTextColor(Color.WHITE)
            setHintTextColor(0xFFBBBBBB.toInt())
        }
        var pending: Pair<Int, Int>? = null
        var pointCount = 0
        selectionActive = true
        val add = Button(service).apply {
            text = "Adicionar ponto"
            isAllCaps = false
            setOnClickListener {
                record("overlay.add_point_clicked")
                if (!selectionActive) return@setOnClickListener
                val coordinate = pending ?: return@setOnClickListener
                val name = pointName.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty() && name.length <= 80) {
                    if (onPoint(name, coordinate.first, coordinate.second)) {
                        pointCount += 1
                        coordinates.text = "Pontos selecionados: $pointCount"
                        pointName.text?.clear()
                        pending = null
                    } else {
                        pointName.error = "Nome duplicado ou ponto inválido."
                    }
                } else {
                    pointName.error = "Informe um nome de até 80 caracteres."
                }
            }
        }
        val actions = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(add, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val undoButton = Button(service).apply {
                text = "Desfazer último"
                isAllCaps = false
                setOnClickListener {
                    record("overlay.undo_clicked")
                    if (selectionActive && pointCount > 0 && onRemoveLast()) {
                        pointCount -= 1
                        coordinates.text = "Pontos selecionados: $pointCount"
                    }
                }
            }
            selectionUndoButton = undoButton
            addView(undoButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        val finishRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            val finishButton = Button(service).apply {
                text = "Concluir mapa"
                isAllCaps = false
                setOnClickListener {
                    record("overlay.finish_clicked")
                    if (selectionActive && pointCount > 0) onFinish()
                }
            }
            selectionFinishButton = finishButton
            addView(finishButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val cancelButton = Button(service).apply {
                text = "Cancelar"
                isAllCaps = false
                setOnClickListener { record("overlay.cancel_clicked"); onCancel() }
            }
            selectionCancelButton = cancelButton
            addView(cancelButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        panel.addView(title)
        panel.addView(timer)
        panel.addView(coordinates)
        panel.addView(pointName, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        panel.addView(actions)
        panel.addView(finishRow)
        val panelParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )
        root.addView(panel, panelParams)
        root.setOnTouchListener { _, event ->
            if (selectionActive && event.action == MotionEvent.ACTION_UP && event.y < panel.top) {
                record("overlay.point_touched")
                pending = event.x.toInt().coerceIn(0, metrics.widthPixels - 1) to
                    event.y.toInt().coerceIn(0, metrics.heightPixels - 1)
                coordinates.text = "Ponto em x=${pending!!.first}, y=${pending!!.second}"
                true
            } else {
                true
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            setTitle("Androide PY — Seleção de coordenadas")
        }
        try {
            windowManager.addView(root, params)
            overlayView = root
            countdownView = timer
            selectionPointName = pointName
            selectionAddButton = add
            windowAdded = true
            record("overlay.window_attached")
        } catch (error: Exception) {
            // Preserve the View and controls if addView attached before throwing.
            if (root.isAttachedToWindow) {
                overlayView = root
                countdownView = timer
                selectionPointName = pointName
                selectionAddButton = add
                windowAdded = true
            }
            record("overlay.window_add_failed", error.stackTraceToString())
            throw error
        }
    }

    override fun updateRemainingSeconds(remainingSeconds: Int) {
        val view = countdownView
            ?: throw IllegalStateException("A captura não possui um indicador de tempo.")
        check(windowAdded && overlayView != null) {
            "A janela de captura não pertence mais a este controlador."
        }
        // Do not use isAttachedToWindow as a precondition here: addView has
        // already returned successfully and attachment can lag the first frame.
        view.text = formatRemaining(remainingSeconds)
    }

    override fun deactivate() {
        selectionActive = false
        selectionPointName?.isEnabled = false
        selectionAddButton?.isEnabled = false
        selectionUndoButton?.isEnabled = false
        selectionFinishButton?.isEnabled = false
        // Keep Cancel enabled: after a failed removal it is the in-overlay retry.
        selectionCancelButton?.isEnabled = true
    }

    override fun remove() {
        val view = overlayView ?: run {
            record("overlay.remove_no_owned_window")
            return
        }

        // windowAdded records successful WindowManager ownership, independently
        // from the View's transient attachment flag.
        if (!windowAdded) {
            if (view.isAttachedToWindow) {
                windowAdded = true
            } else {
                record("overlay.window_already_detached")
                clearReferences()
                return
            }
        }

        record("overlay.remove_requested")
        try {
            // Immediate removal makes the postcondition observable before the
            // controller can report a terminal state to Python.
            windowManager.removeViewImmediate(view)
        } catch (error: Exception) {
            if (!view.isAttachedToWindow) {
                record("overlay.window_detached_during_remove", error.javaClass.simpleName)
                clearReferences()
                return
            }
            record("overlay.remove_failed", error.stackTraceToString())
            throw error
        }

        if (view.isAttachedToWindow) {
            throw IllegalStateException("O Android manteve o overlay anexado após removeViewImmediate().")
        }
        record("overlay.window_removed")
        clearReferences()
    }

    private fun clearReferences() {
        overlayView = null
        countdownView = null
        windowAdded = false
        selectionActive = false
        selectionPointName = null
        selectionAddButton = null
        selectionUndoButton = null
        selectionFinishButton = null
        selectionCancelButton = null
    }

    private fun formatRemaining(seconds: Int): String {
        val minutes = seconds.coerceAtLeast(0) / 60
        val remainder = seconds.coerceAtLeast(0) % 60
        return String.format(Locale.ROOT, "Tempo restante %02d:%02d", minutes, remainder)
    }

    private fun dp(value: Int): Int =
        (value * service.resources.displayMetrics.density).toInt()

}
