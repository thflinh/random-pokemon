// src/main/java/com/example/randompet/MainActivity.kt
package com.example.randompoke

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.codepath.asynchttpclient.AsyncHttpClient
import com.codepath.asynchttpclient.callback.JsonHttpResponseHandler
import okhttp3.Headers
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var button: Button
    private lateinit var titleText: TextView
    private lateinit var metaText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imageView = findViewById(R.id.petImage)
        button = findViewById(R.id.petButton)
        titleText = findViewById(R.id.titleText)
        metaText = findViewById(R.id.metaText)

        setupButton(button)
        // Optionally load one on start:
        // fetchRandomPokemon()
    }

    private fun setupButton(button: Button) {
        button.setOnClickListener { fetchRandomPokemon() }
    }

    private fun fetchRandomPokemon() {
        // Safe random range; if an ID misses, we'll retry.
        val id = Random.nextInt(1, 1011) // Gen 1..9 coverage (adjustable)
        fetchPokemonById(id, 0)
    }

    private fun fetchPokemonById(id: Int, attempt: Int) {
        val url = "https://pokeapi.co/api/v2/pokemon/$id"
        val client = AsyncHttpClient()
        client[url, object : JsonHttpResponseHandler() {
            override fun onSuccess(statusCode: Int, headers: Headers, json: JSON) {
                Log.d("PokeAPI", "response ok for id=$id")

                val obj = json.jsonObject
                val name = obj.getString("name")        // e.g., "pikachu"
                val typesArr = obj.getJSONArray("types") // [ {slot, type:{name}} , ... ]
                val types = buildString {
                    for (i in 0 until typesArr.length()) {
                        val t = typesArr.getJSONObject(i)
                            .getJSONObject("type")
                            .getString("name")
                        if (isNotEmpty()) append(" / ")
                        append(t.replaceFirstChar { it.uppercase() })
                    }
                }

                // Prefer high-res official artwork; fallback to front_default
                val sprites = obj.getJSONObject("sprites")
                val other = sprites.optJSONObject("other")
                val official = other?.optJSONObject("official-artwork")
                val artUrl = official?.optString("front_default")
                val fallback = sprites.optString("front_default", null)
                val imageUrl = artUrl ?: fallback

                titleText.text = name.replaceFirstChar { it.uppercase() }
                metaText.text = "Types: $types"

                if (imageUrl != null) {
                    Glide.with(this@MainActivity)
                        .load(imageUrl)
                        .fitCenter()
                        .into(imageView)
                } else {
                    Log.w("PokeAPI", "No sprite found for id=$id")
                }
            }

            override fun onFailure(
                statusCode: Int,
                headers: Headers?,
                errorResponse: String,
                throwable: Throwable?
            ) {
                Log.w("PokeAPI", "fetch fail id=$id status=$statusCode")
                // Retry a different random ID up to 2 times to dodge gaps
                if (attempt < 2) {
                    fetchPokemonById(Random.nextInt(1, 1011), attempt + 1)
                }
            }
        }]
    }
}
