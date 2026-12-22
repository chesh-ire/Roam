package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository

class GetEntryById(private val entries: JournalEntryRepository) {
    suspend operator fun invoke(id: String): DomainResult<JournalEntry> =
        entries.getById(id)?.let { DomainResult.Success(it) } ?: DomainResult.Failure(DomainError.EntryNotFound)
}
