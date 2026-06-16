package com.example.consultafilme

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var rvMovies: RecyclerView
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var ivCapturedPhoto: ImageView
    private lateinit var tvCameraStatus: TextView
    private var photoUri: Uri? = null
    private val movieList = mutableListOf<Movie>()

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && photoUri != null) {
                ivCapturedPhoto.setImageURI(photoUri)
                ivCapturedPhoto.visibility = View.VISIBLE
                tvCameraStatus.text = "✅ Foto da capa registrada!"
            } else {
                tvCameraStatus.text = "Nenhuma foto tirada."
            }
        }

    private val requestCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) { launchCamera() }
            else {
                tvCameraStatus.text = "Permissão negada. A câmera não estará disponível."
                Toast.makeText(this, "Permissão de câmera necessária para fotografar capas.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java)); finish(); return
        }

        setContentView(R.layout.activity_main)

        rvMovies = findViewById(R.id.rvMovies)
        tvStatus = findViewById(R.id.tvStatus)
        progressBar = findViewById(R.id.progressBar)
        ivCapturedPhoto = findViewById(R.id.ivCapturedPhoto)
        tvCameraStatus = findViewById(R.id.tvCameraStatus)

        setupHeader()
        setupSearch()
        setupCamera()
    }

    private fun setupHeader() {
        val user = auth.currentUser!!
        val tvUserName = findViewById<TextView>(R.id.tvUserName)
        tvUserName.text = when {
            user.isAnonymous -> "Convidado"
            !user.displayName.isNullOrBlank() -> user.displayName!!
            else -> user.email ?: "Usuário"
        }

        // Botão de tema claro/escuro
        val btnTheme = findViewById<Button>(R.id.btnTheme)
        val isDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        btnTheme.text = if (isDark) "☀️" else "🌙"

        btnTheme.setOnClickListener {
            val prefs = getSharedPreferences("settings", MODE_PRIVATE)
            val currentlyDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
            val newMode = if (currentlyDark) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
            prefs.edit().putBoolean("dark_mode", newMode == AppCompatDelegate.MODE_NIGHT_YES).apply()
            AppCompatDelegate.setDefaultNightMode(newMode)
        }

        // Logout
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Sair")
                .setMessage("Deseja sair da sua conta?")
                .setPositiveButton("Sair") { _, _ ->
                    auth.signOut()
                    startActivity(Intent(this, LoginActivity::class.java)); finish()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnSearch = findViewById<Button>(R.id.btnSearch)

        val adapter = MovieAdapter(movieList) { movie ->
            val intent = Intent(this, MovieDetailActivity::class.java)
            intent.putExtra("imdbID", movie.imdbID)
            startActivity(intent)
        }

        rvMovies.layoutManager = LinearLayoutManager(this)
        rvMovies.adapter = adapter

        btnSearch.setOnClickListener {
            val query = etSearch.text.toString().trim()
            if (query.isEmpty()) { etSearch.error = "Digite um título para buscar"; return@setOnClickListener }

            progressBar.visibility = View.VISIBLE
            tvStatus.visibility = View.GONE
            movieList.clear()
            adapter.notifyDataSetChanged()

            val encoded = URLEncoder.encode(query, "utf-8")
            val url = "https://www.omdbapi.com/?s=$encoded&apikey=942d14c2"
            val queue = Volley.newRequestQueue(this)

            val request = StringRequest(Request.Method.GET, url,
                { response ->
                    progressBar.visibility = View.GONE
                    val json = JSONObject(response)
                    if (json.optString("Response") == "True") {
                        val results = json.getJSONArray("Search")
                        for (i in 0 until results.length()) {
                            val item = results.getJSONObject(i)
                            movieList.add(
                                Movie(
                                    imdbID = item.optString("imdbID"),
                                    title  = item.optString("Title"),
                                    year   = item.optString("Year"),
                                    type   = item.optString("Type"),
                                    poster = item.optString("Poster")
                                )
                            )
                        }
                        adapter.notifyDataSetChanged()
                        val total = json.optString("totalResults", "0")
                        tvStatus.text = "${results.length()} de $total resultado(s) encontrado(s)"
                        tvStatus.visibility = View.VISIBLE
                    } else {
                        tvStatus.text = "Nenhum filme encontrado para \"$query\"."
                        tvStatus.visibility = View.VISIBLE
                    }
                },
                { _ ->
                    progressBar.visibility = View.GONE
                    tvStatus.text = "Erro de conexão. Verifique a internet."
                    tvStatus.visibility = View.VISIBLE
                }
            )
            queue.add(request)
        }
    }

    private fun setupCamera() {
        val btnCameraToggle = findViewById<Button>(R.id.btnCameraToggle)
        val cameraContent = findViewById<View>(R.id.cameraContent)

        btnCameraToggle.setOnClickListener {
            val visible = cameraContent.visibility == View.VISIBLE
            cameraContent.visibility = if (visible) View.GONE else View.VISIBLE
            btnCameraToggle.text = if (visible) "📷  Fotografar capa de filme  ▼" else "📷  Fotografar capa de filme  ▲"
        }

        findViewById<Button>(R.id.btnCamera).setOnClickListener { handleCameraButtonClick() }
    }

    private fun handleCameraButtonClick() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> launchCamera()
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                AlertDialog.Builder(this)
                    .setTitle("Permissão de câmera necessária")
                    .setMessage("Para fotografar a capa física de um filme, o app precisa acessar a câmera. A foto é salva apenas localmente.")
                    .setPositiveButton("Permitir") { _, _ -> requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
            else -> requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        try {
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File.createTempFile("CAPA_${ts}_", ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES))
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            photoUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            tvCameraStatus.text = "Não foi possível abrir a câmera: ${e.message}"
        }
    }
}
