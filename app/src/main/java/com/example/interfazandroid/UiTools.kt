package com.example.interfazandroid

import android.app.Activity
import android.text.InputType
import android.view.MotionEvent
import android.widget.EditText
import android.widget.Toast

fun Activity.showMessage(message: String) {
    runOnUiThread {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}

fun EditText.enablePasswordVisibilityToggle() {
    var visible = false
    setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_visibility, 0)
    compoundDrawablePadding = 10
    setOnTouchListener { view, event ->
        if (event.action == MotionEvent.ACTION_UP) {
            val drawableEnd = compoundDrawables[2]
            val touchedIcon = drawableEnd != null &&
                event.rawX >= right - paddingEnd - drawableEnd.bounds.width()
            if (touchedIcon) {
                visible = !visible
                inputType = if (visible) {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                } else {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                setSelection(text?.length ?: 0)
                view.performClick()
                return@setOnTouchListener true
            }
        }
        false
    }
}
