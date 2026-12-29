package com.example.weather2
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.weather2.RetrofitClient
import com.example.weather2.WeatherResponse
import com.example.weather2.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val apiKey = "8e2f9fa8214987db369e9040f6a5033e"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSearch.setOnClickListener { search() }
        binding.etCity.setOnEditorActionListener { _, _, _ ->
            search()
            true
        }

        binding.etCity.setText("Moscow")
        search()
    }

    private fun search() {
        val city = binding.etCity.text.toString().trim()
        if (city.isEmpty()) {
            Toast.makeText(this, "Введите город", Toast.LENGTH_SHORT).show()
            return
        }
        fetchWeather(city)
    }

    private fun fetchWeather(city: String) {
        showLoading()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getCurrentWeather(city, apiKey)
                if (response.isSuccessful && response.body() != null) {
                    bindWeather(response.body()!!)
                } else {
                    showError(
                        when (response.code()) {
                            404 -> "Город «$city» не найден"
                            401 -> "Неверный API-ключ"
                            else -> "Ошибка сервера: ${response.code()}"
                        }
                    )
                }
            } catch (e: Exception) {
                showError("Нет соединения с интернетом")
            }
        }
    }

    private fun bindWeather(data: WeatherResponse) {
        binding.progressBar.visibility = View.GONE
        binding.tvError.visibility = View.GONE
        binding.contentContainer.visibility = View.VISIBLE

        binding.contentContainer.startAnimation(
            AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
        )

        val weather = data.weather.firstOrNull()

        binding.tvCity.text = "${data.name}, ${data.sys.country}"

        val dateFormat = SimpleDateFormat("EEEE, d MMMM • HH:mm", Locale("ru"))
        binding.tvDate.text = dateFormat.format(Date())

        binding.tvTemp.text = "${data.main.temp.roundToInt()}°"

        val desc = weather?.description?.replaceFirstChar { it.uppercase() } ?: ""
        binding.tvDescription.text = desc

        binding.tvFeelsLike.text = "Ощущается как ${data.main.feels_like.roundToInt()}°"

        binding.tvHumidity.text = "${data.main.humidity}%"
        binding.tvWind.text = "${"%.1f".format(data.wind.speed)} м/с"
        binding.tvPressure.text = "${data.main.pressure} гПа"
        binding.tvFeelsLikeCard.text = "${data.main.feels_like.roundToInt()}°"

        weather?.icon?.let { icon ->
            val url = "https://openweathermap.org/img/wn/${icon}@4x.png"
            Glide.with(this)
                .load(url)
                .into(binding.ivWeatherIcon)
        }

        applyBackground(weather?.main ?: "")
    }

    private fun applyBackground(main: String) {
        val colors = when (main.lowercase()) {
            "clear" -> intArrayOf(0xFF2193B0.toInt(), 0xFF6DD5ED.toInt())
            "clouds" -> intArrayOf(0xFF4B6CB7.toInt(), 0xFF182848.toInt())
            "rain", "drizzle" -> intArrayOf(0xFF3A6073.toInt(), 0xFF16222A.toInt())
            "snow" -> intArrayOf(0xFF83A4D4.toInt(), 0xFFB6FBFF.toInt())
            "thunderstorm" -> intArrayOf(0xFF373B44.toInt(), 0xFF4286F4.toInt())
            "mist", "fog", "haze" -> intArrayOf(0xFF606C88.toInt(), 0xFF3F4C6B.toInt())
            else -> intArrayOf(0xFF1E3C72.toInt(), 0xFF6A82FB.toInt())
        }
        val gradient = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            colors
        )
        binding.root.background = gradient
    }

    private fun showLoading() {
        binding.progressBar.visibility = View.VISIBLE
        binding.contentContainer.visibility = View.GONE
        binding.tvError.visibility = View.GONE
    }

    private fun showError(message: String) {
        binding.progressBar.visibility = View.GONE
        binding.contentContainer.visibility = View.GONE
        binding.tvError.visibility = View.VISIBLE
        binding.tvError.text = message
    }

    private fun Double.roundToInt(): Int = round(this).toInt()
}