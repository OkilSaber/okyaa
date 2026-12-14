package com.okyaa.client.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("okyaa", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(sp.getStringSet(KEY_FAVS, emptySet())!!.toSet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    fun toggleFavorite(id: String) {
        val next = _favorites.value.let { if (id in it) it - id else it + id }
        sp.edit().putStringSet(KEY_FAVS, next).apply()
        _favorites.value = next
    }

    private val _creators = MutableStateFlow(sp.getStringSet(KEY_CREATORS, emptySet())!!.toSet())
    val favoriteCreators: StateFlow<Set<String>> = _creators.asStateFlow()

    fun toggleCreator(name: String) {
        val next = _creators.value.let { if (name in it) it - name else it + name }
        sp.edit().putStringSet(KEY_CREATORS, next).apply()
        _creators.value = next
    }

    private companion object {
        const val KEY_FAVS = "favorites"
        const val KEY_CREATORS = "favorite_creators"
    }
}
