package com.example.listapdm2bim.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.listapdm2bim.R
import com.example.listapdm2bim.data.Task
import com.example.listapdm2bim.databinding.ActivityMainBinding
import com.example.listapdm2bim.utils.NotificationHelper
import com.google.android.material.chip.Chip

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter

    private val addEditLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) Toast.makeText(this, "Notificações ativadas!", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        NotificationHelper.createNotificationChannel(this)
        setupRecyclerView()
        setupChipFilters()
        setupObservers()
        setupFab()
        requestNotificationPermission()
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onTaskClick = { task -> openAddEditTask(task.id) },
            onCheckClick = { task -> viewModel.toggleTask(task) },
            onDeleteClick = { task -> confirmDeleteTask(task) }
        )
        binding.rvTasks.apply {
            adapter = taskAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun setupChipFilters() {
        FilterType.values().forEachIndexed { index, filterType ->
            val chip = Chip(this).apply {
                text = filterType.label
                isCheckable = true
                isChecked = index == 0
                id = index + 1
            }
            chip.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) viewModel.setFilter(filterType)
            }
            binding.chipGroupFilter.addView(chip)
        }
    }

    private fun setupObservers() {
        viewModel.displayTasks.observe(this) { tasks ->
            taskAdapter.submitList(tasks)
            binding.tvEmpty.visibility = if (tasks.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            binding.rvTasks.visibility = if (tasks.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        }
        viewModel.pendingCount.observe(this) { count ->
            supportActionBar?.subtitle = if (count > 0) "$count pendente(s)" else null
        }
    }

    private fun setupFab() {
        binding.fabAddTask.setOnClickListener { openAddEditTask(null) }
    }

    private fun openAddEditTask(taskId: Int?) {
        val intent = Intent(this, AddEditTaskActivity::class.java).apply {
            taskId?.let { putExtra(AddEditTaskActivity.EXTRA_TASK_ID, it) }
        }
        addEditLauncher.launch(intent)
    }

    private fun confirmDeleteTask(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Excluir tarefa")
            .setMessage("Deseja excluir \"${task.title}\"?")
            .setPositiveButton("Excluir") { _, _ ->
                viewModel.deleteTask(task)
                Toast.makeText(this, "Tarefa excluída", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        val searchView = menu.findItem(R.id.action_search).actionView as SearchView
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setSearchQuery(newText ?: "")
                return true
            }
        })
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_delete_completed -> {
                AlertDialog.Builder(this)
                    .setTitle("Limpar concluídas")
                    .setMessage("Remover todas as tarefas concluídas?")
                    .setPositiveButton("Remover") { _, _ ->
                        viewModel.deleteCompletedTasks()
                        Toast.makeText(this, "Concluídas removidas", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
