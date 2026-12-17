package com.enzatech.habitos.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun taskStatusToString(value: TaskStatus?): String? = value?.name
    @TypeConverter fun stringToTaskStatus(value: String?): TaskStatus? = value?.let(TaskStatus::valueOf)
    @TypeConverter fun focusStatusToString(value: FocusStatus?): String? = value?.name
    @TypeConverter fun stringToFocusStatus(value: String?): FocusStatus? = value?.let(FocusStatus::valueOf)
}
