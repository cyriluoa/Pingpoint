// ui/groups/AddGroupFragment.kt
package com.cyril.pingpoint.ui.groups

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.cyril.pingpoint.R
import com.cyril.pingpoint.ui.groups.PlacePickAdapter
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AddGroupFragment : Fragment(R.layout.fragment_add_group) {

    private val viewModel: AddGroupViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etName = view.findViewById<TextInputEditText>(R.id.etGroupName)
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvPlacePick)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val btnConfirm = view.findViewById<MaterialButton>(R.id.btnConfirm)

        val adapter = PlacePickAdapter { placeId, checked ->
            viewModel.togglePlace(placeId, checked)
        }

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        viewModel.placeRows.observe(viewLifecycleOwner) { rows ->
            adapter.submitList(rows)
        }

        btnCancel.setOnClickListener {
            findNavController().popBackStack()
        }

        btnConfirm.setOnClickListener {
            viewModel.confirmCreateGroup(etName.text?.toString().orEmpty())
            // navigation on success handled in VM -> Fragment (next step)
        }


        viewModel.result.observe(viewLifecycleOwner) { res ->
            when (res) {
                is com.cyril.pingpoint.data.repo.AppResult.Success -> {
                    viewModel.clearResult()
                    findNavController().popBackStack()
                }
                is com.cyril.pingpoint.data.repo.AppResult.Error -> {
                    // show toast/snackbar if you want
                    // Toast.makeText(requireContext(), res.message, Toast.LENGTH_LONG).show()
                    viewModel.clearResult()
                }
                null -> Unit
            }
        }
    }
}