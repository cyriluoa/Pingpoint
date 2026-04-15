package com.cyril.pingpoint.ui.tasks

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.cyril.pingpoint.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TasksFragment : Fragment(R.layout.fragment_task) {

    private val viewModel: TasksViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvTasks)
        val btnAdd = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnAddTask)
        val etSearch = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etSearch)
        val tvEmpty = view.findViewById<android.widget.TextView>(R.id.tvEmpty)
        val tvSubtitle = view.findViewById<android.widget.TextView>(R.id.tvSubtitle)

        val adapter = TasksAdapter(onChecked = { taskId ->
            viewModel.completeTask(taskId)
        })

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        viewModel.rows.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            val isEmpty = list.isNullOrEmpty()
            tvEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
            rv.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        viewModel.isPlaceScoped.observe(viewLifecycleOwner) { placeScoped ->
            if (placeScoped) {
                btnAdd.visibility = View.GONE
                tvSubtitle.text = "Active tasks for this place"
            } else {
                btnAdd.visibility = View.VISIBLE
                tvSubtitle.text = "Your active reminders"
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnAdd.setOnClickListener {
            findNavController().navigate(R.id.action_taskFragment_to_addTaskFragment)
        }

        viewModel.start()
    }
}