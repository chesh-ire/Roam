package com.example.roam.feature.home

import com.example.roam.core.common.LoadState

data class HomeUiState(
    val title: String = "ROAM",
    val tagline: String = "A field journal for the curious.",
    val recent: LoadState<List<RecentEntry>> = LoadState.Loading,
)

data class RecentEntry(val id: String, val title: String, val date: String)
