package com.theme.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val ctx = app.applicationContext

    private val _items = MutableStateFlow(Store.loadItems(ctx) ?: defaultItems())
    val items: StateFlow<List<Item>> = _items.asStateFlow()

    private val _pages = MutableStateFlow(Store.loadPages(ctx).coerceAtLeast(1))
    val pages: StateFlow<Int> = _pages.asStateFlow()

    private val _dock = MutableStateFlow(Store.loadDock(ctx))
    val dock: StateFlow<List<String>> = _dock.asStateFlow()

    private val _now = MutableStateFlow(LocalDateTime.now())
    val now: StateFlow<LocalDateTime> = _now.asStateFlow()

    init {
        Store.saveItems(ctx, _items.value)
        viewModelScope.launch {
            while (true) {
                _now.value = LocalDateTime.now()
                val waitMs = 60_000L - (System.currentTimeMillis() % 60_000L)
                delay(waitMs + 100L)
            }
        }
    }

    fun setItems(list: List<Item>) {
        _items.value = list
        Store.saveItems(ctx, list)
    }

    fun addPage() {
        val n = _pages.value + 1
        _pages.value = n
        Store.savePages(ctx, n)
    }

    fun setDock(list: List<String>) {
        _dock.value = list
        Store.saveDock(ctx, list)
    }

    fun resetLayout() {
        val d = defaultItems()
        setItems(d)
        val n = maxOf(2, _pages.value)
        _pages.value = n
        Store.savePages(ctx, n)
    }
}
