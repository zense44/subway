package com.subwayglass.app.nav

/** 폰 HUD 글자 크기 배율 (보통 / 크게 / 아주 크게). 모든 안내 UI 타이포에 곱해 적용한다. */
enum class FontScale(val label: String, val factor: Float) {
    NORMAL("보통", 1.0f),
    LARGE("크게", 1.25f),
    XLARGE("아주 크게", 1.55f);

    fun scaled(baseSp: Float): Float = baseSp * factor

    companion object {
        fun fromName(name: String?): FontScale =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}
