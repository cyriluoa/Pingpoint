package com.cyril.pingpoint.ui.places.visits

import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.cyril.pingpoint.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VisitsFragment : Fragment(R.layout.fragment_visits) {

    private val viewModel: VisitsViewModel by viewModels()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvVisits)
        val tvTotal = view.findViewById<android.widget.TextView>(R.id.tvTotal)

        val adapter = VisitsAdapter()
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        viewModel.rows.observe(viewLifecycleOwner) { adapter.submitList(it) }
        viewModel.totalDurationText.observe(viewLifecycleOwner) { tvTotal.text = it }

        viewModel.start()
    }
}