package com.example.travelapp.domain.model

data class Trip(
    val id: Long = 0L,
    val title: String,
    val days: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val stopCount: Int = 0,
    val provinceId: Long? = null,
    val startDateEpochDay: Long? = null,
    val peopleCount: Int = 1,
    val roomsCount: Int = 1,
    val budgetUsd: Double = 0.0,
    val members: List<String> = emptyList(),
    val settledMembers: Set<String> = emptySet(),
) {
    val isSharedGroup: Boolean get() = members.size >= 2
    val effectivePeopleCount: Int get() = if (members.isNotEmpty()) members.size else peopleCount.coerceAtLeast(1)
}
