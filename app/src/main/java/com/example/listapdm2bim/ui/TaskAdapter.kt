package com.example.listapdm2bim.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.listapdm2bim.R
import com.example.listapdm2bim.data.Priority
import com.example.listapdm2bim.data.Task
import com.example.listapdm2bim.databinding.ItemTaskBinding
import java.text.SimpleDateFormat
import java.util.*

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onCheckClick: (Task) -> Unit,
    private val onDeleteClick: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(DiffCallback) {

    companion object DiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(task: Task) {
            binding.apply {
                tvTaskTitle.text = task.title
                tvTaskDescription.text = task.description.ifEmpty { "Sem descrição" }
                tvCategory.text = task.category.label
                cbTaskCompleted.isChecked = task.isCompleted
                tvPriority.text = task.priority.label

                if (task.isCompleted) {
                    tvTaskTitle.paintFlags = tvTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    tvTaskTitle.alpha = 0.5f
                } else {
                    tvTaskTitle.paintFlags = tvTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    tvTaskTitle.alpha = 1.0f
                }

                val priorityColor = when (task.priority) {
                    Priority.HIGH -> ContextCompat.getColor(root.context, R.color.priority_high)
                    Priority.MEDIUM -> ContextCompat.getColor(root.context, R.color.priority_medium)
                    Priority.LOW -> ContextCompat.getColor(root.context, R.color.priority_low)
                }
                viewPriorityBar.setBackgroundColor(priorityColor)
                tvPriority.setTextColor(priorityColor)

                task.dueDate?.let { due ->
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    tvDueDate.text = "Prazo: ${sdf.format(Date(due))}"
                    tvDueDate.visibility = android.view.View.VISIBLE
                    if (due < System.currentTimeMillis() && !task.isCompleted) {
                        tvDueDate.setTextColor(ContextCompat.getColor(root.context, R.color.priority_high))
                    } else {
                        tvDueDate.setTextColor(ContextCompat.getColor(root.context, R.color.text_secondary))
                    }
                } ?: run {
                    tvDueDate.visibility = android.view.View.GONE
                }

                root.setOnClickListener { onTaskClick(task) }
                cbTaskCompleted.setOnClickListener { onCheckClick(task) }
                btnDelete.setOnClickListener { onDeleteClick(task) }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
