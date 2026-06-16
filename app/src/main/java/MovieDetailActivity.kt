package com.example.consultafilme

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.bumptech.glide.Glide
import org.json.JSONObject

class MovieDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movie_detail)

        val imdbID = intent.getStringExtra("imdbID") ?: run { finish(); return }

        val progressBar = findViewById<ProgressBar>(R.id.progressDetail)
        val contentLayout = findViewById<View>(R.id.contentDetail)
        val tvError = findViewById<TextView>(R.id.tvDetailError)

        progressBar.visibility = View.VISIBLE
        contentLayout.visibility = View.GONE

        val url = "https://www.omdbapi.com/?i=$imdbID&plot=full&apikey=942d14c2"
        val queue = Volley.newRequestQueue(this)

        val request = StringRequest(Request.Method.GET, url,
            { response ->
                progressBar.visibility = View.GONE
                val json = JSONObject(response)
                if (json.optString("Response") == "True") {
                    contentLayout.visibility = View.VISIBLE
                    bindDetail(json)
                } else {
                    tvError.text = "Não foi possível carregar os detalhes."
                    tvError.visibility = View.VISIBLE
                }
            },
            { error ->
                progressBar.visibility = View.GONE
                tvError.text = "Erro de conexão. Verifique a internet."
                tvError.visibility = View.VISIBLE
            }
        )
        queue.add(request)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun bindDetail(json: JSONObject) {
        val poster = json.optString("Poster")
        val ivPoster = findViewById<ImageView>(R.id.ivDetailPoster)
        if (poster != "N/A" && poster.isNotEmpty()) {
            Glide.with(this).load(poster).centerCrop().into(ivPoster)
        } else {
            ivPoster.setImageResource(R.drawable.ic_movie_placeholder)
        }

        fun set(id: Int, label: String, value: String) {
            val tv = findViewById<TextView>(id)
            if (value.isNotBlank() && value != "N/A") {
                tv.text = "$label $value"
                tv.visibility = View.VISIBLE
            } else {
                tv.visibility = View.GONE
            }
        }

        findViewById<TextView>(R.id.tvDetailTitle).text = json.optString("Title")
        set(R.id.tvDetailYear,     "📅",     json.optString("Year"))
        set(R.id.tvDetailRated,    "🔞",     json.optString("Rated"))
        set(R.id.tvDetailRuntime,  "⏱",     json.optString("Runtime"))
        set(R.id.tvDetailGenre,    "🎭",     json.optString("Genre"))
        set(R.id.tvDetailDirector, "🎬 Dir:", json.optString("Director"))
        set(R.id.tvDetailActors,   "🌟",     json.optString("Actors"))
        set(R.id.tvDetailPlot,     "",        json.optString("Plot"))
        set(R.id.tvDetailLanguage, "🌐",     json.optString("Language"))
        set(R.id.tvDetailCountry,  "📍",     json.optString("Country"))
        set(R.id.tvDetailAwards,   "🏆",     json.optString("Awards"))

        val rating = json.optString("imdbRating")
        val votes = json.optString("imdbVotes")
        val tvRating = findViewById<TextView>(R.id.tvDetailRating)
        if (rating != "N/A" && rating.isNotBlank()) {
            tvRating.text = "⭐ $rating / 10  ($votes votos)"
            tvRating.visibility = View.VISIBLE
        } else {
            tvRating.visibility = View.GONE
        }
    }
}
