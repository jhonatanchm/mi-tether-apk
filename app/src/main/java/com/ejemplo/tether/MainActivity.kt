package com.ejemplo.tether

import android.net.wifi.WifiManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.ServerSocket
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private var serverSocket: ServerSocket? = null
    private var running = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val statusText = TextView(this).apply {
            textSize = 16f
            setPadding(32, 48, 32, 24)
            text = "Estado: Detenido\nIP local: ${obtenerIpLocal()}"
        }

        val toggleButton = Button(this).apply {
            text = "Iniciar Proxy (Puerto 8080)"
            setOnClickListener {
                if (!running) {
                    iniciarServidor(8080, statusText, this)
                } else {
                    detenerServidor(statusText, this)
                }
            }
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(statusText)
            addView(toggleButton)
        }

        setContentView(layout)
    }

    private fun iniciarServidor(port: Int, statusText: TextView, btn: Button) {
        running = true
        btn.text = "Detener Proxy"
        statusText.text = "Escuchando en ${obtenerIpLocal()}:$port"

        thread(start = true) {
            try {
                serverSocket = ServerSocket(port)
                while (running) {
                    val client = serverSocket?.accept() ?: break
                    thread(start = true) {
                        client.use { socket ->
                            val out = socket.getOutputStream()
                            val body = "NetBridge Proxy activo en puerto $port"
                            val response = "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: text/plain; charset=utf-8\r\n" +
                                "Content-Length: ${body.toByteArray().size}\r\n" +
                                "Connection: close\r\n\r\n$body"
                            out.write(response.toByteArray())
                            out.flush()
                        }
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (running) statusText.text = "Error al abrir puerto $port"
                }
            }
        }
    }

    private fun detenerServidor(statusText: TextView, btn: Button) {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        btn.text = "Iniciar Proxy (Puerto 8080)"
        statusText.text = "Estado: Detenido\nIP local: ${obtenerIpLocal()}"
    }

    private fun obtenerIpLocal(): String {
        return try {
            val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
            val ip = wifiManager.connectionInfo.ipAddress
            if (ip == 0) "No conectada"
            else "${ip and 0xff}.${ip shr 8 and 0xff}.${ip shr 16 and 0xff}.${ip shr 24 and 0xff}"
        } catch (_: Exception) {
            "Desconocida"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        running = false
        serverSocket?.close()
    }
}
