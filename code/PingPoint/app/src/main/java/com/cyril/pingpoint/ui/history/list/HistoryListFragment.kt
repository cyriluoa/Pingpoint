package com.cyril.pingpoint.ui.history.list

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HistoryListFragment : Fragment(R.layout.fragment_history_list) {

    private val viewModel: HistoryViewModel by viewModels()
    private val adapter = HistoryAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvHistory)
        val emptyState = view.findViewById<View>(R.id.tvEmptyState)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // Trigger load
        viewModel.loadHistory()


        viewLifecycleOwner.lifecycleScope.launchWhenStarted {
            viewModel.uiState.collect { state ->
                when (state) {
                    is HistoryViewModel.UiState.Success -> {
                        adapter.submitList(state.items)
                        recyclerView.visibility =
                            if (state.items.isEmpty()) View.GONE else View.VISIBLE
                        emptyState.visibility =
                            if (state.items.isEmpty()) View.VISIBLE else View.GONE
                    }

                    is HistoryViewModel.UiState.Error -> {
                        recyclerView.visibility = View.GONE
                        emptyState.visibility = View.VISIBLE
                    }

                    HistoryViewModel.UiState.Loading -> {
                        recyclerView.visibility = View.GONE
                        emptyState.visibility = View.VISIBLE
                    }
                }
            }
        }
    }
}