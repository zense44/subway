package com.subwayglass.app.util

import android.content.Context
import android.content.SharedPreferences

/** SharedPreferences 를 감싼 최소 저장 인터페이스 (단위 테스트는 InMemory 로 대체). */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class SharedPrefsKeyValueStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    companion object {
        fun create(context: Context, name: String): SharedPrefsKeyValueStore =
            SharedPrefsKeyValueStore(context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE))
    }
}

class InMemoryKeyValueStore : KeyValueStore {
    private val map = mutableMapOf<String, String>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) {
        map[key] = value
    }
    override fun remove(key: String) {
        map.remove(key)
    }
}
