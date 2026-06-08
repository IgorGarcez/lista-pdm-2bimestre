package com.example.listapdm2bim.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Priority(val label: String) {
    LOW("Baixa"),
    MEDIUM("Média"),
    HIGH("Alta")
}

enum class Category(val label: String) {
    PERSONAL("Pessoal"),
    WORK("Trabalho"),
    STUDY("Estudo"),
    HEALTH("Saúde"),
    OTHER("Outro")
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val category: Category = Category.OTHER,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val dueDate: Long? = null
)
