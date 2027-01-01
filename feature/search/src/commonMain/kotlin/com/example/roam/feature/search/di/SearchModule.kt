package com.example.roam.feature.search.di

import com.example.roam.feature.search.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val searchModule = module {
    viewModel { SearchViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}
