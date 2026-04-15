package com.cyril.pingpoint.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.cyril.pingpoint.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : Fragment(R.layout.fragment_login) {

    private val viewModel: LoginViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnLogin = view.findViewById<MaterialButton>(R.id.btnLogin)
        val etEmail = view.findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = view.findViewById<TextInputEditText>(R.id.etPassword)

        btnLogin.setOnClickListener {
            viewModel.login(
                etEmail.text?.toString().orEmpty(),
                etPassword.text?.toString().orEmpty()
            )
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is LoginUiState.Loading -> {
                    btnLogin.isEnabled = false
                }
                is LoginUiState.Success -> {
                    btnLogin.isEnabled = true
                    findNavController().navigate(
                        R.id.action_loginFragment_to_homeFragment,
                        null,
                        androidx.navigation.NavOptions.Builder()
                            .setPopUpTo(R.id.loginFragment, true)
                            .build()
                    )

                }
                is LoginUiState.Error -> {
                    btnLogin.isEnabled = true
                    // later: show error via Snackbar/TextInputLayout
                }
                else -> btnLogin.isEnabled = true
            }
        }

        view.findViewById<TextView>(R.id.tvRegisterHere).setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_registerFragment)
        }
    }
}
