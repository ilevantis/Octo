package dev.bg.octo.ui.screens.calculator

import dev.bg.octo.data.response.Tariff

class CalculatorContract {

    data class State(
        val tariffs: List<Tariff>?,
        val chunks: List<List<Tariff>>?,
        val summedChunks: List<Pair<Int, Double>>?,
        val sortedIndexes: List<Int>?
    )

}