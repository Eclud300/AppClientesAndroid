package com.example.pruebaaplicacion1

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class Cliente(val clave: String, val nombre: String, val edad: String, val fechaNacimiento: String)

class MainActivity : AppCompatActivity() {

    private lateinit var etClave: EditText
    private lateinit var etNombre: EditText
    private lateinit var etEdad: EditText
    private lateinit var etFecha: EditText
    private lateinit var rvClientes: RecyclerView
    private lateinit var adapter: ClienteAdapter
    private var listaClientes = mutableListOf<Cliente>()

    private lateinit var api: ApiService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Configuración de Retrofit (Apunta a tu API local)
        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.0.2.2:5289/") // 10.0.2.2 es el localhost del emulador
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        api = retrofit.create(ApiService::class.java)

        etClave = findViewById(R.id.etClave)
        etNombre = findViewById(R.id.etNombre)
        etEdad = findViewById(R.id.etEdad)
        etFecha = findViewById(R.id.etFecha)
        rvClientes = findViewById(R.id.rvClientes)

        val btnNuevo: Button = findViewById(R.id.btnNuevo)
        val btnGuardar: Button = findViewById(R.id.btnGuardar)
        val btnEliminar: Button = findViewById(R.id.btnEliminar)

        rvClientes.layoutManager = LinearLayoutManager(this)
        adapter = ClienteAdapter(listaClientes) { cliente -> llenarCampos(cliente) }
        rvClientes.adapter = adapter

        // Cargar datos iniciales desde la nube
        cargarClientes()

        // --- Formateador de Fecha ---
        etFecha.addTextChangedListener(object : TextWatcher {
            private var isFormatting = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isFormatting) return
                isFormatting = true
                val soloNumeros = s.toString().replace(Regex("\\D"), "")
                val formateado = StringBuilder()
                for (i in soloNumeros.indices) {
                    if (i == 2 || i == 4) formateado.append("/")
                    formateado.append(soloNumeros[i])
                }
                var textoFinal = formateado.toString()
                if (textoFinal.length > 10) textoFinal = textoFinal.substring(0, 10)
                etFecha.setText(textoFinal)
                etFecha.setSelection(textoFinal.length)
                isFormatting = false
            }
        })

        btnNuevo.setOnClickListener { limpiarCampos() }

        // Búsqueda en la nube al teclear clave
        etClave.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val claveBuscada = s.toString().trim()
                if(claveBuscada.isNotEmpty()) {
                    api.getCliente(claveBuscada).enqueue(object : Callback<Cliente> {
                        override fun onResponse(call: Call<Cliente>, response: Response<Cliente>) {
                            if (response.isSuccessful && response.body() != null) {
                                val c = response.body()!!
                                etNombre.setText(c.nombre)
                                etEdad.setText(c.edad)
                                etFecha.setText(c.fechaNacimiento)
                            }
                        }
                        override fun onFailure(call: Call<Cliente>, t: Throwable) {}
                    })
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Botón Guardar (Inserta o Actualiza en la Nube)
        btnGuardar.setOnClickListener {
            val clave = etClave.text.toString().trim()
            val nombre = etNombre.text.toString().trim()
            val edad = etEdad.text.toString().trim()
            val fecha = etFecha.text.toString().trim()

            if (clave.isEmpty() || nombre.isEmpty()) {
                Toast.makeText(this, "Clave y Nombre son obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val cliente = Cliente(clave, nombre, edad, fecha)

            // Verificamos si ya existe para saber si hacemos POST o PUT
            val existe = listaClientes.any { it.clave == clave }

            val peticion = if (existe) api.updateCliente(clave, cliente) else api.insertCliente(cliente)

            peticion.enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@MainActivity, "Guardado en la nube", Toast.LENGTH_SHORT).show()
                        cargarClientes() // Recargamos la tabla
                        limpiarCampos()
                    }
                }
                override fun onFailure(call: Call<Void>, t: Throwable) {
                    Toast.makeText(this@MainActivity, "Error de conexión", Toast.LENGTH_SHORT).show()
                }
            })
        }

        // Botón Eliminar en la Nube
        btnEliminar.setOnClickListener {
            val clave = etClave.text.toString().trim()
            if(clave.isEmpty()) return@setOnClickListener

            AlertDialog.Builder(this)
                .setTitle("Eliminar Registro")
                .setMessage("¿Estás seguro de eliminar este cliente de la nube?")
                .setPositiveButton("Sí") { _, _ ->
                    api.deleteCliente(clave).enqueue(object : Callback<Void> {
                        override fun onResponse(call: Call<Void>, response: Response<Void>) {
                            if (response.isSuccessful) {
                                Toast.makeText(this@MainActivity, "Eliminado de la nube", Toast.LENGTH_SHORT).show()
                                cargarClientes()
                                limpiarCampos()
                            }
                        }
                        override fun onFailure(call: Call<Void>, t: Throwable) {}
                    })
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    private fun cargarClientes() {
        api.getClientes().enqueue(object : Callback<List<Cliente>> {
            override fun onResponse(call: Call<List<Cliente>>, response: Response<List<Cliente>>) {
                if (response.isSuccessful && response.body() != null) {
                    listaClientes.clear()
                    listaClientes.addAll(response.body()!!)
                    adapter.notifyDataSetChanged()
                }
            }
            override fun onFailure(call: Call<List<Cliente>>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error al cargar datos", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun limpiarCampos() {
        etClave.text.clear()
        etNombre.text.clear()
        etEdad.text.clear()
        etFecha.text.clear()
        etClave.requestFocus()
    }

    private fun llenarCampos(cliente: Cliente) {
        etClave.setText(cliente.clave)
        etNombre.setText(cliente.nombre)
        etEdad.setText(cliente.edad)
        etFecha.setText(cliente.fechaNacimiento)
    }
}

// --- ADAPTADOR ---
class ClienteAdapter(
    private val clientes: List<Cliente>,
    private val onItemClick: (Cliente) -> Unit
) : RecyclerView.Adapter<ClienteAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvClave: TextView = view.findViewById(R.id.tvItemClave)
        val tvNombre: TextView = view.findViewById(R.id.tvItemNombre)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cliente, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val cliente = clientes[position]
        holder.tvClave.text = cliente.clave
        holder.tvNombre.text = cliente.nombre
        holder.itemView.setOnClickListener { onItemClick(cliente) }
    }

    override fun getItemCount() = clientes.size
}