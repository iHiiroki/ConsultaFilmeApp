package com.example.consultafilme

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var tvError: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        tvError = findViewById(R.id.tvRegisterError)

        // Criar conta com e-mail e senha
        findViewById<Button>(R.id.btnRegister).setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            if (!validate(name, email, password, confirmPassword)) return@setOnClickListener
            hideError()

            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    val profileUpdate = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    result.user?.updateProfile(profileUpdate)?.addOnCompleteListener { goToMain() }
                }
                .addOnFailureListener { e ->
                    val msg = when {
                        e.message?.contains("email address is already in use") == true ->
                            "Este e-mail já está cadastrado. Faça login ou use outro e-mail."
                        e.message?.contains("badly formatted") == true ->
                            "Formato de e-mail inválido."
                        else -> "Erro ao criar conta: ${e.message}"
                    }
                    showError(msg)
                }
        }

        // Voltar para login
        findViewById<TextView>(R.id.tvGoToLogin).setOnClickListener { finish() }
    }

    private fun validate(name: String, email: String, password: String, confirmPassword: String): Boolean {
        if (name.isEmpty()) { showError("Informe seu nome."); return false }
        if (email.isEmpty()) { showError("Informe o e-mail."); return false }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("E-mail inválido."); return false
        }
        if (password.length < 6) { showError("A senha deve ter ao menos 6 caracteres."); return false }
        if (password != confirmPassword) { showError("As senhas não coincidem."); return false }
        return true
    }

    private fun showError(msg: String) { tvError.text = msg; tvError.visibility = View.VISIBLE }
    private fun hideError() { tvError.visibility = View.GONE }
    private fun goToMain() { startActivity(Intent(this, MainActivity::class.java)); finish() }
}
