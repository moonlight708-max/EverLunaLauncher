package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import com.example.model.CursorShape

val IsCursorOccludingKey = SemanticsPropertyKey<Boolean>("IsCursorOccluding")
val CursorShapeOverrideKey = SemanticsPropertyKey<CursorShape>("CursorShapeOverride")

fun Modifier.cursorOccluding(): Modifier = semantics {
    this[IsCursorOccludingKey] = true
}

fun Modifier.cursorShape(shape: CursorShape): Modifier = semantics {
    this[CursorShapeOverrideKey] = shape
}
