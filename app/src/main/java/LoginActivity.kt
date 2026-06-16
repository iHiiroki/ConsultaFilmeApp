package com.example.consultafilme

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var tvError: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) { goToMain(); return }

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        tvError = findViewById(R.id.tvLoginError)

        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            if (!validateEmailPassword(email, password)) return@setOnClickListener
            hideError()
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { goToMain() }
                .addOnFailureListener { showError("E-mail ou senha inválidos.") }
        }

        findViewById<Button>(R.id.btnGuest).setOnClickListener {
            hideError()
            AlertDialog.Builder(this)
                .setTitle("Entrar como Convidado")
                .setMessage("Como convidado você pode usar o app sem criar uma conta. Deseja continuar?")
                .setPositiveButton("Sim, entrar") { _, _ ->
                    auth.signInAnonymously()
                        .addOnSuccessListener { goToMain() }
                        .addOnFailureListener { e -> showError("Erro: ${e.message}") }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        findViewById<TextView>(R.id.tvForgotPassword).setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) { showError("Digite seu e-mail acima."); return@setOnClickListener }
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    AlertDialog.Builder(this)
                        .setTitle("E-mail enviado")
                        .setMessage("Verifique sua caixa de entrada em $email.")
                        .setPositiveButton("OK", null).show()
                }
                .addOnFailureListener { showError("Não foi possível enviar o e-mail.") }
        }

        findViewById<TextView>(R.id.tvGoToRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun validateEmailPassword(email: String, password: String): Boolean {
        if (email.isEmpty()) { showError("Informe o e-mail."); return false }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showError("E-mail inválido."); return false }
        if (password.length < 6) { showError("A senha deve ter ao menos 6 caracteres."); return false }
        return true
    }

    private fun showError(msg: String) { tvError.text = msg; tvError.visibility = View.VISIBLE }
    private fun hideError() { tvError.visibility = View.GONE }
    private fun goToMain() { startActivity(Intent(this, MainActivity::class.java)); finish() }
}
