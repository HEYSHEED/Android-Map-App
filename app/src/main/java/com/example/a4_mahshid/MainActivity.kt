package com.example.a4_mahshid

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.a4_mahshid.dao.AttractionDAO
import com.example.a4_mahshid.db.AppDatabase
import com.example.a4_mahshid.models.Attractions
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    // CREATE A CLASS VARIABLE FOR MAP
    private lateinit var mMap: GoogleMap

    private lateinit var db: AppDatabase
    private lateinit var dao: AttractionDAO

    private lateinit var spinner: Spinner
    private lateinit var btnMyLocation: Button
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private var userMarker: Marker? = null

    // USED FOR PERMISSIONS
    private val APP_PERMISSIONS_LIST = arrayOf(
        android.Manifest.permission.ACCESS_COARSE_LOCATION,
        android.Manifest.permission.ACCESS_FINE_LOCATION,
    )

    // LAUNCHER FOR THE PERMISSION POPUP
    private val multiplePermissionsResultLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineLocationPermission = results[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationPermission = results[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        // 2a. All permissions granted
        if (coarseLocationPermission && fineLocationPermission) {
            Log.e("SCREEN1", "All permissions granted!")
            showUserLocation()
        }
        // 2b. Permission denied
        else {
            Log.e("SCREEN1", "Location Permissions denied!")
            Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.attraction_screen)

        // UI ELEMENTS
        spinner = findViewById(R.id.spinnerCategories)
        btnMyLocation = findViewById(R.id.btnMyLocation)

        // INIT GOOGLE LOCATION PROVIDER
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)

        // BUTTON: "MY LOCATION"
        btnMyLocation.setOnClickListener {
            multiplePermissionsResultLauncher.launch(APP_PERMISSIONS_LIST)
        }




        // CONNECT TO DATABASE AND LOAD CATEGORIES
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                db = Room.databaseBuilder(
                    applicationContext,
                    AppDatabase::class.java,
                    "toronto.db"
                ).createFromAsset("toronto.db").build()

                dao = db.attractionDAO()

                val categories = dao.getAllCategories()
                withContext(Dispatchers.Main) {
                    val adapter = ArrayAdapter(
                        this@MainActivity,
                        android.R.layout.simple_spinner_item,
                        categories
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinner.adapter = adapter
                }
            } catch (e: Exception) {
                Log.e("DB", "Error initializing DB: ${e.message}")
            }
        }

        // SPINNER ITEM SELECTION
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                val selectedCategory = parent.getItemAtPosition(position) as String
                showAttractionsByCategory(selectedCategory)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        // LOAD MAP WITH DELAY TO AVOID UI FREEZE
        Handler(Looper.getMainLooper()).postDelayed({
            val mapFragment = supportFragmentManager
                .findFragmentById(R.id.fragment_map) as SupportMapFragment
            mapFragment.getMapAsync(this)
        }, 1000)
    }

    // THIS FUNCTION WILL AUTOMATICALLY EXECUTE WHEN THE APP FINISHES GETTING MAP DATA FROM GOOGLE SERVERS
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // MAP UI CONFIG
        mMap.uiSettings.isZoomGesturesEnabled = true
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isCompassEnabled = true
        mMap.uiSettings.isMapToolbarEnabled = true

        // INITIALLY CENTERED ON SANKOFA SQUARE (YONGE/ DUNDAS SQUARE)
        val sankofa = LatLng(43.656111, -79.380278)

        // MOVING THE MAP TO A SPECIFIC POSITION
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sankofa, 15f))

        // SHOWING ALL ATTRACTIONS INITIALLY
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val all = dao.getAll() // ← For testing: dao.getAllLimited(100)
                withContext(Dispatchers.Main) {
                    showMarkers(all)
                }
            } catch (e: Exception) {
                Log.e("MAP", "Error loading markers: ${e.message}")
            }
        }

        // DETECT USER TAPS ON MAP
        mMap.setOnMapClickListener { latlng ->
            Toast.makeText(
                this,
                "Clicked: ${latlng.latitude}, ${latlng.longitude}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // SHOW MARKERS FOR SELECTED CATEGORY
    private fun showAttractionsByCategory(category: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val list = dao.getByCategory(category)
                withContext(Dispatchers.Main) {
                    mMap.clear()
                    showMarkers(list)
                }
            } catch (e: Exception) {
                Log.e("CATEGORY", "Error showing attractions: ${e.message}")
            }
        }
    }

    // ADD MARKERS FOR EACH ATTRACTION FROM DATABASE
    private fun showMarkers(list: List<Attractions>) {
        Log.d("MARKERS", "Drawing ${list.size} markers")
        lifecycleScope.launch(Dispatchers.Main) {
            list.chunked(50).forEachIndexed { index, chunk ->
                for (item in chunk) {
                    val position = LatLng(item.lat, item.lng)
                    mMap.addMarker(
                        MarkerOptions()
                            .position(position)
                            .title(item.name)
                            .snippet(item.desc)
                            .icon(BitmapDescriptorFactory.defaultMarker(330f))
                    )
                }
                delay(200) // Delay between batches to avoid UI freeze
            }
        }
    }

    // SHOW THE CURRENT LOCATION OF THE USER
    private fun showUserLocation() {
        val hasFineLocationPermission = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCoarseLocationPermission = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (!hasFineLocationPermission && !hasCoarseLocationPermission) {
            Toast.makeText(this, "Location permission not granted", Toast.LENGTH_SHORT).show()
            return
        }
        fusedLocationProviderClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    val coordinate = LatLng(location.latitude, location.longitude)

                    // CLEAR PREVIOUS MARKER
                    userMarker?.remove()

                    // ADD NEW USER LOCATION
                    userMarker = mMap.addMarker(
                        MarkerOptions()
                            .position(coordinate)
                            .title("You are here")
                            .icon(BitmapDescriptorFactory.defaultMarker(300f)) // PINK MARKER
                    )

                    // MOVE CAMERA TO USER LOCATION
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 15f))
                } else {
                    Toast.makeText(this, "Location not found. Check settings.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error getting location", Toast.LENGTH_SHORT).show()
            }
    }
}
