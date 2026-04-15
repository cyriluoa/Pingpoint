package com.cyril.pingpoint.ui.groups

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.cyril.pingpoint.R
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GroupManagerFragment : Fragment(R.layout.fragment_group_manager) {

    private val viewModel: GroupManagerViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvGroups)
        val btnAdd = view.findViewById<MaterialButton>(R.id.btnAddGroup)

        val adapter = GroupsAdapter(
            onGroupClick = { row ->
                // later: navigate to group detail
            }
        )

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        viewModel.groups.observe(viewLifecycleOwner) { rows ->
            adapter.submitList(rows)
        }

        btnAdd.setOnClickListener {
            findNavController().navigate(R.id.action_groupManagerFragment_to_addGroupFragment)
        }
    }
}