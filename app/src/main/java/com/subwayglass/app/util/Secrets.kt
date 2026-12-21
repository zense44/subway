package com.subwayglass.app.util

/** 비밀값(서울시 API 키) 마스킹 — 화면·로그에 원문을 노출하지 않는다. */
object Secrets {
    fun mask(value: String): String {
        val v = value.trim()
        if (v.isEmpty()) return ""
        if (v.length <= 4) return "••••"
        return "••••" + v.takeLast(4)
    }

    fun isConfigured(value: String): Boolean = value.trim().isNotEmpty()
}
