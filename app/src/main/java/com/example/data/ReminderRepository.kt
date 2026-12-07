package com.example.data

import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val dao: ReminderDao) {

    val reminders: Flow<List<ReminderEntity>> = dao.observeAllReminders()

    suspend fun getActiveRemindersSync(): List<ReminderEntity> = dao.getActiveRemindersSync()

    suspend fun getById(id: Long): ReminderEntity? = dao.getById(id)

    suspend fun save(reminder: ReminderEntity): Long = dao.insert(reminder)

    suspend fun update(reminder: ReminderEntity) = dao.update(reminder)

    suspend fun delete(reminder: ReminderEntity) = dao.delete(reminder)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun markCompleted(id: Long, completed: Boolean) {
        dao.setCompletedState(id = id, completed = completed, enabled = !completed)
    }

    suspend fun markTriggered(id: Long, triggeredAt: Long) {
        dao.markTriggered(id = id, triggeredAt = triggeredAt)
    }

    suspend fun clearCompleted() = dao.clearCompleted()
}
