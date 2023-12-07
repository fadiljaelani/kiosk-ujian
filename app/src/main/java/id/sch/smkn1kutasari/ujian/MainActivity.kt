package id.sch.smkn1kutasari.ujian

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import id.sch.smkn1kutasari.ujian.databinding.ActivityMainBinding
import okio.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

@Suppress("NAME_SHADOWING")
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btStartLockTask.setOnClickListener {
            if (!isConnected(this@MainActivity)) {
                AlertDialog.Builder(this,R.style.AlertDialog)
                    .setTitle("Tidak Ada Akses Ke Internet")
                    .setMessage("Anda harus mengaktifkan data seluler atau wifi untuk membuka ujian.")
                    .show()
            } else {
                // Show loading indicator
                binding.progressBar.visibility = View.VISIBLE
                // Check website reachability on a background thread
                Executors.newSingleThreadExecutor().execute {
                    val isReachable = checkConnection(getString(R.string.alamat_ujian))
                    runOnUiThread {
                        if (isReachable) {
                            // Website is reachable, proceed with starting the activity
                            val intent = Intent(this@MainActivity, UjianActivity::class.java)
                            startActivity(intent)
                        } else {
                            // Hide loading indicator
                            binding.progressBar.visibility = View.GONE
                            // Website is not reachable, show an error message
                            AlertDialog.Builder(this@MainActivity, R.style.AlertDialog)
                                .setTitle("Sistem Ujian Tidak Tersedia")
                                .setMessage("Tidak dapat terhubung ke sistem ujian SMKKU. Silahkan coba lagi.")
                                .show()
                        }
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isConnected(context: Context): Boolean {
        val cm = context.getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        @SuppressLint("MissingPermission") val netinfo = cm.activeNetworkInfo
        return if (netinfo != null && netinfo.isConnectedOrConnecting) {
            @SuppressLint("MissingPermission") val wifi =
                cm.getNetworkInfo(ConnectivityManager.TYPE_WIFI)
            @SuppressLint("MissingPermission") val mobile =
                cm.getNetworkInfo(ConnectivityManager.TYPE_MOBILE)
            mobile != null && mobile.isConnectedOrConnecting || wifi != null && wifi.isConnectedOrConnecting
        } else false
    }

    private fun checkConnection(url: String): Boolean {
        // Buat objek `URL` dari URL yang diberikan
        val url = URL(url)
        // Buat objek `HttpURLConnection` dari objek `URL`
        val connection = url.openConnection() as HttpURLConnection
        // Atur metode koneksi ke `GET`
        connection.requestMethod = "GET"
        // Atur waktu tunggu koneksi ke 1000 milidetik
        connection.connectTimeout = 1000
        // Atur waktu tunggu baca ke 1000 milidetik
        connection.readTimeout = 1000
        // Coba sambungkan ke URL
        return try {
            // Jika koneksi berhasil, maka kembalikan `true`
            connection.connect()
            true
        } catch (e: IOException) {
            // Jika koneksi gagal, maka kembalikan `false`
            false
        }
    }
}
