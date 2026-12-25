package com.example.roam.feature.collections.di

import com.example.roam.feature.collections.CollectionsViewModel
import com.example.roam.feature.collections.detail.CollectionDetailViewModel
import com.example.roam.feature.collections.tags.TagEntriesViewModel
import com.example.roam.feature.collections.tags.TagsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val collectionsModule = module {
    viewModelOf(::CollectionsViewModel)
    viewModelOf(::TagsViewModel)
    viewModel { params -> CollectionDetailViewModel(params.get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { params -> TagEntriesViewModel(params.get(), get(), get()) }
}
