package com.cyril.pingpoint.ui.tasks.add

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.cyril.pingpoint.R
import com.google.android.material.textfield.TextInputLayout
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AddTaskFragment : Fragment(R.layout.fragment_add_task) {

    private val viewModel: AddTaskViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tilTitle = view.findViewById<TextInputLayout>(R.id.tilTaskTitle)
        val etTitle = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etTaskTitle)
        val etDesc = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etTaskDescription)
        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvPlacePick)
        val btnCreate = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCreateTask)

        val adapter = PlacePickAdapter { placeId, isChecked ->
            viewModel.togglePlace(placeId, isChecked)
        }

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        viewModel.rows.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
        }

        viewModel.createSuccess.observe(viewLifecycleOwner) { ok ->
            if (ok == true) {
                findNavController().popBackStack()
            } else if (ok == false) {
                tilTitle.error = "Enter a title"
            }
        }

        btnCreate.setOnClickListener {
            tilTitle.error = null
            val title = etTitle.text?.toString().orEmpty()
            val desc = etDesc.text?.toString()?.trim()?.ifBlank { null }
            viewModel.createTask(title, desc)
        }

        viewModel.start()
    }
}