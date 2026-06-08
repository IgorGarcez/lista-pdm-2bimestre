package com.example.listapdm2bim.ui

import android.app.Application
import androidx.lifecycle.*
import com.example.listapdm2bim.data.*
import kotlinx.coroutines.launch

enum class FilterType(val label: String) {
    ALL("Todas"),
    PENDING("Pendentes"),
    COMPLETED("Concluídas"),
    HIGH_PRIORITY("Alta Prioridade")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    val allTasks: LiveData<List<Task>>
    val pendingCount: LiveData<Int>

    private val _currentFilter = MutableLiveData(FilterType.ALL)
    val currentFilter: LiveData<FilterType> = _currentFilter

    private val _searchQuery = MutableLiveData("")

    val displayTasks: LiveData<List<Task>> = MediatorLiveData<List<Task>>().apply {
        var lastTasks: List<Task> = emptyList()
        var lastQuery = ""
        var lastFilter = FilterType.ALL

        fun update() {
            value = when {
                lastQuery.isNotEmpty() -> lastTasks.filter {
                    it.title.contains(lastQuery, ignoreCase = true) ||
                    it.description.contains(lastQuery, ignoreCase = true)
                }
                lastFilter == FilterType.PENDING -> lastTasks.filter { !it.isCompleted }
                lastFilter == FilterType.COMPLETED -> lastTasks.filter { it.isCompleted }
                lastFilter == FilterType.HIGH_PRIORITY -> lastTasks.filter { it.priority == Priority.HIGH }
                else -> lastTasks
            }
        }

        addSource(allTasks) { tasks -> lastTasks = tasks; update() }
        addSource(_searchQuery) { query -> lastQuery = query; update() }
        addSource(_currentFilter) { filter -> lastFilter = filter; update() }
    }

    init {
        val db = TaskDatabase.getDatabase(application)
        repository = TaskRepository(db.taskDao())
        allTasks = repository.allTasks
        pendingCount = repository.pendingCount
    }

    fun setFilter(filter: FilterType) { _currentFilter.value = filter }

    fun setSearchQuery(query: String) { _searchQuery.value = query }

    fun toggleTask(task: Task) = viewModelScope.launch {
        repository.toggleTaskCompletion(task)
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.deleteTask(task)
    }

    fun deleteCompletedTasks() = viewModelScope.launch {
        repository.deleteCompletedTasks()
    }
}
