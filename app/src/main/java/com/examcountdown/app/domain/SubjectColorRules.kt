package com.examcountdown.app.domain

object SubjectColorRules {
    val DEFAULT_COLOR: Int = 0xFF5B5BD6.toInt()
    fun resolve(argb: Int?): Int = argb?.takeIf { (it ushr 24) >= 0x80 } ?: DEFAULT_COLOR
}
