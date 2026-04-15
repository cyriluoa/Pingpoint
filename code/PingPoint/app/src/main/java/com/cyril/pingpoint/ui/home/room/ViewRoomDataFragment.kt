package com.cyril.pingpoint.ui.home.room

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.cyril.pingpoint.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ViewRoomDataFragment : Fragment(R.layout.fragment_view_room_data) {

    private val viewModel: ViewRoomDataViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvPlaces = view.findViewById<TextView>(R.id.tvPlacesDump)
        val tvHistory = view.findViewById<TextView>(R.id.tvHistoryDump)

        viewModel.placesDump.observe(viewLifecycleOwner) { tvPlaces.text = it }
        viewModel.historyDump.observe(viewLifecycleOwner) { tvHistory.text = it }

        viewModel.load()
    }
}