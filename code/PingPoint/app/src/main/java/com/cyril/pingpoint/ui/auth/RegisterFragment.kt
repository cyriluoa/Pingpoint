package com.cyril.pingpoint.ui.auth

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.cyril.pingpoint.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RegisterFragment : Fragment(R.layout.fragment_register) {

    private val viewModel: RegisterViewModel by viewModels()

    private val TAG = "PingPoint:RegisterFrag"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnRegister = view.findViewById<MaterialButton>(R.id.btnRegister)
        val etEmail = view.findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = view.findViewById<TextInputEditText>(R.id.etPassword)
        val etConfirm = view.findViewById<TextInputEditText>(R.id.etConfirmPassword)

        btnRegister.setOnClickListener {
            val email = etEmail.text?.toString().orEmpty()
            val pass = etPassword.text?.toString().orEmpty()
            val confirm = etConfirm.text?.toString().orEmpty()

            Log.d(TAG, "Register clicked. email=$email passLen=${pass.length} confirmLen=${confirm.length}")
            Toast.makeText(requireContext(), "Registering...", Toast.LENGTH_SHORT).show()

            viewModel.register(email, pass, confirm)
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            Log.d(TAG, "uiState = $state")

            btnRegister.isEnabled = state !is RegisterUiState.Loading

            when (state) {
                is RegisterUiState.Success -> {
                    Toast.makeText(requireContext(), "Register success", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(
                        R.id.action_registerFragment_to_homeFragment,
                        null,
                        androidx.navigation.NavOptions.Builder()
                            .setPopUpTo(R.id.loginFragment, true)
                            .build()
                    )

                }
                is RegisterUiState.Error -> {
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
                else -> Unit
            }
        }

        view.findViewById<TextView>(R.id.tvLoginHere).setOnClickListener {
            findNavController().popBackStack()
        }
    }
}
