package com.cyril.pingpoint.ui.home

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.notifications.TestNotificationReceiver
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val viewModel: HomeViewModel by viewModels()

    private var pendingOpenRadiusDialog = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnOverflow = view.findViewById<ShapeableImageView>(R.id.btnOverflow)
        val cardAddPlace = view.findViewById<View>(R.id.cardAddPlace)
        val cardHistory = view.findViewById<View>(R.id.cardHistory)
        val cardGroups = view.findViewById<View>(R.id.cardGroups)
        val cardTasks = view.findViewById<View>(R.id.cardAddTask)


        ///////////////////////////////////////////
        val btnSync = view.findViewById<View>(R.id.btnSync)

        btnSync.setOnClickListener {
            showSyncMenu(btnSync)
        }

        btnOverflow.setOnClickListener {
            showOverflowMenu(btnOverflow)
        }

        cardAddPlace.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_placesManagerFragment)
        }

        cardHistory.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_historyHostFragment)
        }
        cardGroups.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_groupManagerFragment)
        }

        cardTasks.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_taskFragment)
        }

        viewModel.defaultRadius.observe(viewLifecycleOwner) { radius ->
            if (!pendingOpenRadiusDialog) return@observe
            pendingOpenRadiusDialog = false
            showRadiusDialog(currentRadius = radius)
        }

        viewModel.radiusUpdateResult.observe(viewLifecycleOwner) {
            // optional: toast/log
        }

        viewModel.clearFencesResult.observe(viewLifecycleOwner) { res ->
            when (res) {
                is AppResult.Success -> {
                    Toast.makeText(requireContext(), "Cleared all geofences", Toast.LENGTH_SHORT).show()
                }
                is AppResult.Error -> {
                    val msg = res.throwable?.message ?: "Unknown error"
                    Toast.makeText(requireContext(), "Failed to clear geofences: $msg", Toast.LENGTH_LONG).show()
                }
            }
        }

        viewModel.syncPlacesResult.observe(viewLifecycleOwner) { res ->
            when (res) {
                is AppResult.Success -> {
                    Toast.makeText(
                        requireContext(),
                        "Places synced from cloud",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is AppResult.Error -> {
                    Toast.makeText(
                        requireContext(),
                        "Sync failed: ${res.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        viewModel.syncGeofencesResult.observe(viewLifecycleOwner) { res ->
            when (res) {
                is AppResult.Success -> {
                    Toast.makeText(
                        requireContext(),
                        "Geofences re-registered",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is AppResult.Error -> {
                    Toast.makeText(
                        requireContext(),
                        "Geofence sync failed: ${res.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showSyncMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menuInflater.inflate(R.menu.home_sync_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {

                R.id.action_sync_places_from_cloud -> {
                    viewModel.syncPlacesFromCloud()
                    true
                }

                R.id.action_sync_geofences_local -> {
                    viewModel.syncGeofences()
                    true
                }

                else -> false
            }
        }

        popup.show()
    }





    private fun showOverflowMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menuInflater.inflate(R.menu.home_overflow_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_radius -> {
                    pendingOpenRadiusDialog = true
                    viewModel.loadDefaultRadius()
                    true
                }
                R.id.action_logout -> {
                    viewModel.logout()
                    findNavController().navigate(
                        R.id.loginFragment,
                        null,
                        androidx.navigation.NavOptions.Builder()
                            .setPopUpTo(R.id.homeFragment, true)
                            .build()
                    )
                    true
                }
                R.id.action_clear_all_fences -> {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Clear all geofences?")
                        .setMessage("This removes every geofence registered by the app. Dev-only action.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear") { _, _ ->
                            viewModel.clearAllGeofences()
                        }
                        .show()
                    true
                }
                R.id.action_view_room_data -> {
                    findNavController().navigate(R.id.action_homeFragment_to_viewRoomDataFragment)
                    true
                }
                else -> false
            }
        }

        popup.show()
    }


    private fun showRadiusDialog(currentRadius: Int) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_radius, null)

        val tvCurrent = dialogView.findViewById<TextView>(R.id.tvCurrentRadius)
        val etNewRadius = dialogView.findViewById<TextInputEditText>(R.id.etNewRadius)
        val btnCancel = dialogView.findViewById<View>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<View>(R.id.btnSave)

        tvCurrent.text = "Current: $currentRadius meters"
        etNewRadius.setText(currentRadius.toString())

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val newValue = etNewRadius.text?.toString()?.trim()?.toIntOrNull()
            if (newValue == null || newValue <= 0) {
                etNewRadius.error = "Enter a valid number"
                return@setOnClickListener
            }

            viewModel.updateDefaultRadius(newValue)
            dialog.dismiss()
        }

        dialog.show()
    }
}

