package com.example.ecobank.feature.transaction

sealed interface TransactionUiEvent {
    data object LoadTransactions : TransactionUiEvent
    data object RefreshTransactions : TransactionUiEvent
    data object SilentRefresh : TransactionUiEvent
    data object ClearFeedback : TransactionUiEvent
}
