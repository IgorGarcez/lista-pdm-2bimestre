package com.example.listapdm2bim.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.listapdm2bim.data.*
import com.example.listapdm2bim.databinding.ActivityAddEditTaskBinding
import com.example.listapdm2bim.utils.NotificationHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AddEditTaskActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    private lateinit var binding: ActivityAddEditTaskBinding
    private lateinit var repository: TaskRepository
    private var existingTask: Task? = null
    private var selectedDueDate: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val db = TaskDatabase.getDatabase(this)
        repository = TaskRepository(db.taskDao())

        setupSpinners()
        setupDatePicker()

        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        if (taskId != -1) {
            supportActionBar?.title = "Editar Tarefa"
            loadTask(taskId)
        } else {
            supportActionBar?.title = "Nova Tarefa"
        }

        binding.btnSave.setOnClickListener { saveTask() }
    }

    private fun setupSpinners() {
        val priorities = Priority.values().map { it.label }
        binding.spinnerPriority.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, priorities)
        binding.spinnerPriority.setSelection(1)

        val categories = Category.values().map { it.label }
        binding.spinnerCategory.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
    }

    private fun setupDatePicker() {
        binding.btnPickDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                val selected = Calendar.getInstance().apply { set(year, month, day, 23, 59, 0) }
                selectedDueDate = selected.timeInMillis
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                binding.tvSelectedDate.text = sdf.format(selected.time)
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        binding.btnClearDate.setOnClickListener {
            selectedDueDate = null
            binding.tvSelectedDate.text = "Nenhuma data selecionada"
        }
    }

    private fun loadTask(id: Int) {
        lifecycleScope.launch {
            val task = repository.getTaskById(id)
            task?.let {
                existingTask = it
                binding.etTitle.setText(it.title)
                binding.etDescription.setText(it.description)
                binding.spinnerPriority.setSelection(it.priority.ordinal)
                binding.spinnerCategory.setSelection(it.category.ordinal)
                it.dueDate?.let { due ->
                    selectedDueDate = due
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    binding.tvSelectedDate.text = sdf.format(Date(due))
                }
            }
        }
    }

    private fun saveTask() {
        val title = binding.etTitle.text.toString().trim()
        if (title.isEmpty()) {
            binding.tilTitle.error = "O título é obrigatório"
            return
        }
        binding.tilTitle.error = null

        val description = binding.etDescription.text.toString().trim()
        val priority = Priority.values()[binding.spinnerPriority.selectedItemPosition]
        val category = Category.values()[binding.spinnerCategory.selectedItemPosition]

        lifecycleScope.launch {
            if (existingTask != null) {
                repository.updateTask(
                    existingTask!!.copy(
                        title = title,
                        description = description,
                        priority = priority,
                        category = category,
                        dueDate = selectedDueDate
                    )
                )
                Toast.makeText(this@AddEditTaskActivity, "Tarefa atualizada!", Toast.LENGTH_SHORT).show()
            } else {
                val id = repository.insertTask(
                    Task(
                        title = title,
                        description = description,
                        priority = priority,
                        category = category,
                        dueDate = selectedDueDate
                    )
                )
                selectedDueDate?.let { due ->
                    NotificationHelper.scheduleTaskReminder(
                        context = this@AddEditTaskActivity,
                        taskId = id.toInt(),
                        taskTitle = title,
                        dueDate = due
                    )
                }
                Toast.makeText(this@AddEditTaskActivity, "Tarefa criada!", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
