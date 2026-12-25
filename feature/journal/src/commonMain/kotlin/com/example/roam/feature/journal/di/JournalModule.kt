package com.example.roam.feature.journal.di

import com.example.roam.feature.journal.JournalViewModel
import com.example.roam.feature.journal.detail.EntryDetailViewModel
import com.example.roam.feature.journal.editor.EntryEditorViewModel
import com.example.roam.feature.journal.attachment.AttachmentEditor
import com.example.roam.feature.journal.tag.TagEditor
import com.example.roam.feature.journal.editor.EntrySaves
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val journalModule = module {
    single { EntrySaves() }
    factory { AttachmentEditor(get(), get(), get(), get(), get(), get()) }
    factory { TagEditor(get(), get(), get()) }
    viewModelOf(::JournalViewModel)
    viewModel { params -> EntryEditorViewModel(params.getOrNull(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { params -> EntryDetailViewModel(params.get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
}
